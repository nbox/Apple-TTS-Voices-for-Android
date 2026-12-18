package org.ttsresearch.localvoices

import java.text.Normalizer
import java.util.Locale
import java.util.regex.Pattern

/** Concrete bounded-French admission and source liaison, not full Hydra.
 * The complete original rule data and POS model are loaded from the exact pack;
 * no prerecorded phones, sample-word grammar or other voice's frontend.
 */
internal class MarieTextFrontend(private val phoneMap:Map<String,Int>,sourceRules:List<List<String>>) {
    data class Sentence(val words:List<String>,val ending:String)
    private data class Rule(val condition:Pattern?,val pattern:Pattern,val replacement:String)
    private val rules=sourceRules.map { fields ->
        require(fields.size in 2..3)
        Rule(if(fields.size==3) Pattern.compile(fields[0]) else null,
            Pattern.compile(fields[fields.size-2]),fields.last())
    }
    init {
        require(rules.size==107 && phoneMap["~"]==1 && phoneMap["#"]==3 && phoneMap["."]==5)
        require(phoneMap.values.all { it in 0..51 })
    }

    /** Mutates only derived per-request phones, never the dictionary/models.
     * Ordered two-word frames are the same component used in the accepted
     * local sentence. Full native phrase-boundary metadata is not claimed.
     */
    fun phones(sentence:Sentence,tags:List<String>,raw:List<List<String>>):IntArray {
        require(sentence.words.size==tags.size && tags.size==raw.size && raw.all { it.size in 1..64 })
        val phones=raw.map { it.toMutableList() }.toMutableList()
        for(index in sentence.words.indices) {
            val next=sentence.words.getOrNull(index+1).orEmpty()
            val right=phones.getOrNull(index+1) ?: listOf("sil")
            var frame="${sentence.words[index]}{${tags[index]}} $next{${tags.getOrNull(index+1) ?: "UNK"}} |"+
                phones[index].joinToString(" ")+" ## "+right.joinToString(" ")+"|"
            for(rule in rules) {
                if(rule.condition!=null && !rule.condition.matcher(frame).find()) continue
                frame=rule.pattern.matcher(frame).replaceAll(rule.replacement)
                check(frame.length<=8192) { "Marie source rewrite exceeds bounded frame" }
            }
            check(frame.count { it=='|' }==2) { "Marie rule changed frame delimiter" }
            val body=frame.substringAfter('|').substringBefore('|').split("##")
            check(body.size==2) { "Marie rule changed inter-word marker" }
            fun fields(text:String)=text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.toMutableList()
            phones[index]=fields(body[0])
            if(index+1<phones.size) phones[index+1]=fields(body[1])
        }
        val result=mutableListOf<Int>()
        for((index,word) in phones.withIndex()) {
            if(isInlinePunctuation(sentence.words[index])) {
                // Source pronounce has no lexical phones on a punctuation
                // token; the amend formatter uses sil in that context.
                // Its configured acoustic punctuation ID is retained here.
                result+=phoneMap.getValue(sentence.words[index])
                continue
            }
            for(symbol in word) {
                if(symbol in setOf("▶︎","◀︎")) unsupported("Не завершена обработка liaison")
                if(symbol=="." || symbol=="-") continue // source syllable, not sentence punctuation
                result+=phoneMap[symbol] ?: unsupported("Нет исходной фонемы $symbol")
            }
            result+=phoneMap.getValue("#")
        }
        result+=phoneMap[sentence.ending] ?: unsupported("Неизвестное окончание предложения")
        result+=phoneMap.getValue("~")
        if(result.size !in 3..64) unsupported("Сократите французский фрагмент")
        return result.toIntArray()
    }

    companion object {
        private val tokens=Regex("[\\p{L}]+(?:['’][\\p{L}]+)*|[.!?,:;]")
        fun isInlinePunctuation(token:String)=token in setOf(",",":",";")
        private fun unsupported(reason:String):Nothing=throw SimoneTextFrontend.UnsupportedText("Marie: $reason")
        fun sentences(text:String):List<Sentence> {
            if(text.isBlank() || text.length>500) unsupported("Нужен короткий французский текст")
            // Marie's pinned source table has distinct entries for ASCII '''
            // and U+2019. Preserve both; folding smart apostrophes would send
            // a source token through the wrong embedding and is not normalization.
            val value=Normalizer.normalize(text,Normalizer.Form.NFC).lowercase(Locale.ROOT)
            if(value.codePoints().anyMatch { Character.isLetter(it) && Character.UnicodeScript.of(it)!=Character.UnicodeScript.LATIN })
                unsupported("Нужна латинская письменность французского языка")
            var cursor=0;val words=mutableListOf<String>();val result=mutableListOf<Sentence>()
            for(match in tokens.findAll(value)) {
                if(value.substring(cursor,match.range.first).any { !it.isWhitespace() }) unsupported("Этот тип текста ещё не перенесён")
                cursor=match.range.last+1
                if(match.value in listOf(".","!","?")) {
                    if(words.isNotEmpty()) { result+=Sentence(words.toList(),match.value);words.clear() }
                } else {
                    if(isInlinePunctuation(match.value) && (words.isEmpty() || isInlinePunctuation(words.last())))
                        unsupported("Этот контекст пунктуации ещё не перенесён")
                    words+=match.value
                }
                if(words.size>32 || words.any { it.codePointCount(0,it.length)>64 }) unsupported("Слишком длинное предложение")
            }
            if(value.substring(cursor).any { !it.isWhitespace() }) unsupported("Этот тип текста ещё не перенесён")
            if(words.isNotEmpty()) result+=Sentence(words.toList(),".")
            if(result.isEmpty()) unsupported("В тексте нет слов")
            return result
        }
        fun boundedInputs(text:String):List<String> = sentences(text).map { it.words.joinToString(" ")+it.ending }
    }
}
