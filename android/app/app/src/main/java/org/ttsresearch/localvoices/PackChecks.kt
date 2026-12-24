package org.ttsresearch.localvoices

import java.io.File
import java.nio.file.Files
import java.security.MessageDigest

/** Pure file validation; no Android/network/native code. All expected bytes are pinned. */
object PackChecks {
    fun plain(file: File) {
        require(file.absoluteFile==file.canonicalFile && !Files.isSymbolicLink(file.toPath())) { "Небезопасный путь: ${file.name}" }
    }
    fun sha256(file: File, canceled: ()->Boolean = { false }): String {
        val digest=MessageDigest.getInstance("SHA-256")
        file.inputStream().use { src ->
            val buffer=ByteArray(65536)
            while(true) {
                check(!canceled()) { "Отменено" }
                val n=src.read(buffer); if(n<0) break; digest.update(buffer,0,n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
    }
    fun validate(profile: Profile, directory: File, canceled: ()->Boolean = { false }) {
        plain(directory); require(directory.isDirectory)
        profile.files.forEach { spec ->
            require(spec.name.matches(Regex("[a-zA-Z0-9_.+-]+")) && spec.bytes>0 && spec.sha256.matches(Regex("[0-9a-f]{64}")))
            val file=File(directory,spec.name);plain(file)
            require(file.isFile && file.length()==spec.bytes && sha256(file,canceled)==spec.sha256) { "Повреждены данные ${profile.name}: ${spec.name}" }
        }
        // Private bundled Eloquence libraries are pinned individually and live
        // in PackageManager's read-only nativeLibraryDir, not a DAT/HDR pack.
        if(profile.backend==Backend.ELOQUENCE_RESEARCH || profile.backend==Backend.SIRI_RESEARCH) return
        val hdr=File(directory,profile.files.single { it.name.endsWith(".hdr") }.name)
        require(hdr.length()<=65536)
        validateHeader(profile,hdr.readText(Charsets.UTF_8))
    }
    fun validateHeader(profile: Profile, text: String) {
        require(text.length<=65536 && !text.contains("<!DOCTYPE",true) && !text.contains("<!ENTITY",true)) { "Небезопасный HDR" }
        // Not a general XML parser: reject declarations, require unique exact
        // pinned fields. The complete HDR digest was checked before this step.
        fun field(name: String): String {
            val matches=Regex("<$name>\\s*([^<]*?)\\s*</$name>").findAll(text).toList()
            require(matches.size==1) { "Некорректный HDR: $name" };return matches.single().groupValues[1]
        }
        require(field("voice")==profile.nativeName) { "HDR voice не совпадает: ${field("voice")}" }
        require(field("langietf")==profile.headerLocale) { "HDR langietf не совпадает: ${field("langietf")} != ${profile.headerLocale}" }
        require(field("datapackagename")==profile.packageKey) { "HDR datapackagename не совпадает: ${field("datapackagename")}" }
        val expectedPoint=profile.operatingPoint
        require(expectedPoint in listOf("embedded-high","embedded-compact","embedded-pro","embedded-premium")) { "Неизвестный native operating point" }
        require(field("voiceoperatingpoint")==expectedPoint) { "HDR operating point не совпадает: ${field("voiceoperatingpoint")}" }
        require(field("frequencyhz")=="22050") { "HDR частота не 22050 Гц: ${field("frequencyhz")}" }
        require(field("audiooutputsamplebits")=="16") { "HDR разрядность не 16 бит: ${field("audiooutputsamplebits")}" }
    }
    fun requiredFreeBytes(profile: Profile, archive: ArchiveSpec): Long =
        Math.addExact(Math.addExact(archive.bytes,profile.files.sumOf { it.bytes }),64L*1024*1024)
    fun requireSpace(free: Long, required: Long) {
        require(free>=required) { "Недостаточно места: требуется ещё ${((required-free)+1048575)/1048576} МБ. Рабочий голос сохранён." }
    }
}
