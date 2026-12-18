#!/usr/bin/env python3
"""Inventory existing exact Android WAV evidence without copying audio.

The output contains only profile IDs and provenance paths. It is a planning
artifact for assembling an approved GitHub preview set; it never creates a
public sample manifest or treats historical evidence as publication approval.
"""
from __future__ import annotations

import argparse
import json
import os
from pathlib import Path


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--catalog", type=Path, default=Path("docs/voices/catalog.json"))
    parser.add_argument("--experiments", type=Path, default=Path("experiments"))
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    profiles = {row["profile_id"] for row in json.loads(args.catalog.read_text())["profiles"]}
    found: dict[str, dict[str, str]] = {}
    for summary_path in sorted(args.experiments.glob("**/summary.json")):
        try:
            summary = json.loads(summary_path.read_text())
        except (OSError, ValueError):
            continue
        profile = summary.get("short_profile")
        wavs = summary.get("wav_files") or []
        if not isinstance(profile, str) or profile not in profiles or not wavs:
            continue
        wav = wavs[0].get("path") if isinstance(wavs[0], dict) else None
        if not isinstance(wav, str) or not os.path.isfile(wav) or profile in found:
            continue
        found[profile] = {"summary": str(summary_path), "wav": wav}
    output = {
        "status": "INVENTORY_ONLY",
        "catalog_profiles": len(profiles),
        "historical_wav_profiles": len(found),
        "missing_profiles": sorted(profiles - set(found)),
        "entries": [{"profile_id": profile, **found[profile]} for profile in sorted(found)],
        "publication_approval": False,
        "note": "Historical WAVs require owner approval, public-copy staging and manifest validation before publication.",
    }
    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(output, indent=2) + "\n")
    print(f"inventoried {len(found)} of {len(profiles)} catalogue profiles")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
