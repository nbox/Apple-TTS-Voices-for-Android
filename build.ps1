param([switch]$CheckOnly,[switch]$Online,[switch]$DeviceCandidate,[switch]$PreviewSamples,[switch]$Publishable,[switch]$Public)
$ErrorActionPreference='Stop'
$Root=$PSScriptRoot
if($Public){ throw 'Public release configuration is not selected yet: applicationId, signing channel and approved runtime bundle are required.' }
python3 "$Root/tools/check_build_inputs.py" --root $(if($env:LOCAL_VOICES_RESEARCH_ROOT){$env:LOCAL_VOICES_RESEARCH_ROOT}else{"$Root/.private"})
python3 "$Root/tools/validate_catalog.py" "$Root/docs/voices/catalog.json"
if(Test-Path "$Root/docs/voices/sample-links.json"){ python3 "$Root/tools/validate_sample_manifest.py" "$Root/docs/voices/sample-links.json" --root $Root } else { python3 "$Root/tools/validate_sample_manifest.py" "$Root/docs/voices/sample-links.example.json" --root $Root --allow-not-configured }
if($PreviewSamples){
  if(!(Test-Path "$Root/docs/voices/sample-links.json")){ throw '-PreviewSamples requires reviewed docs/voices/sample-links.json' }
  if(!$env:PREVIEW_REPOSITORY){ throw '-PreviewSamples requires PREVIEW_REPOSITORY=https://github.com/owner/repository' }
  python3 "$Root/tools/validate_sample_manifest.py" "$Root/docs/voices/sample-links.json" --root $Root --repository $env:PREVIEW_REPOSITORY
}
if($Online){
  if(!$PreviewSamples){ throw 'Full online builds require -PreviewSamples' }
  if(!$env:REMOTE_MANIFEST -or !(Test-Path $env:REMOTE_MANIFEST)){ throw 'Online build requires REMOTE_MANIFEST=/path/to/approved/remote-packages.json' }
  $RemoteManifest=(Resolve-Path -LiteralPath $env:REMOTE_MANIFEST).Path
  python3 "$Root/tools/validate_remote_package_manifest.py" $RemoteManifest --catalog "$Root/docs/voices/catalog.json"
} elseif(Test-Path "$Root/docs/voices/remote-packages.json") {
  python3 "$Root/tools/validate_remote_package_manifest.py" "$Root/docs/voices/remote-packages.json" --catalog "$Root/docs/voices/catalog.json"
} else {
  python3 "$Root/tools/validate_remote_package_manifest.py" "$Root/docs/voices/remote-packages.example.json" --catalog "$Root/docs/voices/catalog.json"
}
if($Publishable){
  if(!$Online -or !$PreviewSamples){ throw '--Publishable requires -Online -PreviewSamples' }
  if(!(Test-Path "$Root/docs/voices/sample-links.json")){ throw 'Publishable build requires reviewed docs/voices/sample-links.json' }
  python3 "$Root/tools/validate_release_inputs.py" $RemoteManifest --samples "$Root/docs/voices/sample-links.json" --preview-repository $env:PREVIEW_REPOSITORY
  python3 "$Root/tools/probe_remote_release.py" $RemoteManifest
  foreach($name in @('LOCAL_VOICES_KEYSTORE','LOCAL_VOICES_STORE_PASSWORD','LOCAL_VOICES_KEY_ALIAS','LOCAL_VOICES_KEY_PASSWORD')){
    if(![Environment]::GetEnvironmentVariable($name)){ throw "Publishable build requires $name" }
  }
}
if($DeviceCandidate){
  if(!$Online){ throw '-DeviceCandidate requires -Online' }
  python3 "$Root/tools/validate_device_candidate.py" $RemoteManifest
  python3 "$Root/tools/probe_remote_release.py" $RemoteManifest
}
if($CheckOnly){ Write-Output 'Local Voices checks passed; no APK was built.'; exit 0 }
$ResearchRoot = if($env:LOCAL_VOICES_RESEARCH_ROOT){(Resolve-Path -LiteralPath $env:LOCAL_VOICES_RESEARCH_ROOT).Path}else{"$Root/.private"}
$PreviewArgs=@("-PpreviewSamples=$($PreviewSamples.ToString().ToLower())", "-PpreviewRepository=$env:PREVIEW_REPOSITORY")
if($Online){
  & "$Root/android/app/gradlew.bat" --no-daemon -p "$Root/android/app" "-PresearchRoot=$ResearchRoot" -PsiriResearch=true -PmauiResearch=true -PeloquenceResearch=true -PopenEvvResearch=true -PremoteModels=true -PbundledModels=false -PonlineResearch=true @PreviewArgs "-PremoteManifest=$RemoteManifest" ':app:testDebugUnitTest' ':app:lint' ':app:assembleRelease'
} else {
  & "$Root/android/app/gradlew.bat" --no-daemon -p "$Root/android/app" "-PresearchRoot=$ResearchRoot" -PsiriResearch=true -PmauiResearch=true -PeloquenceResearch=true -PopenEvvResearch=true @PreviewArgs ':app:testDebugUnitTest' ':app:lint' ':app:assembleRelease'
}
if($LASTEXITCODE -ne 0){ exit $LASTEXITCODE }
