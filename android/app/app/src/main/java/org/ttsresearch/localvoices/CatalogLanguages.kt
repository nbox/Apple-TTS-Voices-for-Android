package org.ttsresearch.localvoices

import java.util.Locale

/**
 * The pinned Mac catalogue is larger than the set of packages already staged
 * for the Android backend.  Keep its language/region list visible in the app,
 * while making the preparation boundary explicit instead of pretending that a
 * catalogue row is an installed or downloadable Android profile.
 */
object CatalogLanguages {
    private val russian = Locale.Builder().setLanguage("ru").build()
    val pinnedTags: List<String> = listOf(
        "ar-001", "bg-BG", "bho-IN", "bn-IN", "ca-ES", "ca-ES-u-sd-esvc",
        "cs-CZ", "da-DK", "de-DE", "el-GR", "en-AU", "en-GB",
        "en-GB-u-sd-gbsct", "en-IE", "en-IN", "en-US", "en-ZA", "es-AR",
        "es-CL", "es-CO", "es-ES", "es-MX", "eu-ES", "fa-IR", "fi-FI",
        "fr-BE", "fr-CA", "fr-FR", "gl-ES", "he-IL", "hi-IN", "hr-HR",
        "hu-HU", "id-ID", "it-IT", "ja-JP", "kn-IN", "ko-KR", "mr-IN",
        "ms-MY", "nb-NO", "nl-BE", "nl-NL", "pl-PL", "pt-BR", "pt-PT",
        "ro-RO", "ru-RU", "sk-SK", "sl-SI", "sv-SE", "ta-IN", "te-IN",
        "th-TH", "tr-TR", "uk-UA", "vi-VN", "wuu-CN", "zh-CN",
        "zh-CN-u-sd-cnln", "zh-CN-u-sd-cnsc", "zh-CN-u-sd-cnsn", "zh-HK", "zh-TW"
    )

    // Concrete additional locales declared by the private Tara asset.
    // It does not rewrite the pinned64/44 snapshot or enter the ordinary APK.
    val tags:List<String> = pinnedTags+if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH) listOf("gu-IN","pa-IN","or-IN") else emptyList()

    private val names = mapOf(
        "gu-IN" to "ગુજરાતી — ભારત",
        "pa-IN" to "ਪੰਜਾਬੀ — ਭਾਰਤ",
        "or-IN" to "ଓଡ଼ିଆ — ଭାରତ",
        "ar-001" to "Арабский — мир", "bg-BG" to "Български — България",
        "bho-IN" to "Бходжпури — Индия", "bn-IN" to "Бенгальский — Индия",
        "ca-ES" to "Català — Espanya", "ca-ES-u-sd-esvc" to "Каталанский — Валенсия",
        "cs-CZ" to "Čeština — Česko", "da-DK" to "Dansk — Danmark",
        "de-DE" to "Deutsch — Deutschland", "el-GR" to "Ελληνικά — Ελλάδα",
        "en-AU" to "English — Australia", "en-GB" to "English — United Kingdom",
        "en-GB-u-sd-gbsct" to "English — Scotland", "en-IE" to "English — Ireland",
        "en-IN" to "English — India", "en-US" to "English — United States",
        "en-ZA" to "English — South Africa", "es-AR" to "Español — Argentina",
        "es-CL" to "Español — Chile", "es-CO" to "Español — Colombia",
        "es-ES" to "Español — España", "es-MX" to "Español — México",
        "eu-ES" to "Euskara — Espainia", "fa-IR" to "فارسی — ایران",
        "fi-FI" to "Suomi — Suomi", "fr-BE" to "Français — Belgique",
        "fr-CA" to "Français — Canada", "fr-FR" to "Français — France",
        "gl-ES" to "Galego — España", "he-IL" to "עברית — ישראל",
        "hi-IN" to "हिन्दी — भारत", "hr-HR" to "Hrvatski — Hrvatska",
        "hu-HU" to "Magyar — Magyarország", "id-ID" to "Bahasa Indonesia — Indonesia",
        "it-IT" to "Italiano — Italia", "ja-JP" to "日本語 — 日本",
        "kn-IN" to "ಕನ್ನಡ — ಭಾರತ", "ko-KR" to "한국어 — 대한민국",
        "mr-IN" to "मराठी — भारत", "ms-MY" to "Bahasa Melayu — Malaysia",
        "nb-NO" to "Norsk bokmål — Norge", "nl-BE" to "Nederlands — België",
        "nl-NL" to "Nederlands — Nederland", "pl-PL" to "Polski — Polska",
        "pt-BR" to "Português — Brasil", "pt-PT" to "Português — Portugal",
        "ro-RO" to "Română — România", "ru-RU" to "Русский — Россия",
        "sk-SK" to "Slovenčina — Slovensko", "sl-SI" to "Slovenščina — Slovenija",
        "sv-SE" to "Svenska — Sverige", "ta-IN" to "தமிழ் — இந்தியா",
        "te-IN" to "తెలుగు — భారతదేశం", "th-TH" to "ภาษาไทย — ประเทศไทย",
        "tr-TR" to "Türkçe — Türkiye", "uk-UA" to "Українська — Україна",
        "vi-VN" to "Tiếng Việt — Việt Nam", "wuu-CN" to "吴语 — 中国",
        "zh-CN" to "中文 — 中国", "zh-CN-u-sd-cnln" to "中文 — 辽宁",
        "zh-CN-u-sd-cnsc" to "中文 — 四川", "zh-CN-u-sd-cnsn" to "中文 — 陕西",
        "zh-HK" to "中文 — 香港", "zh-TW" to "中文 — 台灣"
    )

    /** Keep the pin intact, but show one navigation row per base language.
     * Regions, including unsupported/unprepared ones, live inside its picker. */
    val languages: List<String> = tags.map(::base).distinct()
    // Navigation preference only: never reorder or shrink the pinned source.
    val navigationLanguages: List<String> = listOf("en")+languages.filterNot { it=="en" }
    fun matchesLanguage(language: String,query: String,selectedVoice: String=""): Boolean {
        val needle=query.trim()
        if(needle.isEmpty()) return true
        val tag=base(language)
        val locale=Locale.forLanguageTag(tag)
        val searchable=listOf(tag,title(tag),locale.getDisplayLanguage(russian),
            locale.getDisplayLanguage(Locale.ENGLISH),selectedVoice)+regions(tag).flatMap { listOf(it,display(it)) }
        return searchable.any { it.contains(needle,ignoreCase=true) }
    }
    fun base(tag: String): String = tag.substringBefore('-')
    fun regions(language: String): List<String> = tags.filter { base(it)==base(language) }
    fun title(tag: String): String = display(regions(tag).first()).substringBefore(" — ")
    fun regionTitle(tag: String): String = display(tag).substringAfter(" — ",tag)
    fun defaultRegion(language: String): String =
        Profiles.all.firstOrNull { base(it.locale)==base(language) }?.locale ?: regions(language).first()

    fun display(tag: String): String {
        names[tag]?.let { return it }
        val base = tag.substringBefore("-u-")
        val locale = Locale.forLanguageTag(base)
        val language = locale.getDisplayLanguage(russian).ifBlank { locale.language }
        val country = locale.getDisplayCountry(russian)
        return if(country.isBlank()) "$language — $tag" else "$language — $country"
    }
}
