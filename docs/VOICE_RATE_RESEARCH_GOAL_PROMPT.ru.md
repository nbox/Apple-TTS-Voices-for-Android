# Промпт цели: исследование скорости TTS-профилей

Продолжи волну исследования по плану
`docs/VOICE_RATE_CAPABILITY_RESEARCH_PLAN.ru.md`.

Рабочий репозиторий:
`/Volumes/1TB/ProjectsFlash/TTS/Apple-TTS-Voices-for-Android`

Сначала прочитай:

- `docs/VOICE_RATE_CAPABILITY_RESEARCH_PLAN.ru.md`;
- `docs/VOICE_PARAMETER_CAPABILITY_PLAN.ru.md`;
- `docs/VOICE_PARAMETER_ACCEPTANCE_REPORT.ru.md`;
- `docs/TEXT_INPUT_ROBUSTNESS_PLAN.ru.md`;
- `docs/TEXT_INPUT_ACCEPTANCE_REPORT.ru.md`.

Цель — установить фактами, можно ли безопасно расширить скорость и другие
параметры у Aleksei и у других профилей с возможными искусственными
ограничениями. Не считать Aleksei представителем всех голосов.

## Обязательный порядок

1. Сверь git status, commit, APK SHA и существующие baseline/boundary отчёты.
2. Составь таблицу distinct backend/VOP/DSP capability-групп из 243 профилей.
3. Не меняй production capability map до завершения пилота.
4. В debug-only исследовательском пути проверь Aleksei
   `siri-aleksei-source-1112` на rate `100/125/150/200/400` и, при
   необходимости, `50`; pitch оставь `100`.
5. Для Aleksei проверь короткий, средний, near-limit и отдельный длинный текст.
6. На каждой точке сохрани PCM/WAV, frame count, длительность, энергию,
   clipping/peak, callback, native error, exact profile ID и route evidence.
7. Не увеличивай native frame/buffer limits и не добавляй fallback.
8. После Aleksei проверь по одному представителю каждого distinct backend/DSP
   пути: Vocalizer, MAUI, Eloquence/OpenEVV, Siri model-scale, Natural, Marie,
   Helena-family, Tara/AMAN, Yelena/source.
9. Расширяй диапазон только при совпадении backend + VOP + DSP-контракта и
   положительном ARM64 evidence.
10. Для каждого отличающегося graph/VOP выполни адресный boundary regression.
11. Если ограничение подтверждено native/model path, оставь его и запиши точную
    причину. Если это app-only guard, сними только его.
12. Добавь unit-тест до каждой production-правки, затем ARM64 regression.
13. После изменений повтори baseline всех 243 профилей.
14. Обнови acceptance report, capability plan и этот research plan.
15. До завершения приёмки не выполняй bump, push, tag или GitHub Release.

## Критерий готовности

- для Aleksei есть доказанный диапазон скорости либо документированный отказ;
- для каждого capability-класса принято отдельное решение;
- нет скрытого clamp/fallback;
- pitch Aleksei не расширен без отдельного доказательства;
- нейтральный baseline 243/243 не регрессировал;
- production changes минимальны и покрыты unit + ARM64 regression tests.
