#!/usr/bin/env python3
"""Create a portable, non-secret build report and copy one verified APK to dist/."""
from __future__ import annotations
import argparse, hashlib, json, re, shutil, struct, subprocess, zipfile
from pathlib import Path

def run(cmd):
 return subprocess.run(cmd,check=True,text=True,capture_output=True).stdout

def elf_load_alignment(data):
 # ZIP alignment and the alignment of the ELF load segments are independent.
 assert data[:6] == b'\x7fELF\x02\x01', 'expected a little-endian ELF64 library'
 header=struct.unpack_from('<16sHHIQQQIHHHHHH', data)
 phoff, phsize, phnum=header[5], header[9], header[10]
 assert header[2] == 183 and phsize == 56 and phnum and phoff+phsize*phnum <= len(data), 'invalid ARM64 program header table'
 alignments=[]
 for off in range(phoff, phoff+phsize*phnum, phsize):
  kind, _, file_offset, address, _, _, _, alignment=struct.unpack_from('<IIQQQQQQ', data, off)
  if kind == 1: # PT_LOAD
   assert alignment and file_offset % alignment == address % alignment, 'invalid load segment alignment'
   alignments.append(alignment)
 assert alignments, 'ELF library has no PT_LOAD segments'
 return min(alignments)

def main():
 ap=argparse.ArgumentParser();ap.add_argument('--apk',type=Path,required=True);ap.add_argument('--dist',type=Path,default=Path('dist'));ap.add_argument('--aapt',default='aapt');ap.add_argument('--apksigner',default='apksigner');ap.add_argument('--zipalign',default='zipalign');ap.add_argument('--unit-tests',type=int,default=0)
 ap.add_argument('--remote-manifest', type=Path)
 ap.add_argument('--preview-manifest', type=Path)
 args=ap.parse_args()
 apk=args.apk.resolve(); assert apk.is_file(), apk
 cert=run([args.apksigner,'verify','--verbose','--print-certs',str(apk)])
 # Build-tools 36 includes the scheme name in parentheses; older versions do
 # not. Accept either spelling while still requiring a verified v1 or v2
 # signature rather than merely trusting the command exit status.
 assert re.search(r'Verified using v[12] scheme(?: \([^\n]+\))?: true', cert), cert
 run([args.zipalign,'-c','-P','16','4',str(apk)])
 badging=run([args.aapt,'dump','badging',str(apk)])
 package=re.search(r"package: name='([^']+)' versionCode='([^']+)' versionName='([^']+)'",badging); assert package
 native=re.search(r"native-code: (.*)",badging)
 signer=re.search(r"Signer #1 certificate SHA-256 digest: ([0-9a-f]+)",cert)
 digest=hashlib.sha256(apk.read_bytes()).hexdigest()
 with zipfile.ZipFile(apk) as archive:
  names=archive.namelist()
  native_abis=sorted({name.split('/')[1] for name in names if name.startswith('lib/') and name.count('/')>=2})
  model_assets=[name for name in names if (
      name.lower().endswith(('.onnx','.dat','.hdr','.weights','.zip')) or
      (name.lower().endswith('.bin') and name != 'DebugProbesKt.bin') or
      'localvoices_openevv' in name.lower())]
  assert native_abis == ['arm64-v8a'], native_abis
  packaged_elf_alignments={name.rsplit('/',1)[1]: elf_load_alignment(archive.read(name))
      for name in sorted(names) if name.startswith('lib/arm64-v8a/') and name.endswith('.so')}
  assert not model_assets, model_assets
  assert 'lib/arm64-v8a/libNuanceVocalizer.so' in names, 'Vocalizer runtime missing'
  runtime=json.loads(archive.read('assets/runtime-manifest.json'))
  assert isinstance(runtime,list) and runtime, 'empty runtime manifest'
  for row in runtime:
   data=archive.read('assets/runtime/'+row['name'])
   assert len(data)==row['bytes'] and hashlib.sha256(data).hexdigest()==row['sha256'], row['name']
  for source, asset in [(args.remote_manifest, 'remote-packages.json'), (args.preview_manifest, 'sample-links.json')]:
   if source is not None:
    data=source.read_bytes()
    assert data and archive.read('assets/'+asset)==data, f'incorrect embedded {asset}'
  remote_manifest_present='assets/remote-packages.json' in names
  preview_manifest_present='assets/sample-links.json' in names
  device_candidate_ready=False
  if remote_manifest_present:
   try:
    manifest=json.loads(archive.read('assets/remote-packages.json'))
    repository=str(manifest.get('repository',''))
    revision=str(manifest.get('revision',''))
    rows=list(manifest.get('packages',[]))+list(manifest.get('shared_packages',[]))
    device_candidate_ready=(
        manifest.get('status')=='READY' and
        repository.startswith('https://github.com/') and
        '/example/' not in repository.lower() and
        len(revision)==40 and len(set(revision))>1 and
        len(rows)==29
    )
   except (KeyError, ValueError, json.JSONDecodeError):
    device_candidate_ready=False
  if args.remote_manifest is not None:
   assert device_candidate_ready, 'online APK lacks a valid remote model manifest'
   assert {'lib/arm64-v8a/'+name for name in ('liblocalvoices_maui.so','libmaui_sdk_research.so',
       'liblocalvoices_simone.so','libonnxruntime.so','liblocalvoices_eloquence.so','libeci.so')} <= set(names), 'online APK missing native backends'
 args.dist.mkdir(parents=True,exist_ok=True);name=f"Apple-TTS-Voices-for-Android-{package.group(3)}-arm64.apk";dest=args.dist/name
 if apk != dest.resolve(): shutil.copy2(apk,dest)
 (args.dist/(name+'.sha256')).write_text(f"{digest}  {name}\n")
 report={"artifact":str(dest.relative_to(Path.cwd()) if dest.is_relative_to(Path.cwd()) else dest),"bytes":dest.stat().st_size,"sha256":digest,"package":package.group(1),"version_code":int(package.group(2)),"version_name":package.group(3),"abi":native.group(1).strip() if native else None,"signer_sha256":signer.group(1) if signer else None,"zipalign_16k":True,"signature_verified":True,"unit_tests":args.unit_tests,"apk_asset_audit":{"arm64_only":True,"model_assets_absent":True,"runtime_manifest_present":'assets/runtime-manifest.json' in names,"remote_manifest_present":remote_manifest_present,"preview_manifest_present":preview_manifest_present,"device_candidate_inputs_real":device_candidate_ready}}
 report['packaged_elf_minimum_load_alignment_bytes']=packaged_elf_alignments
 report['packaged_elf_all_16k_aligned']=all(alignment>=16384 for alignment in packaged_elf_alignments.values())
 (args.dist/'build-report.json').write_text(json.dumps(report,indent=2)+"\n")
 print(json.dumps(report,indent=2))
if __name__=='__main__': main()
