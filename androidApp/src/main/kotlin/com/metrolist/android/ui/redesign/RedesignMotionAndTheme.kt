package com.metrolist.android.ui.redesign

import android.app.Activity
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import kotlin.math.min
import kotlin.math.abs
import kotlinx.coroutines.delay
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import java.text.BreakIterator
import java.util.Locale

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.metrolist.shared.ui.settings.SettingsPageId

sealed interface RedesignRoute {
    data object Home : RedesignRoute
    data object Library : RedesignRoute
    data object Search : RedesignRoute
    data object History : RedesignRoute
    data object Downloads : RedesignRoute
    data class Album(val id: String, val title: String, val subtitle: String, val artworkUrl: String?) : RedesignRoute
    data class Playlist(val id: String, val title: String, val subtitle: String, val artworkUrl: String?) : RedesignRoute
    data class Artist(val id: String, val name: String, val artworkUrl: String?) : RedesignRoute
    data object Player : RedesignRoute
    data object Lyrics : RedesignRoute
    data object Settings : RedesignRoute
    data class NativeSettings(val initialPage: SettingsPageId? = null, val title: String = "Settings") : RedesignRoute
    data object Login : RedesignRoute
}

@Immutable
data class SyncotubeChromeColors(
    val dockSurface: Color,
    val dockOnSurface: Color,
    val dockOnSurfaceMuted: Color,
    val dockPillActive: Color,
    val dockPillActiveContent: Color,
    val miniSurface: Color,
    val miniOnSurface: Color,
    val miniOnSurfaceMuted: Color,
    val topPillSurface: Color,
    val topPillContent: Color,
    val mediaPillSurface: Color,
    val mediaPillContent: Color,
    val toastSurface: Color,
    val toastOnSurface: Color,
    val divider: Color,
)

val LocalSyncotubeChrome = compositionLocalOf {
    SyncotubeChromeColors(
        dockSurface = Color.White,
        dockOnSurface = Color(0xFF1B181C),
        dockOnSurfaceMuted = Color(0xFF5A535D),
        dockPillActive = Color(0xFFEBDCE4),
        dockPillActiveContent = Color(0xFF2B1823),
        miniSurface = Color(0xFFEBE2E7),
        miniOnSurface = Color(0xFF1B181C),
        miniOnSurfaceMuted = Color(0xFF5A535D),
        topPillSurface = Color.White,
        topPillContent = Color(0xFF1B181C),
        mediaPillSurface = Color(0xFF141518),
        mediaPillContent = Color.White,
        toastSurface = Color(0xFF302D31),
        toastOnSurface = Color(0xFFF4EFF4),
        divider = Color(0xFF1B181C).copy(alpha = 0.075f),
    )
}


object RedesignTokens {
    val space0 = 0.dp
    val space1 = 4.dp
    val space2 = 8.dp
    val space3 = 12.dp
    val space4 = 16.dp
    val space5 = 20.dp
    val space6 = 24.dp
    val space7 = 28.dp
    val space8 = 32.dp
    val space9 = 40.dp
    val space10 = 48.dp

    val touchTargetMin = 48.dp
    val iconStandard = 20.dp
    val iconProminent = 24.dp
    val iconHero = 28.dp

    val shapeExtraSmall = RoundedCornerShape(4.dp)
    val shapeSmall = RoundedCornerShape(8.dp)
    val shapeMedium = RoundedCornerShape(12.dp)
    val shapeLarge = RoundedCornerShape(16.dp)
    val shapeExtraLarge = RoundedCornerShape(24.dp)
    val shapeFull = CircleShape
}

object RedesignMotion {
    val FastOutSlowIn = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

    /** Expressive Clock–inspired airy, nimble spring (light, responsive, zero bloat). */
    fun <T> spatialSpring(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.88f, stiffness = 580f)

    /** Critically-damped snappy spring for zero-sum dock dimensions so capsules never collide. */
    fun dockDpSpring(): FiniteAnimationSpec<Dp> = spring(dampingRatio = 0.93f, stiffness = 780f)

    /** Featherweight opacity/color transitions. */
    fun <T> effectsTween(durationMs: Int = 160): FiniteAnimationSpec<T> = tween(durationMs, easing = FastOutSlowIn)

    /** Smooth, uninterrupted Mini-Player <-> Full-Player expansion spring. */
    fun playerExpandSpring(): FiniteAnimationSpec<Float> = spring(dampingRatio = 0.88f, stiffness = 540f)
}

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            AndroidSettings.Global.getFloat(
                context.contentResolver,
                AndroidSettings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Lively, featherweight tactile press micro-spring (inspired by Expressive Clock's elastic tap).
 * Scales down subtly on finger down and snaps back lightly on release without blocking clicks.
 */
fun Modifier.elasticPress(pressedScale: Float = 0.968f): Modifier = composed {
    val reduceMotion = rememberReduceMotion()
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 720f),
        label = "elasticPress",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
}

fun segmentedCardShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(6.dp)
}

private val LightNeutralFallback = lightColorScheme(
    primary = Color(0xFF7C4D69),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD8EC),
    onPrimaryContainer = Color(0xFF311025),
    secondaryContainer = Color(0xFFEBDCE4),
    onSecondaryContainer = Color(0xFF2B1823),
    surface = Color(0xFFF6F2F4),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFEAF0),
    surfaceContainer = Color(0xFFE8E2E8),
    surfaceContainerHigh = Color(0xFFE0D9E1),
    onSurface = Color(0xFF1B181C),
    onSurfaceVariant = Color(0xFF5A535D),
)

private val DarkNeutralFallback = darkColorScheme(
    primary = Color(0xFFEBB3D3),
    onPrimary = Color(0xFF49213A),
    primaryContainer = Color(0xFF623751),
    onPrimaryContainer = Color(0xFFFFD8EC),
    secondaryContainer = Color(0xFF3D3039),
    onSecondaryContainer = Color(0xFFF3DDE8),
    surface = Color(0xFF121014),
    surfaceContainerLowest = Color(0xFF1D1920),
    surfaceContainerLow = Color(0xFF1A171C),
    surfaceContainer = Color(0xFF221E25),
    surfaceContainerHigh = Color(0xFF2B262F),
    onSurface = Color(0xFFF2EDF4),
    onSurfaceVariant = Color(0xFFB3A9B8),
)

@Composable
fun SyncotubeRedesignTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkNeutralFallback
        else -> LightNeutralFallback
    }
    val scheme = if (darkTheme && pureBlack) {
        baseScheme.copy(
            surface = Color.Black,
            background = Color.Black,
            surfaceContainerLowest = Color(0xFF0E0C10),
            surfaceContainerLow = Color(0xFF141217),
        )
    } else {
        baseScheme
    }
    val chrome = if (darkTheme) {
        SyncotubeChromeColors(
            dockSurface = scheme.surfaceContainerHigh,
            dockOnSurface = scheme.onSurface,
            dockOnSurfaceMuted = scheme.onSurfaceVariant,
            dockPillActive = scheme.secondaryContainer,
            dockPillActiveContent = scheme.onSecondaryContainer,
            miniSurface = scheme.surfaceContainer,
            miniOnSurface = scheme.onSurface,
            miniOnSurfaceMuted = scheme.onSurfaceVariant,
            topPillSurface = scheme.surfaceContainerHigh,
            topPillContent = scheme.onSurface,
            mediaPillSurface = Color(0xFF141518),
            mediaPillContent = Color.White,
            toastSurface = scheme.inverseSurface,
            toastOnSurface = scheme.inverseOnSurface,
            divider = scheme.onSurface.copy(alpha = 0.08f),
        )
    } else {
        SyncotubeChromeColors(
            dockSurface = scheme.surfaceContainerLowest,
            dockOnSurface = scheme.onSurface,
            dockOnSurfaceMuted = scheme.onSurfaceVariant,
            dockPillActive = scheme.secondaryContainer,
            dockPillActiveContent = scheme.onSecondaryContainer,
            miniSurface = scheme.surfaceContainerHigh,
            miniOnSurface = scheme.onSurface,
            miniOnSurfaceMuted = scheme.onSurfaceVariant,
            topPillSurface = scheme.surfaceContainerLowest,
            topPillContent = scheme.onSurface,
            mediaPillSurface = Color(0xFF141518),
            mediaPillContent = Color.White,
            toastSurface = scheme.inverseSurface,
            toastOnSurface = scheme.inverseOnSurface,
            divider = scheme.onSurface.copy(alpha = 0.075f),
        )
    }
    CompositionLocalProvider(LocalSyncotubeChrome provides chrome) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
fun RedesignSystemBarsEffect(darkContentScreen: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkContentScreen
        controller.isAppearanceLightNavigationBars = !darkContentScreen
    }
}

/**
 * Clamps an artwork-extracted color into a deep, luminous dark-mode Player backdrop (HSV V in 0.12..0.22)
 * so white controls maintain >10:1 contrast while preserving the album's hue.
 */
fun clampPlayerAmbientColor(extracted: Color?): Color {
    if (extracted == null) return Color(0xFF16131C)
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (extracted.red * 255f).toInt().coerceIn(0, 255),
        (extracted.green * 255f).toInt().coerceIn(0, 255),
        (extracted.blue * 255f).toInt().coerceIn(0, 255),
        hsv,
    )
    hsv[1] = hsv[1].coerceIn(0.24f, 0.56f)
    hsv[2] = hsv[2].coerceIn(0.11f, 0.21f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

internal fun mechanicalSlotKeys(text: String): List<Pair<Int, Char>> {
    val len = text.length
    return text.mapIndexed { idx, ch -> (len - 1 - idx) to ch }
}

internal fun mechanicalCells(text: String): List<String> {
    val it = BreakIterator.getCharacterInstance(Locale.ROOT).apply { setText(text) }
    return buildList {
        var start = it.first()
        var end = it.next()
        while (end != BreakIterator.DONE) {
            add(text.substring(start, end))
            start = end
            end = it.next()
        }
    }
}

internal fun mechanicalStagger(index: Int): Int = (index * 18).coerceAtMost(72)

private data class MechanicalGlyph(val text: String, val index: Int, val glyph: String)

/**
 * Ported from expressive-clock-for-reference- MechanicalText.kt:
 * - Grapheme-aware character segmentation via BreakIterator
 * - Per-character 18ms stagger (capped at 72ms), spring(1f, 420f) enter, 180ms FastOutSlowIn exit, 230ms tilt
 * - Paragraph kerning preservation via TextMeasurer + clipRect for ordinary text, tabular digits for numbers
 * - Fixed viewport height so title/artist/timestamp transitions never shift surrounding controls
 */
@Composable
fun MechanicalText(
    text: String,
    color: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    digits: Boolean = false,
    centered: Boolean = false,
    minWidth: Dp = 0.dp,
) {
    val reduceMotion = rememberReduceMotion()
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val resolvedStyle = remember(style, digits) {
        if (digits) style.copy(fontFeatureSettings = "tnum") else style
    }
    val cells = remember(text) { mechanicalCells(text) }
    var previousText by remember { mutableStateOf(text) }
    var retainedCount by remember { mutableStateOf(cells.size) }
    val previousCells = remember(previousText) { mechanicalCells(previousText) }
    val changed = remember(text, previousText) {
        cells.indices.filter { cells[it] != previousCells.getOrNull(it) }
    }
    SideEffect {
        previousText = text
        retainedCount = maxOf(retainedCount, cells.size)
    }

    val viewportHeight = with(density) {
        val lh = if (resolvedStyle.lineHeight.value.isFinite()) resolvedStyle.lineHeight else resolvedStyle.fontSize * 1.3f
        lh.toDp()
    }

    BoxWithConstraints(
        modifier = modifier
            .then(if (minWidth > 0.dp) Modifier.widthIn(min = minWidth) else Modifier)
            .height(viewportHeight)
            .clearAndSetSemantics { contentDescription = text },
    ) {
        val rawWidth = measurer.measure(text.ifEmpty { " " }, resolvedStyle).size.width.toFloat()
        val availPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val fit = minOf(1f, availPx / rawWidth.coerceAtLeast(1f))
        val fitted = resolvedStyle.copy(
            fontSize = resolvedStyle.fontSize * fit,
            lineHeight = resolvedStyle.lineHeight * fit,
        )

        if (reduceMotion || text.isEmpty()) {
            Text(
                text = text,
                style = fitted,
                color = color,
                maxLines = 1,
                modifier = Modifier.align(if (centered) Alignment.Center else Alignment.CenterStart),
            )
        } else {
            val digitWidth = (0..9).maxOf { measurer.measure(it.toString(), fitted).size.width }.toFloat()
            val paragraph = measurer.measure(text, fitted)
            var offset = 0
            val widths = cells.map { glyph ->
                val start = paragraph.getHorizontalPosition(offset, usePrimaryDirection = true)
                offset += glyph.length
                val end = paragraph.getHorizontalPosition(offset, usePrimaryDirection = true)
                if (digits && glyph.firstOrNull()?.isDigit() == true) digitWidth else abs(end - start)
            }
            val fullWidth = widths.sum()
            val measuredCellWidth = maxOf(
                digitWidth,
                (cells + previousCells + "W").maxOfOrNull { measurer.measure(it, fitted).size.width.toFloat() } ?: 1f,
            )
            var widestCell by remember(fitted) { mutableFloatStateOf(measuredCellWidth) }
            val cellWidth = maxOf(widestCell, measuredCellWidth)
            SideEffect { widestCell = cellWidth }

            val startOrigin = if (centered) (availPx - fullWidth) / 2f else 0f

            repeat(maxOf(retainedCount, cells.size)) { index ->
                val char = cells.getOrElse(index) { " " }
                val before = widths.take(index).sum()
                val centre = startOrigin + before + widths.getOrElse(index) { 0f } / 2f
                val position by animateFloatAsState(
                    targetValue = centre - cellWidth / 2f,
                    animationSpec = tween(if (digits) 250 else 420, easing = FastOutSlowInEasing),
                    label = "reelPos_$index",
                )
                var staged by remember {
                    mutableStateOf(MechanicalGlyph(previousText, index, previousCells.getOrElse(index) { "" }))
                }
                LaunchedEffect(text, char) {
                    val next = MechanicalGlyph(text, index, char)
                    if (next != staged) {
                        val rank = if (digits) changed.indexOf(index).coerceAtLeast(0) else index
                        delay(mechanicalStagger(rank).toLong())
                        staged = next
                    }
                }
                AnimatedContent(
                    targetState = staged,
                    modifier = Modifier
                        .width(with(density) { cellWidth.toDp() })
                        .fillMaxHeight()
                        .graphicsLayer { translationX = position }
                        .clipToBounds(),
                    contentAlignment = Alignment.Center,
                    transitionSpec = {
                        ((slideInVertically(spring(dampingRatio = 1f, stiffness = 420f)) { it } + fadeIn(tween(100))) togetherWith
                            (slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(100))))
                            .using(SizeTransform(clip = true))
                    },
                    label = "mechCell_$index",
                ) { reel ->
                    val tilt by transition.animateFloat(
                        transitionSpec = { tween(230) },
                        label = "reelTilt_$index",
                    ) { state ->
                        when (state) {
                            EnterExitState.PreEnter -> -35f
                            EnterExitState.Visible -> 0f
                            EnterExitState.PostExit -> 35f
                        }
                    }
                    val glyphModifier = Modifier.graphicsLayer {
                        rotationX = tilt
                        cameraDistance = size.height * 8f
                        transformOrigin = TransformOrigin.Center
                    }
                    if (digits) {
                        Text(reel.glyph, style = fitted, color = color, maxLines = 1, modifier = glyphModifier)
                    } else {
                        val source = remember(reel.text, fitted) { measurer.measure(reel.text.ifEmpty { " " }, fitted) }
                        val sourceCells = remember(reel.text) { mechanicalCells(reel.text) }
                        val startOffset = sourceCells.take(reel.index).sumOf { it.length }
                        val endOffset = startOffset + (sourceCells.getOrNull(reel.index)?.length ?: 0)
                        val startX = source.getHorizontalPosition(startOffset.coerceAtMost(reel.text.length), true)
                        val endX = source.getHorizontalPosition(endOffset.coerceAtMost(reel.text.length), true)
                        val advance = abs(endX - startX)
                        Canvas(glyphModifier.width(with(density) { cellWidth.toDp() }).height(viewportHeight)) {
                            if (advance > 0f && reel.text.isNotEmpty()) {
                                val left = (size.width - advance) / 2f
                                clipRect(left = left, right = left + advance) {
                                    drawText(
                                        textLayoutResult = source,
                                        color = color,
                                        topLeft = Offset(left - min(startX, endX), (size.height - source.size.height) / 2f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
