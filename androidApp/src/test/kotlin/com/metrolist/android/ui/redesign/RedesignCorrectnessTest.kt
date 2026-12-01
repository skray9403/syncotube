package com.metrolist.android.ui.redesign

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedesignCorrectnessTest {

    @Test
    fun mechanicalCells_andStagger_preserveGraphemesAndCapAt72ms() {
        val cells = mechanicalCells("Hello")
        assertEquals(listOf("H", "e", "l", "l", "o"), cells)
        assertEquals(0, mechanicalStagger(0))
        assertEquals(18, mechanicalStagger(1))
        assertEquals(72, mechanicalStagger(10))
    }

    @Test
    fun mechanicalSlotKeys_keepRightAlignedSlotsStableAcrossLengthChange() {
        val before = mechanicalSlotKeys("9:59")
        val after = mechanicalSlotKeys("10:00")
        assertEquals(listOf(3, 2, 1, 0), before.map { it.first })
        assertEquals(listOf(4, 3, 2, 1, 0), after.map { it.first })
        assertEquals(':', before.first { it.first == 2 }.second)
        assertEquals(':', after.first { it.first == 2 }.second)
    }

    @Test
    fun dockSpec_hidesDockAndMiniPlayerOnPlayerAndLyrics_andSupportsSettingsSearch() {
        val playerSpec = redesignDockSpecFor(RedesignRoute.Player)
        val lyricsSpec = redesignDockSpecFor(RedesignRoute.Lyrics)
        assertEquals(RedesignDockMode.Hidden, playerSpec.mode)
        assertFalse(playerSpec.showMini)
        assertEquals(RedesignDockMode.Hidden, lyricsSpec.mode)
        assertFalse(lyricsSpec.showMini)

        val settingsSpec = redesignDockSpecFor(RedesignRoute.Settings, settingsSearchActive = false)
        val settingsSearchSpec = redesignDockSpecFor(RedesignRoute.Settings, settingsSearchActive = true)
        assertEquals(RedesignDockMode.Settings, settingsSpec.mode)
        assertEquals(RedesignDockMode.SettingsSearch, settingsSearchSpec.mode)
    }

    @Test
    fun responsiveCapsuleWidth_preserves60dpFabAnd10dpGapOnNarrowScreens() {
        assertEquals(280.dp, computeResponsiveCapsuleWidth(380f))
        assertEquals(218.dp, computeResponsiveCapsuleWidth(288f))
        assertTrue(computeResponsiveCapsuleWidth(240f) >= 180.dp)
    }

    @Test
    fun filterSettingsGroups_filtersByTitleAndSubtitle() {
        val groups = listOf(
            "Experience" to listOf("Appearance" to "Theme, Pure Black", "Lyrics" to "Synced providers"),
            "System" to listOf("About" to "Version info"),
        )
        val res = filterSettingsGroups(groups, "pure black")
        assertEquals(1, res.size)
        assertEquals("Appearance", res.first().second.first().first)
    }

    @Test
    fun selectableDesignLanguages_containsOnlyMinimalThreePresets() {
        assertEquals(
            listOf(DesignLanguage.LITETUNE_RENDITION_I, DesignLanguage.SOMA_UI, DesignLanguage.BOP_UI),
            selectableDesignLanguages,
        )
    }

    @Test
    fun computeSafeProgress_handlesZeroDurationAndClamps() {
        assertEquals(0f, computeSafeProgress(5000L, 0L))
        assertEquals(0f, computeSafeProgress(-100L, 1000L))
        assertEquals(1f, computeSafeProgress(2000L, 1000L))
        assertEquals(0.5f, computeSafeProgress(500L, 1000L))
    }

    @Test
    fun compatibleSomaMotions_restrictsTurntableAndVinylMotions() {
        assertFalse(SomaArtworkMotion.NEEDLE_DROP in compatibleSomaMotions(SomaArtworkPresentation.ALBUM_SLEEVE))
        assertFalse(SomaArtworkMotion.VINYL_ROTATION in compatibleSomaMotions(SomaArtworkPresentation.FULL_BLEED))
        assertTrue(SomaArtworkMotion.VINYL_ROTATION in compatibleSomaMotions(SomaArtworkPresentation.VINYL))
        assertTrue(SomaArtworkMotion.MECHANICAL in compatibleSomaMotions(SomaArtworkPresentation.TURNTABLE))
    }

    @Test
    fun resolveSomaArtwork_handlesEmptyAlbumsAndMissingSongSafely() {
        val cfg = SomaPlayerVisualConfig(source = SomaArtworkSource.SELECTED_ALBUM, selectedAlbumId = "missing")
        val desc = resolveSomaArtwork(song = null, albums = emptyList(), config = cfg)
        assertEquals("No track", desc.title)
        assertEquals(null, desc.imageUrl)
    }

    @Test
    fun computeHysteresisTab_respectsDeadZoneBeforeSwitching() {
        assertEquals(0, computeHysteresisTab(u = 1.10f, currentTab = 0))
        assertEquals(1, computeHysteresisTab(u = 1.15f, currentTab = 0))
        assertEquals(1, computeHysteresisTab(u = 0.90f, currentTab = 1))
        assertEquals(0, computeHysteresisTab(u = 0.85f, currentTab = 1))
    }
}
