package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test
import java.io.*
import java.net.URL
import java.nio.file.Files
import java.security.MessageDigest
import java.security.cert.Certificate
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLHandshakeException

/** Fake transport tests are NOT TLS/CDN integration proof. Real Android
 * HTTPS reports and installed-file hashes are recorded separately. */
class ArchiveTransportTest {
    @Test fun githubReleaseUrlAcceptsLeadingUriSlashAndRejectsTraversal() {
        assertEquals("https://github.com/owner/repo/releases/download/v1/model.zip",
            AppleArchiveDownload.checkedRemoteUri("https://github.com/owner/repo/releases/download/v1/model.zip").toString())
        assertEquals("https://objects.githubusercontent.com/release-assets/a/model.zip?x=1",
            AppleArchiveDownload.checkedRemoteUri("https://objects.githubusercontent.com/release-assets/a/model.zip?x=1").toString())
        try {
            AppleArchiveDownload.checkedRemoteUri("https://github.com/owner/repo/releases/download/v1/../model.zip")
            fail("Traversal URL must be rejected")
        } catch(_: IllegalArgumentException) { }
    }
    @Test fun readableFailuresDistinguishSafetyNetworkAndNativeBlocker() {
        assertTrue(DownloadMessages.failure(java.net.UnknownHostException("private DNS detail"),true).contains("часть сохранена"))
        assertFalse(DownloadMessages.failure(java.net.UnknownHostException("private DNS detail"),true).contains("private DNS detail"))
        assertTrue(DownloadMessages.failure(SSLHandshakeException("TLS"),false).contains("безопасное соединение"))
        assertTrue(DownloadMessages.failure(IllegalArgumentException("Archive SHA-256 mismatch"),false).contains("целостности"))
        assertTrue(DownloadMessages.failure(IllegalStateException("Текущий backend не загрузил profile"),false).contains("не заменён"))
    }
    @Test fun nativeLoadRefusalDoesNotOfferAnotherDownloadOrBlockOtherVoices() {
        val refused=Profiles.all.single { it.id=="sara-high-3.0.0" }.copy(compatibility=Compatibility.NOT_TESTED)
        val working=Profiles.all.single { it.id=="samantha-high-2.0.0" }
        val error=IllegalStateException("Текущий backend не загрузил ${refused.id}; голос не активирован, подмены нет")
        assertTrue(DownloadMessages.nativeLoadRefused(error))
        assertTrue(DownloadMessages.failure(error,false).contains("Повторное скачивание"))
        val failed=DownloadState(refused.id,"Ошибка",nativeRefusals=setOf(refused.id))
        assertTrue(failed.blocks(refused));assertFalse(failed.blocks(working))
        val next=DownloadState(working.id,"Загрузка",busy=true).keepingRefusals(failed)
        assertTrue(next.blocks(refused));assertFalse(next.blocks(working))
        assertTrue(DownloadMessages.unavailableVoiceLabel(refused).contains("Sara Enhanced"))
        assertFalse(DownloadMessages.nativeLoadRefused(IOException(error.message)))
        assertFalse(DownloadMessages.nativeLoadRefused(IllegalStateException("Native staged initialize failed; no fallback")))
        assertTrue(DownloadMessages.failure(IOException("network"),true).contains("повторите загрузку"))
        assertTrue(DownloadState().blocks(refused.copy(compatibility=Compatibility.BLOCKED)))
    }
    private val payload=byteArrayOf(1,2,3,4,5)
    private val hash=MessageDigest.getInstance("SHA-256").digest(payload).joinToString("") { "%02x".format(it.toInt() and 255) }
    private val spec=ArchiveSpec(Profiles.archive(Profiles.all.first()).url,5,hash)
    private open class Fake(val offset: Int,private val stream: InputStream,private val badRange: Boolean=false,private val tlsError: Boolean=false): HttpsURLConnection(URL("https://updates.cdn-apple.com/2025/mobileassets/x.zip")) {
        var disconnections=0
        override fun connect() {}
        override fun disconnect() { disconnections++ }
        override fun usingProxy()=false
        override fun getCipherSuite()="FAKE_TEST_ONLY"
        override fun getLocalCertificates(): Array<Certificate>?=null
        override fun getServerCertificates()=emptyArray<Certificate>()
        override fun getResponseCode(): Int { if(tlsError) throw SSLHandshakeException("Synthetic trust rejection");return 206 }
        override fun getContentLengthLong()=(5-offset).toLong()
        override fun getContentEncoding(): String?=null
        override fun getHeaderField(name: String): String?=if(name=="Content-Range") "bytes ${if(badRange) 9 else offset}-4/5" else null
        override fun getInputStream(): InputStream {
            assertEquals("bytes=$offset-4",getRequestProperty("Range"));return stream
        }
    }
    private fun <T> temporary(action: (File)->T): T {
        val dir=Files.createTempDirectory("archive-transport-").toFile().canonicalFile
        try { return action(File(dir,"voice.part")) } finally { dir.deleteRecursively() }
    }
    @Test fun goodRangeVerifiesFullSha() = temporary { dest ->
        val downloader=AppleArchiveDownload { Fake(0,ByteArrayInputStream(payload)) }
        assertEquals(spec.url,downloader.get(spec,dest,{ false }) {});assertArrayEquals(payload,dest.readBytes())
    }
    @Test fun githubRedirectResumesSignedReleaseAsset() = temporary { dest ->
        val entry="https://github.com/owner/repo/releases/download/v1/model.zip"
        val asset="https://release-assets.githubusercontent.com/github-production-release-asset/1/file"
        val signed="$asset?sig=test"
        dest.writeBytes(payload.take(3).toByteArray())
        val trace=mutableListOf<String>()
        val downloader=AppleArchiveDownload { uri ->
            if(uri.toString()==entry) object: Fake(3,ByteArrayInputStream(byteArrayOf())) {
                override fun getResponseCode()=302
                override fun getHeaderField(name: String): String?=if(name=="Location") signed else null
            } else {
                assertEquals(signed,uri.toString())
                Fake(3,ByteArrayInputStream(payload.copyOfRange(3,5)))
            }
        }
        assertEquals(asset,downloader.get(spec.copy(url=entry),dest,{ false },{ trace.add(it) },remote=true) {})
        assertTrue(trace.none { "sig=test" in it })
        assertArrayEquals(payload,dest.readBytes())
    }
    @Test fun delayedCancellationCannotDisconnectTheNextTransfer() = temporary { dest ->
        val first=Fake(0,ByteArrayInputStream(payload));val second=Fake(0,ByteArrayInputStream(payload))
        var connections=0;var delayed:()->Unit={}
        val downloader=AppleArchiveDownload { if(connections++==0) first else second }
        downloader.get(spec,dest,{ false },{ event ->
            if(event.startsWith("HTTPS_REQUEST")) delayed=downloader.cancellationAction()
        }) {}
        assertEquals(1,first.disconnections)
        val idleCancellation=downloader.cancellationAction()
        downloader.get(spec,File(dest.parentFile,"next.part"),{ false },{ event ->
            if(event.startsWith("HTTPS_REQUEST")) {
                delayed();idleCancellation()
                assertEquals(2,first.disconnections);assertEquals(0,second.disconnections)
            }
        }) {}
        assertEquals(1,second.disconnections)
    }
    @Test fun existingAndroidPartialResumesExactRange() = temporary { dest ->
        dest.writeBytes(payload.copyOfRange(0,3));val downloader=AppleArchiveDownload { Fake(3,ByteArrayInputStream(payload.copyOfRange(3,5))) }
        downloader.get(spec,dest,{ false }) {};assertEquals(hash,PackChecks.sha256(dest))
    }
    @Test fun interruptedTransportKeepsBytesAndRetries() = temporary { dest ->
        var attempt=0
        val broken=object: InputStream() { var count=0;override fun read(): Int { if(count>=3) throw IOException("Synthetic interrupted body");return payload[count++].toInt() } }
        val downloader=AppleArchiveDownload { if(attempt++==0) Fake(0,broken) else Fake(3,ByteArrayInputStream(payload.copyOfRange(3,5))) }
        downloader.get(spec,dest,{ false }) {};assertEquals(2,attempt);assertEquals(hash,PackChecks.sha256(dest))
    }
    @Test(expected=IllegalArgumentException::class) fun wrongContentRangeRejected(): Unit = temporary { dest ->
        AppleArchiveDownload { Fake(0,ByteArrayInputStream(payload),badRange=true) }.get(spec,dest,{ false }) {};Unit
    }
    @Test(expected=IllegalArgumentException::class) fun fullHashMismatchRejected(): Unit = temporary { dest ->
        AppleArchiveDownload { Fake(0,ByteArrayInputStream(byteArrayOf(9,9,9,9,9))) }.get(spec,dest,{ false }) {};Unit
    }
    @Test fun tlsRejectionIsNotRetried() = temporary { dest ->
        var attempts=0
        try { AppleArchiveDownload { attempts++;Fake(0,ByteArrayInputStream(payload),tlsError=true) }.get(spec,dest,{ false }) {};fail("TLS rejection required") }
        catch(_: SSLHandshakeException) { assertEquals(1,attempts);assertFalse(dest.exists()) }
    }
    @Test(expected=IllegalStateException::class) fun cancellationPreventsAcceptance(): Unit = temporary { dest ->
        var canceled=false
        AppleArchiveDownload { Fake(0,ByteArrayInputStream(payload)) }.get(spec,dest,{ canceled }) { canceled=true };Unit
    }
}
