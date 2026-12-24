package com.nuance.android.vocalizer;

/** JNI output record: ABI field names/types verified against pinned ARM64 runtime. */
public final class VocalizerVoice {
    private int mLangId, mSampleRate;
    private String mLanguage, mLanguageTLW, mLanguageVersion, mVoiceAge, mVoiceName,
        mVoiceOperatingPoint, mVoiceType, mVoiceVersion;
    public VocalizerVoice() {}
    public String getName() { return mVoiceName; }
    public String getLanguage() { return mLanguage; }
    public String getOperatingPoint() { return mVoiceOperatingPoint; }
    public int getSampleRate() { return mSampleRate; }
    public String toString() { return mVoiceName + "/" + mVoiceOperatingPoint + "/" + mSampleRate; }
}
