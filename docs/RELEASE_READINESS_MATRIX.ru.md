# Матрица готовности к первому prerelease

> **Актуализация 2026-12-19:** real model manifest и Release `model-pack-1.0.0` опубликованы; 29/29 assets доступны. Synthetic-manifest блокер снят. READY WAV manifest 243/243 опубликован в отдельном previewRepository; APK собран. Остался физический ARM64 device acceptance.


| Требование | Авторитетное свидетельство | Статус |
|---|---|---|
| Список языков и поиск | `VoiceScreens.kt`, `BASELINE_ACCEPTANCE.ru.md` | Готово в коде; физический UI-прогон не выполнен |
| Экран языка и параметры | `VoiceScreens.kt`, `LanguageSettingsStore` | Готово в коде; физический UI-прогон не выполнен |
| Скачивание, resume, SHA, установка и удаление | `VoiceDownloads.kt`, `VoiceStore.kt`, unit-тесты, CDN probe reports | Код и transport-путь проверены; 215 official CDN HEAD + 8 полных ZIP + один реальный Range resume; Siri Simone и Eloquence Reed скачаны, установлены и синтезированы на ARM64 AVD; resume и полный physical matrix остаются открытыми |
| Список моделей, группы, размер, версия, Experimental | `VoiceScreens.kt`, каталог 243 профилей | Готово в коде |
| Mixed RU+EN, fallback и skip неподдерживаемых фрагментов | `NativeBackend.kt`, `ScriptRouterTest.kt` | Маршрутизация есть; skip-UX и физический прогон ещё не приняты |
| Research online packages | `RemotePackageCatalog.kt`, manifest validator, `backend-coverage-audit.json` | Реальный release проверен: в manifest входят 28 research-профилей + Maui common; официальные Vocalizer/Maui используют pinned Apple CDN metadata; Maui Karen 3.0.0, Siri Simone 1276 и Eloquence Reed дополнительно скачаны, установлены и синтезированы на текущем 16 KiB ARM64 AVD; backend-аудит намеренно подтверждает только representative-профили |
| Maui common для Maui/Siri | `MauiCommonSpecs`, `VoiceStore`, `VoiceDownloads` | Реализовано; Maui Karen 3.0.0 и Siri Simone 1276 скачаны, установлены и синтезированы на текущем 16 KiB ARM64 AVD после canonical-path fix |
| Slim ARM64 APK без model assets | `dist/build-report.json` | Подтверждено локально |
| WAV preview | `VoiceSamples.kt`, `VoiceSampleRules`, `validate_sample_manifest.py` | READY manifest 243/243 опубликован в `nbox/Apple-TTS-Voices-for-Android`; sample revision `1bff829f99341735547d0e131390cec215c92100`; 243 URL HEAD/Content-Length и полное скачивание с SHA-256 совпали; все 243 файла декодируются как mono PCM S16LE 22050 Hz; spinner/playback, pause/resume и переключение между двумя образцами проверены на текущем APK на 4 KiB AVD; текущий APK также установлен/запущен на 16 KiB ARM64 AVD, где preview дошёл до pause-state без fatal/linker error; physical acceptance ещё не выполнена |
| Production signing | Gradle signing configuration | Не настроено; есть только test-key |
| Физическая ARM64-приёмка | `DEVICE_ACCEPTANCE.ru.md`, ADB | Не выполнена: устройство/AVD недоступны |
| Публичная публикация | `GITHUB_RELEASE_HANDOFF.md` | Не выполнена |

| Metadata online coverage | `tools/audit_delivery_coverage.py`, `scratch/delivery-coverage-2026-12-17.json` | 243/243 записей имеют URL, размер и SHA-256; device acceptance не выполнена |

## Правило выпуска

Только после закрытия всех строк, отмеченных как внешние gates, разрешён
`./build --online --preview-samples --publishable`. Обычный `--online` остаётся
технической проверкой transport/package path и не является разрешением на
публикацию.

### Дополнительное сетевое evidence (2026-12-17)

`scratch/official-cdn-probe-2026-12-17.json` содержит bounded HTTPS HEAD-проверку
всех 215 профилей с `official_archive`: HTTP 200 и совпадающий Content-Length
подтверждены для 215/215; модельные байты не скачивались. Это подтверждает
доступность pinned Apple CDN, но не заменяет физическую установку и synthesis.

Дополнительно восемь небольших официальных ZIP полностью скачаны и совпали по
размеру и SHA-256 (`scratch/official-download-probe-2026-12-17.json`). Для
`milena-compact-1.0.5` подтверждена двухчастная HTTP Range-загрузка, сборка
полного архива и совпадение SHA-256 (`scratch/official-resume-probe-2026-12-17.json`).

## Preview publication evidence (2026-12-18)

- Репозиторий: `nbox/Apple-TTS-Voices-for-Android`.
- READY manifest: 243/243 записей, pinned sample revision `1bff829f99341735547d0e131390cec215c92100`; последующий HEAD `d5f5d43dd2ff3c8430751f5e2a0bb66d78ecf820` добавил provenance-поля.
- HEAD-проверка: 243/243 HTTP 200 и совпадающий Content-Length.
- Публичное дерево прошло `tools/check_public_tree.py`; host paths, keys и recovery evidence не публиковались.
- APK: `dist/LocalVoices-0.90.0-prerelease-arm64.apk`, SHA-256 `4c9476e84590fc6db5ceada75afab2626daf1664ddd9e595243a81f03859f9a4`; arm64-only, model/WAV assets отсутствуют, manifest assets присутствуют, 301 unit tests, 16 KiB alignment.
- Физическое устройство не подключено; device acceptance не заявляется.

## Полный AVD WAV playback audit

Отдельный последовательный аудит `full-avd-wav-playback-audit-combined.json`
подтвердил 243/243 уникальных профиля: каждый WAV скачан, проверен по SHA-256,
декодирован Android MediaPlayer и воспроизведён до конца на ARM64 AVD 16 KiB.
21 ошибки первой попытки были сетевыми timeout/DNS и успешно закрыты retry-запуском.
Это не заменяет обязательную проверку на физическом ARM64-устройстве.
