[English](../../README.md) · [Русский](README.ru.md) · **中文** · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Deutsch](README.de.md) · [Português](README.pt.md) · [한국어](README.ko.md) · [日本語](README.ja.md)
<details>
<summary><strong>Other TTS languages</strong> (37)</summary>

[العربية](README.ar.md) · [Български](README.bg.md) · [भोजपुरी](README.bho.md) · [বাংলা](README.bn.md) · [Català](README.ca.md) · [Čeština](README.cs.md) · [Dansk](README.da.md) · [Ελληνικά](README.el.md) · [Euskara](README.eu.md) · [فارسی](README.fa.md) · [Suomi](README.fi.md) · [Galego](README.gl.md) · [ગુજરાતી](README.gu.md) · [עברית](README.he.md) · [हिन्दी](README.hi.md) · [Hrvatski](README.hr.md) · [Magyar](README.hu.md) · [Bahasa Indonesia](README.id.md) · [ಕನ್ನಡ](README.kn.md) · [मराठी](README.mr.md) · [Bahasa Melayu](README.ms.md) · [Norsk bokmål](README.nb.md) · [Nederlands](README.nl.md) · [ଓଡ଼ିଆ](README.or.md) · [ਪੰਜਾਬੀ](README.pa.md) · [Polski](README.pl.md) · [Română](README.ro.md) · [Slovenčina](README.sk.md) · [Slovenščina](README.sl.md) · [Svenska](README.sv.md) · [தமிழ்](README.ta.md) · [తెలుగు](README.te.md) · [ไทย](README.th.md) · [Türkçe](README.tr.md) · [Українська](README.uk.md) · [Tiếng Việt](README.vi.md) · [吴语](README.wuu.md)

</details>


# Apple TTS Voices for Android

<p align="center">
  <img src="../branding/apple-tts-voices-for-android.png" width="180" alt="Apple TTS Voices for Android" />
</p>

**Apple TTS Voices for Android 是将 Apple 语音移植到 Android 的非官方项目。** 从 67 种语言和地区组合的 243 种语音配置中挑选所需语音。下载并安装语音包后，即可通过 Android 系统的文字转语音（TTS）服务离线朗读，无需将文本发送到云端合成。

## 下载

- [GitHub 最新版本](https://github.com/nbox/Apple-TTS-Voices-for-Android/releases/latest)

## 截图

<p align="center">
  <img src="../screenshots/01-language-list.png" width="190" alt="Android 上的 Apple 语音目录与语言搜索" />
  <img src="../screenshots/02-voice-picker.png" width="190" alt="选择地区与 TTS 语音" />
  <img src="../screenshots/03-voice-settings.png" width="190" alt="设置语速、音高和音量" />
  <img src="../screenshots/04-interface-settings.png" width="190" alt="设置应用界面语言" />
</p>

## 应用功能

- 在 67 种语言和地区组合、47 个语言代码中选择 243 种语音配置
- 按语言、地区、语音名称、质量和版本搜索
- 下载语音包前试听 WAV 样本
- 通过 TLS 下载指定的语音包，校验文件大小和 SHA-256 后安全解压
- 通过 Android 系统的 `TextToSpeechService` 在设备上合成语音
- 调节语速、音高和音量，并记住所选语音和参数
- 原子化启用新语音包；如安装失败，可回退并保留原本可用的语音
- 模型与试听样本分库存放；清单固定版本并记录来源
- 集成 Vocalizer、Maui、Siri、Eloquence 和 OpenEVV 语音引擎

## 界面语言

应用默认跟随 Android 系统语言，也可以在设置中手动选择：**English** (`en`) · **Русский** (`ru`) · **中文** (`zh`) · **Español** (`es`) · **Français** (`fr`) · **Italiano** (`it`) · **Deutsch** (`de`) · **Português** (`pt`) · **한국어** (`ko`) · **日本語** (`ja`)。

界面语言设置不会更改语音名称或要朗读的文本。

## 语言和地区

目录包含 **243 种语音配置**、**67 种语言和地区组合**及 **47 个语言代码**。展开下方的条目即可查看对应的全部 TTS 模型、版本和配置 ID。

<details>
<summary><strong>ar-001</strong> — 阿拉伯语 — 全球 (8 个模型)</summary>

- Laila — `2-0-1` · `laila-high-2.0.1`
- Maged — `2-0-0` · `maui-maged-high-4.0.0`
- Maged — `5-0-0` · `maui-maged-high-4.0.1`
- Maged — `3-0-0` · `maui-maged-premium-1.0.0`
- Maged — `1-0-0` · `maui-maged-premium-legacy-1.0.0`
- Mariam — `1-0-3` · `maui-mariam-high-1.0.0`
- Mariam — `4-0-0` · `maui-mariam-high-1.1.0`
- Tarik — `2-1-1` · `maui-tarik-high-2.1.0`

</details>

<details>
<summary><strong>bg-BG</strong> — 保加利亚语 — 保加利亚 (1 个模型)</summary>

- Daria — `2-1-1` · `daria-high-2.1.1`

</details>

<details>
<summary><strong>bho-IN</strong> — 博杰普尔语 — 印度 (1 个模型)</summary>

- Jaya — `1-1-1` · `jaya-high-1.1.1`

</details>

<details>
<summary><strong>bn-IN</strong> — 孟加拉语 — 印度 (2 个模型)</summary>

- Paya — `1-0-3` · `paya-high-1.0.3`
- Tara — `tara-1029` · `siri-tara-bn-neuralax-1029`

</details>

<details>
<summary><strong>ca-ES</strong> — 加泰罗尼亚语 — 西班牙 (2 个模型)</summary>

- Jordi — `2-0-0` · `jordi-high-2.0.0`
- Montserrat — `2-0-1` · `maui-montserrat-high-2.0.1`

</details>

<details>
<summary><strong>ca-ES-u-sd-esvc</strong> — 加泰罗尼亚语 — 西班牙（瓦伦西亚语） (1 个模型)</summary>

- Empar — `2-0-0` · `empar-high-2.0.0`

</details>

<details>
<summary><strong>cs-CZ</strong> — 捷克语 — 捷克 (3 个模型)</summary>

- Iveta — `1-1-5` · `iveta-high-1.1.5`
- Zuzana — `1-0-2` · `maui-zuzana-high-1.0.2`
- Zuzana — `1-0-1` · `maui-zuzana-premium-1.0.1`

</details>

<details>
<summary><strong>da-DK</strong> — 丹麦语 — 丹麦 (4 个模型)</summary>

- Magnus — `3-0-0` · `magnus-high-3.0.0`
- Magnus — `4-0-0` · `maui-magnus-high-4.0.0`
- Sara — `3-0-0` · `maui-sara-high-3.0.0`
- Sara — `2-1-1` · `maui-sara-high-legacy-3.0.0`

</details>

<details>
<summary><strong>de-DE</strong> — 德语 — 德国 (8 个模型)</summary>

- Anna — `1-2-0` · `anna-high-1.2.0`
- Anna — `1-0-0` · `maui-anna-premium-1.0.0`
- Helena — `helena-1068` · `siri-helena-neural-1068`
- Markus — `1-2-0` · `markus-high-1.2.0`
- Petra — `7-3-0` · `maui-petra-high-3.1.0`
- Petra — `6-2-0` · `maui-petra-premium-2.0.0`
- Viktor — `3-0-0` · `maui-viktor-high-2.0.0`
- Yannick — `3-0-0` · `maui-yannick-high-2.0.0`

</details>

<details>
<summary><strong>el-GR</strong> — 希腊语 — 希腊 (2 个模型)</summary>

- Melina — `3-0-2` · `melina-high-3.0.2`
- Nikos — `2-0-1` · `nikos-high-2.0.1`

</details>

<details>
<summary><strong>en-AU</strong> — 英语 — 澳大利亚 (11 个模型)</summary>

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

<details>
<summary><strong>en-GB</strong> — 英语 — 英国 (8 个模型)</summary>

- Daniel — `2-0-1` · `maui-daniel-high-2.0.0`
- Kate — `2-0-0` · `maui-kate-high-2.0.0`
- Malcolm — `5-0-0` · `maui-malcolm-high-2.0.0`
- Malcolm — `2-0-0` · `maui-malcolm-premium-1.0.0`
- Oliver — `2-1-4` · `oliver-high-2.1.4`
- Serena — `4-0-1` · `maui-serena-high-4.0.0`
- Serena — `1-0-1` · `maui-serena-premium-1.0.0`
- Stephanie — `1-0-0` · `maui-stephanie-high-1.0.0`

</details>

<details>
<summary><strong>en-GB-u-sd-gbsct</strong> — 英语 — 英国（苏格兰） (1 个模型)</summary>

- Fiona — `1-0-2` · `fiona-high-1.0.2`

</details>

<details>
<summary><strong>en-IE</strong> — 英语 — 爱尔兰 (1 个模型)</summary>

- Moira — `2-0-0` · `moira-high-2.0.0`

</details>

<details>
<summary><strong>en-IN</strong> — 英语 — 印度 (10 个模型)</summary>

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

<details>
<summary><strong>en-US</strong> — 英语 — 美国 (19 个模型)</summary>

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

<details>
<summary><strong>en-ZA</strong> — 英语 — 南非 (2 个模型)</summary>

- Tessa — `1-0-2` · `tessa-high-1.0.2`
- Xander — `xander-1045` · `siri-xander-neural-1045`

</details>

<details>
<summary><strong>es-AR</strong> — 西班牙语 — 阿根廷 (2 个模型)</summary>

- Diego — `2-0-0` · `diego-high-2.0.0`
- Isabela — `1-0-5` · `maui-isabela-high-1.0.1`

</details>

<details>
<summary><strong>es-CL</strong> — 西班牙语 — 智利 (1 个模型)</summary>

- Francisca — `1-0-1` · `francisca-high-1.0.1`

</details>

<details>
<summary><strong>es-CO</strong> — 西班牙语 — 哥伦比亚 (3 个模型)</summary>

- Carlos — `2-0-0` · `carlos-high-2.0.0`
- Soledad — `2-0-1` · `maui-soledad-high-2.0.0`
- Ximena — `1-0-2` · `maui-ximena-high-1.0.0`

</details>

<details>
<summary><strong>es-ES</strong> — 西班牙语 — 西班牙 (7 个模型)</summary>

- Jorge — `2-1-0` · `jorge-high-2.1.0`
- Luisa — `luisa-1011` · `siri-luisa-neural-1011`
- Marisol — `3-1-3` · `maui-marisol-high-3.1.1`
- Marisol — `3-0-0` · `maui-marisol-high-4.0.0`
- Marisol — `3-0-4` · `maui-marisol-premium-2.0.1`
- Monica — `1-0-1` · `monica-compact-1.0.1`
- Monica — `3-0-0` · `maui-monica-high-3.0.0`

</details>

<details>
<summary><strong>es-MX</strong> — 西班牙语 — 墨西哥 (4 个模型)</summary>

- Angelica — `2-0-0` · `angelica-high-2.0.0`
- Juan — `2-0-0` · `maui-juan-high-2.0.0`
- Juan — `3-0-0` · `maui-juan-high-3.0.0`
- Paulina — `2-0-1` · `maui-paulina-high-2.0.0`

</details>

<details>
<summary><strong>eu-ES</strong> — 巴斯克语 — 西班牙 (1 个模型)</summary>

- Miren — `2-0-0` · `miren-high-2.0.0`

</details>

<details>
<summary><strong>fa-IR</strong> — 波斯语 — 伊朗 (1 个模型)</summary>

- Dariush — `1-0-4` · `dariush-high-1.0.4`

</details>

<details>
<summary><strong>fi-FI</strong> — 芬兰语 — 芬兰 (2 个模型)</summary>

- Onni — `2-0-0` · `onni-high-2.0.0`
- Satu — `2-0-1` · `satu-high-2.0.1`

</details>

<details>
<summary><strong>fr-BE</strong> — 法语 — 比利时 (1 个模型)</summary>

- Aude — `1-0-0` · `maui-aude-high-1.0.0`

</details>

<details>
<summary><strong>fr-CA</strong> — 法语 — 加拿大 (6 个模型)</summary>

- Amelie — `1-1-1` · `maui-amelie-high-1.1.1`
- Amelie — `1-0-0` · `maui-amelie-premium-legacy-1.0.0`
- Amelie — `2-0-1` · `maui-amelie-pro-2.0.1`
- Chantal — `2-1-0` · `maui-chantal-high-2.1.0`
- Français canadien — `eci-frc-6.1` · `eloquence-frc-6.1`
- Nicolas — `2-0-0` · `maui-nicolas-high-2.0.0`

</details>

<details>
<summary><strong>fr-FR</strong> — 法语 — 法国 (8 个模型)</summary>

- Audrey — `2-2-0` · `maui-audrey-high-2.2.0`
- Audrey — `2-1-2` · `maui-audrey-premium-3.1.0`
- Audrey — `2-0-2` · `maui-audrey-premium-legacy-3.1.0`
- Aurelie — `3-0-0` · `maui-aurelie-high-3.0.0`
- Marie — `marie-1076` · `siri-marie-neural-1076`
- OpenEVV — `openevv-frfr-d3bd41d` · `openevv-frfr-source-d3bd41d`
- Thomas — `1-1-1` · `thomas-compact-1.1.1`
- Thomas — `3-0-0` · `maui-thomas-high-3.0.0`

</details>

<details>
<summary><strong>gl-ES</strong> — 加利西亚语 — 西班牙 (1 个模型)</summary>

- Carmela — `2-0-0` · `carmela-high-2.0.0`

</details>

<details>
<summary><strong>gu-IN</strong> — 古吉拉特语 — 印度 (1 个模型)</summary>

- Tara — `tara-1029` · `siri-tara-gu-neuralax-1029`

</details>

<details>
<summary><strong>he-IL</strong> — 希伯来语 — 以色列 (1 个模型)</summary>

- Carmit — `2-0-1` · `carmit-high-2.0.1`

</details>

<details>
<summary><strong>hi-IN</strong> — 印地语 — 印度 (7 个模型)</summary>

- Kiyara — `3-0-0` · `maui-kiyara-high-1.0.4`
- Kiyara — `1-0-1` · `maui-kiyara-high-legacy-1.0.4`
- Kiyara — `3-0-0` · `maui-kiyara-premium-1.0.1`
- Kiyara — `1-0-0` · `maui-kiyara-premium-legacy-1.0.0`
- Lekha — `1-1-3` · `lekha-high-1.1.3`
- Neel — `1-0-4` · `neel-high-1.0.4`
- Tara — `tara-1029` · `siri-tara-hi-neuralax-1029`

</details>

<details>
<summary><strong>hr-HR</strong> — 克罗地亚语 — 克罗地亚 (1 个模型)</summary>

- Lana — `2-0-0` · `maui-lana-high-2.0.0`

</details>

<details>
<summary><strong>hu-HU</strong> — 匈牙利语 — 匈牙利 (2 个模型)</summary>

- Mariska — `2-0-3` · `mariska-high-2.0.3`
- Mariska — `1-0-0` · `maui-mariska-premium-1.0.0`

</details>

<details>
<summary><strong>id-ID</strong> — 印度尼西亚语 — 印度尼西亚 (1 个模型)</summary>

- Damayanti — `2-0-1` · `damayanti-high-2.0.1`

</details>

<details>
<summary><strong>it-IT</strong> — 意大利语 — 意大利 (11 个模型)</summary>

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

<details>
<summary><strong>ja-JP</strong> — 日语 — 日本 (3 个模型)</summary>

- Kyoko — `1-0-1` · `kyoko-high-1.0.1`
- Oren — `oren-1033` · `siri-oren-neural-1033`
- Otoya — `1-0-1` · `maui-otoya-high-1.0.0`

</details>

<details>
<summary><strong>kn-IN</strong> — 卡纳达语 — 印度 (1 个模型)</summary>

- Alpana — `1-1-2` · `alpana-high-1.1.2`

</details>

<details>
<summary><strong>ko-KR</strong> — 韩语 — 韩国 (9 个模型)</summary>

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

<details>
<summary><strong>mr-IN</strong> — 马拉地语 — 印度 (2 个模型)</summary>

- Ananya — `1-0-1` · `ananya-high-1.0.1`
- Tara — `tara-1029` · `siri-tara-mr-neuralax-1029`

</details>

<details>
<summary><strong>ms-MY</strong> — 马来语 — 马来西亚 (1 个模型)</summary>

- Amira — `2-0-0` · `amira-high-2.0.0`

</details>

<details>
<summary><strong>nb-NO</strong> — 挪威语（书面挪威语） — 挪威 (4 个模型)</summary>

- Henrik — `2-0-1` · `henrik-high-2.0.1`
- Henrik — `3-0-0` · `maui-henrik-high-3.0.0`
- Nora — `2-1-0` · `maui-nora-high-2.1.0`
- Nora — `3-0-0` · `maui-nora-high-4.0.0`

</details>

<details>
<summary><strong>nl-BE</strong> — 荷兰语 — 比利时 (1 个模型)</summary>

- Ellen — `2-0-2` · `ellen-high-2.0.2`

</details>

<details>
<summary><strong>nl-NL</strong> — 荷兰语 — 荷兰 (2 个模型)</summary>

- Claire — `3-0-2` · `maui-claire-high-2.0.0`
- Xander — `1-1-5` · `xander-high-1.1.5`

</details>

<details>
<summary><strong>or-IN</strong> — 奥里亚语 — 印度 (1 个模型)</summary>

- Tara — `tara-1029` · `siri-tara-or-neuralax-1029`

</details>

<details>
<summary><strong>pa-IN</strong> — 旁遮普语 — 印度 (1 个模型)</summary>

- Tara — `tara-1029` · `siri-tara-pa-neuralax-1029`

</details>

<details>
<summary><strong>pl-PL</strong> — 波兰语 — 波兰 (4 个模型)</summary>

- Ewa — `2-0-0` · `ewa-high-2.0.0`
- Ewa — `1-0-0` · `maui-ewa-premium-1.0.0`
- Krzysztof — `2-0-0` · `maui-krzysztof-high-2.0.0`
- Zosia — `2-0-1` · `maui-zosia-high-2.0.1`

</details>

<details>
<summary><strong>pt-BR</strong> — 葡萄牙语 — 巴西 (4 个模型)</summary>

- Felipe — `1-1-3` · `maui-felipe-high-1.0.0`
- Fernanda — `2-0-0` · `maui-fernanda-high-2.0.0`
- Fernanda — `1-1-4` · `maui-fernanda-high-legacy-1.0.0`
- Luciana — `2-1-0` · `luciana-high-2.1.0`

</details>

<details>
<summary><strong>pt-PT</strong> — 葡萄牙语 — 葡萄牙 (4 个模型)</summary>

- Catarina — `2-0-0` · `maui-catarina-high-2.0.0`
- Joana — `3-0-0` · `maui-joana-high-3.0.0`
- Joana — `4-0-0` · `maui-joana-high-4.0.0`
- Joaquim — `2-0-0` · `joaquim-high-2.0.0`

</details>

<details>
<summary><strong>ro-RO</strong> — 罗马尼亚语 — 罗马尼亚 (1 个模型)</summary>

- Ioana — `2-0-2` · `ioana-high-2.0.2`

</details>

<details>
<summary><strong>ru-RU</strong> — 俄语 — 俄罗斯 (8 个模型)</summary>

- Aleksei — `aleksei-source-1112` · `siri-aleksei-source-1112`
- Katya — `2-0-4` · `katya-high-2.0.4`
- Milena — `1-0-5` · `milena-compact-1.0.5`
- Milena — `1-0-6` · `milena-high-1.0.6`
- Yelena — `yelena-1125` · `siri-yelena-neural-1125`
- Yelena — `yelena-source-1125` · `siri-yelena-source-1125`
- Yuri — `3-0-0` · `maui-yuri-high-2.0.0`
- Yuri — `2-0-1` · `maui-yuri-high-legacy-2.0.0`

</details>

<details>
<summary><strong>sk-SK</strong> — 斯洛伐克语 — 斯洛伐克 (1 个模型)</summary>

- Laura — `1-0-4` · `laura-high-1.0.4`

</details>

<details>
<summary><strong>sl-SI</strong> — 斯洛文尼亚语 — 斯洛文尼亚 (1 个模型)</summary>

- Tina — `1-1-2` · `maui-tina-high-1.1.2`

</details>

<details>
<summary><strong>sv-SE</strong> — 瑞典语 — 瑞典 (6 个模型)</summary>

- Alva — `2-0-1` · `alva-high-2.0.1`
- Alva — `3-0-1` · `maui-alva-high-3.0.1`
- Alva — `2-0-1` · `maui-alva-premium-1.0.0`
- Klara — `2-0-2` · `maui-klara-high-2.0.0`
- Oskar — `1-0-3` · `maui-oskar-high-1.0.0`
- Oskar — `2-0-1` · `maui-oskar-high-2.0.0`

</details>

<details>
<summary><strong>ta-IN</strong> — 泰米尔语 — 印度 (1 个模型)</summary>

- Vani — `2-0-0` · `vani-high-2.0.0`

</details>

<details>
<summary><strong>te-IN</strong> — 泰卢固语 — 印度 (1 个模型)</summary>

- Geeta — `2-0-0` · `geeta-high-2.0.0`

</details>

<details>
<summary><strong>th-TH</strong> — 泰语 — 泰国 (2 个模型)</summary>

- Kanya — `2-0-0` · `kanya-high-2.0.0`
- Narisa — `1-0-1` · `maui-narisa-high-1.1.0`

</details>

<details>
<summary><strong>tr-TR</strong> — 土耳其语 — 土耳其 (3 个模型)</summary>

- Cem — `3-0-2` · `cem-high-3.0.2`
- Cem — `4-0-1` · `maui-cem-high-4.0.1`
- Yelda — `2-0-2` · `maui-yelda-high-2.0.2`

</details>

<details>
<summary><strong>uk-UA</strong> — 乌克兰语 — 乌克兰 (1 个模型)</summary>

- Lesya — `1-0-9` · `lesya-high-1.0.9`

</details>

<details>
<summary><strong>vi-VN</strong> — 越南语 — 越南 (1 个模型)</summary>

- Linh — `1-1-1` · `linh-high-1.1.1`

</details>

<details>
<summary><strong>wuu-CN</strong> — 吴语 — 中国（上海） (1 个模型)</summary>

- Lulu — `1-0-1` · `lulu-high-1.0.1`

</details>

<details>
<summary><strong>zh-CN</strong> — 中文 — 中国（普通话） (19 个模型)</summary>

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

<details>
<summary><strong>zh-CN-u-sd-cnln</strong> — 中文 — 中国辽宁 (1 个模型)</summary>

- Dongmei — `1-0-1` · `dongmei-high-1.0.1`

</details>

<details>
<summary><strong>zh-CN-u-sd-cnsc</strong> — 中文 — 中国四川 (2 个模型)</summary>

- Fangfang — `1-0-1` · `maui-fangfang-premium-1.0.1`
- Fangfang — `2-0-0` · `maui-fangfang-premium-2.0.0`

</details>

<details>
<summary><strong>zh-CN-u-sd-cnsn</strong> — 中文 — 中国陕西 (1 个模型)</summary>

- Haohao — `1-0-0` · `haohao-high-1.0.0`

</details>

<details>
<summary><strong>zh-HK</strong> — 中文 — 香港 (7 个模型)</summary>

- Aasing — `1-0-0` · `maui-aasing-high-1.0.0`
- Fung — `1-0-0` · `maui-fung-premium-2.0.0`
- Sinji — `2-0-3` · `sinji-pro-2.0.3`
- Sinji — `1-0-1` · `maui-sinji-high-1.0.1`
- Sinji — `2-0-0` · `maui-sinji-premium-1.1.0`
- Sinji — `1-0-1` · `maui-sinji-premium-2.0.1`
- Wing — `1-0-0` · `maui-wing-premium-1.0.0`

</details>

<details>
<summary><strong>zh-TW</strong> — 中文 — 台湾 (4 个模型)</summary>

- Meijia — `1-0-0` · `maui-meijia-high-1.0.0`
- Meijia — `1-0-0` · `maui-meijia-premium-1.0.0`
- Meijia — `2-0-0` · `maui-meijia-premium-2.0.0`
- 臺灣華語 — `eci-cht-6.1` · `eloquence-cht-6.1`

</details>

[查看机器可读的语音目录](../voices/catalog.json)。

## 安全与隐私

应用只在下载所选语音包、获取 WAV 试听样本或检查更新时联网。语音合成在设备上完成。设置、所选语音和已下载的语音包均保存在设备上。

下载与安装流程包括 TLS 连接、文件大小和 SHA-256 校验、安全解压、DAT/HDR 验证、原子化启用及失败回退。

## 架构

- **界面**：Kotlin + Jetpack Compose
- **系统 TTS 接口**：自定义 `TextToSpeechService`
- **引擎适配层**：Vocalizer、Maui、Siri、Eloquence 和 OpenEVV
- **下载与安装**：精确匹配语音配置，通过 HTTPS 下载并校验 SHA-256，验证完成后再启用，失败时回退
- **目录**：[机器可读目录](../voices/catalog.json)与[语音索引](../voices/index.md)
- **模型仓库**：`nbox/Apple-TTS-Voices-for-Android-models`，`model-pack-1.0.1` 版本含 28 个语音包和共用的 `maui-common`

## 开发者构建指南

环境要求：Git、Python 3、JDK 17、Android SDK Platform 36 和 Build Tools 36.0.0。

```bash
git clone https://github.com/nbox/Apple-TTS-Voices-for-Android.git
cd Apple-TTS-Voices-for-Android
./build --check-only
```

仅检查源代码不需要语音模型或原生运行库。要构建供设备验证的 APK，请准备获准使用的运行库包和远程语音包清单：

```bash
LOCAL_VOICES_RESEARCH_ROOT=/path/to/runtime-bundle \
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --online --device-candidate --preview-samples
```

在 Windows 上使用 `build.ps1`，对应参数为 `-CheckOnly`、`-Online`、`-DeviceCandidate` 和 `-PreviewSamples`。

构建签名发布包前，通过受保护的环境变量或 CI 密钥配置签名密钥库、密钥别名和密码：

```bash
LOCAL_VOICES_RESEARCH_ROOT=/path/to/runtime-bundle \
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --online --preview-samples --publishable
```

构建输出位于 `dist/`，包括 ARM64 APK、SHA-256 校验值和构建报告。参见[开发指南（俄语）](../DEVELOPMENT.md)和[添加 TTS 模型（俄语）](../ADDING_TTS_MODEL.ru.md)。

## 许可证

公开分发前需单独审查项目以及第三方语音和运行库的许可。许可及署名信息参见 [LICENSE](../../LICENSE) 和发布文档。
