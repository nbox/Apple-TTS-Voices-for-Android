# Приёмка на физическом Android-устройстве

Цель — подтвердить работу release candidate на ARM64 Android после успешной
локальной сборки и проверки исходников.

## Перед тестом

- ARM64 Android с включённым USB debugging;
- APK и SHA-256 из последнего build report;
- доступ к model Release и preview repository;
- минимум 2 ГБ свободного места.

## Сценарии

1. Установить APK и открыть приложение.
2. Проверить список языков, поиск и экран выбранного locale.
3. Прослушать WAV preview до загрузки модели.
4. Скачать exact profile и проверить размер, SHA-256 и статус установки.
5. Ввести родной текст, изменить скорость, высоту и громкость, выполнить playback.
6. Проверить удаление, повторную установку и сохранение выбора после перезапуска.
7. Проверить смешанный русский/английский текст и fallback.
8. Для одного профиля каждого backend проверить download, synthesis, delete и reinstall.
9. Проверить resume после прерывания загрузки.

## Журнал

Для каждой проверки записать:

```text
device=<model>; android=<build>; apk_sha256=<sha>; profile=<id>;
backend=<backend>; scenario=<download|resume|install|synthesis|delete|reinstall|mixed>;
result=<PASS|FAIL>; evidence=<path>; notes=<short>
```

Этап закрывается только после фиксации всех обязательных сценариев и отсутствия
ошибок падения, SHA, native synthesis или потери настроек.
