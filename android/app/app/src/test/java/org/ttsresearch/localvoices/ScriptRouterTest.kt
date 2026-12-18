package org.ttsresearch.localvoices
import org.junit.Assert.*
import org.junit.Test
class ScriptRouterTest {
    @Test fun primaryTextNoticeIsNotAnUnsupportedLanguageClaim() {
        assertEquals("This part could not be read.",ForeignTextPolicy.textNotice("en-US"))
        assertTrue(ForeignTextPolicy.textNotice("fr-CA").contains("passage"))
        assertTrue(ForeignTextPolicy.textNotice("it-IT").contains("passaggio"))
        assertEquals("这段文字无法朗读。",ForeignTextPolicy.textNotice("zh-CN"))
        assertEquals("這段文字無法朗讀。",ForeignTextPolicy.textNotice("zh-TW"))
    }
    @Test fun researchRecoveryDoesNotTurnInfrastructureErrorsIntoSpeech() {
        val siri=SimoneTextFrontend.UnsupportedText("unsupported foreign script")
        val eci=EloquenceBackend.TextRefused("unmappable character")
        assertTrue(ForeignTextPolicy.recoverableResearchText(Backend.SIRI_RESEARCH,siri))
        assertTrue(ForeignTextPolicy.recoverableResearchText(Backend.ELOQUENCE_RESEARCH,eci))
        assertFalse(ForeignTextPolicy.recoverableResearchText(Backend.SIRI_RESEARCH,eci))
        for(backend in listOf(Backend.MAUI_RESEARCH,Backend.SIRI_RESEARCH,Backend.ELOQUENCE_RESEARCH)) {
            assertFalse(ForeignTextPolicy.recoverableResearchText(backend,java.io.IOException("missing model")))
            assertFalse(ForeignTextPolicy.recoverableResearchText(backend,IllegalStateException("hash/owner/PCM capacity failure")))
            assertFalse(ForeignTextPolicy.recoverableResearchText(backend,IllegalArgumentException("invalid model output")))
        }
    }
    @Test fun namedSiriPrimaryRoutesCyrillicToSelectedRussianWithoutChangingEnglishRegion() {
        val primary=Profiles.all.single { it.id=="samantha-high-2.0.0" }.copy(
            id="siri-simone-neural-1276",backend=Backend.SIRI_RESEARCH)
        val secondary=Profiles.all.single { it.id=="milena-compact-1.0.5" }
        val text="The selected English voice is reading. Русский фрагмент читает выбранный голос. English reading continues."
        val segments=ScriptRouter.split(text,primary.locale,preferredRegions=mapOf("en" to "en-AU"),allowUnmappedScripts=true)
        assertEquals(listOf("en-US","ru-RU","en-US"),segments.map { it.locale })
        val profiles=segments.map {
            ForeignTextPolicy.profile(primary,if(it.locale==secondary.locale) secondary else null,setOf(primary.id,secondary.id))
        }
        assertEquals(listOf(primary,secondary,primary),profiles)
        assertEquals(primary,ForeignTextPolicy.profile(primary,secondary,setOf(primary.id)))
    }
    @Test fun mauiKeepsExactPrimaryAndSelectedRegionalSecondary() {
        val primary=Profiles.all.single { it.id=="tingting-high-2.1.1" }.copy(
            id="maui-tingting-high-2.1.1",backend=Backend.MAUI_RESEARCH)
        val secondary=Profiles.all.single { it.id=="karen-high-3.0.0" }.copy(
            id="maui-karen-high-3.0.0",backend=Backend.MAUI_RESEARCH)
        val text="婷婷现在用中文朗读。 The selected English voice reads this sentence. 现在回到中文朗读。"
        val segments=ScriptRouter.split(text,primary.locale,preferredRegions=mapOf("en" to "en-AU"),allowUnmappedScripts=true)
        assertEquals(listOf("zh-CN","en-AU","zh-CN"),segments.map { it.locale })
        assertEquals(text,segments.joinToString("") { it.text })
        val available=setOf(primary.id,secondary.id)
        assertEquals(listOf(primary,secondary,primary),segments.map {
            ForeignTextPolicy.profile(primary,if(it.locale==secondary.locale) secondary else null,available)
        })
        assertEquals(primary,ForeignTextPolicy.profile(primary,secondary,setOf(primary.id)))
        val vocalizer=Profiles.all.single { it.id=="samantha-high-2.0.0" }
        assertEquals(vocalizer,ForeignTextPolicy.profile(primary,vocalizer,setOf(primary.id,vocalizer.id)))
    }
    @Test fun whitespaceOnlyHasNoNativeSpeechSegments() {
        for(text in listOf("", " ", "\n", "\r\n\t", "\u00A0\u2007\u202F")) {
            assertFalse(ScriptRouter.hasSpeechContent(text))
            val spoken=ScriptRouter.split(text,"ru-RU",allowUnmappedScripts=true)
                .filter { ScriptRouter.hasSpeechContent(it.text) }
            assertTrue("Blank separators must reach neutral completion",spoken.isEmpty())
        }
    }
    @Test fun punctuationOnlyIncludesUnderscoresAndCommonTextSeparators() {
        val examples=listOf(
            "_", "___", "———", "... … , ; : ! ?", "/ \\ |",
            "( ) [ ] { } < >", "\" ' « » “ ” ‘ ’",
            "# * @ & % + − × ÷ = ~ ^", "$ € ₽ © ® ™",
            "• ★ ✓ ❌", "🔻 🙂 👨‍👩‍👧‍👦",
            "\u200B\u200D\uFE0F\u202A\u202C", "\u0301\u0308",
            "\n\t ___ \u00A0\n"
        )
        for(text in examples) {
            assertFalse("Must not require native speech: $text",ScriptRouter.hasSpeechContent(text))
            val spoken=ScriptRouter.split(text,"ru-RU",allowUnmappedScripts=true)
                .filter { ScriptRouter.hasSpeechContent(it.text) }
            assertTrue("Must use the existing neutral completion: $text",spoken.isEmpty())
        }
    }
    @Test fun specialCharactersInsideWordsAndNumbersAreNotBlindlyRemoved() {
        val examples=listOf(
            "Имя_файла: /папка\\файл; цена 10 ₽, скидка 5%. (Пример) — готово!",
            "file_name: https://example.test/a_b?q=1&x=2; a+b=3, 10%. #tag @name 🙂"
        )
        for(text in examples) {
            assertTrue(ScriptRouter.hasSpeechContent(text))
            val raw=ScriptRouter.split(text,"ru-RU",allowUnmappedScripts=true)
            assertEquals(text,raw.joinToString("") { it.text })
            val spoken=raw.filter { ScriptRouter.hasSpeechContent(it.text) }
            val lettersAndDigits=text.codePoints().filter { Character.isLetterOrDigit(it) }.toArray()
            val routedLettersAndDigits=spoken.joinToString("") { it.text }.codePoints()
                .filter { Character.isLetterOrDigit(it) }.toArray()
            assertArrayEquals("Words and numbers must remain intact",lettersAndDigits,routedLettersAndDigits)
        }
        assertTrue(ScriptRouter.hasSpeechContent("123_456"))
    }
    @Test fun neutralCompletionKeepsPcm16FrameAlignmentAtActualSampleRate() {
        val pcm=ForeignTextPolicy.silentCompletionPcm(NativeBackend.SAMPLE_RATE)
        assertEquals(2204,pcm.size)
        assertEquals(0,pcm.size%2)
        assertTrue(pcm.all { it==0.toByte() })
    }
    @Test fun leadingEmojiIsNotTreatedAsAFailedPrimaryUtterance() {
        val text="🔻 Claude Mythos 5 нашёл настройки. Продолжаем чтение."
        val raw=ScriptRouter.split(text,"ru-RU",preferredRegions=mapOf("en" to "en-IE"),allowUnmappedScripts=true)
        assertEquals(text,raw.joinToString("") { it.text })
        assertFalse(ScriptRouter.hasSpeechContent(raw.first().text))
        val spoken=raw.filter { ScriptRouter.hasSpeechContent(it.text) }
        assertEquals(listOf("en-IE","ru-RU"),spoken.map { it.locale })
        assertTrue(spoken.first().text.startsWith("Claude"))
        assertTrue(ScriptRouter.hasSpeechContent("123"))
        assertFalse(ScriptRouter.hasSpeechContent("🔻 — …"))
    }
    @Test fun explicitScottishProfileRestoresItsCatalogRegionWithoutGuessing() {
        val tag="en-GB-u-sd-gbsct"
        assertEquals("en-GB",Profiles.apiLocale(tag))
        assertEquals(tag,Profiles.requestLocale("en-GB","fiona-high-1.0.2"))
        assertEquals("en-GB",Profiles.requestLocale("en-GB","oliver-high-2.1.4"))
        assertEquals("en-GB",Profiles.requestLocale("en-GB",null))
        val text="Fiona reads Scottish English. Русский текст."
        val segments=ScriptRouter.split(text,tag)
        assertEquals(listOf(tag,"ru-RU"),segments.map { it.locale })
        assertEquals(text,segments.joinToString("") { it.text })
    }
    @Test fun namedProfileCannotOverrideAnUnrelatedRequestLocale() {
        try { Profiles.requestLocale("en-US","fiona-high-1.0.2");fail("No regional substitution") }
        catch(_: IllegalArgumentException) {}
        try { Profiles.requestLocale("en-GB","absent-voice");fail("No unknown voice fallback") }
        catch(_: IllegalStateException) {}
    }
    @Test fun bulgarianUsesExplicitCyrillicLocaleAndEnglishLatinRoute() {
        val text="Здравейте. Днес четем книга на български език."
        assertEquals(listOf(Segment("bg-BG",text)),ScriptRouter.split(text,"bg-BG"))
        val mixed="Дария чете. Android reads English. Готово."
        val segments=ScriptRouter.split(mixed,"bg-BG")
        assertEquals(listOf("bg-BG","en-US","bg-BG"),segments.map { it.locale })
        assertEquals(mixed,segments.joinToString("") { it.text })
        // Cyrillic languages cannot be guessed from letters alone.
        assertEquals(listOf(Segment("bg-BG","Русский текст")),ScriptRouter.split("Русский текст","bg-BG"))
    }
    @Test fun danishAccentedLatinUsesExplicitLocaleWithoutEnglishGuess() {
        val text="Goddag. I dag læser vi en bog på dansk."
        assertEquals(listOf(Segment("da-DK",text)),ScriptRouter.split(text,"da-DK"))
        val mixed="Magnus læser. Русский текст."
        val segments=ScriptRouter.split(mixed,"da-DK")
        assertEquals(listOf("da-DK","ru-RU"),segments.map { it.locale })
        assertEquals(mixed,segments.joinToString("") { it.text })
        assertEquals(listOf(Segment("da-DK","English words")),ScriptRouter.split("English words","da-DK"))
    }

    @Test fun finnishUsesExplicitLocaleWithoutEnglishGuess() {
        val text="Hyvää päivää. Kirja on valmis suomeksi."
        assertEquals(listOf(Segment("fi-FI",text)),ScriptRouter.split(text,"fi-FI"))
        assertEquals(listOf("fi-FI","ru-RU"),ScriptRouter.split("Onni lukee. Русский текст.","fi-FI").map { it.locale })
    }

    @Test fun arabicUsesExplicitLocaleAndSwitchesOnlyExistingCyrillicRoute() {
        val text="مرحبًا، هذا نص عربي قصير."
        assertEquals(listOf(Segment("ar-001",text)),ScriptRouter.split(text,"ar-001"))
        assertEquals(listOf("ar-001","ru-RU"),ScriptRouter.split("ليلى تقرأ. Русский текст.","ar-001").map { it.locale })
    }

    @Test fun dutchUsesExplicitLocaleAndOnlyExistingScriptSwitch() {
        val text="Goedendag, het boek is klaar. We lezen in het Nederlands."
        assertEquals(listOf(Segment("nl-NL",text)),ScriptRouter.split(text,"nl-NL"))
        val mixed="Xander leest. Русский текст."
        val segments=ScriptRouter.split(mixed,"nl-NL")
        assertEquals(listOf("nl-NL","ru-RU"),segments.map { it.locale })
        assertEquals(mixed,segments.joinToString("") { it.text })
        assertEquals(listOf(Segment("nl-NL","English words remain in the explicitly requested Latin language.")),
            ScriptRouter.split("English words remain in the explicitly requested Latin language.","nl-NL"))
    }

    @Test fun italianIsExplicitNotAnEnglishGuess() {
        val text="Buongiorno, il libro è pronto. Leggiamo in italiano."
        assertEquals(listOf(Segment("it-IT",text)),ScriptRouter.split(text,"it-IT"))
        assertEquals(listOf("it-IT","ru-RU"),ScriptRouter.split("Luca legge. Русский текст.","it-IT").map { it.locale })
    }
    @Test fun germanUmlautsKeepExplicitLocaleWithoutEnglishGuessing() {
        val text="Guten Tag. Die Bücher sind schön."
        assertEquals(listOf(Segment("de-DE",text)),ScriptRouter.split(text,"de-DE"))
        assertEquals(listOf("de-DE","ru-RU"),ScriptRouter.split("Markus liest. Русский текст.","de-DE").map { it.locale })
    }
    @Test fun polishDiacriticsStayInExplicitlyRequestedLanguage() {
        val text="Dzień dobry. Żółta książka jest gotowa."
        assertEquals(listOf(Segment("pl-PL",text)),ScriptRouter.split(text,"pl-PL"))
        assertEquals(listOf("pl-PL","ru-RU"),ScriptRouter.split("Ewa czyta. Русский текст.","pl-PL").map { it.locale })
    }
    @Test fun portugueseLatinIsExplicitNotEnglishDetection() {
        assertEquals(listOf(Segment("pt-BR","Olá, o livro está pronto.")),ScriptRouter.split("Olá, o livro está pronto.","pt-BR"))
        assertEquals(listOf("ru-RU","en-US"),ScriptRouter.split("Пример. Olá, Luciana.","ru-RU","pt-BR").map { it.locale })
    }
    @Test fun mixedPreservesAllText() {
        val text="Открой GitHub, затем нажми Download. Готово!"
        val segments=ScriptRouter.split(text,"ru-RU")
        assertEquals(text,segments.joinToString("") { it.text })
        assertEquals(listOf("ru-RU","en-US","ru-RU","en-US","ru-RU"),segments.map { it.locale })
    }
    @Test fun numbersAndEmojiStayWithLanguage() {
        assertEquals(listOf(Segment("ru-RU","123 🙂 тест")),ScriptRouter.split("123 🙂 тест","ru-RU"))
    }
    @Test(expected=IllegalArgumentException::class) fun noHiddenOtherLanguageFallback() { ScriptRouter.split("中文", "en-US") }
    @Test fun noLetterNoFallbackSwitch() { assertEquals("ru-RU",ScriptRouter.split("123!","ru-RU").single().locale) }
    @Test fun britishEnglishUsesExplicitLocaleWithoutEnglishGuessing() {
        val text="This is a short British English sentence."
        assertEquals(listOf(Segment("en-GB",text)),ScriptRouter.split(text,"en-GB"))
        assertEquals(listOf("en-GB","ru-RU"),ScriptRouter.split("Oliver reads. Русский текст.","en-GB").map { it.locale })
    }

    @Test fun explicitLatinLanguageIsNotEnglishDetection() {
        listOf("fr-FR" to "Bonjour, le français est prêt.","es-ES" to "Hola, el español está listo.","es-AR" to "Hola, el español de Argentina está listo.").forEach { (tag,text) ->
            assertEquals(listOf(Segment(tag,text)),ScriptRouter.split(text,tag))
        }
    }
    @Test fun russianMixedFollowsEnglishSelectionWithoutLatinLanguageGuessing() {
        val text="Русский текст. Hola, qué tal. Снова русский."
        val segments=ScriptRouter.split(text,"ru-RU","es-ES",mapOf("en" to "en-IE"))
        assertEquals(text,segments.joinToString("") { it.text })
        assertEquals(listOf("ru-RU","en-IE","ru-RU"),segments.map { it.locale })
        assertFalse(segments.any { it.locale=="es-ES" })
    }
    @Test fun requestedFrenchOverridesRussianMixedPreference() {
        val segments=ScriptRouter.split("Bonjour. Русский. Encore français.","fr-FR","es-ES")
        assertEquals(listOf("fr-FR","ru-RU","fr-FR"),segments.map { it.locale })
    }
    @Test(expected=IllegalArgumentException::class) fun unknownLatinPreferenceDoesNotFallback() { ScriptRouter.split("Hola","ru-RU","zz-ZZ") }

    @Test fun explicitTurkishKeepsTurkishLatinWithoutGuessingEnglish() {
        val text="İstanbul, ışık ve güzel Türkçe. Android reads English."
        assertEquals(listOf(Segment("tr-TR",text)),ScriptRouter.split(text,"tr-TR"))
    }

    @Test fun vietnameseLatinAndCombiningMarksKeepExplicitLocale() {
        val text="Xin chào, điều chỉnh cao độ. English is not detected from Latin letters."
        assertEquals(listOf(Segment("vi-VN",text)),ScriptRouter.split(text,"vi-VN"))
        val decomposed=java.text.Normalizer.normalize(text,java.text.Normalizer.Form.NFD)
        assertEquals(listOf(Segment("vi-VN",decomposed)),ScriptRouter.split(decomposed,"vi-VN"))
    }
    @Test fun explicitAustralianEnglishStaysInItsLocaleWithoutEnglishGuessing() {
        val text="G'day, Karen reads Australian English. Android reads this sentence too."
        assertEquals(listOf(Segment("en-AU",text)),ScriptRouter.split(text,"en-AU"))
        assertEquals("en-AU",ScriptRouter.split("Hello from Australia.","en-AU").single().locale)
    }

    @Test fun cjkUsesExplicitLocaleNotHanLanguageGuessing() {
        val japanese=Profiles.sampleText(Profiles.all.single { it.id=="kyoko-high-1.0.1" })
        val chinese="你好，婷婷正在阅读中文。语速可以调整。"
        assertEquals(listOf(Segment("ja-JP",japanese)),ScriptRouter.split(japanese,"ja-JP"))
        assertEquals(listOf(Segment("ja-JP","ｻｰﾋﾞｽ。")),ScriptRouter.split("ｻｰﾋﾞｽ。","ja-JP"))
        assertEquals(listOf(Segment("zh-CN",chinese)),ScriptRouter.split(chinese,"zh-CN"))
        val mixed="京子が日本語を読みます。 Android reads English. 日本語に戻ります。"
        val segments=ScriptRouter.split(mixed,"ja-JP")
        assertEquals(listOf("ja-JP","en-US","ja-JP"),segments.map { it.locale })
        assertEquals(mixed,segments.joinToString("") { it.text })
        for((text,tag) in listOf("漢字" to "ru-RU", "カタカナ" to "zh-CN")) {
            try { ScriptRouter.split(text,tag);fail("CJK must require its explicit supported locale") }
            catch(_: IllegalArgumentException) { }
        }
        val tingting=Profiles.all.single { it.id=="tingting-high-2.1.1" }
        assertEquals("Tingting-Ml",tingting.nativeName)
        assertEquals("cmn-CN",tingting.headerLocale)
        assertEquals("zh-CN",Profiles.requestLocale("zh-CN",tingting.id))
    }


    @Test fun canadianFrenchRegionRequiresExplicitLocale() {
        val p=Profiles.all.single { it.id=="amelie-high-1.1.1" };val text=Profiles.sampleText(p)
        assertEquals(listOf(Segment("fr-CA",text)),ScriptRouter.split(text,"fr-CA"))
        assertEquals("fr-CA",Profiles.requestLocale("fr-CA",p.id))
        assertEquals(listOf(Segment("en-US",text)),ScriptRouter.split(text,"en-US"))
    }

    @Test fun mexicanSpanishAndIndianEnglishKeepExplicitRegions() {
        val mexican=Profiles.all.single { it.id=="angelica-high-2.0.0" };val indian=Profiles.all.single { it.id=="isha-pro-5.0.0" }
        val es=Profiles.sampleText(mexican);val en=Profiles.sampleText(indian)
        assertEquals(listOf(Segment("es-MX",es)),ScriptRouter.split(es,"es-MX"))
        assertEquals(listOf(Segment("en-IN",en)),ScriptRouter.split(en,"en-IN"))
        assertEquals(listOf(Segment("en-US",es)),ScriptRouter.split(es,"en-US"))
        assertEquals("es-MX",Profiles.requestLocale("es-MX",mexican.id))
        assertEquals("en-IN",Profiles.requestLocale("en-IN",indian.id))
        assertEquals("embedded-pro",indian.operatingPoint)
    }
    @Test fun devanagariUsesExplicitBhojpuriWithoutGuessingHindi() {
        val jaya=Profiles.all.single { it.id=="jaya-high-1.1.1" }
        val text=Profiles.sampleText(jaya)
        assertEquals(listOf(Segment("bho-IN",text)),ScriptRouter.split(text,"bho-IN"))
        val mixed="जया भोजपुरी पढ़त बाड़ी। Android reads English. अब फेर से भोजपुरी पढ़ल जाता।"
        val segments=ScriptRouter.split(mixed,"bho-IN")
        assertEquals(listOf("bho-IN","en-US","bho-IN"),segments.map { it.locale })
        assertEquals(mixed,segments.joinToString("") { it.text })
        assertEquals("en-US",ScriptRouter.latinLocale("bho-IN"))
        assertEquals(listOf(Segment("hi-IN",text)),ScriptRouter.split(text,"hi-IN"))
        try { ScriptRouter.split(text,"en-IN");fail("Devanagari must not guess Bhojpuri or Hindi") }
        catch(_: IllegalArgumentException) { }
    }
    @Test fun tamilTeluguRequireTheirExactLocaleAndUseExistingEnglishSwitch() {
        listOf("ta-IN","te-IN").forEach { tag ->
            val p=Profiles.all.single { it.locale==tag };val text=Profiles.sampleText(p)
            assertEquals(listOf(Segment(tag,text)),ScriptRouter.split(text,tag))
            assertEquals("en-US",ScriptRouter.latinLocale(tag))
            try { ScriptRouter.split(text,if(tag=="ta-IN") "te-IN" else "ta-IN");fail("No same-family language fallback") }
            catch(_: IllegalArgumentException) {}
        }
        val mixed="வாணி தமிழில் வாசிக்கிறார். Android reads English. இப்போது மீண்டும் தமிழில் வாசிக்கப்படுகிறது."
        val segments=ScriptRouter.split(mixed,"ta-IN")
        assertEquals(listOf("ta-IN","en-US","ta-IN"),segments.map { it.locale })
        assertEquals(mixed,segments.joinToString("") { it.text })
    }
}
