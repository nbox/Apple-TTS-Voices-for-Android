package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class VoiceRemovalPolicyTest {
    private fun decision(id: String,reader: Boolean=true,selected: Set<String> = setOf("enhanced"),
                         loaded: Set<String> = emptySet(),used: Set<String> = emptySet(),trusted: Boolean=true)=
        VoiceRemovalPolicy.decide(id,reader,selected,loaded,used,trusted)
    @Test fun enabledReaderDoesNotBanUnusedQuality() {
        assertFalse(decision("enhanced").allowed);assertTrue(decision("compact").allowed)
    }
    @Test fun removableDataIncludePreparedSiriButNeverPackageManagerLibraries() {
        assertTrue(Backend.VOCALIZER.hasRemovableData)
        assertTrue(Backend.MAUI_RESEARCH.hasRemovableData)
        assertEquals(BuildConfig.BUNDLED_RESEARCH_MODELS || BuildConfig.REMOTE_RESEARCH_MODELS,
            Backend.SIRI_RESEARCH.hasRemovableData)
        assertEquals(BuildConfig.REMOTE_RESEARCH_MODELS,Backend.ELOQUENCE_RESEARCH.hasRemovableData)
        assertFalse(Backend.SIRI_RESEARCH.usesDatPackage)
    }
    @Test fun preparedSiriKeepsSelectedLoadedAndObservedReaderProtection() {
        val id="siri-simone-natural-5029"
        assertFalse(decision(id,selected=setOf(id)).allowed)
        assertFalse(decision(id,loaded=setOf(id)).allowed)
        assertFalse(decision(id,used=setOf(id)).allowed)
        assertTrue(decision(id).allowed)
        assertTrue(decision(id,reader=false,selected=setOf(id)).allowed)
    }
    @Test fun PrivateOverrideAndPendingLoadAreProtected() {
        assertFalse(decision("compact",used=setOf("compact")).allowed)
        assertFalse(decision("compact",loaded=setOf("compact")).allowed)
        assertTrue(decision("other",loaded=setOf("compact"),used=setOf("older")).allowed)
        assertEquals(10235,VoiceRemovalPolicy.historyUid(10235,setOf(10235),false))
        assertNull(VoiceRemovalPolicy.historyUid(10232,setOf(10235),false))
        assertEquals(-1,VoiceRemovalPolicy.historyUid(1000,setOf(10235),false))
        assertEquals(-1,VoiceRemovalPolicy.historyUid(null,setOf(10235),false))
        assertEquals(-1,VoiceRemovalPolicy.historyUid(10232,emptySet(),true))
    }
    @Test fun corruptHistoryFailsClosedOnlyWithReader() {
        assertFalse(decision("compact",trusted=false).allowed)
        assertTrue(decision("enhanced",reader=false,trusted=false).allowed)
    }
    @Test fun ReasonsExplainTheRequiredAction() {
        assertTrue(decision("enhanced").reason.contains("выберите другой"))
        assertTrue(decision("compact",loaded=setOf("compact")).reason.contains("Закройте"))
        assertTrue(decision("compact",used=setOf("compact")).reason.contains("временно выключите"))
    }
    @Test fun readerHistorySurvivesReopenWithoutLosingOtherQualities() {
        val root=Files.createTempDirectory("reader-history-").toFile().canonicalFile
        try {
            val file=File(root,"history");val known=setOf("enhanced","compact")
            val wanted=mapOf(1234 to known,-1 to setOf("compact"))
            ReaderVoiceHistory(file,known).write(wanted)
            assertEquals(wanted,ReaderVoiceHistory(file,known).read())
        } finally { root.deleteRecursively() }
    }
    @Test fun malformedOrInterruptedHistoryNeverResetsSilently() {
        val root=Files.createTempDirectory("reader-history-").toFile().canonicalFile
        try {
            val file=File(root,"history");file.writeText("version=1\nuid\\:1234=unknown\n")
            val before=file.readBytes()
            try { ReaderVoiceHistory(file,setOf("compact")).read();fail("Expected refusal") } catch(_: IllegalArgumentException) {}
            assertArrayEquals(before,file.readBytes())
            file.writeText("version=1\nuid\\:1234=compact\n");File(root,"history.next").writeText("unfinished")
            try { ReaderVoiceHistory(file,setOf("compact")).read();fail("Expected refusal") } catch(_: IllegalArgumentException) {}
            assertEquals("unfinished",File(root,"history.next").readText())
        } finally { root.deleteRecursively() }
    }
}
