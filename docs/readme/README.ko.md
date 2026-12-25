[English](../../README.md) · [Русский](README.ru.md) · [中文](README.zh.md) · [Español](README.es.md) · [Français](README.fr.md) · [Italiano](README.it.md) · [Deutsch](README.de.md) · [Português](README.pt.md) · **한국어** · [日本語](README.ja.md)
<details>
<summary><strong>Other TTS languages</strong> (37)</summary>

[العربية](README.ar.md) · [Български](README.bg.md) · [भोजपुरी](README.bho.md) · [বাংলা](README.bn.md) · [Català](README.ca.md) · [Čeština](README.cs.md) · [Dansk](README.da.md) · [Ελληνικά](README.el.md) · [Euskara](README.eu.md) · [فارسی](README.fa.md) · [Suomi](README.fi.md) · [Galego](README.gl.md) · [ગુજરાતી](README.gu.md) · [עברית](README.he.md) · [हिन्दी](README.hi.md) · [Hrvatski](README.hr.md) · [Magyar](README.hu.md) · [Bahasa Indonesia](README.id.md) · [ಕನ್ನಡ](README.kn.md) · [मराठी](README.mr.md) · [Bahasa Melayu](README.ms.md) · [Norsk bokmål](README.nb.md) · [Nederlands](README.nl.md) · [ଓଡ଼ିଆ](README.or.md) · [ਪੰਜਾਬੀ](README.pa.md) · [Polski](README.pl.md) · [Română](README.ro.md) · [Slovenčina](README.sk.md) · [Slovenščina](README.sl.md) · [Svenska](README.sv.md) · [தமிழ்](README.ta.md) · [తెలుగు](README.te.md) · [ไทย](README.th.md) · [Türkçe](README.tr.md) · [Українська](README.uk.md) · [Tiếng Việt](README.vi.md) · [吴语](README.wuu.md)

</details>


# Apple TTS Voices for Android

<p align="center">
  <img src="../branding/apple-tts-voices-for-android.png" width="180" alt="Apple TTS Voices for Android" />
</p>

**Apple TTS Voices for Android는 Apple 음성을 Android에서 사용할 수 있게 옮긴 비공식 프로젝트입니다.** 67개 언어·지역 조합에 걸친 243개 음성 프로필 중에서 원하는 음성을 선택할 수 있습니다. 음성 패키지를 설치하면 Android의 시스템 텍스트 음성 변환(TTS) 기능으로 기기에서 바로 읽어 줍니다. 합성에 클라우드 연결은 필요하지 않습니다.

## 다운로드

- [GitHub 최신 릴리스](https://github.com/nbox/Apple-TTS-Voices-for-Android/releases/latest)

## 스크린샷

<p align="center">
  <img src="../screenshots/01-language-list.png" width="190" alt="Android의 Apple 음성 목록과 언어 검색" />
  <img src="../screenshots/02-voice-picker.png" width="190" alt="지역별 TTS 음성 선택" />
  <img src="../screenshots/03-voice-settings.png" width="190" alt="읽기 속도, 음높이, 음량 설정" />
  <img src="../screenshots/04-interface-settings.png" width="190" alt="앱 표시 언어 설정" />
</p>

## 앱 기능

- 47개 언어 코드와 67개 언어·지역 조합에 걸친 243개 음성 프로필
- 언어, 지역, 음성 이름, 품질, 버전으로 검색
- 음성 패키지를 내려받기 전에 WAV 샘플 미리 듣기
- TLS로 지정된 패키지를 다운로드하고, 파일 크기와 SHA-256을 확인한 뒤 안전하게 압축 해제
- Android의 `TextToSpeechService`를 통한 기기 내 음성 합성
- 읽기 속도, 음높이, 음량 조절과 선택한 음성·설정 저장
- 새 패키지를 원자적으로 적용하고, 실패하면 롤백하여 기존 음성 보호
- 모델과 미리 듣기 샘플을 별도 저장소에 보관하고 매니페스트에 버전과 출처 기록
- Vocalizer, Maui, Siri, Eloquence, OpenEVV 음성 엔진 지원

## 앱 표시 언어

기본적으로 Android 시스템 언어를 따르며, 설정에서 직접 바꿀 수도 있습니다. 지원 언어: **English** (`en`) · **Русский** (`ru`) · **中文** (`zh`) · **Español** (`es`) · **Français** (`fr`) · **Italiano** (`it`) · **Deutsch** (`de`) · **Português** (`pt`) · **한국어** (`ko`) · **日本語** (`ja`).

표시 언어를 바꿔도 음성 이름과 읽어 줄 텍스트는 변경되지 않습니다.

## 언어 및 지역

카탈로그에는 **243개 음성 프로필**, **67개 언어·지역 조합**, **47개 언어 코드**가 있습니다. 각 항목을 펼치면 해당 언어·지역의 TTS 모델 전체 목록과 버전, 프로필 ID를 확인할 수 있습니다.

<details>
<summary><strong>ar-001</strong> — 아랍어 — 전 세계 (모델 8개)</summary>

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
<summary><strong>bg-BG</strong> — 불가리아어 — 불가리아 (모델 1개)</summary>

- Daria — `2-1-1` · `daria-high-2.1.1`

</details>

<details>
<summary><strong>bho-IN</strong> — 보즈푸리어 — 인도 (모델 1개)</summary>

- Jaya — `1-1-1` · `jaya-high-1.1.1`

</details>

<details>
<summary><strong>bn-IN</strong> — 벵골어 — 인도 (모델 2개)</summary>

- Paya — `1-0-3` · `paya-high-1.0.3`
- Tara — `tara-1029` · `siri-tara-bn-neuralax-1029`

</details>

<details>
<summary><strong>ca-ES</strong> — 카탈루냐어 — 스페인 (모델 2개)</summary>

- Jordi — `2-0-0` · `jordi-high-2.0.0`
- Montserrat — `2-0-1` · `maui-montserrat-high-2.0.1`

</details>

<details>
<summary><strong>ca-ES-u-sd-esvc</strong> — 카탈루냐어 — 스페인(발렌시아어) (모델 1개)</summary>

- Empar — `2-0-0` · `empar-high-2.0.0`

</details>

<details>
<summary><strong>cs-CZ</strong> — 체코어 — 체코 (모델 3개)</summary>

- Iveta — `1-1-5` · `iveta-high-1.1.5`
- Zuzana — `1-0-2` · `maui-zuzana-high-1.0.2`
- Zuzana — `1-0-1` · `maui-zuzana-premium-1.0.1`

</details>

<details>
<summary><strong>da-DK</strong> — 덴마크어 — 덴마크 (모델 4개)</summary>

- Magnus — `3-0-0` · `magnus-high-3.0.0`
- Magnus — `4-0-0` · `maui-magnus-high-4.0.0`
- Sara — `3-0-0` · `maui-sara-high-3.0.0`
- Sara — `2-1-1` · `maui-sara-high-legacy-3.0.0`

</details>

<details>
<summary><strong>de-DE</strong> — 독일어 — 독일 (모델 8개)</summary>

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
<summary><strong>el-GR</strong> — 그리스어 — 그리스 (모델 2개)</summary>

- Melina — `3-0-2` · `melina-high-3.0.2`
- Nikos — `2-0-1` · `nikos-high-2.0.1`

</details>

<details>
<summary><strong>en-AU</strong> — 영어 — 호주 (모델 11개)</summary>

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
<summary><strong>en-GB</strong> — 영어 — 영국 (모델 8개)</summary>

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
<summary><strong>en-GB-u-sd-gbsct</strong> — 영어 — 영국(스코틀랜드) (모델 1개)</summary>

- Fiona — `1-0-2` · `fiona-high-1.0.2`

</details>

<details>
<summary><strong>en-IE</strong> — 영어 — 아일랜드 (모델 1개)</summary>

- Moira — `2-0-0` · `moira-high-2.0.0`

</details>

<details>
<summary><strong>en-IN</strong> — 영어 — 인도 (모델 10개)</summary>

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
<summary><strong>en-US</strong> — 영어 — 미국 (모델 19개)</summary>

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
<summary><strong>en-ZA</strong> — 영어 — 남아프리카공화국 (모델 2개)</summary>

- Tessa — `1-0-2` · `tessa-high-1.0.2`
- Xander — `xander-1045` · `siri-xander-neural-1045`

</details>

<details>
<summary><strong>es-AR</strong> — 스페인어 — 아르헨티나 (모델 2개)</summary>

- Diego — `2-0-0` · `diego-high-2.0.0`
- Isabela — `1-0-5` · `maui-isabela-high-1.0.1`

</details>

<details>
<summary><strong>es-CL</strong> — 스페인어 — 칠레 (모델 1개)</summary>

- Francisca — `1-0-1` · `francisca-high-1.0.1`

</details>

<details>
<summary><strong>es-CO</strong> — 스페인어 — 콜롬비아 (모델 3개)</summary>

- Carlos — `2-0-0` · `carlos-high-2.0.0`
- Soledad — `2-0-1` · `maui-soledad-high-2.0.0`
- Ximena — `1-0-2` · `maui-ximena-high-1.0.0`

</details>

<details>
<summary><strong>es-ES</strong> — 스페인어 — 스페인 (모델 7개)</summary>

- Jorge — `2-1-0` · `jorge-high-2.1.0`
- Luisa — `luisa-1011` · `siri-luisa-neural-1011`
- Marisol — `3-1-3` · `maui-marisol-high-3.1.1`
- Marisol — `3-0-0` · `maui-marisol-high-4.0.0`
- Marisol — `3-0-4` · `maui-marisol-premium-2.0.1`
- Monica — `1-0-1` · `monica-compact-1.0.1`
- Monica — `3-0-0` · `maui-monica-high-3.0.0`

</details>

<details>
<summary><strong>es-MX</strong> — 스페인어 — 멕시코 (모델 4개)</summary>

- Angelica — `2-0-0` · `angelica-high-2.0.0`
- Juan — `2-0-0` · `maui-juan-high-2.0.0`
- Juan — `3-0-0` · `maui-juan-high-3.0.0`
- Paulina — `2-0-1` · `maui-paulina-high-2.0.0`

</details>

<details>
<summary><strong>eu-ES</strong> — 바스크어 — 스페인 (모델 1개)</summary>

- Miren — `2-0-0` · `miren-high-2.0.0`

</details>

<details>
<summary><strong>fa-IR</strong> — 페르시아어 — 이란 (모델 1개)</summary>

- Dariush — `1-0-4` · `dariush-high-1.0.4`

</details>

<details>
<summary><strong>fi-FI</strong> — 핀란드어 — 핀란드 (모델 2개)</summary>

- Onni — `2-0-0` · `onni-high-2.0.0`
- Satu — `2-0-1` · `satu-high-2.0.1`

</details>

<details>
<summary><strong>fr-BE</strong> — 프랑스어 — 벨기에 (모델 1개)</summary>

- Aude — `1-0-0` · `maui-aude-high-1.0.0`

</details>

<details>
<summary><strong>fr-CA</strong> — 프랑스어 — 캐나다 (모델 6개)</summary>

- Amelie — `1-1-1` · `maui-amelie-high-1.1.1`
- Amelie — `1-0-0` · `maui-amelie-premium-legacy-1.0.0`
- Amelie — `2-0-1` · `maui-amelie-pro-2.0.1`
- Chantal — `2-1-0` · `maui-chantal-high-2.1.0`
- Français canadien — `eci-frc-6.1` · `eloquence-frc-6.1`
- Nicolas — `2-0-0` · `maui-nicolas-high-2.0.0`

</details>

<details>
<summary><strong>fr-FR</strong> — 프랑스어 — 프랑스 (모델 8개)</summary>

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
<summary><strong>gl-ES</strong> — 갈리시아어 — 스페인 (모델 1개)</summary>

- Carmela — `2-0-0` · `carmela-high-2.0.0`

</details>

<details>
<summary><strong>gu-IN</strong> — 구자라트어 — 인도 (모델 1개)</summary>

- Tara — `tara-1029` · `siri-tara-gu-neuralax-1029`

</details>

<details>
<summary><strong>he-IL</strong> — 히브리어 — 이스라엘 (모델 1개)</summary>

- Carmit — `2-0-1` · `carmit-high-2.0.1`

</details>

<details>
<summary><strong>hi-IN</strong> — 힌디어 — 인도 (모델 7개)</summary>

- Kiyara — `3-0-0` · `maui-kiyara-high-1.0.4`
- Kiyara — `1-0-1` · `maui-kiyara-high-legacy-1.0.4`
- Kiyara — `3-0-0` · `maui-kiyara-premium-1.0.1`
- Kiyara — `1-0-0` · `maui-kiyara-premium-legacy-1.0.0`
- Lekha — `1-1-3` · `lekha-high-1.1.3`
- Neel — `1-0-4` · `neel-high-1.0.4`
- Tara — `tara-1029` · `siri-tara-hi-neuralax-1029`

</details>

<details>
<summary><strong>hr-HR</strong> — 크로아티아어 — 크로아티아 (모델 1개)</summary>

- Lana — `2-0-0` · `maui-lana-high-2.0.0`

</details>

<details>
<summary><strong>hu-HU</strong> — 헝가리어 — 헝가리 (모델 2개)</summary>

- Mariska — `2-0-3` · `mariska-high-2.0.3`
- Mariska — `1-0-0` · `maui-mariska-premium-1.0.0`

</details>

<details>
<summary><strong>id-ID</strong> — 인도네시아어 — 인도네시아 (모델 1개)</summary>

- Damayanti — `2-0-1` · `damayanti-high-2.0.1`

</details>

<details>
<summary><strong>it-IT</strong> — 이탈리아어 — 이탈리아 (모델 11개)</summary>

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
<summary><strong>ja-JP</strong> — 일본어 — 일본 (모델 3개)</summary>

- Kyoko — `1-0-1` · `kyoko-high-1.0.1`
- Oren — `oren-1033` · `siri-oren-neural-1033`
- Otoya — `1-0-1` · `maui-otoya-high-1.0.0`

</details>

<details>
<summary><strong>kn-IN</strong> — 칸나다어 — 인도 (모델 1개)</summary>

- Alpana — `1-1-2` · `alpana-high-1.1.2`

</details>

<details>
<summary><strong>ko-KR</strong> — 한국어 — 대한민국 (모델 9개)</summary>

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
<summary><strong>mr-IN</strong> — 마라티어 — 인도 (모델 2개)</summary>

- Ananya — `1-0-1` · `ananya-high-1.0.1`
- Tara — `tara-1029` · `siri-tara-mr-neuralax-1029`

</details>

<details>
<summary><strong>ms-MY</strong> — 말레이어 — 말레이시아 (모델 1개)</summary>

- Amira — `2-0-0` · `amira-high-2.0.0`

</details>

<details>
<summary><strong>nb-NO</strong> — 노르웨이어(보크몰) — 노르웨이 (모델 4개)</summary>

- Henrik — `2-0-1` · `henrik-high-2.0.1`
- Henrik — `3-0-0` · `maui-henrik-high-3.0.0`
- Nora — `2-1-0` · `maui-nora-high-2.1.0`
- Nora — `3-0-0` · `maui-nora-high-4.0.0`

</details>

<details>
<summary><strong>nl-BE</strong> — 네덜란드어 — 벨기에 (모델 1개)</summary>

- Ellen — `2-0-2` · `ellen-high-2.0.2`

</details>

<details>
<summary><strong>nl-NL</strong> — 네덜란드어 — 네덜란드 (모델 2개)</summary>

- Claire — `3-0-2` · `maui-claire-high-2.0.0`
- Xander — `1-1-5` · `xander-high-1.1.5`

</details>

<details>
<summary><strong>or-IN</strong> — 오디아어 — 인도 (모델 1개)</summary>

- Tara — `tara-1029` · `siri-tara-or-neuralax-1029`

</details>

<details>
<summary><strong>pa-IN</strong> — 펀자브어 — 인도 (모델 1개)</summary>

- Tara — `tara-1029` · `siri-tara-pa-neuralax-1029`

</details>

<details>
<summary><strong>pl-PL</strong> — 폴란드어 — 폴란드 (모델 4개)</summary>

- Ewa — `2-0-0` · `ewa-high-2.0.0`
- Ewa — `1-0-0` · `maui-ewa-premium-1.0.0`
- Krzysztof — `2-0-0` · `maui-krzysztof-high-2.0.0`
- Zosia — `2-0-1` · `maui-zosia-high-2.0.1`

</details>

<details>
<summary><strong>pt-BR</strong> — 포르투갈어 — 브라질 (모델 4개)</summary>

- Felipe — `1-1-3` · `maui-felipe-high-1.0.0`
- Fernanda — `2-0-0` · `maui-fernanda-high-2.0.0`
- Fernanda — `1-1-4` · `maui-fernanda-high-legacy-1.0.0`
- Luciana — `2-1-0` · `luciana-high-2.1.0`

</details>

<details>
<summary><strong>pt-PT</strong> — 포르투갈어 — 포르투갈 (모델 4개)</summary>

- Catarina — `2-0-0` · `maui-catarina-high-2.0.0`
- Joana — `3-0-0` · `maui-joana-high-3.0.0`
- Joana — `4-0-0` · `maui-joana-high-4.0.0`
- Joaquim — `2-0-0` · `joaquim-high-2.0.0`

</details>

<details>
<summary><strong>ro-RO</strong> — 루마니아어 — 루마니아 (모델 1개)</summary>

- Ioana — `2-0-2` · `ioana-high-2.0.2`

</details>

<details>
<summary><strong>ru-RU</strong> — 러시아어 — 러시아 (모델 8개)</summary>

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
<summary><strong>sk-SK</strong> — 슬로바키아어 — 슬로바키아 (모델 1개)</summary>

- Laura — `1-0-4` · `laura-high-1.0.4`

</details>

<details>
<summary><strong>sl-SI</strong> — 슬로베니아어 — 슬로베니아 (모델 1개)</summary>

- Tina — `1-1-2` · `maui-tina-high-1.1.2`

</details>

<details>
<summary><strong>sv-SE</strong> — 스웨덴어 — 스웨덴 (모델 6개)</summary>

- Alva — `2-0-1` · `alva-high-2.0.1`
- Alva — `3-0-1` · `maui-alva-high-3.0.1`
- Alva — `2-0-1` · `maui-alva-premium-1.0.0`
- Klara — `2-0-2` · `maui-klara-high-2.0.0`
- Oskar — `1-0-3` · `maui-oskar-high-1.0.0`
- Oskar — `2-0-1` · `maui-oskar-high-2.0.0`

</details>

<details>
<summary><strong>ta-IN</strong> — 타밀어 — 인도 (모델 1개)</summary>

- Vani — `2-0-0` · `vani-high-2.0.0`

</details>

<details>
<summary><strong>te-IN</strong> — 텔루구어 — 인도 (모델 1개)</summary>

- Geeta — `2-0-0` · `geeta-high-2.0.0`

</details>

<details>
<summary><strong>th-TH</strong> — 태국어 — 태국 (모델 2개)</summary>

- Kanya — `2-0-0` · `kanya-high-2.0.0`
- Narisa — `1-0-1` · `maui-narisa-high-1.1.0`

</details>

<details>
<summary><strong>tr-TR</strong> — 터키어 — 튀르키예 (모델 3개)</summary>

- Cem — `3-0-2` · `cem-high-3.0.2`
- Cem — `4-0-1` · `maui-cem-high-4.0.1`
- Yelda — `2-0-2` · `maui-yelda-high-2.0.2`

</details>

<details>
<summary><strong>uk-UA</strong> — 우크라이나어 — 우크라이나 (모델 1개)</summary>

- Lesya — `1-0-9` · `lesya-high-1.0.9`

</details>

<details>
<summary><strong>vi-VN</strong> — 베트남어 — 베트남 (모델 1개)</summary>

- Linh — `1-1-1` · `linh-high-1.1.1`

</details>

<details>
<summary><strong>wuu-CN</strong> — 우어(중국어) — 중국 상하이 (모델 1개)</summary>

- Lulu — `1-0-1` · `lulu-high-1.0.1`

</details>

<details>
<summary><strong>zh-CN</strong> — 중국어 — 중국(표준 중국어) (모델 19개)</summary>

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
<summary><strong>zh-CN-u-sd-cnln</strong> — 중국어 — 중국 랴오닝 (모델 1개)</summary>

- Dongmei — `1-0-1` · `dongmei-high-1.0.1`

</details>

<details>
<summary><strong>zh-CN-u-sd-cnsc</strong> — 중국어 — 중국 쓰촨 (모델 2개)</summary>

- Fangfang — `1-0-1` · `maui-fangfang-premium-1.0.1`
- Fangfang — `2-0-0` · `maui-fangfang-premium-2.0.0`

</details>

<details>
<summary><strong>zh-CN-u-sd-cnsn</strong> — 중국어 — 중국 산시 (모델 1개)</summary>

- Haohao — `1-0-0` · `haohao-high-1.0.0`

</details>

<details>
<summary><strong>zh-HK</strong> — 중국어 — 홍콩 (모델 7개)</summary>

- Aasing — `1-0-0` · `maui-aasing-high-1.0.0`
- Fung — `1-0-0` · `maui-fung-premium-2.0.0`
- Sinji — `2-0-3` · `sinji-pro-2.0.3`
- Sinji — `1-0-1` · `maui-sinji-high-1.0.1`
- Sinji — `2-0-0` · `maui-sinji-premium-1.1.0`
- Sinji — `1-0-1` · `maui-sinji-premium-2.0.1`
- Wing — `1-0-0` · `maui-wing-premium-1.0.0`

</details>

<details>
<summary><strong>zh-TW</strong> — 중국어 — 대만 (모델 4개)</summary>

- Meijia — `1-0-0` · `maui-meijia-high-1.0.0`
- Meijia — `1-0-0` · `maui-meijia-premium-1.0.0`
- Meijia — `2-0-0` · `maui-meijia-premium-2.0.0`
- 臺灣華語 — `eci-cht-6.1` · `eloquence-cht-6.1`

</details>

[기계 판독용 카탈로그](../voices/catalog.json)도 제공됩니다.

## 보안 및 개인정보 보호

앱은 선택한 음성 패키지 다운로드, WAV 샘플 가져오기, 업데이트 확인에만 네트워크를 사용합니다. 음성 합성은 기기에서 실행하며 설정, 선택한 음성 및 다운로드한 패키지는 기기에 저장합니다.

다운로드와 설치에는 TLS 연결, 파일 크기 및 SHA-256 확인, 안전한 압축 해제, DAT/HDR 검증, 원자적 적용, 실패 시 롤백이 포함됩니다.

## 아키텍처

- **사용자 인터페이스**: Kotlin + Jetpack Compose
- **시스템 TTS 연동**: 자체 `TextToSpeechService`
- **음성 엔진 어댑터**: Vocalizer, Maui, Siri, Eloquence, OpenEVV
- **다운로드 및 설치**: 지정된 프로필에 맞는 패키지를 HTTPS로 내려받고 SHA-256을 검증한 다음 적용하며, 실패 시 롤백
- **카탈로그**: [음성 카탈로그 JSON](../voices/catalog.json), [음성 목록](../voices/index.md)
- **모델 저장소**: `nbox/Apple-TTS-Voices-for-Android-models`의 `model-pack-1.0.1` 릴리스, 음성 패키지 28개와 공용 `maui-common`

## 개발자용 빌드

준비물: Git, Python 3, JDK 17, Android SDK Platform 36 및 Build Tools 36.0.0.

```bash
git clone https://github.com/nbox/Apple-TTS-Voices-for-Android.git
cd Apple-TTS-Voices-for-Android
./build --check-only
```

소스만 검사할 때는 음성 모델이나 네이티브 런타임이 필요하지 않습니다. 기기에서 검증할 APK를 빌드하려면 승인된 런타임 번들과 원격 패키지 매니페스트를 준비합니다.

```bash
LOCAL_VOICES_RESEARCH_ROOT=/path/to/runtime-bundle \
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --online --device-candidate --preview-samples
```

Windows에서는 `build.ps1`을 사용합니다. 대응 옵션은 `-CheckOnly`, `-Online`, `-DeviceCandidate`, `-PreviewSamples`입니다.

배포용 APK를 만들 때는 보호된 환경 변수 또는 CI 시크릿으로 서명용 키스토어, 키 별칭, 비밀번호를 설정합니다.

```bash
LOCAL_VOICES_RESEARCH_ROOT=/path/to/runtime-bundle \
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --online --preview-samples --publishable
```

빌드 결과물인 ARM64 APK, SHA-256 체크섬, 빌드 보고서는 `dist/`에 저장됩니다. [개발 가이드(러시아어)](../DEVELOPMENT.md)와 [TTS 모델 추가 가이드(러시아어)](../ADDING_TTS_MODEL.ru.md)를 참고하세요.

## 라이선스

공개 배포 전에는 프로젝트와 타사 음성·런타임의 라이선스를 별도로 검토해야 합니다. 라이선스와 저작자 표기 정보는 [LICENSE](../../LICENSE)와 배포 문서를 참고하세요.
