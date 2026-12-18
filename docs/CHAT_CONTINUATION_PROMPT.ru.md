# Промпт для продолжения работы

Продолжай подготовку preview-enabled technical prerelease APK **Apple TTS
Voices for Android**. Не объявляй его стабильным release до device acceptance.

Реальный model manifest опубликован в отдельном репозитории:
`nbox/Apple-tts-voices-Android-models`, Release `model-pack-1.0.0`.
В нём 28 research-пакетов и `maui-common`.

Цель — полноценный preview-enabled APK для ручной проверки на физическом ARM64
Android. Разделение уже реализовано. `modelRepository` — `nbox/Apple-tts-voices-Android-models`;
`previewRepository` — `https://github.com/nbox/Apple-TTS-Voices-for-Android`.
WAV manifest уже READY 243/243 и подключён к собранному APK. ZIP-модели остаются
в отдельном репозитории.

Обязательно проверить: 243 профиля, online download/resume/SHA/install/delete/
reinstall, все Experimental-профили, Maui common, custom text/reset/playback,
скорость/высоту/громкость, mixed RU+EN routing, fallback и skip recoverable
неподдерживаемых фрагментов, restart и сохранение настроек.

Проверь уже опубликованный полный WAV набор и раздельные `modelRepository`/
`previewRepository`. `previewRepository` содержит `docs/voices/*.wav` и
`docs/voices/sample-links.json`. Затем используй:

```sh
REMOTE_MANIFEST=/path/to/Apple-tts-voices-Android-models/manifest.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --online --device-candidate --preview-samples
```

`sample-links.json` уже подтверждён: ровно 243/243 профиля, статус `READY`,
raw URL, commit SHA, размер, SHA-256 и provenance. APK уже собран; установи его
на физическое ARM64-устройство и проверь
GitHub WAV preview, download/resume/SHA/install/delete/reinstall, synthesis,
mixed RU+EN routing и fallback. Веди журнал PASS/FAIL с APK SHA, устройством,
Android build, backend и profile ID. Production signing и публичная публикация
выполняются только после ручного одобрения этого кандидата.
