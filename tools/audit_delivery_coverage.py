#!/usr/bin/env python3
"""Audit that every catalog profile has an online archive contract.

Official Vocalizer/Maui profiles use the pinned Apple CDN metadata already
stored in catalog.json. Research profiles use the separate GitHub Release
manifest and its exact payload contract. This audit does not download archives
or claim device synthesis; it only closes the metadata-coverage gap.
"""
from __future__ import annotations

import argparse
import json
import re
from pathlib import Path
from urllib.parse import urlparse

SHA256 = re.compile(r"^[0-9a-f]{64}$")
RESEARCH = {"SIRI_RESEARCH", "ELOQUENCE_RESEARCH", "OPENEVV"}


def valid_https(raw: object) -> bool:
    if not isinstance(raw, str):
        return False
    try:
        u = urlparse(raw)
    except ValueError:
        return False
    return u.scheme == "https" and not u.username and not u.password and not u.fragment


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--catalog", type=Path, default=Path("docs/voices/catalog.json"))
    parser.add_argument("--research-manifest", type=Path, required=True)
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()

    catalog = json.loads(args.catalog.read_text(encoding="utf-8"))
    profiles = catalog.get("profiles", [])
    by_id = {row["profile_id"]: row for row in profiles}
    if len(by_id) != len(profiles) or len(profiles) != 243:
        raise SystemExit(f"expected 243 unique catalog profiles, found {len(profiles)}")

    manifest = json.loads(args.research_manifest.read_text(encoding="utf-8"))
    rows = list(manifest.get("packages", []))
    research = {row.get("profile_id"): row for row in rows}
    required_research = {pid for pid, row in by_id.items() if row.get("backend") in RESEARCH}
    if set(research) != required_research:
        raise SystemExit(f"research profile set mismatch: missing={sorted(required_research-set(research))}, extra={sorted(set(research)-required_research)}")

    missing: list[str] = []
    invalid: list[str] = []
    classes = {"official_apple_cdn": 0, "research_release": 0}
    for pid, profile in by_id.items():
        row = research.get(pid)
        if row is not None:
            url, size, digest = row.get("archive_url"), row.get("archive_bytes"), row.get("archive_sha256")
            kind = "research_release"
        else:
            url, size, digest = profile.get("official_archive"), profile.get("archive_size_bytes"), profile.get("archive_sha256")
            kind = "official_apple_cdn"
        if not url or not size or not SHA256.fullmatch(str(digest)) or not valid_https(url):
            (missing if not url or not size else invalid).append(pid)
            continue
        classes[kind] += 1

    if missing or invalid:
        raise SystemExit(f"delivery metadata incomplete: missing={missing}, invalid={invalid}")
    result = {
        "schema_version": 1,
        "catalog_profiles": len(profiles),
        "covered_profiles": sum(classes.values()),
        "classes": classes,
        "research_manifest_status": manifest.get("status"),
        "research_manifest_repository": manifest.get("repository"),
        "research_manifest_revision": manifest.get("revision"),
        "shared_packages": len(manifest.get("shared_packages", [])),
        "device_acceptance": "not_run",
    }
    if args.output:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(json.dumps(result, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(result, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
