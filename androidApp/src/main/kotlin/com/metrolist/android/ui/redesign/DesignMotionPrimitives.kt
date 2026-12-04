package com.metrolist.android.ui.redesign

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun Modifier.langPress(
    onClick: () -> Unit,
    hapticTick: Boolean = true,
): Modifier = composed {
    val language = LocalDesignLanguage.current
    val motion = LocalMotionProfile.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val downSpecFloat = tween<Float>(durationMillis = motion.pressDownMs.coerceAtMost(80), easing = LinearEasing)
    val scaleX by animateFloatAsState(
        targetValue = when {
            !pressed -> 1f
            language.pressFeel == PressFeel.KEYCAP_DEPRESS_4DP -> 1f
            language.pressFeel == PressFeel.INK_WIPE -> 1f
            else -> motion.pressScale
        },
        animationSpec = if (pressed) downSpecFloat else motion.fastSpatial(),
        label = "lpScaleX",
    )
    val scaleY by animateFloatAsState(
        targetValue = when {
            !pressed -> 1f
            language.pressFeel == PressFeel.KEYCAP_DEPRESS_4DP -> 1f
            language.pressFeel == PressFeel.INK_WIPE -> 1f
            else -> motion.pressScale
        },
        animationSpec = if (pressed) downSpecFloat else motion.fastSpatial(),
        label = "lpScaleY",
    )
    val ty by animateDpAsState(
        targetValue = if (pressed) motion.pressTranslateY else 0.dp,
        animationSpec = if (pressed) tween(motion.pressDownMs.coerceAtMost(60), easing = LinearEasing) else motion.fastSpatial(),
        label = "lpTy",
    )

    this
        .graphicsLayer {
            this.scaleX = scaleX
            this.scaleY = scaleY
            translationY = ty.toPx()
            transformOrigin = TransformOrigin.Center
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (hapticTick) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        )
}

@Composable
fun HorizontalEdgeFadeRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = horizontalArrangement,
            content = content,
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(24.dp)
                .height(44.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, tokens.background))),
        )
    }
}

@Composable
fun DotGridCanvasBackground(modifier: Modifier = Modifier) {
    val tokens = LocalLanguageTokens.current
    if (!tokens.isDotGridCanvas) return
    val dotColor = tokens.outline.copy(alpha = if (tokens.isDark) 0.14f else 0.12f)
    Canvas(modifier = modifier.fillMaxSize()) {
        val spacing = 18.dp.toPx()
        val radius = 1.1.dp.toPx()
        var y = spacing
        while (y < size.height) {
            var x = spacing
            while (x < size.width) {
                drawCircle(color = dotColor, radius = radius, center = Offset(x, y))
                x += spacing
            }
            y += spacing
        }
    }
}

@Composable
fun LanguageSurfaceCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalLanguageTokens.current.surface,
    radius: Dp = LocalLanguageTokens.current.cardRadius,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val language = LocalDesignLanguage.current
    val tokens = LocalLanguageTokens.current
    val motion = LocalMotionProfile.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scaleX by animateFloatAsState(
        targetValue = when {
            !pressed || onClick == null -> 1f
            language.pressFeel == PressFeel.KEYCAP_DEPRESS_4DP -> 1f
            else -> motion.pressScale
        },
        animationSpec = if (pressed) tween(motion.pressDownMs.coerceAtMost(80), easing = LinearEasing) else motion.fastSpatial(),
        label = "cardScaleX",
    )
    val scaleY by animateFloatAsState(
        targetValue = when {
            !pressed || onClick == null -> 1f
            language.pressFeel == PressFeel.KEYCAP_DEPRESS_4DP -> 1f
            else -> motion.pressScale
        },
        animationSpec = if (pressed) tween(motion.pressDownMs.coerceAtMost(80), easing = LinearEasing) else motion.fastSpatial(),
        label = "cardScaleY",
    )
    val pressOffsetY by animateDpAsState(
        targetValue = if (pressed && onClick != null) motion.pressTranslateY else 0.dp,
        animationSpec = if (pressed) tween(motion.pressDownMs.coerceAtMost(60), easing = LinearEasing) else motion.fastSpatial(),
        label = "cardPressY",
    )
    val shape = RoundedCornerShape(radius)

    Box(modifier = modifier) {
        if (tokens.keycapOffset > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(y = tokens.keycapOffset)
                    .clip(shape)
                    .background(tokens.outline),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    this.scaleX = scaleX
                    this.scaleY = scaleY
                    translationY = pressOffsetY.toPx()
                }
                .clip(shape)
                .background(containerColor)
                .then(
                    if (tokens.borderWidth > 0.dp && tokens.outline != Color.Transparent) {
                        Modifier.border(tokens.borderWidth, tokens.outline, shape)
                    } else {
                        Modifier
                    },
                )
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClick()
                            },
                        )
                    } else {
                        Modifier
                    },
                ),
            content = content,
        )
    }
}

@Composable
fun DesignLabMechanicalText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = LocalLanguageTokens.current.onSurface,
) {
    AnimatedContent(
        targetState = text,
        modifier = modifier.clipToBounds(),
        transitionSpec = {
            (slideInVertically(spring(dampingRatio = 0.86f, stiffness = 920f)) { it } + fadeIn(tween(130)))
                .togetherWith(slideOutVertically(spring(dampingRatio = 0.92f, stiffness = 920f)) { -it } + fadeOut(tween(110)))
        },
        label = "mechRoll",
    ) { value ->
        Text(
            text = value,
            style = style.copy(fontFeatureSettings = "tnum"),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ArtworkTile(
    imageUrl: String?,
    label: String,
    modifier: Modifier = Modifier,
    radius: Dp = LocalLanguageTokens.current.cardRadius,
    fallbackColor: Color = LocalLanguageTokens.current.surfaceHigh,
) {
    val tokens = LocalLanguageTokens.current
    val shape = RoundedCornerShape(radius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(fallbackColor)
            .then(
                if (tokens.borderWidth > 0.dp && tokens.outline != Color.Transparent) {
                    Modifier.border(tokens.borderWidth, tokens.outline, shape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = label.take(2).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = tokens.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun DotMatrixLedEqualizer(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    columns: Int = 5,
    rows: Int = 5,
    activeColor: Color = LocalLanguageTokens.current.onSurface,
    peakColor: Color = LocalLanguageTokens.current.primary,
) {
    val phaseProvider: () -> Float = if (isPlaying) {
        val inf = rememberInfiniteTransition(label = "ledEq")
        val phaseState = inf.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
            label = "ledPhase",
        )
        val fn: () -> Float = { phaseState.value }
        fn
    } else {
        { 0f }
    }
    val offColor = activeColor.copy(alpha = 0.16f)

    Canvas(modifier = modifier.size(width = (columns * 5.5f).dp, height = (rows * 4.5f).dp)) {
        val phase = phaseProvider()
        val cellW = size.width / columns
        val cellH = size.height / rows
        val dotR = minOf(cellW, cellH) * 0.34f

        for (c in 0 until columns) {
            val level = if (!isPlaying) 1 else {
                val wave = (sin(phase + c * 1.15f) + 1f) * 0.5f
                (1 + (wave * (rows - 1)).toInt()).coerceIn(1, rows)
            }
            for (r in 0 until rows) {
                val rowFromBottom = rows - 1 - r
                val isLit = rowFromBottom < level
                val isPeak = rowFromBottom == level - 1 && isPlaying && level >= rows - 1
                drawCircle(
                    color = when {
                        isPeak -> peakColor
                        isLit -> activeColor
                        else -> offColor
                    },
                    radius = dotR,
                    center = Offset(c * cellW + cellW / 2f, r * cellH + cellH / 2f),
                )
            }
        }
    }
}

@Composable
fun Wavy12LobeRing(
    progressProvider: () -> Float,
    isPlaying: Boolean,
    imageUrl: String?,
    primaryColor: Color,
    label: String,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalLanguageTokens.current
    val angleProvider: () -> Float = if (isPlaying) {
        val inf = rememberInfiniteTransition(label = "lobeRot")
        val angleState = inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(24_000, easing = LinearEasing)),
            label = "lobeAngle",
        )
        val fn: () -> Float = { angleState.value }
        fn
    } else {
        { 0f }
    }

    Box(modifier = modifier.size(228.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val baseR = size.minDimension * 0.44f
            val amp = 6.dp.toPx()
            val path = Path()
            val rotRad = if (isPlaying) angleProvider() * PI.toFloat() / 180f else 0f
            for (i in 0..180) {
                val theta = (i / 180f) * 2f * PI.toFloat()
                val r = baseR + sin(12f * theta + rotRad) * amp
                val x = cx + cos(theta) * r
                val y = cy + sin(theta) * r
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path = path, color = tokens.surfaceHigh, style = Stroke(width = 7.dp.toPx()))
            val progress = progressProvider().coerceIn(0.01f, 1f)
            val activeSteps = (180 * progress).toInt().coerceAtLeast(2)
            val activePath = Path()
            for (i in 0..activeSteps) {
                val theta = -PI.toFloat() / 2f + (i / 180f) * 2f * PI.toFloat()
                val r = baseR + sin(12f * theta + rotRad) * amp
                val x = cx + cos(theta) * r
                val y = cy + sin(theta) * r
                if (i == 0) activePath.moveTo(x, y) else activePath.lineTo(x, y)
            }
            drawPath(path = activePath, color = tokens.primary, style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round))
        }
        ArtworkTile(
            imageUrl = imageUrl,
            label = label,
            modifier = Modifier.size(152.dp),
            radius = 76.dp,
            fallbackColor = primaryColor,
        )
    }
}

@Composable
fun TurntablePlatterView(
    isPlaying: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalLanguageTokens.current
    val motion = LocalMotionProfile.current
    val spinProvider: () -> Float = if (isPlaying) {
        val inf = rememberInfiniteTransition(label = "platter")
        val spinState = inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
            label = "platterSpin",
        )
        val fn: () -> Float = { spinState.value }
        fn
    } else {
        { 0f }
    }
    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying) 24f else 4f,
        animationSpec = motion.spatialSpring(),
        label = "tonearm",
    )

    Box(modifier = modifier.size(236.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.45f
            val cy = size.height * 0.52f
            val platterR = size.minDimension * 0.41f

            drawCircle(color = tokens.surfaceHigh, radius = platterR + 8.dp.toPx(), center = Offset(cx, cy))
            rotate(degrees = if (isPlaying) spinProvider() else 0f, pivot = Offset(cx, cy)) {
                drawCircle(color = Color(0xFF1D1D1B), radius = platterR, center = Offset(cx, cy))
                drawCircle(color = Color.White.copy(alpha = 0.08f), radius = platterR * 0.80f, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
                drawCircle(color = Color.White.copy(alpha = 0.08f), radius = platterR * 0.62f, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
                drawCircle(color = tokens.primary, radius = 4.dp.toPx(), center = Offset(cx, cy - platterR * 0.86f))
                drawCircle(color = primaryColor, radius = platterR * 0.34f, center = Offset(cx, cy))
                drawCircle(color = secondaryColor, radius = platterR * 0.14f, center = Offset(cx, cy))
                drawCircle(color = tokens.surface, radius = 4.dp.toPx(), center = Offset(cx, cy))
            }

            val pivot = Offset(size.width * 0.88f, size.height * 0.18f)
            drawCircle(color = tokens.surfaceHighest, radius = 14.dp.toPx(), center = pivot)
            drawCircle(color = tokens.onSurface, radius = 6.dp.toPx(), center = pivot)

            rotate(degrees = armAngle, pivot = pivot) {
                val head = Offset(pivot.x - 16.dp.toPx(), pivot.y + size.height * 0.52f)
                drawLine(color = tokens.onSurface, start = pivot, end = head, strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
                drawRoundRect(
                    color = tokens.primary,
                    topLeft = Offset(head.x - 5.dp.toPx(), head.y - 4.dp.toPx()),
                    size = Size(10.dp.toPx(), 16.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
            }
        }
    }
}

@Composable
fun PeekingVinylArtwork(
    isPlaying: Boolean,
    imageUrl: String?,
    primaryColor: Color,
    label: String,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalLanguageTokens.current
    val motion = LocalMotionProfile.current
    val spinProvider: () -> Float = if (isPlaying) {
        val inf = rememberInfiniteTransition(label = "bopVinyl")
        val spinState = inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),
            label = "bopSpin",
        )
        val fn: () -> Float = { spinState.value }
        fn
    } else {
        { 0f }
    }
    val peekX by animateDpAsState(
        targetValue = if (isPlaying) 52.dp else 18.dp,
        animationSpec = motion.spatialSpring(),
        label = "vinylPeek",
    )

    Box(modifier = modifier.size(width = 250.dp, height = 196.dp), contentAlignment = Alignment.CenterStart) {
        Canvas(modifier = Modifier.offset(x = 68.dp + peekX).size(164.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            rotate(degrees = if (isPlaying) spinProvider() else 0f, pivot = c) {
                drawCircle(color = Color(0xFF1C1917), radius = size.minDimension / 2f, center = c)
                drawCircle(color = tokens.primaryContainer, radius = size.minDimension * 0.24f, center = c)
                drawCircle(color = tokens.primary, radius = 6.dp.toPx(), center = Offset(c.x + 36.dp.toPx(), c.y))
                drawCircle(color = Color(0xFFFFFBF2), radius = 6.dp.toPx(), center = c)
            }
        }
        Box(modifier = Modifier.size(182.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 4.dp, y = 4.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(tokens.outline),
            )
            ArtworkTile(
                imageUrl = imageUrl,
                label = label,
                modifier = Modifier.fillMaxSize(),
                radius = 20.dp,
                fallbackColor = primaryColor,
            )
        }
    }
}

@Composable
fun BopMicroBuddy(
    isPlaying: Boolean,
    isLiked: Boolean,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalLanguageTokens.current
    val bounceProvider: () -> Float = if (isPlaying) {
        val inf = rememberInfiniteTransition(label = "buddy")
        val bounceState = inf.animateFloat(
            initialValue = 0f,
            targetValue = -4f,
            animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "buddyBounce",
        )
        val fn: () -> Float = { bounceState.value }
        fn
    } else {
        { 0f }
    }
    val bodyColor = when {
        isLiked -> tokens.tertiary
        isPlaying -> tokens.secondaryContainer
        else -> tokens.primaryContainer
    }
    Row(
        modifier = modifier
            .graphicsLayer {
                translationY = if (isPlaying) bounceProvider() else 0f
                rotationZ = if (isLiked) -4f else 0f
            }
            .clip(RoundedCornerShape(14.dp))
            .background(bodyColor)
            .border(2.dp, tokens.outline, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = when {
                isLiked -> "^‿^"
                isPlaying -> "•‿•"
                else -> "–_–"
            },
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            color = Color(0xFF1C1917),
        )
        Text(
            text = when {
                isLiked -> "LOVE IT!"
                isPlaying -> "JAMMING"
                else -> "PAUSED"
            },
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = Color(0xFF1C1917),
        )
    }
}

@Composable
fun ConfettiBurstOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalLanguageTokens.current
    val progress = remember { Animatable(1f) }
    LaunchedEffect(triggerKey) {
        if (triggerKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        }
    }
    if (progress.value >= 0.99f) return

    val colors = listOf(tokens.primary, tokens.tertiary, tokens.secondary, tokens.primaryContainer)
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val p = progress.value
        val alpha = (1f - p).coerceIn(0f, 1f)
        for (i in 0 until 12) {
            val angle = (i / 12f) * 2f * PI.toFloat()
            val dist = (28.dp.toPx() + 92.dp.toPx() * p) * (0.7f + (i % 3) * 0.18f)
            val x = cx + cos(angle) * dist
            val y = cy + sin(angle) * dist + p * 26.dp.toPx()
            drawCircle(
                color = colors[i % colors.size].copy(alpha = alpha),
                radius = 5.dp.toPx() * (1f - p * 0.4f),
                center = Offset(x, y),
            )
        }
    }
}

@Composable
fun StaticAlbumGradientBackground(
    color1: Color,
    color2: Color,
    baseColor: Color,
    fullBleed: Boolean,
    matteTintOnly: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (!enabled && !fullBleed) return
    Canvas(modifier = modifier.fillMaxSize()) {
        if (matteTintOnly) {
            drawRect(color = color1.copy(alpha = 0.07f))
            return@Canvas
        }
        if (fullBleed) {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to color1.copy(alpha = 0.95f),
                    0.52f to color2.copy(alpha = 0.88f),
                    1f to baseColor.copy(alpha = 0.98f),
                ),
            )
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    0f to color1.copy(alpha = 0.16f),
                    0.35f to color2.copy(alpha = 0.06f),
                    0.65f to Color.Transparent,
                ),
            )
        }
    }
}

@Composable
fun MotionAlbumGradientBackground(
    color1: Color,
    color2: Color,
    baseColor: Color,
    fullBleed: Boolean = false,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val phaseProvider: () -> Float = if (isPlaying) {
        val transition = rememberInfiniteTransition(label = "albumMotionGradient")
        val phaseState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "albumGradientPhase",
        )
        val fn: () -> Float = { phaseState.value }
        fn
    } else {
        { 0.25f }
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val phase = phaseProvider()
        val start = Offset(size.width * (0.08f + phase * 0.48f), 0f)
        val end = Offset(size.width * (0.92f - phase * 0.38f), size.height)
        val colors = if (fullBleed) {
            listOf(color1.copy(alpha = 0.96f), color2.copy(alpha = 0.88f), baseColor.copy(alpha = 0.98f))
        } else {
            listOf(color1.copy(alpha = 0.18f), color2.copy(alpha = 0.07f), Color.Transparent)
        }
        drawRect(brush = Brush.linearGradient(colors = colors, start = start, end = end))
    }
}

@Composable
fun AppleMusicSeekbar(
    progressProvider: () -> Float,
    onProgressChange: (Float) -> Unit,
    activeColor: Color = Color.White,
    trackColor: Color = Color.White.copy(alpha = 0.28f),
    modifier: Modifier = Modifier,
) {
    val motion = LocalMotionProfile.current
    var dragging by remember { mutableStateOf(false) }
    val barHeight by animateDpAsState(
        targetValue = if (dragging) 10.dp else 6.dp,
        animationSpec = motion.fastSpatial(),
        label = "amBarH",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onProgressChange((offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    change.consume()
                    onProgressChange((change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(barHeight)) {
            val p = progressProvider().coerceIn(0f, 1f)
            val r = size.height / 2f
            drawRoundRect(color = trackColor, size = size, cornerRadius = CornerRadius(r, r))
            val activeW = (size.width * p).coerceAtLeast(size.height)
            drawRoundRect(color = activeColor, size = Size(activeW.coerceAtMost(size.width), size.height), cornerRadius = CornerRadius(r, r))
        }
    }
}

@Composable
fun StraightExpressiveScrubber(
    progressProvider: () -> Float,
    onProgressChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = LocalLanguageTokens.current.primary,
    trackColor: Color = LocalLanguageTokens.current.surfaceHighest,
) {
    var dragging by remember { mutableStateOf(false) }
    val trackHeight by animateDpAsState(
        targetValue = if (dragging) 10.dp else 7.dp,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 520f),
        label = "m3eTrackH",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (dragging) 24.dp else 18.dp,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 520f),
        label = "m3eThumbH",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onProgressChange((offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    change.consume()
                    onProgressChange((change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(26.dp)) {
            val p = progressProvider().coerceIn(0f, 1f)
            val cy = size.height / 2f
            val h = trackHeight.toPx()
            val r = h / 2f
            val thumbW = 4.5.dp.toPx()
            val thumbH = thumbHeight.toPx()
            val gap = 4.dp.toPx()
            val playheadX = (size.width * p).coerceIn(thumbW / 2f, size.width - thumbW / 2f)

            val activeEnd = (playheadX - thumbW / 2f - gap).coerceAtLeast(0f)
            if (activeEnd > 1f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, cy - h / 2f),
                    size = Size(activeEnd, h),
                    cornerRadius = CornerRadius(r, r),
                )
            }

            val inactiveStart = (playheadX + thumbW / 2f + gap).coerceAtMost(size.width)
            val inactiveW = (size.width - inactiveStart).coerceAtLeast(0f)
            if (inactiveW > 1f) {
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(inactiveStart, cy - h / 2f),
                    size = Size(inactiveW, h),
                    cornerRadius = CornerRadius(r, r),
                )
            }

            drawRoundRect(
                color = activeColor,
                topLeft = Offset(playheadX - thumbW / 2f, cy - thumbH / 2f),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(thumbW / 2f, thumbW / 2f),
            )
        }
    }
}

@Composable
fun SelectedProgressScrubber(
    style: ProgressStyle,
    progressProvider: () -> Float,
    onProgressChange: (Float) -> Unit,
    activeColor: Color = LocalLanguageTokens.current.primary,
    trackColor: Color = LocalLanguageTokens.current.surfaceHighest,
) {
    when (style) {
        ProgressStyle.REGULAR -> StraightExpressiveScrubber(
            progressProvider = progressProvider,
            onProgressChange = onProgressChange,
            activeColor = activeColor,
            trackColor = trackColor,
        )
        ProgressStyle.MIDNIGHT_GLASS -> AppleMusicSeekbar(
            progressProvider = progressProvider,
            onProgressChange = onProgressChange,
            activeColor = activeColor,
            trackColor = trackColor.copy(alpha = 0.35f),
        )
        ProgressStyle.BOP_SIMPLE -> StraightExpressiveScrubber(
            progressProvider = progressProvider,
            onProgressChange = onProgressChange,
            activeColor = LocalLanguageTokens.current.outline,
            trackColor = LocalLanguageTokens.current.surfaceHigh,
        )
    }
}

fun Modifier.bottomAlphaFade(startFraction: Float = 0.55f): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Black,
                startFraction to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }

fun Modifier.topBottomFeatherFade(
    topFraction: Float = 0.10f,
    bottomFraction: Float = 0.80f,
): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.Transparent,
                topFraction to Color.Black,
                bottomFraction to Color.Black,
                1f to Color.Transparent,
            ),
            blendMode = BlendMode.DstIn,
        )
    }
