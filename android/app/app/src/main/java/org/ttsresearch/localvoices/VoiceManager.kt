package org.ttsresearch.localvoices

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityManager
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import org.json.JSONArray
import org.json.JSONObject

data class ManagerState(val installed: Set<String>,val settings: Map<String,LanguageSettings>,val message: String="",val removing: Boolean=false,val preferredRegions: Map<String,String> = emptyMap(),
                        val messageLocale: String="",val messageId: Long=0,val previewText: String="",val englishSuggestionDismissed: Boolean=false,
                        val previewTexts: Map<String,String> = emptyMap()) {
    fun messageFor(locale: String,afterId: Long): String? = message.takeIf {
        it.isNotEmpty() && messageId>afterId && (messageLocale.isEmpty() || messageLocale==locale)
    }
    val offerEnglish: Boolean get() = !englishSuggestionDismissed &&
        Profiles.all.none { CatalogLanguages.base(it.locale)=="en" && it.id in installed }
}

class VoiceManager private constructor(private val context: Context) {
    private val store=VoiceStore(context)
    val preferences=LanguageSettingsStore(File(context.filesDir.canonicalFile,"language-settings.properties"))
    private val main=Handler(Looper.getMainLooper())
    private val protection=ReaderVoiceProtection.get(context)
    private val worker=Executors.newSingleThreadExecutor()
    private val messages=AtomicLong()
    private val appPreferences=context.getSharedPreferences("app-settings",Context.MODE_PRIVATE)
    private val listeners=mutableSetOf<(ManagerState)->Unit>()
    @Volatile var state=snapshot();private set
    init {
        protection.onChange={ main.post { refresh() } }
        val accessibility=context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        accessibility.addAccessibilityStateChangeListener { main.post { refresh() } }
        accessibility.addTouchExplorationStateChangeListener { main.post { refresh() } }
    }
    private fun snapshot(message: String="",removing: Boolean=false,locale: String=""): ManagerState {
        val installed=Profiles.all.filter(store::installed).map { it.id }.toSet()
        preferences.repairUnavailableSelections(installed)
        val appValues=appPreferences.all
        return ManagerState(installed,preferences.all(),message,removing,preferences.preferredRegions(),
            locale,if(message.isEmpty()) 0 else messages.incrementAndGet(),appPreferences.getString("preview_text","") ?: "",
            appPreferences.getBoolean("english_suggestion_dismissed",false),
            Profiles.all.map { it.locale }.distinct().associateWith { PreviewTextRules.stored(appValues,it) })
    }
    @Synchronized fun observe(listener: (ManagerState)->Unit) { listeners.add(listener);listener(state) }
    @Synchronized fun remove(listener: (ManagerState)->Unit) { listeners.remove(listener) }
    fun refresh(message: String="",locale: String="") { state=snapshot(message,state.removing,locale);notifyState() }
    private fun notifyState(writeDiagnostics: Boolean=true) {
        main.post { synchronized(this) { listeners.toList() }.forEach { it(state) } }
        // Writing the existing debug report must not block input/rendering.
        if(writeDiagnostics) worker.execute { writeSnapshot() }
    }
    fun select(profile: Profile) {
        try { require(store.installed(profile)) { "Сначала загрузите голос" };preferences.select(profile);refresh("${profile.name} выбран: ${CatalogLanguages.display(profile.locale)}",profile.locale) }
        catch(t: Exception) { android.util.Log.e("LocalVoices","Voice selection failed",t);refresh(UiErrorMessages.operation("Ошибка выбора"),profile.locale) }
    }
    fun update(locale: String, settings: LanguageSettings) {
        try { preferences.update(locale,settings);refresh("Настройки ${CatalogLanguages.display(locale)} сохранены",locale) }
        catch(t: Exception) { android.util.Log.e("LocalVoices","Language settings failed",t);refresh(UiErrorMessages.operation("Ошибка настроек"),locale) }
    }
    fun reset(locale: String) { preferences.reset(locale);refresh("Настройки ${CatalogLanguages.display(locale)} сброшены",locale) }
    fun savePreviewText(locale: String,text: String) {
        PreviewTextRules.validate(text)
        appPreferences.edit().putString(PreviewTextRules.key(locale),text).apply()
        state=state.copy(previewTexts=state.previewTexts+(locale to text))
        // Typing must not rescan installed packs or write diagnostics per key.
        // The legacy global value stays available for explicit user import only.
        notifyState(writeDiagnostics=false)
    }
    fun dismissEnglishSuggestion() {
        appPreferences.edit().putBoolean("english_suggestion_dismissed",true).apply();refresh()
    }
    fun removalDecision(profile: Profile): RemovalDecision=protection.decision(profile.id,
        preferences.all().values.map { it.voiceId }.toSet())
    @Synchronized fun delete(profile: Profile) {
        if(state.removing || VoiceDownloads.get(context).state.busy || VoicePreview.get(context).state.busy) return
        val decision=removalDecision(profile)
        if(!decision.allowed) { refresh("Голос защищён: ${decision.reason}",profile.locale);return }
        val wasSelected=preferences.get(profile.locale).voiceId==profile.id
        state=snapshot("Ожидание завершения текущего синтеза",true,profile.locale);notifyState()
        worker.execute {
            var message="${profile.name}: данные удалены. Другие языки сохранены."
            try {
                NativeBackend.get(context).removeProfile(profile) { removalDecision(profile).allowed }
                val installed=Profiles.all.filter(store::installed).map { it.id }.toSet()
                preferences.repairUnavailableSelections(installed)
                val region=preferences.preferredRegions()[CatalogLanguages.base(profile.locale)]
                val replacement=Profiles.all.firstOrNull { it.locale==region && it.id in installed && preferences.get(it.locale).voiceId==it.id }
                if(wasSelected && replacement!=null) message="${profile.name} удалён. Выбран ${Profiles.displayName(replacement)}: ${CatalogLanguages.regionTitle(replacement.locale)}. Параметры региона сохранены."
                else if(wasSelected && replacement==null)
                    message="${profile.name} удалён. Установленных голосов этого языка нет; настройки сохранены."
                // Bundled Siri data have no network archive/partial file.
                // Do not report a successful removal as an archive error.
                if(profile.backend.usesDatPackage) {
                    val spec=Profiles.archive(profile);val part=File(context.filesDir.canonicalFile,"downloads/${profile.id}-${spec.sha256}.part")
                    PackChecks.plain(part);if(part.exists()) check(part.delete())
                }
            } catch(t: Throwable) { android.util.Log.e("LocalVoices","Voice removal failed",t);message=UiErrorMessages.operation("Ошибка удаления") }
            state=snapshot(message,false,profile.locale);notifyState()
        }
    }
    /** Curated report excludes user text, voice files, keys and raw logcat. */
    fun diagnostics(): JSONObject {
        // Previously each profile reparsed every locale for each removal check:
        // the growing catalogue caused a real startup ANR on the owned AVD.
        val settings=preferences.all()
        val profileParameters=preferences.profileParameters()
        val regions=preferences.preferredRegions()
        val selected=settings.values.map { it.voiceId }.toSet()
        return JSONObject().put("app_version",BuildConfig.VERSION_NAME).put("version_code",BuildConfig.VERSION_CODE)
        .put("native_runtime_profile","private legacy-close-fix; rights not verified for public redistribution")
        .put("voices",JSONArray().apply { Profiles.all.forEach { p ->
            val s=settings.getValue(p.locale)
            val stored=profileParameters[p.id]
            val profileSettings=if(stored==null) SettingRules.default(p)
                else LanguageSettings(p.id,stored.rate,stored.pitch,stored.volume)
            val capability=SettingRules.capabilities(p)
            val decision=protection.decision(p.id,selected)
            val installed=store.installed(p)
            put(JSONObject().put("id",p.id).put("locale",p.locale).put("installed",installed).put("selected",installed && s.voiceId==p.id)
                .put("compatibility",p.compatibility.name).put("native_voice_name",p.nativeName)
                .put("mixed_latin_locale",if(p.locale=="ru-RU") s.latinLocale else p.locale)
                .put("delete_allowed",decision.allowed).put("delete_protection_reason",decision.reason)
                .put("rate",profileSettings.rate).put("pitch",profileSettings.pitch).put("volume",profileSettings.volume)
                .put("capability",JSONObject().put("rate_min",capability.rateRange.first)
                    .put("rate_max",capability.rateRange.last).put("pitch_min",capability.pitchRange.first)
                    .put("pitch_max",capability.pitchRange.last).put("rate_mode",capability.rateMode.name)
                    .put("text_frame_limit",capability.textFrameLimit ?: JSONObject.NULL)
                    .put("note",capability.note)))
        } }).put("own_service",context.packageName+"/org.ttsresearch.localvoices.VoiceService").put("reading_text_included",false)
        .put("preferred_language_regions",JSONObject(regions))
        .put("last_service_failure",ServiceDiagnostics.read(context) ?: JSONObject.NULL)
        .put("physical_phone_compatibility_confirmed",false).put("screen_reader_delete_protection",protection.readerEnabled())
    }
    /** Diagnostics can inspect hundreds of profiles and installed-file states.
     * Never run that work on the Compose/main thread. */
    fun diagnosticsAsync(onSuccess: (JSONObject)->Unit, onError: (Throwable)->Unit) {
        worker.execute {
            try {
                val report=diagnostics()
                main.post { onSuccess(report) }
            } catch(t: Throwable) {
                main.post { onError(t) }
            }
        }
    }
    private fun writeSnapshot() {
        try { val directory=File(context.filesDir.canonicalFile,"diagnostics").apply { mkdirs() };File(directory,"ui-state.json").writeText(diagnostics().put("message",state.message).toString(2)) }
        catch(_: Exception) { /* Does not change TTS/voice data on diagnostics failure. */ }
    }
    companion object {
        @Volatile private var shared: VoiceManager?=null
        fun get(context: Context): VoiceManager=shared ?: synchronized(this) { shared ?: VoiceManager(context.applicationContext).also { shared=it } }
    }
}
