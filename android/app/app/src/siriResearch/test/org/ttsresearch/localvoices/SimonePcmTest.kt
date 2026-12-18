package org.ttsresearch.localvoices

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class SimonePcmTest {
    @Test fun actualRatioAndDcVolumeArePreserved() {
        val source=ShortArray(160) { 12000 }
        val output=SimonePcm.toServiceRate(source,50)
        assertEquals(147*2,output.size)
        val buffer=ByteBuffer.wrap(output).order(ByteOrder.LITTLE_ENDIAN)
        while(buffer.hasRemaining()) assertEquals(6000,buffer.short.toInt())
        assertTrue(SimonePcm.toServiceRate(source,0).all { it.toInt()==0 })
    }
    @Test fun conversionUsesInterpolatedSourcePositionNotTruncation() {
        val source=ShortArray(160) { (it*100).toShort() }
        val buffer=ByteBuffer.wrap(SimonePcm.toServiceRate(source,100)).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(0,buffer.short.toInt())
        assertEquals(108,buffer.short.toInt()) // (100*134+200*13)/147
        assertEquals(217,buffer.short.toInt())
    }
}
