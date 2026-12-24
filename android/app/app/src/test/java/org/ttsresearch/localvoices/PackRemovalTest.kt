package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.Properties

class PackRemovalTest {
    private val ru=Profiles.all.first { it.locale=="ru-RU" }
    private val en=Profiles.all.first { it.locale=="en-US" }
    private fun <T> temporary(action: (File)->T): T {
        val root=Files.createTempDirectory("local-removal-test-").toFile().canonicalFile
        try { return action(root) } finally { root.deleteRecursively() }
    }
    private fun seed(folder: File,value: String="data") { folder.mkdirs();File(folder,"data").writeText(value) }
    private fun journal(op: File,p: Profile,state: String,had: Boolean=true) {
        val props=Properties().apply { setProperty("profile",p.id);setProperty("hadActive",had.toString());setProperty("state",state) }
        File(op,"journal").outputStream().use { props.store(it,"") }
    }
    @Test fun removalPreservesOtherLocaleAndClearsPrevious(): Unit = temporary { root ->
        val store=FilePackStore(root);seed(store.folder(ru));seed(store.folder(en),"English")
        seed(File(root,".previous-${ru.id}"),"previous");seed(File(root,".previous-${en.id}"),"English previous")
        store.remove(ru)
        assertFalse(store.folder(ru).exists());assertFalse(File(root,".previous-${ru.id}").exists())
        assertEquals("English",File(store.folder(en),"data").readText());assertTrue(File(root,".previous-${en.id}").exists())
        assertEquals(0,File(root,".transactions").list()!!.size)
    }
    @Test fun precommitExceptionRestoresWorkingVoice(): Unit = temporary { root ->
        val store=FilePackStore(root);seed(store.folder(ru));seed(File(root,".previous-${ru.id}"),"previous")
        try { store.remove(ru) { error("injected interruption") };fail("Expected failure") } catch(_: IllegalStateException) {}
        assertEquals("data",File(store.folder(ru),"data").readText());assertTrue(File(root,".previous-${ru.id}").exists())
        assertEquals(0,File(root,".transactions").list()!!.size)
    }
    @Test fun preparedRemovalRecoversOldFolder(): Unit = temporary { root ->
        val store=FilePackStore(root);val op=store.newOperation();seed(File(op,"old"));journal(op,ru,"REMOVE_PREPARED")
        store.recover();assertEquals("data",File(store.folder(ru),"data").readText());assertFalse(op.exists())
    }
    @Test fun committedRemovalCompletesOnRecovery(): Unit = temporary { root ->
        val store=FilePackStore(root);val op=store.newOperation();seed(File(op,"old"));seed(File(root,".previous-${ru.id}"))
        seed(store.folder(en),"English");journal(op,ru,"REMOVE_COMMITTED")
        store.recover();assertFalse(store.folder(ru).exists());assertFalse(File(root,".previous-${ru.id}").exists());assertFalse(op.exists())
        assertEquals("English",File(store.folder(en),"data").readText())
    }
    @Test fun missingActiveRemovalIsIdempotent(): Unit = temporary { root ->
        val store=FilePackStore(root);seed(store.folder(en));store.remove(ru);store.remove(ru)
        assertTrue(store.folder(en).exists());assertEquals(0,File(root,".transactions").list()!!.size)
    }
    @Test fun ambiguousCommittedRecoveryKeepsEvidenceAndData(): Unit = temporary { root ->
        val store=FilePackStore(root);val op=store.newOperation();seed(File(op,"old"),"old");seed(store.folder(ru),"unexpected")
        journal(op,ru,"REMOVE_COMMITTED")
        try { store.recover();fail("Expected ambiguity refusal") } catch(_: IllegalArgumentException) {}
        assertEquals("unexpected",File(store.folder(ru),"data").readText());assertTrue(op.exists())
    }
    @Test fun preparedRemovalBeforeRenameLeavesActiveIntact(): Unit = temporary { root ->
        val store=FilePackStore(root);val op=store.newOperation();seed(store.folder(ru));journal(op,ru,"REMOVE_PREPARED")
        store.recover();assertEquals("data",File(store.folder(ru),"data").readText());assertFalse(op.exists())
    }
    @Test fun preparedSiriRemovalPreservesSourceOtherVoiceAndCanBePreparedAgain(): Unit = temporary { root ->
        val source=File(root,"apk-assets/model.bin").apply { parentFile.mkdirs();writeBytes(byteArrayOf(1,2,3,4)) }
        val p=ru.copy(id="siri-removal-test",backend=Backend.SIRI_RESEARCH,
            files=listOf(DataFile(source.name,source.length(),PackChecks.sha256(source))))
        val store=FilePackStore(File(root,"voices"),listOf(p,en))
        val op=store.newOperation();File(op,"stage").mkdir()
        source.copyTo(File(op,"stage/${source.name}"));store.activate(p,op)
        assertTrue(store.installed(p))
        seed(File(store.root,".previous-${p.id}"),"previous")
        seed(store.folder(en),"English voice")
        store.remove(p)
        assertFalse(store.installed(p));assertFalse(store.folder(p).exists())
        assertFalse(File(store.root,".previous-${p.id}").exists())
        assertArrayEquals(byteArrayOf(1,2,3,4),source.readBytes())
        assertEquals("English voice",File(store.folder(en),"data").readText())
        val again=store.newOperation();File(again,"stage").mkdir()
        source.copyTo(File(again,"stage/${source.name}"));store.activate(p,again)
        assertTrue(store.installed(p));PackChecks.validate(p,store.folder(p))
    }
    @Test fun readerProtectionAtCommitRestoresPreparedSiri(): Unit = temporary { root ->
        val p=ru.copy(id="siri-removal-test",backend=Backend.SIRI_RESEARCH)
        val store=FilePackStore(root,listOf(p,en))
        seed(store.folder(p));seed(File(root,".previous-${p.id}"),"previous")
        try {
            store.remove(p) {
                check(VoiceRemovalPolicy.decide(p.id,true,emptySet(),setOf(p.id),emptySet()).allowed)
            }
            fail("Expected reader protection")
        } catch(_:IllegalStateException) { }
        assertEquals("data",File(store.folder(p),"data").readText())
        assertEquals("previous",File(root,".previous-${p.id}/data").readText())
        assertEquals(0,File(root,".transactions").list()!!.size)
    }
}
