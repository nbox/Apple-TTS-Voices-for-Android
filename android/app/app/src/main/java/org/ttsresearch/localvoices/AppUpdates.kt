package org.ttsresearch.localvoices

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.IOException
import java.net.URI
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.util.concurrent.Executors

internal data class GitHubRepository(val owner: String,val name: String) {
    val url: String get() = "https://github.com/$owner/$name"
    val latestUrl: String get() = "https://github.com/$owner/$name/releases/latest"
}
internal data class ReleaseAsset(val name: String,val url: String)
internal data class PublishedRelease(val tag: String,val page: String,val draft: Boolean=false,
                                     val prerelease: Boolean=false,val assets: List<ReleaseAsset> = emptyList())
data class AppUpdate(val tag: String,val url: String,val directApk: Boolean)
data class AppUpdateState(val repository: String="",val checking: Boolean=false,
                          val message: String="",val available: AppUpdate?=null)

/** Small release check, not an APK installer or a voice/backend registry. */
internal object GitHubReleaseRules {
    internal fun apkNames(numericVersion: String): List<String> = listOf(
        "Apple-TTS-Voices-for-Android-$numericVersion-arm64.apk",
        "LocalVoices-$numericVersion-arm64.apk",
        "local-voices-$numericVersion-arm64.apk"
    )

    fun repository(text: String): GitHubRepository? = try {
        val uri=URI(text.trim())
        val parts=uri.path.orEmpty().trim('/').split('/')
        val owner=parts.getOrNull(0).orEmpty()
        val name=parts.getOrNull(1).orEmpty().removeSuffix(".git")
        if(uri.scheme!="https" || !uri.host.orEmpty().equals("github.com",true) ||
            uri.userInfo!=null || uri.port!=-1 || uri.query!=null || uri.fragment!=null ||
            parts.size!=2 || !owner.matches(Regex("[A-Za-z0-9][A-Za-z0-9-]{0,38}")) ||
            !name.matches(Regex("[A-Za-z0-9._-]{1,100}")) || name in listOf(".","..")) null
        else GitHubRepository(owner,name)
    } catch(_: Exception) { null }

    private fun version(text: String): List<Int>? {
        val match=Regex("^[vV]?(\\d+)\\.(\\d+)\\.(\\d+)(?:[-+][A-Za-z0-9.-]+)?$").matchEntire(text) ?: return null
        return (1..3).map { match.groupValues[it].toIntOrNull() ?: return null }
    }
    fun supportedVersion(text: String): Boolean = version(text)!=null
    fun newer(candidate: String,current: String): Boolean {
        val next=version(candidate) ?: return false
        val installed=version(current) ?: return false
        for(i in next.indices) if(next[i]!=installed[i]) return next[i]>installed[i]
        return false
    }
    private fun releaseLink(url: String,repo: GitHubRepository,download: Boolean): Boolean = try {
        val uri=URI(url)
        val prefix="/${repo.owner}/${repo.name}/releases/${if(download) "download/" else "tag/"}"
        uri.scheme=="https" && uri.host.orEmpty().equals("github.com",true) &&
            uri.userInfo==null && uri.port==-1 && uri.query==null && uri.fragment==null &&
            uri.path.orEmpty().startsWith(prefix,true) && uri.path.length>prefix.length &&
            uri.path.split('/').none { it==".." || it=="." }
    } catch(_: Exception) { false }

    fun releaseTag(page: String,repo: GitHubRepository): String? = try {
        val uri=URI(page)
        val prefix="/${repo.owner}/${repo.name}/releases/tag/"
        if(uri.scheme!="https" || !uri.host.orEmpty().equals("github.com",true) ||
            uri.userInfo!=null || uri.port!=-1 || uri.query!=null || uri.fragment!=null ||
            !uri.path.orEmpty().startsWith(prefix,true)) null
        else uri.path.removePrefix(prefix).takeIf { it.isNotBlank() && !it.contains('/') && it !in listOf(".","..") }
    } catch(_: Exception) { null }

    fun updateFromLatestPage(repo: GitHubRepository,page: String,current: String,apkName: String?): AppUpdate? {
        val tag=releaseTag(page,repo) ?: return null
        if(!newer(tag,current)) return null
        val numeric=version(tag)?.joinToString(".") ?: return AppUpdate(tag,page,false)
        val name=apkName ?: return AppUpdate(tag,page,false)
        val apk="${repo.url}/releases/download/$tag/$name"
        return AppUpdate(tag,apk,true)
    }

    fun update(repo: GitHubRepository,release: PublishedRelease,current: String): AppUpdate? {
        if(release.draft || release.prerelease || !newer(release.tag,current) ||
            !releaseLink(release.page,repo,false)) return null
        // Do not pick an arbitrary x86/other-project APK. If no explicit arm64
        // project asset exists, open the release page instead of guessing.
        val numericVersion=version(release.tag)?.joinToString(".") ?: return null
        val apk=apkNames(numericVersion)
            .firstNotNullOfOrNull { name -> release.assets.firstOrNull { asset ->
                asset.name==name && releaseLink(asset.url,repo,true) &&
                    URI(asset.url).path.equals("/${repo.owner}/${repo.name}/releases/download/${release.tag}/$name")
            } }
        return AppUpdate(release.tag,apk?.url ?: release.page,apk!=null)
    }
}

class AppUpdates private constructor(context: Context) {
    private val main=Handler(Looper.getMainLooper())
    private val worker=Executors.newSingleThreadExecutor()
    private val listeners=mutableSetOf<(AppUpdateState)->Unit>()
    private var generation=0L
    private var automaticallyChecked=false
    // The repository is a build-time trust anchor, not a user preference.
    // A user-editable URL could redirect preview and update checks to an
    // arbitrary repository while the APK still presents it as trusted.
    @Volatile var state=AppUpdateState(
        repository=GitHubReleaseRules.repository(BuildConfig.PREVIEW_REPOSITORY)?.url.orEmpty()
    );private set

    @Synchronized fun observe(listener: (AppUpdateState)->Unit) { listeners.add(listener);listener(state) }
    @Synchronized fun remove(listener: (AppUpdateState)->Unit) { listeners.remove(listener) }
    private fun emit(next: AppUpdateState) {
        state=next
        main.post { synchronized(this) { listeners.toList() }.forEach { it(state) } }
    }
    @Synchronized fun dismiss() { emit(state.copy(available=null)) }
    @Synchronized fun check(automatic: Boolean=false) {
        val repo=GitHubReleaseRules.repository(state.repository) ?: return // Empty placeholder makes no request.
        if(state.checking || (automatic && automaticallyChecked)) return
        automaticallyChecked=true
        val request=++generation
        emit(state.copy(checking=true,message="Проверка обновлений…"))
        worker.execute {
            var connection: HttpsURLConnection?=null
            var next=AppUpdateState(repository=repo.url)
            try {
                connection=URL(repo.latestUrl).openConnection() as HttpsURLConnection
                connection.connectTimeout=8000;connection.readTimeout=8000
                connection.instanceFollowRedirects=true
                connection.setRequestProperty("User-Agent","Local-Voices/${BuildConfig.VERSION_NAME}")
                when(connection.responseCode) {
                    200 -> {
                        val page=connection.url.toString()
                        val tag=GitHubReleaseRules.releaseTag(page,repo)
                        val updateCandidate=tag?.let {
                            val numeric=it.trimStart('v','V')
                            if(!GitHubReleaseRules.supportedVersion(it)) null else {
                                GitHubReleaseRules.apkNames(numeric).firstOrNull { name ->
                                    probeApk("${repo.url}/releases/download/$it/$name")
                                }
                            }
                        }
                        val update=GitHubReleaseRules.updateFromLatestPage(repo,page,BuildConfig.VERSION_NAME,updateCandidate)
                        val message=when {
                            update!=null -> "Доступна новая версия ${update.tag}"
                            tag==null || !GitHubReleaseRules.supportedVersion(tag) ->
                                "Не удалось сравнить тег релиза. Нужен формат v0.74.1."
                            else -> "Более новой стабильной версии нет."
                        }
                        next=next.copy(message=message,available=update)
                    }
                    404 -> next=next.copy(message="Публичный репозиторий или стабильный релиз не найден.")
                    403,429 -> next=next.copy(message="Не удалось проверить обновления. Попробуйте позже.")
                    else -> next=next.copy(message="Не удалось проверить обновления. Попробуйте позже.")
                }
            }
            catch(_: IOException) {
                next=next.copy(message="Не удалось проверить обновления. Проверьте сеть и попробуйте позже.")
            } catch(_: Exception) {
                next=next.copy(message="GitHub вернул неподходящие данные релиза. Проверьте репозиторий.")
            } finally { connection?.disconnect() }
            main.post { synchronized(this) { if(generation==request) emit(next) } }
        }
    }
    private fun probeApk(url: String): Boolean = try {
        val connection=URL(url).openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout=8000;connection.readTimeout=8000
            connection.instanceFollowRedirects=true
            connection.requestMethod="HEAD"
            connection.setRequestProperty("User-Agent","Local-Voices/${BuildConfig.VERSION_NAME}")
            connection.responseCode==200
        } finally { connection.disconnect() }
    } catch(_: Exception) { false }

    companion object {
        @Volatile private var shared: AppUpdates?=null
        fun get(context: Context): AppUpdates=shared ?: synchronized(this) {
            shared ?: AppUpdates(context.applicationContext).also { shared=it }
        }
    }
}
