package org.ttsresearch.localvoices

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.File
import java.io.RandomAccessFile
import org.json.JSONObject

class MainActivity: ComponentActivity() {
    private var preview: VoicePreview?=null
    private var handledK2Trial: String?=null
    override fun onNewIntent(request: android.content.Intent) {
        super.onNewIntent(request)
        setIntent(request)
        // PackageUpdateActivity/SystemUI may restore this task before the
        // explicit debug request arrives. Handle that request on the same
        // existing entry point, not only during the first onCreate.
        if(BuildConfig.DEBUG && request.getStringExtra("diagnostic")=="k2") {
            try { startK2Intent(request) }
            catch(t: Exception) { android.util.Log.e("LocalVoices","K2 intent dispatch failed",t) }
        }
    }
    private fun startK2Intent(request: android.content.Intent) {
        check(BuildConfig.DEBUG)
        val trialId=request.getStringExtra("trial_id") ?: "manual-${System.currentTimeMillis()}"
        require(trialId.matches(Regex("[a-z0-9-]{1,80}")))
        val diagnostics=File(filesDir,"diagnostics").apply { mkdirs() }
        // Redelivery must not schedule a second native/install attempt or
        // replace an already terminal record for the same debug request.
        if(handledK2Trial==trialId || File(diagnostics,"k2-$trialId.json").exists()) return
        val requestedProfile=request.getStringExtra("profile_id")
        val profile=Profiles.all.singleOrNull { it.id==requestedProfile }
        android.util.Log.i("LocalVoices","k2 received trial=$trialId profile=$requestedProfile")
        try {
            requireNotNull(profile) { "Неизвестный диагностический профиль" }
            val downloads=VoiceDownloads.get(this)
            check(!downloads.state.busy) { "Другая загрузка ещё не завершена" }
            // A private K2 control may exercise a profile whose public catalog
            // status is BLOCKED.  That status is a user-facing policy, not
            // evidence that the exact research path is impossible.  Keep the
            // normal UI fail-closed; only this explicit debug entry point may
            // reach the backend so a new causal hypothesis can be measured.
            val allowResearchBlocked = BuildConfig.PRIVATE_RESEARCH &&
                request.getStringExtra("diagnostic") == "k2"
            check(allowResearchBlocked || !downloads.state.blocks(profile)) {
                "Профиль заблокирован текущим путём"
            }
            handledK2Trial=trialId
            downloads.start(profile,trialId,allowResearchBlocked)
        } catch(t: Throwable) {
            File(diagnostics,"k2-$trialId.json").writeText(JSONObject()
                .put("trial_id",trialId).put("profile",requestedProfile ?: JSONObject.NULL)
                .put("at",System.currentTimeMillis())
                .put("status","FAIL").put("error",t.toString())
                .put("committed",false).put("full_goal_acceptance",false).toString(2))
            throw t
        }
    }
    /** Debug-only matrix cleanup for a profile just activated by K2. */
    private fun startMatrixDeleteIntent(request: android.content.Intent) {
        check(BuildConfig.DEBUG)
        val trial=request.getStringExtra("trial_id") ?: "manual-" + System.currentTimeMillis()
        val id=request.getStringExtra("profile_id")
        Thread {
            val report=JSONObject().put("trial_id",trial).put("profile",id)
                .put("at",System.currentTimeMillis()).put("full_goal_acceptance",false)
            try {
                val profile=Profiles.all.single { it.id==id }
                NativeBackend.get(this).removeProfile(profile) { true }
                check(!VoiceStore(this).installed(profile))
                report.put("status","PASS").put("installed_after",false)
            } catch(t: Throwable) {
                report.put("status","FAIL").put("error",t.toString())
                android.util.Log.e("LocalVoices","matrix delete " + trial,t)
            }
            File(filesDir,"diagnostics/matrix-delete-" + trial + ".json").apply {
                parentFile?.mkdirs();writeText(report.toString(2))
            }
        }.start()
    }
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        try {
            val manager=VoiceManager.get(this);val downloads=VoiceDownloads.get(this)
            val updates=AppUpdates.get(this)
            preview=VoicePreview.get(this);manager.refresh()
            setContent { VoiceScreens(manager,downloads,preview!!,updates,::shareDiagnostics,::openGitHubLink) }
            if(BuildConfig.DEBUG) when(intent.getStringExtra("diagnostic")) {
                "k1" -> Thread { runDiagnostic() }.start()
                "k2" -> startK2Intent(intent)
                "matrix-delete" -> startMatrixDeleteIntent(intent)
            }
            updates.check(automatic=true)
        } catch(t: Exception) {
            android.util.Log.e("LocalVoices","Settings unavailable; no fallback",t)
            setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) {
                Column(Modifier.padding(24.dp).statusBarsPadding().verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    Text("Настройки недоступны",style=MaterialTheme.typography.headlineSmall)
                    Text(UiErrorMessages.startup())
                }
            } } }
        }
    }
    override fun onResume() {
        super.onResume()
        try { VoiceManager.get(this).refresh() } catch(_: Exception) { /* Error screen preserves voice files. */ }
    }
    override fun onStop() { preview?.stop();super.onStop() }
    private fun openGitHubLink(url: String) {
        try {
            startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(url)))
        } catch(_: Exception) {
            android.widget.Toast.makeText(this,"Не удалось открыть ссылку. Проверьте наличие браузера.",android.widget.Toast.LENGTH_LONG).show()
        }
    }
    private fun shareDiagnostics() {
        try {
            val directory=File(cacheDir.canonicalFile,"diagnostic-share");PackChecks.plain(directory)
            check(directory.exists() || directory.mkdirs())
            val file=File(directory,"local-voices-diagnostics.json")
            file.writeText(VoiceManager.get(this).diagnostics().toString(2))
            val uri=androidx.core.content.FileProvider.getUriForFile(this,packageName+".diagnostics",file)
            val share=android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type="application/json";putExtra(android.content.Intent.EXTRA_STREAM,uri)
                clipData=android.content.ClipData.newUri(contentResolver,"Local Voices diagnostics",uri)
                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(android.content.Intent.createChooser(share,"Выберите, куда отправить диагностику"))
        } catch(t: Exception) { android.util.Log.e("LocalVoices","Diagnostics export failed",t);VoiceManager.get(this).refresh(UiErrorMessages.operation("Ошибка экспорта диагностики")) }
    }
    private fun runDiagnostic(): String {
        val report=JSONObject(); val directory=File(filesDir,"diagnostics").apply { mkdirs() }
        val at=System.currentTimeMillis(); report.put("at",at); report.put("stage","K1 debug-local-data")
        val trialId=intent.getStringExtra("trial_id") ?: "manual-$at"
        report.put("trial_id",trialId)
        try {
            require(trialId.matches(Regex("[a-z0-9-]{1,80}")))
            check(VoiceStore(this).seedK1()) { "K1 fixtures absent (normal APK); downloader required" }
            val backend=NativeBackend.get(this); backend.close()
            val text="Проверка собственного движка. Сегодня контрольный номер ${at%100000}. The new Android voice service reads this English sentence. Затем снова звучит русский текст."
            report.put("text",text)
            val file=File(directory,"k1-$at.wav")
            RandomAccessFile(file,"rw").use { out ->
                out.setLength(0); out.write(ByteArray(44))
                val bytes=backend.synthesize(text,"ru-RU",100,100,100,backend.token()) { pcm -> out.write(pcm); true }
                report.put("bytes",bytes); report.put("wav",file.name)
                out.seek(0); out.write(wavHeader(bytes.toInt())); check(bytes>0)
            }
            report.put("status","PCM_OBSERVED_NOT_FULL_ACCEPTANCE")
            return "K1: PCM сохранён; системный сервис проверяется собственным Android-клиентом отдельно"
        } catch(t: Throwable) { report.put("status","FAIL"); report.put("error",t.toString()); android.util.Log.e("LocalVoices","diagnostic",t); return "K1 ошибка: $t" }
        finally { File(directory,"k1-result.json").writeText(report.toString(2)) }
    }
    private fun wavHeader(bytes: Int): ByteArray {
        val b=java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(bytes+36).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1)
            .putInt(NativeBackend.SAMPLE_RATE).putInt(NativeBackend.SAMPLE_RATE*2).putShort(2).putShort(16).put("data".toByteArray()).putInt(bytes)
        return b.array()
    }
}
