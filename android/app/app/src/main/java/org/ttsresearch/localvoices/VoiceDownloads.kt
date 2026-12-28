package org.ttsresearch.localvoices

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONArray
import org.json.JSONObject

data class DownloadState(val profileId: String="",val phase: String="Готово",val received: Long=0,val total: Long=0,
                         val busy: Boolean=false,val nativeRefusals: Set<String> = emptySet(),val cancelRequested: Boolean=false) {
    fun blocks(profile: Profile): Boolean = profile.compatibility in setOf(Compatibility.BLOCKED,Compatibility.UNSUPPORTED) ||
        profile.id in nativeRefusals
    fun requestingCancellation(): DownloadState = if(!busy || cancelRequested) this else copy(phase="Отмена…",cancelRequested=true)
    fun keepingRefusals(previous: DownloadState): DownloadState {
        // Progress already in flight must not undo the user's cancel request.
        // Only this operation's terminal state releases busy/cancellation.
        val pending=busy && (cancelRequested || (previous.busy && previous.profileId==profileId && previous.cancelRequested))
        return copy(nativeRefusals=previous.nativeRefusals+nativeRefusals,cancelRequested=pending,
            phase=if(pending) "Отмена…" else phase)
    }
}
internal fun needsMauiCommon(profile: Profile): Boolean =
    profile.backend==Backend.MAUI_RESEARCH || profile.backend==Backend.SIRI_RESEARCH
/** One application-scoped worker; closing the settings activity does not stop
 * work. Process death discards uncommitted staging via FilePackStore recovery. */
class VoiceDownloads private constructor(private val context: Context) {
    private val executor=Executors.newSingleThreadExecutor()
    private val main=Handler(Looper.getMainLooper())
    private val canceled=AtomicBoolean()
    private val downloader=AppleArchiveDownload()
    private val listeners=mutableSetOf<(DownloadState)->Unit>()
    @Volatile var state=DownloadState();private set
    @Synchronized fun observe(listener: (DownloadState)->Unit) { listeners.add(listener);listener(state) }
    @Synchronized fun remove(listener: (DownloadState)->Unit) { listeners.remove(listener) }
    @Synchronized private fun emit(next: DownloadState) {
        val retained=next.keepingRefusals(state)
        state=retained;main.post { synchronized(this) { listeners.toList() }.forEach { it(retained) } }
    }
    @Synchronized fun cancel() {
        if(!state.busy || !canceled.compareAndSet(false,true)) return
        // Capture this transport now, not a possible later operation when the
        // background disconnect runs. Natural preparation has no HTTP owner.
        val disconnect=downloader.cancellationAction()
        emit(state.requestingCancellation())
        Thread { disconnect() }.start()
    }
    @Synchronized fun start(profile: Profile, trialId: String="manual-${System.currentTimeMillis()}",
                             allowResearchBlocked: Boolean=false) {
        val bundled=profile.backend.usesBundledData && BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH
        val remote=profile.backend.usesRemoteData && RemotePackageCatalog.spec(context,profile)!=null
        require(profile.backend.usesDatPackage || bundled || remote) { "Для этого backend нет remote package manifest" }
        if(state.busy || (!allowResearchBlocked && state.blocks(profile))) return
        require(trialId.matches(Regex("[a-z0-9-]{1,80}")))
        val bytes=when {
            bundled -> profile.files.sumOf { it.bytes }
            remote -> requireNotNull(RemotePackageCatalog.spec(context,profile)).bytes
            else -> Profiles.archive(profile).bytes
        }
        canceled.set(false);emit(DownloadState(profile.id,"Подготовка",total=bytes,busy=true))
        executor.execute { if(bundled) installBundled(profile,trialId) else install(profile,trialId,remote) }
    }
    /** APK assets are installed, not downloaded or reported as native PCM. */
    private fun installBundled(profile:Profile,trialId:String) {
        val bytes=profile.files.sumOf { it.bytes }
        val baseline=SettingRules.default(profile)
        val report=JSONObject().put("trial_id",trialId).put("profile",profile.id)
            .put("at",System.currentTimeMillis()).put("stage","Bundled APK data: full hashes + journal activation before system synthesis")
            .put("parameter_baseline",JSONObject().put("rate",baseline.rate).put("pitch",baseline.pitch).put("volume",baseline.volume))
            .put("source_url",JSONObject.NULL).put("host_staging_used",false).put("fallback_used",false)
            .put("wav",JSONObject.NULL).put("system_synthesis_verified",false).put("committed",false)
        val diagnostics=File(context.filesDir,"diagnostics").apply { mkdirs() }
        var received=0L;var last=0L
        try {
            NativeBackend.get(context).prepareBundled(profile,{ canceled.get() }) { count ->
                received=count
                if(System.currentTimeMillis()-last>500) {
                    last=System.currentTimeMillis()
                    emit(DownloadState(profile.id,if(count<bytes) "Подготовка данных" else "Проверка и установка",count,bytes,true))
                }
            }
            report.put("files",JSONArray().apply { profile.files.forEach { f ->
                put(JSONObject().put("name",f.name).put("bytes",f.bytes).put("sha256",f.sha256))
            } }).put("status","INSTALLED_BUNDLED_DATA_VALIDATED").put("committed",true)
            emit(DownloadState(profile.id,"Установлен",bytes,bytes))
        } catch(t:Throwable) {
            report.put("status",if(canceled.get()) "CANCELLED" else "FAIL").put("error",t.toString())
            android.util.Log.e("LocalVoices","bundled install $trialId",t)
            emit(DownloadState(profile.id,if(canceled.get()) "Отменено; рабочий голос сохранён" else "Ошибка: ${DownloadMessages.failure(t,false)}",received,bytes))
        } finally {
            report.put("received_bytes",received).put("finished_at",System.currentTimeMillis()).put("full_goal_acceptance",false)
            val dest=File(diagnostics,"k2-$trialId.json");val temp=File(diagnostics,"k2-$trialId.tmp")
            temp.outputStream().use { it.write(report.toString(2).toByteArray());it.fd.sync() };check(temp.renameTo(dest))
        }
    }
    private fun ensureMauiCommon(profile: Profile) {
        // Siri source/neural profiles use the Maui JNI frontend for their
        // bounded text preparation as well as Maui voices using it directly.
        // Install the shared runtime before probing either family; otherwise
        // the first Siri install would pass archive validation but fail native
        // probe on the missing common DAT files.
        if (!BuildConfig.REMOTE_RESEARCH_MODELS || !needsMauiCommon(profile)) return
        val store=VoiceStore(context)
        if (store.mauiCommonReady()) return
        val shared=RemotePackageCatalog.shared(context) ?: error("Maui common remote package missing")
        val cache=File(context.filesDir,"downloads").canonicalFile.apply { mkdirs() }; PackChecks.plain(cache)
        val spec=shared.archive(); val part=File(cache,"maui-common-${spec.sha256}.part"); PackChecks.plain(part)
        val existing=if(part.exists()) part.length() else 0L
        PackChecks.requireSpace(StatFs(store.root.path).availableBytes,
            spec.bytes + MauiCommonSpecs.files.values.sumOf { it.bytes } + 64L*1024*1024 - existing)
        emit(DownloadState(profile.id,"Загрузка общих данных Maui",existing,spec.bytes,true))
        try {
            downloader.get(spec,part,{ canceled.get() },progress={ count ->
                emit(DownloadState(profile.id,"Загрузка общих данных Maui",count,spec.bytes,true))
            },remote=true)
            check(part.length()==spec.bytes && PackChecks.sha256(part,{ canceled.get() })==spec.sha256)
            emit(DownloadState(profile.id,"Установка общих данных Maui",spec.bytes,spec.bytes,true))
            store.installMauiCommon(part) { canceled.get() }
            check(part.delete()) { "Не удалось убрать Maui common ZIP" }
        } catch (error: Throwable) {
            // Keep only an interrupted, incomplete transport. A complete but
            // corrupt archive or failed extraction must not poison the next
            // retry by remaining at the pinned byte count.
            val retain=error is IOException &&
                error !is javax.net.ssl.SSLHandshakeException &&
                error !is javax.net.ssl.SSLPeerUnverifiedException &&
                !canceled.get() && part.exists() && part.length()<spec.bytes
            if(!retain && part.exists()) part.delete()
            throw error
        }
    }
    private fun install(profile: Profile, trialId: String, remote: Boolean=false) {
        val began=System.currentTimeMillis();val remoteSpec=if(remote) requireNotNull(RemotePackageCatalog.spec(context,profile)) else null
        val spec=remoteSpec?.archive() ?: Profiles.archive(profile)
        val selectedParameters=LanguageSettingsStore(File(context.filesDir.canonicalFile,"language-settings.properties")).parameters(profile)
        val report=JSONObject().put("trial_id",trialId).put("stage","K2 Android direct HTTPS + safe extraction + staged native probe + journal activation")
            .put("profile",profile.id).put("at",began).put("source_url",spec.url).put("expected_archive_sha256",spec.sha256)
            .put("expected_archive_bytes",spec.bytes).put("host_staging_used",false).put("fallback_used",false)
            .put("effective_parameters",JSONObject().put("rate",selectedParameters.rate).put("pitch",selectedParameters.pitch).put("volume",selectedParameters.volume))
        val diagnostics=File(context.filesDir,"diagnostics").apply { mkdirs() }
        var operation: File?=null;var committed=false
        var archive: File?=null
        var received=0L
        try {
            ensureMauiCommon(profile)
            val store=VoiceStore(context);val free=StatFs(store.root.path).availableBytes
            val cache=File(context.filesDir,"downloads").canonicalFile.apply { mkdirs() };PackChecks.plain(cache)
            val part=File(cache,"${profile.id}-${spec.sha256}.part");PackChecks.plain(part)
            require(!part.exists() || (part.isFile && part.length()<=spec.bytes)) { "Повреждён незавершённый архив" }
            archive=part
            val existing=if(part.exists()) part.length() else 0L
            received=existing
            report.put("existing_android_partial_bytes",existing)
            report.put("transfer_strategy","HTTPS ranges <= 8 MiB; full archive SHA required")
            if(existing>0) report.put("existing_partial_sha256",PackChecks.sha256(part))
            val required=PackChecks.requiredFreeBytes(profile,spec)-existing
            report.put("available_bytes_before",free).put("required_free_bytes",required)
            report.put("previous_installed",store.installed(profile))
            PackChecks.requireSpace(free,required)
            operation=store.packs.newOperation();val work=operation
            var last=0L
            val trace=JSONArray();report.put("transport_trace",trace)
            val finalUrl=downloader.get(spec,part,{ canceled.get() },{ trace.put(it) },progress={ count ->
                received=count
                if(System.currentTimeMillis()-last>500) {
                    last=System.currentTimeMillis();emit(DownloadState(profile.id,"Загрузка",count,spec.bytes,true))
                }
            },remote=remote)
            report.put("final_url",finalUrl).put("received_bytes",part.length()).put("archive_sha256",PackChecks.sha256(part) { canceled.get() })
            emit(DownloadState(profile.id,"Проверка и распаковка",received,spec.bytes,true))
            val stage=File(work,"stage");SafeVoiceZip.extract(part,profile,stage) { canceled.get() }
            report.put("files",JSONArray().apply { profile.files.forEach { f ->
                put(JSONObject().put("name",f.name).put("bytes",File(stage,f.name).length()).put("sha256",PackChecks.sha256(File(stage,f.name))))
            } })
            emit(DownloadState(profile.id,"Тестовый синтез",received,spec.bytes,true))
            val text=Profiles.sampleText(profile)
            report.put("probe_text",text)
            val pcm=if(remote && !profile.backend.usesDatPackage)
                NativeBackend.get(context).probeAndActivateResearch(profile,work,text,{ canceled.get() }) { committed=true }
            else NativeBackend.get(context).probeAndActivate(profile,stage,text,{ canceled.get() }) {
                store.packs.activate(profile,work);committed=true
            }
            if(remote && !profile.backend.usesDatPackage) committed=true
            report.put("pcm_bytes",pcm.size).put("sample_rate",NativeBackend.SAMPLE_RATE).put("channels",1)
            val wav=File(diagnostics,"k2-$trialId.wav")
            wav.outputStream().use { it.write(WaveAudio.header(pcm.size));it.write(pcm);it.fd.sync() }
            report.put("wav",wav.name).put("wav_sha256",PackChecks.sha256(wav))
            report.put("status","INSTALLED_STAGED_NATIVE_PCM_OBSERVED").put("committed",true)
            check(part.delete()) { "Голос установлен, но не удалось убрать ZIP" }
            emit(DownloadState(profile.id,"Установлен",received,spec.bytes))
        } catch(t: Throwable) {
            report.put("status",if(canceled.get()) "CANCELLED" else "FAIL").put("error",t.toString()).put("received_bytes",received).put("committed",committed)
            android.util.Log.e("LocalVoices","download $trialId",t)
            var partialRetained=false
            archive?.let { part ->
                // Persist only interrupted, incomplete Android HTTPS bytes.
                // Cancellation, untrusted ZIP/hash/TLS errors never retain data.
                val retain=!canceled.get() && t is IOException && t !is javax.net.ssl.SSLHandshakeException && t !is javax.net.ssl.SSLPeerUnverifiedException && part.exists() && part.length()<spec.bytes
                partialRetained=retain
                report.put("partial_retained_for_retry",retain)
                if(!retain && part.exists()) part.delete()
            }
            // Never delete a journaled operation blindly: recover may still need
            // its previous working data. Unjournaled staging alone is disposable.
            operation?.let { work -> if(!committed && !File(work,"journal").exists()) try { VoiceStore(context).packs.cleanup(work) } catch(_: Exception) {} }
            val phase=when {
                committed -> "Установлен; не удалось завершить очистку временных файлов. Голос доступен."
                canceled.get() -> "Отменено; рабочий голос сохранён"
                else -> "Ошибка: ${DownloadMessages.failure(t,partialRetained)}"
            }
            val refused=!committed && !canceled.get() && DownloadMessages.nativeLoadRefused(t)
            report.put("native_load_refused",refused).put("repeat_download_allowed",!refused)
            emit(DownloadState(profile.id,phase,received,spec.bytes,
                nativeRefusals=if(refused) setOf(profile.id) else emptySet()))
        } finally {
            report.put("finished_at",System.currentTimeMillis()).put("full_goal_acceptance",false)
            val dest=File(diagnostics,"k2-$trialId.json");val temp=File(diagnostics,"k2-$trialId.tmp")
            temp.outputStream().use { it.write(report.toString(2).toByteArray());it.fd.sync() };check(temp.renameTo(dest))
        }
    }
    companion object {
        @Volatile private var shared: VoiceDownloads?=null
        fun get(context: Context): VoiceDownloads = shared ?: synchronized(this) { shared ?: VoiceDownloads(context.applicationContext).also { shared=it } }
    }
}

object WaveAudio {
    fun header(bytes: Int): ByteArray = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray()).putInt(bytes+36).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
        putInt(NativeBackend.SAMPLE_RATE).putInt(NativeBackend.SAMPLE_RATE*2).putShort(2).putShort(16).put("data".toByteArray()).putInt(bytes)
    }.array()
}
