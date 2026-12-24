package org.ttsresearch.localvoices

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class VoiceScreensTest {
    @Before fun useStableRussianLabelsForLegacyAssertions() {
        UiTextRuntime.selected = UiLanguage.RU
    }
    @Test fun exportCancellationIsNotLabeledAsPlayback() {
        val listening=PreviewState("milena-high-1.0.6","Подготовка прослушивания",busy=true)
        assertEquals("Остановить прослушивание",listening.stopAction)
        assertEquals("Отменить экспорт",listening.copy(exporting=true).stopAction)
        assertEquals("Отменить экспорт",listening.copy(phase="Отмена экспорта",exporting=true).stopAction)
    }
    @Test fun previewStateDistinguishesPreparationPlaybackAndPause() {
        val preparing=PreviewState("samantha-compact-1.0.2",busy=true)
        val playing=preparing.copy(playing=true)
        val paused=playing.copy(paused=true)
        assertEquals(false,preparing.playing)
        assertEquals(true,playing.playing);assertEquals(false,playing.paused)
        assertEquals(true,paused.playing);assertEquals(true,paused.paused)
    }
    @Test fun unknownLengthDoesNotShowZeroOfZero() {
        assertEquals("Ожидание данных",transferProgressLabel(0,0))
    }

    @Test fun unknownLengthReportsReceivedBytes() {
        assertEquals("Получено 1.0 МБ",transferProgressLabel(1024*1024,0))
    }

    @Test fun knownLengthReportsReceivedAndTotal() {
        assertEquals("1.0 МБ из 2.0 МБ",transferProgressLabel(1024*1024,2*1024*1024))
    }
    @Test fun activeDownloadIsCanceledByTheSameProfileButton() {
        val p=Profiles.all.first { it.compatibility==Compatibility.VERIFIED }
        val state=DownloadState(p.id,"Загрузка",busy=true)
        assertEquals("Отменить загрузку",downloadButtonLabel(p,state))
        assertEquals(true,downloadButtonEnabled(p,state,true))
        val pending=state.requestingCancellation()
        assertEquals("Отмена…",downloadButtonLabel(p,pending))
        assertEquals(false,downloadButtonEnabled(p,pending,true))
        assertEquals(pending,pending.requestingCancellation())
        assertEquals("Скачать",downloadButtonLabel(p,state.copy(profileId="another-profile")))
        assertEquals("Повторить",downloadButtonLabel(p,state.copy(phase="Ошибка: сеть",busy=false)))
        assertEquals("Недоступен",downloadButtonLabel(p,state.copy(busy=false,nativeRefusals=setOf(p.id))))
    }
    @Test fun bundledDataRequirePreparationAndDoNotClaimANetworkDownload() {
        val p=Profiles.all.first().copy(backend=Backend.SIRI_RESEARCH,compatibility=Compatibility.EXPERIMENTAL)
        if(p.backend.usesRemoteData) {
            assertEquals("Нужна загрузка",voiceDataStatus(p,false))
            assertEquals("Установлен",voiceDataStatus(p,true))
            assertEquals("Скачать",downloadButtonLabel(p,DownloadState()))
        } else if(p.backend.usesBundledData) {
            assertEquals("Нужна подготовка",voiceDataStatus(p,false))
            assertEquals("Подготовлен",voiceDataStatus(p,true))
            assertEquals("Подготовить голос",downloadButtonLabel(p,DownloadState()))
        } else {
            assertEquals("Нужна загрузка",voiceDataStatus(p,false))
            assertEquals("Установлен",voiceDataStatus(p,true))
            assertEquals("Скачать",downloadButtonLabel(p,DownloadState()))
        }
        val active=DownloadState(p.id,"Подготовка данных",busy=true)
        assertEquals(if(p.backend.usesBundledData) "Отменить подготовку" else "Отменить загрузку",downloadButtonLabel(p,active))
        assertEquals("Отмена…",downloadButtonLabel(p,active.requestingCancellation()))
        assertEquals(false,downloadButtonEnabled(p,active.requestingCancellation(),true))
        assertEquals(if(p.backend.usesBundledData) "Подготовить голос" else "Скачать",downloadButtonLabel(p,active.copy(profileId="other")))
        assertEquals(if(p.backend.usesBundledData) "Повторить подготовку" else "Повторить",downloadButtonLabel(p,active.copy(busy=false,phase="Ошибка: место")))
        assertEquals("Недоступен",downloadButtonLabel(p,active.copy(busy=false,nativeRefusals=setOf(p.id))))
        val dat=p.copy(backend=Backend.VOCALIZER)
        assertEquals("Нужна загрузка",voiceDataStatus(dat,false))
        assertEquals("Установлен",voiceDataStatus(dat,true))
    }
    @Test fun cancellationSurvivesProgressButDoesNotLeakToTerminalOrNextOperation() {
        val active=DownloadState("natural","Подготовка",7,10,true,setOf("refused"))
        val pending=active.requestingCancellation()
        assertEquals(active.profileId,pending.profileId)
        assertEquals(active.received,pending.received);assertEquals(active.total,pending.total)
        val late=DownloadState("natural","Проверка и установка",10,10,true).keepingRefusals(pending)
        assertEquals(true,late.busy);assertEquals(true,late.cancelRequested);assertEquals("Отмена…",late.phase)
        val terminal=DownloadState("natural","Отменено; рабочий голос сохранён").keepingRefusals(late)
        assertEquals(false,terminal.busy);assertEquals(false,terminal.cancelRequested)
        assertEquals(setOf("refused"),terminal.nativeRefusals)
        assertEquals(terminal,terminal.requestingCancellation())
        val next=DownloadState("another","Загрузка",busy=true).keepingRefusals(terminal)
        assertEquals(false,next.cancelRequested);assertEquals("Загрузка",next.phase)
    }
    @Test fun removalExplainsPreparedDataWithoutClaimingToDeleteApkModels() {
        val dat=Profiles.all.first { it.compatibility==Compatibility.VERIFIED }
        val siri=dat.copy(backend=Backend.SIRI_RESEARCH)
        assertEquals(if(siri.backend.usesBundledData) "Удалить данные голоса" else "Удалить голос",removalActionLabel(siri))
        assertEquals(if(siri.backend.usesBundledData) "Удалить подготовленные данные ${Profiles.actionName(siri)}" else "Удалить ${Profiles.actionName(siri)}",removalContentDescription(siri))
        val text=removalDescription(siri,false)
        assertEquals(siri.backend.usesBundledData,text.contains("Исходные модели в APK сохранятся"))
        assertEquals(siri.backend.usesBundledData,text.contains("снова подготовить без сети"))
        assertEquals(!siri.backend.usesBundledData,text.contains("незавершённая загрузка"))
        assertEquals(false,text.contains("Будет выбран другой"))
        assertEquals(true,removalDescription(siri,true).contains("Будет выбран другой установленный голос этого языка"))
        assertEquals(true,removalDescription(siri,true).contains(if(siri.backend.usesBundledData) "подготовить или загрузить" else "загрузить"))
        // Existing DAT labels/semantics and its partial-download explanation stay exact.
        assertEquals("Удалить голос",removalActionLabel(dat))
        assertEquals("Удалить ${Profiles.actionName(dat)}",removalContentDescription(dat))
        assertEquals(true,removalDescription(dat,false).contains("незавершённая загрузка"))
    }
    @Test fun actionMessageIsNotReplayedOrCarriedToAnotherLanguage() {
        val state=ManagerState(emptySet(),emptyMap(),"Настройки арабского языка сброшены",messageLocale="ar-001",messageId=8)
        assertEquals(state.message,state.messageFor("ar-001",7))
        assertNull(state.messageFor("ru-RU",7))
        assertNull(state.messageFor("ar-001",8))
    }
    @Test fun englishOfferIsOptionalFromFirstLaunchAndDoesNotRequireDownloading() {
        val empty=ManagerState(emptySet(),emptyMap())
        assertEquals(true,empty.offerEnglish)
        val russian=empty.copy(installed=setOf("milena-high-1.0.6"))
        assertEquals(true,russian.offerEnglish)
        assertEquals(false,russian.copy(englishSuggestionDismissed=true).offerEnglish)
        assertEquals(false,russian.copy(installed=russian.installed+"samantha-high-2.0.0").offerEnglish)
        val french=empty.copy(installed=setOf("thomas-high-3.0.0"))
        assertEquals(true,french.offerEnglish)
    }
}
