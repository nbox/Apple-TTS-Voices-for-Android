package org.ttsresearch.localvoices

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private fun language(locale: String)=when(locale) {
    "ru-RU" -> "Русский — Россия"
    "en-US" -> "English — United States"
    "fr-FR" -> "Français — France"
    "es-ES" -> "Español — España"
    "es-AR" -> "Español — Argentina"
    "pt-BR" -> "Português — Brasil"
    "pl-PL" -> "Polski — Polska"
    "de-DE" -> "Deutsch — Deutschland"
    "it-IT" -> "Italiano — Italia"
    "nl-NL" -> "Nederlands — Nederland"
    "da-DK" -> "Dansk — Danmark"
    "fi-FI" -> "Suomi — Suomi"
    "ar-001" -> "العربية — العالم"
    "bg-BG" -> "Български — България"
    else -> CatalogLanguages.display(locale)
}
private fun quality(profile: Profile)=when(profile.quality) {
    "Enhanced" -> "${uiText("Улучшенный")} (Enhanced)"
    "Premium" -> "${uiText("Премиум")} (Premium)"
    "Compact" -> "${uiText("Компактный")} (Compact)"
    else -> profile.quality
}
private fun size(bytes: Long)="%.1f ${uiText("МБ")}".format(java.util.Locale.ROOT,bytes/1048576.0)
/** Human-readable transfer state that does not imply a zero-sized response
 * is complete while the HTTPS range is still being negotiated. */
internal fun transferProgressLabel(received: Long,total: Long): String = when {
    total>0 -> "${size(received)} ${uiText("из")} ${size(total)}"
    received>0 -> "${uiText("Получено")} ${size(received)}"
    else -> uiText("Ожидание данных")
}
internal fun voiceDataStatus(profile: Profile,installed: Boolean): String = when {
    profile.backend.usesBundledData -> if(installed) uiText("Подготовлен") else uiText("Нужна подготовка")
    else -> if(installed) uiText("Установлен") else uiText("Нужна загрузка")
}
internal fun removalActionLabel(profile:Profile):String =
    if(profile.backend.usesBundledData) uiText("Удалить данные голоса") else uiText("Удалить голос")
internal fun removalContentDescription(profile:Profile):String =
    "${uiText(if(profile.backend.usesBundledData) "Удалить подготовленные данные" else "Удалить")} ${Profiles.actionName(profile)}"
internal fun removalDescription(profile:Profile,selected:Boolean):String {
    val data=if(profile.backend.usesBundledData)
        "Будут удалены подготовленные данные ${profile.name} · ${quality(profile)}${Profiles.versionQualifier(profile)} и предыдущая копия. Исходные модели в APK сохранятся; голос можно снова подготовить без сети. Другие голоса и настройки сохранятся."
    else "Будут удалены ${profile.name} · ${quality(profile)}${Profiles.versionQualifier(profile)}, предыдущая копия и незавершённая загрузка. Другие голоса и настройки сохранятся."
    return data+if(selected) " Будет выбран другой установленный голос этого языка: сначала того же региона, затем другого. Название и качество замены будут показаны. Если других нет, понадобится ${if(profile.backend.usesBundledData) "подготовить или загрузить" else "загрузить"} голос; настройки сохранятся." else ""
}
internal fun downloadButtonLabel(profile: Profile,download: DownloadState): String = when {
    download.busy && download.profileId==profile.id && download.cancelRequested -> uiText("Отмена…")
    download.busy && download.profileId==profile.id -> uiText(if(profile.backend.usesBundledData) "Отменить подготовку" else "Отменить загрузку")
    download.blocks(profile) -> uiText("Недоступен")
    download.profileId==profile.id && download.phase.startsWith("Ошибка") -> uiText(if(profile.backend.usesBundledData) "Повторить подготовку" else "Повторить")
    profile.backend.usesBundledData -> uiText("Подготовить голос")
    else -> uiText("Скачать")
}
internal fun downloadButtonEnabled(profile: Profile,download: DownloadState,busy: Boolean): Boolean {
    val active=download.busy && download.profileId==profile.id
    return !download.blocks(profile) && if(active) !download.cancelRequested else !busy
}
private val panelShape=RoundedCornerShape(16.dp)
private val actionShape=RoundedCornerShape(10.dp)

/** Metadata-only composition. Screen changes do not create a native engine.
 * Wide screens use a list/detail split; font scale participates in the breakpoint.
 * The detail column is deliberately bounded: controls must not grow to monitor width. */
@Composable fun VoiceScreens(manager: VoiceManager,downloads: VoiceDownloads,preview: VoicePreview,updates: AppUpdates,onShare: ()->Unit,onOpenLink: (String)->Unit) {
    var state by remember { mutableStateOf(manager.state) }
    var download by remember { mutableStateOf(downloads.state) }
    var playback by remember { mutableStateOf(preview.state) }
    var update by remember { mutableStateOf(updates.state) }
    var locale by rememberSaveable { mutableStateOf("") }
    var voiceList by rememberSaveable { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<Profile?>(null) }
    var appSettings by rememberSaveable { mutableStateOf(false) }
    val context=LocalContext.current
    var uiLanguage by remember { mutableStateOf(UiTextRuntime.load(context)) }
    UiTextRuntime.selected=uiLanguage
    val snackbars=remember { SnackbarHostState() }
    var lastMessageId by remember { mutableLongStateOf(state.messageId) }
    var previousDownload by remember { mutableStateOf(download) }
    var previousPlayback by remember { mutableStateOf(playback) }
    var previousRegions by remember { mutableStateOf(state.preferredRegions) }
    DisposableEffect(manager,downloads,preview,updates) {
        val m: (ManagerState)->Unit={ state=it };val d: (DownloadState)->Unit={ download=it };val p: (PreviewState)->Unit={ playback=it }
        val u: (AppUpdateState)->Unit={ update=it }
        manager.observe(m);downloads.observe(d);preview.observe(p)
        updates.observe(u)
        onDispose { manager.remove(m);downloads.remove(d);preview.remove(p);updates.remove(u) }
    }
    LaunchedEffect(download.busy) { if(!download.busy) manager.refresh() }
    LaunchedEffect(state.preferredRegions) {
        if(locale.isNotEmpty()) {
            val language=CatalogLanguages.base(locale)
            val next=state.preferredRegions[language]
            if(next!=null && next!=previousRegions[language]) locale=next
        }
        previousRegions=state.preferredRegions
    }
    // Audio preview is deliberately not part of the screen-wide busy lock:
    // users must be able to start another sample while one is loading/playing.
    val busy=download.busy || state.removing
    val colors=if(isSystemInDarkTheme()) darkColorScheme(
        primary=Color(0xff80b4ff),onPrimary=Color(0xff09213d),
        primaryContainer=Color(0xff203b5c),onPrimaryContainer=Color(0xffd9e9ff),
        background=Color(0xff202427),onBackground=Color(0xffeff2f4),
        surface=Color(0xff292e32),onSurface=Color(0xffeff2f4),
        surfaceContainer=Color(0xff343a40),surfaceContainerLow=Color(0xff1a1e21),
        onSurfaceVariant=Color(0xffb2bac3),outline=Color(0xff707983),outlineVariant=Color(0xff414950),
        secondaryContainer=Color(0xff40474e),onSecondaryContainer=Color(0xffeff2f4),
        error=Color(0xffffb4ab),errorContainer=Color(0xff492b2d),onErrorContainer=Color(0xffffdad6)
    ) else lightColorScheme(
        primary=Color(0xff1769d2),onPrimary=Color.White,
        primaryContainer=Color(0xffe1edff),onPrimaryContainer=Color(0xff124a90),
        background=Color(0xfff3f5f7),onBackground=Color(0xff20252a),
        surface=Color.White,onSurface=Color(0xff20252a),
        surfaceContainer=Color(0xffe9edf0),surfaceContainerLow=Color(0xffeef1f4),
        onSurfaceVariant=Color(0xff5e6873),outline=Color(0xff7c8691),outlineVariant=Color(0xffd9dfe5),
        secondaryContainer=Color(0xffdfe5eb),onSecondaryContainer=Color(0xff20252a),
        error=Color(0xffb32624),errorContainer=Color(0xffffeeec),onErrorContainer=Color(0xff7a2220)
    )
    MaterialTheme(colorScheme=colors) {
        Surface(Modifier.fillMaxSize().semantics { testTagsAsResourceId=true },color=MaterialTheme.colorScheme.background) {
            BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                val fontScale=LocalDensity.current.fontScale
                val wide=maxWidth>=840.dp*fontScale
                // English is pinned first in the Mac-like navigation.  The
                // initial wide detail pane follows the saved English region,
                // falling back to en-US only for a fresh installation.  Do not
                // derive it from Profiles.all: that list intentionally preserves
                // historical Russian-first data order for defaults.
                val activeLocale=locale.ifEmpty {
                    if(wide) state.preferredRegions["en"] ?: CatalogLanguages.defaultRegion("en") else ""
                }
                val pageScroll=rememberSaveable(activeLocale,voiceList,wide,saver=ScrollState.Saver) { ScrollState(0) }
                // Outcomes are short events, not a persistent global last-action log.
                // Navigation cancels pending announcements; late background results
                // are only shown on their own profile (or inside its voice picker).
                fun visibleOperation(id: String): Boolean {
                    if(appSettings || activeLocale.isEmpty()) return false
                    val tag=Profiles.all.firstOrNull { it.id==id }?.locale ?: return false
                    return if(voiceList) CatalogLanguages.base(tag)==CatalogLanguages.base(activeLocale) else tag==activeLocale
                }
                LaunchedEffect(activeLocale,voiceList,appSettings) { snackbars.currentSnackbarData?.dismiss() }
                LaunchedEffect(state.messageId,activeLocale,voiceList,appSettings) {
                    val message=state.messageFor(activeLocale,lastMessageId)
                    if(state.messageId>lastMessageId) lastMessageId=state.messageId
                    if(message!=null) snackbars.showSnackbar(message,duration=SnackbarDuration.Short)
                }
                LaunchedEffect(download,activeLocale,voiceList,appSettings) {
                    val before=previousDownload;previousDownload=download
                    if(before.busy && !download.busy && before.profileId==download.profileId && visibleOperation(download.profileId)) {
                        if(download.phase.startsWith("Отменено")) snackbars.showSnackbar(uiText("Загрузка отменена. Рабочий голос сохранён."))
                        else if(download.phase.startsWith("Установлен")) snackbars.showSnackbar(uiText("Голос установлен"))
                    }
                }
                LaunchedEffect(playback,activeLocale,voiceList,appSettings) {
                    val before=previousPlayback;previousPlayback=playback
                    if(before.busy && !playback.busy && before.profileId==playback.profileId && visibleOperation(playback.profileId) && !playback.phase.startsWith("Ошибка"))
                        snackbars.showSnackbar(playback.phase)
                }
                BackHandler(voiceList || (!wide && locale.isNotEmpty())) { if(voiceList) voiceList=false else locale="" }
                Column(Modifier.fillMaxSize()) {
                    AppHeader { appSettings=true }
                    update.available?.let { available -> UpdateNotice(available,{ onOpenLink(available.url) },updates::dismiss) }
                    if(wide) {
                        Row(Modifier.weight(1f).padding(start=16.dp,end=24.dp,bottom=16.dp),horizontalArrangement=Arrangement.spacedBy(24.dp)) {
                            Surface(Modifier.width(320.dp*fontScale).fillMaxHeight(),shape=panelShape,color=MaterialTheme.colorScheme.surfaceContainerLow) {
                                LanguageList(state,download,activeLocale,true,Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),manager::dismissEnglishSuggestion) { locale=it;voiceList=false }
                            }
                            Box(Modifier.weight(1f).fillMaxHeight()) {
                                Column(Modifier.widthIn(max=1040.dp*fontScale).fillMaxWidth().verticalScroll(pageScroll).padding(bottom=24.dp)) {
                        if(voiceList) BackLink(uiText("Назад к настройкам языка")) { voiceList=false }
                                    LanguagePage(activeLocale,voiceList,state,download,playback,busy,manager,downloads,preview,BuildConfig.PREVIEW_SAMPLES && (update.repository.ifBlank { BuildConfig.PREVIEW_REPOSITORY }).isNotEmpty(),
                                        { voiceList=it },{ locale=it },{ deleteCandidate=it })
                                }
                            }
                        }
                    } else {
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(pageScroll).padding(horizontal=16.dp,vertical=8.dp)) {
                            if(locale.isEmpty()) LanguageList(state,download,locale,false,Modifier.fillMaxWidth(),manager::dismissEnglishSuggestion) { locale=it;voiceList=false }
                            else {
                                BackLink(uiText(if(voiceList) "Назад к настройкам языка" else "Назад к списку языков")) {
                                    if(voiceList) voiceList=false else locale=""
                                }
                                LanguagePage(locale,voiceList,state,download,playback,busy,manager,downloads,preview,BuildConfig.PREVIEW_SAMPLES && (update.repository.ifBlank { BuildConfig.PREVIEW_REPOSITORY }).isNotEmpty(),
                                    { voiceList=it },{ locale=it },{ deleteCandidate=it })
                            }
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
        deleteCandidate?.let { profile ->
            val decision=manager.removalDecision(profile)
            val selected=state.settings[profile.locale]?.voiceId==profile.id
            AlertDialog(onDismissRequest={ deleteCandidate=null },containerColor=MaterialTheme.colorScheme.surface,
                title={ Text(if(decision.allowed) uiText("Удалить ${if(profile.backend.usesBundledData) "данные " else ""}${profile.name}${Profiles.versionQualifier(profile)}?") else uiText("Голос защищён")) },
                text={ Text(if(!decision.allowed) decision.reason else removalDescription(profile,selected),Modifier.verticalScroll(rememberScrollState())) },
                confirmButton={ TextButton(modifier=Modifier.testTag("confirm-remove"),enabled=!busy,onClick={ deleteCandidate=null;if(decision.allowed) manager.delete(profile) }) {
                    Text(uiText(if(decision.allowed) "Подтвердить удаление" else "Понятно"),color=if(decision.allowed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                } },
                dismissButton={ if(decision.allowed) TextButton(onClick={ deleteCandidate=null }) { Text(uiText("Отмена")) } })
        }
        if(appSettings) {
            AppSettingsDialog(update,uiLanguage,{ next -> UiTextRuntime.save(context,next);uiLanguage=next },{ appSettings=false },{ updates.check() },onShare)
        }
    }
}

@Composable private fun AppHeader(onSettings: ()->Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(uiText("Apple TTS Voices for Android"),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f).semantics { heading() })
        IconAction(Glyph.Settings,uiText("Настройки приложения"),onClick=onSettings,tint=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable private fun BackLink(label: String,onClick: ()->Unit) {
    TextButton(onClick=onClick,shape=actionShape,contentPadding=PaddingValues(end=12.dp),modifier=Modifier.heightIn(min=48.dp)) {
        AppGlyph(Glyph.Back);Spacer(Modifier.width(4.dp));Text(label)
    }
}
@Composable private fun LanguageList(state: ManagerState,download: DownloadState,selectedLocale: String,sidebar: Boolean,modifier: Modifier,onDismissEnglish: ()->Unit,onSelect: (String)->Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    Column(modifier) {
        Text(uiText("Языки"),style=if(sidebar) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
            fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(horizontal=if(sidebar) 12.dp else 0.dp,vertical=12.dp).semantics { heading() })
        // The language search is deliberately the first interactive control on
        // the landing screen, matching the baseline UX and making the full
        // catalogue immediately addressable.  The sidebar keeps the same
        // ordering without the explanatory paragraph.
        OutlinedTextField(value=search,onValueChange={ search=it },label={ Text(uiText("Поиск языков")) },singleLine=true,shape=RoundedCornerShape(12.dp),
            leadingIcon={ AppGlyph(Glyph.Search,tint=MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon=if(search.isEmpty()) null else ({ IconAction(Glyph.Close,uiText("Очистить поиск языков"),onClick={ search="" }) }),
            modifier=Modifier.testTag("language-search").fillMaxWidth().padding(bottom=if(sidebar) 12.dp else 16.dp))
        if(!sidebar) Text(uiText("Выберите язык, чтобы настроить его голос."),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(bottom=20.dp))
        if(state.offerEnglish) Surface(shape=panelShape,color=MaterialTheme.colorScheme.surfaceContainerLow,modifier=Modifier.fillMaxWidth().padding(bottom=16.dp)) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(uiText("Добавить английский?"),style=MaterialTheme.typography.titleMedium,modifier=Modifier.semantics { heading() })
                Text(uiText("Английский голос может улучшить иностранные вставки. Без него приложение попробует прочитать их основным голосом; произношение может отличаться."),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                // Always stack in the sidebar and at large font scale: no clipped actions.
                TextButton(onClick={ onDismissEnglish();onSelect(state.preferredRegions["en"] ?: "en-US") },modifier=Modifier.heightIn(min=48.dp)) { Text(uiText("Выбрать английский голос")) }
                TextButton(onClick=onDismissEnglish,modifier=Modifier.heightIn(min=48.dp)) { Text(uiText("Не сейчас")) }
            }
        }
        val groups=CatalogLanguages.navigationLanguages.filter { base ->
            val tag=state.preferredRegions[base] ?: CatalogLanguages.defaultRegion(base)
            val selected=Profiles.all.firstOrNull { it.locale==tag && it.id==state.settings[tag]?.voiceId }
            CatalogLanguages.matchesLanguage(base,search,selected?.name ?: "")
        }
        if(groups.isEmpty()) Text(uiText("Языки не найдены. Попробуйте другое название или код."),Modifier.padding(vertical=20.dp),style=MaterialTheme.typography.bodyMedium)
        Surface(shape=panelShape,color=if(sidebar) Color.Transparent else MaterialTheme.colorScheme.surface) {
            Column {
                groups.forEachIndexed { index,base ->
                    val tag=state.preferredRegions[base] ?: CatalogLanguages.defaultRegion(base)
                    val voices=Profiles.catalog.filter { it.locale==tag }
                    val prepared=voices.isNotEmpty()
                    val p=voices.firstOrNull { it.id==state.settings[tag]?.voiceId } ?: voices.firstOrNull()
                    val installed=p?.id in state.installed
                    val unavailable=prepared && !installed && p?.compatibility in listOf(Compatibility.BLOCKED,Compatibility.UNSUPPORTED)
                    val isSelected=CatalogLanguages.base(selectedLocale)==base
                    val loading=download.busy && Profiles.all.any { it.id==download.profileId && CatalogLanguages.base(it.locale)==base }
                    Surface(onClick={ onSelect(tag) },shape=if(sidebar) RoundedCornerShape(10.dp) else RoundedCornerShape(0.dp),
                        color=if(isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                        modifier=Modifier.testTag("language-$base").fillMaxWidth().heightIn(min=64.dp).semantics {
                            contentDescription=uiText("Открыть язык ${CatalogLanguages.title(tag)}")
                            selected=isSelected;stateDescription=when {
                                !prepared -> "Пакет ещё не подготовлен для Android"
                                installed -> "Голос установлен"
                                unavailable -> "Голос недоступен для текущего backend"
                                else -> "Голос не установлен: ${p?.let { voiceDataStatus(it,false).lowercase() } ?: "нужна загрузка"}"
                            }
                        }) {
                        if(sidebar) Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            Text(CatalogLanguages.title(tag),style=MaterialTheme.typography.bodyMedium,modifier=Modifier.weight(1f))
                            Column(Modifier.widthIn(max=112.dp*LocalDensity.current.fontScale)) {
                                Text(p?.name ?: "Каталог Mac",style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                if(p!=null && Profiles.versionQualifier(p).isNotEmpty()) Text(uiText("Версия ${Profiles.packageVersion(p)}"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                if(loading) Text(uiText("Загрузка…"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.primary)
                                else if(!prepared) Text(uiText("Ещё не подготовлен"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                else if(!installed) Text(uiText(if(unavailable) "Недоступен" else p?.let { voiceDataStatus(it,false) } ?: "Нужна загрузка"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                Text(CatalogLanguages.title(tag),style=MaterialTheme.typography.titleMedium)
                                val status=when {
                                    loading -> "Загрузка голоса…"
                                    !prepared -> "Каталог закреплён; пакет ещё не подготовлен для Android"
                                    installed -> "${Profiles.displayName(p!!)} · ${CatalogLanguages.regionTitle(tag)}"
                                    unavailable -> "${Profiles.displayName(p!!)} · недоступен"
                                    else -> "${Profiles.displayName(p!!)} · ${voiceDataStatus(p,false).lowercase()}"
                                }
                                Text(status,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            AppGlyph(Glyph.Next,tint=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if(index<groups.lastIndex && !sidebar) HorizontalDivider(Modifier.padding(horizontal=16.dp),color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.65f))
                    if(sidebar) Spacer(Modifier.height(4.dp))
                }
            }
        }
        if(!sidebar) Text(uiText("Каждый язык сохраняет свой голос и параметры."),
            Modifier.padding(top=16.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable private fun LanguagePage(locale: String,voiceList: Boolean,state: ManagerState,download: DownloadState,playback: PreviewState,busy: Boolean,
                                    manager: VoiceManager,downloads: VoiceDownloads,preview: VoicePreview,sampleConfigured: Boolean,
                                    onVoiceList: (Boolean)->Unit,onRegion: (String)->Unit,onDelete: (Profile)->Unit) {
    // Preview availability is pinned by the reviewed manifest bundled into
    // the APK; it does not require configuring the optional update checker.
    val localeProfiles=Profiles.catalog.filter { it.locale==locale }
    Text(CatalogLanguages.title(locale),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.SemiBold,
        modifier=Modifier.padding(top=12.dp,bottom=if(voiceList) 4.dp else 20.dp).semantics { heading() })
    if(localeProfiles.isEmpty() && !voiceList) {
        Surface(Modifier.fillMaxWidth(),shape=panelShape,color=MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text(uiText("Язык есть в закреплённом каталоге Mac"),style=MaterialTheme.typography.titleMedium)
                Text(uiText("Пакет для Android ещё не подготовлен. Это не подтверждение несовместимости: сначала нужны безопасная загрузка, аудит DAT/HDR и короткая проверка через собственный системный сервис."),
                    style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text(uiText("Статус: ещё не проверено"),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        return
    }
    val settings=state.settings.getValue(locale)
    val profile=localeProfiles.firstOrNull { it.id==settings.voiceId } ?: localeProfiles.first()
    val installed=profile.id in state.installed
    if(voiceList) {
        var search by rememberSaveable(locale) { mutableStateOf("") }
        Text(uiText("Доступные голоса"),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(bottom=20.dp).semantics { heading() })
        OutlinedTextField(value=search,onValueChange={ search=it },label={ Text(uiText("Поиск голоса, качества или региона")) },singleLine=true,shape=RoundedCornerShape(12.dp),
            leadingIcon={ AppGlyph(Glyph.Search,tint=MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon=if(search.isEmpty()) null else ({ IconAction(Glyph.Close,uiText("Очистить поиск"),onClick={ search="" }) }),
            modifier=Modifier.testTag("voice-search").fillMaxWidth().padding(bottom=20.dp))
        val regionGroups=CatalogLanguages.regions(locale).mapNotNull { tag ->
            val all=Profiles.catalog.filter { it.locale==tag }
            val matches=all.filter {
                (it.name+" "+quality(it)+" "+CatalogLanguages.display(tag)+" "+it.locale+" "+it.id)
                    .contains(search.trim(),ignoreCase=true)
            }.sortedBy { if(it.id in state.installed) 0 else if(it.compatibility in listOf(Compatibility.BLOCKED,Compatibility.UNSUPPORTED)) 2 else 1 }
            if(matches.isNotEmpty() || (all.isEmpty() && (search.isBlank() || CatalogLanguages.display(tag).contains(search.trim(),ignoreCase=true) || tag.contains(search.trim(),ignoreCase=true)))) tag to matches else null
        }
        if(regionGroups.isEmpty()) Text(uiText("Голоса не найдены"),Modifier.padding(vertical=20.dp),style=MaterialTheme.typography.bodyMedium)
        regionGroups.forEach { (tag,matches) ->
            Surface(Modifier.fillMaxWidth().padding(bottom=16.dp),shape=panelShape,color=MaterialTheme.colorScheme.surface) {
                Column {
                    Surface(Modifier.fillMaxWidth(),color=MaterialTheme.colorScheme.surfaceContainer) {
                        Text(CatalogLanguages.regionTitle(tag),
                            style=MaterialTheme.typography.titleSmall,color=MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier=Modifier.padding(horizontal=16.dp,vertical=14.dp).semantics { heading() })
                    }
                    if(matches.isEmpty()) Text(uiText("Пакет для этого региона ещё не подготовлен для Android. Это не доказанная несовместимость."),
                        Modifier.padding(16.dp),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    matches.forEachIndexed { index,p ->
                        VoiceRow(p,p.id in state.installed,profile.id==p.id && p.id in state.installed,download,playback,busy,downloads,preview,sampleConfigured,
                            { manager.select(p);onRegion(p.locale);onVoiceList(false) },{ onDelete(p) })
                        if(index<matches.lastIndex) HorizontalDivider(Modifier.padding(horizontal=16.dp),color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.65f))
                    }
                }
            }
        }
        Text(uiText("Точная версия и качество пакета проверяются при установке. Неподдержанный Enhanced не заменяется на Compact."),
            Modifier.padding(top=16.dp),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Text("${uiText("Регион:")} ${CatalogLanguages.regionTitle(locale)}",style=MaterialTheme.typography.bodyMedium,
            color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(bottom=12.dp))
        Surface(Modifier.fillMaxWidth(),shape=panelShape,color=MaterialTheme.colorScheme.surface) {
            Column {
                Surface(onClick={ onVoiceList(true) },color=Color.Transparent,modifier=Modifier.testTag("open-voice-picker").fillMaxWidth().heightIn(min=76.dp)
                    .semantics { contentDescription=uiText("Выбрать голос для ${CatalogLanguages.title(locale)}") }) {
                    BoxWithConstraints(Modifier.padding(16.dp)) {
                        if(maxWidth>=500.dp*LocalDensity.current.fontScale) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                            Text(uiText(if(installed) "Голос" else "Голос не установлен"),style=MaterialTheme.typography.bodyLarge,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.weight(1f))
                            Text(uiText("${Profiles.displayName(profile)}"),style=MaterialTheme.typography.titleMedium)
                            AppGlyph(Glyph.Next,tint=MaterialTheme.colorScheme.onSurfaceVariant)
                        } else Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                Text(uiText(if(installed) "Голос" else "Голос не установлен"),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(uiText("${Profiles.displayName(profile)}"),style=MaterialTheme.typography.titleMedium)
                            }
                            AppGlyph(Glyph.Next,tint=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if(!installed && profile.compatibility in listOf(Compatibility.BLOCKED,Compatibility.UNSUPPORTED)) {
                    Text(uiText("Этот пакет пока не работает с текущим движком. Параметры можно сохранить заранее."),
                        style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier=Modifier.padding(start=16.dp,end=16.dp,bottom=16.dp))
                }
                HorizontalDivider(Modifier.padding(horizontal=16.dp),color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.65f))
                Column(Modifier.padding(horizontal=16.dp)) {
                    val capabilities=SettingRules.capabilities(profile)
                    if(capabilities.rateRange.first==capabilities.rateRange.last) {
                        Text(uiText("Скорость: ${capabilities.rateRange.first}%"),style=MaterialTheme.typography.bodyLarge,
                            color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(vertical=16.dp))
                    } else SettingSlider("Скорость",settings.rate,capabilities.rateRange,!busy) { manager.update(locale,settings.copy(rate=it)) }
                    HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.65f))
                    if(capabilities.pitchRange.first==capabilities.pitchRange.last) {
                        Text(uiText("Высота: ${capabilities.pitchRange.first}%"),style=MaterialTheme.typography.bodyLarge,
                            color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(vertical=16.dp))
                    } else SettingSlider("Высота",settings.pitch,capabilities.pitchRange,!busy) { manager.update(locale,settings.copy(pitch=it)) }
                    HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.65f))
                    SettingSlider("Громкость",settings.volume,0..100,!busy) { manager.update(locale,settings.copy(volume=it)) }
                }
            }
        }
        Text(uiText(if(!installed && profile.compatibility in listOf(Compatibility.BLOCKED,Compatibility.UNSUPPORTED)) "Нет рабочего голоса этого региона" else "${voiceDataStatus(profile,installed)} · ${profile.compatibility.label}"),
            style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=12.dp,bottom=8.dp))
        VoiceLimitation(profile,!installed && profile.compatibility in listOf(Compatibility.BLOCKED,Compatibility.UNSUPPORTED))
        if(!installed) DownloadButton(profile,download,busy,downloads,Modifier.fillMaxWidth().padding(bottom=12.dp))
        val builtIn=Profiles.sampleText(profile)
        var previewText by rememberSaveable(locale,builtIn) {
            mutableStateOf(PreviewTextRules.resolve(state.previewTexts[locale].orEmpty(),builtIn))
        }
        val textValid=previewText.length<=PreviewTextRules.MAX_LENGTH
        fun saveText(value: String) {
            previewText=value
            if(value.length<=PreviewTextRules.MAX_LENGTH) manager.savePreviewText(locale,if(value==builtIn) "" else value)
        }
        OutlinedTextField(value=previewText,onValueChange=::saveText,enabled=!busy,
            label={ Text(uiText("Текст для прослушивания — ${CatalogLanguages.title(locale)}")) },
            minLines=3,maxLines=6,isError=!textValid,shape=RoundedCornerShape(12.dp),
            supportingText={ Text(if(textValid) "${previewText.length} / ${PreviewTextRules.MAX_LENGTH} · ${uiText("Сохраняется только для этого языка и региона. Пустое поле — стандартный текст.")}"
                else "${uiText("Не более")} ${PreviewTextRules.MAX_LENGTH} ${uiText("символов. Длинный текст не сохранён.")}") },
            modifier=Modifier.fillMaxWidth().padding(bottom=8.dp))
        TextButton(enabled=!busy,onClick={ saveText(builtIn) },modifier=Modifier.heightIn(min=48.dp)) { Text(uiText("Вернуть стандартный текст")) }
        if(state.previewText.isNotBlank() && state.previewText.length<=PreviewTextRules.MAX_LENGTH && state.previewTexts[locale].isNullOrEmpty())
            TextButton(enabled=!busy,onClick={ saveText(state.previewText) },modifier=Modifier.heightIn(min=48.dp)) {
                Text(uiText("Вставить прежний общий текст"))
            }
        SettingsActions(profile,installed,playback,busy,textValid,preview,sampleConfigured,{ manager.reset(locale) },{ onDelete(profile) })
        ProfileOperationStatus(profile,download,playback)
        Text(uiText("Прослушивание выбранного голоса с этими параметрами. Скорость, высота и громкость сохраняются отдельно для каждого голоса."),
            style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=8.dp,bottom=20.dp))
        if(locale=="bg-BG") Text(uiText("Кириллица этого запроса читается по-болгарски, латиница — выбранным английским голосом. Русский и болгарский внутри одной кириллической части автоматически не различаются."),
            style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(bottom=20.dp))
        if(locale=="ru-RU") {
            Text(uiText("Латиница в смешанном тексте"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=4.dp,bottom=8.dp).semantics { heading() })
            Text(uiText("Явный выбор для русского запроса, не автоопределение. Нужен установленный голос этого языка; языки внутри одной латинской части не различаются."),
                style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(bottom=12.dp))
            Surface(shape=panelShape,color=MaterialTheme.colorScheme.surface) {
                Column {
                    ScriptRouter.latinLocales.forEachIndexed { index,tag ->
                        val selected=settings.latinLocale==tag
                        Surface(onClick={ manager.update(locale,settings.copy(latinLocale=tag)) },enabled=!busy,color=Color.Transparent,
                            modifier=Modifier.fillMaxWidth().heightIn(min=56.dp).semantics {
                                this.selected=selected;role=Role.RadioButton
                                contentDescription="${uiText("Латиница:")} ${language(tag)}${if(selected) " · ${uiText("Выбран")}" else ""}"
                            }) {
                            Row(Modifier.padding(horizontal=16.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                                Text(language(tag),style=MaterialTheme.typography.bodyMedium,modifier=Modifier.weight(1f))
                                if(selected) AppGlyph(Glyph.Check,tint=MaterialTheme.colorScheme.primary)
                            }
                        }
                        if(index<ScriptRouter.latinLocales.lastIndex) HorizontalDivider(Modifier.padding(horizontal=16.dp),color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.65f))
                    }
                }
            }
        }
    }
}

@Composable private fun VoiceRow(profile: Profile,installed: Boolean,selected: Boolean,download: DownloadState,playback: PreviewState,busy: Boolean,
                                 downloads: VoiceDownloads,preview: VoicePreview,sampleConfigured: Boolean,onSelect: ()->Unit,onDelete: ()->Unit) {
    val unavailable=!installed && profile.compatibility in listOf(Compatibility.BLOCKED,Compatibility.UNSUPPORTED)
    val context=LocalContext.current
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=16.dp).semantics {
        this.selected=selected
        if(selected) stateDescription=if(unavailable) "Выбран, но недоступен" else "Выбран для этого языка"
    }) {
        val metadata: @Composable (Modifier)->Unit={ modifier ->
            Column(modifier) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text(uiText("${profile.name} (${profile.quality})"),style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f))
                    if(selected) AppGlyph(Glyph.Check,tint=MaterialTheme.colorScheme.primary)
                }
                val bundled=profile.backend.usesBundledData && BuildConfig.PRIVATE_RESEARCH
                val remote=profile.backend.usesRemoteData
                val remoteSpec=if(remote) RemotePackageCatalog.spec(context,profile) else null
                val packageBytes=when {
                    bundled -> profile.files.sumOf { it.bytes }
                    remoteSpec!=null -> remoteSpec.bytes
                    remote -> profile.files.sumOf { it.bytes }
                    else -> Profiles.archive(profile).bytes
                }
                Text("${size(packageBytes)} · ${if(bundled) "${uiText(voiceDataStatus(profile,installed))} · ${uiText("данные в APK")}" else if(remoteSpec!=null) uiText("Remote package") else if(remote) uiText("Remote package не подключён") else if(installed) uiText("Установлен") else uiText("Не установлен")} · ${uiText("версия")} ${Profiles.packageVersion(profile)}",
                    style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=4.dp))
                Text(uiText(if(unavailable) if(selected) "Выбран, но недоступен" else "Пока недоступен" else profile.compatibility.label),
                    style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=4.dp))
                if(unavailable) Text(uiText("Этот пакет пока не работает с текущим движком. Другой голос не подставляется."),
                    style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=8.dp))
                VoiceLimitation(profile,unavailable)
                ProfileOperationStatus(profile,download,playback)
            }
        }
        val actions: @Composable (Modifier)->Unit={ modifier ->
            Row(modifier,verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                if(installed) TextButton(enabled=!busy,onClick=onSelect,shape=actionShape,modifier=Modifier.weight(1f).heightIn(min=48.dp).semantics {
                    contentDescription=if(selected) "Использовать выбранный голос ${Profiles.actionName(profile)}" else "Выбрать ${Profiles.actionName(profile)}"
                }) {
                    Text(uiText(if(selected) "Выбран" else "Выбрать"))
                } else DownloadButton(profile,download,busy,downloads,Modifier.weight(1f).testTag("download-${profile.id}"))
                if(playback.busy && playback.profileId==profile.id) {
                    if(playback.playing) IconAction(if(playback.paused) Glyph.Play else Glyph.Pause,if(playback.paused) "Продолжить прослушивание ${Profiles.actionName(profile)}" else "Поставить на паузу ${Profiles.actionName(profile)}",onClick={ preview.togglePause() })
                    else LoadingAction("Отменить подготовку ${Profiles.actionName(profile)}",onClick={ preview.stop() })
                }
                else IconAction(Glyph.Play,if(installed) "Прослушать ${Profiles.actionName(profile)}"
                    else "Прослушать предзаписанный образец ${Profiles.actionName(profile)} без установки",
                    enabled=!busy && (installed || (sampleConfigured && VoiceSampleRules.eligible(profile))),
                    onClick={ if(installed) preview.start(profile) else preview.sample(profile) },
                    modifier=Modifier.testTag("play-${profile.id}"))
                if(installed && profile.backend.hasRemovableData) IconAction(Glyph.Delete,removalContentDescription(profile),enabled=!busy,onClick=onDelete,tint=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.testTag("remove-${profile.id}"))
            }
        }
        if(maxWidth>=620.dp*LocalDensity.current.fontScale) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
            metadata(Modifier.weight(1f));actions(Modifier.width(320.dp*LocalDensity.current.fontScale))
        } else Column(Modifier.fillMaxWidth()) {
            metadata(Modifier.fillMaxWidth());actions(Modifier.fillMaxWidth().padding(top=8.dp))
        }
    }
}
@Composable private fun VoiceLimitation(profile: Profile,unavailable: Boolean) {
    if(profile.limitation.isEmpty()) return
    var details by rememberSaveable(profile.id) { mutableStateOf(false) }
    if(unavailable) TextButton(onClick={ details=!details },shape=actionShape,contentPadding=PaddingValues(horizontal=0.dp),
        modifier=Modifier.heightIn(min=48.dp).semantics {
            contentDescription=uiText("Технические сведения о ${Profiles.actionName(profile)}")
            stateDescription=if(details) "Раскрыты" else "Скрыты"
        }) { Text(uiText(if(details) "Скрыть сведения" else "Технические сведения")) }
    if(!unavailable || details) Text(profile.limitation,style=MaterialTheme.typography.bodySmall,
        color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(top=8.dp,bottom=12.dp))
}
@Composable private fun UpdateNotice(update: AppUpdate,onOpen: ()->Unit,onDismiss: ()->Unit) {
    Surface(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=8.dp),shape=panelShape,
        color=MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.padding(horizontal=16.dp,vertical=8.dp)) {
            Text(uiText("Доступна новая версия ${update.tag}"),style=MaterialTheme.typography.titleSmall,
                modifier=Modifier.semantics { heading();liveRegion=LiveRegionMode.Polite })
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                TextButton(onClick=onOpen,modifier=Modifier.weight(1f).heightIn(min=48.dp)) {
                    Text(uiText(if(update.directApk) "Скачать APK" else "Открыть релиз"))
                }
                TextButton(onClick=onDismiss,modifier=Modifier.heightIn(min=48.dp)) { Text(uiText("Позже")) }
            }
        }
    }
}
@Composable private fun AppSettingsDialog(update: AppUpdateState,selectedLanguage: UiLanguage,onLanguageChange: (UiLanguage)->Unit,onDismiss: ()->Unit,
                                        onCheck: ()->Unit,onShare: ()->Unit) {
    AlertDialog(onDismissRequest=onDismiss,containerColor=MaterialTheme.colorScheme.surface,title={ Text(uiText("Настройки")) },
        text={ Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(uiText("Приложение и обновления"),style=MaterialTheme.typography.titleMedium,modifier=Modifier.semantics { heading() })
            Text(uiText("Язык интерфейса"),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
            var languageMenuExpanded by remember { mutableStateOf(false) }
            Box(Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick={ languageMenuExpanded=!languageMenuExpanded },
                    modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)
                ) {
                    Text(
                        if(selectedLanguage==UiLanguage.SYSTEM) uiText("Системный язык") else selectedLanguage.nativeLabel,
                        modifier=Modifier.weight(1f)
                    )
                    AppGlyph(Glyph.Next,tint=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.rotate(90f))
                }
                DropdownMenu(
                    expanded=languageMenuExpanded,
                    onDismissRequest={ languageMenuExpanded=false },
                    modifier=Modifier.widthIn(min=240.dp, max=296.dp)
                ) {
                    UiLanguage.entries.forEach { option ->
                        DropdownMenuItem(
                            text={ Text(if(option==UiLanguage.SYSTEM) uiText("Системный язык") else option.nativeLabel) },
                            onClick={ languageMenuExpanded=false;onLanguageChange(option) },
                            trailingIcon={ if(selectedLanguage==option) AppGlyph(Glyph.Check,tint=MaterialTheme.colorScheme.primary) }
                        )
                    }
                }
            }
            Text(uiText("Версия ${BuildConfig.VERSION_NAME}"),style=MaterialTheme.typography.bodySmall)
            Text(uiText("Неофициальный проект для Android; не связан с Apple."),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Text(uiText("Источник образцов и обновлений"),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.onSurfaceVariant)
            val repositoryUrl=update.repository
            if(repositoryUrl.isBlank()) {
                Text(uiText("В этой сборке источник не настроен."),style=MaterialTheme.typography.bodyMedium,
                    color=MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val context=LocalContext.current
                Text(
                    repositoryUrl,
                    style=MaterialTheme.typography.bodyMedium,
                    color=MaterialTheme.colorScheme.primary,
                    modifier=Modifier.fillMaxWidth().combinedClickable(
                        onClick={
                            context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(repositoryUrl)))
                        },
                        onLongClick={
                            context.getSystemService(ClipboardManager::class.java)
                                ?.setPrimaryClip(ClipData.newPlainText(repositoryUrl,repositoryUrl))
                            if(Build.VERSION.SDK_INT<=Build.VERSION_CODES.S_V2)
                                Toast.makeText(context,uiText("Ссылка скопирована"),Toast.LENGTH_SHORT).show()
                        }
                    ).semantics { contentDescription=uiText("Открыть ссылку на GitHub") }
                )
            }
            TextButton(enabled=update.repository.isNotBlank() && !update.checking,onClick=onCheck,
                modifier=Modifier.heightIn(min=48.dp)) { Text(uiText(if(update.checking) "Проверка…" else "Проверить обновления")) }
            if(update.message.isNotEmpty()) Text(update.message,style=MaterialTheme.typography.bodyMedium,
                modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
            update.available?.let { Text(uiText("Ссылка на новую версию доступна в плашке главного экрана."),style=MaterialTheme.typography.bodySmall) }
            Text(uiText(if(BuildConfig.PREVIEW_SAMPLES) "Готовые образцы до установки доступны из настроенного GitHub-релиза. После установки прослушивание использует TTS и параметры голоса."
                 else "Готовые образцы до установки временно отключены до публикации WAV manifest. После установки прослушивание использует TTS и параметры голоса."),
                style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant)
            Text(uiText("Иностранные вставки"),style=MaterialTheme.typography.titleMedium,modifier=Modifier.semantics { heading() })
            Text(uiText("Если дополнительный голос установлен и выбран, используется он. Если его нет или письменность неоднозначна, чтение пробует основной голос. При отказе обоих голосов произносится предупреждение о неподдерживаемом фрагменте. Это не перевод и не гарантированное произношение иностранного языка."),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick=onShare,modifier=Modifier.heightIn(min=48.dp)) { Text(uiText("Поделиться диагностикой")) }
            Text(uiText("Без текста чтения и голосовых файлов."),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        } },confirmButton={ TextButton(onClick=onDismiss,modifier=Modifier.heightIn(min=48.dp)) { Text(uiText("Закрыть")) } },
        dismissButton={})
}

@Composable private fun SettingsActions(profile: Profile,installed: Boolean,playback: PreviewState,busy: Boolean,textValid: Boolean,preview: VoicePreview,
                                       sampleConfigured: Boolean,onReset: ()->Unit,onDelete: ()->Unit) {
    val listen: @Composable (Modifier)->Unit={ modifier ->
        val stopping=playback.busy && playback.profileId==profile.id
        val listenDescription=when {
            !stopping && installed -> "Прослушать ${Profiles.actionName(profile)}"
            !stopping -> "Прослушать предзаписанный образец ${Profiles.actionName(profile)} без установки"
            playback.playing && playback.paused -> "Продолжить прослушивание ${Profiles.actionName(profile)}"
            playback.playing -> "Поставить на паузу ${Profiles.actionName(profile)}"
            else -> "Отменить подготовку ${Profiles.actionName(profile)}"
        }
        FilledTonalButton(enabled=stopping || (!busy && if(installed) textValid else sampleConfigured && VoiceSampleRules.eligible(profile)),
            onClick={ if(stopping) { if(playback.playing) preview.togglePause() else preview.stop() } else if(installed) preview.start(profile) else preview.sample(profile) },shape=actionShape,
            modifier=modifier.heightIn(min=48.dp).semantics { contentDescription=listenDescription }) {
            if(stopping && playback.playing) AppGlyph(if(playback.paused) Glyph.Play else Glyph.Pause)
            else if(stopping) CircularProgressIndicator(Modifier.size(20.dp),strokeWidth=2.dp)
            else AppGlyph(Glyph.Play)
            val listenLabel = if(stopping) when {
                playback.exporting -> playback.stopAction
                playback.playing && playback.paused -> "Продолжить"
                playback.playing -> "Пауза"
                else -> "Отменить"
            } else if(installed) "Прослушать" else "Образец голоса"
            Spacer(Modifier.width(8.dp));Text(uiText(listenLabel))
        }
    }
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        listen(Modifier.fillMaxWidth())
        if(!installed) Text(uiText(if(sampleConfigured) "До установки воспроизводится готовая запись, без вашего текста и настроек. После установки используется локальный TTS."
            else "Готовые образцы временно отключены до публикации WAV manifest. После публикации они будут доступны до установки."),
            style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(enabled=!busy,onClick=onReset,shape=actionShape,modifier=Modifier.heightIn(min=48.dp).semantics { contentDescription=uiText("Сбросить настройки ${CatalogLanguages.display(profile.locale)}") }) {
            AppGlyph(Glyph.Reset,tint=MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.width(8.dp));Text(uiText("Сбросить настройки"),color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if(installed && profile.backend.hasRemovableData) TextButton(enabled=!busy,onClick=onDelete,shape=actionShape,
            modifier=Modifier.heightIn(min=48.dp).semantics { contentDescription=removalContentDescription(profile) }) {
            AppGlyph(Glyph.Delete,tint=MaterialTheme.colorScheme.onSurfaceVariant);Spacer(Modifier.width(8.dp));Text(removalActionLabel(profile),color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable private fun DownloadButton(profile: Profile,download: DownloadState,busy: Boolean,downloads: VoiceDownloads,modifier: Modifier=Modifier) {
    val bundled=profile.backend.usesBundledData && BuildConfig.PRIVATE_RESEARCH && BuildConfig.SIRI_RESEARCH
    val remote=profile.backend.usesRemoteData && RemotePackageCatalog.spec(LocalContext.current,profile)!=null
    if(!profile.backend.usesDatPackage && !bundled && !remote) {
        OutlinedButton(enabled=false,onClick={},modifier=modifier.heightIn(min=48.dp)) { Text(uiText("Пакет ещё не подключён")) }
        return
    }
    val retry=download.profileId==profile.id && download.phase.startsWith("Ошибка")
    val cancel=download.busy && download.profileId==profile.id
    val blocked=download.blocks(profile)
    Button(enabled=downloadButtonEnabled(profile,download,busy),onClick={ if(cancel) downloads.cancel() else downloads.start(profile) },shape=actionShape,modifier=modifier.heightIn(min=48.dp).semantics {
        contentDescription=if(blocked) DownloadMessages.unavailableVoiceLabel(profile)
            else if(cancel && download.cancelRequested) "Отменяем ${if(bundled) "подготовку" else "загрузку"} ${Profiles.actionName(profile)}. Дождитесь завершения текущей операции"
            else if(bundled) "${downloadButtonLabel(profile,download)} ${Profiles.actionName(profile)}${if(cancel) "" else " из данных APK, без загрузки из сети"}"
            else if(cancel) "Отменить загрузку ${Profiles.actionName(profile)}" else if(retry) "Повторить загрузку ${Profiles.actionName(profile)}" else "Скачать ${Profiles.actionName(profile)} из remote package"
    }) {
        AppGlyph(if(cancel) Glyph.Close else if(retry) Glyph.Retry else Glyph.Download);Spacer(Modifier.width(8.dp));Text(downloadButtonLabel(profile,download))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable private fun SettingSlider(title: String,value: Int,range: IntRange,enabled: Boolean,onCommit: (Int)->Unit) {
    var draft by remember(value) { mutableFloatStateOf(value.toFloat()) }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical=12.dp)) {
        val inline=maxWidth>=640.dp*LocalDensity.current.fontScale
        val slider: @Composable (Modifier)->Unit={ modifier ->
            // A functional track needs stronger contrast than decorative
            // dividers, especially for users with low vision.
            val track=MaterialTheme.colorScheme.outline
            val active=MaterialTheme.colorScheme.primary
            Slider(value=draft,onValueChange={ draft=((it/5).roundToInt()*5f).coerceIn(range.first.toFloat(),range.last.toFloat()) },
                onValueChangeFinished={ onCommit(draft.roundToInt()) },enabled=enabled,valueRange=range.first.toFloat()..range.last.toFloat(),
                colors=SliderDefaults.colors(thumbColor=active,activeTrackColor=active,inactiveTrackColor=track),
                thumb={
                    // Keep the visual thumb small, not its touch/reader target.
                    Box(Modifier.size(48.dp),contentAlignment=Alignment.Center) {
                        Surface(Modifier.size(20.dp),shape=CircleShape,color=if(isSystemInDarkTheme()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant),shadowElevation=1.dp) {}
                    }
                },
                track={ Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                    val fraction=(draft-range.first)/(range.last-range.first)
                    drawLine(track,Offset(0f,size.height/2),Offset(size.width,size.height/2),strokeWidth=size.height,cap=StrokeCap.Round)
                    drawLine(if(enabled) active else track,Offset(0f,size.height/2),Offset(size.width*fraction,size.height/2),strokeWidth=size.height,cap=StrokeCap.Round)
                } },modifier=modifier.heightIn(min=48.dp).semantics { contentDescription=uiText(title);stateDescription="${draft.roundToInt()} ${uiText("процентов")}" })
        }
        val decrease: @Composable ()->Unit={ IconAction(Glyph.Minus,uiText("Уменьшить $title на 5 процентов"),enabled=enabled && value>range.first,onClick={ onCommit((value-5).coerceIn(range)) },tint=MaterialTheme.colorScheme.onSurfaceVariant) }
        val increase: @Composable ()->Unit={ IconAction(Glyph.Plus,uiText("Увеличить $title на 5 процентов"),enabled=enabled && value<range.last,onClick={ onCommit((value+5).coerceIn(range)) },tint=MaterialTheme.colorScheme.onSurfaceVariant) }
        if(inline) Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(uiText(title),style=MaterialTheme.typography.bodyLarge,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.width(136.dp))
            decrease();slider(Modifier.weight(1f));increase()
            Text(uiText("${draft.roundToInt()}%"),style=MaterialTheme.typography.bodyMedium,modifier=Modifier.width(56.dp))
        } else Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Text(uiText(title),style=MaterialTheme.typography.bodyLarge,modifier=Modifier.weight(1f))
                Text(uiText("${draft.roundToInt()}%"),style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                decrease();slider(Modifier.weight(1f));increase()
            }
        }
    }
}

@Composable private fun ProfileOperationStatus(profile: Profile,download: DownloadState,playback: PreviewState) {
    val downloading=download.profileId==profile.id && (download.busy || download.phase.startsWith("Ошибка"))
    val playing=playback.profileId==profile.id && playback.phase.startsWith("Ошибка")
    if(!downloading && !playing) return
    val error=(downloading && download.phase.startsWith("Ошибка")) || (playing && playback.phase.startsWith("Ошибка"))
    Surface(Modifier.fillMaxWidth().padding(top=12.dp),shape=panelShape,
        color=if(error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            if(downloading) {
                Text(uiText("${profile.name} · ${profile.quality}: ${download.phase}"),
                    style=MaterialTheme.typography.bodyMedium,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
                if(download.busy) {
                    if(download.total>0) LinearProgressIndicator(progress={ (download.received.toFloat()/download.total).coerceIn(0f,1f) },modifier=Modifier.fillMaxWidth())
                    else LinearProgressIndicator(modifier=Modifier.fillMaxWidth())
                    // The server may not expose a length while the first
                    // response/range is being negotiated.  Do not render the
                    // misleading "0.0 МБ из 0.0 МБ" state; say explicitly
                    // whether bytes have arrived while retaining the
                    // determinate total once it is known.
                    Text(transferProgressLabel(download.received,download.total),style=MaterialTheme.typography.bodySmall,
                        modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
                }
            }
            if(playing) Text(playback.phase,style=MaterialTheme.typography.bodySmall,modifier=Modifier.semantics { liveRegion=LiveRegionMode.Polite })
        }
    }
}

/** Small code-native icons: no bitmap assets or additional icon dependency.
 * The parent action provides the full accessible name; decorative glyphs are silent. */
private enum class Glyph { Back,Next,Check,Play,Pause,Stop,Download,Delete,Share,Settings,Search,Close,Minus,Plus,Reset,Retry }
@Composable private fun LoadingAction(label: String,onClick: ()->Unit) {
    IconButton(onClick=onClick,modifier=Modifier.size(48.dp).semantics { contentDescription=label }) {
        CircularProgressIndicator(Modifier.size(22.dp),strokeWidth=2.dp)
    }
}
@Composable private fun IconAction(glyph: Glyph,label: String,enabled: Boolean=true,onClick: ()->Unit,tint: Color=MaterialTheme.colorScheme.primary,modifier: Modifier=Modifier) {
    IconButton(onClick=onClick,enabled=enabled,modifier=modifier.size(48.dp).semantics { contentDescription=label }) {
        AppGlyph(glyph,tint=if(enabled) tint else MaterialTheme.colorScheme.onSurface.copy(alpha=.38f))
    }
}
@Composable private fun AppGlyph(glyph: Glyph,tint: Color=LocalContentColor.current,modifier: Modifier=Modifier) {
    Canvas(modifier.size(22.dp).clearAndSetSemantics {}) {
        val unit=size.width/24f
        val stroke=1.8f*unit
        fun point(x: Float,y: Float)=Offset(x*unit,y*unit)
        fun line(x1: Float,y1: Float,x2: Float,y2: Float)=drawLine(tint,point(x1,y1),point(x2,y2),strokeWidth=stroke,cap=StrokeCap.Round)
        fun path(vararg pairs: Pair<Float,Float>,close: Boolean=false,fill: Boolean=false) {
            val p=Path();pairs.forEachIndexed { i,(x,y) -> if(i==0) p.moveTo(x*unit,y*unit) else p.lineTo(x*unit,y*unit) };if(close) p.close()
            if(fill) drawPath(p,tint) else drawPath(p,tint,style=Stroke(stroke,cap=StrokeCap.Round))
        }
        when(glyph) {
            Glyph.Back -> path(15f to 5f,8f to 12f,15f to 19f)
            Glyph.Next -> path(9f to 5f,16f to 12f,9f to 19f)
            Glyph.Check -> path(5f to 12f,10f to 17f,19f to 7f)
            Glyph.Play -> path(8f to 5f,19f to 12f,8f to 19f,close=true,fill=true)
            Glyph.Pause -> { drawRoundRect(tint,point(6f,5f),androidx.compose.ui.geometry.Size(4f*unit,14f*unit),androidx.compose.ui.geometry.CornerRadius(unit,unit)); drawRoundRect(tint,point(14f,5f),androidx.compose.ui.geometry.Size(4f*unit,14f*unit),androidx.compose.ui.geometry.CornerRadius(unit,unit)) }
            Glyph.Stop -> drawRoundRect(tint,point(6f,6f),androidx.compose.ui.geometry.Size(12f*unit,12f*unit),androidx.compose.ui.geometry.CornerRadius(unit,unit))
            Glyph.Download -> { line(12f,3f,12f,14f);path(7f to 10f,12f to 15f,17f to 10f);path(4f to 16f,4f to 20f,20f to 20f,20f to 16f) }
            Glyph.Delete -> { line(4f,6f,20f,6f);path(8f to 6f,8f to 3f,16f to 3f,16f to 6f);path(6f to 6f,7f to 21f,17f to 21f,18f to 6f);line(10f,10f,10f,17f);line(14f,10f,14f,17f) }
            // ACTION_SEND opens Android's share sheet, not an upload.
            Glyph.Share -> {
                line(7f,11f,17f,6f);line(7f,13f,17f,18f)
                listOf(5f to 12f,19f to 5f,19f to 19f).forEach { (x,y) ->
                    drawCircle(tint,2.5f*unit,point(x,y),style=Stroke(stroke))
                }
            }
            Glyph.Settings -> {
                val gear=Path()
                repeat(8) { tooth ->
                    listOf(-15f to 7f,-10f to 9f,10f to 9f,15f to 7f).forEachIndexed { edge,(degrees,radius) ->
                        val angle=(tooth*45+degrees)*Math.PI/180
                        val x=(12+radius*kotlin.math.cos(angle)).toFloat()*unit
                        val y=(12+radius*kotlin.math.sin(angle)).toFloat()*unit
                        if(tooth==0 && edge==0) gear.moveTo(x,y) else gear.lineTo(x,y)
                    }
                }
                gear.close();drawPath(gear,tint,style=Stroke(stroke))
                drawCircle(tint,3f*unit,point(12f,12f),style=Stroke(stroke))
            }
            Glyph.Search -> { drawCircle(tint,6.5f*unit,point(10.5f,10.5f),style=Stroke(stroke));line(16f,16f,21f,21f) }
            Glyph.Close -> { line(6f,6f,18f,18f);line(18f,6f,6f,18f) }
            Glyph.Minus -> line(6f,12f,18f,12f)
            Glyph.Plus -> { line(6f,12f,18f,12f);line(12f,6f,12f,18f) }
            Glyph.Reset -> {
                val arc=Path().apply {
                    moveTo(4f*unit,10f*unit)
                    cubicTo(5f*unit,5f*unit,11f*unit,2f*unit,16f*unit,5f*unit)
                    cubicTo(21f*unit,8f*unit,21f*unit,16f*unit,16f*unit,19f*unit)
                    cubicTo(11f*unit,22f*unit,5f*unit,19f*unit,4f*unit,15f*unit)
                }
                drawPath(arc,tint,style=Stroke(stroke,cap=StrokeCap.Round))
                path(4f to 4f,4f to 10f,10f to 10f)
            }
            Glyph.Retry -> {
                val arc=Path().apply {
                    moveTo(20f*unit,10f*unit)
                    cubicTo(19f*unit,5f*unit,13f*unit,2f*unit,8f*unit,5f*unit)
                    cubicTo(3f*unit,8f*unit,3f*unit,16f*unit,8f*unit,19f*unit)
                    cubicTo(13f*unit,22f*unit,19f*unit,19f*unit,20f*unit,15f*unit)
                }
                drawPath(arc,tint,style=Stroke(stroke,cap=StrokeCap.Round))
                path(20f to 4f,20f to 10f,14f to 10f)
            }
        }
    }
}
