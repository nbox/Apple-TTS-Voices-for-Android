[English](../../README.md) · [Русский](README.ru.md) · [中文](README.zh.md) · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Deutsch](README.de.md) · [Português](README.pt.md) · [한국어](README.ko.md) · **日本語**
<details>
<summary><strong>Other TTS languages</strong> (37)</summary>

[العربية](README.ar.md) · [Български](README.bg.md) · [भोजपुरी](README.bho.md) · [বাংলা](README.bn.md) · [Català](README.ca.md) · [Čeština](README.cs.md) · [Dansk](README.da.md) · [Ελληνικά](README.el.md) · [Euskara](README.eu.md) · [فارسی](README.fa.md) · [Suomi](README.fi.md) · [Galego](README.gl.md) · [ગુજરાતી](README.gu.md) · [עברית](README.he.md) · [हिन्दी](README.hi.md) · [Hrvatski](README.hr.md) · [Magyar](README.hu.md) · [Bahasa Indonesia](README.id.md) · [ಕನ್ನಡ](README.kn.md) · [मराठी](README.mr.md) · [Bahasa Melayu](README.ms.md) · [Norsk bokmål](README.nb.md) · [Nederlands](README.nl.md) · [ଓଡ଼ିଆ](README.or.md) · [ਪੰਜਾਬੀ](README.pa.md) · [Polski](README.pl.md) · [Română](README.ro.md) · [Slovenčina](README.sk.md) · [Slovenščina](README.sl.md) · [Svenska](README.sv.md) · [தமிழ்](README.ta.md) · [తెలుగు](README.te.md) · [ไทย](README.th.md) · [Türkçe](README.tr.md) · [Українська](README.uk.md) · [Tiếng Việt](README.vi.md) · [吴语](README.wuu.md)

</details>


# Apple TTS Voices for Android

<p align="center">
  <img src="../branding/apple-tts-voices-for-android.png" width="180" alt="Apple TTS Voices for Android" />
</p>

**Apple TTS Voices for Android は、Apple の音声を Android に移植した非公式プロジェクトです。** 67 の言語・地域の組み合わせに対応する 243 種類の音声プロファイルから、使いたい声を選べます。音声パッケージをインストールすれば、Android のシステム読み上げ（TTS）で、クラウドに接続せず端末上で音声を合成できます。

## ダウンロード

- [GitHub の最新リリース](https://github.com/nbox/Apple-TTS-Voices-for-Android/releases/latest)

## スクリーンショット

<p align="center">
  <img src="../screenshots/01-language-list.png" width="190" alt="Android で使える Apple 音声の言語一覧と検索" />
  <img src="../screenshots/02-voice-picker.png" width="190" alt="地域別の読み上げ音声を選択" />
  <img src="../screenshots/03-voice-settings.png" width="190" alt="読み上げ速度、音の高さ、音量の設定" />
  <img src="../screenshots/04-interface-settings.png" width="190" alt="アプリの表示言語設定" />
</p>

## 主な機能

- 47 の言語コード、67 の言語・地域にまたがる 243 種類の音声プロファイル
- 言語、地域、音声名、音質、バージョンで検索
- 音声パッケージのダウンロード前に WAV サンプルを試聴
- TLS で指定のパッケージを取得し、ファイルサイズと SHA-256 を検証してから安全に展開
- Android の `TextToSpeechService` を使い、端末上で読み上げ音声を合成
- 読み上げ速度、音の高さ、音量の調整、選んだ音声と設定の保存
- 新しいパッケージをアトミックに切り替え、失敗時はロールバックして利用中の音声を保護
- モデルと試聴サンプルは別々のリポジトリで管理。固定したマニフェストにバージョンと出所を記録
- Vocalizer、Maui、Siri、Eloquence、OpenEVV に対応

## アプリの表示言語

既定では Android のシステム言語に従います。アプリの設定から変更することもできます。対応言語：**English** (`en`) · **Русский** (`ru`) · **中文** (`zh`) · **Español** (`es`) · **Français** (`fr`) · **Italiano** (`it`) · **Deutsch** (`de`) · **Português** (`pt`) · **한국어** (`ko`) · **日本語** (`ja`)。

表示言語を変更しても、音声の名前や読み上げるテキストは変わりません。

## 言語と地域

カタログには **243 種類の音声プロファイル**、**67 の言語・地域の組み合わせ**、**47 の言語コード**が含まれます。項目を開くと、対応する TTS モデルの一覧、バージョン、プロファイル ID を確認できます。

<details>
<summary><strong>ar-001</strong> — アラビア語 — 世界共通 (8 モデル)</summary>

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
<summary><strong>bg-BG</strong> — ブルガリア語 — ブルガリア (1 モデル)</summary>

- Daria — `2-1-1` · `daria-high-2.1.1`

</details>

<details>
<summary><strong>bho-IN</strong> — ボージュプリー語 — インド (1 モデル)</summary>

- Jaya — `1-1-1` · `jaya-high-1.1.1`

</details>

<details>
<summary><strong>bn-IN</strong> — ベンガル語 — インド (2 モデル)</summary>

- Paya — `1-0-3` · `paya-high-1.0.3`
- Tara — `tara-1029` · `siri-tara-bn-neuralax-1029`

</details>

<details>
<summary><strong>ca-ES</strong> — カタルーニャ語 — スペイン (2 モデル)</summary>

- Jordi — `2-0-0` · `jordi-high-2.0.0`
- Montserrat — `2-0-1` · `maui-montserrat-high-2.0.1`

</details>

<details>
<summary><strong>ca-ES-u-sd-esvc</strong> — カタルーニャ語 — スペイン（バレンシア語） (1 モデル)</summary>

- Empar — `2-0-0` · `empar-high-2.0.0`

</details>

<details>
<summary><strong>cs-CZ</strong> — チェコ語 — チェコ (3 モデル)</summary>

- Iveta — `1-1-5` · `iveta-high-1.1.5`
- Zuzana — `1-0-2` · `maui-zuzana-high-1.0.2`
- Zuzana — `1-0-1` · `maui-zuzana-premium-1.0.1`

</details>

<details>
<summary><strong>da-DK</strong> — デンマーク語 — デンマーク (4 モデル)</summary>

- Magnus — `3-0-0` · `magnus-high-3.0.0`
- Magnus — `4-0-0` · `maui-magnus-high-4.0.0`
- Sara — `3-0-0` · `maui-sara-high-3.0.0`
- Sara — `2-1-1` · `maui-sara-high-legacy-3.0.0`

</details>

<details>
<summary><strong>de-DE</strong> — ドイツ語 — ドイツ (8 モデル)</summary>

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
<summary><strong>el-GR</strong> — ギリシャ語 — ギリシャ (2 モデル)</summary>

- Melina — `3-0-2` · `melina-high-3.0.2`
- Nikos — `2-0-1` · `nikos-high-2.0.1`

</details>

<details>
<summary><strong>en-AU</strong> — 英語 — オーストラリア (11 モデル)</summary>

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
<summary><strong>en-GB</strong> — 英語 — 英国 (8 モデル)</summary>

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
<summary><strong>en-GB-u-sd-gbsct</strong> — 英語 — 英国（スコットランド） (1 モデル)</summary>

- Fiona — `1-0-2` · `fiona-high-1.0.2`

</details>

<details>
<summary><strong>en-IE</strong> — 英語 — アイルランド (1 モデル)</summary>

- Moira — `2-0-0` · `moira-high-2.0.0`

</details>

<details>
<summary><strong>en-IN</strong> — 英語 — インド (10 モデル)</summary>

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
<summary><strong>en-US</strong> — 英語 — 米国 (19 モデル)</summary>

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
<summary><strong>en-ZA</strong> — 英語 — 南アフリカ (2 モデル)</summary>

- Tessa — `1-0-2` · `tessa-high-1.0.2`
- Xander — `xander-1045` · `siri-xander-neural-1045`

</details>

<details>
<summary><strong>es-AR</strong> — スペイン語 — アルゼンチン (2 モデル)</summary>

- Diego — `2-0-0` · `diego-high-2.0.0`
- Isabela — `1-0-5` · `maui-isabela-high-1.0.1`

</details>

<details>
<summary><strong>es-CL</strong> — スペイン語 — チリ (1 モデル)</summary>

- Francisca — `1-0-1` · `francisca-high-1.0.1`

</details>

<details>
<summary><strong>es-CO</strong> — スペイン語 — コロンビア (3 モデル)</summary>

- Carlos — `2-0-0` · `carlos-high-2.0.0`
- Soledad — `2-0-1` · `maui-soledad-high-2.0.0`
- Ximena — `1-0-2` · `maui-ximena-high-1.0.0`

</details>

<details>
<summary><strong>es-ES</strong> — スペイン語 — スペイン (7 モデル)</summary>

- Jorge — `2-1-0` · `jorge-high-2.1.0`
- Luisa — `luisa-1011` · `siri-luisa-neural-1011`
- Marisol — `3-1-3` · `maui-marisol-high-3.1.1`
- Marisol — `3-0-0` · `maui-marisol-high-4.0.0`
- Marisol — `3-0-4` · `maui-marisol-premium-2.0.1`
- Monica — `1-0-1` · `monica-compact-1.0.1`
- Monica — `3-0-0` · `maui-monica-high-3.0.0`

</details>

<details>
<summary><strong>es-MX</strong> — スペイン語 — メキシコ (4 モデル)</summary>

- Angelica — `2-0-0` · `angelica-high-2.0.0`
- Juan — `2-0-0` · `maui-juan-high-2.0.0`
- Juan — `3-0-0` · `maui-juan-high-3.0.0`
- Paulina — `2-0-1` · `maui-paulina-high-2.0.0`

</details>

<details>
<summary><strong>eu-ES</strong> — バスク語 — スペイン (1 モデル)</summary>

- Miren — `2-0-0` · `miren-high-2.0.0`

</details>

<details>
<summary><strong>fa-IR</strong> — ペルシア語 — イラン (1 モデル)</summary>

- Dariush — `1-0-4` · `dariush-high-1.0.4`

</details>

<details>
<summary><strong>fi-FI</strong> — フィンランド語 — フィンランド (2 モデル)</summary>

- Onni — `2-0-0` · `onni-high-2.0.0`
- Satu — `2-0-1` · `satu-high-2.0.1`

</details>

<details>
<summary><strong>fr-BE</strong> — フランス語 — ベルギー (1 モデル)</summary>

- Aude — `1-0-0` · `maui-aude-high-1.0.0`

</details>

<details>
<summary><strong>fr-CA</strong> — フランス語 — カナダ (6 モデル)</summary>

- Amelie — `1-1-1` · `maui-amelie-high-1.1.1`
- Amelie — `1-0-0` · `maui-amelie-premium-legacy-1.0.0`
- Amelie — `2-0-1` · `maui-amelie-pro-2.0.1`
- Chantal — `2-1-0` · `maui-chantal-high-2.1.0`
- Français canadien — `eci-frc-6.1` · `eloquence-frc-6.1`
- Nicolas — `2-0-0` · `maui-nicolas-high-2.0.0`

</details>

<details>
<summary><strong>fr-FR</strong> — フランス語 — フランス (8 モデル)</summary>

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
<summary><strong>gl-ES</strong> — ガリシア語 — スペイン (1 モデル)</summary>

- Carmela — `2-0-0` · `carmela-high-2.0.0`

</details>

<details>
<summary><strong>gu-IN</strong> — グジャラート語 — インド (1 モデル)</summary>

- Tara — `tara-1029` · `siri-tara-gu-neuralax-1029`

</details>

<details>
<summary><strong>he-IL</strong> — ヘブライ語 — イスラエル (1 モデル)</summary>

- Carmit — `2-0-1` · `carmit-high-2.0.1`

</details>

<details>
<summary><strong>hi-IN</strong> — ヒンディー語 — インド (7 モデル)</summary>

- Kiyara — `3-0-0` · `maui-kiyara-high-1.0.4`
- Kiyara — `1-0-1` · `maui-kiyara-high-legacy-1.0.4`
- Kiyara — `3-0-0` · `maui-kiyara-premium-1.0.1`
- Kiyara — `1-0-0` · `maui-kiyara-premium-legacy-1.0.0`
- Lekha — `1-1-3` · `lekha-high-1.1.3`
- Neel — `1-0-4` · `neel-high-1.0.4`
- Tara — `tara-1029` · `siri-tara-hi-neuralax-1029`

</details>

<details>
<summary><strong>hr-HR</strong> — クロアチア語 — クロアチア (1 モデル)</summary>

- Lana — `2-0-0` · `maui-lana-high-2.0.0`

</details>

<details>
<summary><strong>hu-HU</strong> — ハンガリー語 — ハンガリー (2 モデル)</summary>

- Mariska — `2-0-3` · `mariska-high-2.0.3`
- Mariska — `1-0-0` · `maui-mariska-premium-1.0.0`

</details>

<details>
<summary><strong>id-ID</strong> — インドネシア語 — インドネシア (1 モデル)</summary>

- Damayanti — `2-0-1` · `damayanti-high-2.0.1`

</details>

<details>
<summary><strong>it-IT</strong> — イタリア語 — イタリア (11 モデル)</summary>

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
<summary><strong>ja-JP</strong> — 日本語 — 日本 (3 モデル)</summary>

- Kyoko — `1-0-1` · `kyoko-high-1.0.1`
- Oren — `oren-1033` · `siri-oren-neural-1033`
- Otoya — `1-0-1` · `maui-otoya-high-1.0.0`

</details>

<details>
<summary><strong>kn-IN</strong> — カンナダ語 — インド (1 モデル)</summary>

- Alpana — `1-1-2` · `alpana-high-1.1.2`

</details>

<details>
<summary><strong>ko-KR</strong> — 韓国語 — 韓国 (9 モデル)</summary>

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
<summary><strong>mr-IN</strong> — マラーティー語 — インド (2 モデル)</summary>

- Ananya — `1-0-1` · `ananya-high-1.0.1`
- Tara — `tara-1029` · `siri-tara-mr-neuralax-1029`

</details>

<details>
<summary><strong>ms-MY</strong> — マレー語 — マレーシア (1 モデル)</summary>

- Amira — `2-0-0` · `amira-high-2.0.0`

</details>

<details>
<summary><strong>nb-NO</strong> — ノルウェー語（ブークモール） — ノルウェー (4 モデル)</summary>

- Henrik — `2-0-1` · `henrik-high-2.0.1`
- Henrik — `3-0-0` · `maui-henrik-high-3.0.0`
- Nora — `2-1-0` · `maui-nora-high-2.1.0`
- Nora — `3-0-0` · `maui-nora-high-4.0.0`

</details>

<details>
<summary><strong>nl-BE</strong> — オランダ語 — ベルギー (1 モデル)</summary>

- Ellen — `2-0-2` · `ellen-high-2.0.2`

</details>

<details>
<summary><strong>nl-NL</strong> — オランダ語 — オランダ (2 モデル)</summary>

- Claire — `3-0-2` · `maui-claire-high-2.0.0`
- Xander — `1-1-5` · `xander-high-1.1.5`

</details>

<details>
<summary><strong>or-IN</strong> — オディア語 — インド (1 モデル)</summary>

- Tara — `tara-1029` · `siri-tara-or-neuralax-1029`

</details>

<details>
<summary><strong>pa-IN</strong> — パンジャーブ語 — インド (1 モデル)</summary>

- Tara — `tara-1029` · `siri-tara-pa-neuralax-1029`

</details>

<details>
<summary><strong>pl-PL</strong> — ポーランド語 — ポーランド (4 モデル)</summary>

- Ewa — `2-0-0` · `ewa-high-2.0.0`
- Ewa — `1-0-0` · `maui-ewa-premium-1.0.0`
- Krzysztof — `2-0-0` · `maui-krzysztof-high-2.0.0`
- Zosia — `2-0-1` · `maui-zosia-high-2.0.1`

</details>

<details>
<summary><strong>pt-BR</strong> — ポルトガル語 — ブラジル (4 モデル)</summary>

- Felipe — `1-1-3` · `maui-felipe-high-1.0.0`
- Fernanda — `2-0-0` · `maui-fernanda-high-2.0.0`
- Fernanda — `1-1-4` · `maui-fernanda-high-legacy-1.0.0`
- Luciana — `2-1-0` · `luciana-high-2.1.0`

</details>

<details>
<summary><strong>pt-PT</strong> — ポルトガル語 — ポルトガル (4 モデル)</summary>

- Catarina — `2-0-0` · `maui-catarina-high-2.0.0`
- Joana — `3-0-0` · `maui-joana-high-3.0.0`
- Joana — `4-0-0` · `maui-joana-high-4.0.0`
- Joaquim — `2-0-0` · `joaquim-high-2.0.0`

</details>

<details>
<summary><strong>ro-RO</strong> — ルーマニア語 — ルーマニア (1 モデル)</summary>

- Ioana — `2-0-2` · `ioana-high-2.0.2`

</details>

<details>
<summary><strong>ru-RU</strong> — ロシア語 — ロシア (8 モデル)</summary>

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
<summary><strong>sk-SK</strong> — スロバキア語 — スロバキア (1 モデル)</summary>

- Laura — `1-0-4` · `laura-high-1.0.4`

</details>

<details>
<summary><strong>sl-SI</strong> — スロベニア語 — スロベニア (1 モデル)</summary>

- Tina — `1-1-2` · `maui-tina-high-1.1.2`

</details>

<details>
<summary><strong>sv-SE</strong> — スウェーデン語 — スウェーデン (6 モデル)</summary>

- Alva — `2-0-1` · `alva-high-2.0.1`
- Alva — `3-0-1` · `maui-alva-high-3.0.1`
- Alva — `2-0-1` · `maui-alva-premium-1.0.0`
- Klara — `2-0-2` · `maui-klara-high-2.0.0`
- Oskar — `1-0-3` · `maui-oskar-high-1.0.0`
- Oskar — `2-0-1` · `maui-oskar-high-2.0.0`

</details>

<details>
<summary><strong>ta-IN</strong> — タミル語 — インド (1 モデル)</summary>

- Vani — `2-0-0` · `vani-high-2.0.0`

</details>

<details>
<summary><strong>te-IN</strong> — テルグ語 — インド (1 モデル)</summary>

- Geeta — `2-0-0` · `geeta-high-2.0.0`

</details>

<details>
<summary><strong>th-TH</strong> — タイ語 — タイ (2 モデル)</summary>

- Kanya — `2-0-0` · `kanya-high-2.0.0`
- Narisa — `1-0-1` · `maui-narisa-high-1.1.0`

</details>

<details>
<summary><strong>tr-TR</strong> — トルコ語 — トルコ (3 モデル)</summary>

- Cem — `3-0-2` · `cem-high-3.0.2`
- Cem — `4-0-1` · `maui-cem-high-4.0.1`
- Yelda — `2-0-2` · `maui-yelda-high-2.0.2`

</details>

<details>
<summary><strong>uk-UA</strong> — ウクライナ語 — ウクライナ (1 モデル)</summary>

- Lesya — `1-0-9` · `lesya-high-1.0.9`

</details>

<details>
<summary><strong>vi-VN</strong> — ベトナム語 — ベトナム (1 モデル)</summary>

- Linh — `1-1-1` · `linh-high-1.1.1`

</details>

<details>
<summary><strong>wuu-CN</strong> — 呉語 — 中国（上海） (1 モデル)</summary>

- Lulu — `1-0-1` · `lulu-high-1.0.1`

</details>

<details>
<summary><strong>zh-CN</strong> — 中国語 — 中国（標準中国語） (19 モデル)</summary>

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
<summary><strong>zh-CN-u-sd-cnln</strong> — 中国語 — 中国（遼寧） (1 モデル)</summary>

- Dongmei — `1-0-1` · `dongmei-high-1.0.1`

</details>

<details>
<summary><strong>zh-CN-u-sd-cnsc</strong> — 中国語 — 中国（四川） (2 モデル)</summary>

- Fangfang — `1-0-1` · `maui-fangfang-premium-1.0.1`
- Fangfang — `2-0-0` · `maui-fangfang-premium-2.0.0`

</details>

<details>
<summary><strong>zh-CN-u-sd-cnsn</strong> — 中国語 — 中国（陝西） (1 モデル)</summary>

- Haohao — `1-0-0` · `haohao-high-1.0.0`

</details>

<details>
<summary><strong>zh-HK</strong> — 中国語 — 香港 (7 モデル)</summary>

- Aasing — `1-0-0` · `maui-aasing-high-1.0.0`
- Fung — `1-0-0` · `maui-fung-premium-2.0.0`
- Sinji — `2-0-3` · `sinji-pro-2.0.3`
- Sinji — `1-0-1` · `maui-sinji-high-1.0.1`
- Sinji — `2-0-0` · `maui-sinji-premium-1.1.0`
- Sinji — `1-0-1` · `maui-sinji-premium-2.0.1`
- Wing — `1-0-0` · `maui-wing-premium-1.0.0`

</details>

<details>
<summary><strong>zh-TW</strong> — 中国語 — 台湾 (4 モデル)</summary>

- Meijia — `1-0-0` · `maui-meijia-high-1.0.0`
- Meijia — `1-0-0` · `maui-meijia-premium-1.0.0`
- Meijia — `2-0-0` · `maui-meijia-premium-2.0.0`
- 臺灣華語 — `eci-cht-6.1` · `eloquence-cht-6.1`

</details>

[機械可読の音声カタログ](../voices/catalog.json)も利用できます。

## セキュリティとプライバシー

ネットワーク接続は、選んだ音声パッケージのダウンロード、試聴用 WAV の取得、更新の確認に使用します。音声合成は端末上で行い、設定、選択した音声、ダウンロード済みのパッケージは端末に保存します。

ダウンロードとインストールには、TLS 接続、ファイルサイズと SHA-256 の照合、安全な展開、DAT/HDR 検証、アトミックな切り替えと失敗時のロールバックが含まれます。

## アーキテクチャ

- **ユーザーインターフェース**：Kotlin + Jetpack Compose
- **システム TTS との連携**：独自の `TextToSpeechService`
- **音声エンジン用アダプター**：Vocalizer、Maui、Siri、Eloquence、OpenEVV
- **ダウンロードとインストール**：プロファイルとパッケージの厳密な対応付け、HTTPS、SHA-256 検証、検証後の適用、ロールバック
- **カタログ**：[音声カタログ JSON](../voices/catalog.json)と[音声一覧](../voices/index.md)
- **モデルのリポジトリ**：`nbox/Apple-TTS-Voices-for-Android-models` の `model-pack-1.0.1` リリース。28 個の音声パッケージと共有の `maui-common` を含みます。

## 開発者向けビルド

必要なもの：Git、Python 3、JDK 17、Android SDK Platform 36、Build Tools 36.0.0。

```bash
git clone https://github.com/nbox/Apple-TTS-Voices-for-Android.git
cd Apple-TTS-Voices-for-Android
./build --check-only
```

ソースのチェックに音声モデルやネイティブランタイムは不要です。実機確認用の APK をビルドするには、承認済みのランタイム一式とリモートパッケージのマニフェストを用意します。

```bash
LOCAL_VOICES_RESEARCH_ROOT=/path/to/runtime-bundle \
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --online --device-candidate --preview-samples
```

Windows では `build.ps1` を使用します。対応するオプションは `-CheckOnly`、`-Online`、`-DeviceCandidate`、`-PreviewSamples` です。

配布用ビルドでは、保護された環境変数または CI のシークレット経由で、署名用のキーストア、キーエイリアス、パスワードを渡します。

```bash
LOCAL_VOICES_RESEARCH_ROOT=/path/to/runtime-bundle \
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --online --preview-samples --publishable
```

`dist/` に ARM64 APK、SHA-256 チェックサム、ビルドレポートが出力されます。詳細は[開発ガイド（ロシア語）](../DEVELOPMENT.md)と [TTS モデルの追加手順（ロシア語）](../ADDING_TTS_MODEL.ru.md)を参照してください。

## ライセンス

プロジェクトとサードパーティー製の音声・ランタイムは、公開配布前に別途ライセンス確認が必要です。ライセンス情報とクレジットは [LICENSE](../../LICENSE) および公開手順の文書を参照してください。
