package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test

class NaturalProfilesTest {
    @Test fun aaronIsSeparateAndOnlyIdenticalAssetsAreShared() {
        val aaron=SimoneBackend.AARON_NATURAL
        val simone=SimoneBackend.NATURAL
        assertEquals("siri-aaron-natural-5030",aaron.id)
        assertEquals("en-US",aaron.locale)
        assertEquals("aaron5030",SimoneBackend.assetDirectory(aaron))
        assertEquals("simone5029",SimoneBackend.assetDirectory(simone))
        assertEquals(SimoneBackend.SessionFamily.NATURAL,SimoneBackend.sessionFamily(aaron))
        assertEquals(100,SettingRules.fixedPitch(aaron))
        val sharedFrontend=setOf("g2p-encoder-portable.onnx","g2p-decoder-step-portable.onnx","g2p-text-tables-private.json")
        val sharedAnetec=setOf("anetec-native-f16.bin","elu-source-f16.bin","vq-embeddings-fp16.bin")
        val old=simone.files.associateBy { it.name }
        assertEquals(32,aaron.files.size)
        aaron.files.forEach { spec ->
            val providing=when(spec.name) {
                in sharedFrontend -> "siri1276"
                in sharedAnetec -> "simone5029"
                else -> "aaron5030"
            }
            assertEquals("$providing/${spec.name}",SimoneBackend.bundledAssetPath(aaron,spec))
            if(providing=="aaron5030") assertNotEquals(old[spec.name]?.sha256,spec.sha256)
            else assertEquals(old[spec.name],spec)
        }
        for(name in listOf("prompt_k_vq_0.bin","prompt_v_vq_7.bin")) {
            assertEquals(2918400L,aaron.files.single { it.name==name }.bytes)
            assertEquals(2506752L,old.getValue(name).bytes)
        }
        Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        assertTrue(Profiles.catalog.containsAll(listOf(aaron,simone)))
    }
}
