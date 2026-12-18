#!/usr/bin/env python3
"""Validate the online inputs required for the physical-device candidate.

Unlike the public-release gate this intentionally does not require WAV samples
or a production keystore. It does require a real, immutable 29-asset model
manifest; a synthetic READY manifest is not sufficient for device testing.
"""
from __future__ import annotations

import argparse
from pathlib import Path

from validate_release_inputs import validate_remote


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("manifest", type=Path)
    args = parser.parse_args()
    try:
        owner, name, revision = validate_remote(args.manifest)
    except (OSError, ValueError, __import__("json").JSONDecodeError) as error:
        parser.error(str(error))
    print(f"device candidate inputs valid: {owner}/{name}, revision {revision}, 29 assets")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
