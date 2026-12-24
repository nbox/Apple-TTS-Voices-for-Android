# Runbook device acceptance

## Подготовка

```sh
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \\
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \\
./build --online --device-candidate --preview-samples
```

Сохраните APK SHA-256 из build report. Убедитесь, что preview manifest имеет
243/243 `APPROVED` entries, а model manifest содержит 29 доступных assets.

## Минимальный прогон

- install и launch;
- список языков и поиск;
- preview до установки;
- download → SHA → install → local synthesis;
- пользовательский текст и controls;
- delete → reinstall;
- restart и сохранение выбранного голоса;
- mixed RU+EN routing;
- resume после прерывания загрузки;
- по одному профилю Vocalizer, Maui, Siri research, Eloquence и OpenEVV.

Каждый шаг получает `PASS` или `FAIL` в журнале с device model, Android build,
APK SHA, profile ID и backend. Любой native failure, неверный SHA, падение или
потеря параметров оставляет release candidate открытым.
