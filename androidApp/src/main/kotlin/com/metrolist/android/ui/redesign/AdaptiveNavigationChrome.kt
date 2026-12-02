package com.metrolist.android.ui.redesign

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class NavDockMode {
    ROOT_TABS,
    SEARCH,
    PLAYER,
    SUB_PAGE,
    HIDDEN,
}

fun computeHysteresisTab(u: Float, currentTab: Int, hysteresis: Float = 0.12f): Int = when {
    currentTab < 2 && u > (currentTab + 1) + hysteresis -> currentTab + 1
    currentTab > 0 && u < currentTab - hysteresis -> currentTab - 1
    else -> currentTab
}

@Stable
data class ContextMenuTarget(
    val song: SongItem,
    val isLiked: Boolean,
    val isOffline: Boolean,
)

@Stable
class ContextMenuDragController(
    private val scope: CoroutineScope,
    private val onCommitAction: (String, SongItem) -> Unit,
) {
    var activeTarget by mutableStateOf<ContextMenuTarget?>(null)
    var anchorPoint by mutableStateOf<Offset?>(null)
    var autoDismiss3s by mutableStateOf(false)
    var hoveredId by mutableStateOf<String?>(null)
    val rowBounds = mutableStateMapOf<String, Rect>()

    private var dragOrigin: Offset = Offset.Zero
    private var maxDx: Float = 0f
    private var draggedInSession: Boolean = false

    fun open(song: SongItem, isLiked: Boolean, isOffline: Boolean, anchor: Offset?, fromLongPress: Boolean) {
        rowBounds.clear()
        activeTarget = ContextMenuTarget(song, isLiked, isOffline)
        anchorPoint = anchor
        autoDismiss3s = fromLongPress
        hoveredId = null
        dragOrigin = anchor ?: Offset.Zero
        maxDx = 0f
        draggedInSession = false
    }

    fun dismiss() {
        activeTarget = null
        hoveredId = null
    }

    fun updatePointer(rootPoint: Offset, haptic: HapticFeedback) {
        if (activeTarget == null) return
        val dx = rootPoint.x - dragOrigin.x
        if (abs(dx) > abs(maxDx)) maxDx = dx
        if ((rootPoint - dragOrigin).getDistance() > 12f) draggedInSession = true

        val hit = rowBounds.entries.firstOrNull { (_, r) -> r.contains(rootPoint) }?.key
        if (hit != hoveredId) {
            hoveredId = hit
            if (hit != null) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    fun endPointer(haptic: HapticFeedback) {
        val targetObj = activeTarget ?: return
        val actionId = hoveredId
        hoveredId = null

        if (abs(maxDx) > 135f && actionId == null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            dismiss()
            return
        }
        if (draggedInSession && actionId != null) {
            onCommitAction(actionId, targetObj.song)
            dismiss()
        }
    }
}

private data class ZeroSumSpec(
    val leftW: Float,
    val leftGap: Float,
    val centerW: Float,
    val rightGap: Float,
    val rightW: Float,
)

private fun zeroSumSpecFor(mode: NavDockMode, selectedRootTab: Int): ZeroSumSpec = when (mode) {
    NavDockMode.ROOT_TABS -> if (selectedRootTab == 0) {
        ZeroSumSpec(0f, 0f, 263f, 9f, 52f)
    } else {
        ZeroSumSpec(0f, 0f, 264f, 0f, 0f)
    }
    NavDockMode.SEARCH -> ZeroSumSpec(52f, 8f, 204f, 8f, 52f)
    NavDockMode.PLAYER -> ZeroSumSpec(52f, 8f, 204f, 8f, 52f)
    NavDockMode.SUB_PAGE -> ZeroSumSpec(52f, 8f, 204f, 8f, 52f)
    NavDockMode.HIDDEN -> ZeroSumSpec(0f, 0f, 263f, 9f, 52f)
}

@Composable
fun FloatingPillTopHeader(
    title: String,
    subtitle: String,
    onOpenLanguageSwitcher: () -> Unit,
    clockFlipEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val language = LocalDesignLanguage.current
    val tokens = LocalLanguageTokens.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(subtitle.uppercase(), style = MaterialTheme.typography.labelSmall, color = tokens.onSurfaceVariant)
            if (clockFlipEnabled) {
                AnimatedContent(
                    targetState = title,
                    transitionSpec = {
                        (slideInVertically(tween(180)) { it / 2 } + fadeIn(tween(140)))
                            .togetherWith(slideOutVertically(tween(140)) { -it / 2 } + fadeOut(tween(110)))
                    },
                    label = "clockFlipTitle",
                ) { currentTitle ->
                    Text(currentTitle, style = MaterialTheme.typography.displaySmall, color = tokens.onBackground)
                }
            } else if (language.usesRollingText) {
                DesignLabMechanicalText(text = title, style = MaterialTheme.typography.displaySmall, color = tokens.onBackground)
            } else {
                Text(title, style = MaterialTheme.typography.displaySmall, color = tokens.onBackground)
            }
        }
        Spacer(Modifier.width(10.dp))
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(tokens.surface.copy(alpha = 0.90f))
                .border(1.dp, tokens.outline, CircleShape)
                .langPress(onClick = onOpenLanguageSwitcher)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(MetrolistIcons.Outlined.Tune, contentDescription = "Theme Studio", tint = tokens.primary, modifier = Modifier.size(16.dp))
            Text(language.shortName, style = MaterialTheme.typography.labelMedium, color = tokens.onSurface)
        }
    }
}

@Composable
fun AdaptiveBottomChrome(
    dockMode: NavDockMode,
    selectedRootTab: Int,
    pagerProgress: Float,
    centerTitle: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit = {},
    isScrolled: Boolean,
    predictiveBackProgress: Float,
    currentSong: SongItem?,
    currentSongLiked: Boolean,
    currentSongOffline: Boolean,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    durationMs: Long,
    volume: Float,
    longPressBarMode: LongPressBarMode,
    menuController: ContextMenuDragController,
    onVolumeChange: (Float) -> Unit,
    onSeek: (Float) -> Unit,
    onSelectRootTab: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPlayer: () -> Unit,
    onDragPlayerExpand: (Float) -> Unit,
    onDragPlayerEnd: (Float) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenCast: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onBack: () -> Unit,
    onOpenDesignStudio: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalDesignLanguage.current
    val tokens = LocalLanguageTokens.current

    val isDarkStage = tokens.isDark ||
        ((dockMode == NavDockMode.PLAYER || centerTitle == "Lyrics") && language == DesignLanguage.LITETUNE_RENDITION_I)

    var popupBarOpen by remember { mutableStateOf(false) }
    var popupAutoDismissToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(dockMode) { popupBarOpen = false }
    LaunchedEffect(popupAutoDismissToken) {
        if (popupAutoDismissToken > 0 && popupBarOpen) {
            delay(3000L)
            popupBarOpen = false
        }
    }

    if (dockMode == NavDockMode.HIDDEN) return

    val bottomInsetPadding = WindowInsets.ime.union(WindowInsets.navigationBars).asPaddingValues().calculateBottomPadding()
    val popupValueProvider: () -> Float = if (longPressBarMode == LongPressBarMode.VOLUME) {
        { volume }
    } else {
        progressProvider
    }
    val onPopupValueChange: (Float) -> Unit = if (longPressBarMode == LongPressBarMode.VOLUME) onVolumeChange else onSeek

    val playerLiftDp = if (dockMode == NavDockMode.PLAYER) (-22).dp else 0.dp
    val animatedLift by animateDpAsState(playerLiftDp, spring(dampingRatio = 1.0f, stiffness = 420f), label = "barLift")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (language.dockStyle != DockStyle.SOMA_HARDWARE_DECK || dockMode != NavDockMode.ROOT_TABS) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (dockMode == NavDockMode.ROOT_TABS) 96.dp else 118.dp)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.38f to (if (isDarkStage) Color.Black.copy(alpha = 0.26f) else tokens.background.copy(alpha = 0.86f)),
                            1f to (if (isDarkStage) Color.Black.copy(alpha = 0.50f) else tokens.background),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = animatedLift)
                .padding(bottom = if (language.dockStyle == DockStyle.SOMA_HARDWARE_DECK && dockMode == NavDockMode.ROOT_TABS) 0.dp else bottomInsetPadding + 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(
                visible = popupBarOpen,
                enter = fadeIn(tween(140)) + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Bottom),
            ) {
                val barShape = RoundedCornerShape(tokens.dockRadius)
                val barBg = if (isDarkStage) Color(0xCC221D2E) else tokens.dockContainer
                val fillCol = if (isDarkStage) Color.White.copy(alpha = 0.30f) else tokens.dockActiveChip
                val fgCol = if (isDarkStage) Color.White else tokens.dockOnContainer
                val latestOnPopup by rememberUpdatedState(onPopupValueChange)
                val curPopupVal = popupValueProvider().coerceIn(0f, 1f)

                Surface(
                    shape = barShape,
                    color = barBg,
                    shadowElevation = if (isDarkStage) 0.dp else 10.dp,
                    modifier = Modifier
                        .width(204.dp)
                        .height(54.dp)
                        .border(1.dp, if (isDarkStage) Color.White.copy(alpha = 0.16f) else tokens.outline, barShape)
                        .pointerInput(Unit) {
                            detectTapGestures { off ->
                                latestOnPopup((off.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
                                popupAutoDismissToken++
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(onDragEnd = { popupBarOpen = false }) { change, _ ->
                                change.consume()
                                latestOnPopup((change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
                            }
                        },
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.fillMaxWidth(curPopupVal).fillMaxHeight().background(fillCol))
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    if (longPressBarMode == LongPressBarMode.VOLUME) MetrolistIcons.AutoMirrored.Filled.VolumeUp else MetrolistIcons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = fgCol,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(if (longPressBarMode == LongPressBarMode.VOLUME) "Volume" else "Seek", style = MaterialTheme.typography.labelLarge, color = fgCol)
                            }
                            Text(
                                text = if (longPressBarMode == LongPressBarMode.VOLUME) {
                                    "${(curPopupVal * 100).toInt()}%"
                                } else {
                                    formatDesignLabMs((durationMs * curPopupVal).toLong())
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                color = fgCol,
                            )
                        }
                    }
                }
            }

            when {
                dockMode == NavDockMode.ROOT_TABS && language.dockStyle == DockStyle.SOMA_HARDWARE_DECK -> {
                    SomaFlushHardwareDeck(
                        selectedRootTab = selectedRootTab,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        bottomInset = bottomInsetPadding,
                        onSelectRootTab = onSelectRootTab,
                        onOpenSearch = onOpenSearch,
                        onOpenPlayer = onOpenPlayer,
                        onDragPlayerExpand = onDragPlayerExpand,
                        onDragPlayerEnd = onDragPlayerEnd,
                        onTogglePlay = onTogglePlay,
                    )
                }
                dockMode == NavDockMode.ROOT_TABS && language.dockStyle == DockStyle.BOP_KEYCAP_DOCK -> {
                    BopKeycap4Dock(
                        selectedRootTab = selectedRootTab,
                        onSelectRootTab = onSelectRootTab,
                        onOpenSearch = onOpenSearch,
                    )
                }
                else -> {
                    ZeroSum3CapsuleMorphingBar(
                        dockMode = dockMode,
                        selectedRootTab = selectedRootTab,
                        pagerProgress = pagerProgress,
                        centerTitle = centerTitle,
                        searchQuery = searchQuery,
                        onSearchQueryChange = onSearchQueryChange,
                        onSearchSubmit = onSearchSubmit,
                        isScrolled = isScrolled && dockMode == NavDockMode.ROOT_TABS,
                        isDarkStage = isDarkStage,
                        predictiveBackProgress = predictiveBackProgress,
                        currentSong = currentSong,
                        currentSongLiked = currentSongLiked,
                        currentSongOffline = currentSongOffline,
                        isPlaying = isPlaying,
                        progressProvider = progressProvider,
                        popupValueProvider = popupValueProvider,
                        menuController = menuController,
                        onPopupValueChange = onPopupValueChange,
                        onOpenPopup = { popupBarOpen = true },
                        onDismissPopupImmediate = { popupBarOpen = false },
                        onSchedulePopupAutoDismiss = { popupAutoDismissToken++ },
                        onSelectRootTab = onSelectRootTab,
                        onOpenSearch = onOpenSearch,
                        onOpenPlayer = onOpenPlayer,
                        onOpenLyrics = onOpenLyrics,
                        onOpenQueue = onOpenQueue,
                        onOpenCast = onOpenCast,
                        onTogglePlay = onTogglePlay,
                        onPrevTrack = onPrevTrack,
                        onNextTrack = onNextTrack,
                        onBack = onBack,
                        onOpenDesignStudio = onOpenDesignStudio,
                        onShowToast = onShowToast,
                    )
                }
            }
        }
    }
}

@Composable
private fun ZeroSum3CapsuleMorphingBar(
    dockMode: NavDockMode,
    selectedRootTab: Int,
    pagerProgress: Float,
    centerTitle: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    isScrolled: Boolean,
    isDarkStage: Boolean,
    predictiveBackProgress: Float,
    currentSong: SongItem?,
    currentSongLiked: Boolean,
    currentSongOffline: Boolean,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    popupValueProvider: () -> Float,
    menuController: ContextMenuDragController,
    onPopupValueChange: (Float) -> Unit,
    onOpenPopup: () -> Unit,
    onDismissPopupImmediate: () -> Unit,
    onSchedulePopupAutoDismiss: () -> Unit,
    onSelectRootTab: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenCast: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onBack: () -> Unit,
    onOpenDesignStudio: () -> Unit,
    onShowToast: (String) -> Unit,
) {
    val language = LocalDesignLanguage.current
    val tokens = LocalLanguageTokens.current
    val motion = LocalMotionProfile.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val lockedSpring = spring<Float>(dampingRatio = 1.0f, stiffness = 540f)
    val focusRequester = remember { FocusRequester() }
    var rightOrigin by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(dockMode) {
        if (dockMode == NavDockMode.SEARCH) {
            delay(120L)
            runCatching { focusRequester.requestFocus() }
        }
    }

    val currentSpec = zeroSumSpecFor(dockMode, selectedRootTab)
    val rootSpec = zeroSumSpecFor(NavDockMode.ROOT_TABS, selectedRootTab)
    val scrubbing = predictiveBackProgress > 0.002f && dockMode != NavDockMode.ROOT_TABS

    val leftW by animateFloatAsState(if (scrubbing) lerp(currentSpec.leftW, rootSpec.leftW, predictiveBackProgress) else currentSpec.leftW, lockedSpring, label = "leftW")
    val leftGap by animateFloatAsState(if (scrubbing) lerp(currentSpec.leftGap, rootSpec.leftGap, predictiveBackProgress) else currentSpec.leftGap, lockedSpring, label = "leftGap")
    val centerW by animateFloatAsState(if (scrubbing) lerp(currentSpec.centerW, rootSpec.centerW, predictiveBackProgress) else currentSpec.centerW, lockedSpring, label = "centerW")
    val rightGap by animateFloatAsState(if (scrubbing) lerp(currentSpec.rightGap, rootSpec.rightGap, predictiveBackProgress) else currentSpec.rightGap, lockedSpring, label = "rightGap")
    val rightW by animateFloatAsState(if (scrubbing) lerp(currentSpec.rightW, rootSpec.rightW, predictiveBackProgress) else currentSpec.rightW, lockedSpring, label = "rightW")

    val shrinkScale by animateFloatAsState(if (isScrolled) 0.90f else 1f, motion.spatialSpring(), label = "safariShrink")

    val isPlayerSquircle = dockMode == NavDockMode.PLAYER
    val barHeight by animateDpAsState(if (isPlayerSquircle) 50.dp else 54.dp, spring(dampingRatio = 1.0f, stiffness = 480f), label = "barH")
    val capsuleShape = RoundedCornerShape(if (isPlayerSquircle) 20.dp else tokens.dockRadius)

    val capBg = when {
        isPlayerSquircle && isDarkStage -> Color.White.copy(alpha = 0.18f)
        isDarkStage -> Color(0xCC1B1626)
        else -> tokens.dockContainer
    }
    val capFg = if (isDarkStage) Color.White else tokens.dockOnContainer
    val rightBg = when {
        isPlayerSquircle && isDarkStage -> Color.White.copy(alpha = 0.18f)
        isDarkStage -> Color(0xCC1B1626)
        else -> tokens.dockRightCapsule
    }
    val rightFg = if (isDarkStage) Color.White else tokens.dockOnRightCapsule
    val capBorder = if (isPlayerSquircle && isDarkStage) Color.Transparent else if (isDarkStage) Color.White.copy(alpha = 0.16f) else tokens.outline

    BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val fitScale = minOf(1f, ((maxWidth.value - 22f) / 324f).coerceAtLeast(0.76f))
        val finalScale = fitScale * shrinkScale

        Row(
            modifier = Modifier
                .height(barHeight)
                .graphicsLayer { scaleX = finalScale; scaleY = finalScale },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leftW > 0.5f) {
                val leftAlpha = (leftW / 22f).coerceIn(0f, 1f)
                Surface(
                    shape = capsuleShape,
                    color = capBg,
                    shadowElevation = if (isDarkStage) 0.dp else 8.dp,
                    modifier = Modifier
                        .width(leftW.dp)
                        .fillMaxHeight()
                        .alpha(leftAlpha)
                        .then(if (capBorder != Color.Transparent) Modifier.border(1.dp, capBorder, capsuleShape) else Modifier)
                        .langPress(onClick = { if (leftW > 20f) onBack() }),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (dockMode == NavDockMode.PLAYER) {
                            Icon(MetrolistIcons.Rounded.KeyboardArrowDown, contentDescription = "Collapse", tint = capFg, modifier = Modifier.size(22.dp))
                        } else {
                            Canvas(modifier = Modifier.size(20.dp)) {
                                val s = size.width / 24f
                                val strokeW = 2.2.dp.toPx()
                                drawLine(capFg, Offset(19f * s, 12f * s), Offset(5f * s, 12f * s), strokeW, StrokeCap.Round)
                                drawLine(capFg, Offset(12f * s, 5f * s), Offset(5f * s, 12f * s), strokeW, StrokeCap.Round)
                                drawLine(capFg, Offset(12f * s, 19f * s), Offset(5f * s, 12f * s), strokeW, StrokeCap.Round)
                            }
                        }
                    }
                }
            }
            if (leftGap > 0.2f) Spacer(Modifier.width(leftGap.dp))

            Surface(
                shape = capsuleShape,
                color = capBg,
                shadowElevation = if (isDarkStage) 0.dp else 8.dp,
                modifier = Modifier
                    .width(centerW.dp)
                    .fillMaxHeight()
                    .then(if (capBorder != Color.Transparent) Modifier.border(1.dp, capBorder, capsuleShape) else Modifier),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (dockMode == NavDockMode.SUB_PAGE) {
                        val fillTint = (if (isDarkStage) Color.White else tokens.primary).copy(alpha = 0.14f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val p = progressProvider().coerceIn(0f, 1f)
                            drawRect(color = fillTint, size = Size(size.width * p, size.height))
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
                        when (dockMode) {
                            NavDockMode.ROOT_TABS, NavDockMode.HIDDEN -> {
                                EqualThirdHysteresisTabsRow(
                                    selectedRootTab = selectedRootTab,
                                    pagerProgress = pagerProgress,
                                    onSelectRootTab = onSelectRootTab,
                                )
                            }
                            NavDockMode.SEARCH -> {
                                val focusManager = LocalFocusManager.current
                                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text("Search tracks, artists…", style = MaterialTheme.typography.bodyMedium, color = capFg.copy(alpha = 0.55f), maxLines = 1)
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = onSearchQueryChange,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(
                                            onSearch = {
                                                onSearchSubmit()
                                                focusManager.clearFocus()
                                            },
                                        ),
                                        textStyle = TextStyle(color = capFg, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                                        cursorBrush = SolidColor(tokens.primary),
                                        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                                    )
                                }
                            }
                            NavDockMode.PLAYER -> {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                ) {
                                    PlayerDockAction(MetrolistIcons.Filled.Lyrics, "Lyrics", capFg, onOpenLyrics)
                                    PlayerDockAction(MetrolistIcons.Rounded.Cast, "Cast", capFg, onOpenCast)
                                    PlayerDockAction(MetrolistIcons.AutoMirrored.Filled.QueueMusic, "Queue", capFg, onOpenQueue)
                                }
                            }
                            NavDockMode.SUB_PAGE -> {
                                FullRailInteractiveCenterBar(
                                    title = centerTitle,
                                    isPlaying = isPlaying,
                                    isDarkStage = isDarkStage,
                                    fgColor = capFg,
                                    popupValueProvider = popupValueProvider,
                                    onPopupValueChange = onPopupValueChange,
                                    onOpenPopup = onOpenPopup,
                                    onDismissPopupImmediate = onDismissPopupImmediate,
                                    onSchedulePopupAutoDismiss = onSchedulePopupAutoDismiss,
                                    onTogglePlay = onTogglePlay,
                                    onNextTrack = onNextTrack,
                                    onPrevTrack = onPrevTrack,
                                    onOpenPlayer = onOpenPlayer,
                                )
                            }
                        }
                    }
                }
            }

            if (rightGap > 0.2f) Spacer(Modifier.width(rightGap.dp))

            if (rightW > 0.5f) {
                val rightAlpha = (rightW / 22f).coerceIn(0f, 1f)
                val latestSong by rememberUpdatedState(currentSong)
                val latestLiked by rememberUpdatedState(currentSongLiked)
                val latestOffline by rememberUpdatedState(currentSongOffline)

                val rightInteractionMod = if (dockMode == NavDockMode.PLAYER && latestSong != null) {
                    Modifier
                        .onGloballyPositioned { rightOrigin = it.positionInRoot() }
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startPos = down.position
                                var menuTriggered = false
                                val holdJob: Job = scope.launch {
                                    delay(240L)
                                    val s = latestSong ?: return@launch
                                    menuTriggered = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    menuController.open(s, latestLiked, latestOffline, rightOrigin + startPos, fromLongPress = true)
                                }
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val change = ev.changes.firstOrNull() ?: break
                                    if (!change.pressed) {
                                        holdJob.cancel()
                                        if (menuTriggered) {
                                            menuController.endPointer(haptic)
                                        } else {
                                            latestSong?.let { s ->
                                                menuController.open(s, latestLiked, latestOffline, rightOrigin + startPos, fromLongPress = false)
                                            }
                                        }
                                        break
                                    }
                                    if (menuTriggered) {
                                        change.consume()
                                        menuController.updatePointer(rightOrigin + change.position, haptic)
                                    }
                                }
                            }
                        }
                } else {
                    Modifier.langPress(onClick = {
                        if (rightW > 20f) {
                            when (dockMode) {
                                NavDockMode.ROOT_TABS, NavDockMode.HIDDEN -> onOpenSearch()
                                NavDockMode.SEARCH -> if (searchQuery.isNotEmpty()) onSearchQueryChange("") else onShowToast("Type to search")
                                else -> onOpenDesignStudio()
                            }
                        }
                    })
                }

                Surface(
                    shape = capsuleShape,
                    color = rightBg,
                    shadowElevation = if (isDarkStage) 0.dp else 8.dp,
                    modifier = Modifier
                        .width(rightW.dp)
                        .fillMaxHeight()
                        .alpha(rightAlpha)
                        .then(if (capBorder != Color.Transparent) Modifier.border(1.dp, capBorder, capsuleShape) else Modifier)
                        .then(rightInteractionMod),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        val icon = when (dockMode) {
                            NavDockMode.ROOT_TABS, NavDockMode.HIDDEN -> MetrolistIcons.Filled.Search
                            NavDockMode.SEARCH -> if (searchQuery.isNotEmpty()) MetrolistIcons.Filled.Close else MetrolistIcons.Rounded.Mic
                            NavDockMode.PLAYER -> MetrolistIcons.Rounded.MoreVert
                            NavDockMode.SUB_PAGE -> MetrolistIcons.Outlined.Tune
                        }
                        Icon(icon, contentDescription = "Action", tint = rightFg, modifier = Modifier.size(21.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun EqualThirdHysteresisTabsRow(
    selectedRootTab: Int,
    pagerProgress: Float,
    onSelectRootTab: (Int) -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val haptic = LocalHapticFeedback.current
    val latestOnSelect by rememberUpdatedState(onSelectRootTab)
    val latestSelectedTab by rememberUpdatedState(selectedRootTab)

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPillPos by remember { mutableFloatStateOf(selectedRootTab.toFloat()) }

    val pillShape = RoundedCornerShape((tokens.dockRadius - 4.dp).coerceAtLeast(12.dp))
    val pillPos = if (isScrubbing) scrubPillPos.coerceIn(0f, 2f) else pagerProgress.coerceIn(0f, 2f)
    val highlightedIdx = pillPos.roundToInt().coerceIn(0, 2)

    val tabs = listOf(
        "Home" to MetrolistIcons.Filled.Home,
        "Library" to MetrolistIcons.Filled.LibraryMusic,
        "Settings" to MetrolistIcons.Filled.Settings,
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val startX = down.position.x
                    var dragged = false
                    var committedTab = latestSelectedTab

                    while (true) {
                        val ev = awaitPointerEvent()
                        val change = ev.changes.firstOrNull() ?: break
                        val x = change.position.x.coerceIn(0f, w)
                        if (!change.pressed) {
                            if (dragged) {
                                isScrubbing = false
                                val finalTab = ((x / w) * 3f).toInt().coerceIn(0, 2)
                                if (finalTab != committedTab) latestOnSelect(finalTab)
                            } else {
                                val tappedTab = ((startX / w) * 3f).toInt().coerceIn(0, 2)
                                latestOnSelect(tappedTab)
                            }
                            break
                        }
                        if (!dragged && abs(x - startX) > 10f) {
                            dragged = true
                            isScrubbing = true
                            committedTab = latestSelectedTab
                        }
                        if (dragged) {
                            change.consume()
                            val u = (x / w) * 3f
                            scrubPillPos = (u - 0.5f).coerceIn(0f, 2f)
                            val nextTab = computeHysteresisTab(u, committedTab)
                            if (nextTab != committedTab) {
                                committedTab = nextTab
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                latestOnSelect(nextTab)
                            }
                        }
                    }
                }
            },
    ) {
        val slotW = maxWidth / 3f

        Box(
            modifier = Modifier
                .offset(x = slotW * pillPos)
                .width(slotW)
                .fillMaxHeight()
                .padding(vertical = 4.dp)
                .clip(pillShape)
                .background(tokens.dockActiveChip),
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { idx, (label, icon) ->
                val isLit = idx == highlightedIdx
                val tint = if (isLit) tokens.dockOnActiveChip else tokens.dockOnContainer.copy(alpha = 0.68f)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp, fontWeight = if (isLit) FontWeight.Bold else FontWeight.Medium),
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                }
            }
        }
    }
}

@Composable
private fun FullRailInteractiveCenterBar(
    title: String,
    isPlaying: Boolean,
    isDarkStage: Boolean,
    fgColor: Color,
    popupValueProvider: () -> Float,
    onPopupValueChange: (Float) -> Unit,
    onOpenPopup: () -> Unit,
    onDismissPopupImmediate: () -> Unit,
    onSchedulePopupAutoDismiss: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val latestPopupProvider by rememberUpdatedState(popupValueProvider)
    val latestOnPopupChange by rememberUpdatedState(onPopupValueChange)
    val latestOnOpenPopup by rememberUpdatedState(onOpenPopup)
    val latestOnDismissImmediate by rememberUpdatedState(onDismissPopupImmediate)
    val latestOnScheduleDismiss by rememberUpdatedState(onSchedulePopupAutoDismiss)
    val latestOnTogglePlay by rememberUpdatedState(onTogglePlay)
    val latestOnNext by rememberUpdatedState(onNextTrack)
    val latestOnPrev by rememberUpdatedState(onPrevTrack)
    val latestOnOpenPlayer by rememberUpdatedState(onOpenPlayer)

    var dragPx by remember { mutableFloatStateOf(0f) }
    var holdingPopup by remember { mutableStateOf(false) }

    val animX by animateFloatAsState(dragPx, spring(dampingRatio = 1.0f, stiffness = 520f), label = "fullRailX")
    val pillScale by animateFloatAsState(if (holdingPopup) 1.08f else 1f, spring(dampingRatio = 0.72f, stiffness = 620f), label = "pauseScale")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 3.dp)
            .pointerInput(Unit) {
                val widthPx = size.width.toFloat().coerceAtLeast(120f)
                val maxTravelPx = (widthPx - with(density) { 44.dp.toPx() }).coerceAtLeast(80f)
                val pauseZonePx = with(density) { 48.dp.toPx() }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startX = down.position.x
                    val startedOnPause = startX <= pauseZonePx
                    var startVal = latestPopupProvider()
                    var inPopupMode = false
                    var adjustedInPopup = false
                    var passedCommit = false
                    var totalDx = 0f

                    val holdJob: Job = scope.launch {
                        delay(300L)
                        inPopupMode = true
                        holdingPopup = true
                        startVal = latestPopupProvider()
                        latestOnOpenPopup()
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            holdJob.cancel()
                            dragPx = 0f
                            if (inPopupMode) {
                                holdingPopup = false
                                if (adjustedInPopup) latestOnDismissImmediate() else latestOnScheduleDismiss()
                            } else if (totalDx > maxTravelPx * 0.50f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestOnNext()
                            } else if (totalDx < -48f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                latestOnPrev()
                            } else if (abs(totalDx) < 14f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (startedOnPause) latestOnTogglePlay() else latestOnOpenPlayer()
                            }
                            break
                        }
                        val dx = change.position.x - startX
                        totalDx = dx
                        if (inPopupMode) {
                            if (abs(dx) > 6f) {
                                adjustedInPopup = true
                                change.consume()
                                latestOnPopupChange((startVal + (dx / widthPx)).coerceIn(0f, 1f))
                            }
                        } else if (abs(dx) > 12f) {
                            holdJob.cancel()
                            change.consume()
                            dragPx = dx.coerceIn(-12f, maxTravelPx)
                            if (!passedCommit && dragPx > maxTravelPx * 0.50f) {
                                passedCommit = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val maxTravelPx = with(density) { (maxWidth - 40.dp).coerceAtLeast(80.dp).toPx() }
        val dragFraction = (animX / maxTravelPx).coerceIn(0f, 1f)

        Box(
            modifier = Modifier.fillMaxSize().padding(start = 46.dp, end = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = fgColor.copy(alpha = (1f - dragFraction * 1.6f).coerceIn(0f, 1f)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (dragFraction > 0.18f) {
                Text(
                    text = if (dragFraction > 0.50f) "RELEASE FOR NEXT →" else "SLIDE TO SKIP →",
                    style = MaterialTheme.typography.labelSmall,
                    color = fgColor.copy(alpha = (dragFraction * 1.1f).coerceIn(0f, 0.9f)),
                    maxLines = 1,
                )
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(animX.roundToInt(), 0) }
                .size(38.dp)
                .graphicsLayer { scaleX = pillScale; scaleY = pillScale }
                .clip(CircleShape)
                .background(if (isDarkStage) Color.White else tokens.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                contentDescription = "Play/Pause",
                tint = if (isDarkStage) Color(0xFF181422) else tokens.onPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun PlayerDockAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .langPress(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp), color = tint, maxLines = 1)
    }
}

@Composable
private fun SomaFlushHardwareDeck(
    selectedRootTab: Int,
    currentSong: SongItem?,
    isPlaying: Boolean,
    bottomInset: Dp,
    onSelectRootTab: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPlayer: () -> Unit,
    onDragPlayerExpand: (Float) -> Unit,
    onDragPlayerEnd: (Float) -> Unit,
    onTogglePlay: () -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val currentOnDrag by rememberUpdatedState(onDragPlayerExpand)
    val currentOnEnd by rememberUpdatedState(onDragPlayerEnd)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.surface)
            .padding(bottom = bottomInset + 6.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(0.5.dp).background(tokens.outline.copy(alpha = 0.5f)))
        if (currentSong != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var totalDy = 0f
                        detectVerticalDragGestures(
                            onDragStart = { totalDy = 0f },
                            onDragEnd = { currentOnEnd((-totalDy / 420f).coerceIn(0f, 1f)); totalDy = 0f },
                            onDragCancel = { currentOnEnd(0f); totalDy = 0f },
                        ) { change, dy ->
                            change.consume()
                            totalDy = (totalDy + dy).coerceAtMost(0f)
                            currentOnDrag((-totalDy / 420f).coerceIn(0f, 1f))
                        }
                    }
                    .langPress(onClick = onOpenPlayer)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (isPlaying) tokens.primary else tokens.onSurfaceVariant))
                DesignLabMechanicalText(
                    currentSong.title.uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    color = tokens.onSurface,
                    modifier = Modifier.weight(1f),
                )
                DotMatrixLedEqualizer(isPlaying = isPlaying, columns = 4, rows = 4)
                Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(tokens.surfaceHigh).langPress(onClick = onTogglePlay).padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(if (isPlaying) "PAUSE" else "PLAY", style = MaterialTheme.typography.labelSmall, color = tokens.onSurface)
                }
            }
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(tokens.outline.copy(alpha = 0.4f)))
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf("01 HOME" to 0, "02 LIB" to 1, "03 SET" to 2).forEach { (label, idx) ->
                val active = idx == selectedRootTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .offset(y = if (active) 2.dp else 0.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (active) tokens.dockActiveChip else tokens.surfaceHigh)
                        .langPress(onClick = { onSelectRootTab(idx) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                        color = if (active) tokens.dockOnActiveChip else tokens.onSurface,
                    )
                }
            }
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(4.dp)).background(tokens.primary).langPress(onClick = onOpenSearch),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MetrolistIcons.Filled.Search, contentDescription = "Search", tint = tokens.onPrimary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun BopKeycap4Dock(
    selectedRootTab: Int,
    onSelectRootTab: (Int) -> Unit,
    onOpenSearch: () -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val keys = listOf(
        Triple("HOME", tokens.primaryContainer, 0),
        Triple("LIB", tokens.primaryContainer, 1),
        Triple("SET", tokens.tertiaryContainer, 2),
        Triple("FIND", tokens.secondaryContainer, 3),
    )
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        keys.forEach { (label, fill, idx) ->
            val active = idx == selectedRootTab
            Box(modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.fillMaxWidth().height(48.dp).offset(y = 4.dp).clip(RoundedCornerShape(14.dp)).background(tokens.outline))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .offset(y = if (active) 2.dp else 0.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) fill else tokens.surface)
                        .border(2.dp, tokens.outline, RoundedCornerShape(14.dp))
                        .langPress(onClick = { if (idx == 3) onOpenSearch() else onSelectRootTab(idx) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black),
                        color = if (active) Color(0xFF1C1917) else tokens.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
fun LayeredContextMenuOverlay(
    controller: ContextMenuDragController,
    onAction: (String, SongItem) -> Unit,
) {
    val language = LocalDesignLanguage.current
    val tokens = LocalLanguageTokens.current
    val haptic = LocalHapticFeedback.current
    val target = controller.activeTarget
    val visible = target != null

    LaunchedEffect(visible, controller.autoDismiss3s, controller.hoveredId) {
        if (visible && controller.autoDismiss3s && controller.hoveredId == null) {
            delay(3000L)
            controller.dismiss()
        }
    }

    val menuRadius = when (language) {
        DesignLanguage.SOMA_UI -> 12.dp
        DesignLanguage.BOP_UI -> 18.dp
        else -> 22.dp
    }
    val menuShape = RoundedCornerShape(menuRadius)
    val menuBorder = if (language == DesignLanguage.BOP_UI) 2.dp else 1.dp

    AnimatedVisibility(visible = visible, enter = fadeIn(tween(140)), exit = fadeOut(tween(110))) {
        val currentTarget = target ?: return@AnimatedVisibility
        val song = currentTarget.song
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.28f))
                .pointerInput(visible) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        controller.updatePointer(down.position, haptic)
                        var moved = false
                        while (true) {
                            val ev = awaitPointerEvent()
                            val change = ev.changes.firstOrNull() ?: break
                            if (!change.pressed) {
                                if (!moved && controller.hoveredId == null) controller.dismiss() else controller.endPointer(haptic)
                                break
                            }
                            if ((change.position - down.position).getDistance() > 8f) moved = true
                            controller.updatePointer(change.position, haptic)
                        }
                    }
                },
        ) {
            val density = LocalDensity.current
            val screenW = with(density) { maxWidth.toPx() }
            val screenH = with(density) { maxHeight.toPx() }
            val menuW = with(density) { 236.dp.toPx() }
            val menuH = with(density) { 320.dp.toPx() }

            val anchorX = controller.anchorPoint?.x ?: (screenW - 24f)
            val anchorY = controller.anchorPoint?.y ?: (screenH * 0.44f)
            val leftPx = (anchorX - menuW + with(density) { 24.dp.toPx() })
                .coerceIn(with(density) { 16.dp.toPx() }, (screenW - menuW - with(density) { 16.dp.toPx() }).coerceAtLeast(16f))
            val topPx = if (anchorY + menuH + 80f < screenH) anchorY + 12f else (anchorY - menuH - 12f).coerceAtLeast(72f)

            Box(
                modifier = Modifier
                    .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                    .width(236.dp),
            ) {
                if (language == DesignLanguage.BOP_UI) {
                    Box(modifier = Modifier.matchParentSize().offset(x = 4.dp, y = 4.dp).clip(menuShape).background(tokens.outline))
                }

                Surface(
                    shape = menuShape,
                    color = tokens.surface,
                    shadowElevation = if (language == DesignLanguage.BOP_UI) 0.dp else 12.dp,
                    modifier = Modifier.fillMaxWidth().border(menuBorder, tokens.outline, menuShape),
                ) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = if (tokens.useMonoIndices) song.title.uppercase() else song.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (language == DesignLanguage.SOMA_UI) tokens.primary else tokens.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                        ContextMenuRow("play_next", MetrolistIcons.Filled.PlayArrow, "Play next", controller.hoveredId == "play_next", onBounds = { controller.rowBounds["play_next"] = it }) {
                            onAction("play_next", song); controller.dismiss()
                        }
                        ContextMenuRow("add_queue", MetrolistIcons.AutoMirrored.Filled.QueueMusic, "Add to queue", controller.hoveredId == "add_queue", onBounds = { controller.rowBounds["add_queue"] = it }) {
                            onAction("add_queue", song); controller.dismiss()
                        }
                        ContextMenuRow("start_radio", MetrolistIcons.Filled.Radio, "Start radio", controller.hoveredId == "start_radio", onBounds = { controller.rowBounds["start_radio"] = it }) {
                            onAction("start_radio", song); controller.dismiss()
                        }
                        ContextMenuRow(
                            "toggle_like",
                            if (currentTarget.isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Filled.FavoriteBorder,
                            if (currentTarget.isLiked) "Unlike" else "Like song",
                            controller.hoveredId == "toggle_like",
                            onBounds = { controller.rowBounds["toggle_like"] = it },
                        ) {
                            onAction("toggle_like", song); controller.dismiss()
                        }
                        if (song.artists.isNotEmpty()) {
                            ContextMenuRow("go_artist", MetrolistIcons.Filled.Person, "Go to artist", controller.hoveredId == "go_artist", onBounds = { controller.rowBounds["go_artist"] = it }) {
                                onAction("go_artist", song); controller.dismiss()
                            }
                        }
                        ContextMenuRow(
                            "toggle_download",
                            MetrolistIcons.Filled.Download,
                            if (currentTarget.isOffline) "Remove download" else "Download",
                            controller.hoveredId == "toggle_download",
                            onBounds = { controller.rowBounds["toggle_download"] = it },
                        ) {
                            onAction("toggle_download", song); controller.dismiss()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextMenuRow(
    id: String,
    icon: ImageVector,
    label: String,
    hovered: Boolean,
    onBounds: (Rect) -> Unit,
    onClick: () -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 6.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (hovered) tokens.primaryContainer else Color.Transparent)
            .onGloballyPositioned { onBounds(it.boundsInRoot()) }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = if (hovered) tokens.onPrimaryContainer else tokens.onSurface, modifier = Modifier.size(18.dp))
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = if (hovered) tokens.onPrimaryContainer else tokens.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun formatDesignLabMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%d:%02d".format(min, sec)
}
