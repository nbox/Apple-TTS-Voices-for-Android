package org.ttsresearch.localvoices

import android.content.Context
import android.speech.tts.SynthesisRequest
import java.io.File
import java.security.MessageDigest
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.AtomicMoveNotSupportedException
import org.json.JSONObject

/** Bounded, text-free evidence for failures received through Android TTS. */
object ServiceDiagnostics {
    private const val FILE_NAME = "service-last-failure.json"

    fun recordFailure(context: Context, request: SynthesisRequest, stage: String,
                      resolvedLocale: String?, voiceId: String?, error: Throwable) {
        try {
            val text=request.charSequenceText?.toString().orEmpty()
            write(context,JSONObject()
                .put("timestamp_ms",System.currentTimeMillis())
                .put("stage",stage)
                .put("language",request.language)
                .put("country",request.country)
                .put("voice_name",request.voiceName ?: JSONObject.NULL)
                .put("resolved_locale",resolvedLocale ?: JSONObject.NULL)
                .put("profile_id",voiceId ?: JSONObject.NULL)
                .put("speech_rate",request.speechRate)
                .put("pitch",request.pitch)
                .put("text_length",text.length)
                .put("text_utf8_bytes",text.toByteArray(Charsets.UTF_8).size)
                .put("text_sha256",sha256(text))
                .put("exception",error.javaClass.name))
        } catch(_: Throwable) {
            // Diagnostics must never alter the TTS error path.
        }
    }

    fun recordVoiceLoadFailure(context: Context, voiceName: String, installed: Boolean) {
        try {
            write(context,JSONObject()
                .put("timestamp_ms",System.currentTimeMillis())
                .put("stage","load_voice")
                .put("voice_name",voiceName)
                .put("profile_id",voiceName)
                .put("installed",installed)
                .put("exception","VoiceNotAvailable"))
        } catch(_: Throwable) {
            // Diagnostics must never alter the TTS error path.
        }
    }

    private fun write(context: Context, payload: JSONObject) {
            val directory=File(context.filesDir.canonicalFile,"diagnostics").apply { mkdirs() }
            val target=File(directory,FILE_NAME)
            val temporary=File(directory,".$FILE_NAME.tmp")
            temporary.writeText(payload.toString(2),Charsets.UTF_8)
            try {
                Files.move(temporary.toPath(),target.toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING)
            } catch(_: AtomicMoveNotSupportedException) {
                Files.move(temporary.toPath(),target.toPath(),StandardCopyOption.REPLACE_EXISTING)
            }
    }

    fun read(context: Context): JSONObject? = try {
        val file=File(context.filesDir.canonicalFile,"diagnostics/$FILE_NAME")
        if(!file.isFile || file.length()>16*1024) null else JSONObject(file.readText(Charsets.UTF_8))
    } catch(_: Throwable) { null }

    private fun sha256(value: String): String {
        val digest=MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it.toInt() and 255) }
    }
}
