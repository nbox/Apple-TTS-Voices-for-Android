package org.ttsresearch.localvoices

import org.junit.Assert.*
import org.junit.Test

class SimoneNaturalPhonesTest {
    private val map=(0 until 73).associate { "unused$it" to it }.toMutableMap().apply {
        listOf("*" to 2,"~" to 1,"#" to 4,"h" to 53,"$" to 5).forEach { (s,id)->
            remove("unused$id");put(s,id)
        }
    }
    @Test fun naturalHasItsOwnBosAndOnlyInterwordBoundaries() {
        assertArrayEquals(intArrayOf(2,53,5,4,53,1),SimoneNaturalPhones.encode(listOf("h-$","h"),map))
    }
    @Test fun unknownPhoneCannotBecomeCompactOrSilence() {
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { SimoneNaturalPhones.encode(listOf("unknown"),map) }
    }
    @Test fun sourcePhoneLimitIsBounded() {
        assertThrows(SimoneTextFrontend.UnsupportedText::class.java) { SimoneNaturalPhones.encode(List(64) { "h-h-h-h" },map) }
    }
    @Test fun ratePcmBudgetAllowsSlowSpeechWithoutChangingTheNeutralBound() {
        assertEquals(800,SimoneNaturalPhones.pcmFrameBudget(50))
        assertEquals(400,SimoneNaturalPhones.pcmFrameBudget(100))
        assertEquals(400,SimoneNaturalPhones.pcmFrameBudget(120))
        assertThrows(IllegalArgumentException::class.java) { SimoneNaturalPhones.pcmFrameBudget(49) }
    }

}
