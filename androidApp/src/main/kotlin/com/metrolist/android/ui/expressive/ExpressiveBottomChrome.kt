@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.ui.expressive

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.icons.MetrolistIcons

enum class ExpressiveRootTab(val label: String, val icon: ImageVector) {
    HOME("Home", MetrolistIcons.Filled.Home),
    LIBRARY("Library", MetrolistIcons.Filled.LibraryMusic),
    OFFLINE("Offline", MetrolistIcons.Filled.Download),
    HISTORY("History", MetrolistIcons.Filled.History),
}

enum class ExpressiveBottomMode {
    ROOT_DEFAULT,
    SEARCH,
    SUB_PAGE,
    PLAYER,
    HIDDEN,
}

@Composable
fun ExpressiveBottomChrome(
    mode: ExpressiveBottomMode,
    activeTab: ExpressiveRootTab,
    isNavExpanded: Boolean,
    isScrolledShrink: Boolean,
    currentSong: SongItem?,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    searchQuery: String,
    subPageTitle: String,
    onSelectTab: (ExpressiveRootTab) -> Unit,
    onToggleNavExpanded: () -> Unit,
    onCollapseNav: () -> Unit,
    onOpenSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onBack: () -> Unit,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (mode == ExpressiveBottomMode.HIDDEN) return

    val shouldShrink = mode == ExpressiveBottomMode.ROOT_DEFAULT && isScrolledShrink && !isNavExpanded
    val barScale by animateFloatAsState(
        targetValue = if (shouldShrink) 0.86f else 1f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "bottom_bar_shrink_scale",
    )
    val barOffsetY by animateDpAsState(
        targetValue = if (shouldShrink) 4.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "bottom_bar_shrink_y",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .graphicsLayer {
                scaleX = barScale
                scaleY = barScale
                translationY = barOffsetY.toPx()
                transformOrigin = TransformOrigin(0.5f, 1f)
            },
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(
            visible = mode == ExpressiveBottomMode.ROOT_DEFAULT && isNavExpanded && currentSong != null,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                expandVertically(MaterialTheme.motionScheme.defaultSpatialSpec(), expandFrom = Alignment.Bottom),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                shrinkVertically(MaterialTheme.motionScheme.fastSpatialSpec(), shrinkTowards = Alignment.Bottom),
        ) {
            if (currentSong != null) {
                ExpressiveMiniPlayerPill(
                    song = currentSong,
                    isPlaying = isPlaying,
                    progressProvider = progressProvider,
                    onOpenPlayer = onOpenPlayer,
                    onTogglePlayPause = onTogglePlayPause,
                    onNextTrack = onNextTrack,
                    onPrevTrack = onPrevTrack,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        AnimatedContent(
            targetState = Pair(mode, isNavExpanded && mode == ExpressiveBottomMode.ROOT_DEFAULT),
            transitionSpec = {
                fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) togetherWith
                    fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
            },
            label = "bottom_bar_mode_transition",
        ) { (targetMode, expandedToolbar) ->
            when {
                targetMode == ExpressiveBottomMode.ROOT_DEFAULT && expandedToolbar -> {
                    ExpandedFourTabToolbarRow(
                        activeTab = activeTab,
                        onSelectTab = { tab ->
                            onSelectTab(tab)
                            onCollapseNav()
                        },
                        onOpenSearch = {
                            onCollapseNav()
                            onOpenSearch()
                        },
                    )
                }
                targetMode == ExpressiveBottomMode.ROOT_DEFAULT -> {
                    DefaultSingleRowBottomBar(
                        activeTab = activeTab,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        progressProvider = progressProvider,
                        onToggleNavExpanded = onToggleNavExpanded,
                        onOpenSearch = onOpenSearch,
                        onOpenPlayer = onOpenPlayer,
                        onTogglePlayPause = onTogglePlayPause,
                        onNextTrack = onNextTrack,
                        onPrevTrack = onPrevTrack,
                    )
                }
                targetMode == ExpressiveBottomMode.SEARCH -> {
                    SearchBottomBarRow(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        onSubmit = onSearchSubmit,
                        onBack = onBack,
                    )
                }
                targetMode == ExpressiveBottomMode.SUB_PAGE -> {
                    SubPageBottomBarRow(
                        title = subPageTitle,
                        onBack = onBack,
                        onOpenSearch = onOpenSearch,
                    )
                }
                targetMode == ExpressiveBottomMode.PLAYER -> {
                    PlayerQuickActionToolbar(
                        onOpenLyrics = onOpenLyrics,
                        onOpenQueue = onOpenQueue,
                        onOpenCast = onOpenCast,
                        onOpenSleepTimer = onOpenSleepTimer,
                    )
                }
            }
        }
    }
}

@Composable
private fun DefaultSingleRowBottomBar(
    activeTab: ExpressiveRootTab,
    currentSong: SongItem?,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    onToggleNavExpanded: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onToggleNavExpanded,
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = "Open navigation (${activeTab.label})" },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = activeTab.icon,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(23.dp),
                )
            }
        }

        if (currentSong != null) {
            ExpressiveMiniPlayerPill(
                song = currentSong,
                isPlaying = isPlaying,
                progressProvider = progressProvider,
                onOpenPlayer = onOpenPlayer,
                onTogglePlayPause = onTogglePlayPause,
                onNextTrack = onNextTrack,
                onPrevTrack = onPrevTrack,
                modifier = Modifier.weight(1f),
            )
        } else {
            Surface(
                onClick = onToggleNavExpanded,
                shape = CircleShape,
                color = colors.surfaceContainerHigh,
                shadowElevation = 3.dp,
                modifier = Modifier.weight(1f).height(56.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = activeTab.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }

        Surface(
            onClick = onOpenSearch,
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier
                .size(56.dp)
                .semantics { contentDescription = "Search" },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = MetrolistIcons.Filled.Search,
                    contentDescription = null,
                    tint = colors.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun ExpressiveMiniPlayerPill(
    song: SongItem,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val artistText = remember(song.artists) { song.artists.joinToString(", ") { it.name }.ifBlank { "Syncotube" } }

    Surface(
        onClick = onOpenPlayer,
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
        shadowElevation = 3.dp,
        modifier = modifier
            .height(56.dp)
            .pointerInput(song.id) {
                var accumX = 0f
                detectHorizontalDragGestures(
                    onDragStart = { accumX = 0f },
                    onDragEnd = {
                        if (accumX < -48f) onNextTrack() else if (accumX > 48f) onPrevTrack()
                        accumX = 0f
                    },
                    onHorizontalDrag = { _, dragAmount -> accumX += dragAmount },
                )
            }
            .pointerInput(song.id) {
                var accumY = 0f
                detectVerticalDragGestures(
                    onDragStart = { accumY = 0f },
                    onDragEnd = {
                        if (accumY < -32f) onOpenPlayer()
                        accumY = 0f
                    },
                    onVerticalDrag = { _, dragAmount -> accumY += dragAmount },
                )
            },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 6.dp, end = 6.dp, bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                AsyncImage(
                    model = song.thumbnail,
                    contentDescription = song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceContainerHighest),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = artistText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ExpressiveMorphingPlayButton(
                    isPlaying = isPlaying,
                    onClick = onTogglePlayPause,
                    width = 38.dp,
                    height = 38.dp,
                    playingCorner = 13.dp,
                    iconSize = 20.dp,
                )
            }

            val activeColor = colors.primary
            val trackColor = colors.surfaceContainerHighest
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp)
                    .height(2.5.dp),
            ) {
                val frac = progressProvider().coerceIn(0f, 1f)
                val r = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(color = trackColor, cornerRadius = r)
                if (frac > 0f) {
                    drawRoundRect(
                        color = activeColor,
                        size = Size(size.width * frac, size.height),
                        cornerRadius = r,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedFourTabToolbarRow(
    activeTab: ExpressiveRootTab,
    onSelectTab: (ExpressiveRootTab) -> Unit,
    onOpenSearch: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tabs = ExpressiveRootTab.entries
    val activeIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier.weight(1f).height(60.dp),
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize().padding(4.dp),
            ) {
                val slotWidth = maxWidth / tabs.size
                val pillOffsetX by animateDpAsState(
                    targetValue = slotWidth * activeIndex,
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    label = "toolbar_indicator_x",
                )

                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillOffsetX.roundToPx(), 0) }
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(colors.primaryContainer),
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        val isSelected = tab == activeTab
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "tab_fg_${tab.name}",
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelectTab(tab) },
                                )
                                .semantics {
                                    selected = isSelected
                                    contentDescription = tab.label
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.height(1.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                ),
                                color = contentColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        Surface(
            onClick = onOpenSearch,
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier
                .size(60.dp)
                .semantics { contentDescription = "Search" },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = MetrolistIcons.Filled.Search,
                    contentDescription = null,
                    tint = colors.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun SearchBottomBarRow(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = MetrolistIcons.Filled.Close,
                    contentDescription = "Close search",
                    tint = colors.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier.weight(1f).height(56.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = MetrolistIcons.Filled.Search,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(20.dp),
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search songs, albums, artists...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = MetrolistIcons.Filled.Close,
                            contentDescription = "Clear search",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubPageBottomBarRow(
    title: String,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = MetrolistIcons.Rounded.KeyboardArrowDown,
                    contentDescription = "Back",
                    tint = colors.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier.weight(1f).height(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Surface(
            onClick = onOpenSearch,
            shape = CircleShape,
            color = colors.surfaceContainerHigh,
            shadowElevation = 3.dp,
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = MetrolistIcons.Filled.Search,
                    contentDescription = "Search",
                    tint = colors.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun PlayerQuickActionToolbar(
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenSleepTimer: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
        shadowElevation = 3.dp,
        modifier = Modifier.height(54.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerToolbarButton(MetrolistIcons.Filled.Lyrics, "Lyrics", onOpenLyrics)
            PlayerToolbarButton(MetrolistIcons.AutoMirrored.Filled.QueueMusic, "Queue", onOpenQueue)
            PlayerToolbarButton(MetrolistIcons.Rounded.Cast, "Cast", onOpenCast)
            PlayerToolbarButton(MetrolistIcons.Filled.History, "Timer", onOpenSleepTimer)
        }
    }
}

@Composable
private fun PlayerToolbarButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.surfaceContainerHigh,
        modifier = Modifier.height(42.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = label, tint = colors.onSurface, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurface, maxLines = 1)
        }
    }
}
