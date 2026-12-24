package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test

class LuisaFrontendTest {
    @Test fun combinedPrivateBuildRetainsTheExistingEnglishBackend() {
        assertTrue(BuildConfig.OPENEVV_RESEARCH)
        assertTrue(EloquenceBackend.PROFILES.any {
            it.id=="openevv-enu-source-d3bd41d" && it.locale=="en-US"
        })
    }
    private val symbols=listOf("_","~","!","#",",",".","164",":",";","?","B","C","D","G","J","R","Y",
        "a","a:","b","d","e","e:","f","g","i","i:","j","k","l","m","n","o","o:","p","r","s","t","u","u:","w","x","z")
        .withIndex().associate { it.value to it.index }
    private fun w(begin:Int,end:Int,phon:String)=MauiBridge.SourceWord(4,begin,end,
        phon.toByteArray(Charsets.ISO_8859_1)+byteArrayOf(0))
    private fun chunk(text:String,vararg words:MauiBridge.SourceWord)=
        MauiBridge.SourceChunk(text.toByteArray(Charsets.UTF_8)+byteArrayOf(0),arrayOf(*words))

    @Test fun stressedVowelAfterConsonantMatchesOriginalSpanishSentence() {
        assertArrayEquals(intArrayOf(22,36,37,21,3,21,36,3,38,31,3,21,41,22,30,34,29,32,3,12,21,3,10,33,42,3,5,1),
            LuisaPhones.sourceChunkIds(chunk("este es un ejemplo de voz.",w(0,4,"\"es-te"),w(5,7,"es"),
                w(8,10,"un"),w(11,18,"e-\"xem-plo"),w(19,21,"De"),w(22,26,"\"Boz")),symbols))
        assertArrayEquals(intArrayOf(33,29,17,3,5,1),LuisaPhones.sourceChunkIds(chunk("hola.",w(0,5,"\"o-la")),symbols))
    }
    @Test fun attachedNativeBoundaryKeepsEverySpanishPhone() {
        fun packet(separator:String)=chunk("voz${separator}hola.",w(0,3,"\"Boz"),w(3+separator.length,8+separator.length,"\"o-la"))
        val expected=intArrayOf(10,33,42,3,33,29,17,3,5,1)
        assertArrayEquals(expected,LuisaPhones.sourceChunkIds(packet("_"),symbols))
        assertArrayEquals(expected,LuisaPhones.sourceChunkIds(packet(" "),symbols))
        for(invalid in listOf(packet("__"),packet("."),chunk("_voz.",w(1,5,"\"Boz")),chunk("voz_.",w(0,3,"\"Boz")))) {
            assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { LuisaPhones.sourceChunkIds(invalid,symbols) }
        }
    }
    @Test fun unknownOrIncompleteStressIsNotSilentlyDeleted() {
        for(value in listOf("\"B-oz","\"B","`Boz","\u0080","?","\"\"o"))
            assertThrows(SimoneTextFrontend.UnsupportedText::class.java) {
                LuisaPhones.sourceChunkIds(chunk("voz.",w(0,4,value)),symbols)
            }
    }
    @Test fun xanderLiveMauiBytesMatchBothOriginalEnzRows() {
        val xanderSymbols=listOf("_","~","!","#","$",",",".","130","145","146","161","163","164",":",";","?","@",
            "A","C","D","E","G","I","J","K","L","N","O","P","Q","R","S","T","U","Y","Z","^",
            "a","b","d","e","f","g","h","i","j","k","l","m","n","o","p","r","s","t","u","v","w","x","y","z")
            .withIndex().associate { it.value to it.index }
        assertArrayEquals(intArrayOf(43,20,47,27,3,6,1),LuisaPhones.sourceChunkIds(
            chunk("hello.",w(0,6,"hE-\"lO")),xanderSymbols,xander=true))
        assertArrayEquals(intArrayOf(19,22,53,3,22,60,3,4,3,56,59,53,3,53,37,48,28,25,3,6,1),
            LuisaPhones.sourceChunkIds(chunk("this is a voice sample.",w(0,4,"DIs"),w(5,7,"Iz"),w(8,9,"$"),
                w(10,15,"'vys"),w(16,23,"\"sam-PL")),xanderSymbols,xander=true))
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) {
            LuisaPhones.sourceChunkIds(chunk("hello.",w(0,6,"?")),xanderSymbols,xander=true)
        }
        fun boundary(separator:String)=chunk("voice${separator}hello.",w(0,5,"'vys"),
            w(5+separator.length,11+separator.length,"hE-\"lO"))
        val expected=intArrayOf(56,59,53,3,43,20,47,27,3,6,1)
        assertArrayEquals(expected,LuisaPhones.sourceChunkIds(boundary("_"),xanderSymbols,xander=true))
        assertArrayEquals(expected,LuisaPhones.sourceChunkIds(boundary(" "),xanderSymbols,xander=true))
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) {
            LuisaPhones.sourceChunkIds(boundary("__"),xanderSymbols,xander=true)
        }
        val p=SimoneBackend.XANDER
        assertEquals("en-ZA",p.locale); assertEquals(100,SettingRules.fixedPitch(p))
        assertEquals(SimoneBackend.SessionFamily.XANDER,SimoneBackend.sessionFamily(p))
        assertTrue(p.files.all { SimoneBackend.bundledAssetPath(p,it)=="xander1045/${it.name}" })
    }
    @Test fun exactProfileStaysExperimentalAndHasIndependentSession() {
        val profile=SimoneBackend.LUISA
        assertEquals("es-ES",profile.locale);assertEquals("Monica",profile.nativeName)
        assertEquals("siri-source-1011",profile.operatingPoint)
        assertEquals(Compatibility.EXPERIMENTAL,profile.compatibility)
        assertEquals(100,SettingRules.fixedPitch(profile))
        assertEquals(SimoneBackend.SessionFamily.LUISA,SimoneBackend.sessionFamily(profile))
        assertEquals("Hola. Este es un ejemplo de voz.",Profiles.sampleText(profile))
        assertTrue(profile.files.any { it.name=="clc_spe_cfg3.dat" })
        assertFalse(profile.files.any { "rur" in it.name || "helena" in it.name })
        for(file in profile.files) assertEquals("luisa1011/${file.name}",SimoneBackend.bundledAssetPath(profile,file))
    }
}
