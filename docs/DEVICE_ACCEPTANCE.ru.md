# ARM64 device acceptance — current evidence

> Актуализация 2026-12-19: preview-enabled APK собран с реальными model и
> preview manifest. Полная физическая ARM64-приёмка всё ещё не заявляется.

## Completed offline and AVD gates

- APK: `dist/LocalVoices-0.90.0-prerelease-arm64.apk`
- SHA-256: `57c5126719502b59f49d1a431b413cb914b7368f7887e732299d3fbd9a92ac97`
- version: `0.90.0-prerelease` / versionCode `272`; package
  `org.ttsresearch.localvoices`
- online model manifest: Release `model-pack-1.0.0`, 28 research ZIP +
  `maui-common`, 29/29 assets reachable
- preview manifest: `READY`, 243/243 WAV, repository
  `nbox/Apple-TTS-Voices-for-Android`
- В prerelease источник preview и проверки обновлений зафиксирован через
  `BuildConfig.PREVIEW_REPOSITORY`; пользовательское редактирование URL из
  настроек отключено. Это обязательное поведение prerelease/release.
- 299 unit tests, APK v2 signature, arm64-only, no models/WAV in APK, 16 KiB
  zip alignment
- AVD smoke acceptance completed on `LocalVoices_API35_ARM64` (Android 15/API
  35, arm64-v8a, 4 KiB pages): install, launch, GitHub WAV preview with
  spinner/playback, Samantha download/SHA/install/native synthesis/delete/reinstall,
  Paya/Maui common path, Milena install, controls and mixed RU+Latin synthesis.
- The same APK installed and launched on `LocalVoices_API35_ARM64_16K`
  (arm64-v8a, page size 16384) without fatal/linker errors; GitHub preview was
  also exercised there.

Evidence: `experiments/preview-device-acceptance-20261218T1625Z/acceptance.json`
(and the recorded AVD screenshot).

## Not yet accepted

A physical ARM64 Android device is not connected; owner acceptance will be
performed separately. Therefore the following remain open for owner verification: complete 243-profile runtime matrix, interruption-based resume on device,
full Siri/Eloquence/OpenEVV/remaining-backend synthesis matrix, and physical
manual mixed-text/listening acceptance. AVD results do not replace the physical
device gate.

To close this stage, connect an ARM64 Android phone with USB debugging and record
PASS/FAIL rows for download, resume, SHA, install, synthesis, preview, playback,
cold restart, delete, reinstall, controls and mixed RU+EN/fallback.
