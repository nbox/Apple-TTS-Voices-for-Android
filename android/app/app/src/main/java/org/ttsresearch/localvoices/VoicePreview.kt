package org.ttsresearch.localvoices

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONObject

data class PreviewState(val profileId: String="",val phase: String="",val busy: Boolean=false,val exporting: Boolean=false,
                        val playing: Boolean=false,val paused: Boolean=false) {
    val stopAction: String get() = if(exporting) "Отменить экспорт" else "Остановить прослушивание"
}

/** Preview uses our backend, never the system default TTS. Its cancellation is
 * local to this operation and cannot cancel an external reader's synthesis. */
class VoicePreview private constructor(private val context: Context) {
    internal enum class Failure { AUDIO_FILE, INVALID_TEXT, SYNTHESIS, PLAYBACK, SHARE, SAMPLE }
    private class Run(val profile: Profile,val at: Long,val export: ((File)->Unit)?=null) {
        val canceled=AtomicBoolean()
        val report=JSONObject().put("profile",profile.id).put("at",at)
            .put("own_native_backend",true).put("network_used_for_synthesis",false)
        var wav: File?=null
        var player: MediaPlayer?=null // only main thread
        var finished=false // only main thread
        var failure=Failure.AUDIO_FILE
        var prerecorded=false
    }
    private val main=Handler(Looper.getMainLooper())
    private val worker=Executors.newSingleThreadExecutor()
    private val listeners=mutableSetOf<(PreviewState)->Unit>()
    private var current: Run?=null
    @Volatile var state=PreviewState();private set
    @Synchronized fun observe(listener: (PreviewState)->Unit) { listeners.add(listener);listener(state) }
    @Synchronized fun remove(listener: (PreviewState)->Unit) { listeners.remove(listener) }
    private fun emit(next: PreviewState) { state=next;main.post { synchronized(this) { listeners.toList() }.forEach { it(next) } } }
    @Synchronized private fun active(run: Run)=current===run
    @Synchronized fun start(profile: Profile) {
        begin(profile,null)
    }
    @Synchronized fun sample(profile: Profile) {
        replaceCurrent()
        // Installed voices always use the existing local synthesis and user
        // settings, even if a caller has an older installation snapshot.
        if(VoiceStore(context).installed(profile)) { begin(profile,null);return }
        // Preview is pinned to the repository selected at build time.  Do not
        // read a user-editable repository preference.
        val repository=GitHubReleaseRules.repository(BuildConfig.PREVIEW_REPOSITORY)?.url.orEmpty()
        if(GitHubReleaseRules.repository(repository)==null || !VoiceSampleRules.eligible(profile)) return
        val run=Run(profile,System.currentTimeMillis());run.prerecorded=true;run.failure=Failure.SAMPLE;current=run
        run.report.put("own_native_backend",false).put("network_used_for_sample",true)
            .put("method","PRE_RECORDED_SAMPLE")
        // Network preparation is represented by the action spinner. Do not
        // duplicate it with a persistent technical status sentence.
        emit(PreviewState(profile.id,"",true))
        worker.execute {
            try {
                val directory=audioDirectory(context.filesDir.canonicalFile,false,run.at)
                val wav=File(directory,"${profile.id}-${run.at}.wav");run.wav=wav
                val sample=VoiceSamples.fetch(context,profile,repository,wav) { run.canceled.get() }
                run.report.put("sample_url",sample.url).put("wav_sha256",sample.sha256)
                    .put("recorded_method",sample.method).put("recorded_backend",sample.backend)
                    .put("recorded_apk_version",sample.apkVersion).put("recorded_device",sample.device)
                main.post {
                    if(VoiceStore(context).installed(profile)) finish(run,"INSTALLED_DURING_SAMPLE")
                    else play(run,wav)
                }
            } catch(_: VoiceSamples.NotPublished) {
                main.post { finish(run,if(run.canceled.get()) "STOPPED" else "SAMPLE_UNAVAILABLE") }
            } catch(t: Throwable) {
                run.report.put("error",t.toString()).put("error_stage",run.failure.name)
                main.post { finish(run,if(run.canceled.get()) "STOPPED" else "ERROR") }
            }
        }
    }
    /** Built-in or locally configured sample, using the exact profile and language
     * parameters. Reuses the preview synthesis; never records a microphone. */
    @Synchronized fun export(profile: Profile,onReady: (File)->Unit) {
        begin(profile,onReady)
    }
    private fun begin(profile: Profile,onReady: ((File)->Unit)?) {
        replaceCurrent()
        val run=Run(profile,System.currentTimeMillis(),onReady);current=run
        emit(PreviewState(profile.id,if(onReady==null) "Подготовка прослушивания" else "Сохранение образца в WAV",true,exporting=onReady!=null))
        worker.execute {
            try {
                // An active WAV must survive cache eviction between synthesis,
                // hashing and playback/URI sharing. Keep the same bounded,
                // app-private temporary files, outside Android's cache directory.
                val directory=audioDirectory(context.filesDir.canonicalFile,run.export!=null,run.at)
                val wav=File(directory,"${profile.id}-${run.at}.wav");run.wav=wav
                val s=LanguageSettingsStore(File(context.filesDir.canonicalFile,"language-settings.properties")).get(profile.locale)
                // Preview the requested quality without changing the saved language choice.
                // NativeBackend receives this exact profile; the parameters remain per-language.
                run.report.put("settings",JSONObject().put("rate",s.rate).put("pitch",s.pitch).put("volume",s.volume))
                val custom=PreviewTextRules.stored(context.getSharedPreferences("app-settings",Context.MODE_PRIVATE).all,profile.locale)
                val text=PreviewTextRules.resolve(custom,Profiles.sampleText(profile))
                val regions=LanguageSettingsStore(File(context.filesDir.canonicalFile,"language-settings.properties")).preferredRegions()
                if(!ScriptRouter.split(text,profile.locale,preferredRegions=regions,allowUnmappedScripts=true)
                    .any { it.locale==profile.locale && !it.unresolvedScript }) {
                    run.failure=Failure.INVALID_TEXT
                    throw IllegalArgumentException("No content in the selected language's script")
                }
                RandomAccessFile(wav,"rw").use { output ->
                    output.setLength(0);output.write(ByteArray(44))
                    run.failure=Failure.SYNTHESIS
                    val bytes=NativeBackend.get(context).synthesize(text,profile.locale,100,100,100,null,{ run.canceled.get() },requestedVoiceId=profile.id) { chunk ->
                        if(run.canceled.get()) false else {
                            run.failure=Failure.AUDIO_FILE
                            check(output.length()+chunk.size<=8*1024*1024);output.write(chunk)
                            run.failure=Failure.SYNTHESIS
                            true
                        }
                    }
                    check(!run.canceled.get()) { "Прослушивание остановлено" };check(bytes>0)
                    run.failure=Failure.AUDIO_FILE
                    output.seek(0);output.write(WaveAudio.header(bytes.toInt()));output.fd.sync()
                    run.report.put("pcm_bytes",bytes).put("sample_rate",NativeBackend.SAMPLE_RATE)
                }
                run.report.put("wav_sha256",PackChecks.sha256(wav))
                main.post {
                    if(run.export==null) play(run,wav) else {
                        if(run.canceled.get()) finish(run,"STOPPED") else try {
                            run.failure=Failure.SHARE
                            run.export.invoke(wav)
                            finish(run,"EXPORTED")
                        } catch(t: Exception) { run.report.put("error",t.toString()).put("error_stage",run.failure.name);finish(run,"ERROR") }
                    }
                }
            } catch(t: Throwable) {
                run.report.put("error",t.toString()).put("error_stage",run.failure.name)
                main.post { finish(run,if(run.canceled.get()) "STOPPED" else "ERROR") }
            }
        }
    }
    private fun play(run: Run,wav: File) {
        if(!active(run)) return
        if(run.canceled.get()) { finish(run,"STOPPED");return }
        try {
            run.failure=Failure.PLAYBACK
            val player=MediaPlayer();run.player=player
            player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            player.setOnCompletionListener {
                if(active(run)) { run.report.put("playback_position_ms",it.currentPosition);finish(run,"COMPLETED") }
            }
            player.setOnErrorListener { _,what,extra ->
                if(active(run)) { run.report.put("error","MediaPlayer $what/$extra").put("error_stage",run.failure.name);finish(run,"ERROR") };true
            }
            player.setOnPreparedListener { p ->
                if(active(run)) {
                    if(run.canceled.get()) finish(run,"STOPPED") else {
                        run.report.put("media_duration_ms",p.duration).put("playback_started_at",System.currentTimeMillis())
                        emit(PreviewState(run.profile.id,"",true,playing=true));p.start()
                    }
                }
            }
            player.setDataSource(wav.path);player.prepareAsync()
        } catch(t: Exception) { run.report.put("error",t.toString()).put("error_stage",run.failure.name);finish(run,"ERROR") }
    }
    private fun finish(run: Run,result: String) {
        if(!active(run) || run.finished) return
        run.finished=true
        run.player?.release();run.player=null
        run.report.put("result",result).put("finished_at",System.currentTimeMillis())
        try {
            val directory=File(context.filesDir.canonicalFile,"diagnostics");PackChecks.plain(directory)
            check(directory.exists() || directory.mkdirs())
            File(directory,"preview-last.json").writeText(run.report.toString(2))
        } catch(t: Exception) { android.util.Log.e("LocalVoices","Preview diagnostics failed",t) }
        finally {
            run.wav?.let { if(result!="EXPORTED" && it.exists()) it.delete() }
            android.util.Log.i("LocalVoicesMedia",
                "playback profile=${run.profile.id} mode=${if(run.prerecorded) "sample" else "local"} result=$result " +
                "duration_ms=${run.report.optInt("media_duration_ms")} position_ms=${run.report.optInt("playback_position_ms")} " +
                "wav_sha256=${run.report.optString("wav_sha256")} pcm_bytes=${run.report.optInt("pcm_bytes")} stage=${run.failure}")
            synchronized(this) { if(current===run) current=null }
            emit(PreviewState(run.profile.id,when(result) {
                "COMPLETED" -> if(run.prerecorded) "Предзаписанный образец завершён" else "Прослушивание завершено"
                "SAMPLE_UNAVAILABLE" -> "Предзаписанный образец этого голоса ещё не опубликован."
                "INSTALLED_DURING_SAMPLE" -> "Голос установлен. Нажмите «Прослушать», чтобы применить ваши настройки."
                "EXPORTED" -> "WAV подготовлен для отправки"
                "STOPPED" -> if(run.export!=null) "Экспорт отменён" else "Прослушивание остановлено"
                else -> failureMessage(run.export!=null,run.failure)
            },exporting=run.export!=null))
        }
    }
    /** Stop the previous operation synchronously on the UI thread before a new
     * preview starts. This makes switching rows deterministic and prevents a
     * stale worker from taking over playback later. */
    @Synchronized private fun replaceCurrent() {
        val run=current ?: return
        run.canceled.set(true)
        // The public entry points are called from Compose's main thread. Clear
        // the generation before creating the next one; stale worker callbacks
        // then fail `active(run)` and cannot start a second player.
        if(Looper.myLooper()==Looper.getMainLooper()) {
            run.finished=true
            run.player?.release();run.player=null
            run.wav?.let { if(it.exists()) it.delete() }
            current=null
            emit(PreviewState())
        } else main.post { replaceCurrent() }
    }
    @Synchronized fun togglePause() {
        val run=current ?: return
        val player=run.player ?: return
        if(!active(run) || run.finished) return
        try {
            if(player.isPlaying) {
                player.pause()
                emit(PreviewState(run.profile.id,"",true,playing=true,paused=true))
            } else {
                player.start()
                emit(PreviewState(run.profile.id,"",true,playing=true,paused=false))
            }
        } catch(t: IllegalStateException) {
            run.report.put("error",t.toString()).put("error_stage",run.failure.name)
            finish(run,"ERROR")
        }
    }
    fun stop() {
        val run=synchronized(this) { current } ?: return
        run.canceled.set(true)
        main.post {
            if(active(run)) {
                if(run.player!=null) {
                    try { run.report.put("playback_position_ms",run.player!!.currentPosition) } catch(_: IllegalStateException) {}
                    // stop() doesn't fire completion; release and clean this exact
                    // generation before permitting another preview to start.
                    finish(run,"STOPPED")
                } else emit(PreviewState(run.profile.id,if(run.export!=null) "Отмена экспорта" else "Остановка прослушивания",true,exporting=run.export!=null))
            }
        }
    }
    companion object {
        // Keep raw exception details in preview-last.json, not in the screen or
        // TalkBack announcement. These messages describe this audio operation only.
        internal fun failureMessage(exporting: Boolean,failure: Failure): String {
            val reason=when(failure) {
                Failure.AUDIO_FILE -> "Не удалось подготовить аудиофайл. Проверьте свободное место и попробуйте ещё раз."
                Failure.INVALID_TEXT -> "В тексте нет письменности выбранного языка. Измените текст на экране языка."
                Failure.SYNTHESIS -> "Не удалось озвучить текст выбранным голосом. Попробуйте короткий текст или другой установленный голос."
                Failure.PLAYBACK -> "Не удалось воспроизвести аудио. Попробуйте ещё раз."
                Failure.SHARE -> "Не удалось передать WAV другому приложению. Выберите другой способ отправки и повторите экспорт."
                Failure.SAMPLE -> "Не удалось получить предзаписанный образец. Проверьте сеть или попробуйте позже."
            }
            return "Ошибка ${if(exporting) "экспорта" else "прослушивания"}. $reason"
        }
        internal fun audioDirectory(filesRoot: File,exporting: Boolean,at: Long): File {
            PackChecks.plain(filesRoot)
            val directory=File(filesRoot,if(exporting) "audio-share" else "voice-preview")
            PackChecks.plain(directory);check(directory.exists() || directory.mkdirs())
            check(directory.isDirectory)
            // The single worker/current Run excludes active-file cleanup. On
            // the next preview also remove WAVs left by process termination.
            directory.listFiles()?.filter {
                it.name.matches(Regex("[a-z0-9.-]+-[0-9]+\\.wav")) &&
                    (!exporting || it.lastModified()<at-24*60*60*1000L)
            }?.forEach { PackChecks.plain(it);check(it.isFile && it.delete()) }
            if(exporting) check((directory.listFiles()?.sumOf { it.length() } ?: 0L)<32*1024*1024) {
                "Временные образцы аудио заняли доступное место; повторите позднее"
            }
            return directory
        }
        @Volatile private var shared: VoicePreview?=null
        fun get(context: Context): VoicePreview=shared ?: synchronized(this) { shared ?: VoicePreview(context.applicationContext).also { shared=it } }
    }
}
