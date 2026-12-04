package com.metrolist.shared.ui.expressive

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Pear-inspired zero-bounce, zero-overshoot fluid morphing curves
 * paired with Material 3 Expressive & LiteTune Adaptive Feed / Espresso Dock tokens.
 */
object LiteTuneTokens {
    val CurveMorph = CubicBezierEasing(0.28f, 0.84f, 0.42f, 1f)
    val CurveSheet = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    fun <T> morphSpec(durationMs: Int = 420): FiniteAnimationSpec<T> =
        tween(durationMillis = durationMs, easing = CurveMorph)

    fun <T> sheetSpec(durationMs: Int = 420): FiniteAnimationSpec<T> =
        tween(durationMillis = durationMs, easing = CurveSheet)

    // Adaptive Feed (Light Default)
    val FeedBgLight = Color(0xFFFAF6F5)
    val FeedSurfaceLight = Color(0xFFF2ECEA)
    val FeedCardLight = Color(0xFFFFFFFF)
    val FeedTextLight = Color(0xFF1E1518)
    val FeedSubLight = Color(0xFF6B5B61)

    // Adaptive Feed (Dark)
    val FeedBgDark = Color(0xFF111014)
    val FeedSurfaceDark = Color(0xFF1A181F)
    val FeedCardDark = Color(0xFF211E27)
    val FeedTextDark = Color(0xFFF5EFF1)
    val FeedSubDark = Color(0xFFA5979D)

    // Persistent Dark Espresso / Plum Dock
    val DockBg = Color(0xFF26191E)
    val DockActive = Color(0xFF4A343D)
    val DockText = Color(0xFFFAF2F4)
    val DockMuted = Color(0x9EFAF2F4)
    val DockAccent = Color(0xFFF4C4D4)
    val DockBorder = Color(0x1AFFFFFF)

    // Player Glass Dock
    val PlayerDockBg = Color(0xE0241E1C)
    val PlayerDockActive = Color(0x29FFFFFF)
    val PlayerDockBorder = Color(0x17FFFFFF)

    // Expressive Spacing & Sizing
    val DockHeight: Dp = 52.dp
    val DockRailWidth: Dp = 336.dp
    val DockBottomPadding: Dp = 18.dp
    val MiniplayerBottomPadding: Dp = 80.dp
    val ExpressiveCornerLarge: Dp = 26.dp
    val ExpressiveCornerMedium: Dp = 20.dp
    val ExpressiveCornerSmall: Dp = 14.dp
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LiteTuneExpressiveTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val colorScheme =
        if (darkTheme) {
            darkColorScheme(
                primary = LiteTuneTokens.DockAccent,
                onPrimary = LiteTuneTokens.DockBg,
                background = LiteTuneTokens.FeedBgDark,
                onBackground = LiteTuneTokens.FeedTextDark,
                surface = LiteTuneTokens.FeedSurfaceDark,
                onSurface = LiteTuneTokens.FeedTextDark,
                surfaceContainer = LiteTuneTokens.FeedCardDark,
                onSurfaceVariant = LiteTuneTokens.FeedSubDark,
            )
        } else {
            lightColorScheme(
                primary = LiteTuneTokens.DockBg,
                onPrimary = LiteTuneTokens.DockText,
                background = LiteTuneTokens.FeedBgLight,
                onBackground = LiteTuneTokens.FeedTextLight,
                surface = LiteTuneTokens.FeedSurfaceLight,
                onSurface = LiteTuneTokens.FeedTextLight,
                surfaceContainer = LiteTuneTokens.FeedCardLight,
                onSurfaceVariant = LiteTuneTokens.FeedSubLight,
            )
        }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = Shapes(),
        content = content,
    )
}
