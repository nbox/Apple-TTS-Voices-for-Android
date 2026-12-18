package org.ttsresearch.localvoices

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class TaraPcmTest {
    @Test fun source20kActuallyResamplesToService22050AndAppliesVolume() {
        val bytes=SimonePcm.toServiceRate(ShortArray(400) { 1000 },50,20000)
        assertEquals(441*2,bytes.size)
        val buffer=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        while(buffer.hasRemaining()) assertEquals(500,buffer.short.toInt())
    }
    @Test fun source20kInterpolationDoesNotJustRelabelSamples() {
        val bytes=SimonePcm.toServiceRate(shortArrayOf(0,1000,2000,3000),100,20000)
        val buffer=ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertArrayEquals(shortArrayOf(0,907,1814,2721),ShortArray(bytes.size/2) { buffer.short })
    }
}
