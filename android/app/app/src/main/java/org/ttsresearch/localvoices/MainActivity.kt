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

class MainActivity: ComponentActivity() {
    private var preview: VoicePreview?=null
    private var diagnosticsInProgress=false
    override fun onNewIntent(request: android.content.Intent) {
        super.onNewIntent(request)
        setIntent(request)
    }
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        enableEdgeToEdge()
        try {
            val manager=VoiceManager.get(this);val downloads=VoiceDownloads.get(this)
            val updates=AppUpdates.get(this)
            preview=VoicePreview.get(this);manager.refresh()
            setContent { VoiceScreens(manager,downloads,preview!!,updates,::shareDiagnostics,::openGitHubLink) }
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
        if(diagnosticsInProgress) return
        diagnosticsInProgress=true
        android.widget.Toast.makeText(this,"Подготовка диагностики…",android.widget.Toast.LENGTH_SHORT).show()
        VoiceManager.get(this).diagnosticsAsync({ report ->
            try {
                val directory=File(cacheDir.canonicalFile,"diagnostic-share");PackChecks.plain(directory)
                check(directory.exists() || directory.mkdirs())
                val file=File(directory,"local-voices-diagnostics.json")
                file.writeText(report.toString(2))
                val uri=androidx.core.content.FileProvider.getUriForFile(this,packageName+".diagnostics",file)
                val share=android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type="application/json";putExtra(android.content.Intent.EXTRA_STREAM,uri)
                    clipData=android.content.ClipData.newUri(contentResolver,"Local Voices diagnostics",uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(android.content.Intent.createChooser(share,"Выберите, куда отправить диагностику"))
            } catch(t: Exception) {
                android.util.Log.e("LocalVoices","Diagnostics export failed",t)
                VoiceManager.get(this).refresh(UiErrorMessages.operation("Ошибка экспорта диагностики"))
            } finally { diagnosticsInProgress=false }
        }, { t ->
            android.util.Log.e("LocalVoices","Diagnostics generation failed",t)
            VoiceManager.get(this).refresh(UiErrorMessages.operation("Ошибка экспорта диагностики"))
            diagnosticsInProgress=false
        })
    }
}
