package com.metrolist.android.ui.redesign

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.metrolist.android.playback.AndroidPlaybackController
import com.metrolist.android.playback.PlayerConnection
import com.metrolist.android.viewmodels.HomeViewModel
import com.metrolist.android.viewmodels.LibraryViewModel
import com.metrolist.android.viewmodels.SearchViewModel
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import kotlin.math.max
import kotlin.math.pow

private class LivePlayerToMiniClipShape(private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val e = (1f - (1f - progress.coerceIn(0f, 1f)).pow(1.35f))
        val sidePx = with(density) { 14.dp.toPx() } * e
        val bottomDockClearancePx = with(density) { 80.dp.toPx() }
        val miniHeightPx = with(density) { 60.dp.toPx() }
        val targetTop = (size.height - bottomDockClearancePx - miniHeightPx).coerceAtLeast(0f)
        val topPx = targetTop * e
        val bottomPx = size.height - bottomDockClearancePx * e
        val radPx = with(density) { 20.dp.toPx() } * e
        return Outline.Rounded(
            RoundRect(
                left = sidePx,
                top = topPx,
                right = (size.width - sidePx).coerceAtLeast(sidePx + 1f),
                bottom = bottomPx.coerceAtLeast(topPx + 1f),
                radiusX = radPx,
                radiusY = radPx,
            )
        )
    }
}

@Composable
fun SyncotubeRedesignApp(
    onSwitchToClassicUi: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val playerConnection: PlayerConnection = koinInject()
    val playbackController = remember(playerConnection) { AndroidPlaybackController(playerConnection, scope) }
    val homeVm: HomeViewModel = koinViewModel()
    val searchVm: SearchViewModel = koinViewModel()
    val libraryVm: LibraryViewModel = koinViewModel()
    val playerVm: PlayerViewModel = koinInject()

    LaunchedEffect(playerConnection) { playerConnection.ensureConnected() }
    LaunchedEffect(libraryVm) { libraryVm.setActive(true); libraryVm.refresh(false) }

    val playbackState by playbackController.state.collectAsState()
    val homeState by homeVm.shared.uiState.collectAsState()
    val searchState by searchVm.shared.uiState.collectAsState()
    val libraryState by libraryVm.uiState.collectAsState()
    val playerUiState by playerVm.uiState.collectAsState()

    var backStack by remember { mutableStateOf<List<RedesignRoute>>(listOf(RedesignRoute.Home)) }
    var rootTab by remember { mutableStateOf<RedesignRoute>(RedesignRoute.Home) }
    var scrolledDown by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(RedesignSheet.None) }
    var contextMenu by remember { mutableStateOf<RedesignContextMenuRequest?>(null) }
    var toastMsg by remember { mutableStateOf<String?>(null) }
    var darkOverride by remember { mutableStateOf<Boolean?>(null) }
    var dynamicColor by remember { mutableStateOf(true) }

    var backProgress by remember { mutableFloatStateOf(0f) }
    var isLiveDragging by remember { mutableStateOf(false) }
    var lastCommitWasPredictive by remember { mutableStateOf(false) }
    val playerExpandAnim = remember { Animatable(0f) }

    val currentRoute = backStack.last()
    val previousRoute = if (backStack.size > 1) backStack[backStack.size - 2] else null

    fun showToast(msg: String) {
        toastMsg = msg
        scope.launch {
            delay(1800L)
            if (toastMsg == msg) toastMsg = null
        }
    }

    fun push(route: RedesignRoute) {
        if (backStack.last() == route) return
        scrolledDown = false
        contextMenu = null
        activeSheet = RedesignSheet.None
        backStack = backStack + route
    }

    fun pop() {
        if (backStack.size <= 1) return
        contextMenu = null
        backStack = backStack.dropLast(1)
    }

    fun selectRoot(tab: RedesignRoute) {
        rootTab = tab
        scrolledDown = false
        contextMenu = null
        backStack = listOf(tab)
    }

    fun expandPlayerFromMini() {
        if (backStack.last() == RedesignRoute.Player || playbackState.currentSong == null) return
        lastCommitWasPredictive = true
        backStack = backStack + RedesignRoute.Player
        scope.launch {
            isLiveDragging = true
            playerExpandAnim.snapTo(1f)
            backProgress = 1f
            playerExpandAnim.animateTo(0f, tween(340, easing = RedesignMotion.EmphasizedDecelerate)) { backProgress = value }
            backProgress = 0f
            isLiveDragging = false
            lastCommitWasPredictive = false
        }
    }

    fun collapsePlayerToMini(startP: Float = 0f) {
        if (backStack.last() != RedesignRoute.Player) { pop(); return }
        scope.launch {
            isLiveDragging = true
            playerExpandAnim.snapTo(startP)
            playerExpandAnim.animateTo(1f, tween(280, easing = RedesignMotion.EmphasizedDecelerate)) { backProgress = value }
            lastCommitWasPredictive = true
            pop()
            backProgress = 0f
            isLiveDragging = false
        }
    }

    fun openYtItem(item: YTItem) {
        when (item) {
            is AlbumItem -> push(RedesignRoute.Album(item.id, item.title, item.artists.joinToString(", ") { it.name }, item.thumbnail))
            is PlaylistItem -> push(RedesignRoute.Playlist(item.id, item.title, item.thumbnail))
            is ArtistItem -> push(RedesignRoute.Artist(item.id, item.title, item.thumbnail))
            is SongItem -> playbackController.play(item, listOf(item))
            else -> showToast("Opened ${item.title}")
        }
    }

    fun songMenuEntries(song: SongItem): List<RedesignContextMenuEntry> = listOf(
        RedesignContextMenuEntry("Play next") { playbackController.playNext(listOf(song)); showToast("Queued next") },
        RedesignContextMenuEntry("Add to queue") { playbackController.addToQueue(listOf(song)); showToast("Added to queue") },
        RedesignContextMenuEntry("Start radio") { playbackController.startRadio(song); showToast("Starting radio...") },
        RedesignContextMenuEntry(if (SongLikeState.isLiked(song.id)) "Remove from Liked" else "Add to Liked") {
            SongLikeState.toggleLike(song)
            showToast("Updated Liked songs")
        },
        RedesignContextMenuEntry("Go to artist") {
            val artist = song.artists.firstOrNull { !it.id.isNullOrBlank() }
            if (artist?.id != null) push(RedesignRoute.Artist(artist.id!!, artist.name, artist.thumbnail))
            else showToast("Artist page unavailable")
        },
    )

    // Native Android 1:1 Predictive Back — zero-stutter on both Player collapse & all sub-screens!
    PredictiveBackHandler(enabled = backStack.size > 1) { progressFlow ->
        try {
            isLiveDragging = true
            progressFlow.collect { event -> backProgress = event.progress.coerceIn(0f, 1f) }
            lastCommitWasPredictive = true
            pop()
        } catch (_: CancellationException) {
            // Cancelled gesture
        } finally {
            backProgress = 0f
            isLiveDragging = false
        }
    }

    val darkTheme = darkOverride ?: isSystemInDarkTheme()
    val darkBackdrop = darkTheme || currentRoute == RedesignRoute.Player || currentRoute == RedesignRoute.Lyrics
    RedesignTheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        useLightSystemBarIcons = darkBackdrop,
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val isPlayer = currentRoute == RedesignRoute.Player
                val activeDrag = isLiveDragging && backProgress > 0.002f && previousRoute != null
                val eased = 1f - (1f - backProgress).pow(1.45f)

                @Composable
                fun renderRoute(route: RedesignRoute) {
                    when (route) {
                        RedesignRoute.Home -> RedesignHomeScreen(
                            homeState = homeState,
                            currentSongId = playbackState.currentSong?.id,
                            onScrollChanged = { scrolledDown = it },
                            onSelectChip = { homeVm.shared.toggleChip(it) },
                            onRefresh = { homeVm.shared.refresh {} },
                            onPlaySong = { s, q -> playbackController.play(s, q) },
                            onOpenItem = ::openYtItem,
                            onSongMenuButton = { s, r -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), anchorRect = r) },
                            onSongMenuLongPress = { s, pt -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), tapPosition = pt) },
                            onOpenSettings = { push(RedesignRoute.Settings) },
                            onOpenAccount = { activeSheet = RedesignSheet.Account },
                        )
                        RedesignRoute.Library -> RedesignLibraryScreen(
                            libraryState = libraryState,
                            currentSongId = playbackState.currentSong?.id,
                            onScrollChanged = { scrolledDown = it },
                            onRefresh = { libraryVm.refresh(true) },
                            onPlaySong = { s, q -> playbackController.play(s, q) },
                            onOpenItem = ::openYtItem,
                            onSongMenuButton = { s, r -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), anchorRect = r) },
                            onSongMenuLongPress = { s, pt -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), tapPosition = pt) },
                            onOpenSettings = { push(RedesignRoute.Settings) },
                            onOpenAccount = { activeSheet = RedesignSheet.Account },
                        )
                        RedesignRoute.Search -> RedesignSearchScreen(
                            searchState = searchState,
                            currentSongId = playbackState.currentSong?.id,
                            onPickHistory = { searchVm.shared.searchFromHistory(it) },
                            onPlaySong = { s, q -> playbackController.play(s, q) },
                            onOpenItem = ::openYtItem,
                            onSongMenuButton = { s, r -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), anchorRect = r) },
                            onSongMenuLongPress = { s, pt -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), tapPosition = pt) },
                        )
                        is RedesignRoute.Album -> RedesignCollectionScreen(
                            id = route.id, isAlbum = true, title = route.title, subtitle = route.subtitle, thumbnail = route.thumbnail,
                            currentSongId = playbackState.currentSong?.id,
                            onPlaySongs = { list, idx -> playbackController.playQueue(list, idx, route.title) },
                            onShuffleSongs = { list -> playbackController.shuffleQueue(list, route.title) },
                            onSongMenuButton = { s, r -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), anchorRect = r) },
                            onSongMenuLongPress = { s, pt -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), tapPosition = pt) },
                        )
                        is RedesignRoute.Playlist -> RedesignCollectionScreen(
                            id = route.id, isAlbum = false, title = route.title, subtitle = "Playlist", thumbnail = route.thumbnail,
                            currentSongId = playbackState.currentSong?.id,
                            onPlaySongs = { list, idx -> playbackController.playQueue(list, idx, route.title) },
                            onShuffleSongs = { list -> playbackController.shuffleQueue(list, route.title) },
                            onSongMenuButton = { s, r -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), anchorRect = r) },
                            onSongMenuLongPress = { s, pt -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), tapPosition = pt) },
                        )
                        is RedesignRoute.Artist -> RedesignArtistScreen(
                            id = route.id, name = route.name, thumbnail = route.thumbnail,
                            currentSongId = playbackState.currentSong?.id,
                            onPlaySongs = { list, idx -> playbackController.playQueue(list, idx, route.name) },
                            onOpenItem = ::openYtItem,
                            onSongMenuButton = { s, r -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), anchorRect = r) },
                            onSongMenuLongPress = { s, pt -> contextMenu = RedesignContextMenuRequest(s.title, songMenuEntries(s), tapPosition = pt) },
                        )
                        RedesignRoute.Player -> RedesignPlayerScreen(
                            playbackState = playbackState,
                            dominantColor = playerUiState.dominantColor,
                            onCollapseClick = { collapsePlayerToMini(0f) },
                            onDragProgress = { p -> isLiveDragging = p > 0.002f; backProgress = p },
                            onDragEnd = { shouldCommit ->
                                if (shouldCommit) collapsePlayerToMini(backProgress)
                                else scope.launch {
                                    playerExpandAnim.snapTo(backProgress)
                                    playerExpandAnim.animateTo(0f, tween(220, easing = RedesignMotion.EmphasizedDecelerate)) { backProgress = value }
                                    backProgress = 0f; isLiveDragging = false
                                }
                            },
                            onSeekMs = { playbackController.seekTo(it) },
                            onToggleLike = { SongLikeState.toggleLike(it) },
                            onOpenLyrics = { push(RedesignRoute.Lyrics) },
                            onOpenCast = { activeSheet = RedesignSheet.Cast },
                            onOpenQueue = { activeSheet = RedesignSheet.Queue },
                            onOpenMenu = { rect ->
                                val s = playbackState.currentSong ?: return@RedesignPlayerScreen
                                contextMenu = RedesignContextMenuRequest(
                                    title = s.title,
                                    anchorRect = rect,
                                    entries = listOf(
                                        RedesignContextMenuEntry("Start radio") { playbackController.startRadio(s); showToast("Starting radio...") },
                                        RedesignContextMenuEntry(
                                            label = "Playback speed",
                                            subItems = listOf(
                                                "0.85x Slower" to { playbackController.setPlaybackSpeed(0.85f); showToast("Speed 0.85x") },
                                                "1.0x Normal" to { playbackController.setPlaybackSpeed(1.0f); showToast("Speed 1.0x") },
                                                "1.25x Faster" to { playbackController.setPlaybackSpeed(1.25f); showToast("Speed 1.25x") },
                                            ),
                                        ),
                                        RedesignContextMenuEntry("Classic Metrolist UI") { onSwitchToClassicUi() },
                                    ),
                                )
                            },
                        )
                        RedesignRoute.Lyrics -> RedesignLyricsScreen(
                            playbackState = playbackState,
                            lyrics = playerUiState.lyrics,
                            onBack = ::pop,
                            onSeekMs = { playbackController.seekTo(it) },
                        )
                        RedesignRoute.Settings, is RedesignRoute.SettingsSub -> RedesignSettingsScreen(
                            darkOverride = darkOverride,
                            dynamicColor = dynamicColor,
                            onToggleDark = { darkOverride = it },
                            onToggleDynamicColor = { dynamicColor = it },
                            onSwitchToClassicUi = onSwitchToClassicUi,
                            onToast = ::showToast,
                        )
                    }
                }

                // Layer 1: Live underneath destination
                if (activeDrag && previousRoute != null) {
                    Box(
                        modifier = Modifier.fillMaxSize().zIndex(1f).graphicsLayer {
                            if (isPlayer) {
                                val sc = 0.95f + eased * 0.05f
                                scaleX = sc; scaleY = sc; alpha = 0.72f + eased * 0.28f
                            } else {
                                translationX = -(1f - eased) * 16.dp.toPx()
                                val sc = 0.94f + eased * 0.06f
                                scaleX = sc; scaleY = sc; alpha = 0.72f + eased * 0.28f
                            }
                        },
                    ) {
                        renderRoute(previousRoute)
                    }
                }

                // Layer 2: Active foreground screen (strictly beneath constant bottom dock!)
                Box(
                    modifier = Modifier.fillMaxSize().zIndex(5f).graphicsLayer {
                        if (activeDrag && isPlayer) {
                            clip = true
                            shape = LivePlayerToMiniClipShape(backProgress)
                        } else if (activeDrag) {
                            translationX = eased * 26.dp.toPx()
                            val sc = 1f - eased * 0.11f
                            scaleX = sc; scaleY = sc
                            clip = true
                            shape = RoundedCornerShape((eased * 32f).coerceAtMost(28f).dp)
                            alpha = if (backProgress < 0.62f) 1f - backProgress * 0.12f else max(0f, 1f - (backProgress - 0.52f) * 2.1f)
                        }
                    },
                ) {
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = {
                            if (lastCommitWasPredictive) {
                                lastCommitWasPredictive = false
                                EnterTransition.None togetherWith ExitTransition.None
                            } else if (targetState == RedesignRoute.Home || targetState == RedesignRoute.Library) {
                                (fadeIn(tween(190)) + scaleIn(tween(210, easing = RedesignMotion.EmphasizedDecelerate), initialScale = 0.985f)) togetherWith fadeOut(tween(140))
                            } else {
                                (slideInHorizontally(tween(300, easing = RedesignMotion.EmphasizedDecelerate)) { it / 6 } + fadeIn(tween(220))) togetherWith
                                    (slideOutHorizontally(tween(300, easing = RedesignMotion.EmphasizedDecelerate)) { -it / 10 } + fadeOut(tween(180)))
                            }
                        },
                        label = "redesignRouteTransition",
                    ) { route ->
                        renderRoute(route)
                    }
                }

                val showChrome = !isPlayer && currentRoute != RedesignRoute.Lyrics
                if (showChrome && !activeDrag) {
                    BottomFeatherScrim(modifier = Modifier.align(Alignment.BottomCenter).zIndex(10f))
                }

                val activeSong = playbackState.currentSong
                val showMiniPlayer =
                    activeSong != null &&
                        currentRoute != RedesignRoute.Search &&
                        currentRoute != RedesignRoute.Settings &&
                        currentRoute !is RedesignRoute.SettingsSub &&
                        currentRoute != RedesignRoute.Lyrics &&
                        (currentRoute != RedesignRoute.Player || (activeDrag && backProgress >= 0.5f))
                val miniPlayerContent: (@Composable () -> Unit)? =
                    activeSong?.let { song ->
                        @Composable {
                            val duration = playbackState.durationMs.coerceAtLeast(1L)
                            FloatingMiniPlayer(
                                song = song,
                                isPlaying = playbackState.isPlaying,
                                progress = (playbackState.positionMs.toFloat() / duration).coerceIn(0f, 1f),
                                onExpand = ::expandPlayerFromMini,
                                onTogglePlay = playbackController::togglePlayPause,
                                onNext = playbackController::skipToNext,
                            )
                        }
                    }

                // Layer 3 (TOP): Constant Zero-Sum 3-Capsule Morphing Bottom Dock
                RedesignMorphingDock(
                    currentRoute = currentRoute,
                    previousRoute = previousRoute,
                    rootTab = rootTab,
                    isPlaying = playbackState.isPlaying,
                    scrolledDown = scrolledDown,
                    searchQuery = searchState.query,
                    morphProgress = if (activeDrag) backProgress else 0f,
                    isLiveDragging = activeDrag,
                    onSelectRoot = ::selectRoot,
                    onOpenSearch = { push(RedesignRoute.Search) },
                    onSearchChange = { searchVm.shared.searchQuery(it) },
                    onSearchSubmit = { searchVm.shared.search(recordSearchHistory = true) },
                    onBack = { if (currentRoute == RedesignRoute.Player) collapsePlayerToMini(0f) else pop() },
                    onTogglePlay = playbackController::togglePlayPause,
                    onSkipPrev = playbackController::skipToPrevious,
                    onSkipNext = playbackController::skipToNext,
                    showMiniPlayer = showMiniPlayer && miniPlayerContent != null,
                    miniPlayer = miniPlayerContent,
                    onSubOverflow = { rect ->
                        contextMenu = RedesignContextMenuRequest(
                            title = "Options",
                            anchorRect = rect,
                            entries = listOf(
                                RedesignContextMenuEntry("Cast device") { activeSheet = RedesignSheet.Cast },
                                RedesignContextMenuEntry("Settings") { push(RedesignRoute.Settings) },
                                RedesignContextMenuEntry("Classic Metrolist UI") { onSwitchToClassicUi() },
                            ),
                        )
                    },
                    modifier = Modifier.align(Alignment.BottomCenter).zIndex(20f),
                )

                toastMsg?.let { msg ->
                    Box(
                        modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 152.dp).zIndex(25f)
                            .clip(CircleShape).background(MaterialTheme.colorScheme.onSurface).padding(horizontal = 16.dp, vertical = 9.dp),
                    ) {
                        Text(msg, color = MaterialTheme.colorScheme.background, fontSize = 12.5.sp)
                    }
                }

                Box(Modifier.fillMaxSize().zIndex(30f)) {
                    RedesignContextMenuOverlay(request = contextMenu, onDismiss = { contextMenu = null })
                }

                RedesignModalSheets(
                    sheet = activeSheet,
                    playbackState = playbackState,
                    onDismiss = { activeSheet = RedesignSheet.None },
                    onOpenSettings = { push(RedesignRoute.Settings) },
                    onSwitchToClassicUi = onSwitchToClassicUi,
                    onPlayQueueIndex = playbackController::playQueueIndex,
                    onToast = ::showToast,
                )
            }
        }
    }
}
