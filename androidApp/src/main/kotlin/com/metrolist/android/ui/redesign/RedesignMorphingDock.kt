package com.metrolist.android.ui.redesign

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlin.math.roundToInt

enum class RedesignDockMode { Root, Search, Settings, SettingsSearch, Sub, Hidden }

data class RedesignDockSpec(
    val mode: RedesignDockMode,
    val title: String = "",
    val showMini: Boolean = true,
)

fun redesignDockSpecFor(route: RedesignRoute, settingsSearchActive: Boolean = false): RedesignDockSpec = when (route) {
    RedesignRoute.Home, RedesignRoute.Library -> RedesignDockSpec(RedesignDockMode.Root, showMini = true)
    RedesignRoute.Search -> RedesignDockSpec(RedesignDockMode.Search, showMini = true)
    RedesignRoute.Settings ->
        if (settingsSearchActive) RedesignDockSpec(RedesignDockMode.SettingsSearch, "Search settings", showMini = false)
        else RedesignDockSpec(RedesignDockMode.Settings, "Settings", showMini = false)
    RedesignRoute.Player, RedesignRoute.Lyrics, RedesignRoute.Login ->
        RedesignDockSpec(RedesignDockMode.Hidden, showMini = false)
    RedesignRoute.History -> RedesignDockSpec(RedesignDockMode.Sub, "History", showMini = true)
    RedesignRoute.Downloads -> RedesignDockSpec(RedesignDockMode.Sub, "Downloads", showMini = true)
    is RedesignRoute.Album -> RedesignDockSpec(RedesignDockMode.Sub, route.title, showMini = true)
    is RedesignRoute.Playlist -> RedesignDockSpec(RedesignDockMode.Sub, route.title, showMini = true)
    is RedesignRoute.Artist -> RedesignDockSpec(RedesignDockMode.Sub, route.name, showMini = true)
    is RedesignRoute.NativeSettings -> RedesignDockSpec(RedesignDockMode.Sub, route.title, showMini = false)
}

internal fun computeResponsiveCapsuleWidth(availableWidthDp: Float, fabSizeDp: Float = 60f, gapDp: Float = 10f): Dp {
    return (availableWidthDp - fabSizeDp - gapDp).coerceIn(180f, 280f).dp
}

/**
 * Google Photos floating capsule (280dp x 60dp) + separate 60dp Search FAB (10dp gap),
 * paired with Squig Native's outer capsule spring bounce (0.975 -> 1.0, damping 0.55, stiffness 520)
 * and shared gliding indicator (damping 0.78, stiffness 460).
 * Never morphs into Player — recedes smoothly via playerProgress as Mini-Player expands.
 */
@Composable
fun RedesignMorphingDock(
    currentRoute: RedesignRoute,
    rootTab: RedesignRoute,
    searchQuery: String,
    settingsQuery: String,
    settingsSearchActive: Boolean,
    playerExpandProgress: Float,
    onSelectRoot: (RedesignRoute) -> Unit,
    onOpenSearch: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSearchSubmit: () -> Unit,
    onToggleSettingsSearch: (Boolean) -> Unit,
    onSettingsQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    hasActiveTrack: Boolean = false,
    miniPlayer: (@Composable () -> Unit)? = null,
) {
    val reduceMotion = rememberReduceMotion()
    val haptics = LocalHapticFeedback.current
    val chrome = LocalSyncotubeChrome.current
    val spec = remember(currentRoute, settingsSearchActive) { redesignDockSpecFor(currentRoute, settingsSearchActive) }

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(spec.mode) {
        if (spec.mode == RedesignDockMode.Search || spec.mode == RedesignDockMode.SettingsSearch) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    // Recede independently as mini-player expands into full player (0f = visible, 1f = hidden)
    val routeHidden = if (spec.mode == RedesignDockMode.Hidden) 1f else 0f
    val combinedHide = maxOf(routeHidden, (playerExpandProgress * 1.35f).coerceIn(0f, 1f))

    val showMini = hasActiveTrack &&
        spec.showMini &&
        !(spec.mode == RedesignDockMode.Search && imeVisible) &&
        playerExpandProgress < 0.98f

    // Squig Native outer capsule spring bounce on Home <-> Library switch (0.975 -> 1.0, 0.55 / 520)
    val selectedIndex = if (rootTab == RedesignRoute.Library) 1 else 0
    val bounceScale = remember { Animatable(1f) }
    LaunchedEffect(selectedIndex) {
        if (!reduceMotion) {
            bounceScale.snapTo(0.975f)
            bounceScale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 520f))
        }
    }

    val bg = MaterialTheme.colorScheme.surface
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (spec.mode == RedesignDockMode.Search || spec.mode == RedesignDockMode.SettingsSearch) Modifier.imePadding()
                else Modifier
            )
            .graphicsLayer {
                translationY = combinedHide * 120.dp.toPx()
                alpha = (1f - combinedHide).coerceIn(0f, 1f)
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        val availW = (maxWidth.value - 32f).coerceAtLeast(250f)
        val capsuleW = computeResponsiveCapsuleWidth(availW)
        val combinedW = capsuleW + 10.dp + 60.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.28f to bg.copy(alpha = 0.42f),
                        0.64f to bg.copy(alpha = 0.88f),
                        1.00f to bg,
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(22.dp))

            if (miniPlayer != null && showMini) {
                Box(
                    modifier = Modifier
                        .width(combinedW)
                        .padding(bottom = 10.dp)
                        .graphicsLayer {
                            val vis = (1f - playerExpandProgress * 1.4f).coerceIn(0f, 1f)
                            alpha = vis
                        },
                ) {
                    miniPlayer()
                }
            }

            Row(
                modifier = Modifier.width(combinedW),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (spec.mode) {
                    RedesignDockMode.Root -> {
                        // Main floating navigation capsule (280dp x 60dp, Squig Native bounce + gliding indicator)
                        Surface(
                            color = chrome.dockSurface,
                            contentColor = chrome.dockOnSurface,
                            shape = CircleShape,
                            shadowElevation = 9.dp,
                            modifier = Modifier
                                .width(capsuleW)
                                .height(60.dp)
                                .graphicsLayer {
                                    scaleX = bounceScale.value
                                    scaleY = bounceScale.value
                                },
                        ) {
                            GlidingRootDockTabs(
                                selectedIndex = selectedIndex,
                                onSelectIndex = { idx ->
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectRoot(if (idx == 0) RedesignRoute.Home else RedesignRoute.Library)
                                },
                            )
                        }

                        // Separate circular Search FAB (60dp x 60dp)
                        FloatingActionButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSearch()
                            },
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp, pressedElevation = 8.dp),
                            modifier = Modifier.size(60.dp).semantics { contentDescription = "Search" },
                        ) {
                            Icon(MetrolistIcons.Filled.Search, contentDescription = null, modifier = Modifier.size(24.dp))
                        }
                    }

                    RedesignDockMode.Search, RedesignDockMode.SettingsSearch -> {
                        val isSettingsSearch = spec.mode == RedesignDockMode.SettingsSearch
                        val activeQuery = if (isSettingsSearch) settingsQuery else searchQuery
                        val onQueryChange = if (isSettingsSearch) onSettingsQueryChange else onSearchChange
                        val onClose = if (isSettingsSearch) {
                            { onSettingsQueryChange(""); onToggleSettingsSearch(false) }
                        } else onBack

                        Surface(
                            color = chrome.dockSurface,
                            contentColor = chrome.dockOnSurface,
                            shape = CircleShape,
                            shadowElevation = 9.dp,
                            modifier = Modifier.size(56.dp).clip(CircleShape).clickable(onClick = onClose),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(MetrolistIcons.Filled.Close, contentDescription = "Close search", modifier = Modifier.size(22.dp))
                            }
                        }
                        Surface(
                            color = chrome.dockSurface,
                            contentColor = chrome.dockOnSurface,
                            shape = CircleShape,
                            shadowElevation = 9.dp,
                            modifier = Modifier.weight(1f).height(56.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(start = 18.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicTextField(
                                    value = activeQuery,
                                    onValueChange = onQueryChange,
                                    singleLine = true,
                                    textStyle = TextStyle(color = chrome.dockOnSurface, fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { if (!isSettingsSearch) onSearchSubmit() }),
                                    decorationBox = { inner ->
                                        if (activeQuery.isEmpty()) {
                                            Text(
                                                text = if (isSettingsSearch) "Search settings…" else "Search songs, artists…",
                                                color = chrome.dockOnSurfaceMuted,
                                                fontSize = 14.sp,
                                                maxLines = 1,
                                            )
                                        }
                                        inner()
                                    },
                                    modifier = Modifier.weight(1f).focusRequester(searchFocusRequester),
                                )
                                if (activeQuery.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier.size(48.dp).clip(CircleShape).clickable { onQueryChange("") },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(MetrolistIcons.Filled.Close, contentDescription = "Clear", tint = chrome.dockOnSurfaceMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    RedesignDockMode.Settings -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(60.dp).clip(CircleShape).clickable(onClick = onBack),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(MetrolistIcons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(22.dp))
                            }
                        }
                        Surface(
                            color = chrome.dockSurface,
                            contentColor = chrome.dockOnSurface,
                            shape = CircleShape,
                            shadowElevation = 9.dp,
                            modifier = Modifier.weight(1f).height(60.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Settings", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                        FloatingActionButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleSettingsSearch(true)
                            },
                            shape = CircleShape,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
                            modifier = Modifier.size(60.dp).semantics { contentDescription = "Search settings" },
                        ) {
                            Icon(MetrolistIcons.Filled.Search, contentDescription = null, modifier = Modifier.size(24.dp))
                        }
                    }

                    RedesignDockMode.Sub -> {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier.size(56.dp).clip(CircleShape).clickable(onClick = onBack),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(MetrolistIcons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", modifier = Modifier.size(22.dp))
                            }
                        }
                        Surface(
                            color = chrome.dockSurface,
                            contentColor = chrome.dockOnSurface,
                            shape = CircleShape,
                            shadowElevation = 9.dp,
                            modifier = Modifier.weight(1f).height(56.dp),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = spec.title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    RedesignDockMode.Hidden -> Unit
                }
            }
        }
    }
}

@Composable
private fun GlidingRootDockTabs(
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
) {
    val chrome = LocalSyncotubeChrome.current
    val density = LocalDensity.current
    val tabBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    val target = tabBounds[selectedIndex]
    val indicatorX by animateFloatAsState(
        targetValue = target?.first ?: 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        label = "dockIndicatorX",
    )
    val indicatorW by animateFloatAsState(
        targetValue = target?.second ?: 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        label = "dockIndicatorW",
    )

    Box(
        modifier = Modifier.fillMaxSize().padding(5.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (indicatorW > 1f) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorX.roundToInt(), 0) }
                    .width(with(density) { indicatorW.toDp() })
                    .height(50.dp)
                    .clip(CircleShape)
                    .background(chrome.dockPillActive),
            )
        }
        Row(
            modifier = Modifier.fillMaxSize().selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(
                Triple(0, "Home", MetrolistIcons.Filled.Home),
                Triple(1, "Library", MetrolistIcons.Filled.LibraryMusic),
            ).forEach { (idx, label, icon) ->
                val selected = idx == selectedIndex
                val fg by animateColorAsState(
                    targetValue = if (selected) chrome.dockPillActiveContent else chrome.dockOnSurfaceMuted,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 700f),
                    label = "tabFg_$idx",
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(CircleShape)
                        .onGloballyPositioned { coords ->
                            tabBounds[idx] = coords.positionInParent().x to coords.size.width.toFloat()
                        }
                        .selectable(selected = selected, role = Role.Tab, onClick = { if (!selected) onSelectIndex(idx) }),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = label,
                        color = fg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
