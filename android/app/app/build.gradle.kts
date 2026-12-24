import java.security.MessageDigest

plugins { id("com.android.application"); id("org.jetbrains.kotlin.plugin.compose") }
val siriResearch=providers.gradleProperty("siriResearch").orNull=="true"
val mauiResearch=providers.gradleProperty("mauiResearch").orNull=="true"
val eloquenceResearch=providers.gradleProperty("eloquenceResearch").orNull=="true"
val openEvvResearch=providers.gradleProperty("openEvvResearch").orNull=="true"
val privateResearch=siriResearch || mauiResearch || eloquenceResearch || openEvvResearch
val remoteResearchModels=providers.gradleProperty("remoteModels").orNull=="true"
val bundledResearchModels=providers.gradleProperty("bundledModels").orNull ?: (privateResearch.toString())
val onlineResearch=providers.gradleProperty("onlineResearch").orNull=="true"
// Historical WAV previews are opt-in: until a reviewed manifest is published,
// the release candidate must not advertise dead GitHub links.
val previewSamples=providers.gradleProperty("previewSamples").orNull=="true"
val previewRepository=providers.gradleProperty("previewRepository").orNull.orEmpty()
if(previewSamples) check(previewRepository.matches(Regex("https://github\\.com/[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9._-]{1,100}"))) {
    "Preview build requires -PpreviewRepository=https://github.com/owner/repository"
}
val previewManifestPath=File(rootProject.projectDir.parentFile.parentFile,"docs/voices/sample-links.json")
val stagedPreviewManifest=layout.buildDirectory.dir("generated/preview-manifest")
val stagePreviewManifest=if(previewSamples) tasks.register<Sync>("stagePreviewManifest") {
    from(previewManifestPath)
    rename { "sample-links.json" }
    into(stagedPreviewManifest)
} else null
val remoteManifestPath=providers.gradleProperty("remoteManifest").orNull?.let { file(it) }
if(remoteResearchModels) check(remoteManifestPath?.isFile==true) {
    "Remote model build requires -PremoteManifest pointing to an approved remote-packages.json"
}
// Optional local output root for constrained builds.
providers.gradleProperty("localBuildDir").orNull?.let { layout.buildDirectory.set(file(it)) }
val stagedRemoteManifest=layout.buildDirectory.dir("generated/remote-manifest")
if(onlineResearch) {
    check(siriResearch && mauiResearch && eloquenceResearch && openEvvResearch &&
        remoteResearchModels && !bundledResearchModels.toBoolean() && previewSamples) {
        "Full online APK requires all four backends, remote models and WAV previews. Use ./build --online --device-candidate --preview-samples."
    }
}
if(remoteResearchModels) {
    check(remoteManifestPath!!.length()>0 &&
        !remoteManifestPath.canonicalFile.toPath().startsWith(layout.buildDirectory.get().asFile.canonicalFile.toPath())) {
        "REMOTE_MANIFEST must be a non-empty source outside the module build output"
    }
}
val stageRemoteManifest=if(remoteResearchModels) tasks.register<Sync>("stageRemoteManifest") {
    from(remoteManifestPath!!)
    rename { "remote-packages.json" }
    into(stagedRemoteManifest)
} else null
val stagedRemoteEloquence=layout.buildDirectory.dir("generated/remote-eloquence-jni")
val stageRemoteEloquence=if(remoteResearchModels) tasks.register<Sync>("stageRemoteEloquenceRuntime") {
    from(File(researchRoot,"eloquence-runtime/jniLibs")) {
        include("**/liblocalvoices_eloquence.so","**/libeci.so","**/libc++_shared.so")
    }
    into(stagedRemoteEloquence)
} else null
val researchSuffix=if(onlineResearch) "" else when {
    siriResearch && mauiResearch -> ".research.sirimaui"
    siriResearch -> ".research.siri"
    mauiResearch -> ".research.maui"
    openEvvResearch -> ".research.openevv"
    eloquenceResearch -> ".research.eloquence"
    else -> ""
}
if(siriResearch && mauiResearch) {
    // This combined private line already has persisted OpenEVV selections.
    // Omitting its opt-in silently drops known profiles before settings load.
    check(openEvvResearch) { "Combined Siri/Maui research must retain OpenEVV: use -PopenEvvResearch=true. Normal builds remain unchanged." }
}
if(openEvvResearch) {
    check(eloquenceResearch) { "OpenEVV uses the existing private ECI profile path" }
}
val researchRootValue=providers.gradleProperty("researchRoot").orNull
    ?: System.getenv("LOCAL_VOICES_RESEARCH_ROOT")
if(privateResearch && researchRootValue.isNullOrBlank()) {
    error("Private research build requires -PresearchRoot or LOCAL_VOICES_RESEARCH_ROOT; no checkout-local runtime fallback is allowed")
}
val researchRoot=file(researchRootValue ?: "unavailable-research-inputs")
// Every downloadable Apple voice ultimately enters the Vocalizer runtime.
// A code-only APK is not a valid release: it can render the catalog but every
// installation fails when NativeBackend tries to open runtime-manifest.json.
// Fail at build time instead of shipping that universally broken artifact.
val vocalizerRuntimeManifest=File(researchRoot,"kotlin-runtime/assets/runtime-manifest.json")
val vocalizerRuntimeLibrary=File(researchRoot,"kotlin-runtime/jniLibs/arm64-v8a/libNuanceVocalizer.so")
check(vocalizerRuntimeManifest.isFile && vocalizerRuntimeLibrary.isFile) {
    "Vocalizer runtime bundle is required: supply -PresearchRoot or LOCAL_VOICES_RESEARCH_ROOT with kotlin-runtime/assets and kotlin-runtime/jniLibs"
}
val siriRoot=File(researchRoot,"backend-candidates/siri-simone-1276")
val siriAssets=File(siriRoot,"android-assets")
if(siriResearch) {
    check(siriAssets.isDirectory && File(siriAssets,"siri1276/acoustic-encoder-dynamic.onnx").isFile) {
        "Private Siri assets are missing; do not build a code-only Siri APK"
    }
}
// Signing is developer-local, not tied to a checkout path or shared account.
// Preserve the existing research key when present so installed APKs still update.
// A fresh checkout otherwise uses AGP's per-developer debug key; release stays
// unsigned until an explicit signing configuration is supplied.
fun signingSetting(property:String,environment:String):String? =
    providers.gradleProperty(property).orNull ?: providers.environmentVariable(environment).orNull
val explicitKeystore=signingSetting("localVoicesKeystore","LOCAL_VOICES_KEYSTORE")
val legacyTestKeystore=File(researchRoot,"probe-debug.jks")
val configuredKeystore=explicitKeystore?.let { file(it) }
    ?: legacyTestKeystore.takeIf { it.isFile }
val useLegacyTestKey=explicitKeystore==null && configuredKeystore!=null
val configuredStorePassword=signingSetting("localVoicesStorePassword","LOCAL_VOICES_STORE_PASSWORD")
    ?: if(useLegacyTestKey) "android" else null
val configuredKeyAlias=signingSetting("localVoicesKeyAlias","LOCAL_VOICES_KEY_ALIAS")
    ?: if(useLegacyTestKey) "probe" else null
val configuredKeyPassword=signingSetting("localVoicesKeyPassword","LOCAL_VOICES_KEY_PASSWORD")
    ?: if(useLegacyTestKey) "android" else null
if(configuredKeystore!=null) {
    check(configuredKeystore.isFile) { "Configured signing keystore does not exist" }
    check(!configuredStorePassword.isNullOrEmpty() && !configuredKeyAlias.isNullOrEmpty()
        && !configuredKeyPassword.isNullOrEmpty()) {
        "Explicit signing requires store password, key alias and key password; see docs/DEVELOPMENT.md"
    }
}
if(mauiResearch) {
    // Current private build already carries the exact same pinned NDK libc++
    // through this source set. Do not add a duplicate or an empty provider.
    check(eloquenceResearch) { "Private Maui build needs the existing pinned NDK libc++ source set" }
}

// Shared APK storage only: do not remove/rewrite the original private files.
// Runtime installation still produces each full, independently hashed pack.
val sharedSiriAssets=layout.buildDirectory.dir("generated/shared-siri-assets")
val stageSharedSiriAssets=if(siriResearch && bundledResearchModels.toBoolean()) tasks.register<Sync>("stageSharedSiriAssets") {
    from(siriAssets) {
        if(!mauiResearch) exclude("xander1045/**") // exact ENZ bridge is required
        exclude("simone5029/g2p-encoder-portable.onnx",
            "simone5029/g2p-decoder-step-portable.onnx",
            "simone5029/g2p-text-tables-private.json",
            "aaron5030/g2p-encoder-portable.onnx","aaron5030/g2p-decoder-step-portable.onnx","aaron5030/g2p-text-tables-private.json",
            "aaron5030/anetec-native-f16.bin","aaron5030/elu-source-f16.bin","aaron5030/vq-embeddings-fp16.bin",
            "aman1027/tts-encoder.onnx","aman1027/tts-decoder.onnx")
    }
    into(sharedSiriAssets)
} else null
stageSharedSiriAssets?.let { stage ->
    // Lint reads the same generated asset source as the APK merger. Every
    // consumer must wait for staging, including non-debug research builds.
    tasks.matching { it.name in setOf("mergeDebugAssets","mergeReleaseAssets") ||
        it.name.contains("lint",ignoreCase=true) }.configureEach { dependsOn(stage) }
}

android {
    namespace = "org.ttsresearch.localvoices"
    compileSdk = 36
    defaultConfig {
        applicationId = "org.nbox.applettsvoicesforandroid"
        applicationIdSuffix = researchSuffix.takeIf { it.isNotEmpty() }
        // Public-facing name selected for the repository/application. Research
        // builds retain an explicit experimental marker; stable-looking builds
        // must not be labelled as a temporary test app.
        manifestPlaceholders["appLabel"] = if(privateResearch && !onlineResearch) "Apple TTS Voices for Android — Experimental" else "Apple TTS Voices for Android"
        minSdk = 26
        targetSdk = 35
        // Research variants have a separate application id and cannot replace
        // or downgrade the stable APK271 installation.
        // 9071 is the first combined Siri/Maui delivery after the legacy
        // Premium mappings were folded into the confirmed catalogue. The
        // earlier 9070 Maui-only APK remains an immutable archive.
        versionCode = if(onlineResearch) 289 else if(siriResearch && mauiResearch) 9075 else if(siriResearch) 9072 else if(privateResearch) 9071 else 271
        versionName = when {
            onlineResearch -> "0.90.17"
            siriResearch && mauiResearch -> "0.88.75-experimental-prerelease"
            siriResearch -> "0.88.72-research-siri-aaron"
            mauiResearch -> "0.88.70-research-maui-final"
            openEvvResearch -> "0.88.30-research-openevv"
            eloquenceResearch -> "0.88.30-research-eloquence"
            else -> "0.75.20-friendly-removal-errors"
        }
        buildConfigField("boolean", "ELOQUENCE_RESEARCH", (providers.gradleProperty("eloquenceResearch").orNull == "true").toString())
        buildConfigField("boolean", "OPENEVV_RESEARCH", openEvvResearch.toString())
        buildConfigField("boolean", "SIRI_RESEARCH", siriResearch.toString())
        buildConfigField("boolean", "MAUI_RESEARCH", mauiResearch.toString())
        buildConfigField("boolean", "PRIVATE_RESEARCH", privateResearch.toString())
        buildConfigField("boolean", "REMOTE_RESEARCH_MODELS", remoteResearchModels.toString())
        buildConfigField("boolean", "BUNDLED_RESEARCH_MODELS", bundledResearchModels.toString())
        buildConfigField("boolean", "ONLINE_RESEARCH", onlineResearch.toString())
        buildConfigField("boolean", "PREVIEW_SAMPLES", previewSamples.toString())
        buildConfigField("String", "PREVIEW_REPOSITORY", "\"${previewRepository.replace("\\", "\\\\").replace("\"", "\\\"")}\"")
        ndk { abiFilters += "arm64-v8a" }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    signingConfigs {
        if(configuredKeystore!=null) create("localTest") {
            storeFile = configuredKeystore
            storePassword = configuredStorePassword
            keyAlias = configuredKeyAlias
            keyPassword = configuredKeyPassword
        }
    }
    buildTypes {
        debug { if(configuredKeystore!=null) signingConfig = signingConfigs.getByName("localTest") }
        release { isMinifyEnabled = false; if(configuredKeystore!=null) signingConfig = signingConfigs.getByName("localTest") }
    }
    sourceSets["main"].apply {
        jniLibs.srcDir(File(researchRoot,"kotlin-runtime/jniLibs"))
        assets.srcDir(File(researchRoot,"kotlin-runtime/assets"))
        kotlin.srcDir(if(siriResearch) "src/siriResearch/java" else "src/siriUnavailable/java")
    }
    stagePreviewManifest?.let { stage ->
        // The Android SourceSet API rejects Provider instances on recent AGP;
        // wire the generated directory as a concrete path and retain the task
        // dependency so the manifest is staged before asset merging.
        sourceSets["main"].assets.srcDir(stagedPreviewManifest.get().asFile)
        tasks.matching { it.name=="mergeDebugAssets" || it.name=="mergeReleaseAssets" || it.name.contains("lint",ignoreCase=true) }.configureEach { dependsOn(stage) }
    }
    // Local K1 diagnostic only. Never include voice DATs in the distributable build.
    if (providers.gradleProperty("k1Data").orNull == "true") {
        sourceSets["debug"].assets.srcDir(File(researchRoot,"kotlin-k1-data"))
    }
    if (providers.gradleProperty("eloquenceResearch").orNull == "true" && !remoteResearchModels) {
        sourceSets["main"].jniLibs.srcDir(File(researchRoot,"eloquence-runtime/jniLibs"))
    }
    if(remoteResearchModels) sourceSets["main"].jniLibs.srcDir(stagedRemoteEloquence.get().asFile)
    if(openEvvResearch && !remoteResearchModels) sourceSets["main"].jniLibs.srcDir(File(researchRoot,"backend-candidates/openevv/android-jni"))
    stageRemoteEloquence?.let { stage ->
        tasks.matching { it.name=="mergeDebugJniLibFolders" || it.name=="mergeReleaseJniLibFolders" || it.name.contains("lint",ignoreCase=true) }.configureEach { dependsOn(stage) }
    }
    if(mauiResearch) sourceSets["main"].apply {
        jniLibs.srcDir(if(siriResearch) File(researchRoot,"maui-runtime/jniLibs-9074") else File(researchRoot,"maui-runtime/jniLibs"))
        if(bundledResearchModels.toBoolean()) assets.srcDir(File(researchRoot,"maui-runtime/assets"))
    }
    if(siriResearch) sourceSets["main"].apply {
        if(bundledResearchModels.toBoolean()) assets.srcDir(sharedSiriAssets.get().asFile)
        stageRemoteManifest?.let { stage ->
            assets.srcDir(stagedRemoteManifest.get().asFile)
            tasks.matching { it.name=="mergeDebugAssets" || it.name=="mergeReleaseAssets" || it.name.contains("lint",ignoreCase=true) }.configureEach { dependsOn(stage) }
        }
        kotlin.srcDir(File(siriRoot,"android-source"))
        jniLibs.srcDir(File(siriRoot,"android-jni"))
    }
    if(siriResearch) sourceSets["test"].kotlin.srcDir("src/siriResearch/test")
    packaging { jniLibs {
        // The pinned ECI engine opens its language library by filesystem path.
        // Only the explicitly opted-in private build extracts native libraries.
        useLegacyPackaging = eloquenceResearch || mauiResearch
        keepDebugSymbols += "**/libNuanceVocalizer.so"
        if(mauiResearch) keepDebugSymbols += "**/libmaui_sdk_research.so"
    } }
}

dependencies {
    if(siriResearch) {
        val aar=File(siriRoot,"onnxruntime-android-1.31.0.aar")
        val checksum=File(siriRoot,"onnxruntime-android-1.31.0.aar.sha256")
        check(aar.isFile && checksum.isFile) { "Verified pinned ONNX Runtime Android AAR is not ready" }
        val expected="72683787a80d0608a3121b967d8e1239aef48286826661c953211626690540a7"
        check(checksum.readText().substringBefore(' ')==expected)
        check(expected.matches(Regex("[0-9a-f]{64}")))
        val sha=MessageDigest.getInstance("SHA-256")
        aar.inputStream().use { input -> val bytes=ByteArray(65536);while(true) {
            val n=input.read(bytes);if(n<0) break;sha.update(bytes,0,n)
        } }
        check(sha.digest().joinToString("") { "%02x".format(it.toInt() and 255) }==expected) { "Pinned Android AAR changed" }
        implementation(files(aar))
    }
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation(platform("androidx.compose:compose-bom:2025.08.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    testImplementation("junit:junit:4.13.2")
}

// Test classes register fixed research catalogues in process-global Profiles.
// Keep ordinary/research fixtures independent of class execution order.
// One worker at a time also bounds memory on the recovery host.
tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
    maxParallelForks = 1
    forkEvery = 1
    systemProperty("localVoicesResearchRoot", researchRoot.absolutePath)
    if(onlineResearch) {
        val catalog = groovy.json.JsonSlurper().parse(File(previewManifestPath.parentFile, "catalog.json")) as Map<*, *>
        val rows = catalog["profiles"] as List<*>
        systemProperty("localVoicesReleaseProfiles", rows.joinToString("\n") { entry ->
            val row = entry as Map<*, *>
            "${row["profile_id"]}|${row["locale"]}|${row["backend"]}"
        })
    }
}
