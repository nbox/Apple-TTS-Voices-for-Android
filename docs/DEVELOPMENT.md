# Руководство разработчика

## Требования

- JDK 17;
- Android SDK с platform/build-tools 36.0.0;
- ARM64 Android target для device acceptance;
- доступ к сети для Gradle dependencies и выбранных voice archives.

## Локализация интерфейса

Интерфейс по умолчанию следует системной локали Android. Пользователь может
переопределить её в настройках. Поддерживаются `en`, `zh`, `es`, `fr`, `it`,
`de`, `ru`, `pt`, `ko` и `ja`; выбор хранится в локальных preferences. Каталог
голосов, locale профиля и текст для синтеза не переводятся и сохраняются в
исходной языковой форме модели.

Модели не скачиваются во время обычной сборки. Приложение загружает выбранный
пакет по exact URL, размеру и полному SHA-256 из `docs/voices/catalog.json` или
утверждённого remote manifest.

## ARM64-сборка только с Vocalizer

Для рабочего каталога нужен отдельный runtime bundle с `kotlin-runtime`:

```sh
LOCAL_VOICES_RESEARCH_ROOT=/path/to/runtime-bundle \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --stable --preview-samples
```

Режим `--stable` включает только Vocalizer, а не полный каталог. Он проверяет
`runtime-manifest.json`, `libNuanceVocalizer.so` и входные XMF-файлы. Если нужно
выпустить все подтверждённые голоса, используйте online-сборку ниже.

## Проверка исходников

Из корня репозитория:

```sh
./build --check-only
```

Команда проверяет каталог, preview manifest и публичное дерево файлов без
сборки APK. Gradle запускает unit-тесты и lint при сборке APK.

## Полный каталог: online ARM64

Укажите runtime bundle и утверждённый манифест из репозитория моделей. Не
используйте копию манифеста из `android/app/app/build/` как вход сборки.

```sh
LOCAL_VOICES_RESEARCH_ROOT=/path/to/runtime-bundle \
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --online --device-candidate --preview-samples
```

Перед сборкой проверьте manifest:

```sh
python3 tools/validate_remote_package_manifest.py \
  /path/to/approved/remote-packages.json \
  --catalog docs/voices/catalog.json
```

В APK входят движки для полного каталога, таблицы соответствий и манифесты;
пакеты голосов и WAV скачиваются по запросу. Приложение берёт манифест WAV
из APK и скачивает образец по закреплённой ревизии, а не из `main`. Сборка сверяет список
подтверждённых профилей с `docs/voices/catalog.json` и проверяет, что в APK
попали именно входные манифесты пакетов и WAV. Для локальной релизной подписи
используйте переменные `LOCAL_VOICES_KEYSTORE`, `LOCAL_VOICES_KEY_ALIAS`,
`LOCAL_VOICES_STORE_PASSWORD` и `LOCAL_VOICES_KEY_PASSWORD`. Результат:
ARM64 APK, SHA-256 и build report в `dist/`.

Проверки сборки не заменяют приёмку на Android. Для каждого точного профиля
проверьте Play до установки, загрузку и установку, синтез с воспроизведением
после установки, затем удаление. В отчёте привязывайте результаты к SHA-256
APK, устройству и `profile_id`. Не переносите результаты между сборками.

Для локальной research-сборки с внешним runtime bundle:

```sh
LOCAL_VOICES_RESEARCH_ROOT=/path/to/local-voices-research-inputs ./build
```

`LOCAL_VOICES_RESEARCH_ROOT` должен находиться вне репозитория или в ignored
каталоге. Runtime, модели, ключи и пароли не добавляются в Git.

## Добавление exact-профиля

1. Добавьте профиль с уникальным `profile_id`, BCP-47 locale, backend, quality,
   version/VOP и sample text.
2. Зафиксируйте exact archive URL, размер, SHA-256 и ожидаемые DAT/HDR-файлы.
3. Добавьте backend mapping и focused unit test.
4. Запустите `python3 tools/validate_catalog.py docs/voices/catalog.json`.
5. Проведите цепочку install → own `TextToSpeechService` → native text →
   `synthesizeToFile`/playback → persisted selection.
6. Сохраните Android WAV и provenance. Preview публикуется только после
   проверки exact profile и immutable manifest revision.
7. Для research-пакета обновите отдельный model repository и его Release
   manifest, затем пересоберите online candidate.

Защитные проверки TLS, размера, SHA-256, безопасной распаковки, DAT/HDR,
атомарной активации, rollback и защиты выбранного голоса обязательны.

## Структура проекта

- `android/` — Kotlin + Jetpack Compose приложение и собственный TTS service;
- `docs/voices/catalog.json` — exact profile catalog;
- `docs/voices/index.md` — человекочитаемый каталог;
- `docs/voices/sample-links.json` — immutable WAV preview manifest;
- `tools/` — validators, build checks и release helpers;
- `docs/` — публичные инструкции и release handoff.

### Локальный workspace из трёх репозиториев

Репозитории можно хранить в одной родительской папке, но каждый должен иметь
собственный Git root; родительская папка не является Git-репозиторием:

```text
TTS/
├── Apple-TTS-Voices-for-Android/          # этот репозиторий
├── Apple-TTS-Voices-for-Android-models/       # отдельный model repository
└── Apple-TTS-Voices-for-Android-runtime/  # отдельный runtime repository
```

Application repository не обращается к соседним каталогам по относительным
путям. Сборка получает model и runtime assets по закреплённым URL, revision и
SHA-256 из manifest. Поэтому разработчик может выбрать любую родительскую
папку на своём компьютере без изменения исходников.

## Публичный экспорт

Для проверки состава исходников:

```sh
python3 tools/prepare_public_export.py /path/to/empty/public-export
python3 tools/check_public_tree.py --root /path/to/empty/public-export
```

Экспорт следует `docs/PUBLIC_EXPORT_ALLOWLIST.txt` и не копирует модели,
native runtime, APK, ключи, локальные настройки или служебные результаты.
