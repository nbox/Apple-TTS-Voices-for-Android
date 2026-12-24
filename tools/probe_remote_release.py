#!/usr/bin/env python3
"""Probe that every manifest archive is actually present on GitHub.

This is intentionally a bounded HEAD check: it does not download gigabytes of
voice data and therefore cannot replace the app's full SHA-256 verification.
It catches the common handoff failure where a syntactically valid manifest still
points at a missing or incorrectly named release asset.
"""
from __future__ import annotations

import argparse
import json
import ssl
import sys
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path


def probe(row: dict) -> tuple[str, str | None]:
    label = row.get("package_id") or row.get("profile_id", "unknown")
    request = urllib.request.Request(row["archive_url"], method="HEAD", headers={
        "Accept-Encoding": "identity", "User-Agent": "LocalVoices-release-probe/1.0"
    })
    try:
        context = ssl.create_default_context()
        with urllib.request.urlopen(request, timeout=20, context=context) as response:
            if response.status != 200:
                return label, f"HTTP {response.status}"
            content_length = response.headers.get("Content-Length")
            if content_length is not None and int(content_length) != row["archive_bytes"]:
                return label, f"Content-Length {content_length} != {row['archive_bytes']}"
            return label, None
    except (urllib.error.URLError, OSError, ValueError) as error:
        return label, str(error)


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("manifest", type=Path)
    parser.add_argument("--workers", type=int, default=6)
    args = parser.parse_args()
    if not 1 <= args.workers <= 16:
        parser.error("--workers must be between 1 and 16")
    data = json.loads(args.manifest.read_text(encoding="utf-8"))
    if data.get("status") != "READY":
        raise SystemExit("manifest must be READY")
    rows = list(data.get("packages", [])) + list(data.get("shared_packages", []))
    if len(rows) != 29:
        raise SystemExit(f"expected 29 release assets, found {len(rows)}")
    failures = []
    with ThreadPoolExecutor(max_workers=args.workers) as executor:
        for label, error in executor.map(probe, rows):
            print(f"{label}: {'OK' if error is None else 'FAIL '+error}")
            if error is not None:
                failures.append(label)
    if failures:
        print(f"remote release probe failed for {len(failures)} asset(s)", file=sys.stderr)
        return 2
    print("remote release probe passed: 29 assets reachable")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
