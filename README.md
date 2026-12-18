# Apple TTS Voices for Android

Apple TTS Voices for Android — независимое исследовательское Android-приложение с собственным
системным `TextToSpeechService`, которое переносит выбранные голосовые профили
Apple на Android. Пользователь выбирает locale, прослушивает доступный образец,
загружает точный пакет и затем использует локальный синтез речи.

Проект объединяет Kotlin, Jetpack Compose, безопасный downloader и backend-пути
Vocalizer, Maui, Siri, Eloquence и OpenEVV. В подтверждённом каталоге — 243
exact-профиля в 67 локалях и 47 языковых кодах. [Каталог профилей](docs/voices/catalog.json)
и [список по регионам](docs/voices/index.md).

> Это неофициальный технический порт Apple voice profiles на Android. Пакеты
> моделей не входят в Git и загружаются приложением только по точному HTTPS-URL,
> размеру и SHA-256.

## Возможности

- отдельные языки, регионы и варианты произношения;
- выбор точного голоса, качества и версии/VOP;
- preview approved WAV до загрузки модели;
- локальный Android TTS после установки;
- скорость, высота и громкость;
- сохранение выбранного голоса и работа без сетевого синтеза после загрузки.

## Языки и ограничения

Полный exact-каталог содержит 243 профиля. `ar-SA` пока не имеет рабочего
Android-профиля; общий арабский `ar-001` поддерживается. Один точный пакет
Yuna Enhanced 7.0.0 остаётся ограничен текущим Vocalizer backend.

## Загрузка и preview

Downloader проверяет TLS, размер, полный SHA-256, безопасную распаковку,
DAT/HDR и атомарную активацию. После публикации полного `sample-links.json` (243/243) он связывает approved WAV
с exact-профилем, commit SHA и контрольной суммой. ZIP-модели и WAV preview
могут находиться в разных репозиториях: APK получает отдельные
`modelRepository` и `previewRepository`. Временный WAV удаляется после
воспроизведения. После загрузки модели используется локальный
TTS с пользовательским текстом.

## Конфиденциальность

Сеть используется для точной загрузки выбранного пакета, GitHub preview из отдельного preview-репозитория
и проверки обновлений, если пользователь настроил публичный репозиторий.
Диагностический экспорт выполняется только явным действием. Настройки и
загруженные пакеты сохраняются локально.

## Архитектура и сборка

Kotlin + Jetpack Compose отвечают за интерфейс. Собственный `TextToSpeechService`
маршрутизирует запрос к exact-профилю, а backend-адаптеры не подменяют голос.

```sh
./build --check-only
```

Полный private research APK требует разрешённого внешнего runtime bundle:

```sh
export LOCAL_VOICES_RESEARCH_ROOT=/path/to/local-voices-research-inputs
./build
```

Для slim online prerelease нужен проверенный remote manifest:

```sh
REMOTE_MANIFEST=/path/to/approved/remote-packages.json ./build --online
```

Эта команда не встраивает voice assets в APK и требует immutable GitHub Release
URL для всех research-профилей.

После публикации ZIP, одобрения WAV и настройки production keystore используйте
строгий финальный gate:

```sh
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \\
./build --online --preview-samples --publishable
```

`--publishable` дополнительно отклоняет placeholder manifest, недоступные
GitHub assets, неодобренные preview и отсутствие production signing variables.

Результат появляется в `dist/`: APK ARM64, `.sha256` и `build-report.json`.
Подробности: [DEVELOPMENT.md](docs/DEVELOPMENT.md), изменения: [CONTRIBUTING.md](CONTRIBUTING.md).
Исходные проверки и защищённый release gate описаны в [CircleCI-конфигурации](.circleci/config.yml).
Для подготовки чистого источника без локальных артефактов используйте
`python3 tools/prepare_public_export.py /path/to/empty/public-export`.
Процедура загрузки ZIP, создания реального manifest и внешние release gates
описаны в [GITHUB_RELEASE_HANDOFF.md](docs/GITHUB_RELEASE_HANDOFF.md).

## Ограничения текущего этапа

`0.90.0-prerelease` — локальный online-кандидат; он подписан test-key и не
является автоматически публичным релизом.
Полный WAV preview, физический телефон и обновление N→N+1 требуют отдельной
приёмки. Текущий target prerelease — preview-enabled APK, а не только model-only APK. Не включайте в публичный Git `.private`, `.recovery`, `experiments`,
AVD, APK, модели, ключи или сырые логи.

## FAQ

**Нужно ли скачивать модель для прослушивания?** После настройки approved
manifest — нет, для произвольного локального текста — да.

**Это официальный Apple-продукт?** Нет, это независимый Android-порт с
закреплёнными профилями и собственными адаптерами.

**Где APK?** Публичный Release ещё не создан; текущие сборки исследовательские.

Этот русский README подготовлен для ревью. После `README approved` будет
подготовлен английский основной README и языковые версии.
