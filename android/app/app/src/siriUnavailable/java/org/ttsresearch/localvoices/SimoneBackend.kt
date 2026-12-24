package org.ttsresearch.localvoices

import android.content.Context

/** Normal builds have neither Siri models nor ONNX/JNI runtime. */
internal class SimoneBackend(@Suppress("UNUSED_PARAMETER") context: Context,
                             @Suppress("UNUSED_PARAMETER") maui:MauiBackend) {
    fun close()=Unit
    @Suppress("UNUSED_PARAMETER")
    fun closeProfileSessions(profile:Profile):Unit = error("Siri research отсутствует в этой сборке")
    @Suppress("UNUSED_PARAMETER")
    fun prepare(profile:Profile,canceled:()->Boolean,progress:(Long)->Unit):Unit =
        error("Siri research data отсутствуют в обычной сборке")
    @Suppress("UNUSED_PARAMETER")
    fun boundedInputs(profile:Profile,text:String):List<String> = error("Siri research отсутствует в этой сборке")
    @Suppress("UNUSED_PARAMETER")
    fun synthesize(profile: Profile,text: String,parameters: SpeechParameters,
                   canceled: ()->Boolean,sink: (ByteArray)->Boolean): Long =
        error("Siri research отсутствует в этой сборке; другой голос не подставляется")
    companion object {
        val PROFILES:List<Profile> get()=error("Siri research profiles отсутствуют в обычной сборке")
        @Suppress("UNUSED_PARAMETER")
        fun assetDirectory(profile:Profile):String=error("Siri research data отсутствуют в обычной сборке")
        val PROFILE: Profile get()=error("Siri research profile отсутствует в обычной сборке")
    }
}
