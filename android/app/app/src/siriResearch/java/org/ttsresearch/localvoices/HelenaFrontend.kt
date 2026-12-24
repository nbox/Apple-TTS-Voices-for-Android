package org.ttsresearch.localvoices

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** Only Helena1068 German source CLC, not the Russian/French frontend.
 * Source eyrie deletes lexical '?'; source stress/syllable notation is not
 * punctuation. Extended PHON bytes address decimal keys such as "129".
 * Both observed source sentences match the preserved original neural IDs.
 */
internal object HelenaPhones {
    fun sourceChunkIds(chunk:MauiBridge.SourceChunk,symbols:Map<String,Int>):IntArray {
        check(symbols.size==76 && symbols.values.toSet()==(0..75).toSet() &&
            symbols["~"]==1 && symbols["#"]==3 && symbols["."]==6) {
            "Pinned Helena1068 vocabulary changed"
        }
        val raw=chunk.normalized
        check(raw.size in 2..512 && raw.last()==0.toByte() && raw.dropLast(1).none { it==0.toByte() }) {
            "Invalid owned German normalized text"
        }
        val text=raw.copyOf(raw.size-1)
        Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(text))
        fun boundary(index:Int)=index==text.size || (text[index].toInt() and 0xc0)!=0x80
        check(chunk.words.size in 1..64 && chunk.words.all {
            it.begin>=0 && it.end>=it.begin && it.end<=text.size && boundary(it.begin) && boundary(it.end)
        }) { "German source spans must address complete UTF-8 bytes, not UTF-16 characters" }
        if(chunk.words.any { it.kind !in listOf(4,5,15) })
            throw SimoneTextFrontend.UnsupportedText("Helena: исходное событие пока не поддерживается")
        check(chunk.words.filter { it.kind!=4 }.all { it.phon.isEmpty() }) {
            "German wrapper unexpectedly contains lexical phones"
        }
        val lexical=chunk.words.filter { it.kind==4 }
        if(lexical.size !in 1..50 || text.last().toInt()!='.'.code)
            throw SimoneTextFrontend.UnsupportedText("Helena: требуется завершённое простое предложение")
        val ids=mutableListOf<Int>();var end=0
        for((index,word) in lexical.withIndex()) {
            check(word.begin>=end) { "Overlapping German lexical source spans" }
            // Live Helena CLC returns a single '_' byte between complete
            // lexical records for an attached sentence boundary. The phoneme
            // IDs still come from those records, joined by the existing '#'.
            val nativeWordSeparator=index>0 && lexical[index-1].begin<end && word.begin<word.end &&
                word.begin-end==1 && text[end].toInt()=='_'.code
            if(!nativeWordSeparator && (end until word.begin).any { text[it].toInt() !in listOf(9,10,13,32) })
                throw SimoneTextFrontend.UnsupportedText("Helena: неподдержанная вставка между словами")
            check(word.phon.size in 2..256 && word.phon.last()==0.toByte() &&
                word.phon.dropLast(1).none { it==0.toByte() }) { "Malformed owned German PHON field" }
            val phones=mutableListOf<Int>()
            for(value in word.phon.dropLast(1)) {
                val code=value.toInt() and 255
                if(code in listOf(34,96,45)) continue // Confirmed stress/syllable notation.
                if(code==63) continue // This source eyrie's deleted-phone '?', not sentence '?'.
                val symbol=if(code<128) code.toChar().toString() else code.toString()
                val id=symbols[symbol]
                if(id==null || symbol in setOf("_","~","#","!","?",",",".",":",";"))
                    throw SimoneTextFrontend.UnsupportedText("Helena: нет исходной фонемы $code")
                phones+=id
            }
            if(phones.isEmpty()) throw SimoneTextFrontend.UnsupportedText("Helena: слово не содержит произносимых фонем")
            ids+=phones;ids+=3;end=word.end
        }
        if((end until text.size).any { text[it].toInt() !in listOf(9,10,13,32,46) })
            throw SimoneTextFrontend.UnsupportedText("Helena: неподдержанный хвост исходного предложения")
        ids+=6;ids+=1
        if(ids.size>256) throw SimoneTextFrontend.UnsupportedText("Helena: сократите звуковой фрагмент")
        return ids.toIntArray()
    }
}
