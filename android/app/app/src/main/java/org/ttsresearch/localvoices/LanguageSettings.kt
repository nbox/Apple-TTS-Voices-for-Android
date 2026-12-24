package org.ttsresearch.localvoices

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

data class LanguageSettings(val voiceId: String,val rate: Int=100,val pitch: Int=100,val volume: Int=80,
                            val latinLocale: String="en-US")
data class SpeechParameters(val rate: Int,val pitch: Int,val volume: Int)
/** User-facing failures stay short and actionable; raw causes remain in logcat
 * or the existing private diagnostic evidence, never in a snackbar/error page. */
object UiErrorMessages {
    fun operation(prefix: String): String = "$prefix. Данные голосов и настроек сохранены; повторите позже."
    fun startup(): String = "Настройки временно недоступны. Данные голосов сохранены; перезапустите приложение позже."
}
/** Optional preview text belongs to a language/region, never to the whole app.
 * Empty means the existing native-language sample, not a global Russian sample. */
object PreviewTextRules {
    const val MAX_LENGTH=2000
    fun key(locale: String): String {
        require(Profiles.all.any { it.locale==locale }) { "Неизвестный язык прослушивания" }
        return "preview_text.$locale"
    }
    fun stored(values: Map<String,*>,locale: String): String = (values[key(locale)] as? String).orEmpty()
    fun validate(text: String) {
        require(text.length<=MAX_LENGTH) { "Текст прослушивания: не более $MAX_LENGTH символов" }
    }
    fun resolve(custom: String,builtIn: String): String {
        validate(custom)
        return custom.trim().ifEmpty { builtIn }
    }
}
object SettingRules {
    // One known concrete backend limitation, not a capability/plugin registry.
    // Do not reject stored settings: switching voices must preserve the user's
    // language parameters until they explicitly choose to change them.
    fun fixedPitch(profile: Profile): Int? =
        if(profile.backend==Backend.SIRI_RESEARCH && profile.id in setOf("siri-simone-natural-5029","siri-aaron-natural-5030","siri-aleksei-source-1112","siri-marie-neural-1076","siri-helena-neural-1068","siri-luisa-neural-1011","siri-francesca-neural-1061","siri-oren-neural-1033","siri-minji-neural-1039","siri-xander-neural-1045")) 100 else null
    fun previewParameterIssue(profile: Profile,settings: LanguageSettings): String? =
        fixedPitch(profile)?.takeIf { it!=settings.pitch }?.let {
            "Установите высоту $it% на экране языка. Этот голос не поддерживает другую высоту."
        }
    fun validate(locale: String, settings: LanguageSettings) {
        require(Profiles.all.any { it.locale==locale && it.id==settings.voiceId }) { "Голос не соответствует языку" }
        require(settings.rate in 50..400 && settings.pitch in 50..200 && settings.volume in 0..100) { "Недопустимые параметры речи" }
        require(settings.latinLocale in ScriptRouter.latinChoices) { "Неизвестный язык латиницы" }
    }
    fun effective(settings: LanguageSettings, rate: Int, pitch: Int, volume: Int): SpeechParameters = SpeechParameters(
        (rate.toLong()*settings.rate/100).coerceIn(50,400).toInt(),
        (pitch.toLong()*settings.pitch/100).coerceIn(50,200).toInt(),
        (volume.toLong()*settings.volume/100).coerceIn(0,100).toInt())
}

/** Atomic app-private preferences. UI/service share known locale/profile keys.
 * Never stores voice weights, personal reading text, or sends telemetry. */
class LanguageSettingsStore(private val file: File) {
    init { synchronized(lock) { PackChecks.plain(file);if(!file.exists()) write(defaults()) else readAll(allowLegacy=true) } }
    // Adding another quality must not silently select it for an existing/new language.
    private fun defaults()=Profiles.all.groupBy { it.locale }.mapValues { (_,voices) ->
        // Prefer a working exact DAT path over Classic just because ECI was
        // registered earlier. Only defaults for new locales change; saved
        // selections and the explicit request contract stay untouched.
        val candidates=if(BuildConfig.PRIVATE_RESEARCH) Profiles.confirmedCatalog(voices)
            .sortedBy { when(it.backend) { Backend.VOCALIZER -> 0; Backend.MAUI_RESEARCH -> 1; Backend.SIRI_RESEARCH -> 2; else -> 3 } }
            .ifEmpty { voices } else voices
        LanguageSettings((candidates.firstOrNull { it.compatibility!=Compatibility.BLOCKED && it.compatibility!=Compatibility.UNSUPPORTED } ?: candidates.first()).id)
    }
    private fun readAll(allowLegacy: Boolean=false): Map<String,LanguageSettings> {
        PackChecks.plain(file);require(file.isFile && file.length()<=16384)
        val props=Properties().apply { file.inputStream().use { load(it) } }
        // Optional language-region preference is separate from exact regional TTS settings.
        // Validate it before excluding only those known keys from the old schema.
        val regionKeys=readRegions(props).keys.map { "ui.$it.region" }.toSet()
        val settingKeys=props.keys-regionKeys
        val fields=listOf("voice","rate","pitch","volume")
        val legacyLocales=listOf("ru-RU","en-US")
        val legacyKeys=legacyLocales.flatMap { tag -> fields.map { "$tag.$it" } }.toSet()
        var staleVoiceSelection=false
        fun parse(tag: String,latin: String="en-US"): LanguageSettings {
            val rawVoice=props.getProperty("$tag.voice")
            require(!rawVoice.isNullOrBlank()) { "Отсутствует выбранный голос" }
            // A package can be removed or renamed while its old profile id
            // remains in the app-private settings file.  Keep the language's
            // numeric parameters, replace only that stale selection with the
            // current catalog default, and let repairUnavailableSelections()
            // immediately prefer an actually installed voice of the same
            // locale.  A known voice from another locale remains an error.
            val knownForLocale=Profiles.all.any { it.locale==tag && it.id==rawVoice }
            val effectiveVoice=if(knownForLocale) rawVoice else {
                // A known profile under another locale is also stale here:
                // it can remain after a package/catalog migration and makes
                // startup fail before the normal same-language repair runs.
                // Never accept it as this language's active voice.
                staleVoiceSelection=true
                defaults().getValue(tag).voiceId
            }
            val value=LanguageSettings(effectiveVoice,props.getProperty("$tag.rate").toInt(),props.getProperty("$tag.pitch").toInt(),props.getProperty("$tag.volume").toInt(),latin)
            SettingRules.validate(tag,value);return value
        }
        fun migrate(tags: List<String>, nextVersion: Int, withLatin: Boolean): Map<String,LanguageSettings> {
            // Validate all saved choices first, including rotated/blocked voices.
            // Retain the same historical backup suffix and exact source bytes.
            val old=tags.associateWith { tag -> parse(tag,if(withLatin && tag=="ru-RU") props.getProperty("ru-RU.latinLocale") else "en-US") }
            val next=defaults().toMutableMap().apply { putAll(old) }
            val backup=File(file.parentFile,file.name+".before-v$nextVersion");PackChecks.plain(backup)
            val bytes=file.readBytes()
            if(backup.exists()) require(backup.isFile && backup.length()<=16384 && backup.readBytes().contentEquals(bytes))
            else backup.outputStream().use { it.write(bytes);it.fd.sync() }
            write(next);return next
        }
        if(allowLegacy && settingKeys==legacyKeys) return migrate(legacyLocales,2,false)
        // Exact known local schemas, not an arbitrary locale/plugin migration.
        // v2 held four languages; each later version appended just one locale.
        val additions=listOf(
            "pt-BR", "pl-PL", "de-DE", "it-IT", "nl-NL", "da-DK",
            "fi-FI", "ar-001", "bg-BG", "ca-ES", "cs-CZ", "el-GR",
            "hu-HU", "nb-NO", "ro-RO", "sk-SK", "eu-ES", "gl-ES",
            "sv-SE", "sl-SI", "hr-HR", "he-IL", "id-ID", "th-TH",
            "tr-TR", "vi-VN", "ms-MY",
            "hi-IN",
            "uk-UA",
            "en-AU",
            "en-GB",
            "es-AR",
            "en-IE",
            "en-GB-u-sd-gbsct",
            "pt-PT",
            "ca-ES-u-sd-esvc",
            "es-CO",
            "ja-JP",
            "zh-CN",
            "zh-HK",
            "ko-KR",
            "zh-TW",
            "en-ZA",
            "fr-CA",
            "nl-BE",
            "fr-BE",
            "es-CL",
            "es-MX",
            "en-IN",
            "bho-IN",
            "bn-IN",
            "mr-IN",
            "kn-IN",
            "ta-IN",
            "te-IN",
            "wuu-CN",
            "zh-CN-u-sd-cnln",
            "fa-IR",
            "zh-CN-u-sd-cnsn",
            "zh-CN-u-sd-cnsc",
            "gu-IN", // private Tara schema63
            "pa-IN", // private Tara schema64; prior schemas retain their exact prefix
            "or-IN" // private Tara schema65
        )
        val version=props.getProperty("settings.version")?.toIntOrNull()
        if(allowLegacy && version!=null && version in 2 until SETTINGS_VERSION) {
            val tags=listOf("ru-RU","en-US","fr-FR","es-ES")+additions.take(version-2)
            val keys=tags.flatMap { tag -> fields.map { "$tag.$it" } }.toSet()+setOf("settings.version","ru-RU.latinLocale")
            require(settingKeys==keys) { "Повреждены настройки; автоматическая замена голоса запрещена" }
            return migrate(tags,version+1,true)
        }
        val expected=Profiles.all.flatMap { p -> fields.map { "${p.locale}.$it" } }.toSet()+setOf("settings.version","ru-RU.latinLocale")
        require(settingKeys==expected) { "Повреждены настройки; автоматическая замена голоса запрещена" }
        require(props.getProperty("settings.version")==SETTINGS_VERSION.toString()) { "Неизвестная версия настроек" }
        val parsed=Profiles.all.map { it.locale }.distinct().associateWith { tag -> parse(tag,if(tag=="ru-RU") props.getProperty("ru-RU.latinLocale") else "en-US") }
        if(staleVoiceSelection) {
            val backup=File(file.parentFile,file.name+".before-stale-selection-repair");PackChecks.plain(backup)
            if(!backup.exists()) backup.outputStream().use { it.write(file.readBytes());it.fd.sync() }
            write(parsed)
        }
        return parsed
    }
    /** One validated read for a whole UI/report snapshot; no persistent cache. */
    fun all(): Map<String,LanguageSettings> = synchronized(lock) { readAll().toMap() }
    fun get(locale: String): LanguageSettings = synchronized(lock) { readAll()[locale] ?: error("Неподдержанный язык") }
    fun update(locale: String, settings: LanguageSettings) = synchronized(lock) {
        SettingRules.validate(locale,settings);val next=readAll().toMutableMap();next[locale]=settings;write(next)
    }
    fun select(profile: Profile) = synchronized(lock) {
        val next=readAll().toMutableMap()
        next[profile.locale]=next.getValue(profile.locale).copy(voiceId=profile.id)
        val regions=readRegions().toMutableMap().apply { put(CatalogLanguages.base(profile.locale),profile.locale) }
        write(next,regions)
    }
    /** Repair only known, valid choices whose package is no longer installed.
     * Exact setVoice requests never pass through this default-selection repair.
     * Regional parameters survive; no other language is used as a replacement.
     * An absent ID with no replacement remains a download candidate, not an
     * active voice (UI/service must still check installation).
     */
    fun repairUnavailableSelections(installed: Set<String>): List<Profile> = synchronized(lock) {
        val next=readAll().toMutableMap()
        val regions=readRegions().toMutableMap()
        val available=Profiles.all.filter { it.id in installed && it.compatibility !in
            listOf(Compatibility.BLOCKED,Compatibility.UNSUPPORTED) }
        fun best(candidates: List<Profile>)=candidates.maxByOrNull {
            when(it.quality) { "Premium" -> 3; "Enhanced" -> 2; "Compact" -> 1; else -> 0 }
        }
        val changed=linkedMapOf<String,Profile>()
        next.forEach { (tag,saved) ->
            if(saved.voiceId !in installed) best(available.filter { it.locale==tag })?.let { replacement ->
                next[tag]=saved.copy(voiceId=replacement.id);changed[tag]=replacement
            }
        }
        CatalogLanguages.languages.forEach { language ->
            val current=regions[language] ?: CatalogLanguages.defaultRegion(language)
            if(next[current]?.voiceId !in installed) {
                val candidates=available.filter { CatalogLanguages.base(it.locale)==language }
                val replacement=best(candidates.filter { next[it.locale]?.voiceId==it.id }) ?: best(candidates)
                if(replacement!=null) {
                    next[replacement.locale]=next.getValue(replacement.locale).copy(voiceId=replacement.id)
                    regions[language]=replacement.locale;changed[replacement.locale]=replacement
                }
            }
        }
        if(changed.isNotEmpty()) write(next,regions) // No rewrite on a stable snapshot.
        changed.values.toList()
    }
    /** Active regional choice for UI and requests without an explicit region.
     * The old RU Latin field is retained for file compatibility only; English
     * routing no longer overrides these independently selected regions. */
    fun preferredRegions(): Map<String,String> = synchronized(lock) {
        readAll();val explicit=readRegions()
        CatalogLanguages.languages.associateWith { explicit[it] ?: CatalogLanguages.defaultRegion(it) }
    }
    private fun readRegions(props: Properties): Map<String,String> = props.stringPropertyNames()
        .filter { it.startsWith("ui.") }.associate { key ->
            val language=key.removePrefix("ui.").removeSuffix(".region")
            val region=props.getProperty(key)
            require(language in CatalogLanguages.languages && key=="ui.$language.region" &&
                region in CatalogLanguages.regions(language) && Profiles.all.any { it.locale==region }) {
                "Повреждён выбор региона; автоматическая замена голоса запрещена"
            }
            language to region
        }
    private fun readRegions(): Map<String,String> {
        if(!file.exists()) return emptyMap()
        PackChecks.plain(file);require(file.isFile && file.length()<=16384)
        return readRegions(Properties().apply { file.inputStream().use { load(it) } })
    }
    fun reset(locale: String) = get(locale).let { update(locale,LanguageSettings(it.voiceId,latinLocale=it.latinLocale)) }
    private fun write(settings: Map<String,LanguageSettings>,regions: Map<String,String> = readRegions()) {
        val directory=file.parentFile!!;PackChecks.plain(directory);require(directory.exists() || directory.mkdirs())
        val props=Properties()
        regions.forEach { (language,region) -> props.setProperty("ui.$language.region",region) }
        readRegions(props) // Validate new metadata before the atomic replacement.
        props.setProperty("settings.version",SETTINGS_VERSION.toString())
        props.setProperty("ru-RU.latinLocale",settings.getValue("ru-RU").latinLocale)
        settings.forEach { (locale,s) ->
            SettingRules.validate(locale,s)
            props.setProperty("$locale.voice",s.voiceId);props.setProperty("$locale.rate",s.rate.toString());props.setProperty("$locale.pitch",s.pitch.toString());props.setProperty("$locale.volume",s.volume.toString())
        }
        val temporary=File(directory,file.name+".tmp");PackChecks.plain(temporary)
        try {
            temporary.outputStream().use { props.store(it,"Local Voices language settings; no reading text");it.fd.sync() }
            Files.move(temporary.toPath(),file.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)
        } finally { if(temporary.exists()) temporary.delete() }
    }
    companion object {
        private val SETTINGS_VERSION=if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH) 65 else 62
        private val lock=Any()
    }
}
