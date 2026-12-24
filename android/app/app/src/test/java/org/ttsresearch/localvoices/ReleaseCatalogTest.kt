package org.ttsresearch.localvoices

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseCatalogTest {
    @Test fun onlineReleaseKeepsEveryConfirmedExactProfile() {
        if(!BuildConfig.ONLINE_RESEARCH) return
        Profiles.enableEloquenceResearch(EloquenceBackend.PROFILES)
        Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        Profiles.enableMauiResearch(MauiBackend.PROFILES)
        val expected = checkNotNull(System.getProperty("localVoicesReleaseProfiles")).lines()
        val visible = Profiles.confirmedCatalog(Profiles.all)
        val actual = visible.map {
            val backend = if(it.id.startsWith("openevv-")) "OPENEVV" else it.backend.name
            "${it.id}|${it.locale}|$backend"
        }
        assertTrue("Duplicate published IDs", visible.map { it.id }.distinct().size == visible.size)
        assertEquals("Missing profiles: ${expected - actual.toSet()}; extras: ${actual - expected.toSet()}",
            expected.toSet(), actual.toSet())
        assertEquals(visible.map { it.locale }.toSet(), CatalogLanguages.tags.toSet())
    }
}
