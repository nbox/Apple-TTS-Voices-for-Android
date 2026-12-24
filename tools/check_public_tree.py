#!/usr/bin/env python3
"""Fail closed when a checkout contains local build material."""
from __future__ import annotations
import argparse, re
from pathlib import Path
BLOCKED_DIRS={".private",".recovery","scratch","experiments","backup","dist","build",".gradle",".kotlin","__pycache__",".git","private-documentation"}
BLOCKED_NAMES={"local.properties"}
BLOCKED_EXT={".apk",".aab",".jks",".keystore",".sqlite",".onnx",".dat",".hdr",".so",".dylib",".xmf"}
HOST=re.compile(r"/(?:Volumes|Users)/[A-Za-z0-9_ .-]+")
def main():
 ap=argparse.ArgumentParser();ap.add_argument("--root",type=Path,default=Path.cwd());args=ap.parse_args();root=args.root.resolve();bad=[]
 for p in root.rglob("*"):
  rel=p.relative_to(root)
  if any(part in BLOCKED_DIRS for part in rel.parts):
   if p.is_file() and any(part in BLOCKED_DIRS for part in rel.parts[:-1]): continue
   if p.is_dir(): continue
  if p.is_dir(): continue
  if p.name==".DS_Store": continue
  if p.name in BLOCKED_NAMES or p.suffix.lower() in BLOCKED_EXT: bad.append(f"forbidden file: {rel}");continue
  if p.stat().st_size>100*1024*1024: bad.append(f"oversized Git object candidate: {rel}");continue
  if p.suffix.lower() in {".md",".kt",".kts",".py",".sh",".yml",".yaml",".json",".properties"}:
   try:
    text=p.read_text(errors="ignore")
   except OSError: continue
   if HOST.search(text): bad.append(f"host-specific path: {rel}")
 if bad:
  print("\\n".join(bad)); return 2
 print(f"public tree check passed: {root}"); return 0
if __name__=="__main__": raise SystemExit(main())
