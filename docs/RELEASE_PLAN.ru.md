# План доведения Local Voices до предрелизного состояния

> **Снимок состояния на 2026-12-18.** Реальный manifest опубликован в репозитории `nbox/Apple-tts-voices-Android-models`, тег `model-pack-1.0.0`; доступны 28 research-пакетов и `maui-common` (29 Release assets). Проверка покрытия: 243/243 профиля имеют URL, размер и SHA-256; probe всех 29 assets прошёл. Целевой кандидат теперь — preview-enabled APK с WAV из основного репозитория приложения. До него остаются разделение `modelRepository`/`previewRepository`, полный WAV 243/243 и физическая ARM64-приёмка.


Эталон поведения — последний сохранившийся APK **0.80.3 Siri Numeric**.
Интерфейс не обязан совпадать пиксельно; обязательна описанная UX-логика.

Рабочее публичное название зафиксировано как **Apple TTS Voices for Android**;
рекомендуемый slug репозитория: **`apple-tts-voices-android`**;
исследовательские сборки показывают дополнительную пометку **Experimental**.
Проект неофициальный и не связан с Apple.
Векторный логотип подготовлен в [SVG](branding/apple-tts-voices-for-android.svg)
и подключён как Android launcher icon.

## Этапы и критерии завершения

### 1. Baseline UX

- список 67 локалей с поиском;
- экран локали: default voice, скорость, высота, громкость;
- скачивание/отмена/установка/удаление;
- пользовательский текст, сброс стандартного текста и воспроизведение;
- список моделей с группировкой, размером, версией и статусом; WAV-preview
  подключается в preview-enabled prerelease после утверждения полного WAV manifest;
- Experimental отображается отдельной плашкой;
- RU+EN работает, неизвестная локаль не приводит к падению.

**Готово**, когда unit-тесты и ручной UI-прогон подтверждают каждый пункт на
APK 0.80.3 и на новой сборке.

### 2. Online-доставка

- 243 профиля остаются в каталоге, но рабочими считаются только профили с
  подтверждёнными download + install + native synthesis; остальные не должны
  рекламироваться как проверенные;
- для всех подтверждённых research-профилей есть immutable URL удалённого
  хранилища,
  размер, SHA-256 и точный список payload;
- приложение скачивает, возобновляет Range-загрузку, проверяет архив, безопасно
  распаковывает, делает native probe и атомарно активирует пакет;
- удаление удаляет только выбранный профиль;
- OpenEVV JNI bridge загружается из установленного пакета, а не из APK.
- общие Maui-ресурсы (`clm.dat`, `clmnn.dat`, `msp.dat`, `sysdct.dat`) скачиваются
  отдельным проверяемым пакетом перед первым голосом Maui или Siri и не
  встраиваются в APK: Siri source/frontend также использует Maui JNI для
  подготовки текста.

**Готово**, когда валидатор принимает реальный `READY` manifest и каждая запись
имеет успешно проверенный архив. Это выполнено для model manifest; отдельный WAV manifest и раздельные repository settings ещё не закрыты.

### 3. Slim APK

- только `arm64-v8a`;
- APK не содержит voice/model assets (`.onnx`, `.dat`, `.hdr`, model `.bin`,
  voice ZIP) и OpenEVV bridge; служебный `DebugProbesKt.bin` Kotlin runtime не
  является модельным asset;
- в APK нет модельных assets, кроме runtime, UI и каталога;
- application ID, versionCode, release key утверждены владельцем.

**Готово**, когда clean release APK проходит APK inspection, signature и 16 KiB
alignment. Проверочный online APK уже собран с package ID
`org.ttsresearch.localvoices`, version `0.90.0-prerelease`: 32 MB, 28 research
packages в manifest, model assets и embedded OpenEVV bridge отсутствуют. Это
debug-проверка packaging path, не финальный подписанный релиз. Дополнительно
собран release-вариант под локальным test-key: 32 MB, APK v2 signature и
16-KiB zip alignment подтверждены. Публичный release key ещё не настроен.

### 4. Физическая приёмка

На ARM64 Android 8+ проверить каждый включённый профиль (пакетный прогон), а также
минимум по одному профилю каждого backend и каждого
класса качества: download, resume, SHA, install, native synthesis, playback,
cold restart, delete, reinstall. Отдельно проверить mixed RU+EN и fallback на
Latin-фрагмент без установленного DE.

**Готово**, когда сохранён журнал тестов с устройством, Android, profile ID,
результатом и логом ошибок. AVD и unit-тесты этот этап не закрывают.

### 5. Полный WAV preview и preview-enabled prerelease

- получить WAV для всех 243 профилей;
- загрузить WAV в основной репозиторий приложения;
- создать утверждённый `docs/voices/sample-links.json`;
- подключить `previewRepository` отдельно от model repository;
- собрать локальный preview-enabled prerelease и проверить preview до установки;
- после ручного одобрения перейти к production signing и stable release.

Исторические WAV уже инвентаризированы локальным инструментом
`tools/inventory_historical_previews.py`: найдены точные записи для 243 из 243 профилей.
Это только provenance-инвентарь, а не разрешение на публикацию; каждый файл ещё
нужно сопоставить с текущей версией профиля, скопировать в публичное дерево и
пропустить через `validate_sample_manifest.py`.
Инструмент `tools/stage_historical_previews.py` уже умеет безопасно подготовить
копии этих WAV в отдельном staging-каталоге для ручной проверки владельцем.

## Текущий статус

**Готово:** baseline зафиксирован; UX и mixed routing присутствуют; remote
manifest/validator/stager (включая проверку фактического содержимого ZIP),
общая Maui-доставка и slim packaging реализованы;
исправлена проверка GitHub Release URI (валидные пути с начальным `/` теперь принимаются), добавлен
регрессионный тест; 299 unit-тестов и lint проходят; online APK собран с
публичным application ID без модельных bytes и без embedded OpenEVV bridge.
После восстановления и ребейза инвентарь содержит точные WAV-кандидаты для
243/243 профилей; все они остаются REVIEW_REQUIRED до ручного одобрения.

**Осталось:** разделение model/preview repository в коде и build-gate, полный
WAV manifest 243/243, preview-enabled APK, физическая ARM64 приёмка, выбор
application ID/подписи/versionCode и финальная release-сборка. До закрытия этих пунктов нельзя объявлять проект
релизным.

### Правило mixed-text UX

Маршрутизация выполняется по письменности и установленным fallback-голосам.
Неподдерживаемый символ или фрагмент, от которого backend возвращает именно
recoverable text-refusal, пропускается без озвучивания технического сообщения и
без падения. Ошибка показывается пользователю только если не удалось получить
ни одного воспроизводимого фрагмента либо возникла инфраструктурная ошибка
(повреждённый архив, несовместимый ABI, сбой native session и т. п.).

### Фактическая проверка Apple CDN (2026-12-17)

Выполнена bounded HTTPS HEAD-проверка 215 официальных профилей из каталога:
215/215 вернули HTTP 200 и точный Content-Length. Отчёт:
`scratch/official-cdn-probe-2026-12-17.json`. Полное скачивание, SHA, распаковка
и native synthesis по-прежнему требуют device acceptance.

Восемь небольших официальных ZIP также полностью скачаны и совпали по размеру и
SHA-256 (`scratch/official-download-probe-2026-12-17.json`). Для
`milena-compact-1.0.5` отдельно подтверждена двухчастная HTTP Range-загрузка с
сборкой полного архива и совпадением SHA-256 (`scratch/official-resume-probe-2026-12-17.json`).
