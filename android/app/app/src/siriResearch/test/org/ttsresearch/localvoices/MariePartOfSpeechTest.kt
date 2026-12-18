package org.ttsresearch.localvoices

import java.io.File
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class MariePartOfSpeechTest {
    private fun model():MariePartOfSpeech {
        // Private test input is never checked in or packaged by this test.
        val file=File(System.getProperty("localVoicesResearchRoot", "../../../.private"), "backend-candidates/siri-simone-1276/marie1076-pos-model")
        assumeTrue("Private original Marie POS data not available",file.isFile)
        return MariePartOfSpeech(file.readBytes())
    }
    @Test fun integerScoresAndTagsMatchPreservedSourceComponent() {
        val source=model()
        val first=source.tags(listOf("bonjour")).single()
        assertEquals("NN",first.label)
        assertEquals(7_078_657,checkNotNull(first.scores)[48])
        val sentence=source.tags(listOf("ceci","est","un","exemple","de","voix"))
        assertEquals(listOf("PRPD","VBP","DT","NN","IN","NN"),sentence.map { it.label })
        assertEquals(8_431_550,checkNotNull(sentence[0].scores)[64])
        assertEquals(11_291_749,checkNotNull(sentence[2].scores)[34])
        assertNull(sentence[1].scores) // original direct-word index, not a sample rule
    }
    @Test fun malformedModelAndUnboundedTokensAreRefused() {
        assertThrows(IllegalArgumentException::class.java) { MariePartOfSpeech(ByteArray(32)) }
        val source=model()
        assertThrows(IllegalArgumentException::class.java) { source.tags(listOf("un\u0000exemple")) }
        assertThrows(IllegalArgumentException::class.java) { source.tags(List(65) { "ceci" }) }
    }
}
