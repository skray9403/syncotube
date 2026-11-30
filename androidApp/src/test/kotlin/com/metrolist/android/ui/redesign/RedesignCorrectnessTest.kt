package com.metrolist.android.ui.redesign

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RedesignCorrectnessTest {

    @Test
    fun mechanicalSlotKeys_keepRightAlignedDigitSlotsStableAcrossLengthChange() {
        val before = mechanicalSlotKeys("9:59")
        val after = mechanicalSlotKeys("10:00")
        // Rightmost 4 slots (indices 3, 2, 1, 0) stay aligned to the same keys across 9:59 -> 10:00
        assertEquals(listOf(3, 2, 1, 0), before.map { it.first })
        assertEquals(listOf(4, 3, 2, 1, 0), after.map { it.first })
        assertEquals(':', before.first { it.first == 2 }.second)
        assertEquals(':', after.first { it.first == 2 }.second)
    }

    @Test
    fun dockSpec_hidesDockAndMiniPlayerOnPlayerAndLyrics() {
        val playerSpec = redesignDockSpecFor(RedesignRoute.Player)
        val lyricsSpec = redesignDockSpecFor(RedesignRoute.Lyrics)
        assertEquals(RedesignDockMode.Hidden, playerSpec.mode)
        assertFalse(playerSpec.showMini)
        assertEquals(RedesignDockMode.Hidden, lyricsSpec.mode)
        assertFalse(lyricsSpec.showMini)
    }
}
