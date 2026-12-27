#!/usr/bin/env python3
"""Create a clean allowlisted source export for review, never a Git commit.

The export intentionally contains source and public metadata only. Runtime
inputs, model archives, APKs, keys and local evidence are not
copied. The destination must be outside the working checkout.
"""
from __future__ import annotations
import argparse, shutil
from pathlib import Path

FILES = tuple(f"docs/readme/README.{code}.md" for code in (
    "ru", "zh", "es", "fr", "it", "de", "pt", "ko", "ja",
    "ar", "bg", "bho", "bn", "ca", "cs", "da", "el", "eu", "fa", "fi", "gl", "gu", "he",
    "hi", "hr", "hu", "id", "kn", "mr", "ms", "nb", "nl", "or", "pa", "pl", "ro", "sk",
    "sl", "sv", "ta", "te", "th", "tr", "uk", "vi", "wuu"
)) + (
    "README.md", ".gitignore", "LICENSE", "CONTRIBUTING.md", "build", "build.ps1",
    ".circleci/config.yml", ".github/workflows/ci.yml", ".github/workflows/release.yml",
    "docs/DEVELOPMENT.md", "docs/PUBLICATION_CHECKLIST.md", "docs/TEXT_INPUT_ROBUSTNESS_PLAN.ru.md",
    "docs/DEVICE_ACCEPTANCE.ru.md", "docs/DEVICE_ACCEPTANCE_RUNBOOK.ru.md", "docs/GITHUB_RELEASE_HANDOFF.md", "docs/ADDING_TTS_MODEL.ru.md", "docs/WAV_PREVIEW_RELEASE_PLAN.ru.md",
    "docs/PUBLIC_EXPORT_ALLOWLIST.txt", "docs/voices/catalog.json",
    "docs/voices/index.md", "docs/voices/languages.md", "docs/voices/sample-links.json", "docs/voices/sample-links.schema.json",
    "docs/voices/sample-links.example.json", "docs/voices/remote-packages.example.json",
    "docs/branding/apple-tts-voices-for-android.png",
    "android/app/build.gradle.kts", "android/app/settings.gradle.kts",
    "android/app/gradle.properties", "android/app/gradlew", "android/app/gradlew.bat",
    "android/app/gradle/wrapper/gradle-wrapper.jar",
    "android/app/gradle/wrapper/gradle-wrapper.properties",
    "android/app/app/build.gradle.kts",
)
DIRS = ("android/app/app/src", "docs/screenshots")
TOOLS = (
    "tools/check_build_inputs.py", "tools/check_public_tree.py",
    "tools/create_build_report.py", "tools/validate_catalog.py",
    "tools/validate_sample_manifest.py", "tools/prepare_public_export.py",
    "tools/validate_remote_package_manifest.py", "tools/stage_remote_packages.py",
    "tools/create_remote_manifest.py",
    "tools/probe_remote_release.py", "tools/validate_release_inputs.py", "tools/validate_device_candidate.py",
    "tools/audit_delivery_coverage.py",
)

def copy_file(root: Path, dest: Path, rel: str) -> None:
    source = root / rel
    if not source.is_file() or source.is_symlink():
        raise SystemExit(f"missing or unsafe allowlisted file: {rel}")
    target = dest / rel
    target.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(source, target)

def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("destination", type=Path)
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[1])
    args = parser.parse_args()
    root = args.root.resolve(); dest = args.destination.expanduser().resolve()
    if dest == root or root in dest.parents:
        raise SystemExit("destination must be outside the working checkout")
    if dest.exists() and any(dest.iterdir()):
        raise SystemExit("destination must be empty or absent")
    dest.mkdir(parents=True, exist_ok=True)
    for rel in FILES + TOOLS:
        copy_file(root, dest, rel)
    for rel in DIRS:
        source = root / rel; target = dest / rel
        if not source.is_dir() or source.is_symlink():
            raise SystemExit(f"missing or unsafe allowlisted directory: {rel}")
        shutil.copytree(source, target, ignore=shutil.ignore_patterns(".DS_Store", "build", ".gradle", ".kotlin"))
    print(f"prepared clean public export: {dest}")
    print("No runtime inputs, models, APKs, keys or local evidence were copied.")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
