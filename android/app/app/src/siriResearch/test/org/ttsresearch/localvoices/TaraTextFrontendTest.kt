package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test

class TaraTextFrontendTest {
    private fun byteMap():IntArray {
        val base=(33..126).toList()+(161..172).toList()+(174..255).toList()
        val map=base.associateWith { it }.toMutableMap();var extra=0
        for(byte in 0..255) if(byte !in map) map[byte]=256+extra++
        return IntArray(256) { map.getValue(it) }
    }
    private fun tables(rows:Map<String,Int>,labels:List<String> = listOf("PAD","BOS","EOS")) =
        TaraTextFrontend.Tables(rows,labels,byteMap(),mapOf("h" to 72,"E" to 39,"l" to 78,"@U" to 37,"#" to 28,"." to 30,"~" to 1),
            "'s|'t|'re|'ve|'m|'ll|'d| ?[\\w\\-\\:\\^]+| ?\\d+| ?[^\\s\\w\\d]+|\\s+(?!\\S)|\\s+")
    @Test fun bbpeUsesSmallestRankAndLeftmostOverlappingMerge() {
        val ranked=TaraTextFrontend(tables(mapOf("a" to 10,"b" to 11,"c" to 12,"ab" to 20,"bc" to 5)))
        assertArrayEquals(intArrayOf(1,10,5,2),ranked.encode("abc"))
        val overlapping=TaraTextFrontend(tables(mapOf("a" to 8,"aa" to 4)))
        assertArrayEquals(intArrayOf(1,4,8,2),overlapping.encode("aaa"))
    }
    @Test fun englishProsePreservesEveryWordAndModelsTheExistingSpacedBoundary() {
        assertEquals("This is a voice. This is a test.",
            TaraTextFrontend.markEnglishProseBoundaries("This is a voice.This is a test."))
        assertEquals("A dog is here. A cat is here. There is one more.",
            TaraTextFrontend.markEnglishProseBoundaries("A dog is here.A cat is here.There is one more."))
        val frontend=TaraTextFrontend(tables(mapOf(
            "." to 3,"o" to 4,"n" to 5,"e" to 6,"t" to 7,"w" to 8,
            "T" to 9,"h" to 10,"i" to 11,"s" to 12,"Ġ" to 13,"ĠT" to 14,
            "ĠThis" to 15,"Ġi" to 16,"Ġt" to 17)))
        val attached="one two.This is one."
        val separated="one two. This is one."
        assertArrayEquals(frontend.encode(separated),frontend.encode(attached))
        assertEquals(listOf("one"," two",".","This"," is"," one","."),frontend.pieces(attached))
    }
    @Test fun englishProseHintDoesNotRewriteAmbiguousDottedTokens() {
        for(text in listOf(
                "This is a voice. This is a test.",
                "Use 3.14.The next cue starts.",
                "Use v1.2.3.The next cue starts.",
                "Meet Dr.Smith at noon.",
                "Read etc.This is a note.",
                "Visit https://example.This is a test.",
                "Visit www.example.This is a test.",
                "Mail a.test@example.This is a test.",
                "Use docs.example.com now.",
                "Use org.example.This class.",
                "Use file.It is text.",
                "Visit example.This",
                "This is a voice...This is a test."
            )) {
            assertEquals(text,TaraTextFrontend.markEnglishProseBoundaries(text))
        }
    }
    @Test fun decoderBytesUseActualPostAndPreserveWordMarkers() {
        val frontend=TaraTextFrontend(tables(mapOf("a" to 3),listOf("PAD","BOS","EOS","h-E","Ġ","l-@U","Ġ.")))
        assertArrayEquals(intArrayOf(72,39,28,78,37,28,30,1),frontend.phones(listOf(3,4,5,6,2)))
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { frontend.phones(listOf(3,4,5)) }
    }
    @Test fun admissionDoesNotDropUnsupportedTextAndChunkingKeepsWords() {
        TaraTextFrontend.admit("Hello, world. This is a voice sample.")
        TaraTextFrontend.admit("It’s a voice sample.")
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit("Привет") }
        val text="This is a voice sample. ".repeat(18).trim()
        val chunks=TaraTextFrontend.boundedInputs(text)
        assertTrue(chunks.all { it.length<=160 });assertEquals(text,chunks.joinToString(" "))
        val long="a".repeat(170)
        assertEquals(listOf(long),TaraTextFrontend.boundedInputs(long))
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit(long) }
    }
    @Test fun devanagariCombiningMarksKeepMeasuredNativeTokenBoundaries() {
        val frontend=TaraTextFrontend(tables(mapOf("a" to 3)))
        // Native Tara PCRE2 UTF|UCP output, not guessed Unicode Java \w.
        assertEquals(listOf("नमस","्","त","े"," द","ु","न","ि","य","ा।",
            " यह"," एक"," नम","ू","न","ा"," ह","ै।"),frontend.pieces("नमस्ते दुनिया। यह एक नमूना है।"))
        assertEquals(listOf("Hello",","," world","."," This"," is"," a"," voice"," sample","."),
            frontend.pieces("Hello, world. This is a voice sample."))
    }
    @Test fun hindiAdmissionRequiresItsOwnScriptWithoutWideningEnglish() {
        val text="नमस्ते दुनिया। यह एक नमूना है।"
        TaraTextFrontend.admit(text,"hi-IN")
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit(text,"en-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit("English only","hi-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit("नमस्ते Привет","hi-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit(text,"bn-IN") }
    }
    @Test fun marathiUsesTheExplicitProfileAndMeasuredDevanagariBoundaries() {
        val text="नमस्कार. हा मराठी आवाजाचा नमुना आहे."
        val frontend=TaraTextFrontend(tables(mapOf("a" to 3)))
        assertEquals(listOf("नमस","्","क","ा","र","."," ह","ा"," मर","ा","ठ","ी",
            " आव","ा","ज","ा","च","ा"," नम","ु","न","ा"," आह","े."),frontend.pieces(text))
        TaraTextFrontend.admit(text,"mr-IN")
        assertEquals(listOf(Segment("mr-IN",text)),ScriptRouter.split(text,"mr-IN"))
        Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        assertEquals("mr-IN",Profiles.all.single { it.id==Tara1029Profile.MARATHI.id }.locale)
        assertEquals(text,Profiles.sampleText(Tara1029Profile.MARATHI))
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit(text,"gu-IN") }
    }
    @Test fun punjabiPreservesMeasuredGurmukhiBoundariesAndCommonDanda() {
        val text="ਸਤ ਸ੍ਰੀ ਅਕਾਲ। ਇਹ ਪੰਜਾਬੀ ਆਵਾਜ਼ ਦਾ ਨਮੂਨਾ ਹੈ।"
        val frontend=TaraTextFrontend(tables(mapOf("a" to 3)))
        assertEquals(listOf("ਸਤ"," ਸ","੍","ਰ","ੀ"," ਅਕ","ਾ","ਲ","।"," ਇਹ",
            " ਪ","ੰ","ਜ","ਾ","ਬ","ੀ"," ਆਵ","ਾ","ਜ","਼"," ਦ","ਾ"," ਨਮ","ੂ","ਨ","ਾ"," ਹ","ੈ।"),frontend.pieces(text))
        TaraTextFrontend.admit(text,"pa-IN")
        assertEquals(listOf(Segment("pa-IN",text)),ScriptRouter.split(text,"pa-IN"))
        assertEquals(text,Profiles.sampleText(Tara1029Profile.PUNJABI))
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit(text,"gu-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit("ਇਹ اردو","pa-IN") }
    }
    @Test fun newTaraLocalesHaveAdmissibleLocalizedNoticesWithoutChangingRecovery() {
        for(tag in listOf("hi-IN","mr-IN","gu-IN","pa-IN","bn-IN","or-IN")) {
            TaraTextFrontend.admit(ForeignTextPolicy.textNotice(tag),tag)
            TaraTextFrontend.admit(ForeignTextPolicy.notice(tag),tag)
        }
    }
    @Test fun gujaratiKeepsItsMeasuredNativeBoundariesAndAdmission() {
        val text="નમસ્તે દુનિયા. આ અવાજનો નમૂનો છે."
        val frontend=TaraTextFrontend(tables(mapOf("a" to 3)))
        assertEquals(listOf("નમસ","્","ત","ે"," દ","ુ","ન","િ","ય","ા.",
            " આ"," અવ","ા","જન","ો"," નમ","ૂ","ન","ો"," છ","ે."),frontend.pieces(text))
        TaraTextFrontend.admit(text,"gu-IN")
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit(text,"hi-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit(text,"en-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit("English only","gu-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit("નમસ્તે नमस्ते","gu-IN") }
    }
    @Test fun bengaliAdmissionUsesOnlyTheDeclaredScriptAndExistingRoute() {
        val text="নমস্কার। এটি বাংলা কণ্ঠের নমুনা।"
        TaraTextFrontend.admit(text,"bn-IN")
        assertEquals(listOf(text),TaraTextFrontend.boundedInputs(text))
        assertEquals(listOf(Segment("bn-IN",text)),ScriptRouter.split(text,"bn-IN"))
        assertEquals(text,Profiles.sampleText(Tara1029Profile.BENGALI))
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit(text,"en-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit("English only","bn-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit("নমস্কার Привет","bn-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit("নমস্কার नमस्ते","bn-IN") }
    }
    @Test fun odiaUsesItsDeclaredScriptWithoutGuessingAnotherIndicLanguage() {
        val text="ନମସ୍କାର। ଏହା ଓଡ଼ିଆ କଣ୍ଠର ନମୁନା।"
        TaraTextFrontend.admit(text,"or-IN")
        assertEquals(listOf(text),TaraTextFrontend.boundedInputs(text))
        assertEquals(listOf(Segment("or-IN",text)),ScriptRouter.split(text,"or-IN"))
        assertEquals(text,Profiles.sampleText(Tara1029Profile.ODIA))
        assertThrows(IllegalArgumentException::class.java) { ScriptRouter.split(text,"bn-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit(text,"bn-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit("English only","or-IN") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { TaraTextFrontend.admit("ନମସ୍କାର नमस्ते","or-IN") }
    }
}
