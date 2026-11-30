package com.metrolist.android.ui.redesign

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.icons.MetrolistIcons

enum class RedesignDockMode { Root, Search, Player, Sub, Hidden }

data class RedesignDockSpec(
    val leftW: Dp,
    val leftGap: Dp,
    val centerW: Dp,
    val rightGap: Dp,
    val rightW: Dp,
    val height: Dp,
    val mode: RedesignDockMode,
    val title: String = "",
    val showMini: Boolean = true,
)

/**
 * Compact, sleek 52.dp default dock rail (324.dp zero-sum).
 * On scroll down on Home/Library, it contracts gracefully in width and height (to 46.dp height, 284.dp total)
 * while preserving exact positions and full Home/Library labels + Search circle.
 */
fun redesignDockSpecFor(route: RedesignRoute, scrolledDown: Boolean = false): RedesignDockSpec = when (route) {
    RedesignRoute.Home, RedesignRoute.Library ->
        if (scrolledDown) {
            RedesignDockSpec(0.dp, 0.dp, 232.dp, 8.dp, 48.dp, 48.dp, RedesignDockMode.Root, showMini = true)
        } else {
            RedesignDockSpec(0.dp, 0.dp, 263.dp, 9.dp, 52.dp, 52.dp, RedesignDockMode.Root, showMini = true)
        }
    RedesignRoute.Search ->
        RedesignDockSpec(52.dp, 8.dp, 204.dp, 8.dp, 52.dp, 52.dp, RedesignDockMode.Search, showMini = true)
    RedesignRoute.Player, RedesignRoute.Lyrics ->
        RedesignDockSpec(0.dp, 0.dp, 324.dp, 0.dp, 0.dp, 54.dp, RedesignDockMode.Player, showMini = false)
    RedesignRoute.Login ->
        RedesignDockSpec(0.dp, 0.dp, 324.dp, 0.dp, 0.dp, 52.dp, RedesignDockMode.Hidden, showMini = false)
    RedesignRoute.History ->
        RedesignDockSpec(52.dp, 8.dp, 264.dp, 0.dp, 0.dp, 52.dp, RedesignDockMode.Sub, "History", showMini = true)
    RedesignRoute.Downloads ->
        RedesignDockSpec(52.dp, 8.dp, 264.dp, 0.dp, 0.dp, 52.dp, RedesignDockMode.Sub, "Downloads", showMini = true)
    is RedesignRoute.Album ->
        RedesignDockSpec(52.dp, 8.dp, 264.dp, 0.dp, 0.dp, 52.dp, RedesignDockMode.Sub, route.title, showMini = true)
    is RedesignRoute.Playlist ->
        RedesignDockSpec(52.dp, 8.dp, 264.dp, 0.dp, 0.dp, 52.dp, RedesignDockMode.Sub, route.title, showMini = true)
    is RedesignRoute.Artist ->
        RedesignDockSpec(52.dp, 8.dp, 264.dp, 0.dp, 0.dp, 52.dp, RedesignDockMode.Sub, route.name, showMini = true)
    RedesignRoute.Settings ->
        RedesignDockSpec(52.dp, 8.dp, 264.dp, 0.dp, 0.dp, 52.dp, RedesignDockMode.Sub, "Settings", showMini = false)
    is RedesignRoute.NativeSettings ->
        RedesignDockSpec(0.dp, 0.dp, 324.dp, 0.dp, 0.dp, 52.dp, RedesignDockMode.Hidden, showMini = false)
}

private val MaxRailWidth = 324.dp

private fun lerpDp(a: Dp, b: Dp, t: Float): Dp = a + (b - a) * t

@Composable
private fun rememberDockDp(target: Dp, live: Boolean, reduceMotion: Boolean): () -> Dp {
    val anim = remember { Animatable(target, Dp.VectorConverter) }
    LaunchedEffect(target, live, reduceMotion) {
        if (live || reduceMotion) anim.snapTo(target) else anim.animateTo(target, RedesignMotion.dockDpSpring())
    }
    return { if (live || reduceMotion) target else anim.value.coerceAtLeast(0.dp) }
}

@Composable
private fun rememberDockAlpha(target: Float, live: Boolean, reduceMotion: Boolean): Float {
    val anim = remember { Animatable(target) }
    LaunchedEffect(target, live, reduceMotion) {
        if (live || reduceMotion) anim.snapTo(target) else anim.animateTo(target, RedesignMotion.effectsTween(150))
    }
    return (if (live || reduceMotion) target else anim.value).coerceIn(0f, 1f)
}

private fun Modifier.dockSize(width: () -> Dp, height: () -> Dp): Modifier =
    layout { measurable, _ ->
        val w = width().roundToPx().coerceAtLeast(0)
        val h = height().roundToPx().coerceAtLeast(0)
        val placeable = measurable.measure(Constraints.fixed(w, h))
        layout(w, h) { placeable.place(0, 0) }
    }

/**
 * Pure solid tonal capsule — ZERO 1px fake-glass borders.
 * Reads playerMix & alpha strictly in draw phase for zero-jank frame pacing.
 */
private fun Modifier.solidTonalCapsule(
    mix: () -> Float,
    normalBg: Color,
    playerBg: Color,
    visibility: () -> Float = { 1f },
): Modifier = this
    .graphicsLayer {
        alpha = visibility()
        shadowElevation = (1f - mix() * 0.35f) * 5.dp.toPx()
        shape = CircleShape
        clip = false
    }
    .clip(CircleShape)
    .drawBehind {
        drawRect(lerp(normalBg, playerBg, mix()))
    }

@Composable
fun RedesignMorphingDock(
    currentRoute: RedesignRoute,
    previousRoute: RedesignRoute?,
    rootTab: RedesignRoute,
    isPlaying: Boolean,
    scrolledDown: Boolean,
    searchQuery: String,
    morphProgress: Float,
    isLiveDragging: Boolean,
    onSelectRoot: (RedesignRoute) -> Unit,
    onOpenSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onSubOverflow: (Rect) -> Unit,
    modifier: Modifier = Modifier,
    hasActiveTrack: Boolean = false,
    miniPlayer: (@Composable () -> Unit)? = null,
) {
    val reduceMotion = rememberReduceMotion()
    val chrome = LocalSyncotubeChrome.current
    val curSpec = remember(currentRoute, scrolledDown) { redesignDockSpecFor(currentRoute, scrolledDown) }
    val prevSpec = remember(previousRoute) { previousRoute?.let { redesignDockSpecFor(it, false) } }
    val p = morphProgress.coerceIn(0f, 1f)
    val blending = prevSpec != null && p > 0.001f

    fun blended(cur: Dp, prev: Dp?): Dp = if (blending && prev != null) lerpDp(cur, prev, p) else cur

    val targetLeftW = blended(curSpec.leftW, prevSpec?.leftW)
    val targetRightW = blended(curSpec.rightW, prevSpec?.rightW)
    val leftW = rememberDockDp(targetLeftW, isLiveDragging, reduceMotion)
    val leftGap = rememberDockDp(blended(curSpec.leftGap, prevSpec?.leftGap), isLiveDragging, reduceMotion)
    val centerW = rememberDockDp(blended(curSpec.centerW, prevSpec?.centerW), isLiveDragging, reduceMotion)
    val rightGap = rememberDockDp(blended(curSpec.rightGap, prevSpec?.rightGap), isLiveDragging, reduceMotion)
    val rightW = rememberDockDp(targetRightW, isLiveDragging, reduceMotion)
    val dockH = rememberDockDp(blended(curSpec.height, prevSpec?.height), isLiveDragging, reduceMotion)

    // Continuous playerMix
    val curPlayerF = if (curSpec.mode == RedesignDockMode.Player) 1f else 0f
    val prevPlayerF = if (prevSpec?.mode == RedesignDockMode.Player) 1f else 0f
    val rawPlayerMix = if (blending) curPlayerF + (prevPlayerF - curPlayerF) * p else curPlayerF
    val playerMixAnim = remember { Animatable(rawPlayerMix) }
    LaunchedEffect(rawPlayerMix, isLiveDragging, reduceMotion) {
        if (isLiveDragging || reduceMotion) playerMixAnim.snapTo(rawPlayerMix)
        else playerMixAnim.animateTo(rawPlayerMix, RedesignMotion.spatialSpring())
    }
    val playerMix: () -> Float = { (if (isLiveDragging || reduceMotion) rawPlayerMix else playerMixAnim.value).coerceIn(0f, 1f) }

    // Continuous hidden state (Lyrics / Login)
    val curHideF = if (curSpec.mode == RedesignDockMode.Hidden) 1f else 0f
    val prevHideF = if (prevSpec?.mode == RedesignDockMode.Hidden) 1f else 0f
    val rawHide = if (blending) curHideF + (prevHideF - curHideF) * p else curHideF
    val hideFactor by animateFloatAsState(
        targetValue = rawHide,
        animationSpec = if (isLiveDragging || reduceMotion) RedesignMotion.effectsTween(1) else RedesignMotion.spatialSpring(),
        label = "dockHide",
    )

    // Continuous Mini-Player visibility (no abrupt 50% snap during Predictive Back!)
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(curSpec.mode) {
        if (curSpec.mode == RedesignDockMode.Search) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }
    val curMiniF = if (hasActiveTrack && curSpec.showMini && !(curSpec.mode == RedesignDockMode.Search && imeVisible)) 1f else 0f
    val prevMiniF = if (hasActiveTrack && prevSpec?.showMini == true) 1f else 0f
    val rawMiniVis = if (blending) curMiniF + (prevMiniF - curMiniF) * p else curMiniF
    val miniVis by animateFloatAsState(
        targetValue = rawMiniVis,
        animationSpec = if (isLiveDragging || reduceMotion) RedesignMotion.effectsTween(1) else RedesignMotion.spatialSpring(),
        label = "miniVis",
    )

    // Continuous per-layer opacities (eliminates abrupt 50% content snap!)
    fun targetLayerAlpha(mode: RedesignDockMode): Float {
        val a = if (curSpec.mode == mode) 1f else 0f
        val b = if (prevSpec?.mode == mode) 1f else 0f
        return if (blending) a + (b - a) * p else a
    }
    val opTabs = rememberDockAlpha(targetLayerAlpha(RedesignDockMode.Root), isLiveDragging, reduceMotion)
    val opSearch = rememberDockAlpha(targetLayerAlpha(RedesignDockMode.Search), isLiveDragging, reduceMotion)
    val opSub = rememberDockAlpha(targetLayerAlpha(RedesignDockMode.Sub), isLiveDragging, reduceMotion)
    val opPlayer = rememberDockAlpha(targetLayerAlpha(RedesignDockMode.Player), isLiveDragging, reduceMotion)

    val activeMode = if (blending && p >= 0.5f && prevSpec != null) prevSpec.mode else curSpec.mode
    val leftVis: () -> Float = { (leftW().value / 20f).coerceIn(0f, 1f) }
    val rightVis: () -> Float = { (rightW().value / 20f).coerceIn(0f, 1f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .then(if (curSpec.mode == RedesignDockMode.Search) Modifier.imePadding() else Modifier)
            .padding(bottom = 12.dp)
            .graphicsLayer {
                translationY = hideFactor * 110.dp.toPx()
                alpha = (1f - hideFactor).coerceIn(0f, 1f)
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        val fitScale = ((maxWidth.value - 24f) / MaxRailWidth.value).coerceIn(0.92f, 1f)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = fitScale
                scaleY = fitScale
                transformOrigin = TransformOrigin(0.5f, 1f)
            },
        ) {
            if (miniPlayer != null && miniVis > 0.01f) {
                Box(
                    modifier = Modifier
                        .width(MaxRailWidth)
                        .padding(bottom = (8f * miniVis).dp)
                        .graphicsLayer {
                            alpha = miniVis
                            translationY = (1f - miniVis) * 14.dp.toPx()
                            scaleX = 0.95f + miniVis * 0.05f
                            scaleY = 0.95f + miniVis * 0.05f
                        },
                ) {
                    miniPlayer()
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                // LEFT CAPSULE (Back / Close — subtle primaryContainer accent on Subpages)
                val leftBg = if (activeMode == RedesignDockMode.Sub) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    chrome.dockSurface
                }
                val leftFg = if (activeMode == RedesignDockMode.Sub) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    chrome.dockOnSurface
                }
                Box(
                    modifier = Modifier
                        .dockSize(leftW, dockH)
                        .solidTonalCapsule(playerMix, leftBg, chrome.mediaPillSurface, leftVis)
                        .then(
                            if (targetLeftW > 20.dp) {
                                Modifier.elasticPress(0.92f).clickable(onClick = onBack)
                            } else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (activeMode == RedesignDockMode.Search) MetrolistIcons.Filled.Close else MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (activeMode == RedesignDockMode.Search) "Close search" else "Back",
                        tint = leftFg,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Spacer(Modifier.dockSize(leftGap, dockH))

                // CENTER CAPSULE (Continuous crossfading layers)
                Box(
                    modifier = Modifier
                        .dockSize(centerW, dockH)
                        .solidTonalCapsule(playerMix, chrome.dockSurface, chrome.mediaPillSurface),
                    contentAlignment = Alignment.Center,
                ) {
                    if (opTabs > 0.02f) {
                        Box(Modifier.fillMaxSize().graphicsLayer { alpha = opTabs }) {
                            RootDockTabs(
                                rootTab = rootTab,
                                compact = scrolledDown,
                                onSelectRoot = onSelectRoot,
                            )
                        }
                    }
                    if (opSearch > 0.02f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                                .graphicsLayer { alpha = opSearch },
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = chrome.dockOnSurface,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                                decorationBox = { inner ->
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            "Search songs, artists...",
                                            color = chrome.dockOnSurfaceMuted,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth().focusRequester(searchFocusRequester),
                            )
                        }
                    }
                    if (opSub > 0.02f) {
                        val title = curSpec.title.ifEmpty { prevSpec?.title ?: "" }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp)
                                .graphicsLayer { alpha = opSub },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = title,
                                color = chrome.dockOnSurface,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (opPlayer > 0.02f) {
                        Box(Modifier.fillMaxSize().graphicsLayer { alpha = opPlayer }) {
                            IntegratedPlayerTransport(
                                isPlaying = isPlaying,
                                onTogglePlay = onTogglePlay,
                                onSkipPrev = onSkipPrev,
                                onSkipNext = onSkipNext,
                            )
                        }
                    }
                }

                Spacer(Modifier.dockSize(rightGap, dockH))

                // RIGHT CAPSULE (Search / Clear / Overflow)
                var overflowBounds = remember { Rect.Zero }
                Box(
                    modifier = Modifier
                        .dockSize(rightW, dockH)
                        .solidTonalCapsule(playerMix, chrome.dockSurface, chrome.mediaPillSurface, rightVis)
                        .onGloballyPositioned { overflowBounds = it.boundsInRoot() }
                        .then(
                            if (targetRightW > 20.dp) {
                                Modifier.elasticPress(0.92f).clickable {
                                    when (activeMode) {
                                        RedesignDockMode.Root -> onOpenSearch()
                                        RedesignDockMode.Search -> onSearchChange("")
                                        RedesignDockMode.Sub -> onSubOverflow(overflowBounds)
                                        else -> Unit
                                    }
                                }
                            } else Modifier,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when (activeMode) {
                            RedesignDockMode.Root -> MetrolistIcons.Filled.Search
                            RedesignDockMode.Search -> MetrolistIcons.Filled.Close
                            else -> MetrolistIcons.Filled.MoreVert
                        },
                        contentDescription = when (activeMode) {
                            RedesignDockMode.Root -> "Search"
                            RedesignDockMode.Search -> "Clear search"
                            else -> "More options"
                        },
                        tint = chrome.dockOnSurface,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun RootDockTabs(
    rootTab: RedesignRoute,
    compact: Boolean,
    onSelectRoot: (RedesignRoute) -> Unit,
) {
    val chrome = LocalSyncotubeChrome.current
    val isLibrary = rootTab == RedesignRoute.Library
    val indicatorBias by animateFloatAsState(
        targetValue = if (isLibrary) 1f else 0f,
        animationSpec = RedesignMotion.spatialSpring(),
        label = "tabIndicator",
    )
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .selectableGroup(),
    ) {
        val halfW = maxWidth / 2f
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(halfW)
                .graphicsLayer { translationX = halfW.toPx() * indicatorBias }
                .clip(CircleShape)
                .background(chrome.dockPillActive),
        )
        Row(Modifier.fillMaxSize()) {
            DockTabCell(
                label = "Home",
                icon = MetrolistIcons.Filled.Home,
                selected = !isLibrary,
                compact = compact,
                onClick = { onSelectRoot(RedesignRoute.Home) },
                modifier = Modifier.weight(1f),
            )
            DockTabCell(
                label = "Library",
                icon = MetrolistIcons.Filled.LibraryMusic,
                selected = isLibrary,
                compact = compact,
                onClick = { onSelectRoot(RedesignRoute.Library) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DockTabCell(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalSyncotubeChrome.current
    val fg = if (selected) chrome.dockPillActiveContent else chrome.dockOnSurfaceMuted
    Row(
        modifier = modifier
            .fillMaxHeight()
            .clip(CircleShape)
            .elasticPress(0.94f)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(if (compact) 17.dp else 19.dp))
        Spacer(Modifier.width(if (compact) 5.dp else 6.dp))
        Text(
            text = label,
            color = fg,
            fontSize = if (compact) 12.5.sp else 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Integrated segmented Player transport inside the single dark outer capsule.
 * Prev and Next are borderless segments; only Play/Pause carries the filled shape-morphing white pill.
 */
@Composable
private fun IntegratedPlayerTransport(
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
) {
    val playRadius by animateDpAsState(
        targetValue = if (isPlaying) 14.dp else 24.dp,
        animationSpec = RedesignMotion.spatialSpring(),
        label = "playShape",
    )
    Row(
        modifier = Modifier.fillMaxSize().padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(CircleShape)
                .elasticPress(0.90f)
                .clickable(onClick = onSkipPrev),
            contentAlignment = Alignment.Center,
        ) {
            Icon(MetrolistIcons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Box(
            modifier = Modifier
                .weight(1.12f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(playRadius))
                .background(Color.White)
                .elasticPress(0.94f)
                .clickable(onClick = onTogglePlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color(0xFF141518),
                modifier = Modifier.size(26.dp),
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(CircleShape)
                .elasticPress(0.90f)
                .clickable(onClick = onSkipNext),
            contentAlignment = Alignment.Center,
        ) {
            Icon(MetrolistIcons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(24.dp))
        }
    }
}
