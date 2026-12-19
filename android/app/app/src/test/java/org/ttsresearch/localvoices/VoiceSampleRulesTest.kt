package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test

class VoiceSampleRulesTest {
    private val repo=GitHubRepository("example","local-voices")
    private val revision="a".repeat(40)
    private val profile=Profile("milena-high-1.0.6","ru-RU","Milena","Enhanced","ru/milena/embedded-high/1-0-6",emptyList(),Compatibility.VERIFIED)
    private val path="docs/voices/ru/ru-RU/milena/enhanced/samples/android-k3.wav"
    private fun sample()=PublishedVoiceSample(profile.id,profile.locale,"enhanced","1.0.6",path,
        "https://raw.githubusercontent.com/${repo.owner}/${repo.name}/$revision/$path",
        "b".repeat(64),355294,"APPROVED","ANDROID_SYSTEM_TTS_SYNTHESIZE_TO_FILE",
        "Nuance Vocalizer 3.4.3","0.3.0-k3","own Android ARM64 AVD")

    @Test fun exactApprovedSampleIsAccepted() {
        assertTrue(VoiceSampleRules.approved(profile,repo,revision,sample()))
    }
    @Test fun noSubstitutionOfVoiceQualityVersionOrMethod() {
        for(wrong in listOf(sample().copy(profileId="katya-high-2.0.4"),sample().copy(locale="en-US"),
            sample().copy(quality="compact"),sample().copy(dataVersion="1.0.5"),
            sample().copy(method="DIRECT_NATIVE_SYNTH")))
            assertFalse(VoiceSampleRules.approved(profile,repo,revision,wrong))
    }
    @Test fun unpublishedAndBlockedAreNotAdvertisedAsSamples() {
        assertFalse(VoiceSampleRules.approved(profile,repo,revision,sample().copy(publication="UNREVIEWED")))
        assertFalse(VoiceSampleRules.approved(profile.copy(compatibility=Compatibility.BLOCKED),repo,revision,sample()))
        assertFalse(VoiceSampleRules.approved(profile.copy(compatibility=Compatibility.NOT_TESTED),repo,revision,sample()))
        assertFalse(VoiceSampleRules.approved(profile,repo,"main",sample()))
    }
    @Test fun approvedExperimentalAndroidSampleMayBePreviewed() {
        val experimental=profile.copy(compatibility=Compatibility.EXPERIMENTAL,
            backend=Backend.MAUI_RESEARCH)
        assertTrue(VoiceSampleRules.approved(experimental,repo,revision,sample()))
    }
    @Test fun researchTransportVersionIsAcceptedForPublishedSample() {
        val siri=profile.copy(id="siri-simone-neural-1276",packageKey="simone-1276",backend=Backend.SIRI_RESEARCH)
        assertTrue(VoiceSampleRules.approved(siri,repo,revision,sample().copy(
            profileId=siri.id,quality=siri.quality,dataVersion="simone-1276")))
        val eloquence=profile.copy(id="eloquence-reed-enu-6.1",packageKey="eci-enu-6.1",backend=Backend.ELOQUENCE_RESEARCH)
        assertTrue(VoiceSampleRules.approved(eloquence,repo,revision,sample().copy(
            profileId=eloquence.id,quality=eloquence.quality,dataVersion="eci-enu-6.1")))
    }
    @Test fun urlsAndPathsCannotEscapeTheConfiguredRepository() {
        for(wrong in listOf(sample().copy(url=sample().url.replace("raw.githubusercontent.com","example.org")),
            sample().copy(url=sample().url+"?token=secret"),sample().copy(path="docs/voices/../../private.wav"),
            sample().copy(path="docs/voices/%2e%2e/sample.wav")))
            assertFalse(VoiceSampleRules.approved(profile,repo,revision,wrong))
    }
    @Test fun downloadedAudioRequiresBoundedSizeAndHash() {
        assertFalse(VoiceSampleRules.approved(profile,repo,revision,sample().copy(bytes=0)))
        assertFalse(VoiceSampleRules.approved(profile,repo,revision,sample().copy(bytes=VoiceSampleRules.MAX_AUDIO_BYTES+1)))
        assertFalse(VoiceSampleRules.approved(profile,repo,revision,sample().copy(sha256="missing")))
    }
}
