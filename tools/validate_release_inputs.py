#!/usr/bin/env python3
"""Fail-closed validation for public prerelease inputs."""
from __future__ import annotations

import argparse
import json
import re
from pathlib import Path
from urllib.parse import urlparse

SHA40 = re.compile(r"^[0-9a-f]{40}$")


def fail(message: str) -> None:
    raise ValueError(message)


def repo(value: str) -> tuple[str, str]:
    parsed = urlparse(value)
    parts = parsed.path.strip("/").split("/")
    if (parsed.scheme != "https" or parsed.hostname != "github.com" or
            parsed.username or parsed.password or parsed.query or
            parsed.fragment or len(parts) != 2):
        fail("repository must be a plain HTTPS GitHub owner/repository URL")
    return parts[0], parts[1].removesuffix(".git")


def validate_remote(path: Path) -> tuple[str, str, str]:
    data = json.loads(path.read_text(encoding="utf-8"))
    if data.get("status") != "READY":
        fail("remote manifest must be READY")
    owner, name = repo(data.get("repository", ""))
    if owner.lower() == "example" or name.lower() in {"local-voices", "example"}:
        fail("remote manifest still uses a placeholder repository")
    revision = data.get("revision", "")
    if not isinstance(revision, str) or not SHA40.fullmatch(revision):
        fail("remote manifest revision must be a 40-character commit SHA")
    if len(set(revision)) == 1:
        fail("remote manifest revision is synthetic, not a real commit SHA")
    rows = list(data.get("packages", [])) + list(data.get("shared_packages", []))
    if len(rows) != 29:
        fail(f"remote manifest must contain 29 release assets, found {len(rows)}")
    prefix = f"https://github.com/{owner}/{name}/releases/download/"
    for row in rows:
        url = row.get("archive_url", "")
        if not isinstance(url, str) or not url.startswith(prefix) or "/releases/download//" in url:
            fail("remote asset URL does not match the manifest repository")
    return owner, name, revision


def validate_samples(path: Path, owner: str, name: str, remote_revision: str, preview_repository: str | None = None) -> int:
    data = json.loads(path.read_text(encoding="utf-8"))
    if data.get("status") != "READY":
        fail("preview manifest must be READY for a public prerelease")
    expected_repo = f"https://github.com/{owner}/{name}" if not preview_repository else preview_repository.rstrip("/")
    preview_owner, preview_name = repo(expected_repo)
    if data.get("repository") != f"https://github.com/{preview_owner}/{preview_name}":
        fail("preview manifest repository does not match preview repository")
    revision = data.get("revision", "")
    if not isinstance(revision, str) or not SHA40.fullmatch(revision) or len(set(revision)) == 1:
        fail("preview manifest revision must be a real commit SHA")
    # Separate repositories may legitimately have different commits; when a
    # single repository is used, keep the old fail-closed revision equality.
    if preview_repository is None and revision != remote_revision:
        fail("preview manifest revision must equal remote package manifest revision when both use one repository")
    samples = data.get("samples")
    if not isinstance(samples, list) or not samples:
        fail("preview manifest must contain at least one approved sample")
    if any(sample.get("publication_status") != "APPROVED" for sample in samples):
        fail("every preview sample must be APPROVED")
    return len(samples)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("remote_manifest", type=Path)
    parser.add_argument("--samples", type=Path, required=True)
    parser.add_argument("--preview-repository", help="separate HTTPS GitHub repository containing WAV preview")
    args = parser.parse_args()
    try:
        owner, name, revision = validate_remote(args.remote_manifest)
        count = validate_samples(args.samples, owner, name, revision, args.preview_repository)
    except (OSError, ValueError, json.JSONDecodeError) as error:
        parser.error(str(error))
    print(f"public release inputs valid: {owner}/{name}, {count} approved preview sample(s)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
