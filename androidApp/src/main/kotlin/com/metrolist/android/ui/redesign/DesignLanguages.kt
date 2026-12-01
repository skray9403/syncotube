package com.metrolist.android.ui.redesign

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
}

enum class GradientMode(val label: String) {
    OFF("Off"),
    STATIC("Static"),
    MOTION("Motion"),
}

enum class ColorSource(val label: String) {
    ANDROID_DYNAMIC("Android Dynamic"),
    ALBUM_ART("Album Art"),
    DYNAMIC_WITH_ALBUM_MINIPLAYER("Dynamic + Album Mini-player"),
}

enum class ProgressStyle(val label: String) {
    REGULAR("Regular Line"),
    MIDNIGHT_GLASS("Midnight Glass"),
    BOP_SIMPLE("BOP Simple"),
}

enum class PlayerArtworkStyle(val label: String) {
    LITETUNE_FULLSCREEN("LiteTune Fullscreen"),
    SOMA_TURNTABLE("SOMA Turntable"),
    CLOCK_WAVY("Clock Wavy"),
    BOP_CASSETTE("BOP Cassette"),
    MONOLITH_MINIMAL("Monolith Minimal"),
}

enum class LyricsBackgroundStyle(val label: String) {
    SOLID_ACCENT("Solid Accent"),
    STATIC_GRADIENT("Static Gradient"),
    MOTION_GRADIENT("Motion Gradient"),
    BOP_DOT_GRID("BOP Dot Grid"),
}

enum class LyricsTextStyle(val label: String) {
    MONOCHROME("Monochrome"),
    KINETIC_ACCENT("Kinetic Accent"),
    SHINY_SWEEP("Shiny Sweep"),
    HIGH_CONTRAST("High Contrast"),
}

val selectableDesignLanguages = listOf(
    DesignLanguage.LITETUNE_RENDITION_I,
    DesignLanguage.SOMA_UI,
    DesignLanguage.BOP_UI,
)

enum class LongPressBarMode(val label: String) {
    VOLUME("Volume Bar"),
    PROGRESS("Progress Bar"),
}

enum class DockStyle {
    ZERO_SUM_MORPHING,
    SOMA_HARDWARE_DECK,
    CLOCK_DETACHED_FAB,
    BOP_KEYCAP_DOCK,
}

enum class PlayerChoreography {
    LITETUNE_RENDITION_I,
    SOMA_TURNTABLE,
    CLOCK_WAVY_WINDER,
    M3E_PLAY_SHAPE_RECOIL,
    BOP_VINYL_KEYCAP,
    MONOLITH_SWISS_DECK,
    EDITORIAL_GALLERY,
}

enum class RowGrammar {
    GROUPED_PILL_ROWS,
    SWISS_NUMBERED_LED,
    CLOCK_FULL_PILL_64,
    EDITORIAL_HAIRLINE,
    BOP_3D_KEYCAP,
}

enum class PressFeel {
    ELASTIC_SCALE,
    MECHANICAL_DETENT,
    KEYCAP_DEPRESS_4DP,
    INK_WIPE,
}

enum class DesignLanguage(
    val id: String,
    val displayName: String,
    val shortName: String,
    val tagline: String,
    val motionSummary: String,
    val dockStyle: DockStyle,
    val playerChoreography: PlayerChoreography,
    val rowGrammar: RowGrammar,
    val pressFeel: PressFeel,
    val usesRollingText: Boolean = true,
    val usesFloatingMorphBarOnPlayer: Boolean = true,
) {
    LITETUNE_RENDITION_I(
        id = "litetune_r1",
        displayName = "LiteTune Editorial I",
        shortName = "LiteTune",
        tagline = "3-col Your Music grid, static album gradient, seamless art fade & Apple-style seekbar/lyrics",
        motionSummary = "M3E Expressive morph + swipe expand/contract + full-rail drag",
        dockStyle = DockStyle.ZERO_SUM_MORPHING,
        playerChoreography = PlayerChoreography.LITETUNE_RENDITION_I,
        rowGrammar = RowGrammar.GROUPED_PILL_ROWS,
        pressFeel = PressFeel.ELASTIC_SCALE,
        usesRollingText = true,
        usesFloatingMorphBarOnPlayer = true,
    ),
    SOMA_UI(
        id = "soma_ui",
        displayName = "SOMA UI",
        shortName = "SOMA",
        tagline = "Edge-to-edge matte hardware deck, subtle album tint, 33⅓ rpm turntable & 24-tick haptic scrubber",
        motionSummary = "Mechanical detent spring (0.78f / 680f) + hardware controls",
        dockStyle = DockStyle.SOMA_HARDWARE_DECK,
        playerChoreography = PlayerChoreography.SOMA_TURNTABLE,
        rowGrammar = RowGrammar.SWISS_NUMBERED_LED,
        pressFeel = PressFeel.MECHANICAL_DETENT,
        usesRollingText = true,
        usesFloatingMorphBarOnPlayer = false,
    ),
    MATERIAL_CLOCK(
        id = "material_clock",
        displayName = "Material Clock 1:1",
        shortName = "Clock",
        tagline = "Rotated M3E roles, detached search FAB, 12-lobe ring & Winder scrubber",
        motionSummary = "Expressive spatial spring (0.68f / 420f) + 110ms FAB morph",
        dockStyle = DockStyle.CLOCK_DETACHED_FAB,
        playerChoreography = PlayerChoreography.CLOCK_WAVY_WINDER,
        rowGrammar = RowGrammar.CLOCK_FULL_PILL_64,
        pressFeel = PressFeel.ELASTIC_SCALE,
        usesRollingText = true,
        usesFloatingMorphBarOnPlayer = true,
    ),
    M3E_PLAY(
        id = "m3e_play",
        displayName = "M3E Play",
        shortName = "M3E Play",
        tagline = "Playful Monet shape-morphing (12-Cookie/Clover/Burst), wavy scrubber & confetti burst",
        motionSummary = "Playful+ overshoot spring (0.52f / 320f), clean crossfade text",
        dockStyle = DockStyle.ZERO_SUM_MORPHING,
        playerChoreography = PlayerChoreography.M3E_PLAY_SHAPE_RECOIL,
        rowGrammar = RowGrammar.GROUPED_PILL_ROWS,
        pressFeel = PressFeel.ELASTIC_SCALE,
        usesRollingText = false,
        usesFloatingMorphBarOnPlayer = true,
    ),
    BOP_UI(
        id = "bop_ui",
        displayName = "BOP! UI",
        shortName = "BOP!",
        tagline = "Pocket-synth dot-grid, 3D extruded keycaps, peeking vinyl, zero-blur lyrics & paper-stack motion",
        motionSummary = "Paper-moving sheet slides + 4dp keycap depression (0.45f / 360f)",
        dockStyle = DockStyle.BOP_KEYCAP_DOCK,
        playerChoreography = PlayerChoreography.BOP_VINYL_KEYCAP,
        rowGrammar = RowGrammar.BOP_3D_KEYCAP,
        pressFeel = PressFeel.KEYCAP_DEPRESS_4DP,
        usesRollingText = true,
        usesFloatingMorphBarOnPlayer = false,
    ),
    MONOLITH_SWISS(
        id = "monolith_swiss",
        displayName = "Monolith Swiss",
        shortName = "Monolith",
        tagline = "Matte Swiss hardware grid, numbered 01/02/03 LED rows, machined morphing dock & crisp lyrics",
        motionSummary = "Zero-bounce machined spring (0.95f / 920f)",
        dockStyle = DockStyle.ZERO_SUM_MORPHING,
        playerChoreography = PlayerChoreography.MONOLITH_SWISS_DECK,
        rowGrammar = RowGrammar.SWISS_NUMBERED_LED,
        pressFeel = PressFeel.MECHANICAL_DETENT,
        usesRollingText = true,
        usesFloatingMorphBarOnPlayer = true,
    ),
    KINETIC_EDITORIAL(
        id = "kinetic_editorial",
        displayName = "Kinetic Editorial",
        shortName = "Editorial",
        tagline = "Gallery paper, inverted solid-ink dock, serif display headings & hairline index lists",
        motionSummary = "Architectural ease-out (180ms / 320ms) + ink contrast",
        dockStyle = DockStyle.ZERO_SUM_MORPHING,
        playerChoreography = PlayerChoreography.EDITORIAL_GALLERY,
        rowGrammar = RowGrammar.EDITORIAL_HAIRLINE,
        pressFeel = PressFeel.INK_WIPE,
        usesRollingText = true,
        usesFloatingMorphBarOnPlayer = true,
    ),
}

@Immutable
data class LanguageTokens(
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val surfaceHighest: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val onBackground: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val dockContainer: Color,
    val dockOnContainer: Color,
    val dockActiveChip: Color,
    val dockOnActiveChip: Color,
    val dockRightCapsule: Color,
    val dockOnRightCapsule: Color,
    val cardRadius: Dp,
    val dockRadius: Dp,
    val borderWidth: Dp,
    val keycapOffset: Dp = 0.dp,
    val useSerifDisplay: Boolean = false,
    val useMonoIndices: Boolean = false,
    val isDotGridCanvas: Boolean = false,
    val isDark: Boolean = false,
)

@Immutable
data class LanguageMotionProfile(
    val spatialDamping: Float,
    val spatialStiffness: Float,
    val pressScale: Float,
    val pressTranslateY: Dp,
    val pressDownMs: Int,
    val durationMs: Int,
    val easing: Easing,
    val usePaperMotion: Boolean,
    val useTweenOnly: Boolean,
) {
    fun <T> fastSpatial(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.80f, stiffness = 760f)
    fun <T> spatialSpring(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.88f, stiffness = 420f)
    fun <T> largeSurfaceSpring(): FiniteAnimationSpec<T> = spring(dampingRatio = 1.0f, stiffness = 320f)
    fun <T> fastEffects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1.0f, stiffness = 3800f)
    fun <T> defaultEffects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1.0f, stiffness = 1600f)
    fun <T> slowEffects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1.0f, stiffness = 800f)
}

fun motionProfileFor(language: DesignLanguage): LanguageMotionProfile = when (language) {
    DesignLanguage.BOP_UI -> LanguageMotionProfile(0.84f, 420f, 0.97f, 4.dp, 50, 180, CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f), true, false)
    DesignLanguage.SOMA_UI -> LanguageMotionProfile(0.88f, 520f, 0.97f, 2.dp, 45, 170, CubicBezierEasing(0.2f, 0.9f, 0.3f, 1f), false, false)
    else -> LanguageMotionProfile(0.88f, 460f, 0.97f, 0.dp, 65, 210, CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f), false, false)
}

fun tokensFor(
    language: DesignLanguage,
    themeMode: ThemeMode,
    seedIndex: Int = 0,
): LanguageTokens {
    val isDark = themeMode != ThemeMode.LIGHT

    return when (language) {
        DesignLanguage.LITETUNE_RENDITION_I -> {
            val worlds = listOf(
                Triple(Color(0xFFF6F1FA), Color(0xFF5D4698), Color(0xFFE7DDF8)),
                Triple(Color(0xFFF7F1E8), Color(0xFF8C5332), Color(0xFFF3DEC8)),
                Triple(Color(0xFFF4ECFA), Color(0xFFB83280), Color(0xFFFBD9EA)),
            )
            val (bgL, priL, actL) = worlds[seedIndex.coerceAtLeast(0) % worlds.size]
            if (!isDark) LanguageTokens(
                background = bgL, surface = Color(0xFFFFFFFF), surfaceHigh = Color(0xFFECE4F5), surfaceHighest = Color(0xFFE0D5EE),
                primary = priL, onPrimary = Color.White, primaryContainer = actL, onPrimaryContainer = Color(0xFF1E1436),
                secondary = Color(0xFF695B7A), secondaryContainer = Color(0xFFEDE4F7), onSecondaryContainer = Color(0xFF261C34),
                tertiary = Color(0xFF9C4D6F), tertiaryContainer = Color(0xFFFADCE7), onTertiaryContainer = Color(0xFF3B0E24),
                onBackground = Color(0xFF1B1624), onSurface = Color(0xFF1B1624), onSurfaceVariant = Color(0xFF625772), outline = Color(0x1C1B1624),
                dockContainer = Color(0xFFF9F6FD), dockOnContainer = Color(0xFF1B1624), dockActiveChip = actL, dockOnActiveChip = priL,
                dockRightCapsule = Color(0xFFFFFFFF), dockOnRightCapsule = Color(0xFF1B1624),
                cardRadius = 24.dp, dockRadius = 28.dp, borderWidth = 0.dp, useSerifDisplay = false, isDark = false,
            ) else LanguageTokens(
                background = Color(0xFF13101A), surface = Color(0xFF1D1827), surfaceHigh = Color(0xFF282136), surfaceHighest = Color(0xFF342B45),
                primary = Color(0xFFD5BEFF), onPrimary = Color(0xFF2B1354), primaryContainer = Color(0xFF472C7A), onPrimaryContainer = Color(0xFFF2E9FF),
                secondary = Color(0xFFCBC0DC), secondaryContainer = Color(0xFF3B324B), onSecondaryContainer = Color(0xFFEDE4F7),
                tertiary = Color(0xFFF5B2CC), tertiaryContainer = Color(0xFF5A253C), onTertiaryContainer = Color(0xFFFFD8E7),
                onBackground = Color(0xFFF2ECF8), onSurface = Color(0xFFF2ECF8), onSurfaceVariant = Color(0xFFC3B8D2), outline = Color(0x26FFFFFF),
                dockContainer = Color(0xFF23192F), dockOnContainer = Color(0xFFF9EEF4), dockActiveChip = Color(0xFFD5BEFF), dockOnActiveChip = Color(0xFF23192F),
                dockRightCapsule = Color(0xFF36274B), dockOnRightCapsule = Color(0xFFF0E6FF),
                cardRadius = 24.dp, dockRadius = 28.dp, borderWidth = 0.dp, useSerifDisplay = false, isDark = true,
            )
        }

        DesignLanguage.SOMA_UI -> {
            val somaAccents = listOf(Color(0xFFE84A27), Color(0xFF15803D), Color(0xFF1D4ED8), Color(0xFF7E22CE))
            val accent = somaAccents[seedIndex.coerceAtLeast(0) % somaAccents.size]
            if (!isDark) LanguageTokens(
                background = Color(0xFFEAE8E3), surface = Color(0xFFF8F7F4), surfaceHigh = Color(0xFFDFDDD6), surfaceHighest = Color(0xFFD5D2C9),
                primary = accent, onPrimary = Color.White, primaryContainer = Color(0xFFF7E1DB), onPrimaryContainer = Color(0xFF171715),
                secondary = Color(0xFF575650), secondaryContainer = Color(0xFFE4D8CC), onSecondaryContainer = Color(0xFF171715),
                tertiary = Color(0xFF171715), tertiaryContainer = Color(0xFFD4E2DA), onTertiaryContainer = Color(0xFF171715),
                onBackground = Color(0xFF171715), onSurface = Color(0xFF171715), onSurfaceVariant = Color(0xFF575650), outline = Color(0x24171715),
                dockContainer = Color(0xFFF8F7F4), dockOnContainer = Color(0xFF171715), dockActiveChip = Color(0xFF171715), dockOnActiveChip = Color(0xFFF8F7F4),
                dockRightCapsule = Color(0xFFDFDDD6), dockOnRightCapsule = Color(0xFF171715),
                cardRadius = 12.dp, dockRadius = 8.dp, borderWidth = 1.dp, useMonoIndices = true, isDark = false,
            ) else LanguageTokens(
                background = Color(0xFF141413), surface = Color(0xFF1E1E1C), surfaceHigh = Color(0xFF262623), surfaceHighest = Color(0xFF30302C),
                primary = Color(0xFFFF5D38), onPrimary = Color(0xFF141413), primaryContainer = Color(0xFF3C2019), onPrimaryContainer = Color(0xFFFFD8CE),
                secondary = Color(0xFFA8A59B), secondaryContainer = Color(0xFF2D2C28), onSecondaryContainer = Color(0xFFECEAE4),
                tertiary = Color(0xFF8BE2B0), tertiaryContainer = Color(0xFF1E3328), onTertiaryContainer = Color(0xFFD4F5E2),
                onBackground = Color(0xFFF2F0EA), onSurface = Color(0xFFF2F0EA), onSurfaceVariant = Color(0xFFA5A298), outline = Color(0x26FFFFFF),
                dockContainer = Color(0xFF1E1E1C), dockOnContainer = Color(0xFFF2F0EA), dockActiveChip = Color(0xFFFF5D38), dockOnActiveChip = Color(0xFF141413),
                dockRightCapsule = Color(0xFF262623), dockOnRightCapsule = Color(0xFFF2F0EA),
                cardRadius = 12.dp, dockRadius = 8.dp, borderWidth = 1.dp, useMonoIndices = true, isDark = true,
            )
        }

        DesignLanguage.MATERIAL_CLOCK -> {
            val seeds = listOf(
                Triple(Color(0xFF6750A4), Color(0xFFEADDFF), Color(0xFFFFD8E4)),
                Triple(Color(0xFF436900), Color(0xFFC3F084), Color(0xFFBCECE0)),
                Triple(Color(0xFF0061A4), Color(0xFFD1E4FF), Color(0xFFEBDDF7)),
                Triple(Color(0xFF9C4221), Color(0xFFFFDBD0), Color(0xFFDDE6BE)),
            )
            val (pLight, pcLight, tcLight) = seeds[seedIndex.coerceAtLeast(0) % seeds.size]
            if (!isDark) LanguageTokens(
                background = Color(0xFFFDF8FF), surface = Color(0xFFF7F2FA), surfaceHigh = Color(0xFFECE6F0), surfaceHighest = Color(0xFFE6E0E9),
                primary = pLight, onPrimary = Color.White, primaryContainer = pcLight, onPrimaryContainer = Color(0xFF1D1B20),
                secondary = Color(0xFF625B71), secondaryContainer = Color(0xFFE8DEF8), onSecondaryContainer = Color(0xFF1D192B),
                tertiary = Color(0xFF7D5260), tertiaryContainer = tcLight, onTertiaryContainer = Color(0xFF31111D),
                onBackground = Color(0xFF1D1B20), onSurface = Color(0xFF1D1B20), onSurfaceVariant = Color(0xFF49454F), outline = Color(0x1F1D1B20),
                dockContainer = pcLight, dockOnContainer = Color(0xFF1D1B20), dockActiveChip = Color(0xFFF7F2FA), dockOnActiveChip = Color(0xFF1D1B20),
                dockRightCapsule = tcLight, dockOnRightCapsule = Color(0xFF31111D),
                cardRadius = 24.dp, dockRadius = 28.dp, borderWidth = 0.dp, isDark = false,
            ) else LanguageTokens(
                background = Color(0xFF141218), surface = Color(0xFF1C1922), surfaceHigh = Color(0xFF24212B), surfaceHighest = Color(0xFF2E2A36),
                primary = Color(0xFFD0BCFF), onPrimary = Color(0xFF381E72), primaryContainer = Color(0xFF4F378B), onPrimaryContainer = Color(0xFFEADDFF),
                secondary = Color(0xFFCCC2DC), secondaryContainer = Color(0xFF4A4458), onSecondaryContainer = Color(0xFFE8DEF8),
                tertiary = Color(0xFFEFB8C8), tertiaryContainer = Color(0xFF633B48), onTertiaryContainer = Color(0xFFFFD8E4),
                onBackground = Color(0xFFE6E0E9), onSurface = Color(0xFFE6E0E9), onSurfaceVariant = Color(0xFFCAC4D0), outline = Color(0x24FFFFFF),
                dockContainer = Color(0xFF2B2734), dockOnContainer = Color(0xFFE6E0E9), dockActiveChip = Color(0xFFD0BCFF), dockOnActiveChip = Color(0xFF381E72),
                dockRightCapsule = Color(0xFF633B48), dockOnRightCapsule = Color(0xFFFFD8E4),
                cardRadius = 24.dp, dockRadius = 28.dp, borderWidth = 0.dp, isDark = true,
            )
        }

        DesignLanguage.M3E_PLAY -> {
            val seeds = listOf(
                Triple(Color(0xFFC84B11), Color(0xFFFFDBCC), Color(0xFFD8E9B8)),
                Triple(Color(0xFF1E6D42), Color(0xFFA7F3C5), Color(0xFFCDE7FF)),
                Triple(Color(0xFFB52267), Color(0xFFFFD9E5), Color(0xFFFFE0B2)),
                Triple(Color(0xFF5343D6), Color(0xFFE4DFFF), Color(0xFFC6F4E3)),
            )
            val (p, pc, tc) = seeds[seedIndex.coerceAtLeast(0) % seeds.size]
            if (!isDark) LanguageTokens(
                background = Color(0xFFFFF8F5), surface = Color(0xFFFFFFFF), surfaceHigh = Color(0xFFF6ECE7), surfaceHighest = Color(0xFFEFE1DA),
                primary = p, onPrimary = Color.White, primaryContainer = pc, onPrimaryContainer = Color(0xFF2B1205),
                secondary = Color(0xFF76574B), secondaryContainer = Color(0xFFFFE5D9), onSecondaryContainer = Color(0xFF2C160C),
                tertiary = Color(0xFF5A631D), tertiaryContainer = tc, onTertiaryContainer = Color(0xFF1A1F00),
                onBackground = Color(0xFF221A17), onSurface = Color(0xFF221A17), onSurfaceVariant = Color(0xFF52443E), outline = Color(0x1F221A17),
                dockContainer = Color(0xFFF6ECE7), dockOnContainer = Color(0xFF221A17), dockActiveChip = pc, dockOnActiveChip = p,
                dockRightCapsule = tc, dockOnRightCapsule = Color(0xFF1A1F00),
                cardRadius = 24.dp, dockRadius = 28.dp, borderWidth = 0.dp, isDark = false,
            ) else LanguageTokens(
                background = Color(0xFF161210), surface = Color(0xFF201A18), surfaceHigh = Color(0xFF2B2320), surfaceHighest = Color(0xFF362D29),
                primary = Color(0xFFFFB595), onPrimary = Color(0xFF541C00), primaryContainer = Color(0xFF782C05), onPrimaryContainer = Color(0xFFFFDBCC),
                secondary = Color(0xFFE6BEAD), secondaryContainer = Color(0xFF5B4035), onSecondaryContainer = Color(0xFFFFDBCC),
                tertiary = Color(0xFFCBD987), tertiaryContainer = Color(0xFF424B08), onTertiaryContainer = Color(0xFFE7F6A0),
                onBackground = Color(0xFFF0DFD9), onSurface = Color(0xFFF0DFD9), onSurfaceVariant = Color(0xFFD7C2BA), outline = Color(0x26FFFFFF),
                dockContainer = Color(0xFF2B2320), dockOnContainer = Color(0xFFF0DFD9), dockActiveChip = Color(0xFF782C05), dockOnActiveChip = Color(0xFFFFDBCC),
                dockRightCapsule = Color(0xFF424B08), dockOnRightCapsule = Color(0xFFE7F6A0),
                cardRadius = 24.dp, dockRadius = 28.dp, borderWidth = 0.dp, isDark = true,
            )
        }

        DesignLanguage.BOP_UI -> if (!isDark) LanguageTokens(
            background = Color(0xFFFFFBF2), surface = Color(0xFFFFFFFF), surfaceHigh = Color(0xFFFFF2D6), surfaceHighest = Color(0xFFFFE6B8),
            primary = Color(0xFFFF6B4A), onPrimary = Color(0xFF1C1917), primaryContainer = Color(0xFFFFD84D), onPrimaryContainer = Color(0xFF1C1917),
            secondary = Color(0xFF4DA6FF), secondaryContainer = Color(0xFF2CD4A0), onSecondaryContainer = Color(0xFF1C1917),
            tertiary = Color(0xFFFF6FA5), tertiaryContainer = Color(0xFFA78BFA), onTertiaryContainer = Color(0xFF1C1917),
            onBackground = Color(0xFF1C1917), onSurface = Color(0xFF1C1917), onSurfaceVariant = Color(0xFF57534E), outline = Color(0xFF1C1917),
            dockContainer = Color(0xFFFFFBF2), dockOnContainer = Color(0xFF1C1917), dockActiveChip = Color(0xFFFFD84D), dockOnActiveChip = Color(0xFF1C1917),
            dockRightCapsule = Color(0xFF2CD4A0), dockOnRightCapsule = Color(0xFF1C1917),
            cardRadius = 18.dp, dockRadius = 16.dp, borderWidth = 2.dp, keycapOffset = 4.dp, useMonoIndices = true, isDotGridCanvas = true, isDark = false,
        ) else LanguageTokens(
            background = Color(0xFF181615), surface = Color(0xFF24211F), surfaceHigh = Color(0xFF302C29), surfaceHighest = Color(0xFF3B3632),
            primary = Color(0xFFFF7A5C), onPrimary = Color(0xFF1C1917), primaryContainer = Color(0xFFFFDF6B), onPrimaryContainer = Color(0xFF1C1917),
            secondary = Color(0xFF63B3FF), secondaryContainer = Color(0xFF3CE0AE), onSecondaryContainer = Color(0xFF1C1917),
            tertiary = Color(0xFFFF82B2), tertiaryContainer = Color(0xFFB59CFF), onTertiaryContainer = Color(0xFF1C1917),
            onBackground = Color(0xFFFFFBF2), onSurface = Color(0xFFFFFBF2), onSurfaceVariant = Color(0xFFD6D0C4), outline = Color(0xFFFFFBF2),
            dockContainer = Color(0xFF24211F), dockOnContainer = Color(0xFFFFFBF2), dockActiveChip = Color(0xFFFFDF6B), dockOnActiveChip = Color(0xFF1C1917),
            dockRightCapsule = Color(0xFF3CE0AE), dockOnRightCapsule = Color(0xFF1C1917),
            cardRadius = 18.dp, dockRadius = 16.dp, borderWidth = 2.dp, keycapOffset = 4.dp, useMonoIndices = true, isDotGridCanvas = true, isDark = true,
        )

        DesignLanguage.MONOLITH_SWISS -> if (!isDark) LanguageTokens(
            background = Color(0xFFEAE8E3), surface = Color(0xFFF8F7F4), surfaceHigh = Color(0xFFDFDDD6), surfaceHighest = Color(0xFFD4D1C8),
            primary = Color(0xFFE84A27), onPrimary = Color.White, primaryContainer = Color(0xFFF6DFD8), onPrimaryContainer = Color(0xFF2A1109),
            secondary = Color(0xFF4F4E48), secondaryContainer = Color(0xFFE2DFD8), onSecondaryContainer = Color(0xFF171715),
            tertiary = Color(0xFF171715), tertiaryContainer = Color(0xFFD7E2DC), onTertiaryContainer = Color(0xFF14211A),
            onBackground = Color(0xFF171715), onSurface = Color(0xFF171715), onSurfaceVariant = Color(0xFF5A5952), outline = Color(0x2B171715),
            dockContainer = Color(0xFFF8F7F4), dockOnContainer = Color(0xFF171715), dockActiveChip = Color(0xFF171715), dockOnActiveChip = Color(0xFFF8F7F4),
            dockRightCapsule = Color(0xFFE84A27), dockOnRightCapsule = Color.White,
            cardRadius = 12.dp, dockRadius = 14.dp, borderWidth = 1.dp, useMonoIndices = true, isDark = false,
        ) else LanguageTokens(
            background = Color(0xFF141413), surface = Color(0xFF1E1E1C), surfaceHigh = Color(0xFF262623), surfaceHighest = Color(0xFF32322E),
            primary = Color(0xFFFF5D38), onPrimary = Color(0xFF141413), primaryContainer = Color(0xFF3B1F17), onPrimaryContainer = Color(0xFFFFD6CB),
            secondary = Color(0xFFA9A79E), secondaryContainer = Color(0xFF2C2C28), onSecondaryContainer = Color(0xFFF0EEE8),
            tertiary = Color(0xFF8BE2B0), tertiaryContainer = Color(0xFF1D3226), onTertiaryContainer = Color(0xFFD5F5E3),
            onBackground = Color(0xFFF2F0EA), onSurface = Color(0xFFF2F0EA), onSurfaceVariant = Color(0xFFA6A49B), outline = Color(0x2BFFFFFF),
            dockContainer = Color(0xFF1E1E1C), dockOnContainer = Color(0xFFF2F0EA), dockActiveChip = Color(0xFFFF5D38), dockOnActiveChip = Color(0xFF141413),
            dockRightCapsule = Color(0xFF2B2B28), dockOnRightCapsule = Color(0xFFF2F0EA),
            cardRadius = 12.dp, dockRadius = 14.dp, borderWidth = 1.dp, useMonoIndices = true, isDark = true,
        )

        DesignLanguage.KINETIC_EDITORIAL -> if (!isDark) LanguageTokens(
            background = Color(0xFFFAF9F6), surface = Color(0xFFFFFFFF), surfaceHigh = Color(0xFFF2EFEA), surfaceHighest = Color(0xFFE8E3DB),
            primary = Color(0xFF111111), onPrimary = Color(0xFFFAF9F6), primaryContainer = Color(0xFF111111), onPrimaryContainer = Color(0xFFFAF9F6),
            secondary = Color(0xFF5C5852), secondaryContainer = Color(0xFFECE7DF), onSecondaryContainer = Color(0xFF111111),
            tertiary = Color(0xFF8A5A3B), tertiaryContainer = Color(0xFFF3E5D8), onTertiaryContainer = Color(0xFF2C180B),
            onBackground = Color(0xFF111111), onSurface = Color(0xFF111111), onSurfaceVariant = Color(0xFF66615B), outline = Color(0x26111111),
            dockContainer = Color(0xFF111111), dockOnContainer = Color(0xFFFAF9F6), dockActiveChip = Color(0xFFFAF9F6), dockOnActiveChip = Color(0xFF111111),
            dockRightCapsule = Color(0xFFF3E5D8), dockOnRightCapsule = Color(0xFF111111),
            cardRadius = 4.dp, dockRadius = 26.dp, borderWidth = 1.dp, useSerifDisplay = true, useMonoIndices = true, isDark = false,
        ) else LanguageTokens(
            background = Color(0xFF0E0E10), surface = Color(0xFF17171A), surfaceHigh = Color(0xFF212126), surfaceHighest = Color(0xFF2B2B31),
            primary = Color(0xFFF5F4F0), onPrimary = Color(0xFF0E0E10), primaryContainer = Color(0xFF2A2A30), onPrimaryContainer = Color(0xFFF5F4F0),
            secondary = Color(0xFFA8A6A0), secondaryContainer = Color(0xFF242429), onSecondaryContainer = Color(0xFFF5F4F0),
            tertiary = Color(0xFFD8B89C), tertiaryContainer = Color(0xFF36281E), onTertiaryContainer = Color(0xFFF3E5D8),
            onBackground = Color(0xFFF5F4F0), onSurface = Color(0xFFF5F4F0), onSurfaceVariant = Color(0xFFA4A29C), outline = Color(0x26FFFFFF),
            dockContainer = Color(0xFFF5F4F0), dockOnContainer = Color(0xFF0E0E10), dockActiveChip = Color(0xFF0E0E10), dockOnActiveChip = Color(0xFFF5F4F0),
            dockRightCapsule = Color(0xFF36281E), dockOnRightCapsule = Color(0xFFF3E5D8),
            cardRadius = 4.dp, dockRadius = 26.dp, borderWidth = 1.dp, useSerifDisplay = true, useMonoIndices = true, isDark = true,
        )
    }
}

val LocalDesignLanguage = staticCompositionLocalOf { DesignLanguage.LITETUNE_RENDITION_I }
val LocalLanguageTokens = staticCompositionLocalOf { tokensFor(DesignLanguage.LITETUNE_RENDITION_I, ThemeMode.LIGHT) }
val LocalMotionProfile = staticCompositionLocalOf { motionProfileFor(DesignLanguage.LITETUNE_RENDITION_I) }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SyncotubeDesignLabTheme(
    language: DesignLanguage,
    themeMode: ThemeMode,
    seedIndex: Int = 0,
    colorSource: ColorSource = ColorSource.ANDROID_DYNAMIC,
    albumPrimary: Color = Color(0xFF6750A4),
    albumSecondary: Color = Color(0xFF8C6BB1),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseTokens = tokensFor(language, themeMode, seedIndex)
    val platformScheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (themeMode == ThemeMode.LIGHT) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
    } else {
        null
    }
    val raw = when (colorSource) {
        ColorSource.ANDROID_DYNAMIC, ColorSource.DYNAMIC_WITH_ALBUM_MINIPLAYER -> {
            platformScheme?.let { scheme ->
                baseTokens.copy(
                    background = scheme.background,
                    surface = scheme.surface,
                    surfaceHigh = scheme.surfaceContainerHigh,
                    surfaceHighest = scheme.surfaceContainerHighest,
                    primary = scheme.primary,
                    onPrimary = scheme.onPrimary,
                    primaryContainer = scheme.primaryContainer,
                    onPrimaryContainer = scheme.onPrimaryContainer,
                    secondary = scheme.secondary,
                    secondaryContainer = scheme.secondaryContainer,
                    onSecondaryContainer = scheme.onSecondaryContainer,
                    tertiary = scheme.tertiary,
                    tertiaryContainer = scheme.tertiaryContainer,
                    onTertiaryContainer = scheme.onTertiaryContainer,
                    onBackground = scheme.onBackground,
                    onSurface = scheme.onSurface,
                    onSurfaceVariant = scheme.onSurfaceVariant,
                    outline = scheme.outline,
                    dockContainer = scheme.surfaceContainerLow,
                    dockOnContainer = scheme.onSurface,
                    dockActiveChip = scheme.secondaryContainer,
                    dockOnActiveChip = scheme.onSecondaryContainer,
                    dockRightCapsule = scheme.tertiaryContainer,
                    dockOnRightCapsule = scheme.onTertiaryContainer,
                    isDark = themeMode == ThemeMode.DARK,
                )
            } ?: baseTokens
        }
        ColorSource.ALBUM_ART -> {
            val onPrimary = if ((albumPrimary.red * 0.2126f + albumPrimary.green * 0.7152f + albumPrimary.blue * 0.0722f) > 0.52f) Color.Black else Color.White
            val onSecondary = if ((albumSecondary.red * 0.2126f + albumSecondary.green * 0.7152f + albumSecondary.blue * 0.0722f) > 0.52f) Color.Black else Color.White
            baseTokens.copy(
                primary = albumPrimary,
                onPrimary = onPrimary,
                primaryContainer = lerp(baseTokens.surface, albumPrimary, 0.22f),
                onPrimaryContainer = baseTokens.onSurface,
                secondary = albumSecondary,
                secondaryContainer = lerp(baseTokens.surface, albumSecondary, 0.18f),
                onSecondaryContainer = baseTokens.onSurface,
                dockActiveChip = albumPrimary,
                dockOnActiveChip = onPrimary,
                dockRightCapsule = lerp(baseTokens.dockRightCapsule, albumSecondary, 0.22f),
                dockOnRightCapsule = onSecondary,
            )
        }
    }
    val motion = motionProfileFor(language)
    val colorSpec: FiniteAnimationSpec<Color> = spring(dampingRatio = 1.0f, stiffness = 1600f)

    val bg by animateColorAsState(raw.background, colorSpec, label = "bg")
    val surf by animateColorAsState(raw.surface, colorSpec, label = "surf")
    val surfHigh by animateColorAsState(raw.surfaceHigh, colorSpec, label = "surfHigh")
    val surfHighest by animateColorAsState(raw.surfaceHighest, colorSpec, label = "surfHighest")
    val pri by animateColorAsState(raw.primary, colorSpec, label = "pri")
    val onPri by animateColorAsState(raw.onPrimary, colorSpec, label = "onPri")
    val priCont by animateColorAsState(raw.primaryContainer, colorSpec, label = "priCont")
    val onPriCont by animateColorAsState(raw.onPrimaryContainer, colorSpec, label = "onPriCont")
    val tertCont by animateColorAsState(raw.tertiaryContainer, colorSpec, label = "tertCont")
    val onTertCont by animateColorAsState(raw.onTertiaryContainer, colorSpec, label = "onTertCont")
    val onBg by animateColorAsState(raw.onBackground, colorSpec, label = "onBg")
    val onSurf by animateColorAsState(raw.onSurface, colorSpec, label = "onSurf")
    val onSurfVar by animateColorAsState(raw.onSurfaceVariant, colorSpec, label = "onSurfVar")
    val dockCont by animateColorAsState(raw.dockContainer, colorSpec, label = "dockCont")
    val dockOnCont by animateColorAsState(raw.dockOnContainer, colorSpec, label = "dockOnCont")
    val dockAct by animateColorAsState(raw.dockActiveChip, colorSpec, label = "dockAct")
    val dockOnAct by animateColorAsState(raw.dockOnActiveChip, colorSpec, label = "dockOnAct")
    val dockRight by animateColorAsState(raw.dockRightCapsule, colorSpec, label = "dockRight")
    val dockOnRight by animateColorAsState(raw.dockOnRightCapsule, colorSpec, label = "dockOnRight")

    val animatedTokens = raw.copy(
        background = bg, surface = surf, surfaceHigh = surfHigh, surfaceHighest = surfHighest,
        primary = pri, onPrimary = onPri, primaryContainer = priCont, onPrimaryContainer = onPriCont,
        tertiaryContainer = tertCont, onTertiaryContainer = onTertCont, onBackground = onBg,
        onSurface = onSurf, onSurfaceVariant = onSurfVar, dockContainer = dockCont, dockOnContainer = dockOnCont,
        dockActiveChip = dockAct, dockOnActiveChip = dockOnAct, dockRightCapsule = dockRight, dockOnRightCapsule = dockOnRight,
    )

    val displayFamily = if (raw.useSerifDisplay) FontFamily.Serif else FontFamily.SansSerif
    val monoFamily = FontFamily.Monospace

    val typography = Typography(
        displaySmall = TextStyle(fontFamily = displayFamily, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.7).sp),
        headlineMedium = TextStyle(fontFamily = displayFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.4).sp),
        headlineSmall = TextStyle(fontFamily = displayFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
        titleLarge = TextStyle(fontFamily = displayFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
        titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
        bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
        labelMedium = TextStyle(fontFamily = if (raw.useMonoIndices) monoFamily else FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
        labelSmall = TextStyle(fontFamily = monoFamily, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 0.6.sp),
    )

    val colorScheme = if (!raw.isDark) {
        lightColorScheme(
            primary = animatedTokens.primary, onPrimary = animatedTokens.onPrimary,
            primaryContainer = animatedTokens.primaryContainer, onPrimaryContainer = animatedTokens.onPrimaryContainer,
            secondary = animatedTokens.secondary, secondaryContainer = animatedTokens.secondaryContainer, onSecondaryContainer = animatedTokens.onSecondaryContainer,
            tertiary = animatedTokens.tertiary, tertiaryContainer = animatedTokens.tertiaryContainer, onTertiaryContainer = animatedTokens.onTertiaryContainer,
            background = animatedTokens.background, onBackground = animatedTokens.onBackground,
            surface = animatedTokens.surface, onSurface = animatedTokens.onSurface,
            surfaceVariant = animatedTokens.surfaceHigh, onSurfaceVariant = animatedTokens.onSurfaceVariant,
            surfaceContainer = animatedTokens.surface, surfaceContainerHigh = animatedTokens.surfaceHigh, surfaceContainerHighest = animatedTokens.surfaceHighest,
            outline = animatedTokens.outline,
        )
    } else {
        darkColorScheme(
            primary = animatedTokens.primary, onPrimary = animatedTokens.onPrimary,
            primaryContainer = animatedTokens.primaryContainer, onPrimaryContainer = animatedTokens.onPrimaryContainer,
            secondary = animatedTokens.secondary, secondaryContainer = animatedTokens.secondaryContainer, onSecondaryContainer = animatedTokens.onSecondaryContainer,
            tertiary = animatedTokens.tertiary, tertiaryContainer = animatedTokens.tertiaryContainer, onTertiaryContainer = animatedTokens.onTertiaryContainer,
            background = animatedTokens.background, onBackground = animatedTokens.onBackground,
            surface = animatedTokens.surface, onSurface = animatedTokens.onSurface,
            surfaceVariant = animatedTokens.surfaceHigh, onSurfaceVariant = animatedTokens.onSurfaceVariant,
            surfaceContainer = animatedTokens.surface, surfaceContainerHigh = animatedTokens.surfaceHigh, surfaceContainerHighest = animatedTokens.surfaceHighest,
            outline = animatedTokens.outline,
        )
    }

    CompositionLocalProvider(
        LocalDesignLanguage provides language,
        LocalLanguageTokens provides animatedTokens,
        LocalMotionProfile provides motion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}
