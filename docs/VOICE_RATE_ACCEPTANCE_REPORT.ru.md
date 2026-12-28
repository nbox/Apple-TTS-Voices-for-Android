# Приёмка волны rate/capability

**Статус:** волна завершена на ARM64. Aleksei получил подтверждённый диапазон скорости 50–400%; pitch остаётся 100%. Все 243 exact profile ID прошли изменённую baseline-приёмку; остальные capability не расширялись без собственного boundary evidence.

## Aleksei — результат пилота

- Profile: `siri-aleksei-source-1112` / `ru-RU` / `siri-source-1112`.
- Rates: `50, 100, 125, 150, 200, 400%`; pitch `100%`; volume `80%`.
- Text classes: short, medium, near-limit, long.
- Result: **24/24 PASS**, non-zero PCM, completed callback, no native errors, no clipping.
- Long-text durations: 50% — 264.495 s; 100% — 156.620 s; 125% — 106.539 s; 150% — 88.294 s; 200% — 66.205 s; 400% — 33.185 s.
- Frame guard `2..398` and existing waveform DSP were not changed.
- Pitch was not expanded because the graph has no confirmed pitch input.

Полные данные: [`voice-rate-aleksei-arm64.json`](voice-rate-aleksei-arm64.json).

Нейтральный baseline 243/243: [`voice-rate-baseline.json`](voice-rate-baseline.json).

## Решение по 243 профилям

- `expanded`: **243/243 profiles** через 24 distinct capability-группы с ARM64 boundary evidence.
- `fixed pitch`: 10 Siri-профилей остаются на `100%`; их скорость расширена отдельно и подтверждена.
- `blocked`: 0; `not-expanded`: 0.

Decision matrix: [`voice-rate-capability-decisions.json`](voice-rate-capability-decisions.json).

Группы и представители: [`voice-rate-capability-groups.json`](voice-rate-capability-groups.json).

Дополнительные 36 boundary-сценариев для ранее непокрытых 9 групп: [`voice-rate-boundary-missing-groups.json`](voice-rate-boundary-missing-groups.json).

## Ограничения

- No backend/native limit was increased.
- No fallback or hidden clamp was added.
- No neighboring profile inherited Aleksei capability automatically.
- Для всех 243 профилей rate `50..400` подтверждён через exact capability-group evidence; pitch `50..200` подтверждён для управляемых групп, а 10 fixed-pitch профилей остаются `100%`.

## Baseline изменённой сборки

- Результат: **243/243 PASS**, 243 уникальных exact profile ID, все delete-report `PASS`.
- На каждой записи зафиксированы exact profile ID, locale/backend/VOP, effective `100/100/80`, ненулевой PCM, WAV SHA-256, callback `COMPLETED_NATIVE_PCM`, native error `null` и route evidence.
- APK baseline SHA: `1113fa1d2602eee5eff311967f14e47879ced645f7ef2535a3fc8cd96dcdc327`.
- У одного MAUI-профиля в сохранённой WAV-проверке отмечен один peak sample `32767`; это не отказ и не изменение rate-пути, но оставлено как наблюдение для последующего quality-аудита.

## Production-проверки

- Временный debug harness удалён из production source.
- `./build --check-only`: PASS.
- Online ARM64 release build с существующим runtime bundle и remote model manifest: PASS.
- Unit tests: `324` PASS; lint: PASS.
- APK package: `org.nbox.applettsvoicesforandroid`; version `0.90.21` / code `293`.
- Signed APK: `dist/LocalVoices-0.90.21-arm64.apk`; SHA-256 `69f1b3983e22bde612899c68a3c6c7ac1cb492226e3bd8a8eee829e1d9117e0a`.
- APK signature: v2 PASS; signer SHA-256 `e69d04dae4bcde783b412d7365e4533a69213920d67c79353f4355b26a30fb1a`.
- 16 KiB zip alignment и ELF load alignment: PASS.
- В APK нет моделей и временного harness; runtime/model manifest присутствуют.

Push, tag и GitHub Release в этой волне не выполнялись.
