package org.ttsresearch.localvoices

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Properties

data class LanguageSettings(val voiceId: String,val rate: Int=100,val pitch: Int=100,val volume: Int=80,
                            val latinLocale: String="en-US")
data class SpeechParameters(val rate: Int,val pitch: Int,val volume: Int)
enum class RateMode { MODEL_SCALE, WAVEFORM_DSP }
data class VoiceParameterCapabilities(
    val rateRange: IntRange=50..400,
    val pitchRange: IntRange=50..200,
    val rateMode: RateMode=RateMode.MODEL_SCALE,
    val textFrameLimit: Int?=null,
    val note: String=""
)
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
    private val fixedPitchProfiles=setOf(
        "siri-simone-natural-5029","siri-aaron-natural-5030","siri-aleksei-source-1112",
        "siri-marie-neural-1076","siri-helena-neural-1068","siri-luisa-neural-1011",
        "siri-francesca-neural-1061","siri-oren-neural-1033","siri-minji-neural-1039",
        "siri-xander-neural-1045")
    /** Small, explicit capability map. It is intentionally not a plugin system:
     * only measured concrete backend contracts belong here. */
    fun capabilities(profile: Profile): VoiceParameterCapabilities {
        val mode=when {
            profile.backend==Backend.VOCALIZER -> RateMode.MODEL_SCALE
            profile.backend==Backend.MAUI_RESEARCH -> RateMode.MODEL_SCALE
            profile.backend==Backend.ELOQUENCE_RESEARCH -> RateMode.MODEL_SCALE
            else -> RateMode.WAVEFORM_DSP
        }
        // Aleksei's current recovered graph has no pitch feature input and its
        // waveform-rate ABI is bounded; keep the UI on the proven neutral path.
        if(profile.id=="siri-aleksei-source-1112")
            return VoiceParameterCapabilities(50..400,100..100,RateMode.WAVEFORM_DSP,398,
                "Aleksei: waveform rate подтверждён на ARM64 для 50–400%; изменение pitch не поддерживается.")
        val fixed=fixedPitch(profile)
        val frameLimit=when {
            profile.id in setOf("siri-simone-natural-5029","siri-aaron-natural-5030") -> 200
            profile.id in fixedPitchProfiles -> 398
            else -> null
        }
        return VoiceParameterCapabilities(50..400,fixed?.let { it..it } ?: (50..200),mode,
            frameLimit,
            if(fixed!=null) "Этот профиль не имеет подтверждённого управления высотой в текущем pipeline." else "")
    }
    fun fixedPitch(profile: Profile): Int? =
        if(profile.backend==Backend.SIRI_RESEARCH && profile.id in fixedPitchProfiles) 100 else null
    fun previewParameterIssue(profile: Profile,settings: LanguageSettings): String? =
        fixedPitch(profile)?.takeIf { it!=settings.pitch }?.let {
            "Установите высоту $it% на экране языка. Этот голос не поддерживает другую высоту."
        }
    fun validate(locale: String, settings: LanguageSettings) {
        require(Profiles.all.any { it.locale==locale && it.id==settings.voiceId }) { "Голос не соответствует языку" }
        require(settings.rate in 50..400 && settings.pitch in 50..200 && settings.volume in 0..100) { "Недопустимые параметры речи" }
        require(settings.latinLocale in ScriptRouter.latinChoices) { "Неизвестный язык латиницы" }
    }
    fun validate(profile: Profile, settings: LanguageSettings) {
        require(settings.voiceId==profile.id) { "Голос не соответствует профилю" }
        val cap=capabilities(profile)
        require(settings.rate in cap.rateRange && settings.pitch in cap.pitchRange && settings.volume in 0..100) {
            "Параметры не поддерживаются профилем ${profile.id}"
        }
    }
    fun default(profile: Profile, latinLocale: String="en-US")=LanguageSettings(profile.id,100,100,80,latinLocale)
    fun sanitize(profile: Profile, settings: LanguageSettings): LanguageSettings {
        val cap=capabilities(profile)
        val rate=if(settings.rate in cap.rateRange) settings.rate else 100.coerceIn(cap.rateRange)
        val pitch=if(settings.pitch in cap.pitchRange) settings.pitch else 100.coerceIn(cap.pitchRange)
        val volume=settings.volume.coerceIn(0,100)
        return settings.copy(voiceId=profile.id,rate=rate,pitch=pitch,volume=volume)
    }
    fun parameterIssue(profile: Profile, settings: LanguageSettings): String? {
        val cap=capabilities(profile)
        return when {
            settings.pitch !in cap.pitchRange -> cap.note.ifEmpty { "Высота вне диапазона профиля." }
            settings.rate !in cap.rateRange -> cap.note.ifEmpty { "Скорость вне диапазона профиля." }
            else -> null
        }
    }
    fun effective(settings: LanguageSettings, rate: Int, pitch: Int, volume: Int): SpeechParameters {
        require(rate in 50..400 && pitch in 50..200 && volume in 0..100) { "Запрошенные параметры вне общего диапазона" }
        val effectiveRate=rate.toLong()*settings.rate/100
        val effectivePitch=pitch.toLong()*settings.pitch/100
        require(effectiveRate in 50L..400L && effectivePitch in 50L..200L) { "Итоговые параметры вне общего диапазона" }
        return SpeechParameters(effectiveRate.toInt(),effectivePitch.toInt(),(volume.toLong()*settings.volume/100).toInt())
    }
    fun effective(profile: Profile, settings: LanguageSettings, rate: Int, pitch: Int, volume: Int): SpeechParameters {
        val cap=capabilities(profile)
        require(rate in 50..400) { "Запрошенная скорость вне общего диапазона" }
        require(pitch in 50..200) { "Запрошенная высота вне общего диапазона" }
        require(volume in 0..100) { "Запрошенная громкость вне общего диапазона" }
        val effectiveRate=rate.toLong()*settings.rate/100
        val effectivePitch=pitch.toLong()*settings.pitch/100
        // Do not silently clamp a system request to a different capability.
        // The caller receives a typed synthesis failure instead of hearing a
        // voice at an undocumented rate/pitch.
        require(effectiveRate in cap.rateRange.first.toLong()..cap.rateRange.last.toLong()) {
            "Итоговая скорость вне диапазона профиля ${profile.id}"
        }
        require(effectivePitch in cap.pitchRange.first.toLong()..cap.pitchRange.last.toLong()) {
            "Итоговая высота вне диапазона профиля ${profile.id}"
        }
        return SpeechParameters(
            effectiveRate.toInt(), effectivePitch.toInt(), (volume.toLong()*settings.volume/100).toInt())
    }

    /** Compatibility boundary for Android's external TextToSpeech clients.
     * The reader's rate/pitch is composed with the per-profile setting. Each
     * input may be valid while the product is outside the measured capability
     * (for example 220% × 220%). Saturation is intentionally limited to this
     * service boundary; strict UI/profile validation and native code stay
     * unchanged. */
    fun effectiveForSystemService(profile: Profile, settings: LanguageSettings,
                                  rate: Int, pitch: Int, volume: Int): SpeechParameters {
        val cap=capabilities(profile)
        return SpeechParameters(
            (rate.toLong()*settings.rate/100)
                .coerceIn(cap.rateRange.first.toLong(),cap.rateRange.last.toLong()).toInt(),
            (pitch.toLong()*settings.pitch/100)
                .coerceIn(cap.pitchRange.first.toLong(),cap.pitchRange.last.toLong()).toInt(),
            (volume.toLong()*settings.volume/100).coerceIn(0,100).toInt())
    }
}

/** Atomic app-private preferences. UI/service share known locale/profile keys.
 * Never stores voice weights, personal reading text, or sends telemetry. */
class LanguageSettingsStore(private val file: File) {
    private val profileFile=File(file.parentFile ?: error("Settings directory missing"),"${file.name}.profiles")
    init { synchronized(lock) {
        PackChecks.plain(file);PackChecks.plain(profileFile)
        val localeSettings=if(!file.exists()) { write(defaults());readAll() } else readAll(allowLegacy=true)
        if(!profileFile.exists()) seedProfileParameters(localeSettings)
    } }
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
    private fun readProfileParameters(): Map<String,SpeechParameters> {
        if(!profileFile.exists()) return emptyMap()
        PackChecks.plain(profileFile);require(profileFile.isFile && profileFile.length()<=65536)
        val props=Properties().apply { profileFile.inputStream().use { load(it) } }
        val allowed=mutableSetOf("profile.settings.version")
        Profiles.all.forEach { p -> allowed+=setOf("profile.${p.id}.rate","profile.${p.id}.pitch","profile.${p.id}.volume") }
        require(props.stringPropertyNames().all { it in allowed }) { "Повреждены параметры профилей" }
        require(props.getProperty("profile.settings.version")=="1") { "Неизвестная версия параметров профилей" }
        val result=linkedMapOf<String,SpeechParameters>()
        Profiles.all.forEach { profile ->
            val r=props.getProperty("profile.${profile.id}.rate") ?: return@forEach
            val p=props.getProperty("profile.${profile.id}.pitch") ?: error("Неполные параметры профиля")
            val v=props.getProperty("profile.${profile.id}.volume") ?: error("Неполные параметры профиля")
            val settings=LanguageSettings(profile.id,r.toInt(),p.toInt(),v.toInt())
            SettingRules.validate(profile,settings)
            result[profile.id]=SpeechParameters(settings.rate,settings.pitch,settings.volume)
        }
        return result
    }
    private fun writeProfileParameters(values: Map<String,SpeechParameters>) {
        val directory=profileFile.parentFile!!;PackChecks.plain(directory);require(directory.exists() || directory.mkdirs())
        val props=Properties();props.setProperty("profile.settings.version","1")
        values.forEach { (id,parameters) ->
            val profile=Profiles.all.single { it.id==id }
            val settings=LanguageSettings(id,parameters.rate,parameters.pitch,parameters.volume)
            SettingRules.validate(profile,settings)
            props.setProperty("profile.$id.rate",parameters.rate.toString())
            props.setProperty("profile.$id.pitch",parameters.pitch.toString())
            props.setProperty("profile.$id.volume",parameters.volume.toString())
        }
        val temporary=File(directory,profileFile.name+".tmp");PackChecks.plain(temporary)
        try {
            temporary.outputStream().use { props.store(it,"Local Voices profile parameters; no reading text");it.fd.sync() }
            Files.move(temporary.toPath(),profileFile.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)
        } finally { if(temporary.exists()) temporary.delete() }
    }
    private fun seedProfileParameters(locales: Map<String,LanguageSettings>) {
        val values=linkedMapOf<String,SpeechParameters>()
        locales.values.forEach { saved ->
            val profile=Profiles.all.singleOrNull { it.id==saved.voiceId } ?: return@forEach
            val sanitized=SettingRules.sanitize(profile,saved)
            values[profile.id]=SpeechParameters(sanitized.rate,sanitized.pitch,sanitized.volume)
        }
        writeProfileParameters(values)
    }
    private fun profileSettings(profile: Profile, latinLocale: String): LanguageSettings {
        val params=readProfileParameters()[profile.id]
        return if(params==null) SettingRules.default(profile,latinLocale)
        else LanguageSettings(profile.id,params.rate,params.pitch,params.volume,latinLocale)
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
            val profile=Profiles.all.single { it.id==effectiveVoice }
            val raw=LanguageSettings(effectiveVoice,props.getProperty("$tag.rate").toInt(),props.getProperty("$tag.pitch").toInt(),props.getProperty("$tag.volume").toInt(),latin)
            val value=if(profileFile.exists()) profileSettings(profile,latin) else raw
            // Legacy locale files are validated against the historical generic
            // bounds before profile-specific migration sanitizes them.
            require(value.rate in 50..400 && value.pitch in 50..200 && value.volume in 0..100) { "Недопустимые параметры речи" }
            return value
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
    fun forProfile(profile: Profile): LanguageSettings = synchronized(lock) {
        val locale=get(profile.locale)
        profileSettings(profile,locale.latinLocale)
    }
    fun parameters(profile: Profile): SpeechParameters = synchronized(lock) {
        val value=profileSettings(profile,get(profile.locale).latinLocale)
        SpeechParameters(value.rate,value.pitch,value.volume)
    }
    /** One validated bulk read for reports; avoids reparsing the profile file
     * once per catalogue entry on the UI thread. */
    fun profileParameters(): Map<String,SpeechParameters> = synchronized(lock) {
        readProfileParameters()
    }
    fun update(locale: String, settings: LanguageSettings) = synchronized(lock) {
        val profile=Profiles.all.singleOrNull { it.locale==locale && it.id==settings.voiceId }
            ?: error("Голос не соответствует языку")
        SettingRules.validate(profile,settings)
        val next=readAll().toMutableMap();next[locale]=settings;write(next)
        val values=readProfileParameters().toMutableMap()
        values[profile.id]=SpeechParameters(settings.rate,settings.pitch,settings.volume)
        writeProfileParameters(values)
    }
    fun select(profile: Profile) = synchronized(lock) {
        val next=readAll().toMutableMap()
        val old=next.getValue(profile.locale)
        val selected=profileSettings(profile,old.latinLocale)
        next[profile.locale]=selected
        val regions=readRegions().toMutableMap().apply { put(CatalogLanguages.base(profile.locale),profile.locale) }
        write(next,regions)
        val values=readProfileParameters().toMutableMap()
        if(profile.id !in values) {
            values[profile.id]=SpeechParameters(selected.rate,selected.pitch,selected.volume)
            writeProfileParameters(values)
        }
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
        val profileValues=readProfileParameters().toMutableMap()
        val available=Profiles.all.filter { it.id in installed && it.compatibility !in
            listOf(Compatibility.BLOCKED,Compatibility.UNSUPPORTED) }
        fun best(candidates: List<Profile>)=candidates.maxByOrNull {
            when(it.quality) { "Premium" -> 3; "Enhanced" -> 2; "Compact" -> 1; else -> 0 }
        }
        val changed=linkedMapOf<String,Profile>()
        next.forEach { (tag,saved) ->
            if(saved.voiceId !in installed) best(available.filter { it.locale==tag })?.let { replacement ->
                val replacementSettings=profileSettings(replacement,saved.latinLocale)
                next[tag]=replacementSettings
                profileValues[replacement.id]=SpeechParameters(replacementSettings.rate,replacementSettings.pitch,replacementSettings.volume)
                changed[tag]=replacement
            }
        }
        CatalogLanguages.languages.forEach { language ->
            val current=regions[language] ?: CatalogLanguages.defaultRegion(language)
            if(next[current]?.voiceId !in installed) {
                val candidates=available.filter { CatalogLanguages.base(it.locale)==language }
                val replacement=best(candidates.filter { next[it.locale]?.voiceId==it.id }) ?: best(candidates)
                if(replacement!=null) {
                    val old=next.getValue(replacement.locale)
                    val replacementSettings=profileSettings(replacement,old.latinLocale)
                    next[replacement.locale]=replacementSettings
                    profileValues[replacement.id]=SpeechParameters(replacementSettings.rate,replacementSettings.pitch,replacementSettings.volume)
                    regions[language]=replacement.locale;changed[replacement.locale]=replacement
                }
            }
        }
        if(changed.isNotEmpty()) { write(next,regions);writeProfileParameters(profileValues) } // No rewrite on a stable snapshot.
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
    fun reset(locale: String) = synchronized(lock) {
        val current=get(locale);val profile=Profiles.all.single { it.id==current.voiceId }
        val reset=SettingRules.default(profile,current.latinLocale)
        val next=readAll().toMutableMap();next[locale]=reset;write(next)
        val values=readProfileParameters().toMutableMap();values[profile.id]=SpeechParameters(100,100,80);writeProfileParameters(values)
    }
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
