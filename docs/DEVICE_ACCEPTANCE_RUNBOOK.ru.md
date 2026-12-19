# Runbook физической приёмки technical prerelease

Цель этого этапа — проверить APK на реальном ARM64 Android-устройстве. Это не публичный release; WAV preview уже является частью кандидата.

## Входные данные

- APK: `dist/LocalVoices-0.90.0-prerelease-arm64.apk`
- SHA-256: `4c9476e84590fc6db5ceada75afab2626daf1664ddd9e595243a81f03859f9a4`
- Android ARM64, USB debugging включён;
- доступ к сети и минимум 2 ГБ свободного места;
- полный `sample-links.json` со статусом READY и 243/243 APPROVED;
- URL основного preview-репозитория отдельно от model manifest.

Текущий previewRepository: `https://github.com/nbox/Apple-TTS-Voices-for-Android`.
Published sample revision: `1bff829f99341735547d0e131390cec215c92100`.
APK inspection уже пройдена: arm64-only, модели и WAV не встроены, оба manifest
встроены, 301 unit-тестов, подпись и 16 KiB alignment корректны.

Перед сборкой candidate запускается `./build --online --device-candidate --preview-samples` с реальным
`REMOTE_MANIFEST` и preview repository. Gate отклоняет synthetic или неполный
manifest и проверяет доступность всех 29 model assets.

## Обязательная последовательность

1. Сверить SHA-256 APK на компьютере и установить APK.
2. Открыть приложение; убедиться, что видны список языков, поиск и Experimental.
3. Открыть `ru-RU`: проверить default voice, скорость, высоту и громкость.
4. Скачать русский профиль; проверить progress, завершение SHA-проверки и
   статус «Установлен».
5. Ввести собственный русский текст, прослушать его, изменить параметры,
   повторить прослушивание и нажать «Вернуть стандартный текст».
6. Открыть список моделей русского языка: проверить регион, размер, версию,
   Experimental-плашку, play WAV из GitHub и кнопку удаления.
7. Установить английский профиль и проверить смешанный текст:
   `Привет, Android. This is a mixed RU EN sentence.`
8. Удалить английский профиль; повторить смешанный текст и убедиться, что
   английский фрагмент использует безопасный основной fallback без падения.
9. Перезапустить приложение и Android TTS service; проверить сохранение выбора
   и параметров.
10. Для одного Maui-профиля проверить отдельную загрузку `maui-common`, native
    synthesis, удаление и повторную загрузку.
11. Для одного SIRI, одного Eloquence и одного OpenEVV Experimental-профиля
    проверить download, install, synthesis, delete и reinstall.
12. Для нескольких профилей проверить WAV preview до установки модели.
13. Проверить resume: прервать загрузку на ненулевом progress, повторить её и
    убедиться, что пакет начинается с сохранённого partial-файла и завершается
    полной SHA-проверкой.

## Критерий завершения

Этап закрыт только при наличии журнала с устройством, Android build, APK SHA,
profile ID, backend, шагом, результатом `PASS/FAIL` и ссылкой на diagnostics.
Любой native synthesis failure, неверный SHA, падение, потеря параметров или
небезопасный fallback оставляет этап открытым.

Шаблон строки журнала:

```text
device=<model>; android=<build>; apk_sha256=<sha>; profile=<id>;
backend=<backend>; scenario=<download|resume|install|synthesis|delete|reinstall|mixed>;
result=<PASS|FAIL>; evidence=<path>; notes=<short>
```
