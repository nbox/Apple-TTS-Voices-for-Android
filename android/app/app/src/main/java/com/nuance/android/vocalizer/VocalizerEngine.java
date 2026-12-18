package com.nuance.android.vocalizer;

import android.os.ParcelFileDescriptor;
import android.util.Log;
import com.nuance.android.vocalizer.internal.VocalizerFileInfo;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** New minimal adapter. Names/signatures match observed JNI ABI, not copied wrapper logic.
 * All native lifecycle/synthesis calls are serialized by our Kotlin backend.
 * Cancellation uses the PCM callback, not concurrent native lifecycle calls.
 */
public final class VocalizerEngine implements AutoCloseable {
    static { System.loadLibrary("NuanceVocalizer"); }
    private long mNativeEnginePtr;
    private final Map<String, File> data;
    private final Map<Integer, ParcelFileDescriptor> descriptors = new HashMap<>();
    private volatile Sink sink;
    private boolean initialized;
    public interface Sink { boolean accept(short[] pcm); }

    public VocalizerEngine(Map<String, File> data) { this.data = new HashMap<>(data); createNativeEngine(); }
    public boolean initialize(String headers) {
        initialized = initializeNative(headers);
        if (initialized) { setEnableMarks(false); setAudioBufferSize(4096); setTextFormat(0); setTextMode(1); setReadMode(1); setWaitFactor(1); }
        return initialized;
    }
    public VocalizerVoice[] voices() { return getAvailableVoiceListNative(); }
    public boolean load(VocalizerVoice voice) { return loadVoiceNative(voice); }
    public void speak(String text, Sink sink) { this.sink = sink; try { speakNative(text); } finally { this.sink = null; } }
    public void stop() { if (mNativeEnginePtr != 0) stopSpeechNative(); }
    public void parameters(int rate, int pitch, int volume) { setRate(rate); setPitch(pitch); setVolume(volume); }
    private synchronized VocalizerFileInfo openAssetFile(String name) {
        File file = data.get(name);
        if (file == null) { Log.w("LocalVoicesABI", "missing asset: " + name); return null; }
        try {
            ParcelFileDescriptor fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
            VocalizerFileInfo record = new VocalizerFileInfo();
            record.descriptor = fd.getFd(); record.startOffset = 0; record.length = file.length();
            descriptors.put(record.descriptor, fd);
            Log.d("LocalVoicesABI", "open " + name + " bytes=" + record.length);
            return record;
        } catch (IOException e) { Log.e("LocalVoicesABI", "open failed " + name, e); return null; }
    }
    private synchronized void closeAssetFile(int descriptor) {
        ParcelFileDescriptor fd = descriptors.remove(descriptor);
        if (fd != null) try { fd.close(); } catch (IOException e) { Log.w("LocalVoicesABI", "close", e); }
    }
    private boolean audioSamplesReceived(short[] pcm) { Sink target = sink; return target != null && target.accept(pcm); }
    private void speechMarksReceived(VocalizerSpeechMark[] marks) { /* marks disabled, no promised word offsets */ }
    public void close() {
        if (mNativeEnginePtr == 0) return;
        if (initialized) releaseNative();
        destroyNativeEngine(); mNativeEnginePtr = 0; initialized = false;
        synchronized (this) { for (int fd : descriptors.keySet().toArray(new Integer[0])) closeAssetFile(fd); }
    }
    private native void createNativeEngine();
    private native void destroyNativeEngine();
    private native boolean initializeNative(String headers);
    private native void releaseNative();
    private native VocalizerVoice[] getAvailableVoiceListNative();
    private native boolean loadVoiceNative(VocalizerVoice voice);
    private native void speakNative(String text);
    private native void stopSpeechNative();
    private native boolean setAudioBufferSize(int bytes);
    private native void setEnableMarks(boolean enabled);
    private native void setPitch(int value);
    private native void setRate(int value);
    private native void setReadMode(int value);
    private native void setTextFormat(int value);
    private native void setTextMode(int value);
    private native void setVolume(int value);
    private native void setWaitFactor(int value);
}
