package org.ttsresearch.localvoices

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject

internal data class PublishedVoiceSample(val profileId: String,val locale: String,val quality: String,
    val dataVersion: String,val path: String,val url: String,val sha256: String,val bytes: Long,
    val publication: String,val method: String,val backend: String,val apkVersion: String,val device: String)

/** Exact, publisher-approved audio only; a sample never activates a voice. */
internal object VoiceSampleRules {
    const val MAX_AUDIO_BYTES=8L*1024*1024
    const val MANIFEST_PATH="docs/voices/sample-links.json"
    fun manifestUrl(repo: GitHubRepository)="https://raw.githubusercontent.com/${repo.owner}/${repo.name}/main/$MANIFEST_PATH"
    /** A published Android system WAV may preview a verified or experimental
     * profile. The manifest still requires exact profile data, SHA, device and
     * an APPROVED publication status; untested/blocked profiles stay hidden. */
    fun eligible(profile: Profile)=profile.compatibility==Compatibility.VERIFIED ||
        profile.compatibility==Compatibility.EXPERIMENTAL
    private fun canonicalVersion(value: String)=value.trim().replace('-', '.')
    fun approved(profile: Profile,repo: GitHubRepository,revision: String,sample: PublishedVoiceSample): Boolean {
        val path=sample.path
        return eligible(profile) && revision.matches(Regex("[0-9a-f]{40}")) &&
            sample.profileId==profile.id && sample.locale==profile.locale &&
            sample.quality.equals(profile.quality,true) && canonicalVersion(sample.dataVersion)==canonicalVersion(Profiles.packageVersion(profile)) &&
            sample.publication=="APPROVED" && sample.method=="ANDROID_SYSTEM_TTS_SYNTHESIZE_TO_FILE" &&
            sample.backend.isNotBlank() && sample.apkVersion.isNotBlank() && sample.device.isNotBlank() &&
            sample.sha256.matches(Regex("[0-9a-f]{64}")) && sample.bytes in 44..MAX_AUDIO_BYTES &&
            path.length<=512 && path.startsWith("docs/voices/") && path.endsWith(".wav") &&
            path.matches(Regex("[A-Za-z0-9._/-]+")) && path.split('/').none { it.isEmpty() || it=="." || it==".." } &&
            sample.url=="https://raw.githubusercontent.com/${repo.owner}/${repo.name}/$revision/$path"
    }
}

/** One short WAV on explicit user action; no bulk catalogue/audio sync. */
internal object VoiceSamples {
    class NotPublished: IOException()
    fun fetch(profile: Profile,repository: String,wav: File,canceled: ()->Boolean): PublishedVoiceSample {
        val repo=GitHubReleaseRules.repository(repository) ?: throw NotPublished()
        if(!VoiceSampleRules.eligible(profile)) throw NotPublished()
        val output=ByteArrayOutputStream()
        readHttps(VoiceSampleRules.manifestUrl(repo),512*1024L,canceled) { bytes,count -> output.write(bytes,0,count) }
        val manifest=JSONObject(output.toString(Charsets.UTF_8.name()))
        if(manifest.optInt("schema_version")!=1 || manifest.optString("status")!="READY" ||
            GitHubReleaseRules.repository(manifest.optString("repository"))!=repo) throw NotPublished()
        val revision=manifest.optString("revision")
        val entries=manifest.optJSONArray("samples") ?: throw NotPublished()
        require(entries.length()<=256)
        val matches=(0 until entries.length()).map { entries.getJSONObject(it) }
            .filter { it.optString("profile_id")==profile.id }
        if(matches.size!=1) throw NotPublished()
        val json=matches.single()
        val sample=PublishedVoiceSample(json.optString("profile_id"),json.optString("locale"),json.optString("quality"),
            json.optString("data_version"),json.optString("path"),json.optString("url"),json.optString("sha256"),
            json.optLong("size_bytes"),json.optString("publication_status"),json.optString("method"),
            json.optString("backend"),json.optString("apk_version"),json.optString("device"))
        if(!VoiceSampleRules.approved(profile,repo,revision,sample)) {
            android.util.Log.w("LocalVoicesPreview", "sample rejected id=${profile.id} locale=${sample.locale} quality=${sample.quality} data=${sample.dataVersion} expectedData=${Profiles.packageVersion(profile)} publication=${sample.publication} method=${sample.method} backend=${sample.backend} apk=${sample.apkVersion.isNotBlank()} device=${sample.device.isNotBlank()} revision=$revision url=${sample.url}")
            throw NotPublished()
        }
        PackChecks.plain(wav)
        check(!wav.exists())
        wav.outputStream().use { file ->
            readHttps(sample.url,sample.bytes,canceled) { bytes,count -> file.write(bytes,0,count) }
            file.fd.sync()
        }
        if(canceled()) throw InterruptedIOException("Sample canceled")
        require(wav.length()==sample.bytes && PackChecks.sha256(wav)==sample.sha256)
        val header=ByteArray(12)
        wav.inputStream().use { require(it.read(header)==header.size) }
        require(String(header,0,4,Charsets.US_ASCII)=="RIFF" && String(header,8,4,Charsets.US_ASCII)=="WAVE")
        return sample
    }
    private fun readHttps(url: String,maxBytes: Long,canceled: ()->Boolean,consume: (ByteArray,Int)->Unit) {
        if(canceled()) throw InterruptedIOException("Sample canceled")
        android.util.Log.i("LocalVoicesPreview", "GET $url")
        val connection=URL(url).openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout=8000;connection.readTimeout=8000
            // GitHub raw/content endpoints may redirect between CDN hosts.
            // Refusing a 3xx made a valid published WAV look unavailable.
            connection.instanceFollowRedirects=true
            connection.setRequestProperty("User-Agent","Local-Voices/${BuildConfig.VERSION_NAME}")
            val response=connection.responseCode
            android.util.Log.i("LocalVoicesPreview", "HTTP $response length=${connection.contentLengthLong} url=$url")
            if(response==404) throw NotPublished()
            require(response==200 && connection.contentLengthLong<=maxBytes)
            var total=0L
            connection.inputStream.use { input ->
                val buffer=ByteArray(8192)
                while(true) {
                    if(canceled()) throw InterruptedIOException("Sample canceled")
                    val count=input.read(buffer);if(count<0) break
                    total+=count;require(total<=maxBytes)
                    consume(buffer,count)
                }
            }
            require(total>0)
            android.util.Log.i("LocalVoicesPreview", "read $total bytes url=$url")
        } finally { connection.disconnect() }
    }
}
