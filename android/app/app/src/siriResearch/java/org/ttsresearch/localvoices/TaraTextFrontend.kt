package org.ttsresearch.localvoices

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** Concrete Tara1029 BBPE/post adapter. No word dictionary or recorded phones.
 * English, Hindi, Gujarati, Marathi, Punjabi, Bengali and Odia have concrete profiles.
 * Retains the previously measured PCRE2 UTF|UCP letter/number boundaries;
 * combining marks remain non-word characters, not Java Unicode \w.
 */
internal class TaraTextFrontend(private val tables: Tables) {
    data class Tables(val encoder: Map<String,Int>,val decoder: List<String>,
                      val byteCodePoints: IntArray,val phones: Map<String,Int>,val pattern: String)
    private val bytes=tables.byteCodePoints.map { String(Character.toChars(it)) }
    private val reverse=tables.byteCodePoints.withIndex().associate { it.value to it.index }
    private val tokenizer=Regex(tables.pattern.replace("\\w","\\p{L}\\p{N}_").replace("\\d","\\p{Nd}"))
    init {
        require(bytes.size==256 && reverse.size==256 && tables.encoder.isNotEmpty())
        require(tables.encoder.values.all { it in 0 until 20000 } && tables.encoder.values.toSet().size==tables.encoder.size)
        require(tables.decoder.size in 3..10000 && tables.phones["~"]==1 && tables.phones["#"]==28)
        require(tables.phones.values.all { it in 0 until 112 })
    }

    internal fun pieces(text:String):List<String> {
        val result=mutableListOf<String>();var cursor=0
        for(match in tokenizer.findAll(text)) {
            if(match.range.first!=cursor) unsupported("Неполный разбор исходного текста")
            cursor=match.range.last+1;result+=match.value
        }
        if(cursor!=text.length) unsupported("Неполный разбор исходного текста")
        return result
    }

    fun encode(text: String,locale:String="en-IN"): IntArray {
        admit(text,locale)
        val rows=mutableListOf(1)
        val input=if(locale=="en-IN") markEnglishProseBoundaries(text) else text
        for(piece in pieces(input)) {
            val encoded=buildString {
                for(byte in piece.toByteArray(Charsets.UTF_8)) append(bytes[byte.toInt() and 255])
            }
            val pieces=encoded.map { it.toString() }.toMutableList()
            while(pieces.size>1) {
                var best=-1;var rank=Int.MAX_VALUE
                for(i in 0 until pieces.lastIndex) {
                    val candidate=tables.encoder[pieces[i]+pieces[i+1]] ?: continue
                    // Source rule: smallest rank, leftmost on a tie.
                    if(candidate<rank) { best=i;rank=candidate }
                }
                if(best<0) break
                pieces[best]=pieces[best]+pieces[best+1];pieces.removeAt(best+1)
            }
            for(piece in pieces) rows+=tables.encoder[piece] ?: unsupported("Нет исходного byte-token")
            if(rows.size>99) unsupported("Слишком много исходных токенов в одном фрагменте")
        }
        rows+=2;return rows.toIntArray()
    }

    fun phones(rows: List<Int>): IntArray {
        if(rows.isEmpty() || rows.last()!=2 || rows.size>100 || rows.dropLast(1).any { it !in 3 until tables.decoder.size })
            unsupported("Нейросеть не завершила фонетическую последовательность")
        val body=rows.dropLast(1).joinToString("") { tables.decoder[it] }
        val encoded=mutableListOf<Byte>()
        for(code in body.codePoints().toArray()) encoded+=(reverse[code] ?: unsupported("Нет исходного decoder byte-token")).toByte()
        val decoder=Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
        val raw=try { decoder.decode(ByteBuffer.wrap(encoded.toByteArray())).toString() }
            catch(_:java.nio.charset.CharacterCodingException) { unsupported("Неверная UTF-8 последовательность фонем") }
        // The actual selected original post is hyphen-xsampa, measured on
        // own model output. Empty separators aren't phonemes; # is retained.
        val symbols=raw.replace(" "," # ").replace("-"," ").split(' ').filter { it.isNotEmpty() }+"~"
        if(symbols.size !in 2..256) unsupported("Недопустимое число фонем")
        return symbols.map { tables.phones[it] ?: unsupported("Неподдержанная исходная фонема: $it") }.toIntArray()
    }

    companion object {
        private val punctuation="’‘“”«»–—…"
        // The shared Aman/Tara English graph sometimes spells the first word
        // after an attached period and repeats syllables. Its original BPE
        // already represents a following word with leading whitespace.
        // Limit that boundary hint to recognisable English prose starts after
        // a complete lowercase word. Do not edit the text routed by Android,
        // rewrite other locales or insert hints inside dotted tokens.
        private val englishProseJoin=Regex(
            """(?<=\s)[a-z]{3,}\.(?=(?:This|That|These|Those|There|I|He|She|We|They|You|The|An|A) +[A-Za-z])"""
        )
        private val englishDottedAbbreviations=setOf(
            "approx","ave","corp","dept","etc","fig","gen","inc","ltd","misc","mrs","prof","ref","rev","vol"
        )
        internal fun markEnglishProseBoundaries(text:String):String =
            englishProseJoin.replace(text) { match ->
                if(match.value.dropLast(1) in englishDottedAbbreviations) match.value else match.value+" "
            }
        private fun unsupported(reason: String): Nothing = throw SimoneTextFrontend.UnsupportedText("Tara: $reason")
        fun admit(text: String,locale:String="en-IN") {
            val script=when(locale) {
                "en-IN"->null
                "hi-IN","mr-IN"->'\u0900'..'\u097f'
                "gu-IN"->'\u0a80'..'\u0aff'
                "pa-IN"->'\u0a00'..'\u0a7f'
                "bn-IN"->'\u0980'..'\u09ff'
                "or-IN"->'\u0b00'..'\u0b7f'
                else->unsupported("Неподготовленный языковой профиль")
            }
            if(text.isBlank() || text.length>160 || text.none {
                    if(script!=null) it in script && Character.isLetter(it)
                    else it in 'A'..'Z' || it in 'a'..'z' })
                unsupported(when(locale) { "hi-IN"->"Нужен короткий фрагмент на хинди"
                    "mr-IN"->"Нужен короткий фрагмент на маратхи"
                    "gu-IN"->"Нужен короткий фрагмент на гуджарати"
                    "pa-IN"->"Нужен короткий фрагмент на панджаби (гурмукхи)"
                    "bn-IN"->"Нужен короткий фрагмент на бенгальском"
                    "or-IN"->"Нужен короткий фрагмент на одия"
                    else->"Нужен короткий английский фрагмент" })
            if(text.any { it.code !in 32..126 && it !in "\t\r\n" && it !in punctuation &&
                    !(script!=null && ((it in script && Character.isDefined(it)) || it in "\u0964\u0965")) })
                unsupported("Эта письменность ещё не проверена для Tara $locale")
        }
        fun boundedInputs(text: String): List<String> {
            val result=mutableListOf<String>();var start=0
            while(start<text.length) {
                while(start<text.length && text[start].isWhitespace()) start++
                if(start==text.length) break
                var end=minOf(start+160,text.length)
                if(end<text.length && !text[end].isWhitespace()) {
                    val boundary=(end-1 downTo start).firstOrNull { text[it].isWhitespace() }
                    // Preserve an oversized token for a typed text refusal,
                    // never truncate or repeatedly split the same word.
                    end=boundary ?: (end until text.length).firstOrNull { text[it].isWhitespace() } ?: text.length
                }
                result+=text.substring(start,end).trim();start=end
            }
            return result.ifEmpty { listOf(text) }
        }
    }
}
