package org.ttsresearch.localvoices

import java.io.File
import java.net.URI
import javax.net.ssl.HttpsURLConnection
import java.io.IOException
import java.io.FileOutputStream

/** User-facing failure copy; full technical details stay in diagnostics. */
object DownloadMessages {
    // A fully verified package rejected by loadVoice is not a broken download.
    // Do not classify temporary initialization/IO failures as incompatibility.
    fun nativeLoadRefused(error: Throwable): Boolean = error is IllegalStateException &&
        error.message.orEmpty().startsWith("Текущий backend не загрузил ")
    fun unavailableVoiceLabel(profile: Profile): String =
        "${Profiles.actionName(profile)} не запустился с текущим движком. Выберите другой голос."
    fun failure(error: Throwable, partialRetained: Boolean): String {
        val message=error.message.orEmpty()
        return when {
            error is javax.net.ssl.SSLException -> "Не удалось подтвердить безопасное соединение с сервером. Установка остановлена; рабочие голоса сохранены."
            error is IOException -> "Связь с сервером прервалась. Проверьте сеть и повторите загрузку."+
                if(partialRetained) " Полученная часть сохранена." else " Рабочие голоса сохранены."
            message.startsWith("Недостаточно места") -> message
            message.contains("SHA",true) || message.contains("mismatch",true) || message.startsWith("Повреждены") || message.contains("Небезопас",true) ->
                "Пакет не прошёл проверку целостности или безопасности и не установлен. Рабочие голоса сохранены."
            nativeLoadRefused(error) ->
                "Этот пакет не удалось запустить с текущим движком. Голос не активирован и не заменён другим. Повторное скачивание того же пакета не устраняет этот отказ. Выберите другой голос."
            message.startsWith("Текущий backend") || message.startsWith("Native") ->
                "Этот пакет не удалось запустить с текущим движком. Голос не активирован и не заменён другим."
            else -> "Установка не завершена. Рабочие голоса сохранены. Повторите загрузку; подробности доступны в диагностике."
        }
    }
}

/** Ordinary TLS, pinned catalog only. No cookies/auth, disabled TLS validation,
 * Mac proxy, text upload, or provider outside the approved HTTPS host. */
class AppleArchiveDownload(private val connector: (URI)->HttpsURLConnection = { it.toURL().openConnection() as HttpsURLConnection }) {
    @Volatile private var connection: HttpsURLConnection?=null
    fun cancellationAction(): ()->Unit {
        val active=connection
        return { active?.disconnect();Unit }
    }
    fun cancel() { cancellationAction().invoke() }
    companion object {
        fun checkedUri(raw: String): URI = URI(raw).also {
            require(it.scheme=="https" && it.host=="updates.cdn-apple.com" && it.port in listOf(-1,443) && it.userInfo==null && it.fragment==null)
            require(it.path.startsWith("/2025/mobileassets/") && it.path.endsWith(".zip") && it.query==null)
        }
        fun checkedRemoteUri(raw: String): URI = URI(raw).also {
            val cdn=it.host in setOf("objects.githubusercontent.com","github-releases.githubusercontent.com",
                "release-assets.githubusercontent.com")
            // GitHub's signed CDN redirect carries an expiring query string;
            // the pinned release URL itself must remain query-free. Never
            // accept credentials or fragments on either form.
            require(it.scheme=="https" && (it.host=="github.com" || cdn) &&
                it.port in listOf(-1,443) && it.userInfo==null && it.fragment==null &&
                (cdn || it.query==null))
            val path=it.path.orEmpty()
            require(path.trim('/').split('/').none { part -> part.isEmpty() || part=="." || part==".." })
            // Initial URLs are GitHub Release assets; CDN redirect targets are
            // accepted on the GitHub asset hosts without this route.
            require(it.host!="github.com" || path.contains("/releases/download/"))
        }
    }
    fun get(spec: ArchiveSpec, destination: File, canceled: ()->Boolean, trace: (String)->Unit = {},
            remote: Boolean=false, progress: (Long)->Unit): String {
        PackChecks.plain(destination);require(!destination.exists() || (destination.isFile && destination.length()<=spec.bytes))
        // Some current Enhanced packages (for example Neel at ~271 MiB) are
        // larger than the historical 256 MiB ceiling. Keep a bounded limit,
        // while allowing the pinned catalog package without weakening TLS,
        // range, SHA or safe-extraction checks.
        require(spec.bytes in 1..512L*1024*1024 && spec.sha256.matches(Regex("[0-9a-f]{64}")))
        var uri=if(remote) checkedRemoteUri(spec.url) else checkedUri(spec.url);val began=System.nanoTime()
        var redirects=0;var attempts=0
        try {
            while(attempts<8) {
                check(!canceled()) { "Отменено" }
                check(System.nanoTime()-began<=20L*60*1000000000) { "Загрузка превысила 20 минут" }
                val offset=if(destination.exists()) destination.length() else 0L
                if(offset==spec.bytes) {
                    require(PackChecks.sha256(destination,canceled)==spec.sha256) { "Archive SHA-256 mismatch" };return uri.toString()
                }
                require(offset<spec.bytes)
                val end=minOf(spec.bytes-1,offset+8L*1024*1024-1)
                val expectedBytes=end-offset+1
                val c=connector(uri);connection=c
                trace("HTTPS_REQUEST offset=$offset transport_attempt=${attempts+1} url=${uri.toString().substringBefore('?')}")
                c.instanceFollowRedirects=false;c.connectTimeout=30000;c.readTimeout=90000
                c.setRequestProperty("Accept-Encoding","identity")
                c.setRequestProperty("User-Agent","LocalVoices-research/0.2")
                c.setRequestProperty("Range","bytes=$offset-$end")
                try {
                    val code=c.responseCode
                    trace("HTTPS_RESPONSE code=$code content_length=${c.contentLengthLong} range=${c.getHeaderField("Content-Range")}")
                    if(code in listOf(301,302,303,307,308)) {
                        require(++redirects<=3);uri=if(remote) checkedRemoteUri(uri.resolve(c.getHeaderField("Location") ?: error("No redirect location")).toString()) else checkedUri(uri.resolve(c.getHeaderField("Location") ?: error("No redirect location")).toString());continue
                    }
                    require(code==206) { "Archive HTTP $code; expected bounded range" }
                    require(c.contentEncoding in listOf(null,"identity"))
                    require(c.contentLengthLong in listOf(-1L,expectedBytes)) { "Archive length mismatch" }
                    require(c.getHeaderField("Content-Range")=="bytes $offset-$end/${spec.bytes}") { "Archive range mismatch" }
                    var received=offset
                    c.inputStream.use { input -> FileOutputStream(destination,offset>0).use { output ->
                        val buffer=ByteArray(65536)
                        while(true) {
                            check(!canceled()) { "Отменено" }
                            check(System.nanoTime()-began<=20L*60*1000000000) { "Загрузка превысила 20 минут" }
                            val n=input.read(buffer);if(n<0) break
                            received+=n;require(received<=end+1) { "Archive exceeded pinned range" }
                            output.write(buffer,0,n);progress(received)
                        }
                        output.fd.sync()
                    } }
                    if(received!=end+1) throw IOException("Incomplete archive response")
                    check(!canceled()) { "Отменено" }
                    if(received<spec.bytes) continue
                    require(PackChecks.sha256(destination,canceled)==spec.sha256) { "Archive SHA-256 mismatch" }
                    return uri.toString().substringBefore('?')
                } catch(error: IOException) {
                    trace("TRANSPORT_ERROR partial_bytes=${destination.length()} ${error.javaClass.simpleName}: ${error.message}")
                    if(canceled() || ++attempts>=8) throw error
                    // Only transport interruption is retried. Bad size/hash,
                    // host, range, status, or TLS trust failures are not accepted.
                    if(error is javax.net.ssl.SSLHandshakeException || error is javax.net.ssl.SSLPeerUnverifiedException) throw error
                    val until=System.nanoTime()+minOf(1L shl attempts,30L)*1000000000
                    while(System.nanoTime()<until) { check(!canceled()) { "Отменено" };Thread.sleep(200) }
                } finally { c.disconnect();connection=null }
            }
            error("Transport attempt limit")
        } finally { connection?.disconnect();connection=null }
    }
}
