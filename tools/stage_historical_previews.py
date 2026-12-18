#!/usr/bin/env python3
"""Stage exact historical Android WAVs for owner review.

This copies only the first exact WAV recorded for each catalogue profile. The
output is deliberately not a publication manifest: the owner must review the
audio, choose the repository/revision, and run ``validate_sample_manifest.py``
before committing or uploading anything.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import shutil
import wave
from pathlib import Path


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--catalog", type=Path, default=Path("docs/voices/catalog.json"))
    parser.add_argument("--inventory", type=Path, required=True)
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--include-review-required", action="store_true",
                        help="stage exact candidates even when historical provenance is incomplete; never marks them APPROVED")
    args = parser.parse_args()
    catalog = {row["profile_id"]: row for row in json.loads(args.catalog.read_text())["profiles"]}
    inventory = json.loads(args.inventory.read_text())
    root = args.output.resolve()
    root.mkdir(parents=True, exist_ok=True)
    entries = []
    for item in inventory.get("entries", []):
        profile = catalog.get(item.get("profile_id"))
        source = Path(item.get("wav", ""))
        if profile is None or not source.is_file():
            continue
        destination = root / "docs/voices" / f"{profile['profile_id']}.wav"
        destination.parent.mkdir(parents=True, exist_ok=True)
        if destination.exists():
            raise SystemExit(f"refusing to overwrite staged sample: {destination}")
        with wave.open(str(source), "rb") as audio:
            if audio.getnchannels() < 1 or audio.getsampwidth() != 2 or audio.getframerate() <= 0:
                raise SystemExit(f"unsupported WAV format: {source}")
        shutil.copy2(source, destination)
        entries.append({
            "profile_id": profile["profile_id"],
            "locale": profile["locale"],
            "quality": profile["quality"],
            "data_version": profile["version"],
            "path": str(destination.relative_to(root)),
            "size_bytes": destination.stat().st_size,
            "sha256": sha256(destination),
            "source_summary": item["summary"],
            "source_wav": item["wav"],
            "publication_status": "REVIEW_REQUIRED",
        })
    report = {
        "status": "REVIEW_REQUIRED",
        "entries": sorted(entries, key=lambda row: row["profile_id"]),
        "staged_profiles": len(entries),
        "missing_profiles": sorted(set(catalog) - {row["profile_id"] for row in entries}),
        "publication_approval": False,
        "note": "Do not publish until owner reviews each WAV and supplies repository, revision, method, device and APPROVED status.",
    }
    (root / "preview-staging-report.json").write_text(json.dumps(report, indent=2) + "\n")
    print(f"staged {len(entries)} historical WAV(s); review report: {root / 'preview-staging-report.json'}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
