package org.ttsresearch.localvoices

data class Segment(val locale: String, val text: String,val unresolvedScript: Boolean=false)
object ScriptRouter {
    fun hasSpeechContent(text: String)=text.codePoints().anyMatch { Character.isLetterOrDigit(it) }
    val latinLocales = listOf("en-US", "en-IN", "en-AU", "en-ZA", "en-GB", "en-IE", "en-GB-u-sd-gbsct", "fr-FR", "fr-CA", "fr-BE", "es-ES", "es-MX", "es-CL", "es-AR", "es-CO", "pt-BR", "pt-PT", "pl-PL", "de-DE", "it-IT", "nl-NL", "nl-BE", "da-DK", "fi-FI", "ca-ES", "ca-ES-u-sd-esvc", "cs-CZ", "hu-HU", "nb-NO", "ro-RO", "sk-SK", "eu-ES", "gl-ES", "sv-SE","sl-SI", "hr-HR", "id-ID", "tr-TR", "vi-VN", "ms-MY")
    private val devanagariLocales = listOf("hi-IN", "bho-IN", "mr-IN")
    private val nonLatinLocales = listOf("ar-001", "fa-IR", "bg-BG", "uk-UA", "el-GR", "he-IL", "th-TH", "hi-IN", "bho-IN", "bn-IN", "mr-IN", "kn-IN", "ta-IN", "te-IN", "ja-JP", "zh-CN", "zh-CN-u-sd-cnln", "zh-CN-u-sd-cnsn", "zh-CN-u-sd-cnsc", "zh-HK", "ko-KR", "zh-TW", "wuu-CN")+
        if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH) listOf("gu-IN","pa-IN","or-IN") else emptyList()
    // One actual route decision shared with the existing state snapshot;
    // the snapshot must not report Korean/Japanese as the Latin voice.
    // Legacy keys remain readable so an update never discards voice preferences.
    // RU secondary Latin now follows English's single regional selection.
    const val PREFERRED_ENGLISH="en"
    val latinChoices get() = listOf(PREFERRED_ENGLISH)+latinLocales
    @Suppress("UNUSED_PARAMETER")
    fun latinLocale(defaultLocale: String, russianLatinLocale: String="en-US",
                    preferredRegions: Map<String,String> = emptyMap()): String =
        if(defaultLocale=="ru-RU" || defaultLocale in nonLatinLocales) preferredRegions["en"] ?: "en-US"
        else defaultLocale
    /** Latin follows the explicitly requested Latin language, or selected English
     * for a RU/non-Latin request. Languages cannot be inferred from Latin letters.
     * Explicit Bulgarian/Ukrainian requests retain their Cyrillic locale and use
     * configured English for Latin. Shared Cyrillic languages are not guessed.
     * Greek script uses the explicit Greek voice; Latin inside an explicitly
     * Greek request uses the configured English profile, not language guessing.
     * Thai script/marks use the explicit Thai profile; Latin in a Thai
     * request follows configured English, not a Latin-language detector.
     * Devanagari follows the explicit supported Hindi/Bhojpuri/Marathi request; languages
     * sharing this script are not guessed. Latin uses configured English here.
     * Han is accepted only with an explicit supported East Asian locale; it never
     * guesses which language shares the characters. Kana requires Japanese.
     * The legacy RU/EN default is explicit configuration, not language detection. */
    fun split(text: String, defaultLocale: String, russianLatinLocale: String="en-US",
              preferredRegions: Map<String,String> = emptyMap(),allowUnmappedScripts: Boolean=false): List<Segment> {
        require(defaultLocale=="ru-RU" || defaultLocale in latinLocales || defaultLocale in nonLatinLocales) { "Неподдержанный язык запроса" }
        require(russianLatinLocale in latinChoices) { "Неподдержанный язык латиницы" }
        val latinLocale=latinLocale(defaultLocale,russianLatinLocale,preferredRegions)
        require(latinLocale==defaultLocale || latinLocale in latinLocales) { "Неподдержанный регион латиницы; подмены нет" }
        val out=mutableListOf<Segment>(); val buffer=StringBuilder(); var current=defaultLocale
        var currentUnresolved=false
        var i=0
        while(i<text.length) {
            val cp=text.codePointAt(i)
            val script=Character.UnicodeScript.of(cp)
            var unresolved=false
            fun explicit(tags: List<String>,message: String): String {
                if(defaultLocale !in tags) {
                    require(allowUnmappedScripts) { message }
                    unresolved=true
                }
                return defaultLocale
            }
            val locale=when {
                script==Character.UnicodeScript.CYRILLIC -> if(defaultLocale in listOf("bg-BG","uk-UA")) defaultLocale else "ru-RU"
                script==Character.UnicodeScript.ARABIC -> {
                    explicit(listOf("ar-001", "fa-IR"),"Для арабской письменности явно выберите арабский или фарси; язык не угадывается")
                }
                script==Character.UnicodeScript.GREEK -> "el-GR"
                script==Character.UnicodeScript.HEBREW -> "he-IL"
                script==Character.UnicodeScript.THAI -> "th-TH"
                script==Character.UnicodeScript.TAMIL || script==Character.UnicodeScript.TELUGU -> {
                    val tag=if(script==Character.UnicodeScript.TAMIL) "ta-IN" else "te-IN"
                    explicit(listOf(tag),"Для этой письменности явно выберите её язык; подмены языка нет")
                }
                script==Character.UnicodeScript.KANNADA -> {
                    explicit(listOf("kn-IN"),"Для каннада явно выберите поддержанный язык; подмены языка нет")
                }
                script==Character.UnicodeScript.BENGALI -> {
                    explicit(listOf("bn-IN"),"Для бенгальской письменности явно выберите бенгальский; подмены языка нет")
                }
                script==Character.UnicodeScript.DEVANAGARI -> {
                    explicit(devanagariLocales,"Для деванагари явно выберите поддержанный язык; язык не угадывается")
                }
                script==Character.UnicodeScript.GUJARATI && BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH -> {
                    explicit(listOf("gu-IN"),"Для гуджарати явно выберите подготовленный профиль; подмены языка нет")
                }
                script==Character.UnicodeScript.GURMUKHI && BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH -> {
                    explicit(listOf("pa-IN"),"Для гурмукхи явно выберите подготовленный профиль; подмены языка нет")
                }
                script==Character.UnicodeScript.ORIYA && BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH -> {
                    explicit(listOf("or-IN"),"Для одия явно выберите подготовленный профиль; подмены языка нет")
                }
                script==Character.UnicodeScript.HAN -> {
                    explicit(listOf("ja-JP","zh-CN","zh-CN-u-sd-cnln","zh-CN-u-sd-cnsn","zh-CN-u-sd-cnsc","zh-HK","ko-KR","zh-TW","wuu-CN"),"Для иероглифов явно выберите поддержанный язык; язык не угадывается")
                }
                script==Character.UnicodeScript.HANGUL -> {
                    explicit(listOf("ko-KR"),"Для хангыля явно выберите корейский; подмены языка нет")
                }
                // Unicode classifies the Japanese long-vowel/halfwidth voicing marks as COMMON
                // letters, not kana. Keep them Japanese rather than rejecting
                // the actual アンドロイド / サービス sample or inheriting English.
                script==Character.UnicodeScript.HIRAGANA || script==Character.UnicodeScript.KATAKANA || cp==0x30FC || cp==0xFF70 || cp in 0xFF9E..0xFF9F -> {
                    explicit(listOf("ja-JP"),"Для каны явно выберите японский; подмены языка нет")
                }
                script==Character.UnicodeScript.LATIN -> latinLocale
                Character.isLetter(cp) -> {
                    require(allowUnmappedScripts) { "Письменность вне поддержанных языков" }
                    unresolved=true;defaultLocale
                }
                else -> { unresolved=currentUnresolved;current }
            }
            if((locale!=current || unresolved!=currentUnresolved) && buffer.isNotEmpty()) {
                out+=Segment(current,buffer.toString(),currentUnresolved); buffer.setLength(0)
            }
            current=locale;currentUnresolved=unresolved; buffer.appendCodePoint(cp); i+=Character.charCount(cp)
        }
        if(buffer.isNotEmpty()) out+=Segment(current,buffer.toString(),currentUnresolved)
        return out.filter { it.text.isNotBlank() }
    }
}

/** User-approved best effort for foreign insertions, never an engine or quality
 * substitution. Exact primary requests and native-language trials stay strict. */
object ForeignTextPolicy {
    /** The concrete Siri/ECI primary locales, not a foreign-language claim. */
    internal fun textNotice(locale:String):String=when(CatalogLanguages.base(locale)) {
        "ru" -> "Этот фрагмент не удалось прочитать."
        "en" -> "This part could not be read."
        "fr" -> "Ce passage n'a pas pu être lu."
        "it" -> "Questo passaggio non può essere letto."
        "zh" -> if(locale=="zh-TW") "這段文字無法朗讀。" else "这段文字无法朗读。"
        "hi" -> "यह भाग पढ़ा नहीं जा सका।"
        "mr" -> "हा भाग वाचता आला नाही."
        "gu" -> "આ ભાગ વાંચી શકાયો નથી."
        "pa" -> "ਇਹ ਹਿੱਸਾ ਪੜ੍ਹਿਆ ਨਹੀਂ ਜਾ ਸਕਿਆ।"
        "bn" -> "এই অংশ পড়া যায়নি।"
        "or" -> "ଏହି ଅଂଶ ପଢ଼ା ଯାଇପାରିଲା ନାହିଁ।"
        else -> error("No concrete primary text-refusal notice for $locale")
    }
    /** Recover only an identified text admission/native-no-speech refusal.
     * Integrity, ABI, owner, allocator and output failures remain fatal. */
    internal fun recoverableResearchText(backend:Backend,error:Exception):Boolean=when(backend) {
        Backend.MAUI_RESEARCH -> MauiBackend.foreignTextRefused(error)
        Backend.SIRI_RESEARCH -> error is SimoneTextFrontend.UnsupportedText
        Backend.ELOQUENCE_RESEARCH -> error is EloquenceBackend.TextRefused
        Backend.VOCALIZER -> false // Its native foreign call is handled separately.
    }
    /** Some source-frontends emit a lexical annotation mismatch for URL/email
     * punctuation. It is input-dependent only when these markers are present.
     * A bare mismatch remains a fatal native-contract error. */
    internal fun recoverableSourceAnnotation(error: Exception,text:String):Boolean =
        error is IllegalStateException &&
            error.message=="Yelena source annotation does not cover whole lexical words" &&
            text.any { it in "@/\\&=+%" }
    /** 50 ms of PCM16 silence; integer sample rates must never yield odd bytes. */
    fun silentCompletionPcm(sampleRate: Int)=ByteArray((sampleRate/20)*2)
    fun profile(primary: Profile,secondary: Profile?,available: Set<String>): Profile {
        require(primary.id in available) { "Основной выбранный голос не установлен; подмены нет" }
        return secondary?.takeIf { it.locale!=primary.locale && it.id in available } ?: primary
    }
    // Buffer only small foreign chunks: a failed native attempt must not leak
    // half an utterance before a spoken notice or replay. Never split surrogates.
    fun chunks(text: String): List<String> {
        val chunks=mutableListOf<String>();var start=0
        while(start<text.length) {
            val count=text.codePointCount(start,text.length)
            var end=text.offsetByCodePoints(start,minOf(count,256))
            if(end<text.length) {
                val boundary=(end-1 downTo start+128).firstOrNull { text[it].isWhitespace() }
                if(boundary!=null) end=boundary+1
            }
            chunks+=text.substring(start,end);start=end
        }
        return chunks
    }
    fun notice(locale: String): String=when(CatalogLanguages.base(locale)) {
        "ru" -> "Фрагмент на неподдерживаемом языке."
        "en" -> "Text in an unsupported language."
        "fr" -> "Fragment dans une langue non prise en charge."
        "es" -> "Fragmento en un idioma no compatible."
        "pt" -> "Trecho em um idioma não suportado."
        "de" -> "Text in einer nicht unterstützten Sprache."
        "it" -> "Testo in una lingua non supportata."
        "nl" -> "Tekst in een niet ondersteunde taal."
        "pl" -> "Fragment w nieobsługiwanym języku."
        "da" -> "Tekst på et ikke understøttet sprog."
        "fi" -> "Teksti kielellä, jota ei tueta."
        "sv" -> "Text på ett språk som inte stöds."
        "nb" -> "Tekst på et språk som ikke støttes."
        "ca" -> "Fragment en una llengua no compatible."
        "eu" -> "Onartzen ez den hizkuntza bateko testua."
        "gl" -> "Fragmento nun idioma non compatible."
        "cs" -> "Text v nepodporovaném jazyce."
        "sk" -> "Text v nepodporovanom jazyku."
        "hu" -> "Nem támogatott nyelvű szöveg."
        "ro" -> "Text într-o limbă neacceptată."
        "sl" -> "Besedilo v nepodprtem jeziku."
        "hr" -> "Tekst na nepodržanom jeziku."
        "tr" -> "Desteklenmeyen bir dilde metin."
        "id" -> "Teks dalam bahasa yang tidak didukung."
        "ms" -> "Teks dalam bahasa yang tidak disokong."
        "vi" -> "Đoạn văn bằng ngôn ngữ không được hỗ trợ."
        "bg" -> "Текст на неподдържан език."
        "uk" -> "Фрагмент непідтримуваною мовою."
        "el" -> "Κείμενο σε μη υποστηριζόμενη γλώσσα."
        "ar" -> "نص بلغة غير مدعومة."
        "fa" -> "متن به زبان پشتیبانی نشده."
        "he" -> "טקסט בשפה שאינה נתמכת."
        "th" -> "ข้อความในภาษาที่ไม่รองรับ"
        "hi" -> "असमर्थित भाषा में पाठ।"
        "bho" -> "असमर्थित भाषा में पाठ।"
        "mr" -> "समर्थित नसलेल्या भाषेतील मजकूर."
        "gu" -> "અસમર્થિત ભાષામાં લખાણ."
        "pa" -> "ਅਸਮਰਥਿਤ ਭਾਸ਼ਾ ਵਿੱਚ ਲਿਖਤ।"
        "bn" -> "অসমর্থিত ভাষায় লেখা।"
        "or" -> "ଅସମର୍ଥିତ ଭାଷାରେ ଲେଖା।"
        "kn" -> "ಬೆಂಬಲಿಸದ ಭಾಷೆಯ ಪಠ್ಯ."
        "ta" -> "ஆதரிக்கப்படாத மொழியில் உரை."
        "te" -> "మద్దతు లేని భాషలో వచనం."
        "ja" -> "対応していない言語の文章です。"
        "ko" -> "지원하지 않는 언어의 문장입니다."
        "zh","wuu" -> "不支持的语言片段。"
        else -> error("Нет уведомления для основного языка")
    }
}
