#!/usr/bin/env python3
"""Check the separately supplied research input bundle without reading model bytes."""
from __future__ import annotations
import argparse, json, os
from pathlib import Path

REQUIRED = (
    "kotlin-runtime/assets/runtime-manifest.json",
    "kotlin-runtime/jniLibs/arm64-v8a/libNuanceVocalizer.so",
    "maui-runtime/assets/maui-common/clm.dat",
    "maui-runtime/jniLibs-9074/arm64-v8a/liblocalvoices_maui.so",
    "maui-runtime/jniLibs-9074/arm64-v8a/libmaui_sdk_research.so",
    "eloquence-runtime/jniLibs/arm64-v8a/liblocalvoices_eloquence.so",
    "backend-candidates/openevv/android-jni",
    "backend-candidates/siri-simone-1276/android-source",
    "backend-candidates/siri-simone-1276/android-jni",
    "backend-candidates/siri-simone-1276/onnxruntime-android-1.31.0.aar",
)

def main() -> int:
    ap=argparse.ArgumentParser()
    ap.add_argument("--root", type=Path, default=None)
    ap.add_argument("--json", type=Path, default=None)
    args=ap.parse_args()
    root=(args.root or Path(os.environ.get("LOCAL_VOICES_RESEARCH_ROOT", ".private"))).expanduser().resolve()
    missing=[x for x in REQUIRED if not (root/x).exists()]
    result={"root":str(root),"required_count":len(REQUIRED),"missing":missing,"passed":not missing}
    if args.json:
        args.json.parent.mkdir(parents=True, exist_ok=True)
        args.json.write_text(json.dumps(result,indent=2)+"\n")
    if missing:
        print(json.dumps(result,indent=2))
        print("Build inputs are not complete. Supply an authorized research-input bundle; no fallback APK will be built.")
        return 2
    print(json.dumps(result,indent=2))
    return 0
if __name__ == "__main__": raise SystemExit(main())
