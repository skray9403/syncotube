package com.metrolist.android.ui.redesign

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.settings.ThemeMode as SharedThemeMode

fun computeSafeProgress(positionMs: Long, durationMs: Long): Float {
    if (durationMs <= 0L) return 0f
    return (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

fun createProgressProvider(
    positionState: State<Long>,
    durationState: State<Long>,
): () -> Float = { computeSafeProgress(positionState.value, durationState.value) }

@Stable
class DesignLabPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("syncotube_lab_prefs", Context.MODE_PRIVATE)

    var activeLanguage by mutableStateOf(
        selectableDesignLanguages.firstOrNull { it.id == prefs.getString("lang_id", null) }
            ?: DesignLanguage.LITETUNE_RENDITION_I,
    )
        private set

    var themeMode by mutableStateOf(
        when (prefs.getString("theme_mode", null)) {
            "DARK", "AMOLED" -> ThemeMode.DARK
            "LIGHT" -> ThemeMode.LIGHT
            else -> when (Settings.shared.themeMode) {
                SharedThemeMode.DARK, SharedThemeMode.PURE_BLACK -> ThemeMode.DARK
                else -> ThemeMode.LIGHT
            }
        },
    )
        private set

    var longPressBarMode by mutableStateOf(
        LongPressBarMode.entries.firstOrNull { it.name == prefs.getString("lp_bar_mode", null) }
            ?: LongPressBarMode.VOLUME,
    )
        private set

    var gradientMode by mutableStateOf(
        runCatching { GradientMode.valueOf(prefs.getString("gradient_mode", null) ?: "") }.getOrNull()
            ?: if (prefs.getBoolean("static_tint", true)) GradientMode.STATIC else GradientMode.OFF,
    )
        private set

    val staticTintEnabled: Boolean get() = gradientMode != GradientMode.OFF

    var colorSource by mutableStateOf(
        runCatching { ColorSource.valueOf(prefs.getString("color_source", null) ?: "") }.getOrNull()
            ?: ColorSource.ANDROID_DYNAMIC,
    )
        private set

    var progressStyle by mutableStateOf(
        runCatching { ProgressStyle.valueOf(prefs.getString("progress_style", null) ?: "") }.getOrNull()
            ?: ProgressStyle.REGULAR,
    )
        private set

    var playerArtworkStyle by mutableStateOf(
        runCatching { PlayerArtworkStyle.valueOf(prefs.getString("artwork_style", null) ?: "") }.getOrNull()
            ?: PlayerArtworkStyle.LITETUNE_FULLSCREEN,
    )
        private set

    var lyricsBackgroundStyle by mutableStateOf(
        runCatching { LyricsBackgroundStyle.valueOf(prefs.getString("lyrics_background", null) ?: "") }.getOrNull()
            ?: LyricsBackgroundStyle.STATIC_GRADIENT,
    )
        private set

    var lyricsTextStyle by mutableStateOf(
        runCatching { LyricsTextStyle.valueOf(prefs.getString("lyrics_text", null) ?: "") }.getOrNull()
            ?: LyricsTextStyle.SHINY_SWEEP,
    )
        private set

    var featherTopBarEnabled by mutableStateOf(prefs.getBoolean("feather_top_bar", true))
        private set

    var clockFlipEnabled by mutableStateOf(prefs.getBoolean("clock_flip", true))
        private set

    var seedIndex by mutableIntStateOf(prefs.getInt("seed_index", 0))
        private set

    fun selectLanguage(lang: DesignLanguage) {
        if (lang !in selectableDesignLanguages) return
        activeLanguage = lang
        prefs.edit().putString("lang_id", lang.id).apply()
    }

    fun selectThemeMode(mode: ThemeMode) {
        themeMode = mode
        prefs.edit().putString("theme_mode", mode.name).apply()
        Settings.shared.themeMode = when (mode) {
            ThemeMode.LIGHT -> SharedThemeMode.LIGHT
            ThemeMode.DARK -> SharedThemeMode.DARK
        }
    }

    fun selectLongPressBarMode(mode: LongPressBarMode) {
        longPressBarMode = mode
        prefs.edit().putString("lp_bar_mode", mode.name).apply()
    }

    fun selectGradientMode(mode: GradientMode) {
        gradientMode = mode
        prefs.edit().putString("gradient_mode", mode.name).putBoolean("static_tint", mode != GradientMode.OFF).apply()
    }

    fun selectColorSource(source: ColorSource) {
        colorSource = source
        prefs.edit().putString("color_source", source.name).apply()
    }

    fun selectProgressStyle(style: ProgressStyle) {
        progressStyle = style
        prefs.edit().putString("progress_style", style.name).apply()
    }

    fun selectPlayerArtworkStyle(style: PlayerArtworkStyle) {
        playerArtworkStyle = style
        prefs.edit().putString("artwork_style", style.name).apply()
    }

    fun selectLyricsBackgroundStyle(style: LyricsBackgroundStyle) {
        lyricsBackgroundStyle = style
        prefs.edit().putString("lyrics_background", style.name).apply()
    }

    fun selectLyricsTextStyle(style: LyricsTextStyle) {
        lyricsTextStyle = style
        prefs.edit().putString("lyrics_text", style.name).apply()
    }

    fun updateFeatherTopBarEnabled(enabled: Boolean) {
        featherTopBarEnabled = enabled
        prefs.edit().putBoolean("feather_top_bar", enabled).apply()
    }

    fun updateClockFlipEnabled(enabled: Boolean) {
        clockFlipEnabled = enabled
        prefs.edit().putBoolean("clock_flip", enabled).apply()
    }

    fun selectSeed(index: Int) {
        seedIndex = index
        prefs.edit().putInt("seed_index", index).apply()
    }
}

@Composable
fun rememberDesignLabPreferences(): DesignLabPreferences {
    val context = LocalContext.current.applicationContext
    return remember(context) { DesignLabPreferences(context) }
}
