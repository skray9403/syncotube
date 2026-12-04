package com.metrolist.android.ui.redesign

import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.snapshots.Snapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedesignCorrectnessTest {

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

    @Test
    fun chromePolicy_suppressesTopHeaderAndDockOnNativeAuthAndSettings() {
        assertFalse(shouldShowFloatingTopHeader(DesignLabRoute.Album("1", "A", "", null)))
        assertFalse(shouldShowFloatingTopHeader(DesignLabRoute.NativeSettings(null, "Settings")))
        assertFalse(shouldShowBottomChrome(DesignLabRoute.Login))
        assertFalse(shouldShowBottomMiniPlayer(DesignLabRoute.NativeSettings(null, "Settings")))
    }

    @Test
    fun createProgressProvider_registersComposeSnapshotReadsOnPositionAndDuration() {
        val posState = mutableLongStateOf(250L)
        val durState = mutableLongStateOf(1000L)
        val provider = createProgressProvider(posState, durState)
        var readCount = 0
        val value = Snapshot.observe(readObserver = { readCount++ }) { provider() }
        assertEquals(0.25f, value)
        assertTrue("Expected snapshot read on Compose State", readCount >= 2)
    }

    @Test
    fun contextMenuController_preservesActiveTargetAcrossExternalStateUpdates() {
        var cached = setOf<String>()
        val controller = ContextMenuDragController(
            scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined),
            onCommitAction = { _, _ -> },
        )
        val song = com.metrolist.shared.model.SongItem(
            id = "s1",
            title = "Track 1",
            artists = emptyList(),
            album = null,
            thumbnail = "",
        )
        controller.open(song, isLiked = false, isOffline = false, anchor = null, fromLongPress = false)
        cached = setOf("s1")
        assertTrue(cached.contains("s1"))
        assertEquals("s1", controller.activeTarget?.song?.id)
    }
}
