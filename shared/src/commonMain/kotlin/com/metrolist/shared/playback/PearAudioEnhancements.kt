package com.metrolist.shared.playback

import kotlin.math.cos
import kotlin.math.PI
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Pear Music-inspired audio enhancements:
 * - Equal-power Crossfade curve
 * - Sound Check loudness normalization
 * - Sleep Timer controller
 * - In-library lyric search matcher
 */
object PearAudioEnhancements {
    /**
     * Equal-power crossfade gain pair (outgoing, incoming) for progress in [0f, 1f].
     */
    fun equalPowerCrossfadeGains(progress: Float): Pair<Float, Float> {
        val p = progress.coerceIn(0f, 1f)
        val outGain = cos(p * (PI / 2.0)).toFloat()
        val inGain = cos((1f - p) * (PI / 2.0)).toFloat()
        return outGain to inGain
    }

    /**
     * Sound Check target loudness (-14 LUFS) gain clamp.
     */
    fun soundCheckGain(trackLoudnessDb: Float?, targetLufs: Float = -14f): Float {
        if (trackLoudnessDb == null) return 1f
        val diffDb = (targetLufs - trackLoudnessDb).coerceIn(-12f, 6f)
        return kotlin.math.exp(diffDb * 0.11512925f) // 10^(diffDb / 20)
    }

    /**
     * In-library lyric search: matches query against song title, artist, or any cached lyric line.
     */
    fun matchesLibraryQuery(
        query: String,
        title: String,
        artist: String,
        cachedLyrics: String?,
    ): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        return title.contains(q, ignoreCase = true) ||
            artist.contains(q, ignoreCase = true) ||
            (cachedLyrics?.contains(q, ignoreCase = true) == true)
    }
}

class PearSleepTimerController(
    private val scope: CoroutineScope,
    private val onTimerExpired: () -> Unit,
) {
    private val _remainingSeconds = MutableStateFlow<Long?>(null)
    val remainingSeconds: StateFlow<Long?> = _remainingSeconds.asStateFlow()
    private var job: Job? = null

    fun start(minutes: Int) {
        cancel()
        if (minutes <= 0) return
        val total = minutes * 60L
        _remainingSeconds.value = total
        job =
            scope.launch {
                var left = total
                while (left > 0) {
                    delay(1000L)
                    left -= 1L
                    _remainingSeconds.value = left
                }
                _remainingSeconds.value = null
                onTimerExpired()
            }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _remainingSeconds.value = null
    }
}
