package org.ttsresearch.localvoices

import android.content.Context
import android.util.Log
import com.nuance.android.vocalizer.VocalizerEngine
import com.nuance.android.vocalizer.VocalizerVoice
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import java.io.ByteArrayOutputStream

class NativeBackend private constructor(private val context: Context) {
    private val eloquence by lazy { EloquenceBackend(context.applicationContext) }
    private val simone by lazy { SimoneBackend(context.applicationContext,maui) }
    private val maui by lazy { MauiBackend(context.applicationContext) }
    private val store=VoiceStore(context.applicationContext)
    private val protection=ReaderVoiceProtection.get(context)
    private val settings=LanguageSettingsStore(File(context.filesDir.canonicalFile,"language-settings.properties"))
    private var engine: VocalizerEngine?=null
    private var signature=""
    private var voices=emptyMap<String,VocalizerVoice>()
    private val cancelGeneration=AtomicLong()
    fun token()=cancelGeneration.get()
    fun cancel() { cancelGeneration.incrementAndGet();maui.cancel() } // Abort callbacks, never concurrent destruction.
    @Synchronized private fun prepare() {
        val installed=Profiles.all.filter { it.backend==Backend.VOCALIZER && store.installed(it) }
        require(installed.isNotEmpty()) { "Сначала загрузите голос" }
        val version=installed.joinToString { it.id }
        if(engine!=null && signature==version) return
        close()
        installed.forEach(store::validate)
        val map=mutableMapOf<String,File>()
        store.runtimeFiles().forEach { f ->
            for(key in listOf(f.name, "vocalizer/${f.name}", f.name.removeSuffix(".xmf"))) map[key]=f
        }
        installed.forEach { p ->
            val f=File(store.folder(p),p.files.first { it.name.endsWith(".dat") }.name)
            for(key in listOf(p.packageKey, f.name, "vocalizer/${p.packageKey}.xmf", "vocalizer/${f.name.removeSuffix(".dat")}.xmf", p.packageKey+".xmf")) map[key]=f
        }
        val headers=installed.joinToString("\n") { p -> File(store.folder(p),p.files.first { it.name.endsWith(".hdr") }.name).readText(Charsets.UTF_8) }
        val candidate=VocalizerEngine(map)
        try {
            check(candidate.initialize(headers)) { "Native initialize failed; no fallback" }
            val available=candidate.voices().toList()
            Log.i("LocalVoices", "native voices=$available")
            voices=installed.associate { p ->
                p.id to (available.singleOrNull { it.name.equals(p.nativeName,true) && it.operatingPoint==p.operatingPoint }
                    ?: error("Native voice missing: ${p.id}"))
            }
            engine=candidate; signature=version
        } catch(t: Throwable) { candidate.close(); throw t }
    }
    @Synchronized fun synthesize(text: String, defaultLocale: String, rate: Int, pitch: Int,
                                volume: Int, token: Long?, operationCanceled: ()->Boolean = { false },
                                requestedVoiceId: String?=null, callerUid: Int?=null,
                                systemServiceRequest: Boolean=false, sink: (ByteArray)->Boolean): Long {
        // Readers can submit a blank separator as its own nonempty request.
        // Let the existing neutral completion handle it, just like punctuation;
        // the exact installed-primary and native/runtime checks still apply.
        require(text.length<=20000)
        // A reader can outlive the settings Activity. Repair stale defaults
        // here too, under the same lock as deletion/synthesis, before routing.
        settings.repairUnavailableSelections(Profiles.all.filter(store::installed).map { it.id }.toSet())
        val segments=ScriptRouter.split(text,defaultLocale,settings.get("ru-RU").latinLocale,
            settings.preferredRegions(),allowUnmappedScripts=true).filter { ScriptRouter.hasSpeechContent(it.text) }
        fun canceled()=operationCanceled() || (token!=null && cancelGeneration.get()!=token)
        if(canceled()) return 0
        val requested=requestedVoiceId?.let { id ->
            Profiles.all.single { it.id==id }.also { require(it.locale==defaultLocale) { "Голос не соответствует языку запроса" } }
        }
        val primary=requested ?: Profiles.all.single { it.locale==defaultLocale && it.id==settings.get(defaultLocale).voiceId }
        val primarySettings=requested?.let(settings::forProfile) ?: settings.get(defaultLocale)
        require(store.installed(primary)) { "Основной выбранный голос не установлен; подмены нет" }
        if(segments.isEmpty()) {
            // Emoji/punctuation-only requests legitimately contain no speech.
            // Complete with 50 ms of silence, rather than ERROR_SYNTHESIS.
            // A lexical native refusal is never converted to this success path.
            val silence=ForeignTextPolicy.silentCompletionPcm(SAMPLE_RATE)
            return if(!canceled() && sink(silence)) silence.size.toLong() else 0L
        }
        // Keep the existing script/region policy, including its Latin-language
        // ambiguity. Every concrete backend uses the same exact assignment;
        // no early whole-text research branch bypasses the selected secondary.
        val available=Profiles.all.filter { it.backend in setOf(Backend.VOCALIZER,
            Backend.MAUI_RESEARCH,Backend.ELOQUENCE_RESEARCH,Backend.SIRI_RESEARCH) && store.installed(it) }.map { it.id }.toSet()
        val assignments=segments.map { segment ->
            val secondary=if(segment.unresolvedScript || segment.locale==defaultLocale) null else {
                val selection=settings.get(segment.locale)
                Profiles.all.single { it.locale==segment.locale && it.id==selection.voiceId }
            }
            val profile=ForeignTextPolicy.profile(primary,secondary,available)
            profile to if(profile.id==primary.id) primarySettings else settings.forProfile(profile)
        }
        // A research-only installation must not require a Vocalizer package. Load
        // the latter only when an actual assignment (or its primary fallback)
        // needs it, before any Maui session is opened for this request.
        if(primary.backend==Backend.VOCALIZER || assignments.any { it.first.backend==Backend.VOCALIZER }) prepare()
        if(systemServiceRequest) protection.record(callerUid,assignments.filter {
            it.first.backend.hasRemovableData
        }.map { it.first.id }.toSet())
        var bytes=0L
        // Three existing concrete calls, not a plugin/adapter registry. Keep
        // each backend's package validation and parameter checks unchanged.
        fun synthesizeResearch(profile:Profile,preference:LanguageSettings,value:String,
                               output:(ByteArray)->Boolean):Long {
            val parameters=if(systemServiceRequest)
                SettingRules.effectiveForSystemService(profile,preference,rate,pitch,volume)
            else SettingRules.effective(profile,preference,rate,pitch,volume)
            return when(profile.backend) {
                Backend.MAUI_RESEARCH -> maui.synthesize(profile,value,parameters,::canceled,output)
                Backend.SIRI_RESEARCH -> simone.synthesize(profile,value,parameters,::canceled,output)
                Backend.ELOQUENCE_RESEARCH -> eloquence.synthesize(profile,value,parameters,::canceled,output)
                Backend.VOCALIZER -> error("Vocalizer uses its validated native session")
            }
        }
        fun configure(profile: Profile,preference: LanguageSettings): Boolean {
            val native=engine ?: error("Выбранный Vocalizer backend не подготовлен")
            val voice=voices[profile.id] ?: error("Нет выбранного голоса; no fallback")
            if(!native.load(voice)) return false
            val parameters=if(systemServiceRequest)
                SettingRules.effectiveForSystemService(profile,preference,rate,pitch,volume)
            else SettingRules.effective(profile,preference,rate,pitch,volume)
            native.parameters(parameters.rate,parameters.pitch,parameters.volume)
            Log.i("LocalVoices", "parameters locale=${profile.locale} profile=${profile.id} rate=${parameters.rate} pitch=${parameters.pitch} volume=${parameters.volume}")
            return true
        }
        fun foreignAttempt(profile: Profile,preference: LanguageSettings,chunk: String): ByteArray? {
            // Only the native foreign-text call is recoverable. Output/cancellation,
            // data validation, ABI/linkage and resource errors are never swallowed.
            val pcm=ByteArrayOutputStream();var limitExceeded=false;var signal=false
            if(profile.backend!=Backend.VOCALIZER) {
                try {
                    synthesizeResearch(profile,preference,chunk) {
                        if(canceled()) false else if(pcm.size()+it.size>4*1024*1024) {
                            limitExceeded=true;false
                        } else { pcm.write(it);true }
                    }
                } catch(e: Exception) {
                    // Only an actual native text refusal/no PCM is recoverable.
                    // Hash/asset/ABI/session/allocator/output failures stay fatal.
                    if(!ForeignTextPolicy.recoverableResearchText(profile.backend,e) &&
                            !ForeignTextPolicy.recoverableSourceAnnotation(e,chunk)) throw e
                    Log.w("LocalVoices","foreign text refusal profile=${profile.id} backend=${profile.backend} kind=${e.javaClass.simpleName}")
                    return null
                }
                check(!limitExceeded) { "Foreign PCM buffer limit" }
                if(canceled()) return null
                val muted=(if(systemServiceRequest)
                    SettingRules.effectiveForSystemService(profile,preference,rate,pitch,volume)
                else SettingRules.effective(profile,preference,rate,pitch,volume)).volume==0
                return pcm.toByteArray().takeIf { it.isNotEmpty() && (muted || it.any { byte -> byte.toInt()!=0 }) }
            }
            try {
                if(!configure(profile,preference)) return null
                val native=engine ?: error("Выбранный Vocalizer backend не подготовлен")
                native.speak(chunk) { samples ->
                    if(canceled() || limitExceeded) false else if(pcm.size()+samples.size*2>4*1024*1024) {
                        limitExceeded=true;false
                    } else {
                        samples.forEach { sample ->
                            if(sample.toInt()!=0) signal=true
                            pcm.write(sample.toInt() and 255);pcm.write((sample.toInt() shr 8) and 255)
                        }
                        true
                    }
                }
            } catch(e: Exception) {
                if(limitExceeded) throw IllegalStateException("Foreign PCM buffer limit",e)
                Log.w("LocalVoices","foreign native refusal profile=${profile.id} kind=${e.javaClass.simpleName}")
                return null
            }
            check(!limitExceeded) { "Foreign PCM buffer limit" }
            if(canceled()) return null
            val muted=(if(systemServiceRequest)
                SettingRules.effectiveForSystemService(profile,preference,rate,pitch,volume)
            else SettingRules.effective(profile,preference,rate,pitch,volume)).volume==0
            return pcm.toByteArray().takeIf { it.isNotEmpty() && (signal || muted) }
        }
        var outputAccepted=true
        for((index,segment) in segments.withIndex()) {
            if(canceled()) break
            val (profile,preference)=assignments[index]
            val foreign=segment.locale!=defaultLocale || segment.unresolvedScript
            Log.i("LocalVoices", "route=${segment.locale} voice=${voices[profile.id] ?: profile.nativeName} profile=${profile.id} chars=${segment.text.length} foreign=$foreign unresolved=${segment.unresolvedScript}")
            if(foreign) {
                if(profile.id==primary.id) Log.i("LocalVoices","foreign-fallback primary=${primary.id} requested_route=${segment.locale} unresolved=${segment.unresolvedScript}")
                var announced=false
                for(chunk in ForeignTextPolicy.chunks(segment.text)) {
                    if(canceled()) break
                    // Prefer an explicitly installed secondary language voice
                    // so mixed reading keeps the user's per-language choices.
                    // When it is missing or the script is ambiguous,
                    // ForeignTextPolicy already selected primary; that is the
                    // requested installed-voice fallback. A primary retry is
                    // allowed only after a real secondary native refusal/no PCM.
                    var audio=foreignAttempt(profile,preference,chunk)
                    if(audio==null && !canceled() && profile.id!=primary.id) {
                        Log.i("LocalVoices","foreign-fallback primary=${primary.id} reason=SECONDARY_TEXT_REFUSED")
                        audio=foreignAttempt(primary,primarySettings,chunk)
                        // Protect prepared Siri data as well as DAT packages;
                        // only APK-owned Eloquence libraries are not removable.
                        if(systemServiceRequest && primary.backend.hasRemovableData) protection.record(callerUid,setOf(primary.id))
                    }
                    if(canceled()) break
                    if(audio==null) {
                        Log.w("LocalVoices","foreign-unreadable primary=${primary.id} chars=${chunk.length}")
                        if(announced) continue // One explicit notice for this contiguous foreign span.
                        audio=foreignAttempt(primary,primarySettings,ForeignTextPolicy.notice(defaultLocale))
                        check(audio!=null) { "Основной голос не смог произнести уведомление; native отказ" }
                        announced=true
                    }
                    outputAccepted=sink(audio)
                    if(!outputAccepted) break
                    bytes+=audio.size
                }
                if(canceled() || !outputAccepted) break
                continue
            }
            if(profile.backend!=Backend.VOCALIZER) {
                var accepted=true
                val inputs=when(profile.backend) {
                    Backend.SIRI_RESEARCH -> simone.boundedInputs(profile,segment.text)
                    Backend.ELOQUENCE_RESEARCH -> ForeignTextPolicy.chunks(segment.text)
                    else -> listOf(segment.text) // Maui's input contract is unchanged.
                }
                for(input in inputs) {
                    var produced=0L
                    val output:(ByteArray)->Boolean={ pcm ->
                        if(canceled() || !accepted) false else sink(pcm).also { result ->
                            accepted=result;if(result) produced+=pcm.size
                        }
                    }
                    try { synthesizeResearch(profile,preference,input,output) }
                    catch(e:Exception) {
                        // No recursive recovery: a failed notice is critical.
                        if(profile.backend==Backend.MAUI_RESEARCH ||
                                !ForeignTextPolicy.recoverableResearchText(profile.backend,e)) throw e
                        Log.w("LocalVoices","primary text refusal profile=${profile.id} kind=${e.javaClass.simpleName}; spoken notice, then continue")
                        if(!canceled() && accepted) synthesizeResearch(profile,preference,
                            ForeignTextPolicy.textNotice(profile.locale),output)
                    }
                    // Count accepted bytes even if an earlier valid prefix
                    // preceded the refusal; never replay that prefix.
                    bytes+=produced
                    if(canceled() || !accepted) break
                    check(produced>0) { "Выбранный backend не вернул PCM; подмены нет" }
                }
                if(canceled() || !accepted) break
                continue
            }
            check(configure(profile,preference)) { "Voice load failed ${profile.id}; no fallback" }
            val native=engine ?: error("Выбранный Vocalizer backend не подготовлен")
            var segmentBytes=0L; var accepted=true
            native.speak(segment.text) { pcm ->
                if(canceled() || !accepted) false else {
                    val out=ByteArray(pcm.size*2)
                    pcm.forEachIndexed { index,sample -> out[index*2]=sample.toByte(); out[index*2+1]=(sample.toInt() shr 8).toByte() }
                    accepted=sink(out)
                    if(accepted) { segmentBytes+=out.size; bytes+=out.size }
                    accepted
                }
            }
            if(canceled() || !accepted) break
            check(segmentBytes>0) { "Native produced no PCM; no fallback" }
        }
        return bytes
    }
    @Synchronized fun close() { engine?.close(); engine=null; signature=""; voices=emptyMap();simone.close();maui.close() }
    @Synchronized fun reserveServiceVoice(profile: Profile): Boolean {
        if(!store.installed(profile)) return false
        protection.reserve(profile.id);return true
    }
    @Synchronized fun releaseServiceVoices() { protection.serviceReleased() }
    /** Same native/storage lock as synthesis: no replacement under live handles. */
    @Synchronized fun prepareBundled(profile:Profile,canceled:()->Boolean,progress:(Long)->Unit) {
        check(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH && profile.backend==Backend.SIRI_RESEARCH)
        check(!canceled()) { "Отменено" }
        // Bundled Siri folders do not belong to Vocalizer's active map.
        // Keep unrelated prepared neural sessions; the target family closes
        // its own handles before validation/atomic replacement below.
        // Retain the existing shared Maui frontend shutdown discipline.
        maui.close()
        simone.prepare(profile,canceled,progress)
    }
    @Synchronized fun removeProfile(profile: Profile, allowed: ()->Boolean) {
        check(profile.backend.hasRemovableData) { "Этот runtime связан с приватным APK и не является удаляемым голосовым пакетом" }
        check(allowed()) { "Голос защищён от удаления" }
        if(profile.backend==Backend.SIRI_RESEARCH) {
            // Only these sessions can hold the target's app-private files.
            // Retain other Siri families and Vocalizer's unrelated active map.
            simone.closeProfileSessions(profile);maui.close()
        } else close()
        store.packs.remove(profile) { check(allowed()) { "Голос стал защищённым: удаление отменено" } }
    }
    /** Test an inactive candidate, close all native handles, then activate under
     * the same lock used by system synthesis. No hidden TTS engine or fallback. */
    @Synchronized fun probeAndActivate(profile: Profile, stage: File, text: String,
                                      canceled: ()->Boolean, activate: ()->Unit): ByteArray {
        require(profile.backend.usesDatPackage) { "Для bundled backend нет загрузчика DAT/HDR; подмены нет" }
        check(!canceled()) { "Отменено" };PackChecks.validate(profile,stage,canceled)
        close()
        if(profile.backend==Backend.MAUI_RESEARCH) {
            val pcm=ByteArrayOutputStream()
            try {
                maui.synthesizeValidated(profile,stage,text,SpeechParameters(100,100,80),canceled) {
                    pcm.write(it);true
                }
            } finally { maui.close() } // Release map/FILEs before atomic activation.
            check(!canceled()) { "Отменено; рабочий голос сохранён" }
            check(pcm.size()>0) { "Maui не вернул staged PCM; голос не активирован" }
            activate()
            return pcm.toByteArray()
        }
        val map=mutableMapOf<String,File>()
        store.runtimeFiles().forEach { f ->
            for(key in listOf(f.name,"vocalizer/${f.name}",f.name.removeSuffix(".xmf"))) map[key]=f
        }
        val data=File(stage,profile.files.single { it.name.endsWith(".dat") }.name)
        for(key in listOf(profile.packageKey,data.name,"vocalizer/${profile.packageKey}.xmf","vocalizer/${data.name.removeSuffix(".dat")}.xmf",profile.packageKey+".xmf")) map[key]=data
        val headers=File(stage,profile.files.single { it.name.endsWith(".hdr") }.name).readText(Charsets.UTF_8)
        val candidate=VocalizerEngine(map);val pcm=ByteArrayOutputStream()
        try {
            check(candidate.initialize(headers)) { "Native staged initialize failed; no fallback" }
            val op=profile.operatingPoint
            val voice=candidate.voices().singleOrNull { it.name.equals(profile.nativeName,true) && it.operatingPoint==op }
                ?: error("Native staged voice missing; no fallback")
            check(candidate.load(voice)) { "Текущий backend не загрузил ${profile.id}; голос не активирован, подмены нет" }
            candidate.parameters(100,100,80)
            candidate.speak(text) { samples ->
                if(canceled()) false else {
                    check(pcm.size()+samples.size*2<=8*1024*1024) { "PCM preview limit" }
                    samples.forEach { sample -> pcm.write(sample.toInt() and 255);pcm.write((sample.toInt() shr 8) and 255) }
                    true
                }
            }
            check(!canceled()) { "Отменено" };check(pcm.size()>0) { "Native staged PCM empty; no fallback" }
        } finally { candidate.close() }
        check(!canceled()) { "Отменено" };activate()
        return pcm.toByteArray()
    }
    @Synchronized fun probeAndActivateResearch(profile: Profile, operation: File, text: String,
                                                canceled: ()->Boolean, activate: ()->Unit): ByteArray {
        require(profile.backend==Backend.SIRI_RESEARCH || profile.backend==Backend.ELOQUENCE_RESEARCH)
        val stage=File(operation,"stage");check(!canceled());PackChecks.validate(profile,stage,canceled);close()
        val output=ByteArrayOutputStream()
        store.packs.activate(profile,operation) {
            val settings=LanguageSettingsStore(File(context.filesDir.canonicalFile,"language-settings.properties"))
            val preference=settings.get(profile.locale)
            val produced=if(profile.backend==Backend.SIRI_RESEARCH)
                simone.synthesize(profile,text,SettingRules.effective(profile,preference,100,100,80),canceled) { output.write(it);true }
            else eloquence.synthesize(profile,text,SettingRules.effective(profile,preference,100,100,80),canceled) { output.write(it);true }
            check(produced>0 && output.size()>0) { "Research backend returned no PCM; voice not activated" }
            activate()
        }
        check(!canceled());return output.toByteArray()
    }
    companion object {
        const val SAMPLE_RATE=22050
        @Volatile private var shared: NativeBackend?=null
        fun get(context: Context): NativeBackend = shared ?: synchronized(this) { shared ?: NativeBackend(context).also { shared=it } }
    }
}
