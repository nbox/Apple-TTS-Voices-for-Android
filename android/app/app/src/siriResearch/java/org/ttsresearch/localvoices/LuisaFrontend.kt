package org.ttsresearch.localvoices

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** Exact Luisa1011 Spanish CLC PHON -> own43-phone IDs. The source eyrie
 * strs/vwls lists a,o,u,i,e; quote marks primary stress in its syllable and
 * colon is the neural stressed-vowel suffix. Both saved original views agree.
 * No phrase dictionary, German annotation deletion or Monica waveform.
 */
internal object LuisaPhones {
    fun sourceChunkIds(chunk:MauiBridge.SourceChunk,symbols:Map<String,Int>,francesca:Boolean=false,oren:Boolean=false,minji:Boolean=false,xander:Boolean=false):IntArray {
        check(listOf(francesca,oren,minji,xander).count { it }<=1)
        val count=if(xander)61 else if(minji)44 else if(oren)69 else if(francesca)65 else 43
        val period=if(minji || xander)6 else if(oren)4 else if(francesca)6 else 5
        val voice=if(xander)"Xander" else if(minji)"Minji" else if(oren)"Oren" else if(francesca)"Francesca" else "Luisa"
        val lexicalKind=if(oren || minji)9 else 4
        val vowels=if(minji || xander)emptySet() else if(francesca)setOf("a","e","i","o","u","E","O") else setOf("a","e","i","o","u")
        check(symbols.size==count && symbols.values.toSet()==(0 until count).toSet() &&
            symbols["~"]==1 && symbols["#"]==3 && symbols[if(oren)"," else "."]==period &&
            vowels.all { it in symbols && "$it:" in symbols }) {
            "Pinned $voice vocabulary changed"
        }
        val raw=chunk.normalized
        check(raw.size in 2..512 && raw.last()==0.toByte() && raw.dropLast(1).none { it==0.toByte() }) {
            "Invalid owned Spanish normalized text"
        }
        val text=raw.copyOf(raw.size-1)
        Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(text))
        fun boundary(i:Int)=i==text.size || (text[i].toInt() and 0xc0)!=0x80
        check(chunk.words.size in 1..64 && chunk.words.all {
            it.begin>=0 && it.end>=it.begin && it.end<=text.size && boundary(it.begin) && boundary(it.end)
        }) { "Spanish spans must address complete UTF-8 bytes" }
        if(chunk.words.any { it.kind !in listOf(lexicalKind,5,15) })
            throw SimoneTextFrontend.UnsupportedText("$voice: исходное событие пока не поддерживается")
        check(chunk.words.filter { it.kind!=lexicalKind }.all { it.phon.isEmpty() }) {
            "Spanish wrapper unexpectedly contains lexical phones"
        }
        val lexical=chunk.words.filter { it.kind==lexicalKind }
        if(lexical.size !in 1..50 || text.last().toInt()!=(if(oren)','.code else '.'.code))
            throw SimoneTextFrontend.UnsupportedText("$voice: требуется завершённое простое предложение")
        fun refused():Nothing=throw SimoneTextFrontend.UnsupportedText("$voice: неподдержанная исходная фонетика")
        val ids=mutableListOf<Int>();var end=0
        for(word in lexical) {
            check(word.begin>=end) { "Overlapping Spanish source spans" }
            if((end until word.begin).any { text[it].toInt() !in listOf(9,10,13,32) }) refused()
            check(word.phon.size in 2..256 && word.phon.last()==0.toByte() &&
                word.phon.dropLast(1).none { it==0.toByte() }) { "Malformed owned Spanish PHON field" }
            var pending=false;var phones=0
            for(value in word.phon.dropLast(1)) {
                val code=value.toInt() and 255
                // Native ENZ stress and syllable delimiters have no neural suffix.
                // Both known source PHON rows match the original neural IDs.
                if(xander && (code==34 || code==39 || code==45)) continue
                if(minji && code==39) continue // Source syllable annotation; no neural stress suffix.
                if(code==34) { if(pending) refused();pending=true;continue }
                if(code==45) { if(pending) refused();continue }
                var symbol=if(code<128) code.toChar().toString() else code.toString()
                if(pending && symbol in vowels) { symbol+=":";pending=false }
                val id=symbols[symbol]
                if(id==null || symbol in setOf("_","~","!","#",",",".",":",";","?")) refused()
                ids+=id;phones++
            }
            if(pending || phones==0) refused()
            ids+=3;end=word.end
        }
        if((end until text.size).any { text[it].toInt() !in listOf(9,10,13,32,if(oren)44 else 46) }) refused()
        ids+=period;ids+=1
        if(ids.size>256) throw SimoneTextFrontend.UnsupportedText("$voice: сократите звуковой фрагмент")
        return ids.toIntArray()
    }
}
