#!/usr/bin/env python3
"""Stage exact research-backend packages from the private recovery bundle.

This tool never publishes or edits the release manifest. It creates local ZIPs
with direct payload names, which is the format consumed by the future remote
installer and by the remote-package manifest contract.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import zipfile
from pathlib import Path


def digest(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as stream:
        while chunk := stream.read(1024 * 1024):
            h.update(chunk)
    return h.hexdigest()


def candidates(root: Path, row: dict, name: str) -> list[Path]:
    found: list[Path] = []
    for directory, _, files in os.walk(root):
        if name not in files:
            continue
        path = Path(directory) / name
        if path.stat().st_size == row["bytes"] and digest(path) == row["sha256"]:
            found.append(path)
    return found


def roots(project: Path, backend: str) -> list[Path]:
    if backend == "SIRI_RESEARCH":
        return [project / ".private/backend-candidates/siri-simone-1276/android-assets"]
    if backend == "ELOQUENCE_RESEARCH":
        return [project / ".private/eloquence-runtime/jniLibs/arm64-v8a"]
    if backend == "OPENEVV":
        return [project / ".private/backend-candidates/openevv/android-jni/arm64-v8a"]
    return []

def shared_root(project: Path) -> Path:
    return project / ".private/maui-runtime/assets/maui-common"


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", type=Path, default=Path("."))
    parser.add_argument("--catalog", type=Path, default=Path("docs/voices/catalog.json"))
    parser.add_argument("--output", type=Path, default=Path("scratch/remote-package-staging"))
    parser.add_argument("--dry-run", action="store_true")
    args = parser.parse_args()
    project = args.project.resolve()
    catalog = json.loads(args.catalog.read_text())
    profiles = [row for row in catalog["profiles"]
                if row["backend"] in {"SIRI_RESEARCH", "ELOQUENCE_RESEARCH", "OPENEVV"}]
    args.output.mkdir(parents=True, exist_ok=True)
    report = {"schema_version": 1, "dry_run": args.dry_run, "packages": [], "shared_packages": []}
    common = [
        {"file": "clm.dat", "bytes": 5857444, "sha256": "7f8ee92cd518caca453b3cf6bd0f7d30f77056842f821925558f39cbc479f798"},
        {"file": "clmnn.dat", "bytes": 521214, "sha256": "708a4985544e9c8cce80dea0a3635289e2191cb30f5a97da52c7ce08eb48c99d"},
        {"file": "msp.dat", "bytes": 213872, "sha256": "dce2428a49595d8ca2cb9d90d1414077169c9cc64908ca27b81077bed371b967"},
        {"file": "sysdct.dat", "bytes": 188392, "sha256": "b95b1299ac62db71cf22ef7d1589463140c54346ef545da0e40c02f034ffa689"},
    ]
    common_sources = {}
    for item in common:
        source = shared_root(project) / item["file"]
        if not source.is_file() or source.stat().st_size != item["bytes"] or digest(source) != item["sha256"]:
            raise SystemExit(f"missing exact Maui common payload: {item['file']}")
        common_sources[item["file"]] = source
    common_archive = args.output / "maui-common-v1.zip"
    if not args.dry_run:
        with zipfile.ZipFile(common_archive, "w", compression=zipfile.ZIP_STORED, strict_timestamps=True) as archive:
            for name, source in sorted(common_sources.items()):
                info = zipfile.ZipInfo(f"AssetData/Contents/{name}")
                info.date_time = (1980, 1, 1, 0, 0, 0); info.compress_type = zipfile.ZIP_STORED; info.external_attr = 0o100644 << 16
                archive.writestr(info, source.read_bytes())
    report["shared_packages"].append({
        "package_id": "maui-common", "version": "maui-common-v1", "archive": str(common_archive),
        "archive_bytes": common_archive.stat().st_size if common_archive.exists() else sum(x["bytes"] for x in common),
        "archive_sha256": digest(common_archive) if common_archive.exists() else None, "payload": common,
    })
    for profile in profiles:
        selected: dict[str, Path] = {}
        for item in profile["expected_files"]:
            matches = []
            for root in roots(project, profile["backend"]):
                matches.extend(candidates(root, item, item["file"]))
            if not matches:
                raise SystemExit(f"missing exact payload: {profile['profile_id']}/{item['file']}")
            selected[item["file"]] = matches[0]
        package = args.output / f"{profile['profile_id']}-{profile['version']}.zip"
        if not args.dry_run:
            with zipfile.ZipFile(package, "w", compression=zipfile.ZIP_STORED, strict_timestamps=True) as archive:
                for name, source in sorted(selected.items()):
                    # SafeVoiceZip accepts only the pinned Apple-style payload
                    # location. The manifest still records the logical file
                    # name, which is what PackChecks validates after extract.
                    archive_name = f"AssetData/Contents/{name}"
                    info = zipfile.ZipInfo(archive_name)
                    info.date_time = (1980, 1, 1, 0, 0, 0)
                    info.compress_type = zipfile.ZIP_STORED
                    info.external_attr = 0o100644 << 16
                    with source.open("rb") as stream:
                        archive.writestr(info, stream.read())
        report["packages"].append({
            "profile_id": profile["profile_id"],
            "backend": profile["backend"],
            "version": profile["version"],
            "archive": str(package),
            "archive_bytes": package.stat().st_size if package.exists() else sum(x["bytes"] for x in profile["expected_files"]),
            "archive_sha256": digest(package) if package.exists() else None,
            "payload": [{"file": item["file"], "bytes": item["bytes"], "sha256": item["sha256"]}
                        for item in profile["expected_files"]],
        })
    report_path = args.output / "staging-report.json"
    report_path.write_text(json.dumps(report, indent=2) + "\n")
    print(json.dumps({"profiles": len(profiles), "output": str(args.output), "report": str(report_path), "dry_run": args.dry_run}, indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
