package org.ttsresearch.localvoices

import java.io.File
import java.nio.file.Files
import org.junit.Assert.*
import org.junit.Test

class PreviewAudioFilesTest {
    @Test fun audioErrorsDescribeTheOperationWithoutTechnicalDetails() {
        assertEquals("Ошибка прослушивания. Не удалось подготовить аудиофайл. Проверьте свободное место и попробуйте ещё раз.",
            VoicePreview.failureMessage(false,VoicePreview.Failure.AUDIO_FILE))
        assertEquals("Ошибка экспорта. Не удалось передать WAV другому приложению. Выберите другой способ отправки и повторите экспорт.",
            VoicePreview.failureMessage(true,VoicePreview.Failure.SHARE))
        for(failure in VoicePreview.Failure.entries) {
            val message=VoicePreview.failureMessage(false,failure)
            assertTrue(message.startsWith("Ошибка прослушивания."))
            assertFalse(message.contains("Exception"))
            assertFalse(message.contains("/data/"))
            assertFalse(message.contains("org.ttsresearch"))
        }
        assertTrue(VoicePreview.failureMessage(false,VoicePreview.Failure.INVALID_TEXT).contains("Измените текст"))
        assertTrue(VoicePreview.failureMessage(false,VoicePreview.Failure.SYNTHESIS).contains("выбранным голосом"))
        assertEquals("Ошибка прослушивания. Не удалось воспроизвести аудио. Попробуйте ещё раз.",
            VoicePreview.failureMessage(false,VoicePreview.Failure.PLAYBACK))
    }

    @Test fun activePreviewSurvivesUnrelatedCacheRemoval() {
        val root=Files.createTempDirectory("preview-private").toFile().canonicalFile
        try {
            val files=File(root,"files").apply { mkdir() }
            val cache=File(root,"cache").apply { mkdir() }
            val directory=VoicePreview.audioDirectory(files,false,1000)
            val wav=File(directory,"milena-compact-1.0.5-1000.wav").apply { writeBytes(byteArrayOf(1,2)) }
            cache.deleteRecursively()
            assertEquals(File(files,"voice-preview"),directory)
            assertArrayEquals(byteArrayOf(1,2),wav.readBytes())
        } finally { root.deleteRecursively() }
    }

    @Test fun nextPreviewRemovesOnlyItsAbandonedWav() {
        val root=Files.createTempDirectory("preview-cleanup").toFile().canonicalFile
        try {
            val directory=VoicePreview.audioDirectory(root,false,1000)
            val stale=File(directory,"milena-compact-1.0.5-1000.wav").apply { writeBytes(byteArrayOf(1,2)) }
            val unrelated=File(directory,"note.txt").apply { writeText("keep") }
            VoicePreview.audioDirectory(root,false,2000)
            assertFalse(stale.exists())
            assertEquals("keep",unrelated.readText())
        } finally { root.deleteRecursively() }
    }

    @Test fun exportUsesPrivateFilesAndRetainsRecentSharedWav() {
        val root=Files.createTempDirectory("export-private").toFile().canonicalFile
        try {
            val now=200_000_000L
            val directory=VoicePreview.audioDirectory(root,true,now)
            val old=File(directory,"milena-high-1.0.6-1000.wav").apply { writeBytes(byteArrayOf(1,2));setLastModified(1000) }
            val recent=File(directory,"samantha-high-2.0.0-199999999.wav").apply { writeBytes(byteArrayOf(3,4));setLastModified(now-1) }
            assertEquals(File(root,"audio-share"),VoicePreview.audioDirectory(root,true,now))
            assertFalse(old.exists())
            assertArrayEquals(byteArrayOf(3,4),recent.readBytes())
        } finally { root.deleteRecursively() }
    }
}
