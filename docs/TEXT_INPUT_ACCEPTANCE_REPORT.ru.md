# Отчёт приёмки устойчивости пользовательского текста

Статус: **частично закрыто; production-исправления не требуются по итогам текущей группы**.

## Среда и исходный код

- Репозиторий: Apple-TTS-Voices-for-Android.
- Устройство: sdk_gphone16k_arm64 / emulator-5554, ARM64, Android API 36, 16 KiB pages.
- APK: debug production source, versionName 0.90.19, SHA-256 d43290a7fde71d3919712a4027639e3f937678fea581cac74f0fc8cf2f36afdc.
- Временный acceptance harness удалён из MainActivity.kt; в production source нет диагностической команды service-text.
- testDebugUnitTest и lint: PASS (39 задач).

## Aleksei: точный пользовательский сценарий

- Профиль: siri-aleksei-source-1112, ru-RU, SIRI_RESEARCH.
- VOP / operating point: siri-source-1112; profile version: aleksei-source-1112.
- Payload: 285 Unicode code points, 522 UTF-8 bytes, SHA-256 477d7bcb41fc7f23100ea1ea309ccd48f9e66b6d7227d4df733da2e2a0522ec2.
- UI-вставка через системный IME: полный текст отображён в поле, счётчик 285 / 2000.
- Нажатие Listen: PCM 798648 bytes, 18.110 s, playback position 18110 ms, результат COMPLETED.
- Скрытой подмены голоса не обнаружено; preview-last.json подтвердил собственный native backend и отсутствие сети.

## Матрица 47 языков

- 43 записи из исходной матрицы имеют PASS по шести классам корпуса.
- de-DE / anna-high-1.2.0: повторная установка с новым trial ID, полный install report и шесть классов — PASS.
- gu-IN, or-IN, pa-IN: native/punctuation/mixed и короткие проверки дают ненулевой PCM. Первоначальный done-timeout оказался ограничением внешнего диагностического клиента (timeout_ms=180000), а не production-пути.
- Повторный внешний прогон с timeout_ms=600000 завершился штатно через системный TextToSpeechService: Gu — 6,525,918 PCM bytes / 201.4 s, Oriya — 7,250,480 bytes / 201.5 s, Punjabi — 6,809,456 bytes / 211.8 s; во всех трёх случаях callback done, failures=0.

## Региональные locale-варианты

- Все 20 дополнительных locale-профилей прошли native + punctuation/mixed через внешний диагностический клиент; 20/20 PASS.
- Ниже полный набор 67 locale из каталога. Профили базового языка покрыты шестью классами; дополнительные регионы — обязательными regional native/punctuation/mixed.

| Locale | Profile | Backend | Результат |
|---|---|---|---|
| ar-001 | laila-high-2.0.1 | VOCALIZER | PASS: 6 classes |
| bg-BG | daria-high-2.1.1 | VOCALIZER | PASS: 6 classes |
| bho-IN | jaya-high-1.1.1 | VOCALIZER | PASS: 6 classes |
| bn-IN | paya-high-1.0.3 | VOCALIZER | PASS: 6 classes |
| ca-ES | jordi-high-2.0.0 | VOCALIZER | PASS: regional native + punctuation/mixed |
| ca-ES-u-sd-esvc | empar-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| cs-CZ | iveta-high-1.1.5 | VOCALIZER | PASS: 6 classes |
| da-DK | magnus-high-3.0.0 | VOCALIZER | PASS: 6 classes |
| de-DE | anna-high-1.2.0 | VOCALIZER | PASS: 6 classes |
| el-GR | melina-high-3.0.2 | VOCALIZER | PASS: 6 classes |
| en-AU | maui-karen-high-2.0.0 | MAUI_RESEARCH | PASS: regional native + punctuation/mixed |
| en-GB | oliver-high-2.1.4 | VOCALIZER | PASS: regional native + punctuation/mixed |
| en-GB-u-sd-gbsct | fiona-high-1.0.2 | VOCALIZER | PASS: regional native + punctuation/mixed |
| en-IE | moira-high-2.0.0 | VOCALIZER | PASS: regional native + punctuation/mixed |
| en-IN | maui-isha-high-legacy-2.0.0 | MAUI_RESEARCH | PASS: regional native + punctuation/mixed |
| en-US | allison-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| en-ZA | tessa-high-1.0.2 | VOCALIZER | PASS: regional native + punctuation/mixed |
| es-AR | diego-high-2.0.0 | VOCALIZER | PASS: regional native + punctuation/mixed |
| es-CL | francisca-high-1.0.1 | VOCALIZER | PASS: regional native + punctuation/mixed |
| es-CO | carlos-high-2.0.0 | VOCALIZER | PASS: regional native + punctuation/mixed |
| es-ES | jorge-high-2.1.0 | VOCALIZER | PASS: regional native + punctuation/mixed |
| es-MX | angelica-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| eu-ES | miren-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| fa-IR | dariush-high-1.0.4 | VOCALIZER | PASS: 6 classes |
| fi-FI | onni-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| fr-BE | maui-aude-high-1.0.0 | MAUI_RESEARCH | PASS: regional native + punctuation/mixed |
| fr-CA | maui-amelie-high-1.1.1 | MAUI_RESEARCH | PASS: regional native + punctuation/mixed |
| fr-FR | thomas-compact-1.1.1 | VOCALIZER | PASS: 6 classes |
| gl-ES | carmela-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| gu-IN | siri-tara-gu-neuralax-1029 | SIRI_RESEARCH | PASS: extended done (201–212 s) |
| he-IL | carmit-high-2.0.1 | VOCALIZER | PASS: 6 classes |
| hi-IN | lekha-high-1.1.3 | VOCALIZER | PASS: 6 classes |
| hr-HR | maui-lana-high-2.0.0 | MAUI_RESEARCH | PASS: 6 classes |
| hu-HU | mariska-high-2.0.3 | VOCALIZER | PASS: 6 classes |
| id-ID | damayanti-high-2.0.1 | VOCALIZER | PASS: 6 classes |
| it-IT | maui-alice-high-4.0.1 | MAUI_RESEARCH | PASS: 6 classes |
| ja-JP | kyoko-high-1.0.1 | VOCALIZER | PASS: 6 classes |
| kn-IN | alpana-high-1.1.2 | VOCALIZER | PASS: 6 classes |
| ko-KR | sora-high-5.0.1 | VOCALIZER | PASS: 6 classes |
| mr-IN | ananya-high-1.0.1 | VOCALIZER | PASS: 6 classes |
| ms-MY | amira-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| nb-NO | henrik-high-2.0.1 | VOCALIZER | PASS: 6 classes |
| nl-BE | ellen-high-2.0.2 | VOCALIZER | PASS: 6 classes |
| nl-NL | xander-high-1.1.5 | VOCALIZER | PASS: regional native + punctuation/mixed |
| or-IN | siri-tara-or-neuralax-1029 | SIRI_RESEARCH | PASS: extended done (201–212 s) |
| pa-IN | siri-tara-pa-neuralax-1029 | SIRI_RESEARCH | PASS: extended done (201–212 s) |
| pl-PL | ewa-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| pt-BR | luciana-high-2.1.0 | VOCALIZER | PASS: regional native + punctuation/mixed |
| pt-PT | joaquim-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| ro-RO | ioana-high-2.0.2 | VOCALIZER | PASS: 6 classes |
| ru-RU | katya-high-2.0.4 | VOCALIZER | PASS: 6 classes |
| sk-SK | laura-high-1.0.4 | VOCALIZER | PASS: 6 classes |
| sl-SI | maui-tina-high-1.1.2 | MAUI_RESEARCH | PASS: 6 classes |
| sv-SE | alva-high-2.0.1 | VOCALIZER | PASS: 6 classes |
| ta-IN | vani-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| te-IN | geeta-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| th-TH | kanya-high-2.0.0 | VOCALIZER | PASS: 6 classes |
| tr-TR | cem-high-3.0.2 | VOCALIZER | PASS: 6 classes |
| uk-UA | lesya-high-1.0.9 | VOCALIZER | PASS: 6 classes |
| vi-VN | linh-high-1.1.1 | VOCALIZER | PASS: 6 classes |
| wuu-CN | lulu-high-1.0.1 | VOCALIZER | PASS: 6 classes |
| zh-CN | maui-binbin-high-2.0.1 | MAUI_RESEARCH | PASS: regional native + punctuation/mixed |
| zh-CN-u-sd-cnln | dongmei-high-1.0.1 | VOCALIZER | PASS: 6 classes |
| zh-CN-u-sd-cnsc | maui-fangfang-premium-1.0.1 | MAUI_RESEARCH | PASS: regional native + punctuation/mixed |
| zh-CN-u-sd-cnsn | haohao-high-1.0.0 | VOCALIZER | PASS: regional native + punctuation/mixed |
| zh-HK | sinji-pro-2.0.3 | VOCALIZER | PASS: regional native + punctuation/mixed |
| zh-TW | maui-meijia-high-1.0.0 | MAUI_RESEARCH | PASS: regional native + punctuation/mixed |

## Границы 4095/4096 UTF-8 bytes

Проверены представители всех пяти backend-семейств. Входные строки сформированы ровно на 4095 и 4096 UTF-8 bytes и оставались ниже Android character limit. В каждом случае exact profile совпал, callback error отсутствовал, PCM/WAV был ненулевым. Первичный parser error в локальном JSON был ошибкой диагностического скрипта (он передавал в struct.unpack половину буфера); все WAV повторно проверены через wave.open как корректные RIFF/WAVE с ненулевой энергией.

| Backend / profile | 4095 | 4096 | WAV / энергия |
|---|---:|---:|---|
| VOCALIZER / laila-high-2.0.1 | PASS | PASS | 10,819,702 B; 245.344 s; energy 22,925,722 |
| MAUI_RESEARCH / maui-aasing-high-1.0.0 | PASS | PASS | 14,823,644 B; 336.136 s; energy 28,051,012 |
| SIRI_RESEARCH / siri-aleksei-source-1112 | PASS | PASS | 6,198,684 B; 140.559 s; energy 8,039,702 |
| OPENEVV / openevv-enu-source-d3bd41d | PASS | PASS | 14,210,548 B; 322.234 s; energy 7,075,295 |
| ELOQUENCE_RESEARCH / eloquence-reed-enu-6.1 | PASS | PASS | 12,779,272 B; 289.778 s; energy 4,759,466 |

## Выявленные причины и оставшиеся пункты

1. Первоначальный timeout Gu/Oriya/Punjabi относился только к внешнему диагностическому клиенту с лимитом 180 секунд. Production VoiceService.onSynthesizeText не содержит такого ограничителя: после backend.synthesize он завершает callback через done() или error(). Расширенный ARM64-прогон подтвердил штатный done примерно за 201–212 секунд; UX-исправление и изменение native backend не требуются.
2. Системный UI-ввод Aleksei закрыт физически; отображение текста и воспроизведение WAV завершены.
3. Не выполнены bump версии, push, tag или GitHub Release.

## Evidence

Подробные локальные JSON/WAV-артефакты находятся в ignored experiments/text-robustness-wave-0.90.19/results/; production-коммит содержит только этот краткий tracked-отчёт, обновлённый план и исходные тесты.

