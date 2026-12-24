# GitHub release handoff

Этот документ описывает выпуск приложения и model assets. Исходный код
приложения и model repository разделены.

## Репозитории и текущие данные

- application repository: `nbox/Apple-TTS-Voices-for-Android`;
- model repository: `nbox/Apple-TTS-Voices-for-Android-models`;
- model Release: `model-pack-1.0.1`;
- runtime repository: `nbox/Apple-TTS-Voices-for-Android-runtime`;
- runtime Release: `runtime-1.0.0`;
- model manifest: 28 research-пакетов и общий `maui-common`;
- preview manifest: `docs/voices/sample-links.json`, 243/243 `APPROVED`.

Каждый model archive закреплён immutable GitHub Release URL, размером,
archive SHA-256 и SHA-256 каждого payload-файла. APK не содержит model bytes.

## Сборка кандидата

```sh
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \\
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \\
./build --online --device-candidate --preview-samples
```

Перед сборкой необходимо выполнить validators и убедиться, что все 29 model
assets доступны. Build report фиксирует APK SHA-256, ABI, alignment, manifest
revisions и отсутствие встроенных моделей.

## Runtime asset

The application release workflow downloads `runtime-bundle-1.0.0.tar.gz` from
the runtime repository, verifies `release.json`, extracts it to a temporary
runner directory and sets `LOCAL_VOICES_RESEARCH_ROOT`. Runtime binaries are
not committed to this repository.

## Production signing

Production signing material передаётся только через защищённые CI secrets или
локальный защищённый путь:

```sh
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \\
LOCAL_VOICES_KEYSTORE=/secure/release.jks \\
LOCAL_VOICES_STORE_PASSWORD='***' \\
LOCAL_VOICES_KEY_ALIAS='***' \\
LOCAL_VOICES_KEY_PASSWORD='***' \\
./build --online --preview-samples --publishable
```

Keystore, passwords, tokens и proprietary runtime не коммитятся. Signing
variables — это параметры CI или локальной среды, а не файлы проекта.

## Порядок публикации

1. Проверить чистый checkout и `./build --check-only`.
2. Проверить model manifest и доступность всех Release assets.
3. Собрать preview-enabled candidate.
4. Выполнить unit tests, lint, APK inspection, SHA-256 и 16 KiB alignment.
5. Провести device acceptance на ARM64 Android.
6. Настроить production signing в защищённом CI context.
7. Собрать `--publishable` APK.
8. Опубликовать APK и checksum как GitHub Release assets.

APK и ZIP-модели не добавляются в историю Git. Preview WAV остаются частью
публичного preview repository только вместе с approved manifest и checksum.
