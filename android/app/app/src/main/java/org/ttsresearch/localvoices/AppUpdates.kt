package org.ttsresearch.localvoices

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URI
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.util.concurrent.Executors
import org.json.JSONObject

internal data class GitHubRepository(val owner: String,val name: String) {
    val url: String get() = "https://github.com/$owner/$name"
    val latestUrl: String get() = "https://api.github.com/repos/$owner/$name/releases/latest"
}
internal data class ReleaseAsset(val name: String,val url: String)
internal data class PublishedRelease(val tag: String,val page: String,val draft: Boolean=false,
                                     val prerelease: Boolean=false,val assets: List<ReleaseAsset> = emptyList())
data class AppUpdate(val tag: String,val url: String,val directApk: Boolean)
data class AppUpdateState(val repository: String="",val checking: Boolean=false,
                          val message: String="",val available: AppUpdate?=null)

/** Small release check, not an APK installer or a voice/backend registry. */
internal object GitHubReleaseRules {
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

    fun update(repo: GitHubRepository,release: PublishedRelease,current: String): AppUpdate? {
        if(release.draft || release.prerelease || !newer(release.tag,current) ||
            !releaseLink(release.page,repo,false)) return null
        // Do not pick an arbitrary x86/other-project APK. If no explicit arm64
        // project asset exists, open the release page instead of guessing.
        val apk=release.assets.firstOrNull {
            it.name.startsWith("local-voices-") && it.name.endsWith("-arm64.apk") && releaseLink(it.url,repo,true)
        }
        return AppUpdate(release.tag,apk?.url ?: release.page,apk!=null)
    }
}

class AppUpdates private constructor(context: Context) {
    private val preferences=context.getSharedPreferences("app-settings",Context.MODE_PRIVATE)
    private val main=Handler(Looper.getMainLooper())
    private val worker=Executors.newSingleThreadExecutor()
    private val listeners=mutableSetOf<(AppUpdateState)->Unit>()
    private var generation=0L
    private var automaticallyChecked=false
    @Volatile var state=AppUpdateState(repository=run {
        // Keep the published preview repository visible on a fresh install;
        // an explicit empty value still disables network features.
        val configured=if(preferences.contains("github_repository"))
            preferences.getString("github_repository","").orEmpty()
        else BuildConfig.PREVIEW_REPOSITORY
        GitHubReleaseRules.repository(configured)?.url.orEmpty()
    });private set

    @Synchronized fun observe(listener: (AppUpdateState)->Unit) { listeners.add(listener);listener(state) }
    @Synchronized fun remove(listener: (AppUpdateState)->Unit) { listeners.remove(listener) }
    private fun emit(next: AppUpdateState) {
        state=next
        main.post { synchronized(this) { listeners.toList() }.forEach { it(state) } }
    }
    @Synchronized fun configure(text: String) {
        val normalized=if(text.isBlank()) "" else requireNotNull(GitHubReleaseRules.repository(text)).url
        if(normalized==state.repository) return
        generation++;automaticallyChecked=false
        preferences.edit().putString("github_repository",normalized).apply()
        emit(AppUpdateState(repository=normalized))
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
                connection.instanceFollowRedirects=false
                connection.setRequestProperty("Accept","application/vnd.github+json")
                connection.setRequestProperty("X-GitHub-Api-Version","2026-03-10")
                connection.setRequestProperty("User-Agent","Local-Voices/${BuildConfig.VERSION_NAME}")
                when(connection.responseCode) {
                    200 -> {
                        val maxBytes=256*1024
                        require(connection.contentLengthLong<=maxBytes)
                        val bytes=connection.inputStream.use { input ->
                            val output=ByteArrayOutputStream();val buffer=ByteArray(8192)
                            while(true) {
                                val count=input.read(buffer);if(count<0) break
                                require(output.size()+count<=maxBytes);output.write(buffer,0,count)
                            }
                            output.toByteArray()
                        }
                        val json=JSONObject(String(bytes,Charsets.UTF_8))
                        val assets=json.optJSONArray("assets")
                        val release=PublishedRelease(json.getString("tag_name"),json.getString("html_url"),
                            json.optBoolean("draft"),json.optBoolean("prerelease"),
                            (0 until (assets?.length() ?: 0)).map { index ->
                                val asset=assets!!.getJSONObject(index)
                                ReleaseAsset(asset.optString("name"),asset.optString("browser_download_url"))
                            })
                        val update=GitHubReleaseRules.update(repo,release,BuildConfig.VERSION_NAME)
                        val message=when {
                            update!=null -> "Доступна новая версия ${update.tag}"
                            !release.draft && !release.prerelease && GitHubReleaseRules.newer(release.tag,BuildConfig.VERSION_NAME) ->
                                "Не удалось подтвердить ссылку на новый релиз. Проверьте репозиторий."
                            !GitHubReleaseRules.supportedVersion(release.tag) ->
                                "Не удалось сравнить тег релиза. Нужен формат v0.74.1."
                            else -> "Более новой стабильной версии нет."
                        }
                        next=next.copy(message=message,available=update)
                    }
                    404 -> next=next.copy(message="Публичный репозиторий или стабильный релиз не найден.")
                    403,429 -> next=next.copy(message="GitHub временно ограничил запросы. Попробуйте позже.")
                    else -> next=next.copy(message="Не удалось проверить обновления. Попробуйте позже.")
                }
            } catch(_: IOException) {
                next=next.copy(message="Не удалось проверить обновления. Проверьте сеть и попробуйте позже.")
            } catch(_: Exception) {
                next=next.copy(message="GitHub вернул неподходящие данные релиза. Проверьте репозиторий.")
            } finally { connection?.disconnect() }
            main.post { synchronized(this) { if(generation==request) emit(next) } }
        }
    }
    companion object {
        @Volatile private var shared: AppUpdates?=null
        fun get(context: Context): AppUpdates=shared ?: synchronized(this) {
            shared ?: AppUpdates(context.applicationContext).also { shared=it }
        }
    }
}
