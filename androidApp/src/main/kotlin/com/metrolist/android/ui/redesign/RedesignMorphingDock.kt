package com.metrolist.android.ui.redesign

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlin.math.abs

enum class RedesignDockMode { Root, Search, Player, Sub, Hidden }

data class RedesignDockSpec(
    val leftW: Dp,
    val leftGap: Dp,
    val centerW: Dp,
    val rightGap: Dp,
    val rightW: Dp,
    val mode: RedesignDockMode,
    val title: String = "",
)

fun redesignDockSpecFor(route: RedesignRoute): RedesignDockSpec = when (route) {
    RedesignRoute.Home, RedesignRoute.Library ->
        RedesignDockSpec(0.dp, 0.dp, 296.dp, 10.dp, 58.dp, RedesignDockMode.Root)
    RedesignRoute.Search ->
        RedesignDockSpec(58.dp, 8.dp, 232.dp, 8.dp, 58.dp, RedesignDockMode.Search)
    RedesignRoute.Player ->
        RedesignDockSpec(0.dp, 0.dp, 364.dp, 0.dp, 0.dp, RedesignDockMode.Player)
    RedesignRoute.Lyrics ->
        RedesignDockSpec(0.dp, 0.dp, 364.dp, 0.dp, 0.dp, RedesignDockMode.Hidden)
    is RedesignRoute.Album ->
        RedesignDockSpec(58.dp, 8.dp, 232.dp, 8.dp, 58.dp, RedesignDockMode.Sub, route.title)
    is RedesignRoute.Playlist ->
        RedesignDockSpec(58.dp, 8.dp, 232.dp, 8.dp, 58.dp, RedesignDockMode.Sub, route.title)
    is RedesignRoute.Artist ->
        RedesignDockSpec(58.dp, 8.dp, 232.dp, 8.dp, 58.dp, RedesignDockMode.Sub, route.name)
    RedesignRoute.Settings ->
        RedesignDockSpec(58.dp, 8.dp, 232.dp, 8.dp, 58.dp, RedesignDockMode.Sub, "Settings")
    is RedesignRoute.SettingsSub ->
        RedesignDockSpec(58.dp, 8.dp, 232.dp, 8.dp, 58.dp, RedesignDockMode.Sub, route.title)
}

private fun lerpDp(a: Dp, b: Dp, t: Float): Dp = a + (b - a) * t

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
    showMiniPlayer: Boolean = false,
    miniPlayer: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val curSpec = remember(currentRoute) { redesignDockSpecFor(currentRoute) }
    val prevSpec = remember(previousRoute) { previousRoute?.let(::redesignDockSpecFor) }
    val p = morphProgress.coerceIn(0f, 1f)
    val reduceMotion = rememberReduceMotion()

    val targetLeftW = if (prevSpec != null && p > 0.001f) lerpDp(curSpec.leftW, prevSpec.leftW, p) else curSpec.leftW
    val targetLeftG = if (prevSpec != null && p > 0.001f) lerpDp(curSpec.leftGap, prevSpec.leftGap, p) else curSpec.leftGap
    val targetCenterW = if (prevSpec != null && p > 0.001f) lerpDp(curSpec.centerW, prevSpec.centerW, p) else curSpec.centerW
    val targetRightG = if (prevSpec != null && p > 0.001f) lerpDp(curSpec.rightGap, prevSpec.rightGap, p) else curSpec.rightGap
    val targetRightW = if (prevSpec != null && p > 0.001f) lerpDp(curSpec.rightW, prevSpec.rightW, p) else curSpec.rightW

    val leftWAnim = remember { Animatable(targetLeftW, Dp.VectorConverter) }
    val leftGAnim = remember { Animatable(targetLeftG, Dp.VectorConverter) }
    val centerWAnim = remember { Animatable(targetCenterW, Dp.VectorConverter) }
    val rightGAnim = remember { Animatable(targetRightG, Dp.VectorConverter) }
    val rightWAnim = remember { Animatable(targetRightW, Dp.VectorConverter) }

    LaunchedEffect(targetLeftW, isLiveDragging, reduceMotion) {
        if (isLiveDragging || reduceMotion) leftWAnim.snapTo(targetLeftW) else leftWAnim.animateTo(targetLeftW, RedesignMotion.dockDpSpring())
    }
    LaunchedEffect(targetLeftG, isLiveDragging, reduceMotion) {
        if (isLiveDragging || reduceMotion) leftGAnim.snapTo(targetLeftG) else leftGAnim.animateTo(targetLeftG, RedesignMotion.dockDpSpring())
    }
    LaunchedEffect(targetCenterW, isLiveDragging, reduceMotion) {
        if (isLiveDragging || reduceMotion) centerWAnim.snapTo(targetCenterW) else centerWAnim.animateTo(targetCenterW, RedesignMotion.dockDpSpring())
    }
    LaunchedEffect(targetRightG, isLiveDragging, reduceMotion) {
        if (isLiveDragging || reduceMotion) rightGAnim.snapTo(targetRightG) else rightGAnim.animateTo(targetRightG, RedesignMotion.dockDpSpring())
    }
    LaunchedEffect(targetRightW, isLiveDragging, reduceMotion) {
        if (isLiveDragging || reduceMotion) rightWAnim.snapTo(targetRightW) else rightWAnim.animateTo(targetRightW, RedesignMotion.dockDpSpring())
    }

    val activeMode = if (prevSpec != null && p >= 0.5f) prevSpec.mode else curSpec.mode
    val activeTitle = if (prevSpec != null && p >= 0.5f) prevSpec.title else curSpec.title

    val curPlayerW = if (curSpec.mode == RedesignDockMode.Player) 1f else 0f
    val prevPlayerW = if (prevSpec?.mode == RedesignDockMode.Player) 1f else 0f
    val rawPlayerMix = (curPlayerW + (prevPlayerW - curPlayerW) * p).coerceIn(0f, 1f)
    val playerMixAnim by animateFloatAsState(rawPlayerMix, if (reduceMotion) tween(1) else RedesignMotion.spatialSpring(), label = "playerMix")
    val effectivePlayerMix = if (isLiveDragging) rawPlayerMix else playerMixAnim

    val hidden = activeMode == RedesignDockMode.Hidden
    val dockAlpha by animateFloatAsState(if (hidden) 0f else 1f, if (reduceMotion) tween(1) else RedesignMotion.microSpring(), label = "dockAlpha")
    val safariScale by animateFloatAsState(
        targetValue = if (activeMode == RedesignDockMode.Root && scrolledDown && !isLiveDragging) 0.84f else 1f,
        animationSpec = if (reduceMotion) tween(1) else RedesignMotion.spatialSpring(),
        label = "safariScale",
    )
    val safariOffsetY by animateFloatAsState(
        targetValue = if (activeMode == RedesignDockMode.Root && scrolledDown && !isLiveDragging) 4f else 0f,
        animationSpec = if (reduceMotion) tween(1) else RedesignMotion.spatialSpring(),
        label = "safariOffsetY",
    )

    val normalBg = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f)
    val playerBg = Color.White.copy(alpha = 0.14f)
    val capBg = lerp(normalBg, playerBg, effectivePlayerMix)

    val normalBorder = MaterialTheme.colorScheme.outlineVariant
    val playerBorder = Color.White.copy(alpha = 0.20f)
    val capBorder = lerp(normalBorder, playerBorder, effectivePlayerMix)

    val capContentColor = lerp(MaterialTheme.colorScheme.onSurface, Color.White, effectivePlayerMix)
    val centerAlpha = if (isLiveDragging) (0.35f + abs(p - 0.5f) * 1.3f).coerceIn(0.35f, 1f) else 1f

    var rightBounds by remember { mutableStateOf(Rect.Zero) }

    Column(
        modifier = modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(
            visible = showMiniPlayer && miniPlayer != null,
            enter = fadeIn(tween(if (reduceMotion) 1 else 160)) +
                expandVertically(tween(if (reduceMotion) 1 else 180), expandFrom = Alignment.Bottom),
            exit = fadeOut(tween(if (reduceMotion) 1 else 120)) +
                shrinkVertically(tween(if (reduceMotion) 1 else 160), shrinkTowards = Alignment.Bottom),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().widthIn(max = 364.dp).padding(bottom = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                miniPlayer?.invoke()
            }
        }
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
        val fitScale = ((maxWidth - 20.dp) / 364.dp).coerceAtMost(1f)
        val totalScale = fitScale * safariScale

        Row(
            modifier = Modifier
                .width(364.dp)
                .height(58.dp)
                .graphicsLayer {
                    scaleX = totalScale
                    scaleY = totalScale
                    translationY = safariOffsetY * density + (1f - dockAlpha) * 76f * density
                    alpha = dockAlpha
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            val lw = leftWAnim.value
            if (lw > 1.dp) {
                Box(
                    modifier = Modifier
                        .width(lw)
                        .height(58.dp)
                        .alpha((lw / 24.dp).coerceIn(0f, 1f))
                        .shadow(if (effectivePlayerMix > 0.5f) 0.dp else 8.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(capBg)
                        .border(BorderStroke(1.dp, capBorder), CircleShape)
                        .clickable(enabled = lw > 24.dp, onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) {
                    if (lw > 26.dp) {
                        Icon(
                            imageVector = if (activeMode == RedesignDockMode.Search) MetrolistIcons.Filled.Close else MetrolistIcons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = capContentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            if (leftGAnim.value > 0.5.dp) Spacer(Modifier.width(leftGAnim.value))

            Box(
                modifier = Modifier
                    .width(centerWAnim.value)
                    .height(58.dp)
                    .shadow(if (effectivePlayerMix > 0.5f) 0.dp else 8.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(capBg)
                    .border(BorderStroke(1.dp, capBorder), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(modifier = Modifier.fillMaxSize().alpha(centerAlpha), contentAlignment = Alignment.Center) {
                    when (activeMode) {
                        RedesignDockMode.Root -> {
                            Row(modifier = Modifier.fillMaxSize().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                RedesignDockTab("Home", rootTab == RedesignRoute.Home, MetrolistIcons.Filled.Home, { onSelectRoot(RedesignRoute.Home) }, Modifier.weight(1f))
                                RedesignDockTab("Library", rootTab == RedesignRoute.Library, MetrolistIcons.Filled.LibraryMusic, { onSelectRoot(RedesignRoute.Library) }, Modifier.weight(1f))
                            }
                        }
                        RedesignDockMode.Search -> {
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit() }),
                                textStyle = TextStyle(color = capContentColor, fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                decorationBox = { inner ->
                                    if (searchQuery.isEmpty()) {
                                        Text("Search YouTube Music...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.5.sp)
                                    }
                                    inner()
                                },
                            )
                        }
                        RedesignDockMode.Player -> {
                            val playCorner by animateDpAsState(if (isPlaying) 18.dp else 26.dp, if (reduceMotion) tween(1) else RedesignMotion.microSpring(), label = "playCorner")
                            Row(
                                modifier = Modifier.fillMaxSize().padding(5.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(Color.White.copy(alpha = 0.13f)).clickable(onClick = onSkipPrev),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(MetrolistIcons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                                Box(
                                    modifier = Modifier.weight(1.25f).fillMaxHeight().clip(RoundedCornerShape(playCorner)).background(Color.White).clickable(onClick = onTogglePlay),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                                        contentDescription = "Play or Pause",
                                        tint = Color(0xFF161518),
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(Color.White.copy(alpha = 0.13f)).clickable(onClick = onSkipNext),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(MetrolistIcons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                        RedesignDockMode.Sub -> {
                            Text(
                                text = activeTitle,
                                color = capContentColor,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                            )
                        }
                        RedesignDockMode.Hidden -> Unit
                    }
                }
            }

            if (rightGAnim.value > 0.5.dp) Spacer(Modifier.width(rightGAnim.value))

            val rw = rightWAnim.value
            if (rw > 1.dp) {
                Box(
                    modifier = Modifier
                        .width(rw)
                        .height(58.dp)
                        .alpha((rw / 24.dp).coerceIn(0f, 1f))
                        .shadow(if (effectivePlayerMix > 0.5f) 0.dp else 8.dp, CircleShape, clip = false)
                        .clip(CircleShape)
                        .background(capBg)
                        .border(BorderStroke(1.dp, capBorder), CircleShape)
                        .onGloballyPositioned { rightBounds = it.boundsInRoot() }
                        .clickable(enabled = rw > 24.dp) {
                            when (activeMode) {
                                RedesignDockMode.Root -> onOpenSearch()
                                RedesignDockMode.Search -> onSearchChange("")
                                RedesignDockMode.Sub -> onSubOverflow(rightBounds)
                                else -> Unit
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (rw > 26.dp) {
                        val ic = when (activeMode) {
                            RedesignDockMode.Root -> MetrolistIcons.Filled.Search
                            RedesignDockMode.Search -> MetrolistIcons.Filled.Close
                            else -> MetrolistIcons.Filled.MoreVert
                        }
                        Icon(ic, contentDescription = "Action", tint = capContentColor, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun RedesignDockTab(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier.fillMaxHeight().clip(CircleShape).background(bg).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
