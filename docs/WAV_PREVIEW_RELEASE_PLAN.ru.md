# План полного WAV-preview prerelease

Этот документ фиксирует новый порядок проверки: сначала готовится полный
каталог предзаписанных WAV, затем собирается локальный APK-кандидат с
включённым preview, и только после ручной проверки на физическом устройстве
выпускается production release.

## Репозитории

- **Модели:** `nbox/Apple-tts-voices-Android-models`, Release
  `model-pack-1.0.0`. В нём находятся 28 research ZIP и `maui-common`.
- **WAV preview:** основной репозиторий приложения. В нём должны находиться
  `docs/voices/<profile-id>.wav` и `docs/voices/sample-links.json`.

До preview-сборки приложение и release-проверки должны явно поддерживать два
разных источника: `modelRepository` для ZIP-моделей и `previewRepository` для
WAV. Нельзя проверять WAV manifest как будто он находится в репозитории ZIP.

## Текущее состояние WAV

- каталог: **243 профиля**;
- восстановлены и одобрены записи для **243/243 профилей**;
- основной репозиторий опубликован: `https://github.com/nbox/Apple-TTS-Voices-for-Android`;
- `docs/voices/sample-links.json` имеет статус `READY`, revision
  `16b5e49ccb82584861a7f7292b364c1083fb5165` и 243 записи `APPROVED`;
- удалённая проверка manifest и WAV URL подтверждена.

Локальные доказательства происхождения хранятся вне публичного checkout;
публичный результат — `docs/voices/sample-links.json` в
`nbox/Apple-TTS-Voices-for-Android`.

## Этапы

### 1. Получить полный набор

Для каждого из 243 профилей опубликован одобренный WAV с provenance в manifest.
При обнаружении дефекта запись заменяется новой immutable revision; частичный
набор не публикуется как `READY`.

### 2. Проверить WAV

Для каждого файла зафиксировать:

- точный `profile_id`, locale, quality и data version;
- Android backend и метод `ANDROID_SYSTEM_TTS_SYNTHESIZE_TO_FILE`;
- устройство, APK и текст, использованный для записи;
- RIFF/WAVE-заголовок;
- размер и SHA-256;
- успешное воспроизведение до конца.

Файл с неподтверждённым происхождением или несовпадающей версией профиля не
публикуется.

### 3. Опубликовать WAV

1. Скопировать проверенные файлы в основной репозиторий приложения.
2. Создать `docs/voices/sample-links.json` со статусом `READY`.
3. Для каждой записи указать raw GitHub URL, commit SHA, размер, SHA-256,
   backend, APK и устройство.
4. Проверить набор инструментом `tools/validate_sample_manifest.py`.
5. Проверить удалённые raw URL после push.

Критерий: `243/243`, все записи `APPROVED`, URLs и hashes проверены.

### 4. Подготовить preview-enabled prerelease

1. Подключить в приложении раздельные `modelRepository` и
   `previewRepository`.
2. Собрать локальный APK с реальным model manifest и WAV manifest:

```sh
REMOTE_MANIFEST=/path/to/Apple-tts-voices-Android-models/manifest.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --online --device-candidate --preview-samples
```

3. Убедиться, что APK slim ARM64 и не содержит моделей или WAV.
4. Проверить, что preview скачивается только по нажатию и временный WAV
   удаляется после воспроизведения.

### 5. Ручная приёмка

На физическом ARM64-устройстве проверить preview для всех доступных профилей,
а для всех backend и классов качества — минимум по одному профилю. Отдельно
проверить загрузку модели, SHA, install, synthesis, delete, reinstall, restart,
скорость/высоту/громкость и mixed RU+EN routing.

Критерий: журнал `PASS/FAIL` с APK SHA, устройством, profile ID и ссылкой на
diagnostics. Любой дефект оставляет prerelease-кандидат открытым.

### 6. Финальный release

После ручного одобрения:

- исправить только найденные дефекты;
- повторить обязательные проверки;
- настроить production signing;
- собрать `--publishable` APK;
- опубликовать APK и checksum в основном репозитории.

## Что не делать до ручной проверки

- не объявлять WAV-каталог готовым при наличии менее 243 записей;
- не смешивать repository URL моделей и repository URL preview;
- не включать test-key APK в production release;
- не добавлять новые hardening-механизмы без фактического device blocker.
