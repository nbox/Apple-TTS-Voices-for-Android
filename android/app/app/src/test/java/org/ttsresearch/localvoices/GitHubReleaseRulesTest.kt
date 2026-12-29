package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test

class GitHubReleaseRulesTest {
    private val repo=GitHubRepository("example","local-voices")
    private val page="${repo.url}/releases/tag/v0.75.0"
    private val apk="${repo.url}/releases/download/v0.75.0/Apple-TTS-Voices-for-Android-0.75.0-arm64.apk"

    @Test fun repositoryIsEmptyUntilConfiguredAndRejectsOtherHostsOrCredentials() {
        assertNull(GitHubReleaseRules.repository(""))
        assertEquals(repo,GitHubReleaseRules.repository(" https://github.com/example/local-voices.git/ "))
        for(value in listOf("http://github.com/example/local-voices","https://github.com.evil.test/example/local-voices",
            "https://token@github.com/example/local-voices","https://github.com:443/example/local-voices",
            "https://github.com/example/local-voices/releases","https://github.com/example/local-voices?token=x",
            "https://github.com/example/local-voices#release","https://github.com/example/.."))
            assertNull(value,GitHubReleaseRules.repository(value))
    }

    @Test fun comparesNumericVersionRatherThanTagOrderOrLocalBuildSuffix() {
        assertTrue(GitHubReleaseRules.newer("v0.74.1","0.74.0-github-settings"))
        assertTrue(GitHubReleaseRules.newer("v0.10.0","0.9.10"))
        assertFalse(GitHubReleaseRules.newer("v0.9.10","0.10.0"))
        assertFalse(GitHubReleaseRules.newer("v0.74.0","0.74.0-github-settings"))
        assertFalse(GitHubReleaseRules.newer("latest","0.74.0-github-settings"))
        assertFalse(GitHubReleaseRules.supportedVersion("v999999999999.1.0"))
    }

    @Test fun newerStableReleaseUsesOnlyItsOwnExplicitArm64Apk() {
        val release=PublishedRelease("v0.75.0",page,assets=listOf(
            ReleaseAsset("local-voices-0.75.0-x86.apk","${repo.url}/releases/download/v0.75.0/x86.apk"),
            ReleaseAsset("Apple-TTS-Voices-for-Android-0.75.0-arm64.apk",apk)))
        assertEquals(AppUpdate("v0.75.0",apk,true),GitHubReleaseRules.update(repo,release,"0.74.0-github-settings"))
        assertNull(GitHubReleaseRules.update(repo,release.copy(prerelease=true),"0.74.0"))
        assertNull(GitHubReleaseRules.update(repo,release.copy(draft=true),"0.74.0"))
        assertNull(GitHubReleaseRules.update(repo,release,"0.75.0"))
    }

    @Test fun producedArm64FilenameWinsAndMustComeFromThisExactTag() {
        val name="Apple-TTS-Voices-for-Android-0.75.0-arm64.apk"
        val download="${repo.url}/releases/download/v0.75.0/$name"
        val release=PublishedRelease("v0.75.0",page,assets=listOf(
            ReleaseAsset("LocalVoices-0.75.0-arm64.apk",apk),ReleaseAsset(name,download)))
        assertEquals(AppUpdate("v0.75.0",download,true),GitHubReleaseRules.update(repo,release,"0.74.0"))
        val wrong=release.copy(assets=listOf(ReleaseAsset(name,download.replace("/v0.75.0/","/v0.76.0/"))))
        assertEquals(AppUpdate("v0.75.0",page,false),GitHubReleaseRules.update(repo,wrong,"0.74.0"))
    }

    @Test fun missingOrUnsafeAssetOpensTheVerifiedReleasePageWithoutGuessing() {
        val release=PublishedRelease("v0.75.0",page,assets=listOf(
            ReleaseAsset("Apple-TTS-Voices-for-Android-0.75.0-arm64.apk","https://outside.test/app.apk")))
        assertEquals(AppUpdate("v0.75.0",page,false),GitHubReleaseRules.update(repo,release,"0.74.0"))
        assertNull(GitHubReleaseRules.update(repo,release.copy(page="https://github.com/other/project/releases/tag/v0.75.0"),"0.74.0"))
        assertNull(GitHubReleaseRules.update(repo,release.copy(page="javascript:alert(1)"),"0.74.0"))
        assertNull(GitHubReleaseRules.update(repo,release.copy(page="${repo.url}/releases/tag/../outside"),"0.74.0"))
    }
    @Test fun latestReleasePageProvidesValidatedTagWithoutRestApiPayload() {
        assertEquals("v0.75.0",GitHubReleaseRules.releaseTag(page,repo))
        assertNull(GitHubReleaseRules.releaseTag("https://github.com/example/local-voices/releases/latest",repo))
        assertNull(GitHubReleaseRules.releaseTag("https://github.com/other/local-voices/releases/tag/v0.75.0",repo))
        assertNull(GitHubReleaseRules.releaseTag("https://github.com/example/local-voices/releases/tag/v0.75.0/extra",repo))
    }

    @Test fun latestReleasePageBuildsDirectApkLinkOnlyWhenHeadProbePassed() {
        val direct="${repo.url}/releases/download/v0.75.0/Apple-TTS-Voices-for-Android-0.75.0-arm64.apk"
        assertEquals(AppUpdate("v0.75.0",direct,true),
            GitHubReleaseRules.updateFromLatestPage(repo,page,"0.74.0","Apple-TTS-Voices-for-Android-0.75.0-arm64.apk"))
        assertEquals(AppUpdate("v0.75.0",page,false),
            GitHubReleaseRules.updateFromLatestPage(repo,page,"0.74.0",null))
        assertNull(GitHubReleaseRules.updateFromLatestPage(repo,page,"0.75.0","Apple-TTS-Voices-for-Android-0.75.0-arm64.apk"))
    }

}
