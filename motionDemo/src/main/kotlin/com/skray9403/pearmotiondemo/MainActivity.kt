package com.skray9403.pearmotiondemo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VolumeDown
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class PlayerMode { Artwork, Lyrics, Queue }

private data class DemoLyric(val text: String, val translation: String)

private val demoLyrics = listOf(
    DemoLyric("It's a golden hour", "The day is settling into light"),
    DemoLyric("And everything feels right", "The world is quiet for a moment"),
    DemoLyric("The sky is painted in gold", "A little warmth remains above us"),
    DemoLyric("And so are you", "You glow against the evening"),
    DemoLyric("I don't want this to end", "Let this moment stay a while"),
    DemoLyric("Let's stay a little more", "There's nowhere else to be"),
    DemoLyric("In this golden hour", "Until the last light disappears"),
    DemoLyric("We'll remember how it felt", "A little light to take home"),
    DemoLyric("When the night arrives", "The colors slowly turn to blue"),
    DemoLyric("I'll keep this moment close", "And let the quiet carry us"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PearMotionDemo() }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun PearMotionDemo() {
    val context = LocalContext.current
    val scheme = if (android.os.Build.VERSION.SDK_INT >= 31) {
        dynamicDarkColorScheme(context)
    } else {
        darkColorScheme(
            primary = Color(0xFFFFC4B9),
            onPrimary = Color(0xFF5B1714),
            primaryContainer = Color(0xFF74332D),
            onPrimaryContainer = Color(0xFFFFDAD3),
            secondary = Color(0xFFE7BDB5),
            surface = Color(0xFF211D23),
            surfaceContainer = Color(0xFF2C262E),
            surfaceContainerHigh = Color(0xFF39313B),
            onSurface = Color(0xFFF3E7E9),
            onSurfaceVariant = Color(0xFFD1C1C8),
        )
    }

    var rootTab by rememberSaveable { mutableIntStateOf(0) }
    var playerOpen by rememberSaveable { mutableStateOf(true) }
    var panel by rememberSaveable { mutableStateOf(PlayerMode.Artwork) }
    var fullLyrics by rememberSaveable { mutableStateOf(false) }
    var isPlaying by rememberSaveable { mutableStateOf(true) }
    var favorite by rememberSaveable { mutableStateOf(false) }
    var translationOn by rememberSaveable { mutableStateOf(false) }
    var outputOn by rememberSaveable { mutableStateOf(false) }
    var progress by rememberSaveable { mutableFloatStateOf(0.43f) }
    var volume by rememberSaveable { mutableFloatStateOf(0.28f) }
    var activeLyric by rememberSaveable { mutableIntStateOf(1) }
    var lyricProgress by rememberSaveable { mutableFloatStateOf(0f) }
    var libraryFilter by rememberSaveable { mutableIntStateOf(0) }
    var searchDialog by remember { mutableStateOf(false) }
    var searchText by rememberSaveable { mutableStateOf("") }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(isPlaying, playerOpen) {
        if (!isPlaying || !playerOpen || panel == PlayerMode.Queue) return@LaunchedEffect
        while (true) {
            delay(65)
            lyricProgress += 0.012f
            progress = (progress + 0.00012f).coerceAtMost(1f)
            if (lyricProgress >= 1f) {
                lyricProgress = 0f
                activeLyric = (activeLyric + 1) % demoLyrics.size
            }
        }
    }

    BackHandler(enabled = playerOpen) {
        when {
            fullLyrics -> fullLyrics = false
            panel != PlayerMode.Artwork -> panel = PlayerMode.Artwork
            else -> playerOpen = false
        }
    }

    MaterialTheme(colorScheme = scheme, typography = Typography()) {
        SharedTransitionLayout {
            Box(Modifier.fillMaxSize().background(Color(0xFF171821))) {
                HomeLibraryScreen(
                    sharedTransitionScope = this@SharedTransitionLayout,
                    playerOpen = playerOpen,
                selectedTab = rootTab,
                filter = libraryFilter,
                onFilter = { libraryFilter = it },
                onOpenPlayer = { playerOpen = true },
                onRootTab = {
                    rootTab = it
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                },
                onSearch = { searchDialog = true },
            )

                AnimatedVisibility(
                    visible = playerOpen,
                    enter = fadeIn(tween(120)),
                    exit = fadeOut(tween(100)),
                ) {
                    val playerBoundsModifier = with(this@SharedTransitionLayout) {
                        Modifier.sharedBounds(
                            sharedContentState = rememberSharedContentState(key = "player-container"),
                            animatedVisibilityScope = this@AnimatedVisibility,
                            boundsTransform = { _, _ -> MotionTokens.playerBounds },
                        )
                    }
                    NowPlayingDemo(
                        modifier = playerBoundsModifier,
                        sharedTransitionScope = this@SharedTransitionLayout,
                    panel = panel,
                    onPanel = { panel = it },
                    fullLyrics = fullLyrics,
                    onFullLyrics = { fullLyrics = it },
                    isPlaying = isPlaying,
                    onPlayPause = { isPlaying = !isPlaying },
                    favorite = favorite,
                    onFavorite = { favorite = !favorite },
                    translationOn = translationOn,
                    onTranslation = { translationOn = it },
                    outputOn = outputOn,
                    onOutput = { outputOn = it },
                    progress = progress,
                    onProgress = { progress = it },
                    volume = volume,
                    onVolume = { volume = it },
                    activeLyric = activeLyric,
                    onActiveLyric = { activeLyric = it; lyricProgress = 0f },
                    lyricProgress = lyricProgress,
                    onCollapse = { playerOpen = false },
                )
            }

            if (searchDialog) {
                AlertDialog(
                    onDismissRequest = { searchDialog = false },
                    title = { Text("Search music") },
                    text = {
                        OutlinedTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            singleLine = true,
                            label = { Text("Songs, artists, albums") },
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = { searchDialog = false }) { Text("Search") }
                    },
                    dismissButton = {
                        TextButton(onClick = { searchDialog = false }) { Text("Close") }
                    },
                )
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun HomeLibraryScreen(
    sharedTransitionScope: SharedTransitionScope,
    playerOpen: Boolean,
    selectedTab: Int,
    filter: Int,
    onFilter: (Int) -> Unit,
    onOpenPlayer: () -> Unit,
    onRootTab: (Int) -> Unit,
    onSearch: () -> Unit,
) {
    val titles = if (selectedTab == 0) listOf("Made for this evening", "Recently played", "Your daily mix")
    else listOf("Playlists", "Albums", "Artists")

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF282335), Color(0xFF151820))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(if (selectedTab == 0) "Good evening" else "Your library", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("A small motion study", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            FilledTonalIconButton(onClick = onSearch) {
                Icon(Icons.Filled.Search, contentDescription = "Search")
            }
        }

        if (selectedTab == 1) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                listOf("All", "Playlists", "Albums").forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = filter == index,
                        onClick = { onFilter(index) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                    ) { Text(label) }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            itemsIndexed(titles) { index, title ->
                if (selectedTab == 0) {
                    Card(
                        onClick = onOpenPlayer,
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            SunsetThumb(Modifier.size(76.dp).clip(RoundedCornerShape(18.dp)))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(if (index == 0) "Golden Hour · Aurora" else "A warm, familiar mix", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Icon(Icons.Outlined.PlayArrow, contentDescription = "Play")
                        }
                    }
                } else {
                    Card(
                        onClick = onOpenPlayer,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (index == 0) Icons.Filled.LibraryMusic else Icons.AutoMirrored.Outlined.QueueMusic, contentDescription = null)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(if (filter == 0) title else title.dropLast(1) + " " + (filter + index + 2), fontWeight = FontWeight.SemiBold)
                                Text("Dummy collection · 18 items", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !playerOpen,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(100)),
        ) {
            MiniPlayerCard(
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = this@AnimatedVisibility,
                onClick = onOpenPlayer,
            )
        }
        Spacer(Modifier.height(12.dp))
        MorphingDock(selectedIndex = selectedTab, onSelect = onRootTab, onSearch = onSearch)
        Spacer(Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun MiniPlayerCard(
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onClick: () -> Unit,
) {
    val containerModifier = with(sharedTransitionScope) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "player-container"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = { _, _ -> MotionTokens.playerBounds },
        )
    }
    val artworkModifier = with(sharedTransitionScope) {
        Modifier.sharedElement(
            sharedContentState = rememberSharedContentState(key = "demo-album-art"),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = { _, _ -> MotionTokens.playerBounds },
        )
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().then(containerModifier),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            SunsetThumb(artworkModifier.size(44.dp).clip(RoundedCornerShape(12.dp)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Golden Hour", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Aurora · Playing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous")
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Outlined.Pause, contentDescription = "Pause")
            Spacer(Modifier.width(5.dp))
        }
    }
}

@Composable
private fun MorphingDock(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onSearch: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(selectedIndex) {
        bounce.snapTo(0.975f)
        bounce.animateTo(1f, MotionTokens.dockBounce)
    }

    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val usable = (maxWidth - 32.dp - 70.dp).coerceIn(180.dp, 280.dp)
        val itemWidth = usable / 2
        val indicatorX by animateDpAsState(
            targetValue = itemWidth * selectedIndex + 5.dp,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
            label = "dockIndicatorX",
        )
        val indicatorWidth by animateDpAsState(
            targetValue = itemWidth,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
            label = "dockIndicatorW",
        )

        Row(
            modifier = Modifier.width(usable + 70.dp + 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = CircleShape,
                shadowElevation = 9.dp,
                modifier = Modifier
                    .width(usable)
                    .height(60.dp)
                    .graphicsLayer { scaleX = bounce.value; scaleY = bounce.value },
            ) {
                Box(Modifier.fillMaxSize().padding(5.dp), contentAlignment = Alignment.CenterStart) {
                    Box(
                        Modifier
                            .offset(x = indicatorX)
                            .width(indicatorWidth)
                            .height(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                    )
                    Row(Modifier.fillMaxSize().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                        DockTab(0, selectedIndex, "Home", Icons.Filled.Home, onSelect, haptics, Modifier.weight(1f))
                        DockTab(1, selectedIndex, "Library", Icons.Filled.LibraryMusic, onSelect, haptics, Modifier.weight(1f))
                    }
                }
            }

            FloatingActionButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSearch()
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(60.dp).semantics { contentDescription = "Search" },
            ) {
                Icon(Icons.Filled.Search, contentDescription = null)
            }
        }
    }
}

@Composable
private fun DockTab(
    index: Int,
    selectedIndex: Int,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onSelect: (Int) -> Unit,
    haptics: HapticFeedback,
    modifier: Modifier,
) {
    val selected = index == selectedIndex
    val fg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 700f),
        label = "dockTint$index",
    )
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.Tab) {
                if (!selected) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect(index)
                }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun NowPlayingDemo(
    modifier: Modifier,
    sharedTransitionScope: SharedTransitionScope,
    panel: PlayerMode,
    onPanel: (PlayerMode) -> Unit,
    fullLyrics: Boolean,
    onFullLyrics: (Boolean) -> Unit,
    isPlaying: Boolean,
    onPlayPause: () -> Unit,
    favorite: Boolean,
    onFavorite: () -> Unit,
    translationOn: Boolean,
    onTranslation: (Boolean) -> Unit,
    outputOn: Boolean,
    onOutput: (Boolean) -> Unit,
    progress: Float,
    onProgress: (Float) -> Unit,
    volume: Float,
    onVolume: (Float) -> Unit,
    activeLyric: Int,
    onActiveLyric: (Int) -> Unit,
    lyricProgress: Float,
    onCollapse: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }
    val dismissDistancePx = with(LocalDensity.current) { MotionTokens.dismissDistance.toPx() }

    Box(modifier.fillMaxSize()) {
        SunsetArtwork(
            Modifier
                .fillMaxSize()
                .blur(74.dp)
                .graphicsLayer { scaleX = 1.28f; scaleY = 1.28f },
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color(0x660D111A),
                    0.44f to Color(0x803A2F39),
                    1f to Color(0xE51B1821),
                ),
            ),
        )
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = offsetY.value }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .draggable(
                        orientation = androidx.compose.foundation.gestures.Orientation.Vertical,
                        state = rememberDraggableState { amount ->
                            scope.launch { offsetY.snapTo((offsetY.value + amount).coerceAtLeast(0f)) }
                        },
                        onDragStopped = { velocity ->
                            if (offsetY.value > dismissDistancePx || velocity > MotionTokens.dismissVelocityPxPerSecond) {
                                onCollapse()
                            } else {
                                scope.launch { offsetY.animateTo(0f, MotionTokens.playerDismiss) }
                            }
                        },
                    ),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    Modifier
                        .padding(top = 7.dp)
                        .size(width = 40.dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.55f)),
                )
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                AnimatedContent(
                    targetState = panel,
                    transitionSpec = {
                        fadeIn(MotionTokens.panelEnter) togetherWith fadeOut(MotionTokens.panelExit)
                    },
                    label = "playerPanel",
                ) { targetPanel ->
                    val art = with(sharedTransitionScope) {
                        Modifier.sharedElement(
                            rememberSharedContentState(key = "demo-album-art"),
                            animatedVisibilityScope = this@AnimatedContent,
                            boundsTransform = { _, _ -> MotionTokens.playerBounds },
                        )
                    }
                    when (targetPanel) {
                            PlayerMode.Artwork -> ArtworkPanel(
                                artModifier = art,
                                favorite = favorite,
                                onFavorite = onFavorite,
                            )
                            PlayerMode.Lyrics -> LyricsPanel(
                                artModifier = art,
                                activeLyric = activeLyric,
                                lyricProgress = lyricProgress,
                                translationOn = translationOn,
                                onTranslation = onTranslation,
                                fullLyrics = fullLyrics,
                                onFullLyrics = onFullLyrics,
                                onActiveLyric = onActiveLyric,
                                favorite = favorite,
                                onFavorite = onFavorite,
                            )
                            PlayerMode.Queue -> QueuePanel(artModifier = art)
                    }
                }

            }

            AnimatedVisibility(
                visible = !fullLyrics,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column {
                    PlaybackProgress(progress, onProgress)
                    Spacer(Modifier.height(6.dp))
                    TransportControls(isPlaying, onPlayPause)
                    Spacer(Modifier.height(12.dp))
                    VolumeControl(volume, onVolume)
                }
            }

            Spacer(Modifier.height(12.dp))
            PlayerModeSelector(panel, onPanel, outputOn, onOutput)
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ArtworkPanel(
    artModifier: Modifier,
    favorite: Boolean,
    onFavorite: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val artHeight = minOf(maxHeight * 0.70f, (maxWidth - 12.dp) / 0.76f)
        val artWidth = artHeight * 0.76f
        Box(
            artModifier
                .align(Alignment.TopCenter)
                .width(artWidth)
                .height(artHeight)
                .clip(RoundedCornerShape(28.dp)),
        ) {
            SunsetArtwork(
                Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            Brush.verticalGradient(
                                0f to Color.Black,
                                0.80f to Color.Black,
                                0.90f to Color.Black.copy(alpha = 0.56f),
                                0.96f to Color.Black.copy(alpha = 0.18f),
                                1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            )
        }

        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Golden Hour", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Aurora", style = MaterialTheme.typography.titleMedium, color = Color(0xFFFFC5B8))
            }
            FilledTonalIconButton(onClick = onFavorite) {
                Icon(if (favorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "Favorite")
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalIconButton(onClick = {}) {
                Icon(Icons.Outlined.MoreHoriz, contentDescription = "More options")
            }
        }
    }
}

@Composable
private fun LyricsPanel(
    artModifier: Modifier,
    activeLyric: Int,
    lyricProgress: Float,
    translationOn: Boolean,
    onTranslation: (Boolean) -> Unit,
    fullLyrics: Boolean,
    onFullLyrics: (Boolean) -> Unit,
    onActiveLyric: (Int) -> Unit,
    favorite: Boolean,
    onFavorite: () -> Unit,
) {
    val listState = rememberLazyListState()
    val dragging by listState.interactionSource.collectIsDraggedAsState()
    var lastUserScroll by remember { mutableLongStateOf(0L) }
    LaunchedEffect(dragging) {
        if (dragging) lastUserScroll = System.currentTimeMillis()
    }
    LaunchedEffect(activeLyric) {
        if (activeLyric >= 0 && System.currentTimeMillis() - lastUserScroll > MotionTokens.lyricAutoFollowDelayMs) {
            val viewport = listState.layoutInfo.viewportSize.height
            if (viewport > 0) {
                listState.animateScrollToItem(
                    activeLyric,
                    scrollOffset = -(viewport * MotionTokens.lyricAnchorViewportFraction).roundToInt(),
                )
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                artModifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
            ) { SunsetArtwork(Modifier.fillMaxSize()) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Golden Hour", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("Aurora", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            FilledTonalIconButton(onClick = { onTranslation(!translationOn) }) {
                Icon(Icons.Outlined.Translate, contentDescription = "Toggle translation")
            }
            FilledTonalIconButton(onClick = {}) {
                Icon(Icons.Outlined.Share, contentDescription = "Share lyrics")
            }
            FilledTonalIconButton(onClick = { onFullLyrics(!fullLyrics) }) {
                Icon(if (fullLyrics) Icons.Outlined.CloseFullscreen else Icons.Outlined.OpenInFull, contentDescription = "Toggle full-screen lyrics")
            }
            FilledTonalIconButton(onClick = onFavorite) {
                Icon(if (favorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "Favorite")
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().fadingEdges(),
            contentPadding = PaddingValues(top = 10.dp, bottom = 220.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(demoLyrics) { index, lyric ->
                val active = index == activeLyric
                val alpha by animateFloatAsState(
                    targetValue = when {
                        active -> 1f
                        index < activeLyric -> 0.30f
                        else -> 0.42f
                    },
                    animationSpec = MotionTokens.lyricOpacity,
                    label = "lyricAlpha$index",
                )
                val scale by animateFloatAsState(
                    targetValue = if (active) 1f else 0.95f,
                    animationSpec = MotionTokens.lyricScale,
                    label = "lyricScale$index",
                )
                Column(
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onActiveLyric(index) }
                        .padding(vertical = 10.dp, horizontal = 10.dp),
                ) {
                    Text(
                        text = if (active) karaokeLine(lyric.text, lyricProgress) else AnnotatedString(lyric.text),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 27.sp,
                            lineHeight = 34.sp,
                            letterSpacing = (-0.5).sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White.copy(alpha = alpha),
                    )
                    if (translationOn) {
                        Text(
                            lyric.translation,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = alpha * 0.62f),
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueuePanel(artModifier: Modifier) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(artModifier.size(64.dp).clip(RoundedCornerShape(12.dp))) { SunsetArtwork(Modifier.fillMaxSize()) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Golden Hour", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Playing next", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text("Playing Next", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("8 songs in this queue", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 150.dp)) {
            itemsIndexed(listOf("Midnight City", "Sunset Lover", "Space Song", "Cherry Wine", "Holocene", "Youth", "The Night We Met")) { index, title ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text((index + 2).toString(), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(28.dp))
                        SunsetThumb(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(title, fontWeight = FontWeight.SemiBold)
                            Text("Demo artist", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.AutoMirrored.Outlined.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackProgress(value: Float, onValueChange: (Float) -> Unit) {
    Column {
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.24f),
            ),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime((value * 242).toInt()), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f))
            Text("-" + formatTime(((1f - value) * 242).toInt()), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f))
        }
    }
}

@Composable
private fun TransportControls(isPlaying: Boolean, onPlayPause: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        FilledTonalIconButton(onClick = {}) {
            Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous")
        }
        FilledIconButton(
            onClick = onPlayPause,
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
        ) {
            Icon(if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = if (isPlaying) "Pause" else "Play", modifier = Modifier.size(34.dp))
        }
        FilledTonalIconButton(onClick = {}) {
            Icon(Icons.Outlined.SkipNext, contentDescription = "Next")
        }
    }
}

@Composable
private fun VolumeControl(value: Float, onValueChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.VolumeDown, contentDescription = null, tint = Color.White.copy(alpha = 0.68f))
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.24f),
            ),
        )
        Icon(Icons.Outlined.VolumeUp, contentDescription = null, tint = Color.White.copy(alpha = 0.68f))
    }
}

@Composable
private fun PlayerModeSelector(
    panel: PlayerMode,
    onPanel: (PlayerMode) -> Unit,
    outputOn: Boolean,
    onOutput: (Boolean) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        val items = listOf("Lyrics", "Output", "Queue")
        items.forEachIndexed { index, label ->
            val selected = when (index) {
                0 -> panel == PlayerMode.Lyrics
                1 -> outputOn
                else -> panel == PlayerMode.Queue
            }
            SegmentedButton(
                selected = selected,
                onClick = {
                    when (index) {
                        0 -> {
                            onOutput(false)
                            onPanel(if (panel == PlayerMode.Lyrics) PlayerMode.Artwork else PlayerMode.Lyrics)
                        }
                        1 -> {
                            onOutput(!outputOn)
                            onPanel(PlayerMode.Artwork)
                        }
                        else -> {
                            onOutput(false)
                            onPanel(if (panel == PlayerMode.Queue) PlayerMode.Artwork else PlayerMode.Queue)
                        }
                    }
                },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                icon = {
                    when (index) {
                        0 -> Icon(Icons.Outlined.FormatQuote, contentDescription = null)
                        1 -> Icon(Icons.Outlined.Cast, contentDescription = null)
                        else -> Icon(Icons.AutoMirrored.Outlined.QueueMusic, contentDescription = null)
                    }
                },
            ) { Text(label, maxLines = 1) }
        }
    }
}

@Composable
private fun SunsetThumb(modifier: Modifier = Modifier) {
    Box(modifier) { SunsetArtwork(Modifier.fillMaxSize()) }
}

@Composable
private fun SunsetArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier.background(Color(0xFF5F4754))) {
        val w = size.width
        val h = size.height
        drawRect(
            Brush.verticalGradient(
                0f to Color(0xFF222D48),
                0.34f to Color(0xFF84566F),
                0.64f to Color(0xFFF39A70),
                1f to Color(0xFF242638),
            ),
        )
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFFFF0C1).copy(alpha = 0.88f), Color(0xFFFFBD83).copy(alpha = 0.48f), Color.Transparent),
                center = Offset(w * 0.48f, h * 0.59f),
                radius = w * 0.34f,
            ),
            radius = w * 0.34f,
            center = Offset(w * 0.48f, h * 0.59f),
        )
        drawCircle(Color(0xFFFFE2A7), radius = w * 0.055f, center = Offset(w * 0.48f, h * 0.59f))

        fun cloud(cx: Float, cy: Float, radius: Float, alpha: Float) {
            val cloudBrush = Brush.radialGradient(
                listOf(Color(0xFFFFD0B3).copy(alpha = alpha), Color(0xFFD18A89).copy(alpha = alpha * 0.35f), Color.Transparent),
                center = Offset(w * cx, h * cy),
                radius = w * radius,
            )
            drawCircle(cloudBrush, radius = w * radius, center = Offset(w * cx, h * cy))
        }
        cloud(0.19f, 0.24f, 0.28f, 0.55f)
        cloud(0.73f, 0.31f, 0.34f, 0.58f)
        cloud(0.48f, 0.43f, 0.27f, 0.34f)

        val farHill = Path().apply {
            moveTo(0f, h * 0.73f)
            cubicTo(w * 0.16f, h * 0.65f, w * 0.27f, h * 0.71f, w * 0.42f, h * 0.70f)
            cubicTo(w * 0.62f, h * 0.66f, w * 0.77f, h * 0.72f, w, h * 0.66f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(farHill, Color(0xFF4A3D50).copy(alpha = 0.78f))

        val nearHill = Path().apply {
            moveTo(0f, h * 0.82f)
            cubicTo(w * 0.20f, h * 0.75f, w * 0.40f, h * 0.84f, w * 0.55f, h * 0.79f)
            cubicTo(w * 0.72f, h * 0.75f, w * 0.83f, h * 0.83f, w, h * 0.77f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(nearHill, Color(0xFF171C2A))
    }
}

private fun Modifier.fadingEdges(): Modifier = graphicsLayer {
    compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
}.drawWithContent {
    drawContent()
    drawRect(
        Brush.verticalGradient(
            0f to Color.Transparent,
            0.06f to Color.Black,
            0.82f to Color.Black,
            1f to Color.Transparent,
        ),
        blendMode = BlendMode.DstIn,
    )
}

private fun karaokeLine(text: String, progress: Float): AnnotatedString {
    val words = Regex("""\S+\s*""").findAll(text).map { it.value }.toList()
    val total = words.sumOf { it.trim().length.coerceAtLeast(1) }.coerceAtLeast(1)
    val t = progress.coerceIn(0f, 1f) * total
    return buildAnnotatedString {
        var consumed = 0f
        words.forEach { word ->
            val length = word.trim().length.coerceAtLeast(1)
            val fill = ((t - consumed) / length).coerceIn(0f, 1f)
            consumed += length
            pushStyle(SpanStyle(color = Color.White.copy(alpha = 0.42f + 0.58f * fill)))
            append(word)
            pop()
        }
    }
}

private fun formatTime(totalSeconds: Int): String {
    val minutes = totalSeconds.coerceAtLeast(0) / 60
    val seconds = totalSeconds.coerceAtLeast(0) % 60
    return "%d:%02d".format(minutes, seconds)
}
