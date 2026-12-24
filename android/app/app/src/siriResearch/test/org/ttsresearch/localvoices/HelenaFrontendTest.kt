package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test

class HelenaFrontendTest {
    @Test fun profileUsesExactGermanFrontendAndIndependentSession() {
        val profile=SimoneBackend.HELENA
        assertEquals("de-DE",profile.locale)
        assertEquals("Helena",profile.nativeName)
        assertEquals("siri-source-1068",profile.operatingPoint)
        assertEquals(100,SettingRules.fixedPitch(profile))
        assertEquals(SimoneBackend.SessionFamily.HELENA,SimoneBackend.sessionFamily(profile))
        assertEquals("Hallo. Dies ist ein Beispiel für eine Stimme.",Profiles.sampleText(profile))
        assertTrue(profile.files.any { it.name=="clc_ged_cfg4.dat" })
        assertFalse(profile.files.any { "rur" in it.name || "marie" in it.name })
        for(file in profile.files) assertEquals("helena1068/${file.name}",SimoneBackend.bundledAssetPath(profile,file))
    }
    // Exact source1068 gryphon.cfg order, not another voice's numerical IDs.
    private val symbols=(listOf("_","~","!","#",'$'.toString(),",",".")+
        listOf(129,130,131,132,135,136,137,139,140,142,145,148,152,154,161,163,165).map(Int::toString)+
        listOf(":",";","?","@","A","C","D","E","F","G","I","J","K","L","M","N","O","P","Q",
            "R","S","T","U","V","Y","Z","^")+('a'..'z').filter { it!='c' }.map(Char::toString))
        .withIndex().associate { it.value to it.index }
    private fun p(value:String)=value.toByteArray(Charsets.ISO_8859_1)+byteArrayOf(0)
    private fun w(begin:Int,end:Int,value:String)=MauiBridge.SourceWord(4,begin,end,p(value))
    private fun chunk(text:String,vararg words:MauiBridge.SourceWord)=
        MauiBridge.SourceChunk(text.toByteArray(Charsets.UTF_8)+byteArrayOf(0),arrayOf(*words))

    @Test fun halloMatchesOriginalGermanNeuralIds() {
        assertEquals(76,symbols.size)
        assertArrayEquals(intArrayOf(57,28,61,64,3,6,1),HelenaPhones.sourceChunkIds(
            chunk("hallo.",w(0,6,"hA-\"lo")),symbols))
    }
    @Test fun germanGlottalExtendedPhonesAndUtf8SpansMatchOriginalSentence() {
        val native=chunk("dies ist ein beispiel für eine stimme.",
            w(0,4,"\"dis"),w(5,8,"?Ist"),w(9,12,"?Jn"),w(13,21,"\"bJ-`Spil"),
            w(22,26,"f\u0081q"),w(27,31,"?J-n\u0024"),w(32,39,"\"StI-m\u0024"))
        assertArrayEquals(intArrayOf(53,58,68,3,34,68,69,3,35,63,3,52,35,44,65,58,61,3,
            55,7,66,3,35,63,4,3,44,69,34,62,4,3,6,1),HelenaPhones.sourceChunkIds(native,symbols))
    }
    @Test fun attachedNativeBoundaryKeepsGermanWordsAndByteSpans() {
        fun packet(separator:String)=chunk("für${separator}hallo.",w(0,4,"f\u0081q"),w(4+separator.length,10+separator.length,"hA-\"lo"))
        val expected=intArrayOf(55,7,66,3,57,28,61,64,3,6,1)
        assertArrayEquals(expected,HelenaPhones.sourceChunkIds(packet("_"),symbols))
        assertArrayEquals(expected,HelenaPhones.sourceChunkIds(packet(" "),symbols))
        for (invalid in listOf(packet("__"),packet("._"),chunk("_hallo.",w(1,7,"hA-\"lo")),
                chunk("für _ .",w(0,4,"f\u0081q")))) {
            assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { HelenaPhones.sourceChunkIds(invalid,symbols) }
        }
    }
    @Test fun unknownOrEmptyPhonesAreNotSilentlyReplaced() {
        for(value in listOf("\u0080","?","\\TQ\\a"))
            assertThrows(SimoneTextFrontend.UnsupportedText::class.java) {
                HelenaPhones.sourceChunkIds(chunk("a.",w(0,2,value)),symbols)
            }
    }
}
