package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class MauiRuntimeDataTest {
    private fun researchRoot(): File = File(System.getProperty("localVoicesResearchRoot", "../../../.private"))
    @Test fun packagedRuntimeMatchesTheApplicationPin() {
        // Ordinary source-only builds do not contain the proprietary library.
        if(BuildConfig.MAUI_RESEARCH) {
            MauiBackend.verifyRuntimeFile(File(researchRoot(), "maui-runtime/jniLibs/arm64-v8a/libmaui_sdk_research.so"))
        }
    }
    @Test fun corruptedRuntimeIsStillRejected() = temporary { root ->
        val runtime=File(root,"bad.so")
        for(size in listOf(4L,9441264L)) {
            java.io.RandomAccessFile(runtime,"rw").use { it.setLength(size) }
            try {
                MauiBackend.verifyRuntimeFile(runtime)
                fail("Invalid runtime must not pass either the size or SHA guard")
            } catch(_:IllegalStateException) {}
        }
    }
    @Test fun foreignTextRecoveryDoesNotHideInfrastructureFailures() {
        assertTrue(MauiBackend.foreignTextRefused(IllegalStateException("Maui synthesis failed:0x80000000; no fallback")))
        assertTrue(MauiBackend.foreignTextRefused(IllegalStateException("Maui returned no16-bit PCM; no substitute audio")))
        for(message in listOf("Maui session busy", "Maui previous session is still owned; no concurrent allocator",
                "Maui callback PCM capacity", "Maui initialize failed:0x80000014; missing resource",
                "Maui runtime не совпадает с проверенным private ELF", "Common model SHA mismatch")) {
            assertFalse(message,MauiBackend.foreignTextRefused(IllegalStateException(message)))
        }
        assertFalse(MauiBackend.foreignTextRefused(java.io.IOException("Maui returned no16-bit PCM; no substitute audio")))
    }
    private fun temporary(action:(File)->Unit) {
        val root=Files.createTempDirectory("maui-runtime-test-").toFile().canonicalFile
        try { action(root) } finally { root.deleteRecursively() }
    }
    @Test fun invalidDictionaryPreservesPreviousBytes() = temporary { root ->
        val directory=File(root,"maui-runtime").apply { mkdirs() }
        val previous=File(directory,"sysdct.dat").apply { writeText("previous") }
        try {
            MauiBackend.systemDictionary(directory) { ByteArray(188392) { 65 }.inputStream() }
            fail("Wrong dictionary SHA must be rejected")
        } catch(_:IllegalArgumentException) {}
        assertEquals("previous",previous.readText())
        assertFalse(File(directory,"sysdct.dat.tmp").exists())
    }
    @Test fun federicaBet5ResourcesArePinnedAndRejectCorruption() = temporary { root ->
        if(BuildConfig.MAUI_RESEARCH) {
            val assets=File(researchRoot(), "maui-runtime/assets/maui-common")
            val model=MauiBackend.neuralCommonLanguageModel(root) { File(assets,"clmnn.dat").inputStream() }
            val support=MauiBackend.commonMsp(root) { File(assets,"msp.dat").inputStream() }
            assertEquals(521214L,model.length())
            assertEquals(213872L,support.length())
            assertEquals("708a4985544e9c8cce80dea0a3635289e2191cb30f5a97da52c7ce08eb48c99d",PackChecks.sha256(model))
            assertEquals("dce2428a49595d8ca2cb9d90d1414077169c9cc64908ca27b81077bed371b967",PackChecks.sha256(support))
        }
    }
    @Test fun malformedFedericaCommonDataDoNotReplaceExistingFiles() = temporary { root ->
        val model=File(root,"clmnn.dat").apply { writeText("previous model") }
        val support=File(root,"msp.dat").apply { writeText("previous support") }
        try {
            MauiBackend.neuralCommonLanguageModel(root) { ByteArray(521214).inputStream() }
            fail("Wrong clmnn SHA must be rejected")
        } catch(_:IllegalArgumentException) {}
        try {
            MauiBackend.commonMsp(root) { ByteArray(213872).inputStream() }
            fail("Wrong msp SHA must be rejected")
        } catch(_:IllegalArgumentException) {}
        assertEquals("previous model",model.readText())
        assertEquals("previous support",support.readText())
        assertFalse(File(root,"clmnn.dat.tmp").exists())
        assertFalse(File(root,"msp.dat.tmp").exists())
    }
    @Test fun symlinkStageCannotWriteAnotherFile() = temporary { root ->
        val directory=File(root,"maui-runtime").apply { mkdirs() }
        val outside=File(root,"unrelated").apply { writeText("keep") }
        Files.createSymbolicLink(File(directory,"sysdct.dat.tmp").toPath(),outside.toPath())
        try {
            MauiBackend.systemDictionary(directory) { throw AssertionError("Must reject before opening asset") }
            fail("Symlink stage must be rejected")
        } catch(_:IllegalArgumentException) {}
        assertEquals("keep",outside.readText())
    }
    @Test fun invalidCommonModelPreservesPreviousBytes() = temporary { root ->
        val directory=File(root,"maui-runtime").apply { mkdirs() }
        val previous=File(directory,"clm.dat").apply { writeText("previous") }
        try {
            MauiBackend.commonLanguageModel(directory) { ByteArray(5857444) { 65 }.inputStream() }
            fail("Wrong common model SHA must be rejected")
        } catch(_:IllegalArgumentException) {}
        assertEquals("previous",previous.readText())
        assertFalse(File(directory,"clm.dat.tmp").exists())
    }
    @Test fun oversizedCommonModelIsRejectedBeforeReplacement() = temporary { root ->
        val directory=File(root,"maui-runtime").apply { mkdirs() }
        val previous=File(directory,"clm.dat").apply { writeText("previous") }
        try {
            MauiBackend.commonLanguageModel(directory) { ByteArray(5857445).inputStream() }
            fail("Common model size must remain bounded")
        } catch(_:IllegalArgumentException) {}
        assertEquals("previous",previous.readText())
        assertFalse(File(directory,"clm.dat.tmp").exists())
    }
    @Test fun preparedThomasKeepsClc24SourceAndRemainsExperimental() {
        val original=Profiles.all.single { it.id=="thomas-high-3.0.0" }
        val candidate=MauiBackend.PROFILES.single { it.id=="maui-thomas-high-3.0.0" }
        assertEquals(original.files,candidate.files);assertEquals("Thomas",candidate.nativeName)
        assertEquals("fr-FR",candidate.locale);assertEquals(original.headerLocale,candidate.headerLocale)
        assertEquals("embedded-high",candidate.operatingPoint)
        assertEquals(Compatibility.EXPERIMENTAL,candidate.compatibility)
        assertEquals(Profiles.archive(original),Profiles.archive(candidate))
        assertTrue(Profiles.sampleText(candidate).contains("Thomas"))
        assertEquals(MauiBackend.PROFILES.size,MauiBackend.PROFILES.map { it.id }.distinct().size)
        listOf("yuri-high-2.0.0","monica-high-3.0.0").forEach { id ->
            val source=Profiles.all.single { it.id==id }
            val candidate=MauiBackend.PROFILES.single { it.id=="maui-"+id }
            assertEquals(source.files,candidate.files)
            assertEquals(source.nativeName,candidate.nativeName)
            assertEquals(Profiles.archive(source),Profiles.archive(candidate))
            assertEquals(Compatibility.EXPERIMENTAL,candidate.compatibility)
        }
        Profiles.enableMauiResearch(MauiBackend.PROFILES)
    }

    @Test fun preparedAudreyPinsOriginalClc24PackageAndDoesNotClaimVerification() {
        val profile=MauiBackend.PROFILES.single { it.id=="maui-audrey-high-2.2.0" }
        assertEquals("fr-FR",profile.locale);assertEquals("fr-FR",profile.headerLocale)
        assertEquals("Audrey-Ml",profile.nativeName);assertEquals("embedded-high",profile.operatingPoint)
        assertEquals("frf/audrey-ml/embedded-high/2-2-0",profile.packageKey)
        assertEquals(Compatibility.EXPERIMENTAL,profile.compatibility)
        assertEquals(273590838L,profile.files.single { it.name.endsWith(".dat") }.bytes)
        assertEquals("72e7a90641df220c550b95efded6f3621730ff8b57a0afeea9fe94df8fb98d4a",
            profile.files.single { it.name.endsWith(".dat") }.sha256)
        val archive=Profiles.archive(profile)
        assertEquals(250174162L,archive.bytes)
        assertEquals("683c431e8237cf4fabcfb5a442554163e4c1c4606d2ccd408d770954baa8da30",archive.sha256)
        assertTrue(Profiles.sampleText(profile).contains("Audrey"))
        Profiles.enableMauiResearch(MauiBackend.PROFILES)
    }

}
