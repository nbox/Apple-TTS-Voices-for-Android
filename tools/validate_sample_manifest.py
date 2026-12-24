#!/usr/bin/env python3
"""Validate the GitHub preview-sample manifest used by Local Voices.

This is intentionally a small release check, not a catalogue generator.  It
validates exact URLs, hashes, sizes and WAV headers before a manifest is
published.  A real manifest is optional until a GitHub repository exists.
"""

from __future__ import annotations

import argparse
import hashlib
import json
import re
import subprocess
from pathlib import Path
from urllib.parse import urlparse


MAX_AUDIO_BYTES = 8 * 1024 * 1024
SHA256 = re.compile(r"^[0-9a-f]{64}$")
REVISION = re.compile(r"^[0-9a-f]{40}$")
SAFE_PATH = re.compile(r"^[A-Za-z0-9._/-]+$")


def fail(message: str) -> None:
    raise ValueError(message)


def repository_url(value: str) -> tuple[str, str]:
    parsed = urlparse(value.strip())
    parts = parsed.path.strip("/").split("/")
    if (
        parsed.scheme != "https"
        or parsed.netloc.lower() != "github.com"
        or len(parts) != 2
        or not parts[0]
        or not parts[1]
        or parsed.query
        or parsed.fragment
    ):
        fail(f"invalid GitHub repository: {value}")
    return parts[0], parts[1].removesuffix(".git")


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def validate_revision_available(root: Path, revision: str) -> None:
    # A pinned raw URL must reference a commit that still exists in the checkout.
    # CI fetches the complete history so history cleanup cannot silently leave
    # a manifest pointing at an unreachable commit.
    if not (root / ".git").exists():
        return
    result = subprocess.run(
        ["git", "-C", str(root), "cat-file", "-e", f"{revision}^{{commit}}"],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
        check=False,
    )
    if result.returncode:
        fail(f"preview revision is not available in the Git checkout: {revision}")


def validate_wav(path: Path, expected_bytes: int) -> None:
    if not path.is_file():
        fail(f"sample file does not exist: {path}")
    if path.stat().st_size != expected_bytes:
        fail(f"size mismatch for {path}: {path.stat().st_size} != {expected_bytes}")
    with path.open("rb") as source:
        header = source.read(12)
    if len(header) != 12 or header[:4] != b"RIFF" or header[8:12] != b"WAVE":
        fail(f"not a RIFF/WAVE file: {path}")


def validate(manifest_path: Path, root: Path, repository: str | None, allow_not_configured: bool = False) -> int:
    data = json.loads(manifest_path.read_text(encoding="utf-8"))
    if data.get("schema_version") != 1:
        fail("schema_version must be 1")
    status = data.get("status")
    if status == "NOT_CONFIGURED" and allow_not_configured:
        if data.get("samples") != []:
            fail("NOT_CONFIGURED manifest must have an empty samples array")
        return 0
    if status != "READY":
        fail("manifest status must be READY for publication")
    manifest_repo = data.get("repository")
    if not isinstance(manifest_repo, str):
        fail("repository is required")
    owner, name = repository_url(manifest_repo)
    if repository and repository_url(repository) != (owner, name):
        fail("manifest repository does not match --repository")
    revision = data.get("revision")
    if not isinstance(revision, str) or not REVISION.fullmatch(revision):
        fail("revision must be a 40-character commit SHA")
    validate_revision_available(root, revision)
    samples = data.get("samples")
    if not isinstance(samples, list) or not samples or len(samples) > 256:
        fail("samples must contain 1..256 entries")
    seen: set[str] = set()
    for index, sample in enumerate(samples):
        if not isinstance(sample, dict):
            fail(f"sample {index} is not an object")
        required = {
            "profile_id", "locale", "quality", "data_version", "path", "url",
            "sha256", "size_bytes", "publication_status", "method", "backend",
            "apk_version", "device",
        }
        missing = sorted(required - sample.keys())
        if missing:
            fail(f"sample {index} missing: {', '.join(missing)}")
        profile_id = sample["profile_id"]
        path = sample["path"]
        if not isinstance(profile_id, str) or not profile_id or profile_id in seen:
            fail(f"duplicate or empty profile_id at sample {index}")
        seen.add(profile_id)
        if not isinstance(path, str) or not path.startswith("docs/voices/") or not path.endswith(".wav"):
            fail(f"sample {index} path must be under docs/voices and end in .wav")
        if not SAFE_PATH.fullmatch(path) or any(part in {"", ".", ".."} for part in path.split("/")):
            fail(f"unsafe sample path at sample {index}: {path}")
        size_bytes = sample["size_bytes"]
        if not isinstance(size_bytes, int) or not 44 <= size_bytes <= MAX_AUDIO_BYTES:
            fail(f"invalid size_bytes at sample {index}")
        if sample["publication_status"] != "APPROVED":
            fail(f"sample {index} is not APPROVED")
        if sample["method"] != "ANDROID_SYSTEM_TTS_SYNTHESIZE_TO_FILE":
            fail(f"sample {index} has unsupported method")
        digest = sample["sha256"]
        if not isinstance(digest, str) or not SHA256.fullmatch(digest):
            fail(f"invalid sha256 at sample {index}")
        expected_url = f"https://raw.githubusercontent.com/{owner}/{name}/{revision}/{path}"
        if sample["url"] != expected_url:
            fail(f"sample {index} URL does not match repository, revision and path")
        local = root / path
        validate_wav(local, size_bytes)
        if sha256(local) != digest:
            fail(f"SHA-256 mismatch for {local}")
    if status == "READY":
        catalog_path = root / "docs/voices/catalog.json"
        if catalog_path.is_file():
            catalog = json.loads(catalog_path.read_text(encoding="utf-8"))
            expected = {row.get("profile_id") for row in catalog.get("profiles", [])}
            if seen != expected:
                missing = sorted(expected - seen)
                extra = sorted(seen - expected)
                fail(f"READY preview manifest must cover exact catalog: missing={missing[:5]} extra={extra[:5]}")
    return len(samples)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("manifest", type=Path)
    parser.add_argument("--root", type=Path, default=Path.cwd())
    parser.add_argument("--repository", help="expected https://github.com/owner/repository")
    parser.add_argument("--allow-not-configured", action="store_true", help="accept the empty pre-repository template")
    args = parser.parse_args()
    try:
        count = validate(args.manifest, args.root.resolve(), args.repository, args.allow_not_configured)
    except (OSError, ValueError, json.JSONDecodeError) as error:
        parser.error(str(error))
    print(f"validated {count} preview sample(s)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
