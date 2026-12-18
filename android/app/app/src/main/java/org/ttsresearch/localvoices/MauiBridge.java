package org.ttsresearch.localvoices;

/** C-only boundary for the opt-in private Maui2303 adaptation. Never a fallback. */
final class MauiBridge {
    static { System.loadLibrary("localvoices_maui"); }
    static native long nativeCreate(String runtime, byte[] brokerXml,
            String[] exactNames, String[] privatePaths, byte[] voiceUtf8, byte[] qualityUtf8,
            boolean yelenaSource1125);
    static native short[] nativeSynthesize(long handle, byte[] textUtf8, int rate, int pitch, int volume);
    /** Numeric Milena6.5 frontend only; no PCM returned or saved as Yelena. */
    static native int[] nativeRussianPhones(long handle, byte[] textUtf8);
    /** Source1125 C frontend: copied while its real LINGDB owner is live.
     * Spans index normalized text, never neural phones. No PCM/cached phrases. */
    static final class SourceWord {
        final int kind, begin, end;
        final byte[] phon;
        SourceWord(int kind, int begin, int end, byte[] phon) {
            this.kind=kind; this.begin=begin; this.end=end; this.phon=phon;
        }
    }
    static final class SourceChunk {
        final byte[] normalized;
        final SourceWord[] words;
        SourceChunk(byte[] normalized, SourceWord[] words) {
            this.normalized=normalized; this.words=words;
        }
    }
    static native SourceChunk[] nativeRussianSourceWords(long handle, byte[] textUtf8);
    static native void nativeCancel(long handle);
    static native void nativeDestroy(long handle);
}
