# ARM64 device acceptance — current evidence

> **Актуализация 2026-12-18:** APK-кандидат теперь может собираться с реальным manifest `model-pack-1.0.0`; synthetic manifest больше не является блокером. Physical ARM64 acceptance по-прежнему не выполнена.


## Completed offline gates

- online release gate: 299 unit tests, lint and release assembly passed;
- APK v2 signature and 16-KiB alignment passed;
- APK contains only `arm64-v8a`, 243 catalogue profiles and 28 remote research
  package entries;
- no model assets or embedded OpenEVV bridge;
- 28 staged research ZIPs and the separate `maui-common` ZIP match the exact
  catalogue/runtime payload hashes.
- build-report APK audit confirms arm64-only native libraries, remote manifest
  presence and no model extensions. Current APK SHA-256 is recorded in
  `dist/build-report.json`; its manifest is still synthetic and therefore not
  a device candidate.

## Not yet accepted

Physical-device acceptance is still open. No Android device is currently visible
to ADB (`adb devices -l` returned an empty list).

The registered private diagnostic AVD also cannot currently be resumed: its
registration points to the Android 37 / Google APIs / 16-KiB ARM64 system-image
directory, but that exact installed image directory is absent. The fail-closed
launcher preserved the state and did not start a VM or modify the registration.

To close this stage, either connect an ARM64 Android phone with USB debugging or
restore the exact registered Android 37 / 16-KiB image. Then record, for at least
one profile per backend and quality class: install, download, resume, SHA check,
native synthesis, playback, cold restart, delete, reinstall and RU+EN fallback.
