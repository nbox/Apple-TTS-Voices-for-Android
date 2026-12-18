package org.ttsresearch.localvoices

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech

class CheckVoiceDataActivity: Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val store=VoiceStore(this)
        fun code(tag: String)=java.util.Locale.forLanguageTag(tag).let { it.isO3Language+"-"+it.isO3Country }
        val present=Profiles.all.filter(store::installed).map { code(it.locale) }.distinct()
        val absent=Profiles.all.filterNot(store::installed).map { code(it.locale) }.distinct().filterNot { it in present }
        setResult(if(present.isEmpty()) TextToSpeech.Engine.CHECK_VOICE_DATA_FAIL else TextToSpeech.Engine.CHECK_VOICE_DATA_PASS,
            Intent().putStringArrayListExtra(TextToSpeech.Engine.EXTRA_AVAILABLE_VOICES,ArrayList(present))
                .putStringArrayListExtra(TextToSpeech.Engine.EXTRA_UNAVAILABLE_VOICES,ArrayList(absent)))
        finish()
    }
}
class InstallVoiceDataActivity: Activity() {
    override fun onCreate(state: Bundle?) { super.onCreate(state); startActivity(Intent(this,MainActivity::class.java)); finish() }
}
