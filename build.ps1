param([switch]$CheckOnly,[switch]$Online,[switch]$DeviceCandidate,[switch]$PreviewSamples,[switch]$Publishable,[switch]$Public)
$ErrorActionPreference='Stop'
$Root=(Get-Location).Path
if($Public){ throw 'Public release configuration is not selected yet: applicationId, signing channel and approved runtime bundle are required.' }
python3 "$Root/tools/check_build_inputs.py" --root $(if($env:LOCAL_VOICES_RESEARCH_ROOT){$env:LOCAL_VOICES_RESEARCH_ROOT}else{"$Root/.private"})
python3 "$Root/tools/validate_catalog.py" "$Root/docs/voices/catalog.json"
if(Test-Path "$Root/docs/voices/sample-links.json"){ python3 "$Root/tools/validate_sample_manifest.py" "$Root/docs/voices/sample-links.json" --root $Root } else { python3 "$Root/tools/validate_sample_manifest.py" "$Root/docs/voices/sample-links.example.json" --root $Root --allow-not-configured }
if($PreviewSamples -and !(Test-Path "$Root/docs/voices/sample-links.json")){ throw '--PreviewSamples requires reviewed docs/voices/sample-links.json' }
if($Online){
  if(!$env:REMOTE_MANIFEST -or !(Test-Path $env:REMOTE_MANIFEST)){ throw 'Online build requires REMOTE_MANIFEST=/path/to/approved/remote-packages.json' }
  python3 "$Root/tools/validate_remote_package_manifest.py" $env:REMOTE_MANIFEST --catalog "$Root/docs/voices/catalog.json"
} elseif(Test-Path "$Root/docs/voices/remote-packages.json") {
  python3 "$Root/tools/validate_remote_package_manifest.py" "$Root/docs/voices/remote-packages.json" --catalog "$Root/docs/voices/catalog.json"
} else {
  python3 "$Root/tools/validate_remote_package_manifest.py" "$Root/docs/voices/remote-packages.example.json" --catalog "$Root/docs/voices/catalog.json"
}
if($Publishable){
  if(!$Online -or !$PreviewSamples){ throw '--Publishable requires -Online -PreviewSamples' }
  if(!(Test-Path "$Root/docs/voices/sample-links.json")){ throw 'Publishable build requires reviewed docs/voices/sample-links.json' }
  python3 "$Root/tools/validate_release_inputs.py" $env:REMOTE_MANIFEST --samples "$Root/docs/voices/sample-links.json"
  python3 "$Root/tools/probe_remote_release.py" $env:REMOTE_MANIFEST
  foreach($name in @('LOCAL_VOICES_KEYSTORE','LOCAL_VOICES_STORE_PASSWORD','LOCAL_VOICES_KEY_ALIAS','LOCAL_VOICES_KEY_PASSWORD')){
    if(![Environment]::GetEnvironmentVariable($name)){ throw "Publishable build requires $name" }
  }
}
if($DeviceCandidate){
  if(!$Online){ throw '-DeviceCandidate requires -Online' }
  python3 "$Root/tools/validate_device_candidate.py" $env:REMOTE_MANIFEST
  python3 "$Root/tools/probe_remote_release.py" $env:REMOTE_MANIFEST
}
if($CheckOnly){ Write-Output 'Local Voices checks passed; no APK was built.'; exit 0 }
if($Online){
  $ResearchRoot = if($env:LOCAL_VOICES_RESEARCH_ROOT){$env:LOCAL_VOICES_RESEARCH_ROOT}else{"$Root/.private"}
  & "$Root/android/app/gradlew.bat" --no-daemon -p "$Root/android/app" "-PresearchRoot=$ResearchRoot" -PsiriResearch=true -PmauiResearch=true -PeloquenceResearch=true -PopenEvvResearch=true -PremoteModels=true -PbundledModels=false -PonlineResearch=true "-PpreviewSamples=$($PreviewSamples.ToString().ToLower())" "-PremoteManifest=$env:REMOTE_MANIFEST" ':app:testDebugUnitTest' ':app:lint' ':app:assembleRelease'
} else {
  & "$Root/android/app/gradlew.bat" --no-daemon -p "$Root/android/app" -PsiriResearch=true -PmauiResearch=true -PeloquenceResearch=true -PopenEvvResearch=true "-PpreviewSamples=$($PreviewSamples.ToString().ToLower())" ':app:testDebugUnitTest' ':app:lint' ':app:assembleRelease'
}
