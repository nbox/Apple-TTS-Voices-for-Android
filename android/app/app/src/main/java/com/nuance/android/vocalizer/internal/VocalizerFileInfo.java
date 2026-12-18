package com.nuance.android.vocalizer.internal;
/** File descriptor ownership remains with the adapter; native duplicates it. */
public final class VocalizerFileInfo {
    public int descriptor;
    public long length, startOffset;
    public VocalizerFileInfo() {}
}
