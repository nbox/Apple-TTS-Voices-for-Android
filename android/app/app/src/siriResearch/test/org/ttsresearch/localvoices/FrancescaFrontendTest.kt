package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test

class FrancescaFrontendTest {
    private val symbols=(listOf("_","~","!","#","$",",",".","165","21",":",";","?","B","C","D",
        "E","E:","F","G","H","K","L","M","N","O","O:","P","Q","R","S","T","V","X","Y","Z",
        "a","a:","b","c","d","e","e:","f","g","h","i","i:","j","k","l","m","n","o","o:",
        "p","q","r","s","t","u","u:","v","w","x","z")).withIndex().associate { it.value to it.index }
    private fun word(kind:Int,begin:Int,end:Int,phon:String)=MauiBridge.SourceWord(kind,begin,end,
        phon.toByteArray(Charsets.ISO_8859_1)+byteArrayOf(0))
    private fun packet(text:String,vararg words:MauiBridge.SourceWord)=
        MauiBridge.SourceChunk(text.toByteArray(Charsets.UTF_8)+byteArrayOf(0),arrayOf(*words))
    private fun decode(chunk:MauiBridge.SourceChunk)=LuisaPhones.sourceChunkIds(chunk,symbols,francesca=true)

    @Test fun oneNativeSeparatorKeepsBothItalianWords() {
        fun pair(gap:String)=packet("voce${gap}prova.",word(4,0,4,"\"voCe"),word(4,4+gap.length,10+gap.length,"\"prO-va"))
        val ids=intArrayOf(61,53,13,40,3,54,56,25,61,35,3,6,1)
        assertArrayEquals(ids,decode(pair("_")))
        assertArrayEquals(ids,decode(pair(" ")))
        for (invalid in listOf(pair("__"),pair("._"),packet("_voce.",word(4,1,6,"\"voCe")),
                packet("voce_.",word(4,0,4,"\"voCe")))) {
            assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { decode(invalid) }
        }
    }

    @Test fun italianKind9IsAnOwnedLexicalWordNotADiscardedMarker() {
        fun phrase(kind:Int,phon:String="\"pwO")=packet("non puo parlare.",
            word(4,0,3,"non"),word(kind,4,7,phon),word(4,8,16,"par-\"la-re"))
        val ids=intArrayOf(51,52,51,3,54,62,25,3,54,35,56,49,36,56,40,3,6,1)
        assertArrayEquals(ids,decode(phrase(9)))
        assertArrayEquals(ids,decode(phrase(4)))
        assertThrows(IllegalStateException::class.java) { decode(phrase(9,"")) }
        assertThrows(IllegalStateException::class.java) { decode(packet("puo.",word(9,0,0,"pwO"))) }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { decode(phrase(11)) }
    }
}
