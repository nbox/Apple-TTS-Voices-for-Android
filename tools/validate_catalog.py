#!/usr/bin/env python3
"""Validate the public exact-profile catalogue without downloading any voice data."""
from __future__ import annotations
import argparse, json, re
from pathlib import Path
SHA=re.compile(r"^[0-9a-f]{64}$")
ALLOWED={"VERIFIED","EXPERIMENTAL"}
def main():
 ap=argparse.ArgumentParser();ap.add_argument("catalog",type=Path,default=Path("docs/voices/catalog.json"),nargs="?");args=ap.parse_args();d=json.loads(args.catalog.read_text()); rows=d.get("profiles",[])
 assert d.get("schema_version")==1 and d.get("profile_count")==len(rows)
 ids=[r.get("profile_id") for r in rows]; assert all(isinstance(x,str) and x for x in ids) and len(ids)==len(set(ids))
 for r in rows:
  for key in ("locale","backend","quality","package_key","sample_text","status"): assert isinstance(r.get(key),str) and r[key]
  assert r["status"] in ALLOWED and r["preview_eligible"] is True
  if r.get("official_archive") is not None:
   assert r["official_archive"].startswith("https://") and isinstance(r.get("archive_size_bytes"),int) and SHA.fullmatch(r["archive_sha256"])
  for f in r.get("expected_files",[]): assert isinstance(f.get("file"),str) and isinstance(f.get("bytes"),int) and SHA.fullmatch(f["sha256"])
 print(f"catalog valid: {len(rows)} exact profiles, {len({r['locale'] for r in rows})} locales")
if __name__=="__main__": main()
