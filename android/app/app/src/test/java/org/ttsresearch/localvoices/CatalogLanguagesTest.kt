package org.ttsresearch.localvoices

import org.junit.Assert.assertEquals
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogLanguagesTest {
    @Test fun remainingLegacyPremiumPinsAreDistinctAndNotYetVerified() {
        val expected=listOf(
            Triple("maui-emma-premium-legacy-3.0.0","it-IT","7718d83eef1b8cc6422e5f327033a4451f48edd04711d52de51fdfc6216d85b7"),
            Triple("maui-kiyara-premium-legacy-1.0.0","hi-IN","684d86a33f86d9da0350fba2c09a36238d84ad76fa45eeb52a5e517342e5aa8d"),
            Triple("maui-isha-premium-legacy-1.0.0","en-IN","1754bce0c8ff205f49192a760573abd07aac80dbead0a18e0129f8316e43f45b"),
            Triple("maui-yuna-premium-4.0.0","ko-KR","56288052489f08434733462fbf433ac1668d59c29b79e7517331283b4369126f"),
            Triple("maui-matilda-premium-legacy-1.0.0","en-AU","09a8c6ae1113713d88ff5d77f664c6f1d4b858f9912b97be148b500e0c0b690f")
        )
        Profiles.enableMauiResearch(MauiBackend.PROFILES)
        expected.forEach { (id,locale,sha) ->
            val p=MauiBackend.PROFILES.single { it.id==id }
            assertEquals(locale,p.locale)
            assertEquals(locale,p.headerLocale)
            assertEquals(Backend.MAUI_RESEARCH,p.backend)
            assertEquals("embedded-premium",p.operatingPoint)
            assertEquals(Compatibility.VERIFIED,p.compatibility)
            assertEquals(sha,Profiles.archive(p).sha256)
            assertTrue(p.files.size==2 && p.files.all { it.sha256.matches(Regex("[a-f0-9]{64}")) })
            assertTrue(Profiles.sampleText(p).isNotBlank())
            assertTrue(MauiBackend.PROFILES.none { other -> other.id!=id && other.files==p.files })
        }
        assertEquals(Compatibility.VERIFIED,MauiBackend.PROFILES.single { it.id=="maui-karen-premium-legacy-1.0.0" }.compatibility)
    }
    @Test fun pinnedPickerLocalesReachExactAndroidLanguageMapping() {
        for (tag in CatalogLanguages.tags) {
            val api=Profiles.apiLocale(tag)
            val iso3=ttsLanguageCodes(tag)
            val iso2=java.util.Locale.forLanguageTag(api)
            assertEquals(tag,api,rawTtsRequestLocale(iso3[0],iso3[1]))
            assertEquals(tag,api,rawTtsRequestLocale(iso2.language,iso2.country))
        }
        assertEquals(null,rawTtsRequestLocale("fr","IND"))
        assertEquals(null,rawTtsRequestLocale("zho","USA"))
    }
    @Test fun confirmedCatalogKeepsExactBackendsAndExcludesUnfinishedPaths() {
        val source=Profiles.all.first()
        val verified=source.copy(id="verified",compatibility=Compatibility.VERIFIED)
        val research=source.copy(id="research",backend=Backend.MAUI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL)
        val unfinished=listOf(Compatibility.NOT_TESTED,Compatibility.BLOCKED,Compatibility.UNSUPPORTED)
            .map { source.copy(id=it.name,compatibility=it) }
        assertEquals(listOf(verified,research),Profiles.confirmedCatalog(listOf(verified)+unfinished+research))
        assertEquals(Compatibility.BLOCKED,unfinished[1].compatibility)
    }
    @Test fun unifiedPrivateCatalogContainsEveryConfirmedBackendAndNoBlockedPickerRow() {
        org.junit.Assume.assumeTrue(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH &&
            BuildConfig.MAUI_RESEARCH && BuildConfig.ELOQUENCE_RESEARCH && BuildConfig.OPENEVV_RESEARCH)
        Profiles.enableEloquenceResearch(EloquenceBackend.PROFILES)
        Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        Profiles.enableMauiResearch(MauiBackend.PROFILES)
        assertEquals(21,SimoneBackend.PROFILES.size)
        assertEquals(152,MauiBackend.PROFILES.size)
        assertEquals(MauiBackend.PROFILES.size,MauiBackend.PROFILES.map { it.id }.distinct().size)
        assertEquals(7,EloquenceBackend.PROFILES.size)
        val expected=Profiles.confirmedCatalog(SimoneBackend.PROFILES+MauiBackend.PROFILES+EloquenceBackend.PROFILES).map { it.id }.toSet()
        val catalog=Profiles.confirmedCatalog(Profiles.all)
        assertTrue(catalog.map { it.id }.containsAll(expected))
        assertEquals(243,catalog.size)
        assertEquals(1,catalog.count { it.id=="siri-xander-neural-1045" && it.locale=="en-ZA" &&
            it.backend==Backend.SIRI_RESEARCH && it.compatibility==Compatibility.EXPERIMENTAL })
        assertTrue(catalog.any { it.id=="siri-aaron-natural-5030" && it.locale=="en-US" })
        assertEquals(catalog.size,catalog.map { it.id }.distinct().size)
        assertTrue(catalog.all { it.compatibility in setOf(Compatibility.VERIFIED,Compatibility.EXPERIMENTAL) })
        assertEquals(CatalogLanguages.tags.toSet(),catalog.map { it.locale }.toSet())
        assertTrue(catalog.none { it.id=="aasing-high-1.0.0" || it.id=="kiyara-high-1.0.4" })
        assertTrue(catalog.any { it.id=="maui-aasing-high-1.0.0" && it.backend==Backend.MAUI_RESEARCH })
    }
    @Test fun yuriVop201HasSeparateExactMauiFilesWithoutChangingTheWorkingYuri() {
        val legacy=MauiBackend.PROFILES.single { it.id=="maui-yuri-high-legacy-2.0.0" }
        val working=MauiBackend.PROFILES.single { it.id=="maui-yuri-high-2.0.0" }
        assertEquals(Compatibility.VERIFIED,legacy.compatibility)
        assertEquals("ru-RU",legacy.locale)
        assertEquals(working.nativeName,legacy.nativeName)
        assertEquals("rur/yuri/embedded-high/2-0-1",legacy.packageKey)
        assertEquals("rur/yuri/embedded-high/3-0-0",working.packageKey)
        assertEquals(52474850L,legacy.files.sumOf { it.bytes })
        assertTrue(legacy.files.none { it in working.files })
        assertEquals("9cebb0048d7c14f19384304c674ee72d87207f7142b8735636ed637beb645105",Profiles.archive(legacy).sha256)
        assertTrue(Profiles.archive(legacy)!=Profiles.archive(working))
        assertTrue(legacy in Profiles.confirmedCatalog(listOf(legacy,working)))
    }

    @Test fun magedHighLegacyPinsNativeHeaderAndDistinctPackage() {
        val legacy=MauiBackend.PROFILES.single { it.id=="maui-maged-high-4.0.0" }
        val current=MauiBackend.PROFILES.single { it.id=="maui-maged-high-4.0.1" }
        assertEquals("ar-001",legacy.locale)
        assertEquals("arb-001",legacy.headerLocale)
        assertEquals("Maged-Ml",legacy.nativeName)
        assertEquals("embedded-high",legacy.operatingPoint)
        assertEquals("arw/maged-ml/embedded-high/2-0-0",legacy.packageKey)
        assertEquals(261001759L,legacy.files.sumOf { it.bytes })
        assertEquals("dcbb6ce8f04bb9205a18e2d33ebd7223174953112bae87dd7d1e59ea934547c7",Profiles.archive(legacy).sha256)
        assertTrue(Profiles.archive(legacy)!=Profiles.archive(current))
        assertTrue(Profiles.sampleText(legacy).startsWith("مرحباً."))
        Profiles.enableMauiResearch(MauiBackend.PROFILES)
    }
    @Test fun nathanLegacyPinsOriginalVoiceAndVop() {
        val legacy=MauiBackend.PROFILES.single { it.id=="maui-nathan-high-1.0.0" }
        val current=MauiBackend.PROFILES.single { it.id=="maui-nathan-high-2.0.0" }
        assertEquals("en-US",legacy.locale)
        assertEquals("en-US",legacy.headerLocale)
        assertEquals("Nathan",legacy.nativeName)
        assertEquals("enu/nathan/embedded-high/2-0-0",legacy.packageKey)
        assertEquals(137125829L,legacy.files.sumOf { it.bytes })
        assertEquals("215bc145190e07b838b3233c9b8301cf5135edc0ce89d354ab40f8085f0ec4d4",Profiles.archive(legacy).sha256)
        assertTrue(Profiles.archive(legacy)!=Profiles.archive(current))
        assertEquals("Hello. This is Nathan's English voice. You can adjust the rate, pitch, and volume.",Profiles.sampleText(legacy))
        Profiles.enableMauiResearch(MauiBackend.PROFILES)
    }
    @Test fun juanLegacyPinsDistinctVopAndArchive() {
        val legacy=MauiBackend.PROFILES.single { it.id=="maui-juan-high-2.0.0" }
        val current=MauiBackend.PROFILES.single { it.id=="maui-juan-high-3.0.0" }
        assertEquals("es-MX",legacy.locale)
        assertEquals("es-MX",legacy.headerLocale)
        assertEquals("Juan",legacy.nativeName)
        assertEquals("spm/juan/embedded-high/2-0-0",legacy.packageKey)
        assertEquals(59467690L,legacy.files.sumOf { it.bytes })
        assertEquals("c51b9938b522b56f380c62d5aef36bf828bb7e178b3d219dbbfd1ea99c4084dd",Profiles.archive(legacy).sha256)
        assertTrue(Profiles.archive(legacy)!=Profiles.archive(current))
        assertTrue(Profiles.sampleText(legacy).startsWith("Hola."))
        Profiles.enableMauiResearch(MauiBackend.PROFILES)
    }
    @Test fun marisolLegacyPinsHighVopRatherThanExistingPro() {
        val legacy=MauiBackend.PROFILES.single { it.id=="maui-marisol-high-4.0.0" }
        val pro=MauiBackend.PROFILES.single { it.id=="maui-marisol-high-3.1.1" }
        assertEquals("es-ES",legacy.locale)
        assertEquals("es-ES",legacy.headerLocale)
        assertEquals("Marisol-Ml",legacy.nativeName)
        assertEquals("embedded-high",legacy.operatingPoint)
        assertEquals("spe/marisol-ml/embedded-high/3-0-0",legacy.packageKey)
        assertEquals(145051730L,legacy.files.sumOf { it.bytes })
        assertEquals("4fee7c055926f24f0a0a3b0f6f6e88530e938be23bd6669fc686c4863f9cec1f",Profiles.archive(legacy).sha256)
        assertTrue(Profiles.archive(legacy)!=Profiles.archive(pro))
        assertTrue(Profiles.sampleText(legacy).startsWith("Hola."))
        Profiles.enableMauiResearch(MauiBackend.PROFILES)
    }
    @Test fun binbinPinsVoiceVersionAndDistinctHeaderLocale() {
        val candidate=MauiBackend.PROFILES.single { it.id=="maui-binbin-high-2.0.1" }
        assertEquals("zh-CN",candidate.locale)
        assertEquals("cmn-CN",candidate.headerLocale)
        assertEquals("Binbin-Ml",candidate.nativeName)
        assertEquals("mnc/binbin-ml/embedded-high/3-1-2",candidate.packageKey)
        assertEquals(Compatibility.VERIFIED,candidate.compatibility)
        assertEquals(43332927L,candidate.files.sumOf { it.bytes })
        assertTrue(!Profiles.sampleText(candidate).contains("婷婷"))
        assertEquals("147d34fa18ff9181fde4115aafe03682cd65090fa3a94400606a4e2a7c858418",Profiles.archive(candidate).sha256)
    }
    @Test fun privateDebugKeepsCandidatesWithoutCallingThemConfirmed() {
        org.junit.Assume.assumeTrue(BuildConfig.PRIVATE_RESEARCH && BuildConfig.DEBUG && BuildConfig.MAUI_RESEARCH)
        Profiles.enableMauiResearch(MauiBackend.PROFILES)
        val bobo=MauiBackend.PROFILES.single { it.id=="maui-bobo-high-1.1.0" }
        assertEquals("cmn-CN",bobo.headerLocale)
        val candidate=Profiles.all.single { it.id=="aasing-high-1.0.0" }
        assertEquals(Compatibility.BLOCKED_METADATA,candidate.compatibility)
        assertTrue(Profiles.catalog.any { it.id==bobo.id })
        assertTrue(Profiles.catalog.any { it.id==candidate.id })
        assertTrue(Profiles.confirmedCatalog(Profiles.all).none { it.id==candidate.id })
        assertTrue(!Profiles.sampleText(bobo).contains("婷婷"))
    }
    @Test fun catarinaPinsUnmodifiedPsolaPackage() {
        val profile=MauiBackend.PROFILES.single { it.id=="maui-catarina-high-2.0.0" }
        assertEquals("pt-PT",profile.locale)
        assertEquals("pt-PT",profile.headerLocale)
        assertEquals("Catarina",profile.nativeName)
        assertEquals("ptp/catarina/embedded-high/2-0-0",profile.packageKey)
        assertEquals(56803382L,profile.files.sumOf { it.bytes })
        assertTrue(Profiles.sampleText(profile).contains("Catarina"))
        assertEquals("5c3e802c64e23ff16823a22555b552d9fa9ff7ccd586f96bae8ac095d710b7a8",Profiles.archive(profile).sha256)
    }
    @Test fun chantalAndClaireKeepDistinctVersionAndNativeName() {
        val chantal=MauiBackend.PROFILES.single { it.id=="maui-chantal-high-2.1.0" }
        val claire=MauiBackend.PROFILES.single { it.id=="maui-claire-high-2.0.0" }
        assertEquals("fr-CA",chantal.headerLocale)
        assertEquals("Chantal",chantal.nativeName)
        assertEquals(53324507L,chantal.files.sumOf { it.bytes })
        assertEquals("nl-NL",claire.headerLocale)
        assertEquals("Claire-Ml",claire.nativeName)
        assertEquals("dun/claire-ml/embedded-high/3-0-2",claire.packageKey)
        assertEquals(224772124L,claire.files.sumOf { it.bytes })
        assertTrue(Profiles.sampleText(chantal).contains("Chantal"))
        assertTrue(Profiles.sampleText(claire).contains("Claire"))
        assertEquals("aef785f0b0e74862e9d04f25b8fd7d8207a2ca51e5d6397fe5312b1e623f0d39",Profiles.archive(claire).sha256)
    }
    @Test fun danielEmmaAndEvanPinDistinctVoiceAndOperatingPointVersions() {
        val expected=listOf(
            Triple("maui-daniel-high-2.0.0","eng/daniel/embedded-high/2-0-1",170381126L),
            Triple("maui-emma-high-5.0.0","iti/emma/embedded-high/5-0-1",219259614L),
            Triple("maui-evan-high-1.0.1","enu/evan/embedded-high/2-0-1",290838678L))
        for((id,key,bytes) in expected) {
            val profile=MauiBackend.PROFILES.single { it.id==id }
            assertEquals(key,profile.packageKey)
            assertEquals(bytes,profile.files.sumOf { it.bytes })
            assertEquals(profile.locale,profile.headerLocale)
            assertEquals("embedded-high",profile.operatingPoint)
            assertEquals(64,Profiles.archive(profile).sha256.length)
            assertTrue(Profiles.sampleText(profile).contains(profile.nativeName))
        }
    }
    @Test fun federicaVariantsAndBrazilianVoicesKeepExactOperatingPoints() {
        val premium=MauiBackend.PROFILES.single { it.id=="maui-federica-premium-2.0.0" }
        val high=MauiBackend.PROFILES.single { it.id=="maui-federica-high-3.0.0" }
        val felipe=MauiBackend.PROFILES.single { it.id=="maui-felipe-high-1.0.0" }
        val fernanda=MauiBackend.PROFILES.single { it.id=="maui-fernanda-high-2.0.0" }
        assertEquals("Premium",premium.quality)
        assertEquals("embedded-premium",premium.operatingPoint)
        assertEquals(197532486L,premium.files.sumOf { it.bytes })
        assertEquals("Enhanced",high.quality)
        assertEquals("embedded-high",high.operatingPoint)
        assertEquals(155745101L,high.files.sumOf { it.bytes })
        assertTrue(Profiles.archive(premium)!=Profiles.archive(high))
        assertEquals("ptb/felipe/embedded-high/1-1-3",felipe.packageKey)
        assertEquals(46817952L,felipe.files.sumOf { it.bytes })
        assertEquals("Enhanced",fernanda.quality)
        assertEquals("embedded-pro",fernanda.operatingPoint)
        assertEquals(42738664L,fernanda.files.sumOf { it.bytes })
    }
    @Test fun fungHanAndIsabelaKeepExactRegionalHeaderAndVoiceVersions() {
        val expected=listOf(
            Triple("maui-fung-premium-2.0.0","yue-HK",54500357L),
            Triple("maui-han-premium-1.0.0","cmn-CN",60195974L),
            Triple("maui-han-high-2.0.0","cmn-CN",43719266L),
            Triple("maui-isabela-high-1.0.1","es-AR",116265676L))
        for((id,header,bytes) in expected) {
            val p=MauiBackend.PROFILES.single { it.id==id }
            assertEquals(header,p.headerLocale)
            assertEquals(bytes,p.files.sumOf { it.bytes })
            assertEquals(64,Profiles.archive(p).sha256.length)
            assertEquals(if("premium" in id) "embedded-premium" else "embedded-high",p.operatingPoint)
        }
        val variants=MauiBackend.PROFILES.filter { it.nativeName=="Han-Ml" }
        assertEquals(2,variants.size)
        assertEquals(2,variants.map { Profiles.archive(it) }.distinct().size)
    }
    @Test fun eloquencePreviewDoesNotNameAnotherBackendVoice() {
        for((tag,name) in listOf("zh-CN" to "Tingting","fr-CA" to "Amelie")) {
            val base=Profiles.all.first { it.locale==tag }
            val text=Profiles.sampleText(base.copy(backend=Backend.ELOQUENCE_RESEARCH))
            assertTrue(!text.contains(name,ignoreCase=true))
            assertTrue(!text.contains(if(tag=="zh-CN") "婷婷" else "Amélie",ignoreCase=true))
            assertTrue(text.length>20)
        }
    }
    @Test fun worldRegionSurvivesLegacyServiceLanguageQuery() {
        assertArrayEquals(arrayOf("ara","001",""),ttsLanguageCodes("ar-001"))
    }
    @Test fun legacyServiceLanguageQueryKeepsOrdinaryIso3Codes() {
        assertArrayEquals(arrayOf("rus","RUS",""),ttsLanguageCodes("ru-RU"))
        assertArrayEquals(arrayOf("eng","GBR",""),ttsLanguageCodes("en-GB-u-sd-gbsct"))
        assertArrayEquals(arrayOf("wuu","CHN",""),ttsLanguageCodes("wuu-CN"))
        assertArrayEquals(arrayOf("guj","IND",""),ttsLanguageCodes("gu-IN"))
        assertArrayEquals(arrayOf("pan","IND",""),ttsLanguageCodes("pa-IN"))
        assertArrayEquals(arrayOf("ori","IND",""),ttsLanguageCodes("or-IN"))
    }
    @Test fun pinnedSnapshotHasAll64RegionalTags() {
        assertEquals(64,CatalogLanguages.pinnedTags.size)
        assertEquals(64,CatalogLanguages.pinnedTags.toSet().size)
        assertTrue(CatalogLanguages.pinnedTags.containsAll(listOf("ru-RU","en-US","en-GB-u-sd-gbsct","zh-CN-u-sd-cnsc")))
    }

    @Test fun preparedProfilesAreRowsInsidePinnedCatalog() {
        assertTrue(Profiles.all.all { it.locale in CatalogLanguages.tags })
    }

    @Test fun unpreparedRegionalTagHasHonestDisplayName() {
        assertEquals("English — Scotland",CatalogLanguages.display("en-GB-u-sd-gbsct"))
        assertEquals("中文 — 四川",CatalogLanguages.display("zh-CN-u-sd-cnsc"))
    }
    @Test fun navigationGroups44LanguagesWithoutLosingAnyPinnedRegion() {
        assertEquals(44,CatalogLanguages.pinnedTags.map(CatalogLanguages::base).distinct().size)
        assertEquals(CatalogLanguages.tags,CatalogLanguages.languages.flatMap(CatalogLanguages::regions))
        assertEquals("English",CatalogLanguages.title("en-GB-u-sd-gbsct"))
        assertEquals("Scotland",CatalogLanguages.regionTitle("en-GB-u-sd-gbsct"))
        assertEquals("Валенсия",CatalogLanguages.regionTitle("ca-ES-u-sd-esvc"))
        assertEquals("en-US",CatalogLanguages.defaultRegion("en"))
        assertEquals("fa-IR",CatalogLanguages.defaultRegion("fa"))
    }
    @Test fun englishPinnedNavigationAndSearchDoNotChangeCatalog() {
        assertEquals("en",CatalogLanguages.navigationLanguages.first())
        assertEquals(CatalogLanguages.languages.toSet(),CatalogLanguages.navigationLanguages.toSet())
        assertTrue(CatalogLanguages.matchesLanguage("ru","russian"))
        assertTrue(CatalogLanguages.matchesLanguage("en","Ireland"))
        assertTrue(CatalogLanguages.matchesLanguage("en","Samantha","Samantha"))
        assertTrue(!CatalogLanguages.matchesLanguage("ar","Ireland"))
    }
}
