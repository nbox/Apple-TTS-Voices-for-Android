package org.ttsresearch.localvoices

import android.content.Context
import java.io.File
import java.security.MessageDigest
import org.json.JSONArray
import java.util.concurrent.atomic.AtomicLong

class VoiceStore(private val context: Context) {
    init {
        if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.ELOQUENCE_RESEARCH) Profiles.enableEloquenceResearch(EloquenceBackend.PROFILES)
        if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH) Profiles.enableSiriResearch(SimoneBackend.PROFILES)
        if(BuildConfig.PRIVATE_RESEARCH && BuildConfig.MAUI_RESEARCH) Profiles.enableMauiResearch(MauiBackend.PROFILES)
    }
    val packs=FilePackStore(File(context.filesDir,"voices"))
    val root get()=packs.root
    fun folder(profile: Profile) = if(profile.backend==Backend.ELOQUENCE_RESEARCH && !BuildConfig.REMOTE_RESEARCH_MODELS)
        File(context.applicationInfo.nativeLibraryDir).canonicalFile else packs.folder(profile)
    fun installed(profile: Profile) = if(profile.backend==Backend.SIRI_RESEARCH)
        // Bundled assets are an installation source, not prepared voice data.
        // Expose the exact system voice only after the existing worker commits it.
        BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH && packs.installed(profile)
        else if(profile.backend==Backend.ELOQUENCE_RESEARCH && !BuildConfig.REMOTE_RESEARCH_MODELS)
        BuildConfig.PRIVATE_RESEARCH && BuildConfig.ELOQUENCE_RESEARCH && profile.files.all {
            val file=File(folder(profile),it.name);file.isFile && file.length()==it.bytes
        } else packs.installed(profile)
    fun validate(profile: Profile) = synchronized(FilePackStore.lock) { PackChecks.validate(profile,folder(profile)) }
    fun runtimeFiles(): List<File> {
        val directory = File(context.filesDir, "runtime").apply { mkdirs() }
        val manifest=context.assets.open("runtime-manifest.json").bufferedReader().use { JSONArray(it.readText()) }
        return (0 until manifest.length()).map { i ->
            val spec=manifest.getJSONObject(i)
            val name=spec.getString("name")
            require(name.matches(Regex("[a-z0-9_]+\\.xmf")))
            val dest = File(directory, name)
            val expected=spec.getString("sha256")
            if (!dest.isFile || dest.length()!=spec.getLong("bytes") || sha256(dest)!=expected) {
                val temp=File(directory,"$name.tmp")
                try {
                    context.assets.open("runtime/$name").use { src -> temp.outputStream().use { output -> src.copyTo(output); output.fd.sync() } }
                    require(temp.length()==spec.getLong("bytes") && sha256(temp)==expected) { "Повреждён runtime asset: $name" }
                    check(temp.renameTo(dest)) { "Не удалось активировать runtime asset" }
                } finally { temp.delete() }
            }
            dest
        }
    }
    fun mauiCommonReady(): Boolean {
        if (!BuildConfig.REMOTE_RESEARCH_MODELS) return true
        // Use the same canonical directory used by installMauiCommon().  On
        // Android the app-private files root can be exposed through an alias
        // (/data/user/0 vs /data/data); mixing lexical and canonical paths
        // made a successfully activated common package appear invalid after
        // installation on a clean device.
        val dir=File(context.filesDir,"maui-runtime").canonicalFile
        return MauiCommonSpecs.files.values.all { spec ->
            val file=File(dir,spec.name)
            try { PackChecks.plain(file); file.isFile && file.length()==spec.bytes && sha256(file)==spec.sha256 }
            catch(_: IllegalArgumentException) { false }
        }
    }
    fun mauiCommonFile(name: String): File {
        require(name in MauiCommonSpecs.files)
        check(mauiCommonReady()) { "Maui common package is not installed" }
        return File(context.filesDir,"maui-runtime/$name").canonicalFile
    }
    fun installMauiCommon(archive: File, canceled: () -> Boolean = { false }) {
        val target=File(context.filesDir,"maui-runtime").canonicalFile
        val staging=File(context.filesDir,"maui-common-stage-${AtomicLong().incrementAndGet()}").canonicalFile
        val profile=Profile("maui-common-runtime","und","Maui common","Runtime","maui-common",
            MauiCommonSpecs.files.values.toList(), compatibility=Compatibility.VERIFIED, backend=Backend.SIRI_RESEARCH)
        val createdTemps=mutableListOf<File>()
        try {
            SafeVoiceZip.extract(archive,profile,staging,canceled)
            target.mkdirs(); PackChecks.plain(target)
            val temps=MauiCommonSpecs.files.values.map { spec ->
                check(!canceled()) { "Отменено" }
                val source=File(staging,spec.name); check(source.isFile && source.length()==spec.bytes && sha256(source)==spec.sha256)
                val temp=File(target,".${spec.name}.tmp"); if (temp.exists()) temp.delete(); PackChecks.plain(temp); createdTemps += temp
                source.inputStream().use { input -> temp.outputStream().use { output -> input.copyTo(output); output.fd.sync() } }
                spec to temp
            }
            val backups=mutableListOf<Pair<File,File>>()
            try {
                temps.forEach { (spec,temp) ->
                    val dest=File(target,spec.name); val backup=File(target,".${spec.name}.old"); backup.delete()
                    if (dest.exists()) check(dest.renameTo(backup)) { "Не удалось подготовить замену Maui common resource" }
                    backups += dest to backup
                    check(temp.renameTo(dest)) { "Не удалось активировать Maui common resource" }
                }
            } catch (error: Throwable) {
                backups.forEach { (dest,backup) -> dest.delete(); if (backup.exists()) backup.renameTo(dest) }
                temps.forEach { (_,temp) -> temp.delete() }
                throw error
            } finally { backups.forEach { (_,backup) -> backup.delete() } }
            check(mauiCommonReady()) { "Maui common package verification failed" }
        } finally { createdTemps.forEach { it.delete() }; staging.deleteRecursively() }
    }
    // Debug-only K1 fixture; absent in the normal/release APK. Not a downloader substitute.
    fun seedK1(): Boolean {
        if (!BuildConfig.DEBUG) return false
        // A guarded host diagnostic may stage the same pinned files directly in
        // debug app-private storage. Still validate every byte; no hidden engine.
        if (Profiles.all.all(::installed)) { Profiles.all.forEach(::validate); return true }
        val names = context.assets.list("k1-data") ?: return false
        if (names.isEmpty()) return false
        Profiles.all.forEach { profile ->
            folder(profile).mkdirs()
            profile.files.forEach { spec ->
                require(names.contains(spec.name))
                val dest = File(folder(profile), spec.name)
                if (!dest.isFile) context.assets.open("k1-data/${spec.name}").use { src -> dest.outputStream().use(src::copyTo) }
            }
            validate(profile)
        }
        return true
    }
    companion object {
        fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { src -> val buf=ByteArray(65536); while(true) { val n=src.read(buf); if(n<0) break; digest.update(buf,0,n) } }
            return digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
        }
    }
}
