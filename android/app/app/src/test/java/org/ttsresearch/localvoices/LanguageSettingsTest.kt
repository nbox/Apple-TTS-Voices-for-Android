package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.Properties

class LanguageSettingsTest {
    @org.junit.Before fun registerConfiguredBackendsLikeVoiceStore() {
        // Real startup registers the enabled backends before reading settings.
        // Tests must not inherit another test class's mutable registry order.
        if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.ELOQUENCE_RESEARCH) Profiles.enableEloquenceResearch(EloquenceBackend.PROFILES)
        if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH) Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.MAUI_RESEARCH) Profiles.enableMauiResearch(MauiBackend.PROFILES)
    }
    @Test fun userErrorsDoNotExposeNativeDetails() {
        val message=UiErrorMessages.operation("Ошибка прослушивания")
        assertFalse(message.contains("LoadVoice"))
        assertFalse(message.contains("80000004"))
        assertTrue(message.contains("Данные голосов"))
        assertTrue(UiErrorMessages.startup().contains("перезапустите"))
    }
    @Test fun removedDefaultUsesInstalledQualityAndResetsToProfileDefaults(): Unit = temporary { root ->
        val store=LanguageSettingsStore(File(root,"settings"))
        store.update("en-US",LanguageSettings("samantha-high-2.0.0",110,95,80))
        store.select(Profiles.all.single { it.id=="samantha-high-2.0.0" })
        val other=store.get("ru-RU")
        val repaired=store.repairUnavailableSelections(setOf("samantha-compact-1.0.2"))
        assertEquals(listOf("samantha-compact-1.0.2"),repaired.map { it.id })
        assertEquals(LanguageSettings("samantha-compact-1.0.2"),store.get("en-US"))
        assertEquals(other,store.get("ru-RU"))
    }
    @Test fun unavailableEnglishRegionMovesToInstalledIrishVoice(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        val moira=Profiles.all.single { it.id=="moira-high-2.0.0" }
        store.update("en-US",LanguageSettings("samantha-high-2.0.0",110,100,80))
        store.update("en-IE",store.get("en-IE").copy(rate=95,pitch=105,volume=70))
        store.select(Profiles.all.single { it.id=="samantha-high-2.0.0" })
        val before=store.all()
        store.repairUnavailableSelections(setOf(moira.id))
        assertEquals("en-IE",store.preferredRegions()["en"])
        assertEquals(before,store.all())
        val stable=file.readBytes()
        assertTrue(store.repairUnavailableSelections(setOf(moira.id)).isEmpty())
        assertArrayEquals(stable,file.readBytes())
        assertEquals("en-US",Profiles.requestLocale("en-US","samantha-high-2.0.0",true,store.preferredRegions()))
    }
    @Test fun noRemainingVoiceDoesNotSelectAnotherLanguage(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        val before=store.all();val bytes=file.readBytes()
        assertTrue(store.repairUnavailableSelections(emptySet()).isEmpty())
        assertEquals(before,store.all());assertArrayEquals(bytes,file.readBytes())
    }
    @Test fun availableDefaultIsNotUpgradedAutomatically(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        val compact=Profiles.all.single { it.id=="samantha-compact-1.0.2" }
        store.select(compact);val before=file.readBytes()
        store.repairUnavailableSelections(setOf(compact.id,"samantha-high-2.0.0"))
        assertEquals(compact.id,store.get(compact.locale).voiceId);assertArrayEquals(before,file.readBytes())
    }
    @Test fun previewTextOverrideKeepsBuiltInLanguageSampleAndEnforcesBound() {
        assertEquals("Native language sample",PreviewTextRules.resolve(" \n ","Native language sample"))
        assertEquals("Мой текст.",PreviewTextRules.resolve(" Мой текст. ","Native language sample"))
        try { PreviewTextRules.validate("a".repeat(PreviewTextRules.MAX_LENGTH+1));fail("Long preview must be rejected") }
        catch(_: IllegalArgumentException) {}
    }
    @Test fun previewTextIsScopedToLocaleAndNeverInheritsTheLegacyGlobalValue() {
        val stored=mutableMapOf<String,Any>("preview_text" to "Старый общий текст.",
            PreviewTextRules.key("ru-RU") to "Мой русский текст.")
        assertEquals("Мой русский текст.",PreviewTextRules.stored(stored,"ru-RU"))
        assertEquals("English sample.",PreviewTextRules.resolve(PreviewTextRules.stored(stored,"en-US"),"English sample."))
        stored[PreviewTextRules.key("en-US")]="My English text."
        assertEquals("Мой русский текст.",PreviewTextRules.stored(stored,"ru-RU"))
        assertEquals("My English text.",PreviewTextRules.stored(stored,"en-US"))
        assertEquals("Irish sample.",PreviewTextRules.resolve(PreviewTextRules.stored(stored,"en-IE"),"Irish sample."))
        // Returning one locale to its built-in text does not reset another.
        stored[PreviewTextRules.key("ru-RU")]=""
        assertEquals("Русский образец.",PreviewTextRules.resolve(PreviewTextRules.stored(stored,"ru-RU"),"Русский образец."))
        assertEquals("My English text.",PreviewTextRules.stored(stored,"en-US"))
        assertEquals("Старый общий текст.",stored["preview_text"])
    }
    @Test fun russianLegacyRouteDoesNotRewriteEnglishProfileOrParameters(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        val english=Profiles.all.single { it.id=="moira-high-2.0.0" }
        store.select(english);store.update(english.locale,store.get(english.locale).copy(rate=95,pitch=110,volume=70))
        store.update("ru-RU",store.get("ru-RU").copy(latinLocale="es-ES"))
        val bytes=file.readBytes();val reloaded=LanguageSettingsStore(file)
        assertEquals("en-IE",ScriptRouter.latinLocale("ru-RU",reloaded.get("ru-RU").latinLocale,reloaded.preferredRegions()))
        assertEquals(LanguageSettings(english.id,95,110,70),reloaded.get(english.locale))
        assertTrue(bytes.contentEquals(file.readBytes()))
    }
    private val ru=Profiles.all.first { it.locale=="ru-RU" }
    private val en=Profiles.all.first { it.locale=="en-US" }
    // Historical fixtures stop before the first locale introduced by the
    // next schema; appending a new package must not mutate old test data.
    private fun beforeLocale(tag: String)=Profiles.all.map { it.locale }.distinct().let { tags ->
        require(tag in tags);tags.takeWhile { it!=tag }
    }
    private fun <T> temporary(action: (File)->T): T {
        val root=Files.createTempDirectory("local-settings-test-").toFile().canonicalFile
        try { return action(root) } finally { root.deleteRecursively() }
    }
    private fun rejects(action: ()->Unit) {
        try { action();fail("Expected refusal") } catch(_: IllegalArgumentException) {} catch(_: IllegalStateException) {}
    }
    @Test fun preferredLatinRegionIsOptInAndSurvivesReloadWithoutChangingExactChoices(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        assertEquals("en-US",store.get("ru-RU").latinLocale)
        val before=store.all()
        store.update("ru-RU",store.get("ru-RU").copy(latinLocale=ScriptRouter.PREFERRED_ENGLISH))
        store.select(Profiles.all.single { it.id=="moira-high-2.0.0" })
        val reloaded=LanguageSettingsStore(file)
        assertEquals("en",reloaded.get("ru-RU").latinLocale)
        assertEquals("en-IE",reloaded.preferredRegions().getValue("en"))
        assertEquals(before.getValue("en-US"),reloaded.get("en-US"))
        assertEquals(before.getValue("ru-RU").voiceId,reloaded.get("ru-RU").voiceId)
    }
    @Test fun defaultsAreStable(): Unit = temporary { root ->
        val store=LanguageSettingsStore(File(root,"settings"))
        assertEquals(LanguageSettings(ru.id),store.get("ru-RU"));assertEquals(LanguageSettings(en.id),store.get("en-US"))
    }
    @Test fun additionalQualityDoesNotChangeDefaultAndResetUsesProfileDefaults(): Unit = temporary { root ->
        val store=LanguageSettingsStore(File(root,"settings"))
        val enhanced=Profiles.all.single { it.id=="samantha-high-2.0.0" }
        assertEquals(en.id,store.get("en-US").voiceId)
        store.update("en-US",LanguageSettings(en.id,95,110,75));store.select(enhanced)
        assertEquals(LanguageSettings(enhanced.id),store.get("en-US"))
        store.reset("en-US");assertEquals(LanguageSettings(enhanced.id),store.get("en-US"))
        assertEquals(LanguageSettings(ru.id),store.get("ru-RU"))
    }
    @Test fun settingsPersistAcrossStoreInstances(): Unit = temporary { root ->
        val file=File(root,"settings");LanguageSettingsStore(file).update("ru-RU",LanguageSettings(ru.id,125,115,65))
        assertEquals(LanguageSettings(ru.id,125,115,65),LanguageSettingsStore(file).get("ru-RU"));assertFalse(File(root,"settings.tmp").exists())
    }
    @Test fun switchingVoicesUsesIndependentProfileParameters(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        val milena=Profiles.all.single { it.id=="milena-high-1.0.6" }
        val katya=Profiles.all.single { it.id=="katya-high-2.0.4" }
        store.update("ru-RU",LanguageSettings(milena.id,125,115,65))
        store.select(katya)
        assertEquals(LanguageSettings(katya.id),store.get("ru-RU"))
        store.select(milena)
        assertEquals(LanguageSettings(milena.id,125,115,65),store.get("ru-RU"))
    }
    @Test fun fixedPitchProfileRejectsIncompatibleParameters(): Unit = temporary { root ->
        if(!(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH)) return@temporary
        Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        val aleksei=Profiles.all.single { it.id=="siri-aleksei-source-1112" }
        assertEquals(100,SettingRules.capabilities(aleksei).pitchRange.single())
        assertEquals(50..400,SettingRules.capabilities(aleksei).rateRange)
        try { store.update("ru-RU",LanguageSettings(aleksei.id,325,105,80));fail("fixed pitch must be rejected") }
        catch(_: IllegalArgumentException) {}
    }

    @Test fun profileEffectiveRejectsOutOfCapabilityInsteadOfClamping(): Unit {
        val profile=Profiles.all.single { it.id=="siri-aleksei-source-1112" }
        val settings=SettingRules.default(profile)
        assertEquals(400,SettingRules.effective(profile,settings,400,100,80).rate)
        try { SettingRules.effective(profile,settings,450,100,80); fail("rate must be rejected") }
        catch(_: IllegalArgumentException) {}
        try { SettingRules.effective(profile,settings,100,150,80); fail("pitch must be rejected") }
        catch(_: IllegalArgumentException) {}
    }
    @Test fun externalServiceComposesAndClampsWithoutWeakeningStrictRules() {
        val profile=Profiles.all.single { it.id=="siri-aleksei-source-1112" }
        val settings=LanguageSettings(profile.id,200,100,80)
        assertEquals(SpeechParameters(400,100,80),
            SettingRules.effectiveForSystemService(profile,settings,220,150,100))
        try {
            SettingRules.effective(profile,settings,220,150,100)
            fail("strict profile validation must remain unchanged")
        } catch(_: IllegalArgumentException) {}
    }
    @Test fun externalServiceKeepsInRangeParametersUnchanged() {
        val profile=Profiles.all.singleOrNull { it.id=="maui-yuri-high-2.0.0" } ?: return
        val settings=LanguageSettings(profile.id,100,100,80)
        assertEquals(SpeechParameters(150,90,40),
            SettingRules.effectiveForSystemService(profile,settings,150,90,50))
    }
    @Test fun externalServiceClampsObservedYuriSettings() {
        val profile=Profiles.all.singleOrNull { it.id=="maui-yuri-high-2.0.0" } ?: return
        val settings=LanguageSettings(profile.id,325,105,80)
        assertEquals(SpeechParameters(400,105,80),
            SettingRules.effectiveForSystemService(profile,settings,125,100,100))
        try {
            SettingRules.effective(profile,settings,125,100,100)
            fail("strict UI/profile path must retain the old rejection")
        } catch(_: IllegalArgumentException) {}
    }
    @Test fun legacyLocaleParametersAreSanitizedForAlekseiOnMigration(): Unit = temporary { root ->
        if(!(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH)) return@temporary
        Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        val file=File(root,"settings");LanguageSettingsStore(file)
        val props=Properties().apply { file.inputStream().use { load(it) }
            setProperty("ru-RU.voice","siri-aleksei-source-1112");setProperty("ru-RU.rate","325")
            setProperty("ru-RU.pitch","105");setProperty("ru-RU.volume","80") }
        file.outputStream().use { props.store(it,"legacy locale parameters") }
        assertTrue(File(root,"settings.profiles").delete())
        val migrated=LanguageSettingsStore(file).get("ru-RU")
        assertEquals(LanguageSettings("siri-aleksei-source-1112",325,100,80),migrated)
    }
    @Test fun batchReadIsFreshWithoutRewritingSettings(): Unit = temporary { root ->
        val file=File(root,"settings");val first=LanguageSettingsStore(file)
        val before=file.readBytes();val snapshot=first.all()
        assertEquals(Profiles.all.map { it.locale }.toSet(),snapshot.keys)
        assertArrayEquals(before,file.readBytes())
        val changed=LanguageSettings(ru.id,125,115,65)
        LanguageSettingsStore(file).update("ru-RU",changed)
        assertEquals(changed,first.all().getValue("ru-RU"))
        assertEquals(LanguageSettings(ru.id),snapshot.getValue("ru-RU"))
    }
    @Test fun batchReadDoesNotHideDamagedSettings(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        store.all();file.writeText("settings.version=17\n")
        val damaged=file.readBytes();rejects { store.all() }
        assertArrayEquals(damaged,file.readBytes())
    }
    @Test fun russianAlternativesPreserveDefaultAndNumericSettings(): Unit = temporary { root ->
        val store=LanguageSettingsStore(File(root,"settings"))
        assertEquals("milena-high-1.0.6",store.get("ru-RU").voiceId)
        store.update("ru-RU",LanguageSettings(ru.id,105,105,75))
        listOf("katya-high-2.0.4","milena-compact-1.0.5").forEach { id ->
            store.select(Profiles.all.single { it.id==id })
            assertEquals(LanguageSettings(id),store.get("ru-RU"))
            assertEquals(LanguageSettings(en.id),store.get("en-US"))
        }
    }
    @Test fun localesStayIndependent(): Unit = temporary { root ->
        val store=LanguageSettingsStore(File(root,"settings"));store.update("ru-RU",LanguageSettings(ru.id,125,115,65))
        store.update("en-US",LanguageSettings(en.id,90,105,95));store.select(ru)
        assertEquals(LanguageSettings(ru.id,125,115,65),store.get("ru-RU"));assertEquals(LanguageSettings(en.id,90,105,95),store.get("en-US"))
    }
    @Test fun resetChangesOnlyRequestedLocale(): Unit = temporary { root ->
        val store=LanguageSettingsStore(File(root,"settings"));store.update("ru-RU",LanguageSettings(ru.id,125,115,65))
        store.update("en-US",LanguageSettings(en.id,90,105,95));store.reset("ru-RU")
        assertEquals(LanguageSettings(ru.id),store.get("ru-RU"));assertEquals(LanguageSettings(en.id,90,105,95),store.get("en-US"))
    }
    @Test fun wrongLocaleVoiceRefused(): Unit = temporary { root ->
        val store=LanguageSettingsStore(File(root,"settings"));rejects { store.update("ru-RU",LanguageSettings(en.id)) }
        assertEquals(LanguageSettings(ru.id),store.get("ru-RU"))
    }
    @Test fun boundsAreEnforcedBeforeWriting(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file);val before=file.readBytes()
        listOf(LanguageSettings(ru.id,49),LanguageSettings(ru.id,401),LanguageSettings(ru.id,pitch=49),LanguageSettings(ru.id,pitch=201),LanguageSettings(ru.id,volume=-1),LanguageSettings(ru.id,volume=101)).forEach {
            rejects { store.update("ru-RU",it) };assertArrayEquals(before,file.readBytes())
        }
    }
    @Test fun boundaryValuesPersist(): Unit = temporary { root ->
        val store=LanguageSettingsStore(File(root,"settings"));store.update("ru-RU",LanguageSettings(ru.id,50,200,0))
        assertEquals(LanguageSettings(ru.id,50,200,0),store.get("ru-RU"))
    }
    @Test fun unknownLocaleRefused(): Unit = temporary { root ->
        val store=LanguageSettingsStore(File(root,"settings"));rejects { store.get("zz-ZZ") };rejects { store.update("zz-ZZ",LanguageSettings(ru.id)) }
    }
    @Test fun unknownPropertyDoesNotTriggerSilentReset(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file);file.appendText("\nunknown=true\n");val damaged=file.readBytes()
        rejects { store.get("ru-RU") };assertArrayEquals(damaged,file.readBytes())
    }
    @Test fun staleRemovedVoiceRepairsToCurrentLocaleDefault(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        val before=store.get("en-US").copy(rate=115,pitch=95,volume=70)
        store.update("en-US",before)
        val props=Properties().apply { file.inputStream().use { load(it) };setProperty("en-US.voice","removed-voice-from-older-catalog") }
        file.outputStream().use { props.store(it,"") }
        val reloaded=LanguageSettingsStore(file)
        assertEquals(115,reloaded.get("en-US").rate)
        assertEquals(95,reloaded.get("en-US").pitch)
        assertEquals(70,reloaded.get("en-US").volume)
        assertEquals(Profiles.all.first { it.locale=="en-US" }.id,reloaded.get("en-US").voiceId)
        assertTrue(File(root,"settings.before-stale-selection-repair").isFile)
    }
    @Test fun staleKnownVoiceFromAnotherLocaleRepairsWithoutStartupFailure(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        val props=Properties().apply { file.inputStream().use { load(it) };setProperty("en-US.voice",ru.id) }
        file.outputStream().use { props.store(it,"") }
        val reloaded=LanguageSettingsStore(file)
        assertEquals(Profiles.all.first { it.locale=="en-US" }.id,reloaded.get("en-US").voiceId)
        assertEquals(LanguageSettings(ru.id),reloaded.get("ru-RU"))
        assertTrue(File(root,"settings.before-stale-selection-repair").isFile)
    }
    @Test fun symlinkRefusedWithoutTouchingTarget(): Unit = temporary { root ->
        val target=File(root,"target").apply { writeText("keep") };val file=File(root,"settings")
        Files.createSymbolicLink(file.toPath(),target.toPath());rejects { LanguageSettingsStore(file) };assertEquals("keep",target.readText())
    }
    @Test fun oversizedSettingsRefused(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file);file.writeText("x".repeat(17000));rejects { store.get("ru-RU") }
    }
    @Test fun requestParametersMultiplyPreferences() {
        assertEquals(SpeechParameters(150,132,32),SettingRules.effective(LanguageSettings(ru.id,125,110,80),120,120,40))
    }
    @Test fun multiplicationCannotOverflow() {
        try { SettingRules.effective(LanguageSettings(ru.id,400,200,100),Int.MAX_VALUE,Int.MAX_VALUE,Int.MAX_VALUE); fail("out-of-range request must be rejected") }
        catch(_: IllegalArgumentException) {}
    }
    @Test fun muteIsNotRaisedToAudibleMinimum() {
        assertEquals(0,SettingRules.effective(LanguageSettings(ru.id,volume=0),100,100,100).volume)
    }
    @Test fun knownLegacyMigrationPreservesBothChosenQualitiesAndNumbers(): Unit = temporary { root ->
        val file=File(root,"settings")
        file.writeText("ru-RU.voice=milena-compact-1.0.5\nru-RU.rate=105\nru-RU.pitch=105\nru-RU.volume=75\nen-US.voice=samantha-high-2.0.0\nen-US.rate=95\nen-US.pitch=100\nen-US.volume=85\n")
        val original=file.readBytes();val store=LanguageSettingsStore(file)
        assertEquals(LanguageSettings("milena-compact-1.0.5",105,105,75),store.get("ru-RU"))
        assertEquals(LanguageSettings("samantha-high-2.0.0",95,100,85),store.get("en-US"))
        assertEquals(LanguageSettings("thomas-compact-1.1.1"),store.get("fr-FR"))
        assertEquals(LanguageSettings("monica-compact-1.0.1"),store.get("es-ES"))
        assertArrayEquals(original,File(root,"settings.before-v2").readBytes())
        val migrated=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(migrated,file.readBytes())
    }
    @Test fun damagedLegacyCannotBeReplacedWithDefaults(): Unit = temporary { root ->
        val file=File(root,"settings");file.writeText("ru-RU.voice=milena-compact-1.0.5\nru-RU.rate=bad\nru-RU.pitch=105\nru-RU.volume=75\nen-US.voice=samantha-high-2.0.0\nen-US.rate=95\nen-US.pitch=100\nen-US.volume=85\n")
        val before=file.readBytes();rejects { LanguageSettingsStore(file) };assertArrayEquals(before,file.readBytes());assertFalse(File(root,"settings.before-v2").exists())
    }
    @Test fun routingChoicePersistsAndNumericResetKeepsIt(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        store.update("ru-RU",LanguageSettings(ru.id,125,115,65,"es-ES"));store.reset("ru-RU")
        assertEquals(LanguageSettings(ru.id,latinLocale="es-ES"),LanguageSettingsStore(file).get("ru-RU"))
        assertEquals(LanguageSettings(en.id),store.get("en-US"))
    }
    @Test fun exactFourLanguageMigrationPreservesSelectionsAndAddsEnhancedPortuguese(): Unit = temporary { root ->
        val file=File(root,"settings")
        file.writeText("settings.version=2\nru-RU.voice=milena-compact-1.0.5\nru-RU.rate=105\nru-RU.pitch=105\nru-RU.volume=75\nru-RU.latinLocale=es-ES\nen-US.voice=samantha-high-2.0.0\nen-US.rate=95\nen-US.pitch=100\nen-US.volume=85\nfr-FR.voice=thomas-compact-1.1.1\nfr-FR.rate=95\nfr-FR.pitch=100\nfr-FR.volume=80\nes-ES.voice=monica-compact-1.0.1\nes-ES.rate=100\nes-ES.pitch=100\nes-ES.volume=85\n")
        val original=file.readBytes();val store=LanguageSettingsStore(file)
        assertEquals(LanguageSettings("milena-compact-1.0.5",105,105,75,"es-ES"),store.get("ru-RU"))
        assertEquals(LanguageSettings("samantha-high-2.0.0",95,100,85),store.get("en-US"))
        assertEquals(LanguageSettings("thomas-compact-1.1.1",95,100,80),store.get("fr-FR"))
        assertEquals(LanguageSettings("monica-compact-1.0.1",100,100,85),store.get("es-ES"))
        assertEquals(LanguageSettings("luciana-high-2.1.0"),store.get("pt-BR"))
        assertArrayEquals(original,File(root,"settings.before-v3").readBytes())
        val migrated=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(migrated,file.readBytes())
    }
    @Test fun invalidRoutingAndPartialCurrentSchemaAreNotReset(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        rejects { store.update("ru-RU",LanguageSettings(ru.id,latinLocale="zz-ZZ")) }
        val props=Properties().apply { file.inputStream().use { load(it) };remove("fr-FR.volume") }
        file.outputStream().use { props.store(it,"") };val before=file.readBytes()
        rejects { LanguageSettingsStore(file) };assertArrayEquals(before,file.readBytes())
    }
    @Test fun exactFiveLanguageMigrationPreservesValuesAndAddsEnhancedPolish(): Unit = temporary { root ->
        val file=File(root,"settings")
        val existing=mapOf(
            "ru-RU" to LanguageSettings("milena-compact-1.0.5",105,105,75,"pt-BR"),
            "en-US" to LanguageSettings("samantha-high-2.0.0",95,100,85),
            "fr-FR" to LanguageSettings("thomas-compact-1.1.1",95,100,80),
            "es-ES" to LanguageSettings("monica-compact-1.0.1",100,100,85),
            "pt-BR" to LanguageSettings("luciana-high-2.1.0",110,95,70))
        val props=Properties().apply {
            setProperty("settings.version","3");setProperty("ru-RU.latinLocale","pt-BR")
            existing.forEach { (tag,s) ->
                setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString())
                setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString())
            }
        }
        file.outputStream().use { props.store(it,"previous schema") }
        val original=file.readBytes();val store=LanguageSettingsStore(file)
        existing.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings("ewa-high-2.0.0"),store.get("pl-PL"))
        assertArrayEquals(original,File(root,"settings.before-v4").readBytes())
        val migrated=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(migrated,file.readBytes())
    }
    @Test fun exactSixLanguageMigrationPreservesParametersBeforeAddingGerman(): Unit = temporary { root ->
        val file=File(root,"settings")
        val tags=listOf("ru-RU","en-US","fr-FR","es-ES","pt-BR","pl-PL")
        val existing=tags.mapIndexed { i,tag -> tag to LanguageSettings(Profiles.all.first { it.locale==tag }.id,95+i*5,100+i*5,70+i*5,if(tag=="ru-RU") "pl-PL" else "en-US") }.toMap()
        val props=Properties().apply {
            setProperty("settings.version","4");setProperty("ru-RU.latinLocale","pl-PL")
            existing.forEach { (tag,s) ->
                setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString())
                setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString())
            }
        }
        file.outputStream().use { props.store(it,"previous schema") }
        val original=file.readBytes();val store=LanguageSettingsStore(file)
        existing.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings("markus-high-1.2.0"),store.get("de-DE"))
        assertArrayEquals(original,File(root,"settings.before-v5").readBytes())
        val migrated=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(migrated,file.readBytes())
    }

    @Test fun sevenLanguageMigrationPreservesAllValuesBeforeItalian(): Unit = temporary { root ->
        val file=File(root,"settings");val tags=listOf("ru-RU","en-US","fr-FR","es-ES","pt-BR","pl-PL","de-DE")
        val values=tags.mapIndexed { i,tag -> tag to LanguageSettings(Profiles.all.first { it.locale==tag }.id,95+i*5,100+i*5,65+i*5,if(tag=="ru-RU") "de-DE" else "en-US") }.toMap()
        val props=Properties().apply {
            setProperty("settings.version","5");setProperty("ru-RU.latinLocale","de-DE")
            values.forEach { (tag,s) ->
                setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString())
            }
        }
        file.outputStream().use { props.store(it,"previous seven-language schema") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings(if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.MAUI_RESEARCH) "maui-luca-high-3.0.0" else "luca-high-3.0.0"),store.get("it-IT"));assertArrayEquals(before,File(root,"settings.before-v6").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }
    @Test fun exactEightLanguageMigrationPreservesChoicesAndAddsEnhancedDutch(): Unit = temporary { root ->
        val file=File(root,"settings");val tags=listOf("ru-RU","en-US","fr-FR","es-ES","pt-BR","pl-PL","de-DE","it-IT")
        val values=tags.mapIndexed { i,tag -> tag to LanguageSettings(Profiles.all.first { it.locale==tag }.id,95+i*5,100+i*5,60+i*5,if(tag=="ru-RU") "de-DE" else "en-US") }.toMap()
        val props=Properties().apply {
            setProperty("settings.version","6");setProperty("ru-RU.latinLocale","de-DE")
            values.forEach { (tag,s) ->
                setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString())
            }
        }
        file.outputStream().use { props.store(it,"actual previous shape") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings("xander-high-1.1.5"),store.get("nl-NL"));assertArrayEquals(before,File(root,"settings.before-v7").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }
    @Test fun incompletePreviousEightLanguageSchemaCannotResetWorkingSettings(): Unit = temporary { root ->
        val file=File(root,"settings")
        val store=LanguageSettingsStore(file)
        val props=Properties().apply { file.inputStream().use { load(it) };setProperty("settings.version","6");remove("nl-NL.voice");remove("nl-NL.rate");remove("nl-NL.pitch");remove("nl-NL.volume");remove("de-DE.volume") }
        file.outputStream().use { props.store(it,"damaged previous shape") };val before=file.readBytes()
        rejects { LanguageSettingsStore(file) };assertArrayEquals(before,file.readBytes());assertFalse(File(root,"settings.before-v7").exists())
    }

    @Test fun exactNineLanguageMigrationPreservesChoicesAndAddsEnhancedDanish(): Unit = temporary { root ->
        val file=File(root,"settings");val tags=listOf("ru-RU","en-US","fr-FR","es-ES","pt-BR","pl-PL","de-DE","it-IT","nl-NL")
        val values=tags.mapIndexed { i,tag -> tag to LanguageSettings(Profiles.all.first { it.locale==tag }.id,95+i*5,100+i*5,55+i*5,if(tag=="ru-RU") "nl-NL" else "en-US") }.toMap()
        val props=Properties().apply {
            setProperty("settings.version","7");setProperty("ru-RU.latinLocale","nl-NL")
            values.forEach { (tag,s) ->
                setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString())
            }
        }
        file.outputStream().use { props.store(it,"previous schema7") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings("magnus-high-3.0.0"),store.get("da-DK"));assertArrayEquals(before,File(root,"settings.before-v8").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }
    @Test fun incompleteSchema7CannotResetWorkingChoices(): Unit = temporary { root ->
        val file=File(root,"settings");LanguageSettingsStore(file)
        val props=Properties().apply { file.inputStream().use { load(it) };setProperty("settings.version","7");listOf("voice","rate","pitch","volume").forEach { remove("da-DK.$it") };remove("nl-NL.volume") }
        file.outputStream().use { props.store(it,"damaged previous schema") };val before=file.readBytes()
        rejects { LanguageSettingsStore(file) };assertArrayEquals(before,file.readBytes());assertFalse(File(root,"settings.before-v8").exists())
    }

    @Test fun exactSchema8MigrationPreservesChoicesAndAddsFinnishOnni(): Unit = temporary { root ->
        val file=File(root,"settings");val tags=listOf("ru-RU","en-US","fr-FR","es-ES","pt-BR","pl-PL","de-DE","it-IT","nl-NL","da-DK")
        val values=tags.mapIndexed { i,tag -> tag to LanguageSettings(Profiles.all.first { it.locale==tag }.id,100+i,100,70+i,if(tag=="ru-RU") "da-DK" else "en-US") }.toMap()
        val props=Properties().apply {
            setProperty("settings.version","8");setProperty("ru-RU.latinLocale","da-DK")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema8") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings("onni-high-2.0.0"),store.get("fi-FI"));assertArrayEquals(before,File(root,"settings.before-v9").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }

    @Test fun exactSchema9MigrationPreservesChoicesAndAddsArabicLaila(): Unit = temporary { root ->
        val file=File(root,"settings");val tags=listOf("ru-RU","en-US","fr-FR","es-ES","pt-BR","pl-PL","de-DE","it-IT","nl-NL","da-DK","fi-FI")
        val values=tags.mapIndexed { i,tag -> tag to LanguageSettings(Profiles.all.first { it.locale==tag }.id,100+i,100,65+i,if(tag=="ru-RU") "fi-FI" else "en-US") }.toMap()
        val props=Properties().apply {
            setProperty("settings.version","9");setProperty("ru-RU.latinLocale","fi-FI")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema9") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings("laila-high-2.0.1"),store.get("ar-001"));assertArrayEquals(before,File(root,"settings.before-v10").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }

    @Test fun exactSchema10MigrationPreservesChoicesAndAddsBulgarianDaria(): Unit = temporary { root ->
        val file=File(root,"settings");val tags=listOf("ru-RU","en-US","fr-FR","es-ES","pt-BR","pl-PL","de-DE","it-IT","nl-NL","da-DK","fi-FI","ar-001")
        val values=tags.mapIndexed { i,tag -> tag to LanguageSettings(Profiles.all.first { it.locale==tag }.id,100+i,100,65+i,if(tag=="ru-RU") "fi-FI" else "en-US") }.toMap()
        val props=Properties().apply {
            setProperty("settings.version","10");setProperty("ru-RU.latinLocale","fi-FI")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema10") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings("daria-high-2.1.1"),store.get("bg-BG"));assertArrayEquals(before,File(root,"settings.before-v11").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }

    @Test fun exactSchema26KeepsAllOldChoicesAndAddsTurkish(): Unit = temporary { root ->
        val file=File(root,"settings");val tags=listOf("ru-RU","en-US","fr-FR","es-ES","pt-BR","pl-PL","de-DE","it-IT","nl-NL","da-DK","fi-FI","ar-001","bg-BG","ca-ES","cs-CZ","el-GR","hu-HU","nb-NO","ro-RO","sk-SK","eu-ES","gl-ES","sv-SE","sl-SI","hr-HR","he-IL","id-ID","th-TH")
        val values=tags.mapIndexed { i,tag -> tag to LanguageSettings(if(tag=="sv-SE") "alva-high-2.0.1" else Profiles.all.first { it.locale==tag }.id,100+i,100,60+i,if(tag=="ru-RU") "hr-HR" else "en-US") }.toMap()
        val props=Properties().apply {
            setProperty("settings.version","26");setProperty("ru-RU.latinLocale","hr-HR")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema26") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        // A newly introduced, unset Turkish locale follows existing non-blocked defaults;
        // a saved modern blocked choice must still remain exact on current-schema reload.
        assertEquals(LanguageSettings("cem-high-3.0.2"),store.get("tr-TR"));assertArrayEquals(before,File(root,"settings.before-v27").readBytes())
        assertEquals("Cem Enhanced, версия 3.0.2",Profiles.actionName(Profiles.all.single { it.id=="cem-high-3.0.2" }))
        assertEquals("Cem Enhanced, версия 4.0.1",Profiles.actionName(Profiles.all.single { it.id=="cem-high-4.0.1" }))
        val current=Profile("maui-audrey-premium-3.1.0","fr-FR","Audrey · Maui","Premium","frf/audrey-ml/embedded-premium/2-1-2",emptyList())
        val legacy=Profile("maui-audrey-premium-legacy-3.1.0","fr-FR","Audrey · Maui","Premium","frf/audrey-ml/embedded-premium/2-0-2",emptyList())
        assertEquals("2.1.2",Profiles.packageVersion(current))
        assertEquals("2.0.2",Profiles.packageVersion(legacy))
        store.update("tr-TR",store.get("tr-TR").copy(voiceId="cem-high-4.0.1",rate=115))
        assertEquals(LanguageSettings("cem-high-4.0.1",rate=115),LanguageSettingsStore(file).get("tr-TR"))
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }

    @Test fun exactSchema27KeepsOldVersionsAndAddsVietnamese(): Unit = temporary { root ->
        val file=File(root,"settings");val tags=listOf("ru-RU","en-US","fr-FR","es-ES","pt-BR","pl-PL","de-DE","it-IT","nl-NL","da-DK","fi-FI","ar-001","bg-BG","ca-ES","cs-CZ","el-GR","hu-HU","nb-NO","ro-RO","sk-SK","eu-ES","gl-ES","sv-SE","sl-SI","hr-HR","he-IL","id-ID","th-TH","tr-TR")
        val values=tags.mapIndexed { i,tag -> tag to LanguageSettings(when(tag) { "sv-SE" -> "alva-high-2.0.1"; "tr-TR" -> "cem-high-3.0.2"; else -> Profiles.all.first { it.locale==tag }.id },100+i,100,60+i,if(tag=="ru-RU") "tr-TR" else "en-US") }.toMap()
        val props=Properties().apply {
            setProperty("settings.version","27");setProperty("ru-RU.latinLocale","tr-TR")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema27") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings("linh-high-1.1.1"),store.get("vi-VN"));assertArrayEquals(before,File(root,"settings.before-v28").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }
    @Test fun exactSchema31KeepsLesyaAndAddsAustralianEnglish(): Unit = temporary { root ->
        val file=File(root,"settings")
        val tags=beforeLocale("en-AU")
        val values=tags.associateWith { tag -> LanguageSettings(when(tag) { "uk-UA" -> "lesya-high-1.0.9"; "es-ES" -> "jorge-high-2.1.0"; else -> Profiles.all.first { it.locale==tag }.id },106,94,74,if(tag=="ru-RU") "ms-MY" else "en-US") }
        val props=Properties().apply {
            setProperty("settings.version","31");setProperty("ru-RU.latinLocale","ms-MY")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema31") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings(if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.MAUI_RESEARCH) "maui-karen-high-3.0.0" else "karen-high-3.0.0"),store.get("en-AU"));assertArrayEquals(before,File(root,"settings.before-v32").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }

    @Test fun exactSchema32KeepsKarenAndAddsBritishEnglish(): Unit = temporary { root ->
        val file=File(root,"settings")
        val tags=beforeLocale("en-GB")
        val values=tags.associateWith { tag -> LanguageSettings(when(tag) { "uk-UA" -> "lesya-high-1.0.9"; "en-AU" -> "karen-high-3.0.0"; "es-ES" -> "jorge-high-2.1.0"; else -> Profiles.all.first { it.locale==tag }.id },107,93,73,if(tag=="ru-RU") "ms-MY" else "en-US") }
        val props=Properties().apply {
            setProperty("settings.version","32");setProperty("ru-RU.latinLocale","ms-MY")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema32") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings("oliver-high-2.1.4"),store.get("en-GB"));assertArrayEquals(before,File(root,"settings.before-v33").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }


    @Test fun schema39KeepsChoicesAndAddsJapaneseAndChinese(): Unit = temporary { root ->
        val file=File(root,"settings")
        val values=beforeLocale("ja-JP").associateWith { tag ->
            LanguageSettings(Profiles.all.first { it.locale==tag }.id,111,94,74,if(tag=="ru-RU") "pt-PT" else "en-US")
        }
        val props=Properties().apply {
            setProperty("settings.version","39");setProperty("ru-RU.latinLocale","pt-PT")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema39") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings("kyoko-high-1.0.1"),store.get("ja-JP"))
        assertEquals(LanguageSettings(if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.MAUI_RESEARCH) "maui-tingting-high-2.1.1" else "tingting-high-2.1.1"),store.get("zh-CN"))
        assertArrayEquals(before,File(root,"settings.before-v40").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }


    @Test fun schema45KeepsExactPremiumAndExistingChoicesAddsCanada(): Unit = temporary { root ->
        val file=File(root,"settings")
        val values=beforeLocale("fr-CA").associateWith { tag ->
            LanguageSettings(if(tag=="zh-TW") "meijia-premium-1.0.0" else Profiles.all.first { it.locale==tag }.id,112,96,73,if(tag=="ru-RU") "en-ZA" else "en-US")
        }
        val props=Properties().apply {
            setProperty("settings.version","45");setProperty("ru-RU.latinLocale","en-ZA")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema45") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        val canadianDefault=if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.MAUI_RESEARCH) "maui-amelie-pro-2.0.1" else Profiles.all.filter { it.locale=="fr-CA" }.let { voices ->
            (voices.firstOrNull { it.compatibility!=Compatibility.BLOCKED && it.compatibility!=Compatibility.UNSUPPORTED } ?: voices.first()).id
        }
        assertEquals(LanguageSettings(canadianDefault),store.get("fr-CA"))
        assertArrayEquals(before,File(root,"settings.before-v46").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }

    @Test fun schema49KeepsChileanChoiceAndAddsMexicoAndIndia(): Unit = temporary { root ->
        val file=File(root,"settings")
        val values=beforeLocale("es-MX").associateWith { tag ->
            LanguageSettings(Profiles.all.first { it.locale==tag }.id,111,97,73,if(tag=="ru-RU") "es-CL" else "en-US")
        }
        val props=Properties().apply {
            setProperty("settings.version","49");setProperty("ru-RU.latinLocale","es-CL")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema49") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals(LanguageSettings("angelica-high-2.0.0"),store.get("es-MX"))
        // This fixture predates en-IN. Candidate statuses/order can evolve;
        // require this region and default parameters, not a transient name.
        // A genuinely saved blocked Isha choice is retained below.
        val india=store.get("en-IN")
        assertEquals(LanguageSettings(india.voiceId),india)
        assertEquals("en-IN",Profiles.all.single { it.id==india.voiceId }.locale)
        assertArrayEquals(before,File(root,"settings.before-v50").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }
    @Test fun schema51RetainsSavedIshaAndAddsBhojpuri(): Unit = temporary { root ->
        val file=File(root,"settings")
        val values=beforeLocale("bho-IN").associateWith { tag ->
            LanguageSettings(Profiles.all.first { it.locale==tag }.id,114,93,76,if(tag=="ru-RU") "en-IN" else "en-US")
        }
        val props=Properties().apply {
            setProperty("settings.version","51");setProperty("ru-RU.latinLocale","en-IN")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema51") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals("isha-pro-5.0.0",store.get("en-IN").voiceId)
        assertEquals(LanguageSettings("jaya-high-1.1.1"),store.get("bho-IN"))
        assertArrayEquals(before,File(root,"settings.before-v52").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }
    @Test fun languagePickerPersistsRegionWithoutReplacingRegionalSettings(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        val before=file.readBytes();val regional=store.all()
        assertEquals("en-US",store.preferredRegions().getValue("en"))
        assertArrayEquals(before,file.readBytes()) // Viewing the hierarchy is metadata-only.
        val karen=Profiles.all.single { it.id=="karen-high-3.0.0" }
        store.update("en-AU",LanguageSettings(karen.id,110,105,75))
        store.select(karen)
        val reopened=LanguageSettingsStore(file)
        assertEquals("en-AU",reopened.preferredRegions().getValue("en"))
        assertEquals(LanguageSettings(karen.id,110,105,75),reopened.get("en-AU"))
        assertEquals(regional.getValue("en-US"),reopened.get("en-US"))
        assertEquals(regional.getValue("en-IN"),reopened.get("en-IN"))
        reopened.update("ru-RU",regional.getValue("ru-RU").copy(rate=115))
        reopened.reset("en-AU")
        assertEquals("en-AU",LanguageSettingsStore(file).preferredRegions().getValue("en"))
        assertEquals(regional.getValue("en-US"),reopened.get("en-US"))
    }
    @Test fun wrongLanguageRegionMetadataIsRefusedWithoutFallback(): Unit = temporary { root ->
        val file=File(root,"settings");val store=LanguageSettingsStore(file)
        file.appendText("\nui.en.region=ru-RU\n");val invalid=file.readBytes()
        rejects { store.preferredRegions() };rejects { store.update("ru-RU",LanguageSettings(ru.id)) }
        assertArrayEquals(invalid,file.readBytes())
    }
    @Test fun schema55RetainsRegionalNavigationAndParametersAddsTamilTelugu(): Unit = temporary { root ->
        val file=File(root,"settings")
        val values=beforeLocale("ta-IN").associateWith { tag ->
            LanguageSettings(Profiles.all.first { it.locale==tag }.id,113,94,77,if(tag=="ru-RU") "en-IN" else "en-US")
        }
        val props=Properties().apply {
            setProperty("settings.version","55");setProperty("ru-RU.latinLocale","en-IN")
            setProperty("ui.en.region","en-IE")
            values.forEach { (tag,s) -> setProperty("$tag.voice",s.voiceId);setProperty("$tag.rate",s.rate.toString());setProperty("$tag.pitch",s.pitch.toString());setProperty("$tag.volume",s.volume.toString()) }
        }
        file.outputStream().use { props.store(it,"previous schema55 with regional navigation") };val before=file.readBytes()
        val store=LanguageSettingsStore(file);values.forEach { (tag,s) -> assertEquals(s,store.get(tag)) }
        assertEquals("en-IE",store.preferredRegions().getValue("en"))
        assertEquals("isha-pro-5.0.0",store.get("en-IN").voiceId)
        listOf("ta-IN","te-IN").forEach { tag -> assertEquals(LanguageSettings(Profiles.all.single { it.locale==tag }.id),store.get(tag)) }
        assertArrayEquals(before,File(root,"settings.before-v56").readBytes())
        val after=file.readBytes();LanguageSettingsStore(file);assertArrayEquals(after,file.readBytes())
    }
}
