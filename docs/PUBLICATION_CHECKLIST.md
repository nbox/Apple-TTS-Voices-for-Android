# Publication checklist

This checklist is the handoff boundary; it is not release authorization.

## Public export

- [x] Kotlin/Compose app, own `TextToSpeechService`, mappings, downloader and integrity checks are in the source tree.
- [x] Exact confirmed catalogue is generated at `docs/voices/catalog.json` (243 profiles, 67 locales).
- [x] Public catalog and validators contain no model bytes.
- [x] Remote research-package contract, staging and validator are present at `tools/validate_remote_package_manifest.py` and `tools/stage_remote_packages.py`.
- [x] Gradle Wrapper and `./build` / `build.ps1` entry points are present.
- [x] CircleCI template is present for source checks and a protected release gate; full release wiring remains owner-controlled.
- [x] First-import boundary is documented in `docs/PUBLIC_EXPORT_ALLOWLIST.txt`.
- [x] `tools/prepare_public_export.py` creates and validates an empty-destination public export without copying local inputs.
- [ ] Replace the Russian recovery README with the approved public README after review; current root README is the Russian draft.
- [ ] Add the complete approved WAV preview set (243/243) and real screenshots. No fake samples are committed.
- [x] Add the reviewed vector logo source at `docs/branding/apple-tts-voices-for-android.svg` and use its Android vector drawable as the launcher icon.

## Decisions still required

- repository address (`owner/repository`);
- public application ID, initial `versionCode` and stable `versionName`;
- signing strategy and protected CI context;
- exact backend/runtime bundle that may be distributed or provisioned privately;
- real model Release assets for Siri, Eloquence and OpenEVV, validated from the external model manifest `Apple-tts-voices-Android-models/manifest.json`;
- approval for the complete 243/243 preview WAV set and its immutable manifest revision;
- separate model-repository and preview-repository configuration.

## Verification before a release

1. On a clean checkout run `./build --check-only`, then the protected full build with the approved input bundle.
2. Verify tests, lint, package, ABI, signature, 16 KiB zip alignment, SHA-256 and build report.
3. Publish APK only as a Release asset, never as Git history.
4. Test one physical ARM64 device: install, select Local Voices as TTS, preview before download, synthesize after download, restart, and update N→N+1.
5. Confirm preview and update endpoints are public and contain no token.

## Remote research packages

The model repository and Release are now real: `nbox/Apple-tts-voices-Android-models`,
`model-pack-1.0.0`, with 28 research assets plus `maui-common`. The application
receives this model manifest externally; it is not the same repository as the
future WAV preview manifest. The model coverage gate is 243/243. Each entry must enumerate the exact payload files already
recorded in the catalog, plus archive size and SHA-256. The validator rejects
profile substitution, mutable branch URLs, unsafe paths and backend mismatch.

The real model manifest and all 29 release assets have passed validation and
reachability probes. A new APK must still be built against that real manifest;
no physical ARM64 device test has been performed.

The runtime URL guard has a regression test for valid GitHub Release paths and
rejects traversal components. This proves URI parsing only; it does not turn
placeholder release URLs into downloadable assets.

`tools/audit_delivery_coverage.py` currently confirms metadata coverage for all
243 catalog rows: 215 pinned Apple CDN entries and 28 research Release entries.
This is metadata evidence only; the research URLs now point to the real model
release, while native installation and synthesis still require device acceptance.

A local-key release artifact also passes APK v2 signature verification and 16 KiB
zip alignment. It remains a test-key artifact until the owner supplies the
public release keystore and the real GitHub manifest.

The model repository gate is reproducible with
`REMOTE_MANIFEST=/path/to/approved/remote-packages.json ./build --online`.
The target preview-enabled gate additionally requires separate model/preview
repository configuration and a complete approved WAV manifest (243/243).
The preview-enabled candidate completed all **300** unit tests, lint, release
assembly, signature verification and alignment against the real model and preview
manifests. It is not a public release because it uses a test key and physical
ARM64 acceptance is still open.

Latest local technical artifact: `dist/LocalVoices-0.90.0-prerelease-arm64.apk`,
33,946,659 bytes, SHA-256
`cd2cf2e1a4d7f68af27b54907c559b5a47842ae82f86de30c0f096f601e79191`.
It is the preview-enabled technical candidate, not a production release.

The slim build now also delivers the shared Maui runtime (`maui-common`) as a
separate verified remote package before the first Maui or Siri voice; it is not
embedded in the APK.

The target prerelease is preview-enabled and the 243/243 sample manifest is
published. The remaining gate is physical device acceptance. A model-only APK
is only an intermediate transport check, not the target manual candidate.

Manifest generation now reopens every staged ZIP and verifies its complete
`AssetData/Contents/` entry set and payload SHA-256 before emitting release URLs.
The build report also performs an APK-level asset audit: arm64-only native
libraries, remote manifest present, and no model extensions or embedded OpenEVV
library.

The device gate is documented in `docs/DEVICE_ACCEPTANCE.ru.md`. At present
`adb devices -l` is empty and the registered diagnostic Android 37/16-KiB image
is absent, so no physical acceptance claim is made.
