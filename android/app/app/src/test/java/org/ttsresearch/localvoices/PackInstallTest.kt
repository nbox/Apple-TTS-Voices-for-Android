package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PackInstallTest {
    @Test fun catalogDataAndArchiveHashesAreComplete() {
        // Validate all recovered fixed Maui mappings even when this baseline
        // build has no research runtime and does not register them at startup.
        (Profiles.all+MauiBackend.PROFILES).distinctBy { it.id }
            .filter { it.backend.usesDatPackage }.forEach { profile ->
            profile.files.forEach { file ->
                assertTrue("${profile.id}/${file.name}: SHA-256 must have 64 hex characters",file.sha256.matches(Regex("[0-9a-f]{64}")))
            }
            val archive=Profiles.archive(profile)
            assertTrue(profile.id,archive.sha256.matches(Regex("[0-9a-f]{64}")))
            assertTrue(profile.id,archive.bytes>0 && profile.files.all { it.bytes>0 })
            assertTrue(profile.id,archive.url.startsWith("https://updates.cdn-apple.com/") && archive.url.endsWith(".zip"))
        }
        val yuri=Profiles.all.single { it.id=="yuri-high-2.0.0" }
        assertEquals("aa30c5353d92c795a8a36c803ab164497ea778d679775ae1833b9cc73b7d8c8c",yuri.files.first().sha256)
        assertTrue(Profiles.sampleText(yuri).contains("Юрий"))
        val nikos=Profiles.all.single { it.id=="nikos-high-2.0.1" }
        assertEquals("el-GR",nikos.headerLocale)
        assertEquals("Nikos",nikos.nativeName)
        assertEquals("16d6f9095daa7465fe112ca56323915ff12d85150273a6631191a3148e636c19",Profiles.archive(nikos).sha256)
    }
    private fun digest(data: ByteArray)=MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { "%02x".format(it.toInt() and 255) }
    private val hdr="<voice>Milena</voice><langietf>ru-RU</langietf><datapackagename>rur/milena/embedded-high/1-0-6</datapackagename><voiceoperatingpoint>embedded-high</voiceoperatingpoint><frequencyhz>22050</frequencyhz><audiooutputsamplebits>16</audiooutputsamplebits>".toByteArray()
    private val dat=byteArrayOf(1,2,3,4,5)
    private fun profile(data: ByteArray=dat)=Profiles.all.first().copy(files=listOf(DataFile("data.dat",data.size.toLong(),digest(data)),DataFile("voice.hdr",hdr.size.toLong(),digest(hdr))))
    private fun <T> temporary(action: (File)->T): T {
        val root=Files.createTempDirectory("local-voices-test-").toFile().canonicalFile
        try { return action(root) } finally { root.deleteRecursively() }
    }
    private fun zip(root: File,extra: String?=null): File {
        val target=File(root,"payload.zip")
        ZipOutputStream(target.outputStream()).use { output ->
            listOf("AssetData/Contents/data.dat" to dat,"AssetData/Contents/voice.hdr" to hdr).plus(if(extra==null) emptyList() else listOf(extra to byteArrayOf(7))).forEach { (name,bytes) ->
                output.putNextEntry(ZipEntry(name));output.write(bytes);output.closeEntry()
            }
        };return target
    }
    private fun rejects(action: ()->Unit) { try { action();fail("Expected rejection") } catch(_: IllegalArgumentException) {} catch(_: IllegalStateException) {} }
    private fun seed(folder: File,data: ByteArray=dat) { folder.mkdirs();File(folder,"data.dat").writeBytes(data);File(folder,"voice.hdr").writeBytes(hdr) }
    @Test fun bundledSourceAndIncompleteStageAreNotInstalledUntilCommit(): Unit = temporary { root ->
        val p=profile().copy(backend=Backend.SIRI_RESEARCH,files=listOf(DataFile("model.bin",dat.size.toLong(),digest(dat))))
        val bundled=File(root,"apk-assets").apply { mkdirs() };File(bundled,"model.bin").writeBytes(dat)
        val store=FilePackStore(File(root,"voices"),listOf(p))
        assertFalse(store.installed(p))
        val operation=store.newOperation();val stage=File(operation,"stage").apply { mkdirs() }
        File(stage,"model.bin").writeBytes(dat)
        assertFalse(store.installed(p))
        store.activate(p,operation)
        assertTrue(store.installed(p));PackChecks.validate(p,store.folder(p))
        File(store.folder(p),"model.bin").writeBytes(dat.copyOf(dat.size-1))
        assertFalse(store.installed(p))
    }
    @Test fun validDescriptorZipExtractsOnlyPinnedFiles() = temporary { root ->
        val stage=File(root,"stage");SafeVoiceZip.extract(zip(root,"Info.plist"),profile(),stage)
        assertEquals(setOf("data.dat","voice.hdr"),stage.list()!!.toSet());PackChecks.validate(profile(),stage)
    }
    @Test fun traversalRefusedEvenForUnextractedEntry() = temporary { root -> rejects { SafeVoiceZip.inspect(zip(root,"../escape"),10000) } }
    @Test fun absolutePathRefused() = temporary { root -> rejects { SafeVoiceZip.inspect(zip(root,"/escape"),10000) } }
    @Test fun backslashRefused() = temporary { root -> rejects { SafeVoiceZip.inspect(zip(root,"foo\\escape"),10000) } }
    @Test fun caseFoldDuplicatesRefused() = temporary { root -> rejects { SafeVoiceZip.inspect(zip(root,"assetdata/contents/DATA.DAT"),10000) } }
    @Test fun expandedLimitRefused() = temporary { root -> rejects { SafeVoiceZip.inspect(zip(root),1) } }
    @Test fun shaMismatchDoesNotLeaveStage() = temporary { root ->
        val stage=File(root,"stage");val p=profile().let { it.copy(files=it.files.map { f -> f.copy(sha256="0".repeat(64)) }) }
        rejects { SafeVoiceZip.extract(zip(root),p,stage) };assertFalse(stage.exists())
    }
    @Test fun cancelDoesNotLeaveStage() = temporary { root ->
        val stage=File(root,"stage");rejects { SafeVoiceZip.extract(zip(root),profile(),stage) { true } };assertFalse(stage.exists())
    }
    @Test fun symlinkEntryRefused() = temporary { root ->
        val target=zip(root);val bytes=target.readBytes();val at=central(bytes)
        bytes[at+5]=3;bytes[at+40]=0;bytes[at+41]=0xa0.toByte();target.writeBytes(bytes)
        rejects { SafeVoiceZip.inspect(target,10000) }
    }
    private fun central(bytes: ByteArray): Int = (0 until bytes.size-4).first { bytes[it]==0x50.toByte() && bytes[it+1]==0x4b.toByte() && bytes[it+2]==1.toByte() && bytes[it+3]==2.toByte() }
    @Test fun encryptedCentralRefused() = temporary { root ->
        val target=zip(root);val bytes=target.readBytes();bytes[central(bytes)+8]=(bytes[central(bytes)+8].toInt() or 1).toByte();target.writeBytes(bytes)
        rejects { SafeVoiceZip.inspect(target,10000) }
    }
    @Test fun localCentralMismatchRefused() = temporary { root ->
        val target=zip(root);val bytes=target.readBytes();bytes[30]='B'.code.toByte();target.writeBytes(bytes)
        rejects { SafeVoiceZip.inspect(target,10000) }
    }
    @Test fun zip64Refused() = temporary { root ->
        val target=zip(root);val bytes=target.readBytes();bytes[central(bytes)+6]=45;target.writeBytes(bytes)
        rejects { SafeVoiceZip.inspect(target,10000) }
    }
    @Test fun truncatedEocdRefused() = temporary { root ->
        val target=zip(root);target.writeBytes(target.readBytes().dropLast(5).toByteArray());rejects { SafeVoiceZip.inspect(target,10000) }
    }
    @Test fun forgedHdrRejected() { rejects { PackChecks.validateHeader(profile(),String(hdr).replace("22050","16000")) };rejects { PackChecks.validateHeader(profile(),"<!DOCTYPE x>"+String(hdr)) } }
    @Test fun exactOperatingPointIsValidatedForEveryPreparedDatMapping() {
        val profiles=(Profiles.all+MauiBackend.PROFILES).distinctBy { it.id }
            .filter { it.backend.usesDatPackage }
        val expectedPoints=setOf("embedded-high","embedded-compact","embedded-pro","embedded-premium")
        assertEquals(expectedPoints,profiles.map { it.operatingPoint }.toSet())
        for (p in profiles) {
            val expected=p.operatingPoint
            val hdrText="<voice>${p.nativeName}</voice><langietf>${p.headerLocale}</langietf>"+
                "<datapackagename>${p.packageKey}</datapackagename><voiceoperatingpoint>$expected</voiceoperatingpoint>"+
                "<frequencyhz>22050</frequencyhz><audiooutputsamplebits>16</audiooutputsamplebits>"
            PackChecks.validateHeader(p,hdrText)
            val other=expectedPoints.first { it!=expected }
            rejects { PackChecks.validateHeader(p,hdrText.replace("<voiceoperatingpoint>$expected</voiceoperatingpoint>",
                "<voiceoperatingpoint>$other</voiceoperatingpoint>")) }
        }
        val p=profile().copy(operatingPoint="unknown-value")
        rejects { PackChecks.validateHeader(p,String(hdr).replace("<voiceoperatingpoint>embedded-high","<voiceoperatingpoint>unknown-value")) }
    }
    @Test fun worldPackageUsesExactHeaderLocaleWithoutChangingRoutingLocale() {
        val p=profile().copy(locale="ar-001",headerLocale="ar-WW",nativeName="Laila",packageKey="arw/laila/embedded-high/2-0-1")
        val world=String(hdr).replace("ru-RU","ar-WW").replace("Milena","Laila").replace("rur/milena/embedded-high/1-0-6","arw/laila/embedded-high/2-0-1")
        PackChecks.validateHeader(p,world)
        rejects { PackChecks.validateHeader(p,world.replace("ar-WW","ar-001")) }
    }
    @Test fun lowSpaceDoesNotTouchWorkingData() = temporary { root ->
        val active=File(root,"active");seed(active);rejects { PackChecks.requireSpace(10,100) };assertArrayEquals(dat,File(active,"data.dat").readBytes())
    }
    @Test fun committedReplacementKeepsPrevious() = temporary { root ->
        val old=byteArrayOf(9,8,7);val p=profile();val store=FilePackStore(root,listOf(p));seed(store.folder(p),old)
        val op=store.newOperation();seed(File(op,"stage"));store.activate(p,op)
        assertArrayEquals(dat,File(store.folder(p),"data.dat").readBytes())
        assertArrayEquals(old,File(root,".previous-${p.id}/data.dat").readBytes());assertFalse(op.exists())
    }
    @Test fun precommitFailureRestoresOld() = temporary { root ->
        val old=byteArrayOf(9,8,7);val p=profile();val store=FilePackStore(root,listOf(p));seed(store.folder(p),old)
        val op=store.newOperation();seed(File(op,"stage"));rejects { store.activate(p,op) { error("Injected interruption") } }
        assertArrayEquals(old,File(store.folder(p),"data.dat").readBytes());assertFalse(op.exists())
    }
    @Test fun firstInstallFailureLeavesNoActive() = temporary { root ->
        val p=profile();val store=FilePackStore(root,listOf(p));val op=store.newOperation();seed(File(op,"stage"))
        rejects { store.activate(p,op) { error("Injected interruption") } };assertFalse(store.folder(p).exists())
    }
    @Test fun preparedJournalRecoversAfterBothRenames() = temporary { root ->
        val p=profile();val store=FilePackStore(root,listOf(p));val op=store.newOperation();seed(File(op,"old"),byteArrayOf(9));seed(store.folder(p))
        Properties().apply { setProperty("profile",p.id);setProperty("hadActive","true");setProperty("state","PREPARED") }.let { props -> File(op,"journal").outputStream().use { props.store(it,"") } }
        store.recover();assertArrayEquals(byteArrayOf(9),File(store.folder(p),"data.dat").readBytes());assertFalse(op.exists())
    }
    @Test fun committedJournalRecoversKeepingNew() = temporary { root ->
        val p=profile();val store=FilePackStore(root,listOf(p));val op=store.newOperation();seed(File(op,"old"),byteArrayOf(9));seed(store.folder(p))
        Properties().apply { setProperty("profile",p.id);setProperty("hadActive","true");setProperty("state","COMMITTED") }.let { props -> File(op,"journal").outputStream().use { props.store(it,"") } }
        store.recover();assertArrayEquals(dat,File(store.folder(p),"data.dat").readBytes());assertFalse(op.exists())
    }
    @Test fun redirectPolicyRejectsOtherHostsAndHttp() {
        AppleArchiveDownload.checkedUri(Profiles.archive(Profiles.all.first()).url)
        rejects { AppleArchiveDownload.checkedUri("http://updates.cdn-apple.com/2025/mobileassets/x.zip") }
        rejects { AppleArchiveDownload.checkedUri("https://evil.example/2025/mobileassets/x.zip") }
        rejects { AppleArchiveDownload.checkedUri("https://updates.cdn-apple.com:8080/2025/mobileassets/x.zip") }
    }
}
