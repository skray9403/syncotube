package com.metrolist.android.playback

import com.metrolist.shared.model.ArtistTiny
import com.metrolist.shared.model.SongItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadQueueStateTransitionTest {
    private fun sampleSong(id: String) =
        SongItem(
            id = id,
            title = "Track $id",
            thumbnail = null,
            artists = listOf(ArtistTiny(id = "a_$id", name = "Artist $id")),
            album = null,
        )

    @Test
    fun mergeDownloadQueue_preventsDuplicateRunnableEntries() {
        val song = sampleSong("s1")
        val existing = listOf(DownloadRequest(song = song, state = DownloadQueueState.QUEUED, enqueuedAt = 100L))
        val merged = mergeDownloadQueue(existing, listOf(song), enqueuedAt = 200L)
        assertEquals(1, merged.size)
        assertEquals(100L, merged.single().enqueuedAt)
    }

    @Test
    fun pauseResumeAndCancel_transitionQueueStatesAccurately() {
        val song = sampleSong("s2")
        val initial = listOf(DownloadRequest(song = song, state = DownloadQueueState.RUNNING, enqueuedAt = 100L))

        val paused = changeDownloadQueueState(initial, songId = "s2", target = DownloadQueueState.PAUSED)
        assertEquals(DownloadQueueState.PAUSED, paused.single().state)
        assertTrue(isDownloadQueuePaused(paused))

        val resumed = changeDownloadQueueState(paused, songId = "s2", target = DownloadQueueState.QUEUED)
        assertEquals(DownloadQueueState.QUEUED, resumed.single().state)
        assertFalse(isDownloadQueuePaused(resumed))

        val cancelled = cancelDownloadQueue(resumed, song = song)
        assertEquals(DownloadQueueState.CANCELLED, cancelled.single().state)
    }

    @Test
    fun retryFailed_resetsFailedRequestBackToQueued() {
        val song = sampleSong("s3")
        val failed =
            listOf(
                DownloadRequest(
                    song = song,
                    state = DownloadQueueState.FAILED,
                    enqueuedAt = 100L,
                    lastError = "Network timeout",
                ),
            )
        val retried = retryDownloadQueue(failed, songId = "s3")
        assertEquals(DownloadQueueState.QUEUED, retried.single().state)
        assertNull(retried.single().lastError)
    }

    @Test
    fun completionSummary_reportsCompletedAndFailedOnlyWhenBatchIsTerminal() {
        val s1 = sampleSong("c1")
        val s2 = sampleSong("c2")
        val running =
            listOf(
                DownloadRequest(s1, DownloadQueueState.COMPLETED, 1L),
                DownloadRequest(s2, DownloadQueueState.RUNNING, 2L),
            )
        assertNull(downloadCompletionSummary(running))

        val terminal =
            listOf(
                DownloadRequest(s1, DownloadQueueState.COMPLETED, 1L),
                DownloadRequest(s2, DownloadQueueState.FAILED, 2L),
            )
        assertEquals(1 to 1, downloadCompletionSummary(terminal))
    }

    @Test
    fun downloadFailureCode_classifiesStorageAndSecurityErrors() {
        assertEquals(
            DownloadFailureCode.STORAGE_FULL,
            downloadFailureCode(InsufficientAudioStorageException()),
        )
        assertEquals(
            DownloadFailureCode.STORAGE_ACCESS,
            downloadFailureCode(SecurityException("denied")),
        )
    }
}
