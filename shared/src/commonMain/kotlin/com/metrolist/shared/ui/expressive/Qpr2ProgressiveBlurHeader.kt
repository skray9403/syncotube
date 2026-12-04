package com.metrolist.shared.ui.expressive

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Android 17 QPR2 Progressive Header Blur overlay.
 */
@Composable
fun Qpr2ProgressiveBlurHeader(
    isDarkFeed: Boolean,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    val topColor = if (isDarkFeed) Color(0xD1111014) else Color(0xC7FAF6F5)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(92.dp)
                .blur(22.dp)
                .background(
                    Brush.verticalGradient(
                        0f to topColor,
                        0.45f to topColor.copy(alpha = 0.55f),
                        1f to Color.Transparent,
                    ),
                ),
    )
}

/**
 * 1:1 Predictive Back gesture modifier that scales, translates, and rounds corners
 * proportionally to [backProgress] (0f..1f).
 */
fun Modifier.predictiveBackTransform(backProgress: Float): Modifier {
    val p = backProgress.coerceIn(0f, 1f)
    if (p == 0f) return this
    return this
        .graphicsLayer {
            val scale = 1f - (p * 0.1f)
            scaleX = scale
            scaleY = scale
            translationX = p * 28.dp.toPx()
        }.clip(RoundedCornerShape((p * 28f).dp))
}
