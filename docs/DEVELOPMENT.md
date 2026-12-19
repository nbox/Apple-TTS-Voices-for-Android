# Local Voices: development

## Requirements

- JDK 17;
- Android SDK with platform/build-tools 36.0.0;
- an ARM64 Android target for runtime acceptance;
- internet access only for Gradle dependencies and exact voice archives requested by the app.

The repository never downloads TTS models during a build. Voice packages are selected and downloaded by the app using the exact URL, expected size and full SHA-256 recorded in `docs/voices/catalog.json`.

## Build

From the repository root:

```sh
./build --check-only
```

This validates the public catalog, the preview template and the required research-input contract without building an APK. A full local research build requires an **authorized external input bundle**. It is not part of Git:

```sh
export LOCAL_VOICES_RESEARCH_ROOT=/path/to/local-voices-research-inputs
./build
```

The bundle must contain the directories reported by `tools/check_build_inputs.py`. The command runs JVM tests, lint, assembles the combined ARM64 research APK, verifies its signature and 16 KiB zip alignment, computes SHA-256 and writes `dist/LocalVoices-<version>-arm64.apk`, its `.sha256` file and `dist/build-report.json`.

### Online research prerelease (local verification)

The slim online variant keeps model bytes out of the APK and stages a reviewed
`remote-packages.json` into `assets/`. It is intentionally separate from the
normal source check because the manifest must contain real immutable GitHub
Release assets, not the example file:

```sh
GRADLE_USER_HOME="$PWD/scratch/gradle-home" \
  ./android/app/gradlew --offline --no-daemon -p android/app \
  -PresearchRoot="$PWD/.private" \
  -PsiriResearch=true -PmauiResearch=true \
  -PeloquenceResearch=true -PopenEvvResearch=true \
  -PremoteModels=true -PbundledModels=false -PonlineResearch=true \
  -PremoteManifest=/path/to/approved/remote-packages.json \
  :app:assembleDebug
```

Before this command, run
`python3 tools/validate_remote_package_manifest.py <manifest> --catalog docs/voices/catalog.json`.
The manifest must be `READY`, immutable, and have one exact archive and SHA-256
for every supported Siri/Eloquence/OpenEVV profile. The resulting APK is still
an ARM64 research prerelease until it passes physical-device acceptance and is
signed with the approved public key.

The repository entry point runs the same release gates with `--online`:

```sh
REMOTE_MANIFEST=/path/to/approved/remote-packages.json ./build --online
```

Для целевой preview-enabled candidate-приёмки сначала подготовьте полный WAV
manifest `243/243` в основном репозитории и разделите `modelRepository` и
`previewRepository`. Затем используйте строгий gate:

```sh
REMOTE_MANIFEST=/path/to/approved/remote-packages.json \
PREVIEW_REPOSITORY=https://github.com/nbox/Apple-TTS-Voices-for-Android \
./build --online --device-candidate --preview-samples
```

`PREVIEW_REPOSITORY` задаёт отдельный репозиторий WAV preview; значение
передаётся в build и встраивается только как конфигурация источника. Gate
требует настоящий model manifest, полный approved WAV manifest и доступность 29
model assets; production signing не требуется.

The `READY` manifest contains 28 research voice packages plus one
`shared_packages` entry named `maui-common`. That shared archive is downloaded,
verified and installed once before the first Maui or Siri voice (Siri source
frontends use the Maui JNI preparation path); its model/runtime files are not
embedded in the slim APK.

To audit metadata coverage across the complete 243-profile catalog without
downloading model bytes, run:

```sh
python3 tools/audit_delivery_coverage.py \
  --research-manifest scratch/manifest-v3.json \
  --output scratch/delivery-coverage.json
```

The audit expects 215 pinned Apple CDN entries and 28 research Release entries;
it does not replace device acceptance.

The target prerelease enables the WAV preview button only with the reviewed
`docs/voices/sample-links.json`. The current main-repository manifest is
`READY`, covers all 243 catalogue profiles, and uses the immutable revision
`1bff829f99341735547d0e131390cec215c92100`.

The app keeps `modelRepository` (ZIP model release) separate from
`previewRepository` (WAV repository). `previewRepository` is a build-time trust
anchor embedded in the APK; it is displayed in Settings but is not editable by
the user. A fresh prerelease build pins it to the published repository and the
sample downloader follows GitHub CDN redirects before the size, SHA-256 and
RIFF/WAVE checks.

Without `--online`, `./build` retains the historical bundled research mode for
recovery work and must not be used as the slim prerelease command.

If the bundle is missing, the command stops with an explicit error. It never silently falls back to the small baseline APK271 or copies model data into the repository.

`build.ps1` provides the equivalent entry point on Windows. The Gradle Wrapper is under `android/app/gradle/wrapper`; the wrapper distribution is downloaded into the user's Gradle cache, not the repository.

To stage only the reviewable source tree for GitHub, use an empty destination
outside the checkout:

```sh
python3 tools/prepare_public_export.py /path/to/empty/public-export
```

The exporter follows `docs/PUBLIC_EXPORT_ALLOWLIST.txt` and does not copy
models, runtime libraries, APKs, keys, recovery history or raw evidence.

## Adding an exact profile

1. Add one exact profile to the source catalogue with a stable `profile_id`, BCP-47 locale, backend, quality, version/VOP and sample text.
2. Record the official HTTPS archive URL, byte size, SHA-256, expected DAT/HDR files and their SHA-256 values.
3. Add the backend mapping and a focused unit test. Do not copy a different voice as a fallback.
4. Run `python3 tools/validate_catalog.py docs/voices/catalog.json`.
5. Run one standard Android chain: install exact archive → own service → native text → `synthesizeToFile` and playback → persisted selection.
6. Store the WAV and provenance in the private evidence archive. A public preview is added only after the exact file and publication revision are approved.

The app checks TLS, archive size, full SHA-256, safe extraction, DAT/HDR integrity, atomic activation, rollback and selected-voice protection. Keep those checks intact.

## Research inputs and signing

Runtime/native inputs and signing material are supplied out-of-band through a protected local or CI environment. Never commit keystores, passwords, tokens, proprietary runtimes, model archives or raw recovery evidence. Keep `LOCAL_VOICES_RESEARCH_ROOT` outside the checkout or in an ignored private directory.
