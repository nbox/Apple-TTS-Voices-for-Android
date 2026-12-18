# Промпт для продолжения работы

Продолжай подготовку preview-enabled technical prerelease APK **Apple TTS
Voices for Android**. Не объявляй его стабильным release до device acceptance.

Реальный model manifest опубликован в отдельном репозитории:
`nbox/Apple-tts-voices-Android-models`, Release `model-pack-1.0.0`.
В нём 28 research-пакетов и `maui-common`.

Цель — полноценный preview-enabled APK для ручной проверки на физическом ARM64
Android. Сначала раздели `modelRepository` для ZIP-моделей и `previewRepository`
для основного репозитория приложения. Затем подготовь полный WAV manifest `243/243`
и подключи его к APK. ZIP-модели остаются в отдельном
`nbox/Apple-tts-voices-Android-models`.

Обязательно проверить: 243 профиля, online download/resume/SHA/install/delete/
reinstall, все Experimental-профили, Maui common, custom text/reset/playback,
скорость/высоту/громкость, mixed RU+EN routing, fallback и skip recoverable
неподдерживаемых фрагментов, restart и сохранение настроек.

Сначала проверь полный WAV набор и раздельные `modelRepository`/
`previewRepository`. `previewRepository` — это основной репозиторий
приложения с `docs/voices/*.wav` и `docs/voices/sample-links.json`; его точный
URL нельзя угадывать и нужно получить из конфигурации проекта или у владельца.
Затем выполни:

```sh
REMOTE_MANIFEST=/path/to/Apple-tts-voices-Android-models/manifest.json \
PREVIEW_REPOSITORY=https://github.com/<owner>/<main-app-repository> \
./build --online --device-candidate --preview-samples
```

До сборки необходимо подтвердить `sample-links.json`: ровно 243/243 профиля,
статус `READY`, каждый WAV имеет raw URL, commit SHA, размер, SHA-256 и
provenance. После сборки установи APK на физическое ARM64-устройство, проверь
GitHub WAV preview, download/resume/SHA/install/delete/reinstall, synthesis,
mixed RU+EN routing и fallback. Веди журнал PASS/FAIL с APK SHA, устройством,
Android build, backend и profile ID. Production signing и публичная публикация
выполняются только после ручного одобрения этого кандидата.
