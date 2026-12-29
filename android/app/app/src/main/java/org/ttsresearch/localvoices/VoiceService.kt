package org.ttsresearch.localvoices

import android.media.AudioFormat
import android.speech.tts.*
import android.util.Log
import java.util.Locale
import java.util.MissingResourceException

/** Legacy TTS fields use ISO-3 where available. Numeric world regions such as
 * ar-001 have no ISO-3 country; retain that exact region instead of throwing
 * from a framework language query or silently substituting another country. */
internal fun ttsLanguageCodes(tag: String): Array<String> {
    val locale=Locale.forLanguageTag(tag)
    val language=try { locale.isO3Language } catch(_: MissingResourceException) { locale.language }
    val country=try { locale.isO3Country } catch(_: MissingResourceException) { locale.country }
    return arrayOf(language,country,"")
}

/** Exact ISO-2 / ISO-3 Android TTS request mapping, without choosing a voice. */
internal fun rawTtsRequestLocale(language: String,country: String): String? = when(language.lowercase()) {
    "ru","rus" -> if(country.isEmpty() || country.uppercase() in listOf("RU","RUS")) "ru-RU" else null
    "en","eng" -> when { country.isEmpty() || country.uppercase() in listOf("US","USA") -> "en-US"; country.uppercase() in listOf("IN","IND") -> "en-IN"; country.uppercase() in listOf("AU","AUS") -> "en-AU"; country.uppercase() in listOf("GB","GBR","UK") -> "en-GB"; country.uppercase() in listOf("IE","IRL") -> "en-IE"; country.uppercase() in listOf("ZA","ZAF") -> "en-ZA"; else -> null }
    "fr","fra","fre" -> when { country.isEmpty() || country.uppercase() in listOf("FR","FRA") -> "fr-FR"; country.uppercase() in listOf("CA","CAN") -> "fr-CA"; country.uppercase() in listOf("BE","BEL") -> "fr-BE"; else -> null }
    "es","spa" -> when {
        country.isEmpty() || country.uppercase() in listOf("ES","ESP") -> "es-ES"
        country.uppercase() in listOf("MX","MEX") -> "es-MX"
        country.uppercase() in listOf("CL","CHL") -> "es-CL"
        country.uppercase() in listOf("AR","ARG") -> "es-AR"
        country.uppercase() in listOf("CO","COL") -> "es-CO"
        else -> null
    }
    "pt","por" -> when {
        country.isEmpty() || country.uppercase() in listOf("BR","BRA") -> "pt-BR"
        country.uppercase() in listOf("PT","PRT") -> "pt-PT"
        else -> null
    }
    "pl","pol" -> if(country.isEmpty() || country.uppercase() in listOf("PL","POL")) "pl-PL" else null
    "de","deu","ger" -> if(country.isEmpty() || country.uppercase() in listOf("DE","DEU")) "de-DE" else null
    "it","ita" -> if(country.isEmpty() || country.uppercase() in listOf("IT","ITA")) "it-IT" else null
    "nl","nld","dut" -> when { country.isEmpty() || country.uppercase() in listOf("NL","NLD") -> "nl-NL"; country.uppercase() in listOf("BE","BEL") -> "nl-BE"; else -> null }
    "da","dan" -> if(country.isEmpty() || country.uppercase() in listOf("DK","DNK")) "da-DK" else null
    "fi","fin" -> if(country.isEmpty() || country.uppercase() in listOf("FI","FIN")) "fi-FI" else null
    "ar","ara" -> if(country.isEmpty() || country.uppercase() in listOf("001","ARB")) "ar-001" else null
    "fa","fas","per" -> if(country.isEmpty() || country.uppercase() in listOf("IR","IRN")) "fa-IR" else null
    "hr","hrv" -> if(country.isEmpty() || country.uppercase() in listOf("HR","HRV")) "hr-HR" else null
    "he","heb","iw" -> if(country.isEmpty() || country.uppercase() in listOf("IL","ISR")) "he-IL" else null
    "th","tha" -> if(country.isEmpty() || country.uppercase() in listOf("TH","THA")) "th-TH" else null
    "ja","jpn" -> if(country.isEmpty() || country.uppercase() in listOf("JP","JPN")) "ja-JP" else null
    "wuu" -> if(country.isEmpty() || country.uppercase() in listOf("CN","CHN")) "wuu-CN" else null
    "zh","zho","chi" -> when {
        country.isEmpty() || country.uppercase() in listOf("CN","CHN") -> "zh-CN"
        country.uppercase() in listOf("HK","HKG") -> "zh-HK"
        country.uppercase() in listOf("TW","TWN") -> "zh-TW"
        else -> null
    }
    "ko","kor" -> if(country.isEmpty() || country.uppercase() in listOf("KR","KOR")) "ko-KR" else null
    "mr","mar" -> if(country.isEmpty() || country.uppercase() in listOf("IN","IND")) "mr-IN" else null
    "ta","tam" -> if(country.isEmpty() || country.uppercase() in listOf("IN","IND")) "ta-IN" else null
    "te","tel" -> if(country.isEmpty() || country.uppercase() in listOf("IN","IND")) "te-IN" else null
    "kn","kan" -> if(country.isEmpty() || country.uppercase() in listOf("IN","IND")) "kn-IN" else null
    "bn","ben" -> if(country.isEmpty() || country.uppercase() in listOf("IN","IND")) "bn-IN" else null
    "bho" -> if(country.isEmpty() || country.uppercase() in listOf("IN","IND")) "bho-IN" else null
    "hi","hin" -> if(country.isEmpty() || country.uppercase() in listOf("IN","IND")) "hi-IN" else null
    "gu","guj" -> if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH &&
        (country.isEmpty() || country.uppercase() in listOf("IN","IND"))) "gu-IN" else null
    "pa","pan" -> if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH &&
        (country.isEmpty() || country.uppercase() in listOf("IN","IND"))) "pa-IN" else null
    "or","ori","ory" -> if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH &&
        (country.isEmpty() || country.uppercase() in listOf("IN","IND"))) "or-IN" else null
    "ms","msa","may","zlm" -> if(country.isEmpty() || country.uppercase() in listOf("MY","MYS")) "ms-MY" else null
    "vi","vie" -> if(country.isEmpty() || country.uppercase() in listOf("VN","VNM")) "vi-VN" else null
    "tr","tur" -> if(country.isEmpty() || country.uppercase() in listOf("TR","TUR")) "tr-TR" else null
    "id","ind","in" -> if(country.isEmpty() || country.uppercase() in listOf("ID","IDN")) "id-ID" else null
    "sl","slv" -> if(country.isEmpty() || country.uppercase() in listOf("SI","SVN")) "sl-SI" else null
    "sv","swe" -> if(country.isEmpty() || country.uppercase() in listOf("SE","SWE")) "sv-SE" else null
    "gl","glg" -> if(country.isEmpty() || country.uppercase() in listOf("ES","ESP")) "gl-ES" else null
    "eu","eus","baq" -> if(country.isEmpty() || country.uppercase() in listOf("ES","ESP")) "eu-ES" else null
    "sk","slk","slo" -> if(country.isEmpty() || country.uppercase() in listOf("SK","SVK")) "sk-SK" else null
    "ro","ron","rum" -> if(country.isEmpty() || country.uppercase() in listOf("RO","ROU")) "ro-RO" else null
    "nb","nob" -> if(country.isEmpty() || country.uppercase() in listOf("NO","NOR")) "nb-NO" else null
    "hu","hun" -> if(country.isEmpty() || country.uppercase() in listOf("HU","HUN")) "hu-HU" else null
    "el","ell","gre" -> if(country.isEmpty() || country.uppercase() in listOf("GR","GRC")) "el-GR" else null
    "cs","ces","cze" -> if(country.isEmpty() || country.uppercase() in listOf("CZ","CZE")) "cs-CZ" else null
    "ca","cat" -> if(country.isEmpty() || country.uppercase() in listOf("ES","ESP")) "ca-ES" else null
    "uk","ukr" -> if(country.isEmpty() || country.uppercase() in listOf("UA","UKR")) "uk-UA" else null
    "bg","bul" -> if(country.isEmpty() || country.uppercase() in listOf("BG","BGR")) "bg-BG" else null
    else -> null
}

class VoiceService: TextToSpeechService() {
    private lateinit var backend: NativeBackend
    private lateinit var store: VoiceStore
    private lateinit var settings: LanguageSettingsStore
    @Volatile private var selectedLocale="ru-RU"
    override fun onCreate() {
        // The observed framework super.onCreate() invokes onLoadLanguage,
        // which reads store. Dependencies must exist before that callback.
        store=VoiceStore(this); backend=NativeBackend.get(this)
        settings=LanguageSettingsStore(java.io.File(filesDir.canonicalFile,"language-settings.properties"))
        repairDefaults()
        super.onCreate()
    }
    private fun repairDefaults()=settings.repairUnavailableSelections(Profiles.all.filter(store::installed).map { it.id }.toSet())
    override fun onGetLanguage()=ttsLanguageCodes(selectedLocale)
    private fun locale(language: String,country: String): String? = rawTtsRequestLocale(language,country)?.let {
        Profiles.requestLocale(it,null,country.isNotBlank(),settings.preferredRegions())
    }
    override fun onIsLanguageAvailable(language: String,country: String,variant: String): Int {
        val tag=locale(language,country) ?: return TextToSpeech.LANG_NOT_SUPPORTED
        return if(Profiles.all.any { it.locale==tag && store.installed(it) }) {
            if(country.isEmpty()) TextToSpeech.LANG_AVAILABLE else TextToSpeech.LANG_COUNTRY_AVAILABLE
        } else TextToSpeech.LANG_MISSING_DATA
    }
    override fun onLoadLanguage(language: String,country: String,variant: String): Int {
        repairDefaults()
        val status=onIsLanguageAvailable(language,country,variant)
        if(status>=0) selectedLocale=locale(language,country)!!
        return status
    }
    override fun onGetVoices(): List<Voice> = Profiles.all.filter(store::installed).map { p ->
        Voice(p.id,Locale.forLanguageTag(p.locale),if(p.quality in listOf("Enhanced","Premium")) Voice.QUALITY_HIGH else Voice.QUALITY_NORMAL,Voice.LATENCY_NORMAL,false,emptySet())
    }
    override fun onGetDefaultVoiceNameFor(language: String,country: String,variant: String): String? {
        repairDefaults()
        return locale(language,country)?.let { tag ->
            val id=settings.get(tag).voiceId
            Profiles.all.firstOrNull { it.locale==tag && it.id==id && store.installed(it) }?.id
        }
    }
    override fun onIsValidVoiceName(voiceName: String)=if(Profiles.all.any { it.id==voiceName && store.installed(it) }) TextToSpeech.SUCCESS else TextToSpeech.ERROR
    override fun onLoadVoice(voiceName: String): Int {
        val p=Profiles.all.firstOrNull { it.id==voiceName }
        if(p==null) { ServiceDiagnostics.recordVoiceLoadFailure(this,voiceName,false);return TextToSpeech.ERROR }
        if(!backend.reserveServiceVoice(p)) {
            ServiceDiagnostics.recordVoiceLoadFailure(this,voiceName,false)
            return TextToSpeech.ERROR
        }
        selectedLocale=p.locale; return TextToSpeech.SUCCESS
    }
    override fun onDestroy() {
        try { super.onDestroy() } finally { backend.releaseServiceVoices() }
    }
    override fun onStop() { backend.cancel() }
    override fun onSynthesizeText(request: SynthesisRequest,callback: SynthesisCallback) {
        val token=backend.token(); var accepted=true
        var stage="received"; var resolvedLocale:String?=null; var requestedVoice:String?=null
        try {
            stage="repair_defaults"
            repairDefaults()
            stage="resolve_locale"
            val apiTag=rawTtsRequestLocale(request.language,request.country) ?: throw IllegalArgumentException("Неподдержанный язык")
            stage="callback_start"
            if(callback.start(NativeBackend.SAMPLE_RATE,AudioFormat.ENCODING_PCM_16BIT,1)!=TextToSpeech.SUCCESS) return
            requestedVoice=request.voiceName?.takeIf { it.isNotBlank() }
            val requested=requestedVoice
            stage="resolve_voice"
            val tag=Profiles.requestLocale(apiTag,requested,request.country.isNotBlank(),settings.preferredRegions())
            resolvedLocale=tag
            // Public in the installed SDK. Older/missing implementations remain
            // unattributed and conservatively protected; never guess Binder UID
            // on the framework's queued synthesis thread.
            val caller=try { request.callerUid.takeIf { it>=0 } } catch(_: LinkageError) { null }
            stage="backend_synthesis"
            val bytes=backend.synthesize(request.charSequenceText.toString(),tag,request.speechRate,request.pitch,100,token,
                requestedVoiceId=requested,callerUid=caller,systemServiceRequest=true) { pcm ->
                var offset=0; val chunkSize=(callback.maxBufferSize/2)*2
                check(chunkSize>0)
                while(offset<pcm.size && accepted) {
                    val n=minOf(chunkSize,pcm.size-offset)
                    accepted=callback.audioAvailable(pcm,offset,n)==TextToSpeech.SUCCESS
                    offset+=n
                }
                accepted
            }
            if(backend.token()==token && accepted) {
                check(bytes>0) { "No PCM" }; stage="callback_done"; callback.done()
            } // framework completes stopped requests, never done after cancellation.
        } catch(e: Exception) {
            ServiceDiagnostics.recordFailure(this,request,stage,resolvedLocale,requestedVoice,e)
            Log.e("LocalVoices","TTS failed after applicable foreign-text recovery",e)
            if(backend.token()==token) callback.error(TextToSpeech.ERROR_SYNTHESIS)
        } catch(e: LinkageError) {
            ServiceDiagnostics.recordFailure(this,request,stage,resolvedLocale,requestedVoice,e)
            Log.e("LocalVoices","Native runtime unavailable",e); callback.error(TextToSpeech.ERROR_SYNTHESIS)
        }
    }
}
