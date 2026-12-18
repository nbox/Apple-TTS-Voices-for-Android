# Матрица готовности к первому prerelease

> **Актуализация 2026-12-18:** real model manifest и Release `model-pack-1.0.0` опубликованы; 29/29 assets доступны, coverage 243/243. Synthetic-manifest блокер снят. Для preview-enabled prerelease нужно разделить model/preview repository и подготовить полный WAV manifest 243/243.


| Требование | Авторитетное свидетельство | Статус |
|---|---|---|
| Список языков и поиск | `VoiceScreens.kt`, `BASELINE_ACCEPTANCE.ru.md` | Готово в коде; физический UI-прогон не выполнен |
| Экран языка и параметры | `VoiceScreens.kt`, `LanguageSettingsStore` | Готово в коде; физический UI-прогон не выполнен |
| Скачивание, resume, SHA, установка и удаление | `VoiceDownloads.kt`, `VoiceStore.kt`, unit-тесты, CDN probe reports | Код и transport-путь проверены; 215 official CDN HEAD + 8 полных ZIP + один реальный Range resume; research GitHub download и device install не подтверждены |
| Список моделей, группы, размер, версия, Experimental | `VoiceScreens.kt`, каталог 243 профилей | Готово в коде |
| Mixed RU+EN, fallback и skip неподдерживаемых фрагментов | `NativeBackend.kt`, `ScriptRouterTest.kt` | Маршрутизация есть; skip-UX и физический прогон ещё не приняты |
| Research online packages | `RemotePackageCatalog.kt`, manifest validator | Реальный release проверен: В manifest входят 28 research-профилей + Maui common; официальные Vocalizer/Maui используют pinned Apple CDN metadata |
| Maui common для Maui/Siri | `MauiCommonSpecs`, `VoiceStore`, `VoiceDownloads` | Реализовано и проверено hash-тестами |
| Slim ARM64 APK без model assets | `dist/build-report.json` | Подтверждено локально |
| WAV preview | `VoiceSamples.kt`, `VoiceSampleRules`, `validate_sample_manifest.py` | 243/243 локальных кандидата REVIEW_REQUIRED; READY manifest ещё не готов |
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
