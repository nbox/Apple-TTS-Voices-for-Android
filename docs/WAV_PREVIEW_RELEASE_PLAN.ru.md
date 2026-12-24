# WAV preview

Приложение использует два источника данных:

- model repository — ZIP-модели и native runtime;
- preview repository — предзаписанные WAV и `sample-links.json`.

Текущий preview catalog содержит **243/243 APPROVED** записи. Каждая запись
содержит exact profile ID, locale, backend, repository revision, URL, размер и
SHA-256. Preview скачивается только после нажатия Play, временно воспроизводится
и удаляется после завершения операции.

## Проверка нового профиля

1. Получить Android WAV через exact profile и собственный TTS service.
2. Проверить RIFF/WAVE, размер и SHA-256.
3. Добавить запись в sample manifest с immutable revision.
4. Запустить `tools/validate_sample_manifest.py`.
5. Проверить raw URL после публикации.
6. Обновить README и release notes.

Частичный preview catalog не получает статус `READY`. Preview не заменяет
локальную установку модели: после загрузки приложение использует локальный TTS.
