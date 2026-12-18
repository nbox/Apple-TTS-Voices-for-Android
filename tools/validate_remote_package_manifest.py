#!/usr/bin/env python3
"""Validate the remote package contract used by the slim Android build.

The manifest deliberately contains metadata only. Model bytes stay in release
assets. Research backends use the same atomic installer as DAT/HDR packages,
but their payload may be a backend-specific ZIP or a native-library bundle.
"""
from __future__ import annotations

import argparse
import json
import re
from pathlib import Path
from urllib.parse import urlparse

HEX64 = re.compile(r"^[0-9a-f]{64}$")
HEX40 = re.compile(r"^[0-9a-f]{40}$")
ID = re.compile(r"^[A-Za-z0-9._-]{1,160}$")
SAFE_FILE = re.compile(r"^[A-Za-z0-9_.+/-]{1,512}$")
MAUI_COMMON = {
    "clm.dat": (5857444, "7f8ee92cd518caca453b3cf6bd0f7d30f77056842f821925558f39cbc479f798"),
    "clmnn.dat": (521214, "708a4985544e9c8cce80dea0a3635289e2191cb30f5a97da52c7ce08eb48c99d"),
    "msp.dat": (213872, "dce2428a49595d8ca2cb9d90d1414077169c9cc64908ca27b81077bed371b967"),
    "sysdct.dat": (188392, "b95b1299ac62db71cf22ef7d1589463140c54346ef545da0e40c02f034ffa689"),
}


def repository(value: str) -> tuple[str, str] | None:
    try:
        parsed = urlparse(value)
    except ValueError:
        return None
    parts = parsed.path.strip("/").split("/")
    if (parsed.scheme != "https" or parsed.hostname != "github.com" or
            parsed.username or parsed.password or parsed.port not in (None, 443) or
            parsed.query or parsed.fragment or len(parts) != 2):
        return None
    owner, name = parts[0], parts[1].removesuffix(".git")
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9-]{0,38}", owner):
        return None
    if not re.fullmatch(r"[A-Za-z0-9._-]{1,100}", name):
        return None
    return owner, name


def release_url(value: str, repo: tuple[str, str]) -> bool:
    try:
        parsed = urlparse(value)
    except ValueError:
        return False
    prefix = f"/{repo[0]}/{repo[1]}/releases/download/"
    return (parsed.scheme == "https" and parsed.hostname == "github.com" and
            parsed.username is None and parsed.password is None and
            parsed.port in (None, 443) and not parsed.query and
            not parsed.fragment and parsed.path.startswith(prefix) and
            len(parsed.path) > len(prefix) and
            all(part not in {"", ".", ".."} for part in parsed.path.strip("/").split("/")))


def fail(message: str) -> None:
    raise ValueError(message)


def validate(path: Path, catalog: Path) -> int:
    data = json.loads(path.read_text())
    if data.get("schema_version") != 1:
        fail("schema_version must be 1")
    if data.get("status") == "NOT_CONFIGURED":
        if data.get("packages") != []:
            fail("NOT_CONFIGURED manifest must contain no packages")
        if data.get("shared_packages", []) != []:
            fail("NOT_CONFIGURED manifest must contain no shared packages")
        print("remote package manifest is not configured")
        return 0
    if data.get("status") != "READY":
        fail("status must be READY or NOT_CONFIGURED")
    repo = repository(data.get("repository", ""))
    if repo is None:
        fail("repository must be an HTTPS github.com owner/repository URL")
    if not HEX40.fullmatch(data.get("revision", "")):
        fail("revision must be an immutable 40-character commit SHA")
    catalog_rows = json.loads(catalog.read_text()).get("profiles", [])
    catalog_by_id = {row["profile_id"]: row for row in catalog_rows}
    packages = data.get("packages")
    if not isinstance(packages, list) or not packages:
        fail("READY manifest must contain packages")
    required_ids = {
        row["profile_id"] for row in catalog_rows
        if row.get("backend") in {"SIRI_RESEARCH", "ELOQUENCE_RESEARCH", "OPENEVV"}
    }
    if len(packages) != len(required_ids):
        fail(f"READY manifest must contain exactly {len(required_ids)} research packages")
    seen: set[str] = set()
    for row in packages:
        profile_id = row.get("profile_id", "")
        if profile_id in seen:
            fail(f"duplicate profile_id: {profile_id}")
        seen.add(profile_id)
        profile = catalog_by_id.get(profile_id)
        if profile is None:
            fail(f"profile is absent from catalog: {profile_id}")
        if profile.get("backend") not in {"SIRI_RESEARCH", "ELOQUENCE_RESEARCH", "OPENEVV"}:
            fail(f"remote research manifest cannot replace official archive: {profile_id}")
        if row.get("backend") != profile.get("backend"):
            fail(f"backend mismatch: {profile_id}")
        if not ID.fullmatch(row.get("version", "")):
            fail(f"invalid package version: {profile_id}")
        if row["version"] != profile.get("version"):
            fail(f"package version does not match catalog: {profile_id}")
        if not release_url(row.get("archive_url", ""), repo):
            fail(f"archive_url must be a GitHub Release asset URL: {profile_id}")
        if not isinstance(row.get("archive_bytes"), int) or not 1 <= row["archive_bytes"] <= 2**63 - 1:
            fail(f"invalid archive_bytes: {profile_id}")
        if not HEX64.fullmatch(row.get("archive_sha256", "")):
            fail(f"invalid archive_sha256: {profile_id}")
        payload = row.get("payload")
        expected = {item["file"]: item for item in profile.get("expected_files", [])}
        if not isinstance(payload, list) or not payload:
            fail(f"payload is empty: {profile_id}")
        payload_names: set[str] = set()
        for item in payload:
            name = item.get("file", "")
            if not SAFE_FILE.fullmatch(name) or name.startswith("/") or ".." in name.split("/"):
                fail(f"unsafe payload name: {profile_id}/{name}")
            if name in payload_names:
                fail(f"duplicate payload name: {profile_id}/{name}")
            payload_names.add(name)
            if not isinstance(item.get("bytes"), int) or item["bytes"] <= 0:
                fail(f"invalid payload bytes: {profile_id}/{name}")
            if not HEX64.fullmatch(item.get("sha256", "")):
                fail(f"invalid payload sha256: {profile_id}/{name}")
        if profile.get("backend") in {"SIRI_RESEARCH", "ELOQUENCE_RESEARCH", "OPENEVV"}:
            # The package must describe the exact files expected by the app.
            if set(expected) and payload_names != set(expected):
                fail(f"payload does not match catalog files: {profile_id}")
    if seen != required_ids:
        missing = sorted(required_ids - seen)
        extra = sorted(seen - required_ids)
        fail(f"research package set mismatch; missing={missing}, extra={extra}")
    shared = data.get("shared_packages")
    if not isinstance(shared, list) or len(shared) != 1:
        fail("READY manifest must contain exactly one Maui common package")
    common = shared[0]
    if common.get("package_id") != "maui-common":
        fail("shared package_id must be maui-common")
    if not ID.fullmatch(common.get("version", "")):
        fail("invalid Maui common package version")
    if not release_url(common.get("archive_url", ""), repo):
        fail("Maui common archive_url must be a GitHub Release asset URL")
    if not isinstance(common.get("archive_bytes"), int) or not 1 <= common["archive_bytes"] <= 512 * 1024 * 1024:
        fail("invalid Maui common archive_bytes")
    if not HEX64.fullmatch(common.get("archive_sha256", "")):
        fail("invalid Maui common archive_sha256")
    payload = common.get("payload")
    if not isinstance(payload, list) or len(payload) != len(MAUI_COMMON):
        fail("Maui common payload must contain exactly four files")
    seen_common: set[str] = set()
    for item in payload:
        name = item.get("file", "")
        if name in seen_common or name not in MAUI_COMMON:
            fail(f"invalid Maui common payload name: {name}")
        seen_common.add(name)
        expected_bytes, expected_sha = MAUI_COMMON[name]
        if item.get("bytes") != expected_bytes or item.get("sha256") != expected_sha:
            fail(f"Maui common payload hash/size mismatch: {name}")
    if seen_common != set(MAUI_COMMON):
        fail("Maui common payload set mismatch")
    print(f"validated {len(packages)} remote package(s), revision {data['revision']}")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("manifest", type=Path)
    parser.add_argument("--catalog", type=Path, default=Path("docs/voices/catalog.json"))
    args = parser.parse_args()
    try:
        return validate(args.manifest, args.catalog)
    except (OSError, ValueError, json.JSONDecodeError) as error:
        print(f"remote package manifest invalid: {error}")
        return 2


if __name__ == "__main__":
    raise SystemExit(main())
