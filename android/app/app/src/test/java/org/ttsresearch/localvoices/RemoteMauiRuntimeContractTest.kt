package org.ttsresearch.localvoices

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteMauiRuntimeContractTest {
    @Test fun sharedMauiRuntimePrecedesBothMauiAndSiriFamilies() {
        fun profile(backend: Backend) = Profile("test-${backend.name}","und","test","test","test",emptyList(),backend=backend)
        assertTrue(needsMauiCommon(profile(Backend.MAUI_RESEARCH)))
        assertTrue(needsMauiCommon(profile(Backend.SIRI_RESEARCH)))
        assertFalse(needsMauiCommon(profile(Backend.VOCALIZER)))
        assertFalse(needsMauiCommon(profile(Backend.ELOQUENCE_RESEARCH)))
    }
}
