# Приёмка параметров TTS-профилей

**Статус:** baseline завершён; boundary-проверка capability-групп завершена.

## Baseline

- APK: `0.90.20`, SHA-256 `f7011c7f015175a78fbfb117cd62dff755ff2a0ddda146294c2dfbe6e2423a35`.
- Финальный production release-кандидат после удаления debug harness и strict capability rejection: `dist/LocalVoices-0.90.20-arm64.apk`, SHA-256 `8694019b7f5a66270a1f2e826be447dad4a11a71f3f05037471272a71ec411f2`.
- Устройство: `emulator-5554 sdk_gphone16k_arm64 API 36 16KiB`.
- Объём: **243/243 exact profile ID** в 67 локалях.
- Параметры каждого baseline: `rate=100`, `pitch=100`, `volume=80`.
- Результат: **243/243 PASS**, нулевых PCM, callback errors и native errors нет.
- Для каждой записи проверены: exact profile ID, locale/backend, effective parameters, ненулевой PCM, WAV SHA-256, размер, длительность, абсолютная энергия, callback и native error.
- Backend coverage: `ELOQUENCE_RESEARCH` 5, `MAUI_RESEARCH` 152, `OPENEVV` 2, `SIRI_RESEARCH` 21, `VOCALIZER` 63.

Полная машиночитаемая таблица находится в [`voice-parameter-baseline.json`](voice-parameter-baseline.json). Локальные WAV-доказательства не включаются в Git и остаются в app-private diagnostics текущего AVD; их SHA-256 зафиксированы в таблице.

## Boundary-проверка

На том же ARM64 AVD выполнено **48 boundary-сценариев** для capability-групп,
уникальных VOP/DSP и всех десяти профилей с fixed pitch:

- Vocalizer: `allison-high-2.0.0`, rate `50/400`, pitch `50/200`;
- Maui: `maui-yuri-high-2.0.0`, rate `50/400`, pitch `50/200`;
- Siri model-scale: `siri-simone-neural-1276`, rate `50/400`, pitch `50/200`;
- Siri Natural fixed-pitch: `siri-simone-natural-5029`, rate `50/400`, pitch `100`;
- Aleksei fixed-pitch pipeline: `siri-aleksei-source-1112`, rate `50/400`, pitch `100`;
- Eloquence: `eloquence-reed-enu-6.1`, rate `50/400`, pitch `50/200`;
- OpenEVV: `openevv-enu-source-d3bd41d`, rate `50/400`, pitch `50/200`.
- Fixed-pitch Siri-профили `Aaron`, `Marie`, `Helena`, `Luisa`, `Francesca`,
  `Oren`, `Minji` и `Xander` дополнительно проверены на rate `50/400` и
  подтверждённой высоте `100%`.

Все 48 boundary-сценариев дали ненулевой PCM, `COMPLETED_NATIVE_PCM`,
`native_error=null`; результаты — [`voice-parameter-boundary.json`](voice-parameter-boundary.json).


## Дополнительная boundary-приёмка

После первичных 48 сценариев были закрыты 9 оставшихся distinct групп: MAUI
embedded-premium, MAUI embedded-pro, Vocalizer compact/pro, Siri Tara, Siri
AMAN, Siri Yelena neural/source и OpenEVV fr-FR. Выполнено ещё **36
сценариев** (`rate=50/400`, `pitch=50/200`), все `36/36 PASS`; install/delete
для каждого representative профиля прошли. WAV проверены независимо: ненулевой
PCM, ненулевая энергия, `clipped_samples=0`, callback
`COMPLETED_NATIVE_PCM`, `native_error=null`.

Итог: **24/24 capability-группы** закрыты boundary evidence; итоговая матрица
243/243 профилей находится в [`voice-rate-capability-decisions.json`](voice-rate-capability-decisions.json), а список групп — в [`voice-rate-capability-groups.json`](voice-rate-capability-groups.json).

## Интерпретация

- Русский Aleksei не использовался как доказательство для других языков.
- Параметры хранятся по exact `profile_id`; locale-настройки не переносятся между голосами.
- Для fixed-pitch профилей UI оставляет только подтверждённую высоту `100%`.
- Полный перебор комбинаций не выполнялся: проверены baseline каждого профиля и границы каждой capability-группы/уникального VOP.
- `testDebugUnitTest` (324 теста), lint и подписанная release-сборка production-кандидата после удаления debug harness проходят; push/tag/Release в рамках этой волны не выполнялись.

## Профили

| Profile ID | Locale | Backend | VOP | PCM bytes | Duration (s) | Energy | Status |
|---|---|---|---|---:|---:|---:|---|
| `allison-high-2.0.0` | `en-US` | `VOCALIZER` | `embedded-high` | `225532` | `5.114` | `319074823` | PASS |
| `alpana-high-1.1.2` | `kn-IN` | `VOCALIZER` | `embedded-high` | `429022` | `9.728` | `719746560` | PASS |
| `alva-high-2.0.1` | `sv-SE` | `VOCALIZER` | `embedded-high` | `281826` | `6.391` | `410705107` | PASS |
| `amira-high-2.0.0` | `ms-MY` | `VOCALIZER` | `embedded-high` | `379568` | `8.607` | `589832949` | PASS |
| `ananya-high-1.0.1` | `mr-IN` | `VOCALIZER` | `embedded-high` | `423584` | `9.605` | `680191856` | PASS |
| `angelica-high-2.0.0` | `es-MX` | `VOCALIZER` | `embedded-high` | `378590` | `8.585` | `686517248` | PASS |
| `anna-high-1.2.0` | `de-DE` | `VOCALIZER` | `embedded-high` | `356560` | `8.085` | `474065867` | PASS |
| `carlos-high-2.0.0` | `es-CO` | `VOCALIZER` | `embedded-high` | `335136` | `7.599` | `505611124` | PASS |
| `carmela-high-2.0.0` | `gl-ES` | `VOCALIZER` | `embedded-high` | `268726` | `6.094` | `365938605` | PASS |
| `carmit-high-2.0.1` | `he-IL` | `VOCALIZER` | `embedded-high` | `300484` | `6.814` | `437407329` | PASS |
| `cem-high-3.0.2` | `tr-TR` | `VOCALIZER` | `embedded-high` | `360062` | `8.165` | `516931831` | PASS |
| `damayanti-high-2.0.1` | `id-ID` | `VOCALIZER` | `embedded-high` | `377330` | `8.556` | `578821760` | PASS |
| `daria-high-2.1.1` | `bg-BG` | `VOCALIZER` | `embedded-high` | `335928` | `7.617` | `505661992` | PASS |
| `dariush-high-1.0.4` | `fa-IR` | `VOCALIZER` | `embedded-high` | `609104` | `13.812` | `879354858` | PASS |
| `diego-high-2.0.0` | `es-AR` | `VOCALIZER` | `embedded-high` | `256436` | `5.815` | `420676745` | PASS |
| `dongmei-high-1.0.1` | `zh-CN-u-sd-cnln` | `VOCALIZER` | `embedded-pro` | `464200` | `10.526` | `596136351` | PASS |
| `ellen-high-2.0.2` | `nl-BE` | `VOCALIZER` | `embedded-high` | `340174` | `7.714` | `538692599` | PASS |
| `eloquence-chs-6.1` | `zh-CN` | `ELOQUENCE_RESEARCH` | `eci-reed` | `790548` | `17.926` | `540853742` | PASS |
| `eloquence-cht-6.1` | `zh-TW` | `ELOQUENCE_RESEARCH` | `eci-reed` | `463496` | `10.510` | `249612514` | PASS |
| `eloquence-frc-6.1` | `fr-CA` | `ELOQUENCE_RESEARCH` | `eci-reed` | `352220` | `7.987` | `197555540` | PASS |
| `eloquence-ita-6.1` | `it-IT` | `ELOQUENCE_RESEARCH` | `eci-reed` | `359392` | `8.149` | `211058030` | PASS |
| `eloquence-reed-enu-6.1` | `en-US` | `ELOQUENCE_RESEARCH` | `eci-reed` | `278036` | `6.305` | `138928133` | PASS |
| `empar-high-2.0.0` | `ca-ES-u-sd-esvc` | `VOCALIZER` | `embedded-high` | `319580` | `7.247` | `461190066` | PASS |
| `ewa-high-2.0.0` | `pl-PL` | `VOCALIZER` | `embedded-high` | `315018` | `7.143` | `450815824` | PASS |
| `fiona-high-1.0.2` | `en-GB-u-sd-gbsct` | `VOCALIZER` | `embedded-high` | `235682` | `5.344` | `382936357` | PASS |
| `francisca-high-1.0.1` | `es-CL` | `VOCALIZER` | `embedded-high` | `304520` | `6.905` | `469127064` | PASS |
| `geeta-high-2.0.0` | `te-IN` | `VOCALIZER` | `embedded-high` | `408014` | `9.252` | `651343078` | PASS |
| `haohao-high-1.0.0` | `zh-CN-u-sd-cnsn` | `VOCALIZER` | `embedded-pro` | `399520` | `9.059` | `488445908` | PASS |
| `henrik-high-2.0.1` | `nb-NO` | `VOCALIZER` | `embedded-high` | `306252` | `6.944` | `403901769` | PASS |
| `ioana-high-2.0.2` | `ro-RO` | `VOCALIZER` | `embedded-high` | `294788` | `6.685` | `472162429` | PASS |
| `iveta-high-1.1.5` | `cs-CZ` | `VOCALIZER` | `embedded-high` | `345736` | `7.840` | `530987787` | PASS |
| `jaya-high-1.1.1` | `bho-IN` | `VOCALIZER` | `embedded-high` | `300002` | `6.803` | `441117070` | PASS |
| `joaquim-high-2.0.0` | `pt-PT` | `VOCALIZER` | `embedded-high` | `265152` | `6.013` | `429321338` | PASS |
| `jordi-high-2.0.0` | `ca-ES` | `VOCALIZER` | `embedded-high` | `273532` | `6.203` | `330052832` | PASS |
| `jorge-high-2.1.0` | `es-ES` | `VOCALIZER` | `embedded-high` | `225304` | `5.109` | `303576297` | PASS |
| `kanya-high-2.0.0` | `th-TH` | `VOCALIZER` | `embedded-high` | `442156` | `10.026` | `690850893` | PASS |
| `katya-high-2.0.4` | `ru-RU` | `VOCALIZER` | `embedded-high` | `261494` | `5.930` | `396893914` | PASS |
| `kyoko-high-1.0.1` | `ja-JP` | `VOCALIZER` | `embedded-high` | `632376` | `14.340` | `1301676255` | PASS |
| `laila-high-2.0.1` | `ar-001` | `VOCALIZER` | `embedded-high` | `407066` | `9.231` | `651454257` | PASS |
| `laura-high-1.0.4` | `sk-SK` | `VOCALIZER` | `embedded-high` | `322522` | `7.313` | `513583765` | PASS |
| `lekha-high-1.1.3` | `hi-IN` | `VOCALIZER` | `embedded-high` | `354382` | `8.036` | `495038533` | PASS |
| `lesya-high-1.0.9` | `uk-UA` | `VOCALIZER` | `embedded-high` | `367582` | `8.335` | `514939576` | PASS |
| `linh-high-1.1.1` | `vi-VN` | `VOCALIZER` | `embedded-high` | `331332` | `7.513` | `505338285` | PASS |
| `luciana-high-2.1.0` | `pt-BR` | `VOCALIZER` | `embedded-high` | `287968` | `6.530` | `457866921` | PASS |
| `lulu-high-1.0.1` | `wuu-CN` | `VOCALIZER` | `embedded-high` | `445720` | `10.107` | `691471381` | PASS |
| `magnus-high-3.0.0` | `da-DK` | `VOCALIZER` | `embedded-high` | `263658` | `5.979` | `372316181` | PASS |
| `mariska-high-2.0.3` | `hu-HU` | `VOCALIZER` | `embedded-high` | `333026` | `7.552` | `505945768` | PASS |
| `markus-high-1.2.0` | `de-DE` | `VOCALIZER` | `embedded-high` | `351728` | `7.976` | `497458837` | PASS |
| `maui-aasing-high-1.0.0` | `zh-HK` | `MAUI_RESEARCH` | `embedded-pro` | `563860` | `12.786` | `1111831356` | PASS |
| `maui-alice-high-4.0.1` | `it-IT` | `MAUI_RESEARCH` | `embedded-high` | `314336` | `7.128` | `510634383` | PASS |
| `maui-alva-high-3.0.1` | `sv-SE` | `MAUI_RESEARCH` | `embedded-high` | `304152` | `6.897` | `467159924` | PASS |
| `maui-alva-premium-1.0.0` | `sv-SE` | `MAUI_RESEARCH` | `embedded-premium` | `316930` | `7.187` | `508658826` | PASS |
| `maui-amelie-high-1.1.1` | `fr-CA` | `MAUI_RESEARCH` | `embedded-high` | `269936` | `6.121` | `466415458` | PASS |
| `maui-amelie-premium-legacy-1.0.0` | `fr-CA` | `MAUI_RESEARCH` | `embedded-premium` | `290218` | `6.581` | `466535246` | PASS |
| `maui-amelie-pro-2.0.1` | `fr-CA` | `MAUI_RESEARCH` | `embedded-pro` | `278408` | `6.313` | `477903937` | PASS |
| `maui-anna-premium-1.0.0` | `de-DE` | `MAUI_RESEARCH` | `embedded-premium` | `360082` | `8.165` | `507885719` | PASS |
| `maui-aude-high-1.0.0` | `fr-BE` | `MAUI_RESEARCH` | `embedded-high` | `326942` | `7.414` | `502818660` | PASS |
| `maui-audrey-high-2.2.0` | `fr-FR` | `MAUI_RESEARCH` | `embedded-high` | `563664` | `12.781` | `860141636` | PASS |
| `maui-audrey-premium-3.1.0` | `fr-FR` | `MAUI_RESEARCH` | `embedded-premium` | `271376` | `6.154` | `430798986` | PASS |
| `maui-audrey-premium-legacy-3.1.0` | `fr-FR` | `MAUI_RESEARCH` | `embedded-premium` | `273720` | `6.207` | `422244981` | PASS |
| `maui-aurelie-high-3.0.0` | `fr-FR` | `MAUI_RESEARCH` | `embedded-high` | `220776` | `5.006` | `370348844` | PASS |
| `maui-ava-high-6.0.0` | `en-US` | `MAUI_RESEARCH` | `embedded-high` | `259424` | `5.883` | `352422957` | PASS |
| `maui-ava-premium-1.0.0` | `en-US` | `MAUI_RESEARCH` | `embedded-premium` | `258828` | `5.869` | `350805128` | PASS |
| `maui-binbin-high-2.0.1` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `348700` | `7.907` | `385829431` | PASS |
| `maui-bobo-high-1.1.0` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `385440` | `8.740` | `453395892` | PASS |
| `maui-catarina-high-2.0.0` | `pt-PT` | `MAUI_RESEARCH` | `embedded-high` | `312834` | `7.094` | `466695207` | PASS |
| `maui-cem-high-4.0.1` | `tr-TR` | `MAUI_RESEARCH` | `embedded-high` | `360062` | `8.165` | `516931831` | PASS |
| `maui-chantal-high-2.1.0` | `fr-CA` | `MAUI_RESEARCH` | `embedded-high` | `320620` | `7.270` | `564942122` | PASS |
| `maui-claire-high-2.0.0` | `nl-NL` | `MAUI_RESEARCH` | `embedded-high` | `301172` | `6.829` | `454619673` | PASS |
| `maui-daniel-high-2.0.0` | `en-GB` | `MAUI_RESEARCH` | `embedded-high` | `277674` | `6.296` | `351890482` | PASS |
| `maui-emma-high-2.0.1` | `it-IT` | `MAUI_RESEARCH` | `embedded-high` | `279830` | `6.345` | `418265329` | PASS |
| `maui-emma-high-5.0.0` | `it-IT` | `MAUI_RESEARCH` | `embedded-high` | `266614` | `6.046` | `393317281` | PASS |
| `maui-emma-premium-5.0.1` | `it-IT` | `MAUI_RESEARCH` | `embedded-premium` | `323432` | `7.334` | `483442017` | PASS |
| `maui-emma-premium-legacy-3.0.0` | `it-IT` | `MAUI_RESEARCH` | `embedded-premium` | `339514` | `7.699` | `488640734` | PASS |
| `maui-evan-high-1.0.1` | `en-US` | `MAUI_RESEARCH` | `embedded-high` | `258928` | `5.871` | `333789695` | PASS |
| `maui-ewa-premium-1.0.0` | `pl-PL` | `MAUI_RESEARCH` | `embedded-premium` | `326738` | `7.409` | `462041116` | PASS |
| `maui-fangfang-premium-1.0.1` | `zh-CN-u-sd-cnsc` | `MAUI_RESEARCH` | `embedded-premium` | `451060` | `10.228` | `770332481` | PASS |
| `maui-fangfang-premium-2.0.0` | `zh-CN-u-sd-cnsc` | `MAUI_RESEARCH` | `embedded-premium` | `496820` | `11.266` | `869231333` | PASS |
| `maui-federica-high-3.0.0` | `it-IT` | `MAUI_RESEARCH` | `embedded-high` | `297096` | `6.737` | `477165335` | PASS |
| `maui-federica-premium-2.0.0` | `it-IT` | `MAUI_RESEARCH` | `embedded-premium` | `330204` | `7.488` | `507830618` | PASS |
| `maui-felipe-high-1.0.0` | `pt-BR` | `MAUI_RESEARCH` | `embedded-high` | `275870` | `6.256` | `396480124` | PASS |
| `maui-fernanda-high-2.0.0` | `pt-BR` | `MAUI_RESEARCH` | `embedded-pro` | `292228` | `6.626` | `447881521` | PASS |
| `maui-fernanda-high-legacy-1.0.0` | `pt-BR` | `MAUI_RESEARCH` | `embedded-high` | `310278` | `7.036` | `526604433` | PASS |
| `maui-fung-premium-2.0.0` | `zh-HK` | `MAUI_RESEARCH` | `embedded-premium` | `241180` | `5.469` | `401287327` | PASS |
| `maui-han-high-2.0.0` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `303600` | `6.884` | `306532559` | PASS |
| `maui-han-premium-1.0.0` | `zh-CN` | `MAUI_RESEARCH` | `embedded-premium` | `329300` | `7.467` | `427490965` | PASS |
| `maui-henrik-high-3.0.0` | `nb-NO` | `MAUI_RESEARCH` | `embedded-high` | `297632` | `6.749` | `396590237` | PASS |
| `maui-isabela-high-1.0.1` | `es-AR` | `MAUI_RESEARCH` | `embedded-high` | `301260` | `6.831` | `429451007` | PASS |
| `maui-isha-high-legacy-2.0.0` | `en-IN` | `MAUI_RESEARCH` | `embedded-high` | `344602` | `7.814` | `516251474` | PASS |
| `maui-isha-premium-2.0.0` | `en-IN` | `MAUI_RESEARCH` | `embedded-premium` | `345224` | `7.828` | `487712524` | PASS |
| `maui-isha-premium-legacy-1.0.0` | `en-IN` | `MAUI_RESEARCH` | `embedded-premium` | `358276` | `8.124` | `516008376` | PASS |
| `maui-isha-pro-5.0.0` | `en-IN` | `MAUI_RESEARCH` | `embedded-pro` | `308322` | `6.991` | `484458878` | PASS |
| `maui-jina-high-3.0.1` | `ko-KR` | `MAUI_RESEARCH` | `embedded-high` | `553976` | `12.562` | `935745824` | PASS |
| `maui-jina-high-4.0.1` | `ko-KR` | `MAUI_RESEARCH` | `embedded-high` | `308004` | `6.984` | `501613441` | PASS |
| `maui-jina-premium-1.0.0` | `ko-KR` | `MAUI_RESEARCH` | `embedded-premium` | `327532` | `7.427` | `531323732` | PASS |
| `maui-joana-high-3.0.0` | `pt-PT` | `MAUI_RESEARCH` | `embedded-high` | `314438` | `7.130` | `495629843` | PASS |
| `maui-joana-high-4.0.0` | `pt-PT` | `MAUI_RESEARCH` | `embedded-high` | `314438` | `7.130` | `495629843` | PASS |
| `maui-joelle-high-1.0.0` | `en-US` | `MAUI_RESEARCH` | `embedded-high` | `249640` | `5.661` | `314828814` | PASS |
| `maui-juan-high-2.0.0` | `es-MX` | `MAUI_RESEARCH` | `embedded-high` | `287888` | `6.528` | `428172240` | PASS |
| `maui-juan-high-3.0.0` | `es-MX` | `MAUI_RESEARCH` | `embedded-high` | `295216` | `6.694` | `423319840` | PASS |
| `maui-karen-high-2.0.0` | `en-AU` | `MAUI_RESEARCH` | `embedded-high` | `261548` | `5.931` | `376683803` | PASS |
| `maui-karen-high-3.0.0` | `en-AU` | `MAUI_RESEARCH` | `embedded-high` | `257836` | `5.847` | `380518782` | PASS |
| `maui-karen-premium-1.0.0` | `en-AU` | `MAUI_RESEARCH` | `embedded-premium` | `286410` | `6.495` | `392257202` | PASS |
| `maui-karen-premium-legacy-1.0.0` | `en-AU` | `MAUI_RESEARCH` | `embedded-premium` | `286410` | `6.495` | `392257202` | PASS |
| `maui-kate-high-2.0.0` | `en-GB` | `MAUI_RESEARCH` | `embedded-high` | `257362` | `5.836` | `347718927` | PASS |
| `maui-kiyara-high-1.0.4` | `hi-IN` | `MAUI_RESEARCH` | `embedded-pro` | `392946` | `8.910` | `588494717` | PASS |
| `maui-kiyara-high-legacy-1.0.4` | `hi-IN` | `MAUI_RESEARCH` | `embedded-high` | `411306` | `9.327` | `622198955` | PASS |
| `maui-kiyara-premium-1.0.1` | `hi-IN` | `MAUI_RESEARCH` | `embedded-premium` | `423042` | `9.593` | `619169430` | PASS |
| `maui-kiyara-premium-legacy-1.0.0` | `hi-IN` | `MAUI_RESEARCH` | `embedded-premium` | `425570` | `9.650` | `624839073` | PASS |
| `maui-klara-high-2.0.0` | `sv-SE` | `MAUI_RESEARCH` | `embedded-high` | `266824` | `6.050` | `389891414` | PASS |
| `maui-krzysztof-high-2.0.0` | `pl-PL` | `MAUI_RESEARCH` | `embedded-high` | `293692` | `6.660` | `373210726` | PASS |
| `maui-lana-high-2.0.0` | `hr-HR` | `MAUI_RESEARCH` | `embedded-high` | `303296` | `6.877` | `452913357` | PASS |
| `maui-lanlan-high-1.0.1` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `375980` | `8.526` | `466861005` | PASS |
| `maui-lee-high-2.0.0` | `en-AU` | `MAUI_RESEARCH` | `embedded-high` | `269010` | `6.100` | `357775418` | PASS |
| `maui-lee-high-legacy-2.0.0` | `en-AU` | `MAUI_RESEARCH` | `embedded-high` | `269010` | `6.100` | `357775418` | PASS |
| `maui-lee-premium-1.0.0` | `en-AU` | `MAUI_RESEARCH` | `embedded-premium` | `277790` | `6.299` | `376930483` | PASS |
| `maui-lili-high-3.0.1` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `527340` | `11.958` | `726668500` | PASS |
| `maui-lili-premium-1.0.0` | `zh-CN` | `MAUI_RESEARCH` | `embedded-premium` | `577900` | `13.104` | `717695543` | PASS |
| `maui-lilian-high-4.0.2` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `492580` | `11.170` | `637655932` | PASS |
| `maui-lilian-premium-1.2.2` | `zh-CN` | `MAUI_RESEARCH` | `embedded-premium` | `539180` | `12.226` | `704578461` | PASS |
| `maui-lilian-premium-3.0.0` | `zh-CN` | `MAUI_RESEARCH` | `embedded-premium` | `496940` | `11.268` | `759619301` | PASS |
| `maui-lisheng-high-1.0.1` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `612040` | `13.878` | `824644498` | PASS |
| `maui-luca-high-3.0.0` | `it-IT` | `MAUI_RESEARCH` | `embedded-high` | `294918` | `6.687` | `473147232` | PASS |
| `maui-maged-high-4.0.0` | `ar-001` | `MAUI_RESEARCH` | `embedded-high` | `380178` | `8.621` | `546279317` | PASS |
| `maui-maged-high-4.0.1` | `ar-001` | `MAUI_RESEARCH` | `embedded-high` | `499344` | `11.323` | `755899706` | PASS |
| `maui-maged-premium-1.0.0` | `ar-001` | `MAUI_RESEARCH` | `embedded-premium` | `525090` | `11.907` | `773311207` | PASS |
| `maui-maged-premium-legacy-1.0.0` | `ar-001` | `MAUI_RESEARCH` | `embedded-premium` | `515190` | `11.682` | `788370737` | PASS |
| `maui-magnus-high-4.0.0` | `da-DK` | `MAUI_RESEARCH` | `embedded-high` | `274514` | `6.225` | `391851653` | PASS |
| `maui-malcolm-high-2.0.0` | `en-GB` | `MAUI_RESEARCH` | `embedded-high` | `249610` | `5.660` | `342948827` | PASS |
| `maui-malcolm-premium-1.0.0` | `en-GB` | `MAUI_RESEARCH` | `embedded-premium` | `277780` | `6.299` | `318310505` | PASS |
| `maui-mariam-high-1.0.0` | `ar-001` | `MAUI_RESEARCH` | `embedded-high` | `430978` | `9.773` | `719443573` | PASS |
| `maui-mariam-high-1.1.0` | `ar-001` | `MAUI_RESEARCH` | `embedded-high` | `439498` | `9.966` | `737019491` | PASS |
| `maui-mariska-premium-1.0.0` | `hu-HU` | `MAUI_RESEARCH` | `embedded-premium` | `342954` | `7.777` | `521341178` | PASS |
| `maui-marisol-high-3.1.1` | `es-ES` | `MAUI_RESEARCH` | `embedded-pro` | `237558` | `5.387` | `410347089` | PASS |
| `maui-marisol-high-4.0.0` | `es-ES` | `MAUI_RESEARCH` | `embedded-high` | `267020` | `6.055` | `441574024` | PASS |
| `maui-marisol-premium-2.0.1` | `es-ES` | `MAUI_RESEARCH` | `embedded-premium` | `266760` | `6.049` | `457351131` | PASS |
| `maui-matilda-high-1.0.0` | `en-AU` | `MAUI_RESEARCH` | `embedded-high` | `276276` | `6.265` | `370598809` | PASS |
| `maui-matilda-high-2.0.0` | `en-AU` | `MAUI_RESEARCH` | `embedded-high` | `276276` | `6.265` | `370598809` | PASS |
| `maui-matilda-premium-1.0.0` | `en-AU` | `MAUI_RESEARCH` | `embedded-premium` | `322134` | `7.305` | `394298780` | PASS |
| `maui-matilda-premium-legacy-1.0.0` | `en-AU` | `MAUI_RESEARCH` | `embedded-premium` | `322134` | `7.305` | `394298780` | PASS |
| `maui-meijia-high-1.0.0` | `zh-TW` | `MAUI_RESEARCH` | `embedded-high` | `501160` | `11.364` | `843418921` | PASS |
| `maui-meijia-premium-1.0.0` | `zh-TW` | `MAUI_RESEARCH` | `embedded-premium` | `541260` | `12.273` | `1110052251` | PASS |
| `maui-meijia-premium-2.0.0` | `zh-TW` | `MAUI_RESEARCH` | `embedded-premium` | `524980` | `11.904` | `894613461` | PASS |
| `maui-minsu-high-1.0.0` | `ko-KR` | `MAUI_RESEARCH` | `embedded-high` | `543476` | `12.324` | `768730385` | PASS |
| `maui-monica-high-3.0.0` | `es-ES` | `MAUI_RESEARCH` | `embedded-high` | `211252` | `4.790` | `343678410` | PASS |
| `maui-montserrat-high-2.0.1` | `ca-ES` | `MAUI_RESEARCH` | `embedded-high` | `257132` | `5.831` | `319883826` | PASS |
| `maui-narisa-high-1.1.0` | `th-TH` | `MAUI_RESEARCH` | `embedded-high` | `406190` | `9.211` | `552711805` | PASS |
| `maui-nathan-high-1.0.0` | `en-US` | `MAUI_RESEARCH` | `embedded-high` | `230398` | `5.224` | `230070885` | PASS |
| `maui-nathan-high-2.0.0` | `en-US` | `MAUI_RESEARCH` | `embedded-high` | `247156` | `5.604` | `257194373` | PASS |
| `maui-nicolas-high-2.0.0` | `fr-CA` | `MAUI_RESEARCH` | `embedded-high` | `267736` | `6.071` | `375730671` | PASS |
| `maui-noelle-high-1.0.0` | `en-US` | `MAUI_RESEARCH` | `embedded-high` | `242342` | `5.495` | `309740621` | PASS |
| `maui-nora-high-2.1.0` | `nb-NO` | `MAUI_RESEARCH` | `embedded-high` | `313028` | `7.098` | `438838424` | PASS |
| `maui-nora-high-4.0.0` | `nb-NO` | `MAUI_RESEARCH` | `embedded-high` | `264962` | `6.008` | `402240163` | PASS |
| `maui-nuri-high-1.0.0` | `ko-KR` | `MAUI_RESEARCH` | `embedded-high` | `327098` | `7.417` | `551312483` | PASS |
| `maui-oskar-high-1.0.0` | `sv-SE` | `MAUI_RESEARCH` | `embedded-high` | `280248` | `6.355` | `413417834` | PASS |
| `maui-oskar-high-2.0.0` | `sv-SE` | `MAUI_RESEARCH` | `embedded-high` | `273626` | `6.205` | `379512228` | PASS |
| `maui-otoya-high-1.0.0` | `ja-JP` | `MAUI_RESEARCH` | `embedded-high` | `335318` | `7.604` | `582050877` | PASS |
| `maui-paola-high-3.0.0` | `it-IT` | `MAUI_RESEARCH` | `embedded-high` | `320206` | `7.261` | `546879740` | PASS |
| `maui-paulina-high-2.0.0` | `es-MX` | `MAUI_RESEARCH` | `embedded-high` | `308018` | `6.985` | `470368717` | PASS |
| `maui-petra-high-3.1.0` | `de-DE` | `MAUI_RESEARCH` | `embedded-high` | `295278` | `6.696` | `421969706` | PASS |
| `maui-petra-premium-2.0.0` | `de-DE` | `MAUI_RESEARCH` | `embedded-premium` | `310878` | `7.049` | `443117730` | PASS |
| `maui-rishi-high-2.0.1` | `en-IN` | `MAUI_RESEARCH` | `embedded-high` | `305360` | `6.924` | `413867789` | PASS |
| `maui-rishi-high-3.0.0` | `en-IN` | `MAUI_RESEARCH` | `embedded-high` | `318508` | `7.222` | `428021282` | PASS |
| `maui-sangeeta-high-2.0.0` | `en-IN` | `MAUI_RESEARCH` | `embedded-high` | `269574` | `6.113` | `386955064` | PASS |
| `maui-sara-high-3.0.0` | `da-DK` | `MAUI_RESEARCH` | `embedded-high` | `317372` | `7.197` | `456181730` | PASS |
| `maui-sara-high-legacy-3.0.0` | `da-DK` | `MAUI_RESEARCH` | `embedded-high` | `317372` | `7.197` | `456181730` | PASS |
| `maui-serena-high-4.0.0` | `en-GB` | `MAUI_RESEARCH` | `embedded-high` | `268342` | `6.085` | `385283667` | PASS |
| `maui-serena-premium-1.0.0` | `en-GB` | `MAUI_RESEARCH` | `embedded-premium` | `277370` | `6.290` | `387759294` | PASS |
| `maui-shanshan-high-1.0.0` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `355300` | `8.057` | `495336478` | PASS |
| `maui-shasha-high-2.0.0` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `352220` | `7.987` | `459971946` | PASS |
| `maui-sinji-high-1.0.1` | `zh-HK` | `MAUI_RESEARCH` | `embedded-high` | `541640` | `12.282` | `1039588550` | PASS |
| `maui-sinji-premium-1.1.0` | `zh-HK` | `MAUI_RESEARCH` | `embedded-premium` | `554900` | `12.583` | `1061879289` | PASS |
| `maui-sinji-premium-2.0.1` | `zh-HK` | `MAUI_RESEARCH` | `embedded-premium` | `544340` | `12.343` | `1851804988` | PASS |
| `maui-soledad-high-2.0.0` | `es-CO` | `MAUI_RESEARCH` | `embedded-high` | `286828` | `6.504` | `465430148` | PASS |
| `maui-stephanie-high-1.0.0` | `en-GB` | `MAUI_RESEARCH` | `embedded-high` | `260636` | `5.910` | `326534724` | PASS |
| `maui-susan-high-2.0.0` | `en-US` | `MAUI_RESEARCH` | `embedded-high` | `235356` | `5.337` | `353338045` | PASS |
| `maui-taotao-high-1.0.0` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `539440` | `12.232` | `810566999` | PASS |
| `maui-tarik-high-2.1.0` | `ar-001` | `MAUI_RESEARCH` | `embedded-high` | `427448` | `9.693` | `632472371` | PASS |
| `maui-thomas-high-3.0.0` | `fr-FR` | `MAUI_RESEARCH` | `embedded-high` | `325852` | `7.389` | `457558139` | PASS |
| `maui-tiantian-high-1.0.0` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `540980` | `12.267` | `899996189` | PASS |
| `maui-tina-high-1.1.2` | `sl-SI` | `MAUI_RESEARCH` | `embedded-high` | `294640` | `6.681` | `411615107` | PASS |
| `maui-tingting-high-2.1.1` | `zh-CN` | `MAUI_RESEARCH` | `embedded-high` | `543180` | `12.317` | `774834428` | PASS |
| `maui-tom-high-3.0.1` | `en-US` | `MAUI_RESEARCH` | `embedded-high` | `257160` | `5.831` | `339463276` | PASS |
| `maui-veena-high-3.0.0` | `en-IN` | `MAUI_RESEARCH` | `embedded-high` | `277406` | `6.290` | `468670431` | PASS |
| `maui-viktor-high-2.0.0` | `de-DE` | `MAUI_RESEARCH` | `embedded-high` | `368798` | `8.363` | `493013899` | PASS |
| `maui-wing-premium-1.0.0` | `zh-HK` | `MAUI_RESEARCH` | `embedded-premium` | `456340` | `10.348` | `750779788` | PASS |
| `maui-ximena-high-1.0.0` | `es-CO` | `MAUI_RESEARCH` | `embedded-high` | `322300` | `7.308` | `522400842` | PASS |
| `maui-yannick-high-2.0.0` | `de-DE` | `MAUI_RESEARCH` | `embedded-high` | `345890` | `7.843` | `500700179` | PASS |
| `maui-yelda-high-2.0.2` | `tr-TR` | `MAUI_RESEARCH` | `embedded-high` | `376686` | `8.542` | `581507740` | PASS |
| `maui-yue-premium-2.1.0` | `zh-CN` | `MAUI_RESEARCH` | `embedded-premium` | `509260` | `11.548` | `608307172` | PASS |
| `maui-yun-premium-1.0.0` | `zh-CN` | `MAUI_RESEARCH` | `embedded-premium` | `496940` | `11.268` | `665428016` | PASS |
| `maui-yuna-high-7.1.0` | `ko-KR` | `MAUI_RESEARCH` | `embedded-high` | `318832` | `7.230` | `528003787` | PASS |
| `maui-yuna-premium-4.0.0` | `ko-KR` | `MAUI_RESEARCH` | `embedded-premium` | `597006` | `13.538` | `969010885` | PASS |
| `maui-yuri-high-2.0.0` | `ru-RU` | `MAUI_RESEARCH` | `embedded-high` | `287698` | `6.524` | `380991341` | PASS |
| `maui-yuri-high-legacy-2.0.0` | `ru-RU` | `MAUI_RESEARCH` | `embedded-high` | `287698` | `6.524` | `380991341` | PASS |
| `maui-zoe-high-3.0.0` | `en-US` | `MAUI_RESEARCH` | `embedded-high` | `226392` | `5.134` | `278485570` | PASS |
| `maui-zoe-premium-2.0.0` | `en-US` | `MAUI_RESEARCH` | `embedded-premium` | `206256` | `4.677` | `312606262` | PASS |
| `maui-zosia-high-2.0.1` | `pl-PL` | `MAUI_RESEARCH` | `embedded-high` | `334934` | `7.595` | `510666381` | PASS |
| `maui-zuzana-high-1.0.2` | `cs-CZ` | `MAUI_RESEARCH` | `embedded-high` | `313328` | `7.105` | `417866139` | PASS |
| `maui-zuzana-premium-1.0.1` | `cs-CZ` | `MAUI_RESEARCH` | `embedded-premium` | `334208` | `7.578` | `455064375` | PASS |
| `melina-high-3.0.2` | `el-GR` | `VOCALIZER` | `embedded-high` | `350608` | `7.950` | `573874001` | PASS |
| `milena-compact-1.0.5` | `ru-RU` | `VOCALIZER` | `embedded-compact` | `258500` | `5.862` | `412084502` | PASS |
| `milena-high-1.0.6` | `ru-RU` | `VOCALIZER` | `embedded-high` | `256042` | `5.806` | `437043008` | PASS |
| `miren-high-2.0.0` | `eu-ES` | `VOCALIZER` | `embedded-high` | `279104` | `6.329` | `441008464` | PASS |
| `moira-high-2.0.0` | `en-IE` | `VOCALIZER` | `embedded-high` | `257076` | `5.829` | `347670831` | PASS |
| `monica-compact-1.0.1` | `es-ES` | `VOCALIZER` | `embedded-compact` | `205260` | `4.654` | `314074147` | PASS |
| `neel-high-1.0.4` | `hi-IN` | `VOCALIZER` | `embedded-high` | `341726` | `7.749` | `510084184` | PASS |
| `nikos-high-2.0.1` | `el-GR` | `VOCALIZER` | `embedded-high` | `332730` | `7.545` | `499339917` | PASS |
| `oliver-high-2.1.4` | `en-GB` | `VOCALIZER` | `embedded-high` | `227128` | `5.150` | `321292232` | PASS |
| `onni-high-2.0.0` | `fi-FI` | `VOCALIZER` | `embedded-high` | `338126` | `7.667` | `443765013` | PASS |
| `openevv-enu-source-d3bd41d` | `en-US` | `OPENEVV` | `openevv-enu` | `127908` | `2.900` | `71187607` | PASS |
| `openevv-frfr-source-d3bd41d` | `fr-FR` | `OPENEVV` | `openevv-frfr` | `252780` | `5.732` | `144001292` | PASS |
| `paya-high-1.0.3` | `bn-IN` | `VOCALIZER` | `embedded-high` | `434392` | `9.850` | `729812118` | PASS |
| `samantha-compact-1.0.2` | `en-US` | `VOCALIZER` | `embedded-compact` | `227260` | `5.153` | `371814817` | PASS |
| `samantha-high-2.0.0` | `en-US` | `VOCALIZER` | `embedded-high` | `227552` | `5.160` | `310444524` | PASS |
| `satu-high-2.0.1` | `fi-FI` | `VOCALIZER` | `embedded-high` | `330054` | `7.484` | `504030260` | PASS |
| `sinji-pro-2.0.3` | `zh-HK` | `VOCALIZER` | `embedded-pro` | `529320` | `12.003` | `1735976837` | PASS |
| `siri-aaron-natural-5030` | `en-US` | `SIRI_RESEARCH` | `siri-natural-5030` | `111132` | `2.520` | `63821086` | PASS |
| `siri-aleksei-source-1112` | `ru-RU` | `SIRI_RESEARCH` | `siri-source-1112` | `147294` | `3.340` | `88128347` | PASS |
| `siri-aman-neuralax-1027` | `en-IN` | `SIRI_RESEARCH` | `siri-neuralax-1027` | `95696` | `2.170` | `77894920` | PASS |
| `siri-francesca-neural-1061` | `it-IT` | `SIRI_RESEARCH` | `siri-source-1061` | `109368` | `2.480` | `73515854` | PASS |
| `siri-helena-neural-1068` | `de-DE` | `SIRI_RESEARCH` | `siri-source-1068` | `119952` | `2.720` | `80473548` | PASS |
| `siri-luisa-neural-1011` | `es-ES` | `SIRI_RESEARCH` | `siri-source-1011` | `102312` | `2.320` | `61306010` | PASS |
| `siri-marie-neural-1076` | `fr-FR` | `SIRI_RESEARCH` | `siri-neural-1076` | `120834` | `2.740` | `62571581` | PASS |
| `siri-minji-neural-1039` | `ko-KR` | `SIRI_RESEARCH` | `siri-source-1039` | `142002` | `3.220` | `78631408` | PASS |
| `siri-oren-neural-1033` | `ja-JP` | `SIRI_RESEARCH` | `siri-source-1033` | `149058` | `3.380` | `99402263` | PASS |
| `siri-simone-natural-5029` | `en-US` | `SIRI_RESEARCH` | `siri-natural-5029` | `110250` | `2.500` | `49146075` | PASS |
| `siri-simone-neural-1276` | `en-US` | `SIRI_RESEARCH` | `siri-neural-1276` | `108044` | `2.450` | `59744415` | PASS |
| `siri-tara-bn-neuralax-1029` | `bn-IN` | `SIRI_RESEARCH` | `siri-neuralax-1029` | `119070` | `2.700` | `84783660` | PASS |
| `siri-tara-gu-neuralax-1029` | `gu-IN` | `SIRI_RESEARCH` | `siri-neuralax-1029` | `117746` | `2.670` | `86234380` | PASS |
| `siri-tara-hi-neuralax-1029` | `hi-IN` | `SIRI_RESEARCH` | `siri-neuralax-1029` | `118188` | `2.680` | `75668800` | PASS |
| `siri-tara-mr-neuralax-1029` | `mr-IN` | `SIRI_RESEARCH` | `siri-neuralax-1029` | `138032` | `3.130` | `96134122` | PASS |
| `siri-tara-neuralax-1029` | `en-IN` | `SIRI_RESEARCH` | `siri-neuralax-1029` | `94374` | `2.140` | `71877543` | PASS |
| `siri-tara-or-neuralax-1029` | `or-IN` | `SIRI_RESEARCH` | `siri-neuralax-1029` | `129212` | `2.930` | `99264515` | PASS |
| `siri-tara-pa-neuralax-1029` | `pa-IN` | `SIRI_RESEARCH` | `siri-neuralax-1029` | `139796` | `3.170` | `100222978` | PASS |
| `siri-xander-neural-1045` | `en-ZA` | `SIRI_RESEARCH` | `siri-source-1045` | `89964` | `2.040` | `54853848` | PASS |
| `siri-yelena-neural-1125` | `ru-RU` | `SIRI_RESEARCH` | `siri-neural-1125` | `116864` | `2.650` | `92002764` | PASS |
| `siri-yelena-source-1125` | `ru-RU` | `SIRI_RESEARCH` | `siri-source-1125` | `154790` | `3.510` | `97887623` | PASS |
| `sora-high-5.0.1` | `ko-KR` | `VOCALIZER` | `embedded-high` | `601692` | `13.644` | `933757807` | PASS |
| `tessa-high-1.0.2` | `en-ZA` | `VOCALIZER` | `embedded-high` | `297288` | `6.741` | `419470842` | PASS |
| `thomas-compact-1.1.1` | `fr-FR` | `VOCALIZER` | `embedded-compact` | `241780` | `5.483` | `430915874` | PASS |
| `vani-high-2.0.0` | `ta-IN` | `VOCALIZER` | `embedded-high` | `378830` | `8.590` | `645315323` | PASS |
| `xander-high-1.1.5` | `nl-NL` | `VOCALIZER` | `embedded-high` | `289496` | `6.565` | `410152889` | PASS |
