package org.ttsresearch.localvoices

import android.content.Context
import java.net.URI
import org.json.JSONObject

/** Metadata-only view of the research package manifest. Model bytes remain in
 * release assets and are verified by the existing staged ZIP path. */
data class RemotePackage(val profileId: String,val url: String,val bytes: Long,
                         val sha256: String,val revision: String) {
    fun archive()=ArchiveSpec(url,bytes,sha256)
}
data class RemoteSharedPackage(val packageId: String,val url: String,val bytes: Long,
                               val sha256: String,val revision: String,
                               val payload: Map<String,DataFile>) {
    fun archive()=ArchiveSpec(url,bytes,sha256)
}

/** Files shared by every Maui profile. They are runtime model resources, not
 * a voice-specific archive, and are therefore delivered once per device. */
object MauiCommonSpecs {
    val files=linkedMapOf(
        "clm.dat" to DataFile("clm.dat",5857444L,"7f8ee92cd518caca453b3cf6bd0f7d30f77056842f821925558f39cbc479f798"),
        "clmnn.dat" to DataFile("clmnn.dat",521214L,"708a4985544e9c8cce80dea0a3635289e2191cb30f5a97da52c7ce08eb48c99d"),
        "msp.dat" to DataFile("msp.dat",213872L,"dce2428a49595d8ca2cb9d90d1414077169c9cc64908ca27b81077bed371b967"),
        "sysdct.dat" to DataFile("sysdct.dat",188392L,"b95b1299ac62db71cf22ef7d1589463140c54346ef545da0e40c02f034ffa689")
    )
}

object RemotePackageCatalog {
    private const val ASSET="remote-packages.json"
    private val sha=Regex("[0-9a-f]{64}")
    private val rev=Regex("[0-9a-f]{40}")
    private val hosts=setOf("github.com","objects.githubusercontent.com","github-releases.githubusercontent.com")
    private fun repository(raw:String): Pair<String,String>?=try {
        val uri=URI(raw);val parts=uri.path.orEmpty().trim('/').split('/')
        val owner=parts.getOrNull(0).orEmpty();val name=parts.getOrNull(1).orEmpty().removeSuffix(".git")
        if(uri.scheme!="https" || uri.host!="github.com" || uri.port !in listOf(-1,443) ||
            uri.userInfo!=null || uri.query!=null || uri.fragment!=null || parts.size!=2 ||
            !owner.matches(Regex("[A-Za-z0-9][A-Za-z0-9-]{0,38}")) ||
            !name.matches(Regex("[A-Za-z0-9._-]{1,100}"))) null else owner to name
    } catch(_:Exception) { null }
    private fun releaseUrl(raw:String,repo:Pair<String,String>)=try {
        val uri=URI(raw);val path=uri.path.orEmpty()
        val prefix="/${repo.first}/${repo.second}/releases/download/"
        uri.scheme=="https" && uri.host in hosts && uri.port in listOf(-1,443) &&
            uri.userInfo==null && uri.query==null && uri.fragment==null &&
            // URI paths begin with `/`; strip it before rejecting empty or
            // traversal components.  Checking the raw split would reject
            // every valid GitHub Release URL because of that leading slash.
            path.startsWith(prefix) && path.length>prefix.length && path.trim('/').split('/').none { it.isEmpty() || it=="." || it==".." }
    } catch(_:Exception) { false }
    private data class Parsed(val packages: List<RemotePackage>,val shared: RemoteSharedPackage?)
    private fun read(context:Context): Parsed {
      return try {
        val text=try { context.assets.open(ASSET).bufferedReader().use { it.readText() } } catch(_:Exception) { return Parsed(emptyList(),null) }
        require(text.length<=1024*1024)
        val root=JSONObject(text)
        if(root.optInt("schema_version")!=1 || root.optString("status")!="READY") return Parsed(emptyList(),null)
        val repository=repository(root.getString("repository")) ?: return Parsed(emptyList(),null)
        val revision=root.getString("revision");require(rev.matches(revision))
        val rows=root.optJSONArray("packages") ?: return Parsed(emptyList(),null);require(rows.length()<=256)
        // OpenEVV profiles use the ELOQUENCE_RESEARCH enum in the Android
        // catalogue, so they must be included in the same remote set.
        val required=Profiles.all.filter { it.backend==Backend.SIRI_RESEARCH || it.backend==Backend.ELOQUENCE_RESEARCH }.map { it.id }.toSet()
        require(rows.length()==required.size)
        val seen=HashSet<String>();val result=ArrayList<RemotePackage>(rows.length())
        for(i in 0 until rows.length()) {
            val row=rows.getJSONObject(i);val id=row.getString("profile_id")
            require(seen.add(id)) { "Дубликат remote profile: $id" }
            val profile=Profiles.all.singleOrNull { it.id==id } ?: error("Неизвестный remote profile: $id")
            require(profile.backend==Backend.SIRI_RESEARCH || profile.backend==Backend.ELOQUENCE_RESEARCH)
            // The manifest carries the exact transport token.  Do not use the
            // dotted UI version here: research identifiers intentionally keep
            // hyphens (tara-1029, eci-enu-6.1), and Maui/Siri installs depend
            // on this catalog parsing successfully to discover maui-common.
            require(id in required && row.getString("version")==Profiles.manifestPackageVersion(profile))
            val url=row.getString("archive_url");require(releaseUrl(url,repository)) { "Небезопасный remote URL: $id" }
            val bytes=row.getLong("archive_bytes");require(bytes in 1..(2L*1024*1024*1024))
            val hash=row.getString("archive_sha256");require(sha.matches(hash))
            val payload=row.optJSONArray("payload") ?: error("Нет payload: $id")
            val expected=profile.files.associateBy { it.name };require(payload.length()==expected.size)
            val payloadNames=HashSet<String>()
            for(j in 0 until payload.length()) {
                val item=payload.getJSONObject(j);val name=item.getString("file")
                require(payloadNames.add(name) && expected.containsKey(name)) { "Payload не совпадает: $id/$name" }
                val exact=expected.getValue(name)
                require(item.getLong("bytes")==exact.bytes && item.getString("sha256")==exact.sha256)
            }
            result+=RemotePackage(id,url,bytes,hash,revision)
        }
        require(seen==required)
        val sharedRows=root.optJSONArray("shared_packages") ?: error("Нет shared_packages")
        require(sharedRows.length()==1)
        val sharedRow=sharedRows.getJSONObject(0)
        require(sharedRow.getString("package_id")=="maui-common")
        val sharedUrl=sharedRow.getString("archive_url")
        require(releaseUrl(sharedUrl,repository))
        val sharedBytes=sharedRow.getLong("archive_bytes");require(sharedBytes in 1..(512L*1024*1024))
        val sharedSha=sharedRow.getString("archive_sha256");require(sha.matches(sharedSha))
        val sharedPayload=sharedRow.optJSONArray("payload") ?: error("Нет Maui common payload")
        require(sharedPayload.length()==MauiCommonSpecs.files.size)
        val payload=linkedMapOf<String,DataFile>()
        for(i in 0 until sharedPayload.length()) {
            val item=sharedPayload.getJSONObject(i);val name=item.getString("file")
            val expected=MauiCommonSpecs.files[name] ?: error("Неизвестный Maui common файл: $name")
            require(item.getLong("bytes")==expected.bytes && item.getString("sha256")==expected.sha256)
            require(payload.put(name,expected)==null)
        }
        require(payload.keys==MauiCommonSpecs.files.keys)
        Parsed(result,RemoteSharedPackage("maui-common",sharedUrl,sharedBytes,sharedSha,revision,payload))
      } catch(error:Exception) {
        // Keep malformed manifests fail-closed; retain a private diagnostic
        // cause so device acceptance can distinguish a rejected manifest from
        // a transport failure without exposing it in the UI.
        android.util.Log.e("LocalVoices", "remote manifest rejected", error)
        Parsed(emptyList(),null)
      }
    }
    @Volatile private var cached: Parsed?=null
    @Synchronized private fun parsed(context:Context): Parsed = cached ?: read(context).also { cached=it }
    @Synchronized fun all(context:Context): Map<String,RemotePackage> = parsed(context).packages.associateBy { it.profileId }
    fun spec(context:Context,profile:Profile): RemotePackage? = all(context)[profile.id]
    fun shared(context:Context): RemoteSharedPackage? = parsed(context).shared
    internal fun resetForTests() { synchronized(this) { cached=null } }
}
