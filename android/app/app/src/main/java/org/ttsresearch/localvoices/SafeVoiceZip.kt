package org.ttsresearch.localvoices

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.CodingErrorAction
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.ZipFile

/** Validate ALL central/local names and Unix modes; extract ONLY pinned DAT/HDR.
 * Does not execute archive content or follow symlinks. ZIP64/multidisk/encryption
 * are unsupported and refused, rather than accepted by a permissive ZIP helper.
 */
object SafeVoiceZip {
    data class Entry(val name: String,val size: Long,val compressed: Long,val crc: Long,val method: Int,val flags: Int,val local: Long,val unixMode: Int)
    private fun u16(b: ByteBuffer)=b.short.toInt() and 65535
    private fun u32(b: ByteBuffer)=b.int.toLong() and 0xffffffffL
    private fun decode(bytes: ByteArray): String = Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
    private fun nameSafe(name: String) {
        require(name.isNotEmpty() && name.length<=1024 && !name.startsWith('/') && !name.contains('\\') && !name.contains(':') && name.none { it.code<32 }) { "Небезопасное имя ZIP" }
        val parts=name.removeSuffix("/").split('/')
        require(parts.none { it.isEmpty() || it=="." || it==".." }) { "ZIP path traversal" }
    }
    fun inspect(file: File, maxExpanded: Long): List<Entry> {
        // Keep archive validation bounded while accepting current pinned
        // Enhanced packages such as Neel (~271 MiB). Entry count, expanded
        // size, names, CRC and SHA checks remain unchanged below.
        PackChecks.plain(file);require(file.length() in 22..(512L*1024*1024))
        RandomAccessFile(file,"r").use { f ->
            val tail=ByteArray(minOf(f.length(),65557).toInt());f.seek(f.length()-tail.size);f.readFully(tail)
            var end=-1
            for(i in tail.size-22 downTo 0) {
                if(tail[i]==0x50.toByte() && tail[i+1]==0x4b.toByte() && tail[i+2]==5.toByte() && tail[i+3]==6.toByte()) {
                    val b=ByteBuffer.wrap(tail,i+20,2).order(ByteOrder.LITTLE_ENDIAN)
                    if(i+22+u16(b)==tail.size) { end=i;break }
                }
            }
            require(end>=0) { "ZIP EOCD отсутствует" }
            val endOffset=f.length()-tail.size+end
            val e=ByteBuffer.wrap(tail,end+4,18).order(ByteOrder.LITTLE_ENDIAN)
            require(u16(e)==0 && u16(e)==0) { "Multidisk ZIP" }
            val onDisk=u16(e);val count=u16(e);val centralSize=u32(e);val centralOffset=u32(e);u16(e)
            require(count in 1..128 && onDisk==count && centralSize in 46..(256*1024) && centralOffset+centralSize==endOffset) { "ZIP64/invalid central directory" }
            f.seek(centralOffset);val entries=ArrayList<Entry>();val names=HashSet<String>();var expanded=0L
            repeat(count) {
                val fixed=ByteArray(46);f.readFully(fixed);val b=ByteBuffer.wrap(fixed).order(ByteOrder.LITTLE_ENDIAN)
                require(u32(b)==0x02014b50L)
                val creator=u16(b) ushr 8;val version=u16(b);val flags=u16(b);val method=u16(b);u16(b);u16(b)
                val crc=u32(b);val compressed=u32(b);val size=u32(b)
                val nameLen=u16(b);val extraLen=u16(b);val commentLen=u16(b);val disk=u16(b);u16(b)
                val attrs=u32(b);val local=u32(b)
                require(version<=20 && flags and 0x0001==0 && flags and 0x2040==0 && method in listOf(0,8) && disk==0)
                require(nameLen in 1..1024 && extraLen<=4096 && commentLen<=4096 && compressed<0xffffffffL && size<0xffffffffL && local<centralOffset)
                val nameBytes=ByteArray(nameLen);f.readFully(nameBytes);val name=decode(nameBytes);nameSafe(name)
                require(names.add(name.removeSuffix("/").lowercase(Locale.ROOT))) { "Дубли ZIP" }
                val mode=if(creator==3) (attrs ushr 16).toInt() and 0xf000 else 0
                require(mode in listOf(0,0x4000,0x8000)) { "Symlink/special ZIP file" }
                require(mode!=0x4000 || name.endsWith('/'))
                require(!name.endsWith('/') || size==0L)
                expanded=Math.addExact(expanded,size);require(expanded<=maxExpanded && size<=maxExpanded) { "ZIP bomb/expanded limit" }
                f.seek(f.filePointer+extraLen+commentLen);require(f.filePointer<=endOffset)
                entries+=Entry(name,size,compressed,crc,method,flags,local,mode)
            }
            require(f.filePointer==endOffset)
            entries.forEach { row ->
                f.seek(row.local);val fixed=ByteArray(30);f.readFully(fixed);val b=ByteBuffer.wrap(fixed).order(ByteOrder.LITTLE_ENDIAN)
                require(u32(b)==0x04034b50L);u16(b)
                require(u16(b)==row.flags && u16(b)==row.method);u16(b);u16(b)
                val crc=u32(b);val comp=u32(b);val size=u32(b);val nameLen=u16(b);val extraLen=u16(b)
                require(nameLen in 1..1024 && extraLen<=4096)
                val nameBytes=ByteArray(nameLen);f.readFully(nameBytes)
                require(decode(nameBytes)==row.name) { "ZIP local/central names differ" }
                require(row.flags and 8!=0 || (crc==row.crc && comp==row.compressed && size==row.size))
                require(row.local+30+nameLen+extraLen+row.compressed<=centralOffset) { "ZIP entry bounds" }
            }
            return entries
        }
    }
    fun extract(archive: File, profile: Profile, staging: File, canceled: ()->Boolean = { false }) {
        val entries=inspect(archive,profile.files.sumOf { it.bytes }+1024*1024)
        require(!staging.exists());PackChecks.plain(staging);check(staging.mkdirs())
        try {
            ZipFile(archive).use { zip ->
                profile.files.forEach { spec ->
                    check(!canceled()) { "Отменено" }
                    val path="AssetData/Contents/${spec.name}"
                    val entry=entries.singleOrNull { it.name==path && !it.name.endsWith('/') } ?: error("Нет ожидаемых данных: ${spec.name}")
                    require(entry.size==spec.bytes)
                    val zipEntry=zip.getEntry(path);require(zipEntry.size==entry.size && zipEntry.crc==entry.crc)
                    val dest=File(staging,spec.name);var count=0L;val crc=CRC32()
                    zip.getInputStream(zipEntry).use { input -> dest.outputStream().use { out ->
                        val bytes=ByteArray(65536)
                        while(true) {
                            check(!canceled()) { "Отменено" };val n=input.read(bytes);if(n<0) break
                            count+=n;require(count<=spec.bytes);out.write(bytes,0,n);crc.update(bytes,0,n)
                        }
                        out.fd.sync()
                    } }
                    val payloadSha=PackChecks.sha256(dest,canceled)
                    require(count==spec.bytes && crc.value==entry.crc && payloadSha==spec.sha256) {
                        "ZIP payload hash/CRC mismatch: ${spec.name} count=$count/${spec.bytes} crc=${crc.value}/${entry.crc} sha=$payloadSha/${spec.sha256}"
                    }
                }
            }
            PackChecks.validate(profile,staging,canceled)
        } catch(t: Throwable) { staging.deleteRecursively();throw t }
    }
}
