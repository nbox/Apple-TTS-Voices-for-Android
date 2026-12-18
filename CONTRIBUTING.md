# Contributing to Local Voices

Local Voices is a Kotlin + Jetpack Compose Android TTS service with exact profile mappings and backend adapters. Preserve downloader integrity checks and own-service routing.

## Before opening a change

- run `./build --check-only`;
- run focused JVM tests for changed Kotlin code;
- run `python3 tools/validate_catalog.py docs/voices/catalog.json`;
- do not include `.private`, `.recovery`, `experiments`, `scratch`, model archives, APKs or credentials;
- do not replace exact archive/version URLs with a moving “latest” URL;
- do not claim Android support without an exact-profile WAV/playback result.

## Profile changes

Document the exact locale, package/VOP, backend mapping, expected files, test text and why an existing result cannot simply be reused. Duplicate DAT/HDR data should point to the existing profile.

## Pull requests

Describe user-visible behavior, tests, input-bundle assumptions and preview changes. Runtime and voice-data redistribution is handled through a separate approved channel.
