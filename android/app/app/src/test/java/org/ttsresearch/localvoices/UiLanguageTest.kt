package org.ttsresearch.localvoices

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class UiLanguageTest {
    @Test fun storedSelectionAndSystemFallbackAreDeterministic() {
        assertEquals(UiLanguage.SYSTEM, UiLanguage.fromStored(null))
        assertEquals(UiLanguage.EN, UiLanguage.fromStored("EN"))
        assertEquals(UiLanguage.SYSTEM, UiLanguage.fromStored("missing"))
    }

    @Test fun topTenHaveNativeSettingsAndVoiceLabels() {
        val source = listOf("Настройки", "Языки", "Скачать", "Голос")
        val topTen = listOf(UiLanguage.EN, UiLanguage.ZH, UiLanguage.ES, UiLanguage.FR, UiLanguage.IT,
            UiLanguage.KO, UiLanguage.DE, UiLanguage.RU, UiLanguage.PT, UiLanguage.JA)
        topTen.filter { it != UiLanguage.RU }.forEach { language ->
            UiTextRuntime.selected = language
            source.forEach { key -> assertNotEquals("$language still uses Russian fallback for $key", key, uiText(key)) }
        }
        UiTextRuntime.selected = UiLanguage.RU
    }
}
