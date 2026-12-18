# GitHub release handoff

> **Current state (2026-12-18):** repository `nbox/Apple-tts-voices-Android-models` and ordinary Release `model-pack-1.0.0` are published. All 29 assets are present and reachable. The old “create repository/upload assets” steps below are historical and no longer pending. The next gate is completing the full WAV preview set, separating model and preview repositories, then building the preview-enabled device candidate for physical ARM64 acceptance. Production signing remains post-acceptance.


This document is the handoff from the local prerelease build to the first
public repository release. The current checkout intentionally contains no
repository URL, token or production signing key, so the commands below stop
short of publishing.

## Assets ready locally

`scratch/remote-package-staging-v2/staging-report.json` contains 28 research
voice ZIPs and one `maui-common-v1.zip`. The archives are exact-payload staged
files; `tools/create_remote_manifest.py` reopens every ZIP and checks every
payload byte before writing a manifest.

```sh
python3 tools/stage_remote_packages.py \
  --project . --output scratch/remote-package-staging-v2
```

The current staging set is approximately 2.57 GB (28 voice archives plus the
6.8 MB Maui common archive). Do not commit this directory to the public tree.

## Publish sequence

1. Create the repository `apple-tts-voices-android` (unofficial project).
2. Create one immutable prerelease tag, for example `prerelease-0.90.0`.
3. Upload all 29 ZIPs as release assets. Do not rename an archive after the
   manifest is generated.
4. Record the commit SHA containing the release metadata and create the real
   manifest:

```sh
python3 tools/create_remote_manifest.py \
  scratch/remote-package-staging-v2/staging-report.json \
  --repository https://github.com/OWNER/apple-tts-voices-android \
  --revision <40-character-commit-sha> \
  --release-tag prerelease-0.90.0 \
  --output docs/voices/remote-packages.json
python3 tools/validate_remote_package_manifest.py \
  docs/voices/remote-packages.json --catalog docs/voices/catalog.json
python3 tools/probe_remote_release.py docs/voices/remote-packages.json
```

5. Upload the manifest and commit it. Build the APK only with the resulting
   manifest:

```sh
REMOTE_MANIFEST="$PWD/docs/voices/remote-packages.json" ./build --online
```

После одобрения WAV и настройки production signing финальный gate выполняется
строго в fail-closed режиме:

```sh
REMOTE_MANIFEST="$PWD/docs/voices/remote-packages.json" \
LOCAL_VOICES_KEYSTORE=/secure/release.jks \
LOCAL_VOICES_STORE_PASSWORD='…' LOCAL_VOICES_KEY_ALIAS='…' \
LOCAL_VOICES_KEY_PASSWORD='…' \
./build --online --preview-samples --publishable
```

`--publishable` отклоняет placeholder-репозиторий, synthetic revision,
неодобренные WAV, несовпадающий revision WAV/voice manifest, недоступные
release assets и отсутствие production-подписи.

The manifest is rejected unless all 28 research profiles and the single
`maui-common` shared package are present with immutable GitHub Release URLs,
exact sizes, hashes and payloads.

## WAV preview handoff

`scratch/preview-staging-v2` contains 243 recovered WAV candidates. The target is a complete 243-profile preview set in the main application repository, not a partial publication. They are
marked `REVIEW_REQUIRED`; they must not be published automatically. Each sample
needs owner approval, a final repository revision, device/method metadata and
an `APPROVED` entry in `docs/voices/sample-links.json`. The remaining 18
all 243 profiles now have a local candidate; none is approved automatically.

The missing historical candidates are:

```text
eloquence-chs-6.1
eloquence-reed-enu-6.1
maui-emma-premium-5.0.1
maui-fangfang-premium-1.0.1
maui-meijia-premium-1.0.0
maui-monica-high-3.0.0
maui-sinji-premium-2.0.1
milena-high-1.0.6
openevv-enu-source-d3bd41d
openevv-frfr-source-d3bd41d
siri-francesca-neural-1061
siri-helena-neural-1068
siri-luisa-neural-1011
siri-marie-neural-1076
siri-minji-neural-1039
siri-oren-neural-1033
siri-simone-natural-5029
siri-yelena-source-1125
```

## Preview-enabled candidate

The model repository and WAV preview repository are separate. The application must
accept `modelRepository` for ZIP packages and `previewRepository` for
`docs/voices/sample-links.json` and raw WAV files. The current build script does
not yet expose this separation; add only this small configuration change before
building the preview-enabled candidate.

## Release gates still external

- GitHub repository and release assets;
- complete approved WAV manifest (243/243);
- preview-enabled APK and physical ARM64 Android acceptance;
- production keystore/signing decision.

Until the real manifest and device acceptance are complete, the local APK is a
technical artifact only, not a device candidate or public release.

The clean allowlisted source export was also checked with `./build --check-only`;
catalog and public-tree checks pass without copying private runtime inputs.

The latest locally verified technical artifact is
`dist/LocalVoices-0.90.0-prerelease-arm64.apk` (33,928,401 bytes,
SHA-256 `3b8020794101a06796dd11b223f88abfaa1c41fd51b67ab0aa9e36b0ed68f281`).
It embeds the synthetic manifest and must not be used as the device candidate.
