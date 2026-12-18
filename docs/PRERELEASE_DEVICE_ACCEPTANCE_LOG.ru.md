# Журнал device acceptance technical prerelease

Статус: **PENDING — требуется физическое ARM64-устройство**.

## Кандидат

- APK: `dist/LocalVoices-0.90.0-prerelease-arm64.apk`
- SHA-256: `13c3aa5fef41e641ab23b1510312e71ac2e6b140705964245a5911086fe02cf5`
- versionName: `0.90.0-prerelease`
- versionCode: `272`
- package: `org.ttsresearch.localvoices`
- ABI: `arm64-v8a`
- modelRepository: `nbox/Apple-tts-voices-Android-models`, Release `model-pack-1.0.0`
- previewRepository: `nbox/Apple-TTS-Voices-for-Android`
- preview sample revision: `16b5e49ccb82584861a7f7292b364c1083fb5165`

## Предварительные проверки

| Проверка | Результат |
|---|---|
| Каталог | PASS — 243 профиля, 67 локалей |
| Model manifest | PASS — 28 пакетов + Maui common, 29/29 Release assets reachable |
| WAV manifest | PASS — READY, 243/243 |
| WAV URL/Content-Length | PASS — 243/243 |
| WAV private-data audit | PASS — абсолютные host paths, ключи и credentials не обнаружены |
| Unit tests | PASS — 299 |
| APK arm64-only | PASS |
| Model/WAV assets inside APK | PASS — отсутствуют |
| Manifest assets inside APK | PASS |
| Signature / 16 KiB alignment | PASS |
| Physical ARM64 device | PENDING |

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
