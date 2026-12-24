# Добавление новой TTS-модели

Краткое руководство для разработчиков, которые добавляют самостоятельный exact-профиль в каталог Apple TTS Voices for Android.

## 1. Зафиксируйте профиль

Определите и запишите:

- уникальный `profile_id`;
- BCP-47 `locale`, регион и отображаемое имя;
- backend и operating point;
- качество, версию и VOP/CLC, если они есть;
- точный archive URL, размер и SHA-256;
- ожидаемые DAT/HDR-файлы и их SHA-256;
- короткий естественный текст на языке модели.

Побайтно идентичные DAT/HDR не оформляйте как новый профиль: укажите существующий exact-result и добавьте новую строку только при самостоятельной технической ценности.

## 2. Добавьте mapping

Обновите `docs/voices/catalog.json` и соответствующий Kotlin backend в `android/app/app/src/`. Mapping должен выбирать именно этот профиль и не подменять его другим голосом или fallback-маршрутом.

Добавьте focused unit-тесты для нового mapping, locale и текстового frontend-пути. Не изменяйте общий слой нормализации, если дефект относится только к конкретному backend.

## 3. Подготовьте model Release

ZIP-модель хранится в отдельном model repository. В immutable manifest должны совпадать:

- exact URL релизного asset;
- размер ZIP;
- SHA-256 ZIP;
- список payload-файлов;
- размеры и SHA-256 DAT/HDR;
- `profile_id` и версия.

Модели, native runtime и ключи не добавляются в application repository.

## 4. Получите Android-доказательства

Для собственного AVD выполните одну штатную цепочку:

```text
exact profile → безопасная установка → собственный TextToSpeechService
→ короткий текст родного языка → synthesizeToFile → WAV и playback
→ сохранённый выбор после перезапуска
```

Сохраните WAV и provenance с APK SHA-256, устройством, locale, backend, текстом, методом записи и статусом. Непустой WAV без завершённого playback не считается достаточным доказательством.

## 5. Проверьте и обновите документацию

Из корня проекта:

```bash
python3 tools/validate_catalog.py docs/voices/catalog.json
./build --check-only
```

Для online-кандидата дополнительно проверьте утверждённые remote- и preview-manifest, затем выполните device acceptance на точном APK. Обновите карточку голоса, `docs/voices/index.md` и release report; историю экспериментов не переносите в публичный README.

## 6. Pull request и релиз

В PR укажите exact profile, locale, backend, mapping, manifest revision, APK SHA-256, путь к WAV и результат playback. Перед релизом проверьте отсутствие приватных путей, runtime, ключей, APK и ZIP в Git.

Лицензии сторонних runtime и голосовых данных проверяются отдельно; техническая совместимость не заменяет юридическое разрешение на распространение.
