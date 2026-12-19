# Журнал device acceptance technical prerelease

Статус: **PENDING — требуется физическое ARM64-устройство**.

## Кандидат

- APK: `dist/LocalVoices-0.90.0-prerelease-arm64.apk`
- SHA-256: `2f7a890312136a357874dc8285da155522e9488876446c5b116d93eccbb09bee`
- versionName: `0.90.0-prerelease`
- versionCode: `272`
- package: `org.ttsresearch.localvoices`
- ABI: `arm64-v8a`
- modelRepository: `nbox/Apple-tts-voices-Android-models`, Release `model-pack-1.0.0`
- previewRepository: `nbox/Apple-TTS-Voices-for-Android`
- preview sample revision: `1bff829f99341735547d0e131390cec215c92100`

## Предварительные проверки

| Проверка | Результат |
|---|---|
| Каталог | PASS — 243 профиля, 67 локалей |
| Model manifest | PASS — 28 пакетов + Maui common, 29/29 Release assets reachable |
| WAV manifest | PASS — READY, 243/243 |
| WAV URL/Content-Length | PASS — 243/243 |
| WAV private-data audit | PASS — абсолютные host paths, ключи и credentials не обнаружены |
| Unit tests | PASS — 301 |
| APK arm64-only | PASS |
| Model/WAV assets inside APK | PASS — отсутствуют |
| Manifest assets inside APK | PASS |
| Signature / 16 KiB alignment | PASS |
| Physical ARM64 device | PENDING |

## Уже выполнено на AVD (не заменяет физический телефон)

- `LocalVoices_API35_ARM64`, Android 15/API 35, arm64-v8a, 4096-byte pages: WAV
  preview, spinner/playback, Samantha download/install/native synthesis/delete/reinstall,
  Paya + Maui common, Milena install, controls и mixed RU+Latin.
- Ранее собранный preview-кандидат SHA-256
  `57c5126719502b59f49d1a431b413cb914b7368f7887e732299d3fbd9a92ac97` на
  `LocalVoices_API35_ARM64_16K`, arm64-v8a, 16384-byte pages: clean install,
  Compose UI и GitHub WAV preview без fatal/linker error. Для текущего APK
  SHA-256 `2f7a890312136a357874dc8285da155522e9488876446c5b116d93eccbb09bee`
  также установлен и запущен на том же 16 KiB AVD: page size 16384, MainActivity
  и GitHub WAV preview дошли до pause-state, затем вернулись к Play после
  завершения, без app fatal/linker error.
- Полная техническая проверка WAV: все 243 опубликованных файла скачаны по
  pinned URL, размер и SHA-256 совпали с manifest; все 243 декодируются как
  mono PCM S16LE 22050 Hz RIFF/WAVE без ошибок.
- На актуальном APK проверено переключение preview: во время воспроизведения
  первого образца второй образец запускается из своей строки, первый player
  заменяется, интерфейс не блокируется. Для активного образца отображается
  pause, а не постоянный текст загрузки; после завершения возвращается play.
- Eloquence Reed (`eloquence-reed-enu-6.1`) скачан из remote package и успешно
  выполнил native synthesis на ARM64 AVD; PCM 69 509 байт, evidence в
  `experiments/preview-device-acceptance-20261218T1625Z/eloquence-reed-logcat.txt`.
- На актуальном APK Siri Simone 1276 (`siri-simone-neural-1276`) скачана из
  GitHub Release, Maui common активирован после исправления canonical-path
  проверки, native synthesis выполнен; evidence в
  `experiments/preview-device-acceptance-20261218T1625Z/siri-simone-fixed-logcat.txt`.
- На актуальном APK OpenEVV English (`openevv-enu-source-d3bd41d`) скачан из
  GitHub Release и выполнил native synthesis на ARM64 AVD; PCM 31 977 samples,
  evidence в `experiments/preview-device-acceptance-20261218T1625Z/openevv-english-logcat.txt`.
- Актуальный APK повторно установлен и запущен на чистом 16 KiB ARM64 AVD;
  page size 16384, без app fatal/linker error; evidence: `latest-16k-launch.png`.
- На текущем APK в 16 KiB AVD экспериментальный Maui Karen 3.0.0 скачан из
  реального GitHub Release, установлен (150.0 МБ), выбран и выполнил native
  synthesis/playback; UI вернулся к «Прослушать», fatal/linker ошибок нет.
- На текущем APK в 16 KiB AVD Siri Simone 1276 скачана из remote GitHub Release,
  установлена, выбрана и выполнила native synthesis/playback; после завершения
  UI вернулся к «Прослушать», fatal/linker ошибок нет.
- На текущем APK в 16 KiB AVD Eloquence Reed скачан из remote GitHub Release,
  установлен, выбран и выполнил native synthesis/playback (native 11025 Hz →
  service 22050 Hz); UI вернулся к «Прослушать», fatal/linker ошибок нет.
- OpenEVV French (`openevv-frfr-source-d3bd41d`) также проверен в финальном APK: WAV скачан по pinned URL, SHA совпал, MediaPlayer завершил воспроизведение (5732 мс). Диагностика: `files/diagnostics/preview-last.json`.
- Сводка фактического backend coverage сохранена в
  `experiments/preview-device-acceptance-20261218T1625Z/backend-coverage-audit.json`.
  Она намеренно перечисляет только доказанные representative-профили и не
  экстраполирует их на остальные профили каталога.
- Подробный JSON-журнал: `experiments/preview-device-acceptance-20261218T1625Z/acceptance.json`.

Полный результат playback-аудита: `docs/voices/full-avd-wav-playback-audit-combined.json` — 243/243 PASS.

Передано владельцу: физическое ARM64-устройство и итоговая ручная проверка.
На AVD остаются непроверенными полный backend/profile matrix и interruption-based resume.

## Строки ручной проверки

Добавляйте строки в формате:

```text
timestamp=<ISO-8601>; device=<model>; android=<build>; apk_sha256=<sha>;
profile=<profile-id>; backend=<backend>; scenario=<download|resume|install|
synthesis|delete|reinstall|preview|mixed>; result=<PASS|FAIL>;
evidence=<path-or-screenshot>; notes=<short>
```

До появления физического устройства этот файл не является подтверждением
device acceptance и не разрешает production signing или public release APK.

## Полный AVD playback audit (2026-12-19)

- `full-avd-wav-playback-audit-combined.json`: **243/243 PASS** на ARM64 AVD
  `emulator-5558` (Android 15/API 35, page size 16384).
- 222 профиля прошли в первом последовательном запуске; 21 первоначальная
  ошибка была подтверждена как timeout/DNS transport failure и все 21 успешно
  прошли повторную загрузку, SHA-проверку и MediaPlayer playback.
- Ошибок RIFF/WAVE, декодирования или формата не обнаружено.
