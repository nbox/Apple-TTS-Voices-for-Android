# GitHub release handoff

> **Current state (2026-12-18):** repository `nbox/Apple-tts-voices-Android-models` and ordinary Release `model-pack-1.0.0` are published. All 29 assets are present and reachable. The old “create repository/upload assets” steps below are historical and no longer pending. The model and preview repositories are separated, the full WAV preview set is published, and the preview-enabled device candidate is built. The next gate is physical ARM64 acceptance; production signing remains post-acceptance. Production signing remains post-acceptance.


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

`scratch/preview-staging-v2` is historical staging evidence. The current main
application repository contains the complete 243-profile preview set: every entry
is `APPROVED` in `docs/voices/sample-links.json`, with repository revision,
device/method provenance, size and SHA-256. No partial preview set is used.

The following names are retained only as historical staging identifiers; they
are no longer missing from the published manifest:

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
`docs/voices/sample-links.json` and raw WAV files. The separation is implemented: `modelRepository` supplies ZIP packages and
`previewRepository` supplies `sample-links.json` and raw WAV files.

## Release gates still external

- physical ARM64 Android acceptance;
- production signing and public APK publication;
- production keystore/signing decision.

The real manifests are complete and the APK is a device candidate. Until physical
ARM64 acceptance is complete, it remains a technical prerelease rather than a
public release.

The clean allowlisted source export was also checked with `./build --check-only`;
catalog and public-tree checks pass without copying private runtime inputs.

The latest locally verified technical artifact is
`dist/LocalVoices-0.90.0-prerelease-arm64.apk` (33,947,471 bytes,
SHA-256 `2f7a890312136a357874dc8285da155522e9488876446c5b116d93eccbb09bee`).
It is the preview-enabled technical candidate; it uses the real model and preview manifests and is signed with a test key.
