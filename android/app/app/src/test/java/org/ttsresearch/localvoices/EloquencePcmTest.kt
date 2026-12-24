package org.ttsresearch.localvoices

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class EloquencePcmTest {
    @Test fun openEvvIsExplicitSeparateProfileNotAppleLibraryReplacement() {
        val profile=EloquenceBackend.OPENEVV
        assertEquals("en-US",profile.locale)
        assertEquals(Compatibility.EXPERIMENTAL,profile.compatibility)
        assertEquals(listOf("liblocalvoices_openevv.so"),profile.files.map { it.name })
        assertFalse(EloquenceBackend.PROFILE.files.any { it.name==profile.files.single().name })
        assertEquals(BuildConfig.OPENEVV_RESEARCH,EloquenceBackend.PROFILES.any { it.id==profile.id })
        assertTrue(EloquenceBackend.PROFILES.any { it.id=="eloquence-reed-enu-6.1" })
    }
    @Test fun frenchHasExactLocaleAndSamePinnedSourceModuleNotAppleReplacement() {
        val profile=EloquenceBackend.OPENEVV_FRENCH
        assertEquals("fr-FR",profile.locale)
        assertEquals("openevv-frfr",profile.operatingPoint)
        assertEquals(EloquenceBackend.OPENEVV.files,profile.files)
        assertEquals(Compatibility.EXPERIMENTAL,profile.compatibility)
        assertEquals(BuildConfig.OPENEVV_RESEARCH,EloquenceBackend.PROFILES.any { it.id==profile.id })
        assertTrue(Profiles.sampleText(profile).contains("française"))
    }
    @Test fun interpolationPreservesDurationAndEndpoint() {
        val result=EloquencePcm.toServiceRate(shortArrayOf(1000,3000),100)
        val shorts=ShortArray(result.size/2)
        ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
        assertArrayEquals(shortArrayOf(1000,2000,3000,3000),shorts)
        assertEquals(8,result.size) // double sample count, not just a WAV relabel
    }
    @Test fun explicitMuteAndSignedSamplesArePreserved() {
        assertArrayEquals(ByteArray(8),EloquencePcm.toServiceRate(shortArrayOf(-32768,32767),0))
        val result=EloquencePcm.toServiceRate(shortArrayOf(-2000),50)
        assertEquals(-1000,ByteBuffer.wrap(result).order(ByteOrder.LITTLE_ENDIAN).short.toInt())
    }
}
