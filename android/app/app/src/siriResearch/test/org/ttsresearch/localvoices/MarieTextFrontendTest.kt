package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test

class MarieTextFrontendTest {
    @Test fun plainFrenchAdmissionKeepsSentencesAndRefusesUnportedText() {
        val sentences=MarieTextFrontend.sentences("Bonjour. Ceci est un exemple de voix.")
        assertEquals(listOf("bonjour"),sentences[0].words)
        assertEquals(listOf("ceci","est","un","exemple","de","voix"),sentences[1].words)
        assertEquals(listOf("bonjour.","ceci est un exemple de voix."),MarieTextFrontend.boundedInputs("Bonjour. Ceci est un exemple de voix."))
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { MarieTextFrontend.sentences("Bonjour 42.") }
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { MarieTextFrontend.sentences("Bonjour Привет.") }
    }
    @Test fun orderedConditionalRulesPreserveLiaisonInsteadOfErasingMarks() {
        // Synthetic rule set checks only mechanics. It is NOT evidence that
        // all107 original ICU patterns match Android's regex implementation.
        val rules=MutableList(107) { listOf("(?!)","") }
        rules[0]=listOf("\\{DT\\}.*\\{NN\\}","▶︎ n ## ▶︎","## n")
        rules[1]=listOf("▶︎ z(?= ## sil)","")
        val frontend=MarieTextFrontend(mapOf("~" to 1,"#" to 3,"." to 5,"9~" to 8,"n" to 39,"E" to 15,"v" to 48,"w" to 49,"a" to 24),rules)
        assertArrayEquals(intArrayOf(8,3,39,15,3,5,1),frontend.phones(
            MarieTextFrontend.Sentence(listOf("un","exemple"),"."),listOf("DT","NN"),listOf(listOf("9~","▶︎","n"),listOf("▶︎","E"))))
        assertArrayEquals(intArrayOf(48,49,24,3,5,1),frontend.phones(
            MarieTextFrontend.Sentence(listOf("voix"),"."),listOf("NN"),listOf(listOf("v","w","a","▶︎","z"))))
    }
    @Test fun inlinePunctuationRetainsSourceIdsWithoutAddingSentenceEOS() {
        val text="Bonjour, ceci est un exemple; voici la voix: elle parle."
        val sentence=MarieTextFrontend.sentences(text).single()
        assertEquals(listOf("bonjour",",","ceci","est","un","exemple",";","voici","la","voix",":","elle","parle"),sentence.words)
        assertEquals(text.lowercase().replace(",", " ,").replace(";", " ;").replace(":", " :"),MarieTextFrontend.boundedInputs(text).single())
        val rules=List(107) { listOf("(?!)","") }
        val frontend=MarieTextFrontend(mapOf("~" to 1,"#" to 3,"." to 5,"," to 4,":" to 9,";" to 10,"b" to 26),rules)
        val sample=MarieTextFrontend.Sentence(listOf("bonjour",",","voix",":","ceci",";","parle"),".")
        val raw=sample.words.map { if(MarieTextFrontend.isInlinePunctuation(it)) listOf("sil") else listOf("b") }
        assertArrayEquals(intArrayOf(26,3,4,26,3,9,26,3,10,26,3,5,1),frontend.phones(sample,List(7) { "NN" },raw))
    }
    @Test fun smartApostrophePreservesPinnedSourceSymbol() {
        val sentences=MarieTextFrontend.sentences("C’est l’été.")
        assertEquals(listOf("c’est","l’été"),sentences.single().words)
        assertEquals("c’est l’été.",MarieTextFrontend.boundedInputs("C’est l’été.").single())
    }
    @Test fun exactPrivateProfileAndFixedPitchDoNotReplaceFrenchDefaults() {
        val profile=SimoneBackend.MARIE
        assertEquals("fr-FR",profile.locale)
        assertEquals(Compatibility.EXPERIMENTAL,profile.compatibility)
        assertEquals(100,SettingRules.fixedPitch(profile))
        assertEquals("Bonjour. Ceci est un exemple de voix.",Profiles.sampleText(profile))
        assertEquals(SimoneBackend.SessionFamily.MARIE,SimoneBackend.sessionFamily(profile))
        assertEquals("marie1076",SimoneBackend.assetDirectory(profile))
        assertTrue(profile.files.any { it.name=="pos-model" && it.bytes==6_822_166L })
    }
}
