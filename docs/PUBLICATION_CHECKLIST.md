# Publication checklist

## Public source

- [x] Kotlin/Compose app, own `TextToSpeechService`, mappings, downloader and integrity checks.
- [x] Exact catalog: 243 profiles in 67 locales.
- [x] Complete approved WAV preview set: 243/243.
- [x] Remote model manifest contract and validators.
- [x] Gradle Wrapper, `./build`, Windows entry point and public export tool.
- [x] Root `.gitignore` excludes local state, credentials, binaries and runtime data.
- [x] Adaptive launcher icon and production SVG source.
- [x] Russian README draft with screenshots and developer instructions.

## Before public release

- [ ] Review and approve the Russian README.
- [ ] Confirm application repository URL, application ID, versioning and release tag.
- [ ] Configure production signing secrets in GitHub/CI.
- [ ] Build with the real model manifest and preview manifest.
- [ ] Run unit tests, lint, APK inspection, SHA-256 and 16 KiB alignment checks.
- [ ] Complete physical ARM64 device acceptance.
- [ ] Publish APK and checksum as Release assets.
- [ ] Complete legal review of third-party voices and runtime assets.

## Invariants

- No model archives, native runtime, APK, keystore or token enters Git history.
- Every model archive has immutable URL, size and SHA-256.
- Every preview has exact profile ID, manifest revision, size and SHA-256.
- `modelRepository` and `previewRepository` remain separate.
- A failed download never replaces the selected working voice.
