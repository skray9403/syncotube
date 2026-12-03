package com.skray9403.pearmotiondemo

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp

/** Motion values collected from Syncotube's RedesignMorphingDock and Pear Music's player. */
object MotionTokens {
    // Syncotube morphing dock.
    val dockBounce = spring<Float>(dampingRatio = 0.55f, stiffness = 520f)
    val dockIndicator = spring<Float>(dampingRatio = 0.78f, stiffness = 460f)
    val dockIndicatorWidth = spring<Float>(dampingRatio = 0.78f, stiffness = 460f)
    val dockTint = spring<Float>(dampingRatio = 0.85f, stiffness = 700f)

    // Pear Music navigation and player choreography.
    val tabPage = spring<Float>(dampingRatio = 0.94f, stiffness = 340f)
    val lensLift = spring<Float>(dampingRatio = 0.55f, stiffness = 520f)
    val chromeSize = spring<Float>(dampingRatio = 0.8f, stiffness = 420f)
    val playerBounds = spring<Rect>(dampingRatio = 0.86f, stiffness = 360f)
    val artworkFlight = spring<Float>(dampingRatio = 0.82f, stiffness = 260f)
    val artworkPauseScale = spring<Float>(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow)
    val lyricScale = spring<Float>(stiffness = Spring.StiffnessLow)
    val playerDismiss = spring<Float>(dampingRatio = 0.85f, stiffness = 380f)

    val panelEnter = tween<Float>(240)
    val panelExit = tween<Float>(160)
    val artworkSharp = tween<Float>(420)
    val palette = tween<Float>(900)
    val lyricOpacity = tween<Float>(350)
    val controlCrossfade = tween<Float>(180)

    val dismissDistance = 150.dp
    const val dismissVelocityPxPerSecond = 1800f
    const val lyricAutoFollowDelayMs = 3_000L
    const val lyricAnchorViewportFraction = 0.22f
    const val lyricWordFillFraction = 0.85f
}
