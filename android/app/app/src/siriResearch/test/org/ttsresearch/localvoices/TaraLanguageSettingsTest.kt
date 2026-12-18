package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.Properties

class TaraLanguageSettingsTest {
    @Test fun bengaliAlternativePreservesPayaAndRestoresItAfterRemoval() {
        Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        val p=Profiles.all.single { it.id=="paya-high-1.0.3" }
        val candidate=Tara1029Profile.BENGALI
        assertTrue(candidate.id in Profiles.all.map { it.id })
        assertEquals(Tara1029Profile.VALUE.files,candidate.files)
        assertEquals("tara1029",SimoneBackend.assetDirectory(candidate))
        assertEquals(64,CatalogLanguages.pinnedTags.size)
        val root=Files.createTempDirectory("tara-bengali-settings-").toFile().canonicalFile
        try {
            val file=File(root,"settings");val store=LanguageSettingsStore(file)
            store.select(p);store.update(p.locale,LanguageSettings(p.id,110,105,70))
            val before=store.all();val regions=store.preferredRegions()
            assertTrue(store.repairUnavailableSelections(setOf(p.id,candidate.id)).none { it.locale==p.locale })
            assertEquals(before.getValue(p.locale),store.get(p.locale))
            store.select(candidate)
            assertEquals(LanguageSettings(candidate.id,110,105,70),LanguageSettingsStore(file).get(p.locale))
            store.repairUnavailableSelections(setOf(p.id))
            assertEquals(before,store.all());assertEquals(regions,store.preferredRegions())
        } finally { root.deleteRecursively() }
    }
    @Test fun gujaratiRouteAcceptsTheExplicitLocale() {
        val text="નમસ્તે દુનિયા. આ અવાજનો નમૂનો છે."
        assertEquals(listOf(Segment("gu-IN",text)),ScriptRouter.split(text,"gu-IN"))
    }
    @Test fun schema62UpgradePreservesPinnedChoicesAndAddsPreparedResearchLocales() {
        Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        val root=Files.createTempDirectory("tara-settings-").toFile().canonicalFile
        try {
            val file=File(root,"settings")
            val old=Profiles.all.filter { it.locale !in setOf("gu-IN","pa-IN","or-IN") }.groupBy { it.locale }
                .mapValues { (_,rows)->LanguageSettings(rows.first().id) }.toMutableMap()
            assertEquals(CatalogLanguages.pinnedTags.toSet(),old.keys)
            old["en-IN"]=LanguageSettings(Tara1029Profile.VALUE.id,110,95,70)
            old["hi-IN"]=LanguageSettings(Tara1029Profile.HINDI.id,105,100,80)
            val properties=Properties().apply {
                setProperty("settings.version","62");setProperty("ru-RU.latinLocale","en-US")
                setProperty("ui.en.region","en-IN");setProperty("ui.hi.region","hi-IN")
                old.forEach { (tag,value)->
                    setProperty("$tag.voice",value.voiceId);setProperty("$tag.rate",value.rate.toString())
                    setProperty("$tag.pitch",value.pitch.toString());setProperty("$tag.volume",value.volume.toString())
                }
            }
            file.outputStream().use { properties.store(it,"known previous schema62") }
            val original=file.readBytes();val store=LanguageSettingsStore(file)
            old.forEach { (tag,value)->assertEquals(value,store.get(tag)) }
            assertEquals(LanguageSettings(Tara1029Profile.GUJARATI.id),store.get("gu-IN"))
            assertEquals(LanguageSettings(Tara1029Profile.PUNJABI.id),store.get("pa-IN"))
            assertEquals("en-IN",store.preferredRegions().getValue("en"))
            assertEquals("hi-IN",store.preferredRegions().getValue("hi"))
            assertArrayEquals(original,File(root,"settings.before-v63").readBytes())
            val stable=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(stable,file.readBytes())
        } finally { root.deleteRecursively() }
    }
    @Test fun researchLocalesDoNotRedefinePinnedCoverageAndHaveNativePreview() {
        assertEquals(64,CatalogLanguages.pinnedTags.size)
        assertTrue("gu-IN" !in CatalogLanguages.pinnedTags)
        assertEquals(listOf("gu-IN","pa-IN","or-IN"),CatalogLanguages.tags-CatalogLanguages.pinnedTags.toSet())
        assertEquals("ગુજરાતી",CatalogLanguages.title("gu"))
        assertEquals("નમસ્તે દુનિયા. આ અવાજનો નમૂનો છે.",Profiles.sampleText(Tara1029Profile.GUJARATI))
        assertEquals("नमस्ते दुनिया। यह एक नमूना है।",Profiles.sampleText(Tara1029Profile.HINDI))
        assertEquals("ਪੰਜਾਬੀ",CatalogLanguages.title("pa"))
        assertEquals("ਸਤ ਸ੍ਰੀ ਅਕਾਲ। ਇਹ ਪੰਜਾਬੀ ਆਵਾਜ਼ ਦਾ ਨਮੂਨਾ ਹੈ।",Profiles.sampleText(Tara1029Profile.PUNJABI))
    }
    @Test fun schema63UpgradeAddsPunjabiAndPreservesExistingResearchChoices() {
        Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        val root=Files.createTempDirectory("tara-settings63-").toFile().canonicalFile
        try {
            val file=File(root,"settings")
            val old=Profiles.all.filter { it.locale !in setOf("pa-IN","or-IN") }.groupBy { it.locale }
                .mapValues { (_,rows)->LanguageSettings(rows.first().id) }.toMutableMap()
            assertEquals(CatalogLanguages.pinnedTags.toSet()+"gu-IN",old.keys)
            old["gu-IN"]=LanguageSettings(Tara1029Profile.GUJARATI.id,105,95,70)
            old["mr-IN"]=LanguageSettings(Tara1029Profile.MARATHI.id,110,100,75)
            val properties=Properties().apply {
                setProperty("settings.version","63");setProperty("ru-RU.latinLocale","en-US")
                setProperty("ui.gu.region","gu-IN");setProperty("ui.mr.region","mr-IN")
                old.forEach { (tag,value)->
                    setProperty("$tag.voice",value.voiceId);setProperty("$tag.rate",value.rate.toString())
                    setProperty("$tag.pitch",value.pitch.toString());setProperty("$tag.volume",value.volume.toString())
                }
            }
            file.outputStream().use { properties.store(it,"known previous schema63") }
            val original=file.readBytes();val store=LanguageSettingsStore(file)
            old.forEach { (tag,value)->assertEquals(value,store.get(tag)) }
            assertEquals(LanguageSettings(Tara1029Profile.PUNJABI.id),store.get("pa-IN"))
            assertArrayEquals(original,File(root,"settings.before-v64").readBytes())
            val stable=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(stable,file.readBytes())
        } finally { root.deleteRecursively() }
    }
    @Test fun schema64UpgradeAddsOdiaWithoutReplacingExistingChoices() {
        Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        assertEquals(Tara1029Profile.VALUE.files,Tara1029Profile.ODIA.files)
        assertEquals("tara1029",SimoneBackend.assetDirectory(Tara1029Profile.ODIA))
        assertEquals("ଓଡ଼ିଆ",CatalogLanguages.title("or"))
        assertTrue("or-IN" !in CatalogLanguages.pinnedTags)
        val root=Files.createTempDirectory("tara-settings64-").toFile().canonicalFile
        try {
            val file=File(root,"settings")
            val old=Profiles.all.filter { it.locale!="or-IN" }.groupBy { it.locale }
                .mapValues { (_,rows)->LanguageSettings(rows.first().id) }.toMutableMap()
            old["bn-IN"]=LanguageSettings(Tara1029Profile.BENGALI.id,110,105,70)
            val properties=Properties().apply {
                setProperty("settings.version","64");setProperty("ru-RU.latinLocale","en-US")
                setProperty("ui.en.region","en-IN");setProperty("ui.bn.region","bn-IN")
                old.forEach { (tag,value)->
                    setProperty("$tag.voice",value.voiceId);setProperty("$tag.rate",value.rate.toString())
                    setProperty("$tag.pitch",value.pitch.toString());setProperty("$tag.volume",value.volume.toString())
                }
            }
            file.outputStream().use { properties.store(it,"known previous schema64") }
            val original=file.readBytes()
            val store=LanguageSettingsStore(file)
            old.forEach { (tag,value)->assertEquals(value,store.get(tag)) }
            assertEquals(LanguageSettings(Tara1029Profile.ODIA.id),store.get("or-IN"))
            assertEquals("en-IN",store.preferredRegions().getValue("en"))
            assertEquals("bn-IN",store.preferredRegions().getValue("bn"))
            assertArrayEquals(original,File(root,"settings.before-v65").readBytes())
            val stable=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(stable,file.readBytes())
        } finally { root.deleteRecursively() }
    }
}
