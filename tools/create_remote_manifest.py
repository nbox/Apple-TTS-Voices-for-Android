#!/usr/bin/env python3
"""Create a READY remote-package manifest from staged immutable archives.

The command only emits metadata. It never uploads archives or invents hashes;
the archive bytes and payload hashes must already be present in the staging
report produced by ``stage_remote_packages.py``. The resulting manifest still
must be reviewed and validated before being supplied to Gradle.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import zipfile
from pathlib import Path
from urllib.parse import urlparse

HEX40 = re.compile(r"^[0-9a-f]{40}$")
TAG = re.compile(r"^[A-Za-z0-9][A-Za-z0-9._-]{0,100}$")


def verify_archive(archive: Path, payload: list[dict], label: str) -> None:
    """Verify the staged ZIP, not only the report metadata.

    A manifest is publishable only when every central-directory entry is the
    expected Apple-style payload and every extracted byte matches the catalog
    pin.  This prevents a stale or hand-edited staging report from producing a
    seemingly valid release manifest.
    """
    expected = {item["file"]: item for item in payload}
    try:
        with zipfile.ZipFile(archive) as z:
            names = z.namelist()
            expected_names = {f"AssetData/Contents/{name}" for name in expected}
            if set(names) != expected_names or len(names) != len(expected_names):
                raise SystemExit(f"staged ZIP payload names changed: {label}")
            for name, item in expected.items():
                entry = z.getinfo(f"AssetData/Contents/{name}")
                if entry.is_dir() or entry.file_size != item["bytes"]:
                    raise SystemExit(f"staged ZIP payload size changed: {label}/{name}")
                hasher = hashlib.sha256()
                with z.open(entry) as stream:
                    for chunk in iter(lambda: stream.read(1024 * 1024), b""):
                        hasher.update(chunk)
                if hasher.hexdigest() != item["sha256"]:
                    raise SystemExit(f"staged ZIP payload SHA-256 changed: {label}/{name}")
    except zipfile.BadZipFile as error:
        raise SystemExit(f"staged archive is not a valid ZIP: {label}") from error


def repo(value: str) -> tuple[str, str]:
    parsed = urlparse(value)
    parts = parsed.path.strip("/").split("/")
    if parsed.scheme != "https" or parsed.hostname != "github.com" or len(parts) != 2:
        raise ValueError("repository must be https://github.com/owner/repository")
    if parsed.query or parsed.fragment or parsed.username or parsed.password:
        raise ValueError("repository must not contain credentials, query or fragment")
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9-]{0,38}", parts[0]):
        raise ValueError("invalid GitHub owner")
    if not re.fullmatch(r"[A-Za-z0-9._-]{1,100}", parts[1]):
        raise ValueError("invalid GitHub repository name")
    return parts[0], parts[1]


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("staging_report", type=Path)
    parser.add_argument("--repository", required=True)
    parser.add_argument("--revision", required=True, help="immutable 40-character commit SHA")
    parser.add_argument("--release-tag", required=True)
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    owner, name = repo(args.repository)
    if not HEX40.fullmatch(args.revision):
        raise SystemExit("revision must be a lowercase 40-character commit SHA")
    if not TAG.fullmatch(args.release_tag):
        raise SystemExit("invalid release tag")
    report = json.loads(args.staging_report.read_text())
    rows = report.get("packages")
    if not isinstance(rows, list) or not rows:
        raise SystemExit("staging report has no packages")
    packages = []
    shared_packages = []
    for row in report.get("shared_packages", []):
        archive = Path(row["archive"])
        if not archive.is_absolute():
            candidates = (Path.cwd() / archive, args.staging_report.parent / archive)
            archive = next((candidate for candidate in candidates if candidate.is_file()), candidates[0])
        if not archive.is_file() or archive.stat().st_size != row.get("archive_bytes"):
            raise SystemExit(f"staged shared archive is missing or changed: {archive}")
        digest = row.get("archive_sha256")
        hasher = hashlib.sha256()
        with archive.open("rb") as stream:
            for chunk in iter(lambda: stream.read(1024 * 1024), b""): hasher.update(chunk)
        if hasher.hexdigest() != digest: raise SystemExit(f"staged shared archive SHA-256 changed: {archive}")
        verify_archive(archive, row["payload"], row["package_id"])
        shared_packages.append({
            "package_id": row["package_id"], "version": row["version"],
            "archive_url": f"https://github.com/{owner}/{name}/releases/download/{args.release_tag}/{archive.name}",
            "archive_bytes": archive.stat().st_size, "archive_sha256": digest, "payload": row["payload"],
        })
    for row in rows:
        archive = Path(row["archive"])
        if not archive.is_absolute():
            candidates = (Path.cwd() / archive, args.staging_report.parent / archive)
            archive = next((candidate for candidate in candidates if candidate.is_file()), candidates[0])
        if not archive.is_file():
            raise SystemExit(f"staged archive is missing: {archive}")
        actual_bytes = archive.stat().st_size
        if actual_bytes != row.get("archive_bytes"):
            raise SystemExit(f"staged archive size changed: {archive}")
        digest = row.get("archive_sha256")
        if not isinstance(digest, str) or not re.fullmatch(r"[0-9a-f]{64}", digest):
            raise SystemExit(f"missing archive SHA-256: {archive}")
        hasher = hashlib.sha256()
        with archive.open("rb") as stream:
            for chunk in iter(lambda: stream.read(1024 * 1024), b""):
                hasher.update(chunk)
        if hasher.hexdigest() != digest:
            raise SystemExit(f"staged archive SHA-256 changed: {archive}")
        verify_archive(archive, row["payload"], row["profile_id"])
        packages.append({
            "profile_id": row["profile_id"],
            "backend": row["backend"],
            "version": row["version"],
            "archive_url": f"https://github.com/{owner}/{name}/releases/download/{args.release_tag}/{archive.name}",
            "archive_bytes": actual_bytes,
            "archive_sha256": digest,
            "payload": row["payload"],
        })
    output = {
        "schema_version": 1,
        "status": "READY",
        "repository": f"https://github.com/{owner}/{name}",
        "revision": args.revision,
        "packages": sorted(packages, key=lambda item: item["profile_id"]),
        "shared_packages": shared_packages,
    }
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(output, indent=2) + "\n")
    print(f"created {len(packages)} package entries: {args.output}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
