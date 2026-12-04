package com.metrolist.shared.ui.expressive

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

enum class DockMode {
    ROOT_REST,
    ROOT_SCROLLED_MINI,
    SEARCH,
    SUBPAGE_PLAYBACK,
    PLAYER_GLASS,
}

data class DockGeometry(
    val leftWidth: Dp,
    val leftGap: Dp,
    val centerWidth: Dp,
    val rightGap: Dp,
    val rightWidth: Dp,
) {
    companion object {
        fun forMode(mode: DockMode): DockGeometry =
            when (mode) {
                DockMode.ROOT_REST -> DockGeometry(0.dp, 0.dp, 224.dp, 10.dp, 52.dp)
                DockMode.ROOT_SCROLLED_MINI,
                DockMode.SEARCH,
                DockMode.SUBPAGE_PLAYBACK,
                DockMode.PLAYER_GLASS,
                -> DockGeometry(52.dp, 8.dp, 216.dp, 8.dp, 52.dp)
            }

        fun lerp(a: DockGeometry, b: DockGeometry, fraction: Float): DockGeometry {
            val f = fraction.coerceIn(0f, 1f)
            return DockGeometry(
                leftWidth = a.leftWidth + (b.leftWidth - a.leftWidth) * f,
                leftGap = a.leftGap + (b.leftGap - a.leftGap) * f,
                centerWidth = a.centerWidth + (b.centerWidth - a.centerWidth) * f,
                rightGap = a.rightGap + (b.rightGap - a.rightGap) * f,
                rightWidth = a.rightWidth + (b.rightWidth - a.rightWidth) * f,
            )
        }
    }
}

/**
 * Zero-sum 3-capsule persistent bottom dock that sits above all screens
 * and morphs smoothly across Root, Scrolled Miniplayer, Search, Sub-page, and Now Playing.
 */
@Composable
fun ZeroSumPersistentDock(
    mode: DockMode,
    previousMode: DockMode?,
    predictiveBackProgress: Float,
    selectedRootTab: Int,
    onSelectRootTab: (Int) -> Unit,
    homeIcon: ImageVector,
    libraryIcon: ImageVector,
    searchIcon: ImageVector,
    backIcon: ImageVector,
    upIcon: ImageVector,
    moreIcon: ImageVector,
    closeIcon: ImageVector,
    playPauseIcon: ImageVector,
    dismissIcon: ImageVector,
    trackTitle: String,
    trackArtist: String,
    subpageTitle: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    onBackClick: () -> Unit,
    onScrollTopClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onOpenPlayer: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onVolumeDelta: (Float) -> Unit,
    onMoreClick: () -> Unit,
    onDismissPlayer: () -> Unit,
    playerSubTab: Int, // 0 = Art, 1 = Lyrics, 2 = Queue
    onSelectPlayerSubTab: (Int) -> Unit,
    onCastClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val targetGeom =
        if (predictiveBackProgress > 0f && previousMode != null) {
            DockGeometry.lerp(DockGeometry.forMode(mode), DockGeometry.forMode(previousMode), predictiveBackProgress)
        } else {
            DockGeometry.forMode(mode)
        }

    val lw by animateDpAsState(targetGeom.leftWidth, LiteTuneTokens.morphSpec())
    val lg by animateDpAsState(targetGeom.leftGap, LiteTuneTokens.morphSpec())
    val cw by animateDpAsState(targetGeom.centerWidth, LiteTuneTokens.morphSpec())
    val rg by animateDpAsState(targetGeom.rightGap, LiteTuneTokens.morphSpec())
    val rw by animateDpAsState(targetGeom.rightWidth, LiteTuneTokens.morphSpec())

    val isGlass = mode == DockMode.PLAYER_GLASS
    val capBg by animateColorAsState(
        if (isGlass) LiteTuneTokens.PlayerDockBg else LiteTuneTokens.DockBg,
        LiteTuneTokens.morphSpec(360),
    )
    val capBorder by animateColorAsState(
        if (isGlass) LiteTuneTokens.PlayerDockBorder else LiteTuneTokens.DockBorder,
        LiteTuneTokens.morphSpec(360),
    )

    Row(
        modifier = modifier.width(LiteTuneTokens.DockRailWidth).height(LiteTuneTokens.DockHeight),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left Capsule
        if (lw > 1.dp) {
            Surface(
                modifier = Modifier.width(lw).height(LiteTuneTokens.DockHeight),
                shape = CircleShape,
                color = capBg,
                border = androidx.compose.foundation.BorderStroke(1.dp, capBorder),
                shadowElevation = 10.dp,
            ) {
                val leftIcon =
                    when (mode) {
                        DockMode.PLAYER_GLASS -> dismissIcon
                        DockMode.ROOT_SCROLLED_MINI -> upIcon
                        else -> backIcon
                    }
                val leftAction =
                    when (mode) {
                        DockMode.PLAYER_GLASS -> onDismissPlayer
                        DockMode.ROOT_SCROLLED_MINI -> onScrollTopClick
                        else -> onBackClick
                    }
                IconButton(onClick = leftAction, modifier = Modifier.fillMaxSize()) {
                    Icon(leftIcon, contentDescription = null, tint = LiteTuneTokens.DockText)
                }
            }
        }

        if (lg > 0.dp) Spacer(Modifier.width(lg))

        // Center Capsule
        Surface(
            modifier = Modifier.width(cw).height(LiteTuneTokens.DockHeight),
            shape = CircleShape,
            color = capBg,
            border = androidx.compose.foundation.BorderStroke(1.dp, capBorder),
            shadowElevation = 10.dp,
        ) {
            AnimatedContent(
                targetState = mode,
                transitionSpec = { fadeIn(LiteTuneTokens.morphSpec(200)) togetherWith fadeOut(LiteTuneTokens.morphSpec(160)) },
                label = "dock_center",
            ) { currentMode ->
                when (currentMode) {
                    DockMode.ROOT_REST -> {
                        // 2-element bar (Home, Library) with Pear-style hover/pill indicator
                        Box(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                            val indicatorOffset by animateDpAsState(
                                targetValue = if (selectedRootTab == 0) 0.dp else 107.dp,
                                animationSpec = LiteTuneTokens.morphSpec(380),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                                        .width(107.dp)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(LiteTuneTokens.DockActive),
                            )
                            Row(Modifier.fillMaxSize()) {
                                listOf(homeIcon to "Home", libraryIcon to "Library").forEachIndexed { idx, (icon, label) ->
                                    val active = selectedRootTab == idx
                                    Row(
                                        modifier =
                                            Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .clickable { onSelectRootTab(idx) },
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = label,
                                            tint = if (active) LiteTuneTokens.DockAccent else LiteTuneTokens.DockMuted,
                                            modifier = Modifier.size(19.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = label,
                                            color = if (active) LiteTuneTokens.DockAccent else LiteTuneTokens.DockMuted,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    DockMode.ROOT_SCROLLED_MINI, DockMode.SUBPAGE_PLAYBACK -> {
                        GestureMiniCapsule(
                            title = if (currentMode == DockMode.ROOT_SCROLLED_MINI) trackTitle else subpageTitle,
                            subtitle = if (currentMode == DockMode.ROOT_SCROLLED_MINI) trackArtist else null,
                            playPauseIcon = playPauseIcon,
                            onPlayPauseClick = onPlayPauseClick,
                            onTap = onOpenPlayer,
                            onSkipNext = onSkipNext,
                            onSkipPrev = onSkipPrev,
                            onVolumeDelta = onVolumeDelta,
                        )
                    }

                    DockMode.SEARCH -> {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text("Search songs, artists...", color = LiteTuneTokens.DockMuted, fontSize = 13.5.sp)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(color = LiteTuneTokens.DockText, fontSize = 13.5.sp),
                                cursorBrush = SolidColor(LiteTuneTokens.DockAccent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    DockMode.PLAYER_GLASS -> {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf("Lyrics" to 1, "Cast" to -1, "Queue" to 2).forEach { (label, tabId) ->
                                val active = tabId > 0 && playerSubTab == tabId
                                Box(
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(if (active) LiteTuneTokens.PlayerDockActive else Color.Transparent)
                                            .clickable {
                                                if (tabId == -1) onCastClick()
                                                else onSelectPlayerSubTab(if (active) 0 else tabId)
                                            },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = label,
                                        color = if (active) Color.White else Color(0xB8FFFFFF),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (rg > 0.dp) Spacer(Modifier.width(rg))

        // Right Capsule (FAB on Root, Clear on Search, More on Subpage/Player)
        if (rw > 1.dp) {
            Surface(
                modifier = Modifier.width(rw).height(LiteTuneTokens.DockHeight),
                shape = CircleShape,
                color = capBg,
                border = androidx.compose.foundation.BorderStroke(1.dp, capBorder),
                shadowElevation = 10.dp,
            ) {
                val rightIcon =
                    when (mode) {
                        DockMode.ROOT_REST, DockMode.ROOT_SCROLLED_MINI -> searchIcon
                        DockMode.SEARCH -> closeIcon
                        DockMode.SUBPAGE_PLAYBACK, DockMode.PLAYER_GLASS -> moreIcon
                    }
                val rightAction =
                    when (mode) {
                        DockMode.ROOT_REST, DockMode.ROOT_SCROLLED_MINI -> onSearchClick
                        DockMode.SEARCH -> {
                            { onSearchQueryChange("") }
                        }
                        DockMode.SUBPAGE_PLAYBACK, DockMode.PLAYER_GLASS -> onMoreClick
                    }
                IconButton(onClick = rightAction, modifier = Modifier.fillMaxSize()) {
                    Icon(rightIcon, contentDescription = null, tint = LiteTuneTokens.DockText)
                }
            }
        }
    }
}

@Composable
private fun GestureMiniCapsule(
    title: String,
    subtitle: String?,
    playPauseIcon: ImageVector,
    onPlayPauseClick: () -> Unit,
    onTap: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    onVolumeDelta: (Float) -> Unit,
) {
    var dragX by remember { mutableFloatStateOf(0f) }
    var draggingH by remember { mutableStateOf(false) }
    val contentAlpha by animateFloatAsState(if (draggingH) 0f else 1f, LiteTuneTokens.morphSpec(150))

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .clickable(onClick = onTap)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = {
                            if (draggingH) {
                                if (dragX <= -48f) onSkipNext()
                                else if (dragX >= 48f) onSkipPrev()
                            }
                            draggingH = false
                            dragX = 0f
                        },
                        onDragCancel = {
                            draggingH = false
                            dragX = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (!draggingH && abs(dragAmount.x) > abs(dragAmount.y) && abs(dragAmount.x) > 4f) {
                                draggingH = true
                            }
                            if (draggingH) {
                                dragX += dragAmount.x
                            } else {
                                onVolumeDelta(-dragAmount.y / 300f)
                            }
                        },
                    )
                }.padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().alpha(contentAlpha),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(LiteTuneTokens.DockActive)
                        .clickable(onClick = onPlayPauseClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(playPauseIcon, contentDescription = null, tint = LiteTuneTokens.DockAccent, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(9.dp))
            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = LiteTuneTokens.DockText,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        color = LiteTuneTokens.DockMuted,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (draggingH) {
            Text(
                text = if (dragX < 0) "RELEASE FOR NEXT →" else "← RELEASE FOR PREV",
                color = LiteTuneTokens.DockAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}
