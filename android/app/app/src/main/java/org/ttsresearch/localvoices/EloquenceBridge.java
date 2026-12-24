package org.ttsresearch.localvoices;

import android.content.Context;
import java.io.File;

/** JNI surface of the opt-in private ECI adaptation, not a fallback engine. */
final class EloquenceBridge {
    static {
        System.loadLibrary("localvoices_eloquence");
        // In online research mode the OpenEVV JNI bridge is delivered with the
        // profile package and loaded from app-private storage on demand.  Keep
        // the embedded load only for the legacy bundled research build.
        if (!BuildConfig.REMOTE_RESEARCH_MODELS && BuildConfig.OPENEVV_RESEARCH) {
            System.loadLibrary("localvoices_openevv");
        }
    }
    private static String loadedOpenEvv;
    static synchronized void ensureOpenEvvLoaded(Context context, File folder) {
        if (!BuildConfig.OPENEVV_RESEARCH) throw new IllegalStateException("OpenEVV отсутствует в этой сборке");
        // The JNI bridge is a small APK runtime. The downloaded package is
        // still hash-checked as part of the profile, but must not be loaded a
        // second time from app-private storage under another path.
        if (!BuildConfig.REMOTE_RESEARCH_MODELS) return;
        File library=new File(folder,"liblocalvoices_openevv.so");
        if (!library.isFile()) throw new IllegalStateException("OpenEVV library package is missing");
        String path=library.getAbsolutePath();
        if (!path.equals(loadedOpenEvv)) { System.load(path); loadedOpenEvv=path; }
    }
    static native long nativeInitEngine(String configDir, String libraryDir, int dialect);
    static native short[] nativeSynthesize(long handle, int dialect, byte[] text, int charsetId, String unusedPath);
    static native int nativeSetVoiceParam(long handle, int voice, int parameter, int value);
    static native int nativeGetVoiceParam(long handle, int voice, int parameter);
    // Separate concrete standard-ECI implementation; never replace Apple's
    // existing library, constructor or raw-instance ABI with OpenEVV.
    static native short[] nativeOpenEvvSynthesize(byte[] text, int[] preset, int dialect);
}
