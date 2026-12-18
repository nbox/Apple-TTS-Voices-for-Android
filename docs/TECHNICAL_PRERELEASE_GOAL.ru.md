# Цель текущего чата: technical prerelease APK

Подготовить и проверить один полноценный technical prerelease APK приложения
**Apple TTS Voices for Android** для ручного тестирования на физическом ARM64
Android-устройстве.

## План кандидата

Кандидат должен быть максимально близок к release. Сначала допускается
technical prerelease без WAV только для проверки загрузки и синтеза. Целевой
кандидат для ручной проверки — **preview-enabled prerelease** с полным набором
243 WAV из основного репозитория приложения. Единственное отличие от будущего
production release после этой проверки — production signing и публикационный
процесс.

Полный порядок подготовки WAV зафиксирован в
[WAV_PREVIEW_RELEASE_PLAN.ru.md](WAV_PREVIEW_RELEASE_PLAN.ru.md).

Текущий preview manifest уже опубликован и проверен: `READY`, 243/243,
`https://github.com/nbox/Apple-TTS-Voices-for-Android`.

## Обязательные свойства APK

- slim ARM64 APK без голосовых моделей внутри;
- каталог 243 профилей в 67 локалях;
- 215 официальных профилей через Apple CDN;
- 28 research-профилей через GitHub Release `model-pack-1.0.0`;
- отдельный `maui-common` package;
- manifest с реальными URL, размером и SHA-256;
- download, Range/resume, проверка SHA-256, установка, удаление и повторная установка;
- все Experimental-профили доступны и имеют плашку `Experimental`;
- custom text, reset, playback, скорость, высота и громкость;
- mixed RU+EN routing и fallback для Latin-фрагментов;
- пропуск recoverable неподдерживаемых символов без падения;
- сохранение выбранного голоса и параметров после restart;
- WAV preview подключён только после проверки полного manifest `243/243`.

## Порядок работы

1. Реализовать и проверить разделение `modelRepository` и `previewRepository`.
2. ~~Подготовить и проверить полный WAV manifest `243/243`~~ — выполнено;
   удалённая revision повторно проверена при сборке кандидата.
3. Собрать preview-enabled APK с реальным model manifest и отдельным
   `PREVIEW_REPOSITORY`:
   `REMOTE_MANIFEST=/path/to/Apple-tts-voices-Android-models/manifest.json PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android ./build --online --device-candidate --preview-samples`
4. Проверить APK inspection, arm64-only, отсутствие model assets и размер.
5. Установить APK на физическое ARM64-устройство.
6. Проверить download/install/synthesis/delete/reinstall для профилей всех backend.
7. Проверить resume, cold restart, параметры, WAV preview и mixed RU+EN/fallback.
8. Сохранить журнал `PASS/FAIL` с APK SHA, устройством и profile ID.
9. Исправить только обнаруженные дефекты и повторить acceptance. В ходе AVD-
   проверки исправлена ошибка сопоставления transport-версий remote research
   пакетов: теперь `tara-1029`, `eci-enu-6.1` и аналогичные tokens передаются
   в loader без преобразования в UI-формат. После исправления Paya Enhanced
   успешно скачан с Apple CDN, проверен SHA/payload и синтезирован; Maui common
   обнаружен через реальный manifest.

## Не делать в рамках этой цели

- не подключать WAV preview до готовности полного `243/243` manifest;
- не заниматься production signing до ручного одобрения preview-enabled APK;
- не менять архитектуру без device blocker;
- не объявлять APK стабильным release до device acceptance.

## Критерий завершения

Цель закрыта, когда preview-enabled APK установлен на физическом ARM64-
устройстве, обязательные сценарии пройдены и сохранён журнал результатов.
WAV manifest и APK уже подготовлены; device acceptance остаётся открытым.
После него остаются только production signing и public release APK.
