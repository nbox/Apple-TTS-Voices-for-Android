[English](../../README.md) · **Русский** · [中文](README.zh.md) · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Deutsch](README.de.md) · [Português](README.pt.md) · [한국어](README.ko.md) · [日本語](README.ja.md)
<details>
<summary><strong>Other TTS languages</strong> (37)</summary>

[العربية](README.ar.md) · [Български](README.bg.md) · [भोजपुरी](README.bho.md) · [বাংলা](README.bn.md) · [Català](README.ca.md) · [Čeština](README.cs.md) · [Dansk](README.da.md) · [Ελληνικά](README.el.md) · [Euskara](README.eu.md) · [فارسی](README.fa.md) · [Suomi](README.fi.md) · [Galego](README.gl.md) · [ગુજરાતી](README.gu.md) · [עברית](README.he.md) · [हिन्दी](README.hi.md) · [Hrvatski](README.hr.md) · [Magyar](README.hu.md) · [Bahasa Indonesia](README.id.md) · [ಕನ್ನಡ](README.kn.md) · [मराठी](README.mr.md) · [Bahasa Melayu](README.ms.md) · [Norsk bokmål](README.nb.md) · [Nederlands](README.nl.md) · [ଓଡ଼ିଆ](README.or.md) · [ਪੰਜਾਬੀ](README.pa.md) · [Polski](README.pl.md) · [Română](README.ro.md) · [Slovenčina](README.sk.md) · [Slovenščina](README.sl.md) · [Svenska](README.sv.md) · [தமிழ்](README.ta.md) · [తెలుగు](README.te.md) · [ไทย](README.th.md) · [Türkçe](README.tr.md) · [Українська](README.uk.md) · [Tiếng Việt](README.vi.md) · [吴语](README.wuu.md)

</details>


# Apple TTS Voices for Android

<p align="center">
  <img src="../branding/apple-tts-voices-for-android.png" width="180" alt="Apple TTS Voices for Android" />
</p>

**Apple TTS Voices for Android переносит голосовые профили Apple на Android и превращает их в локальный многоязычный TTS-сервис.** Приложение объединяет 243 точных профиля в 67 региональных локалях: выберите язык и голос, скачайте проверенный пакет и используйте речь локально через системный Android `TextToSpeechService` — в том числе без облачного синтеза после установки модели.

## Скачать

- [GitHub Releases](https://github.com/nbox/Apple-TTS-Voices-for-Android/releases/latest)

## Скриншоты

<p align="center">
  <img src="../screenshots/01-language-list.png" width="190" alt="Каталог языков и локальных голосов Apple на Android" />
  <img src="../screenshots/02-voice-picker.png" width="190" alt="Выбор регионального TTS-голоса" />
  <img src="../screenshots/03-voice-settings.png" width="190" alt="Настройки скорости, высоты и громкости TTS-голоса" />
  <img src="../screenshots/04-interface-settings.png" width="190" alt="Настройки языка интерфейса приложения" />
</p>

## Возможности приложения

- 243 голосовых профиля в 67 локалях и 47 языковых кодах;
- поиск по языку, региону, имени голоса, качеству и версии;
- WAV-предпрослушивание до загрузки модели;
- загрузка точного пакета с проверкой TLS, размера, SHA-256 и безопасной распаковки;
- локальный Android `TextToSpeechService`;
- настройка скорости, высоты и громкости речи;
- сохранение выбранного голоса и параметров;
- атомарная активация пакета, rollback и защита рабочего голоса;
- раздельные model и preview repositories с immutable manifest и provenance;
- backend-пути Vocalizer, Maui, Siri, Eloquence и OpenEVV.

## Основные языки интерфейса

Интерфейс автоматически использует язык системы Android. Его также можно вручную выбрать в настройках приложения. Доступны: **English** (`en`) · **中文** (`zh`) · **Español** (`es`) · **Français** (`fr`) · **Italiano** (`it`) · **한국어** (`ko`) · **Deutsch** (`de`) · **Русский** (`ru`) · **Português** (`pt`) · **日本語** (`ja`).

Названия голосов и текст синтеза остаются в исходной локали модели; переводится именно интерфейс приложения. Полный каталог локалей и моделей приведён ниже.

## Языки и регионы

Каталог включает **243 голосовых профиля**, **67 локалей** и **47 языковых кодов**. Ниже приведён полный каталог: каждая локаль раскрывается отдельно, а внутри перечислены все доступные TTS-модели, версии и точные идентификаторы профилей.

<details><summary><strong>ar-001</strong> — Арабский — международный регион (8 моделей)</summary>

- Laila — `2-0-1` · `laila-high-2.0.1`
- Maged — `2-0-0` · `maui-maged-high-4.0.0`
- Maged — `5-0-0` · `maui-maged-high-4.0.1`
- Maged — `3-0-0` · `maui-maged-premium-1.0.0`
- Maged — `1-0-0` · `maui-maged-premium-legacy-1.0.0`
- Mariam — `1-0-3` · `maui-mariam-high-1.0.0`
- Mariam — `4-0-0` · `maui-mariam-high-1.1.0`
- Tarik — `2-1-1` · `maui-tarik-high-2.1.0`

</details>
<details><summary><strong>bg-BG</strong> — Болгарский — Болгария (1 модель)</summary>

- Daria — `2-1-1` · `daria-high-2.1.1`

</details>
<details><summary><strong>bho-IN</strong> — Бходжпури — Индия (1 модель)</summary>

- Jaya — `1-1-1` · `jaya-high-1.1.1`

</details>
<details><summary><strong>bn-IN</strong> — Бенгальский — Индия (2 модели)</summary>

- Paya — `1-0-3` · `paya-high-1.0.3`
- Tara — `tara-1029` · `siri-tara-bn-neuralax-1029`

</details>
<details><summary><strong>ca-ES</strong> — Каталанский — Испания (2 модели)</summary>

- Jordi — `2-0-0` · `jordi-high-2.0.0`
- Montserrat — `2-0-1` · `maui-montserrat-high-2.0.1`

</details>
<details><summary><strong>ca-ES-u-sd-esvc</strong> — Каталанский — Испания, валенсийский вариант (1 модель)</summary>

- Empar — `2-0-0` · `empar-high-2.0.0`

</details>
<details><summary><strong>cs-CZ</strong> — Чешский — Чехия (3 модели)</summary>

- Iveta — `1-1-5` · `iveta-high-1.1.5`
- Zuzana — `1-0-2` · `maui-zuzana-high-1.0.2`
- Zuzana — `1-0-1` · `maui-zuzana-premium-1.0.1`

</details>
<details><summary><strong>da-DK</strong> — Датский — Дания (4 модели)</summary>

- Magnus — `3-0-0` · `magnus-high-3.0.0`
- Magnus — `4-0-0` · `maui-magnus-high-4.0.0`
- Sara — `3-0-0` · `maui-sara-high-3.0.0`
- Sara — `2-1-1` · `maui-sara-high-legacy-3.0.0`

</details>
<details><summary><strong>de-DE</strong> — Немецкий — Германия (8 моделей)</summary>

- Anna — `1-2-0` · `anna-high-1.2.0`
- Anna — `1-0-0` · `maui-anna-premium-1.0.0`
- Helena — `helena-1068` · `siri-helena-neural-1068`
- Markus — `1-2-0` · `markus-high-1.2.0`
- Petra — `7-3-0` · `maui-petra-high-3.1.0`
- Petra — `6-2-0` · `maui-petra-premium-2.0.0`
- Viktor — `3-0-0` · `maui-viktor-high-2.0.0`
- Yannick — `3-0-0` · `maui-yannick-high-2.0.0`

</details>
<details><summary><strong>el-GR</strong> — Греческий — Греция (2 модели)</summary>

- Melina — `3-0-2` · `melina-high-3.0.2`
- Nikos — `2-0-1` · `nikos-high-2.0.1`

</details>
<details><summary><strong>en-AU</strong> — Английский — Австралия (11 моделей)</summary>

- Karen — `2-0-0` · `maui-karen-high-2.0.0`
- Karen — `3-0-0` · `maui-karen-high-3.0.0`
- Karen — `2-0-0` · `maui-karen-premium-1.0.0`
- Karen — `1-0-1` · `maui-karen-premium-legacy-1.0.0`
- Lee — `3-0-0` · `maui-lee-high-2.0.0`
- Lee — `2-0-0` · `maui-lee-high-legacy-2.0.0`
- Lee — `2-0-0` · `maui-lee-premium-1.0.0`
- Matilda — `1-0-0` · `maui-matilda-high-1.0.0`
- Matilda — `2-0-0` · `maui-matilda-high-2.0.0`
- Matilda — `2-0-0` · `maui-matilda-premium-1.0.0`
- Matilda — `1-0-0` · `maui-matilda-premium-legacy-1.0.0`

</details>
<details><summary><strong>en-GB</strong> — Английский — Великобритания (8 моделей)</summary>

- Daniel — `2-0-1` · `maui-daniel-high-2.0.0`
- Kate — `2-0-0` · `maui-kate-high-2.0.0`
- Malcolm — `5-0-0` · `maui-malcolm-high-2.0.0`
- Malcolm — `2-0-0` · `maui-malcolm-premium-1.0.0`
- Oliver — `2-1-4` · `oliver-high-2.1.4`
- Serena — `4-0-1` · `maui-serena-high-4.0.0`
- Serena — `1-0-1` · `maui-serena-premium-1.0.0`
- Stephanie — `1-0-0` · `maui-stephanie-high-1.0.0`

</details>
<details><summary><strong>en-GB-u-sd-gbsct</strong> — Английский — Великобритания, шотландский вариант (1 модель)</summary>

- Fiona — `1-0-2` · `fiona-high-1.0.2`

</details>
<details><summary><strong>en-IE</strong> — Английский — Ирландия (1 модель)</summary>

- Moira — `2-0-0` · `moira-high-2.0.0`

</details>
<details><summary><strong>en-IN</strong> — Английский — Индия (10 моделей)</summary>

- Aman — `aman-1027` · `siri-aman-neuralax-1027`
- Isha — `2-0-0` · `maui-isha-high-legacy-2.0.0`
- Isha — `4-0-0` · `maui-isha-premium-2.0.0`
- Isha — `1-0-0` · `maui-isha-premium-legacy-1.0.0`
- Isha — `5-0-0` · `maui-isha-pro-5.0.0`
- Rishi — `2-0-1` · `maui-rishi-high-2.0.1`
- Rishi — `3-0-0` · `maui-rishi-high-3.0.0`
- Sangeeta — `2-0-0` · `maui-sangeeta-high-2.0.0`
- Tara — `tara-1029` · `siri-tara-neuralax-1029`
- Veena — `3-0-0` · `maui-veena-high-3.0.0`

</details>
<details><summary><strong>en-US</strong> — Английский — США (19 моделей)</summary>

- Aaron — `aaron-natural-5030` · `siri-aaron-natural-5030`
- Allison — `2-0-0` · `allison-high-2.0.0`
- Ava — `6-0-0` · `maui-ava-high-6.0.0`
- Ava — `2-0-5` · `maui-ava-premium-1.0.0`
- Evan — `2-0-1` · `maui-evan-high-1.0.1`
- Joelle — `2-2-1` · `maui-joelle-high-1.0.0`
- Nathan — `2-0-0` · `maui-nathan-high-1.0.0`
- Nathan — `3-0-0` · `maui-nathan-high-2.0.0`
- Noelle — `2-2-1` · `maui-noelle-high-1.0.0`
- OpenEVV — `openevv-enu-d3bd41d` · `openevv-enu-source-d3bd41d`
- Reed — `eci-enu-6.1` · `eloquence-reed-enu-6.1`
- Samantha — `1-0-2` · `samantha-compact-1.0.2`
- Samantha — `2-0-0` · `samantha-high-2.0.0`
- Simone — `simone-natural-5029` · `siri-simone-natural-5029`
- Simone — `simone-1276` · `siri-simone-neural-1276`
- Susan — `2-0-0` · `maui-susan-high-2.0.0`
- Tom — `4-1-1` · `maui-tom-high-3.0.1`
- Zoe — `3-0-1` · `maui-zoe-high-3.0.0`
- Zoe — `3-0-2` · `maui-zoe-premium-2.0.0`

</details>
<details><summary><strong>en-ZA</strong> — Английский — Южная Африка (2 модели)</summary>

- Tessa — `1-0-2` · `tessa-high-1.0.2`
- Xander — `xander-1045` · `siri-xander-neural-1045`

</details>
<details><summary><strong>es-AR</strong> — Испанский — Аргентина (2 модели)</summary>

- Diego — `2-0-0` · `diego-high-2.0.0`
- Isabela — `1-0-5` · `maui-isabela-high-1.0.1`

</details>
<details><summary><strong>es-CL</strong> — Испанский — Чили (1 модель)</summary>

- Francisca — `1-0-1` · `francisca-high-1.0.1`

</details>
<details><summary><strong>es-CO</strong> — Испанский — Колумбия (3 модели)</summary>

- Carlos — `2-0-0` · `carlos-high-2.0.0`
- Soledad — `2-0-1` · `maui-soledad-high-2.0.0`
- Ximena — `1-0-2` · `maui-ximena-high-1.0.0`

</details>
<details><summary><strong>es-ES</strong> — Испанский — Испания (7 моделей)</summary>

- Jorge — `2-1-0` · `jorge-high-2.1.0`
- Luisa — `luisa-1011` · `siri-luisa-neural-1011`
- Marisol — `3-1-3` · `maui-marisol-high-3.1.1`
- Marisol — `3-0-0` · `maui-marisol-high-4.0.0`
- Marisol — `3-0-4` · `maui-marisol-premium-2.0.1`
- Monica — `1-0-1` · `monica-compact-1.0.1`
- Monica — `3-0-0` · `maui-monica-high-3.0.0`

</details>
<details><summary><strong>es-MX</strong> — Испанский — Мексика (4 модели)</summary>

- Angelica — `2-0-0` · `angelica-high-2.0.0`
- Juan — `2-0-0` · `maui-juan-high-2.0.0`
- Juan — `3-0-0` · `maui-juan-high-3.0.0`
- Paulina — `2-0-1` · `maui-paulina-high-2.0.0`

</details>
<details><summary><strong>eu-ES</strong> — Баскский — Испания (1 модель)</summary>

- Miren — `2-0-0` · `miren-high-2.0.0`

</details>
<details><summary><strong>fa-IR</strong> — Персидский — Иран (1 модель)</summary>

- Dariush — `1-0-4` · `dariush-high-1.0.4`

</details>
<details><summary><strong>fi-FI</strong> — Финский — Финляндия (2 модели)</summary>

- Onni — `2-0-0` · `onni-high-2.0.0`
- Satu — `2-0-1` · `satu-high-2.0.1`

</details>
<details><summary><strong>fr-BE</strong> — Французский — Бельгия (1 модель)</summary>

- Aude — `1-0-0` · `maui-aude-high-1.0.0`

</details>
<details><summary><strong>fr-CA</strong> — Французский — Канада (6 моделей)</summary>

- Amelie — `1-1-1` · `maui-amelie-high-1.1.1`
- Amelie — `1-0-0` · `maui-amelie-premium-legacy-1.0.0`
- Amelie — `2-0-1` · `maui-amelie-pro-2.0.1`
- Chantal — `2-1-0` · `maui-chantal-high-2.1.0`
- Français canadien — `eci-frc-6.1` · `eloquence-frc-6.1`
- Nicolas — `2-0-0` · `maui-nicolas-high-2.0.0`

</details>
<details><summary><strong>fr-FR</strong> — Французский — Франция (8 моделей)</summary>

- Audrey — `2-2-0` · `maui-audrey-high-2.2.0`
- Audrey — `2-1-2` · `maui-audrey-premium-3.1.0`
- Audrey — `2-0-2` · `maui-audrey-premium-legacy-3.1.0`
- Aurelie — `3-0-0` · `maui-aurelie-high-3.0.0`
- Marie — `marie-1076` · `siri-marie-neural-1076`
- OpenEVV — `openevv-frfr-d3bd41d` · `openevv-frfr-source-d3bd41d`
- Thomas — `1-1-1` · `thomas-compact-1.1.1`
- Thomas — `3-0-0` · `maui-thomas-high-3.0.0`

</details>
<details><summary><strong>gl-ES</strong> — Галисийский — Испания (1 модель)</summary>

- Carmela — `2-0-0` · `carmela-high-2.0.0`

</details>
<details><summary><strong>gu-IN</strong> — Гуджарати — Индия (1 модель)</summary>

- Tara — `tara-1029` · `siri-tara-gu-neuralax-1029`

</details>
<details><summary><strong>he-IL</strong> — Иврит — Израиль (1 модель)</summary>

- Carmit — `2-0-1` · `carmit-high-2.0.1`

</details>
<details><summary><strong>hi-IN</strong> — Хинди — Индия (7 моделей)</summary>

- Kiyara — `3-0-0` · `maui-kiyara-high-1.0.4`
- Kiyara — `1-0-1` · `maui-kiyara-high-legacy-1.0.4`
- Kiyara — `3-0-0` · `maui-kiyara-premium-1.0.1`
- Kiyara — `1-0-0` · `maui-kiyara-premium-legacy-1.0.0`
- Lekha — `1-1-3` · `lekha-high-1.1.3`
- Neel — `1-0-4` · `neel-high-1.0.4`
- Tara — `tara-1029` · `siri-tara-hi-neuralax-1029`

</details>
<details><summary><strong>hr-HR</strong> — Хорватский — Хорватия (1 модель)</summary>

- Lana — `2-0-0` · `maui-lana-high-2.0.0`

</details>
<details><summary><strong>hu-HU</strong> — Венгерский — Венгрия (2 модели)</summary>

- Mariska — `2-0-3` · `mariska-high-2.0.3`
- Mariska — `1-0-0` · `maui-mariska-premium-1.0.0`

</details>
<details><summary><strong>id-ID</strong> — Индонезийский — Индонезия (1 модель)</summary>

- Damayanti — `2-0-1` · `damayanti-high-2.0.1`

</details>
<details><summary><strong>it-IT</strong> — Итальянский — Италия (11 моделей)</summary>

- Alice — `4-0-1` · `maui-alice-high-4.0.1`
- Emma — `2-0-1` · `maui-emma-high-2.0.1`
- Emma — `5-0-1` · `maui-emma-high-5.0.0`
- Emma — `5-0-1` · `maui-emma-premium-5.0.1`
- Emma — `3-0-0` · `maui-emma-premium-legacy-3.0.0`
- Federica — `3-0-0` · `maui-federica-high-3.0.0`
- Federica — `2-0-1` · `maui-federica-premium-2.0.0`
- Francesca — `francesca-1061` · `siri-francesca-neural-1061`
- Italiano — `eci-ita-6.1` · `eloquence-ita-6.1`
- Luca — `3-0-0` · `maui-luca-high-3.0.0`
- Paola — `3-0-0` · `maui-paola-high-3.0.0`

</details>
<details><summary><strong>ja-JP</strong> — Японский — Япония (3 модели)</summary>

- Kyoko — `1-0-1` · `kyoko-high-1.0.1`
- Oren — `oren-1033` · `siri-oren-neural-1033`
- Otoya — `1-0-1` · `maui-otoya-high-1.0.0`

</details>
<details><summary><strong>kn-IN</strong> — Каннада — Индия (1 модель)</summary>

- Alpana — `1-1-2` · `alpana-high-1.1.2`

</details>
<details><summary><strong>ko-KR</strong> — Корейский — Южная Корея (9 моделей)</summary>

- Jina — `2-0-1` · `maui-jina-high-3.0.1`
- Jina — `3-2-0` · `maui-jina-high-4.0.1`
- Jina — `1-0-0` · `maui-jina-premium-1.0.0`
- Minji — `minji-1039` · `siri-minji-neural-1039`
- Minsu — `2-0-1` · `maui-minsu-high-1.0.0`
- Nuri — `1-0-2` · `maui-nuri-high-1.0.0`
- Sora — `5-0-1` · `sora-high-5.0.1`
- Yuna — `7-1-0` · `maui-yuna-high-7.1.0`
- Yuna — `4-0-0` · `maui-yuna-premium-4.0.0`

</details>
<details><summary><strong>mr-IN</strong> — Маратхи — Индия (2 модели)</summary>

- Ananya — `1-0-1` · `ananya-high-1.0.1`
- Tara — `tara-1029` · `siri-tara-mr-neuralax-1029`

</details>
<details><summary><strong>ms-MY</strong> — Малайский — Малайзия (1 модель)</summary>

- Amira — `2-0-0` · `amira-high-2.0.0`

</details>
<details><summary><strong>nb-NO</strong> — Норвежский букмол — Норвегия (4 модели)</summary>

- Henrik — `2-0-1` · `henrik-high-2.0.1`
- Henrik — `3-0-0` · `maui-henrik-high-3.0.0`
- Nora — `2-1-0` · `maui-nora-high-2.1.0`
- Nora — `3-0-0` · `maui-nora-high-4.0.0`

</details>
<details><summary><strong>nl-BE</strong> — Нидерландский — Бельгия (1 модель)</summary>

- Ellen — `2-0-2` · `ellen-high-2.0.2`

</details>
<details><summary><strong>nl-NL</strong> — Нидерландский — Нидерланды (2 модели)</summary>

- Claire — `3-0-2` · `maui-claire-high-2.0.0`
- Xander — `1-1-5` · `xander-high-1.1.5`

</details>
<details><summary><strong>or-IN</strong> — Одия — Индия (1 модель)</summary>

- Tara — `tara-1029` · `siri-tara-or-neuralax-1029`

</details>
<details><summary><strong>pa-IN</strong> — Пенджаби — Индия (1 модель)</summary>

- Tara — `tara-1029` · `siri-tara-pa-neuralax-1029`

</details>
<details><summary><strong>pl-PL</strong> — Польский — Польша (4 модели)</summary>

- Ewa — `2-0-0` · `ewa-high-2.0.0`
- Ewa — `1-0-0` · `maui-ewa-premium-1.0.0`
- Krzysztof — `2-0-0` · `maui-krzysztof-high-2.0.0`
- Zosia — `2-0-1` · `maui-zosia-high-2.0.1`

</details>
<details><summary><strong>pt-BR</strong> — Португальский — Бразилия (4 модели)</summary>

- Felipe — `1-1-3` · `maui-felipe-high-1.0.0`
- Fernanda — `2-0-0` · `maui-fernanda-high-2.0.0`
- Fernanda — `1-1-4` · `maui-fernanda-high-legacy-1.0.0`
- Luciana — `2-1-0` · `luciana-high-2.1.0`

</details>
<details><summary><strong>pt-PT</strong> — Португальский — Португалия (4 модели)</summary>

- Catarina — `2-0-0` · `maui-catarina-high-2.0.0`
- Joana — `3-0-0` · `maui-joana-high-3.0.0`
- Joana — `4-0-0` · `maui-joana-high-4.0.0`
- Joaquim — `2-0-0` · `joaquim-high-2.0.0`

</details>
<details><summary><strong>ro-RO</strong> — Румынский — Румыния (1 модель)</summary>

- Ioana — `2-0-2` · `ioana-high-2.0.2`

</details>
<details><summary><strong>ru-RU</strong> — Русский — Россия (8 моделей)</summary>

- Aleksei — `aleksei-source-1112` · `siri-aleksei-source-1112`
- Katya — `2-0-4` · `katya-high-2.0.4`
- Milena — `1-0-5` · `milena-compact-1.0.5`
- Milena — `1-0-6` · `milena-high-1.0.6`
- Yelena — `yelena-1125` · `siri-yelena-neural-1125`
- Yelena — `yelena-source-1125` · `siri-yelena-source-1125`
- Yuri — `3-0-0` · `maui-yuri-high-2.0.0`
- Yuri — `2-0-1` · `maui-yuri-high-legacy-2.0.0`

</details>
<details><summary><strong>sk-SK</strong> — Словацкий — Словакия (1 модель)</summary>

- Laura — `1-0-4` · `laura-high-1.0.4`

</details>
<details><summary><strong>sl-SI</strong> — Словенский — Словения (1 модель)</summary>

- Tina — `1-1-2` · `maui-tina-high-1.1.2`

</details>
<details><summary><strong>sv-SE</strong> — Шведский — Швеция (6 моделей)</summary>

- Alva — `2-0-1` · `alva-high-2.0.1`
- Alva — `3-0-1` · `maui-alva-high-3.0.1`
- Alva — `2-0-1` · `maui-alva-premium-1.0.0`
- Klara — `2-0-2` · `maui-klara-high-2.0.0`
- Oskar — `1-0-3` · `maui-oskar-high-1.0.0`
- Oskar — `2-0-1` · `maui-oskar-high-2.0.0`

</details>
<details><summary><strong>ta-IN</strong> — Тамильский — Индия (1 модель)</summary>

- Vani — `2-0-0` · `vani-high-2.0.0`

</details>
<details><summary><strong>te-IN</strong> — Телугу — Индия (1 модель)</summary>

- Geeta — `2-0-0` · `geeta-high-2.0.0`

</details>
<details><summary><strong>th-TH</strong> — Тайский — Таиланд (2 модели)</summary>

- Kanya — `2-0-0` · `kanya-high-2.0.0`
- Narisa — `1-0-1` · `maui-narisa-high-1.1.0`

</details>
<details><summary><strong>tr-TR</strong> — Турецкий — Турция (3 модели)</summary>

- Cem — `3-0-2` · `cem-high-3.0.2`
- Cem — `4-0-1` · `maui-cem-high-4.0.1`
- Yelda — `2-0-2` · `maui-yelda-high-2.0.2`

</details>
<details><summary><strong>uk-UA</strong> — Украинский — Украина (1 модель)</summary>

- Lesya — `1-0-9` · `lesya-high-1.0.9`

</details>
<details><summary><strong>vi-VN</strong> — Вьетнамский — Вьетнам (1 модель)</summary>

- Linh — `1-1-1` · `linh-high-1.1.1`

</details>
<details><summary><strong>wuu-CN</strong> — Китайский (у) — Китай (1 модель)</summary>

- Lulu — `1-0-1` · `lulu-high-1.0.1`

</details>
<details><summary><strong>zh-CN</strong> — Китайский — Китай (19 моделей)</summary>

- Binbin — `3-1-2` · `maui-binbin-high-2.0.1`
- Bobo — `2-1-1` · `maui-bobo-high-1.1.0`
- Han — `2-1-2` · `maui-han-high-2.0.0`
- Han — `1-0-1` · `maui-han-premium-1.0.0`
- Lanlan — `1-1-1` · `maui-lanlan-high-1.0.1`
- Lili — `3-4-3` · `maui-lili-high-3.0.1`
- Lili — `3-0-2` · `maui-lili-premium-1.0.0`
- Lilian — `1-2-2` · `maui-lilian-high-4.0.2`
- Lilian — `1-2-2` · `maui-lilian-premium-1.2.2`
- Lilian — `3-1-0` · `maui-lilian-premium-3.0.0`
- Lisheng — `2-1-1` · `maui-lisheng-high-1.0.1`
- Shanshan — `2-1-1` · `maui-shanshan-high-1.0.0`
- Shasha — `3-1-2` · `maui-shasha-high-2.0.0`
- Taotao — `2-1-1` · `maui-taotao-high-1.0.0`
- Tiantian — `3-1-1` · `maui-tiantian-high-1.0.0`
- Tingting — `2-1-1` · `maui-tingting-high-2.1.1`
- Yue — `1-1-0` · `maui-yue-premium-2.1.0`
- Yun — `1-0-0` · `maui-yun-premium-1.0.0`
- 中文普通话 — `eci-chs-6.1` · `eloquence-chs-6.1`

</details>
<details><summary><strong>zh-CN-u-sd-cnln</strong> — Китайский — Китай, Ляонин (1 модель)</summary>

- Dongmei — `1-0-1` · `dongmei-high-1.0.1`

</details>
<details><summary><strong>zh-CN-u-sd-cnsc</strong> — Китайский — Китай, Сычуань (2 модели)</summary>

- Fangfang — `1-0-1` · `maui-fangfang-premium-1.0.1`
- Fangfang — `2-0-0` · `maui-fangfang-premium-2.0.0`

</details>
<details><summary><strong>zh-CN-u-sd-cnsn</strong> — Китайский — Китай, Шэньси (1 модель)</summary>

- Haohao — `1-0-0` · `haohao-high-1.0.0`

</details>
<details><summary><strong>zh-HK</strong> — Китайский — Гонконг (7 моделей)</summary>

- Aasing — `1-0-0` · `maui-aasing-high-1.0.0`
- Fung — `1-0-0` · `maui-fung-premium-2.0.0`
- Sinji — `2-0-3` · `sinji-pro-2.0.3`
- Sinji — `1-0-1` · `maui-sinji-high-1.0.1`
- Sinji — `2-0-0` · `maui-sinji-premium-1.1.0`
- Sinji — `1-0-1` · `maui-sinji-premium-2.0.1`
- Wing — `1-0-0` · `maui-wing-premium-1.0.0`

</details>
<details><summary><strong>zh-TW</strong> — Китайский — Тайвань (4 модели)</summary>

- Meijia — `1-0-0` · `maui-meijia-high-1.0.0`
- Meijia — `1-0-0` · `maui-meijia-premium-1.0.0`
- Meijia — `2-0-0` · `maui-meijia-premium-2.0.0`
- 臺灣華語 — `eci-cht-6.1` · `eloquence-cht-6.1`

</details>

Машиночитаемый каталог доступен в [`../voices/catalog.json`](../voices/catalog.json).

## Безопасность и конфиденциальность

Приложение обращается к сети для загрузки выбранного пакета, получения WAV-
предпрослушивания и проверки обновлений. Синтез речи выполняется локально.
Настройки, выбранный голос и скачанные пакеты сохраняются на устройстве.

TLS, SHA-256, контроль размера, безопасная распаковка, DAT/HDR-проверки,
атомарная активация и rollback являются частью загрузчика.

## Архитектура

- **Kotlin + Jetpack Compose** — интерфейс;
- **собственный `TextToSpeechService`** — системная точка входа Android TTS;
- **backend adapters** — Vocalizer, Maui, Siri, Eloquence и OpenEVV;
- **downloader** — exact mapping, HTTPS, SHA-256, staging и rollback;
- **catalog** — `../voices/catalog.json` и `../voices/index.md`;
- **model repository** — `nbox/Apple-TTS-Voices-for-Android-models`, Release
  `model-pack-1.0.1`, 28 пакетов и общий `maui-common`.

## Сборка для разработчиков

Требования: Git, Python 3, JDK 17, Android SDK Platform 36 и Build Tools 36.0.0.

```bash
git clone https://github.com/nbox/Apple-TTS-Voices-for-Android.git
cd Apple-TTS-Voices-for-Android
./build --check-only
```

Эта проверка не собирает APK и не требует голосовых моделей или нативных библиотек. Для полной ARM64-сборки нужны комплект библиотек и утверждённый манифест пакетов:

```bash
LOCAL_VOICES_RESEARCH_ROOT=/path/to/runtime-bundle \
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --online --device-candidate --preview-samples
```

Для Windows используйте `build.ps1` с параметрами `-CheckOnly`, `-Online`,
`-DeviceCandidate` и `-PreviewSamples`.

Production-сборка получает keystore и пароли через защищённые переменные
окружения или CI secrets:

```bash
LOCAL_VOICES_RESEARCH_ROOT=/path/to/runtime-bundle \
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
LOCAL_VOICES_KEYSTORE=/secure/release.jks \
LOCAL_VOICES_STORE_PASSWORD='***' \
LOCAL_VOICES_KEY_ALIAS='***' \
LOCAL_VOICES_KEY_PASSWORD='***' \
./build --online --preview-samples --publishable
```

Результат сборки через `./build` — ARM64 APK, SHA-256 и build report в `dist/`.
Подробные правила находятся в [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md).

Расширенное руководство по добавлению exact-профиля и проведению Android-проверки вынесено в [отдельную документацию для разработчиков](../ADDING_TTS_MODEL.ru.md).

## Лицензии

Проект и сторонние voice/runtime assets требуют отдельной лицензионной проверки
перед публичным распространением. Юридические вопросы и атрибуции фиксируются в
[LICENSE](../../LICENSE) и публикационных документах.
