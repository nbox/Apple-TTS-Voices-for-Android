package com.nuance.android.vocalizer;
/** ABI-only record; marks are disabled in this MVP. */
public final class VocalizerSpeechMark {
    private int mDestLen, mDestPos, mJawOpen, mLipTension, mMarkId, mMarkType,
        mMouthHeight, mMouthUpturn, mMouthWidth, mPhonemeId, mScheduledAtFrame,
        mSrcPos, mSrcTextLen, mTeethLoVisible, mTeethUpVisible, mTonguePos;
    private String mLHPhoneme;
    private short[] mAudioData;
    public VocalizerSpeechMark() {}
}
