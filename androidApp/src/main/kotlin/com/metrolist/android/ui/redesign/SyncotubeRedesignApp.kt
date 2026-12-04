package com.metrolist.android.ui.redesign

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.core.view.WindowCompat
import coil3.imageLoader
import com.metrolist.android.LocalMiniPlayerBottomInset
import com.metrolist.android.LocalPlaylistAdder
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.ui.components.LocalDownloadedSongIds
import com.metrolist.shared.ui.mobile.rememberSongsPlaylistAdder
import com.metrolist.shared.ui.playback.LocalPlaybackController
import com.metrolist.android.playback.AndroidPlaybackController
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.android.playback.PlayerConnection
import com.metrolist.android.playback.SongDownloadManager
import com.metrolist.android.ui.IncomingDestination
import com.metrolist.android.ui.screens.AlbumScreen
import com.metrolist.android.ui.screens.ArtistScreenHost
import com.metrolist.android.ui.screens.LoginScreen
import com.metrolist.android.ui.screens.PlayerDeviceConnectSheet
import com.metrolist.android.ui.screens.PlaylistScreen
import com.metrolist.android.ui.screens.SettingsScreen
import com.metrolist.android.ui.theme.PlayerColorExtractor
import com.metrolist.android.ui.toIncomingDestination
import com.metrolist.android.viewmodels.HistoryViewModel
import com.metrolist.android.viewmodels.HomeViewModel
import com.metrolist.android.viewmodels.LibraryViewModel
import com.metrolist.android.viewmodels.SearchViewModel
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.isAvailableOffline
import com.metrolist.shared.playback.SleepTimerState
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.playback.PlaybackUiState
import com.metrolist.shared.ui.settings.SettingsPageId
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import kotlin.math.roundToInt

sealed interface DesignLabRoute {
    data object Root : DesignLabRoute
    data object Search : DesignLabRoute
    data object History : DesignLabRoute
    data object Downloads : DesignLabRoute
    data class Album(val id: String, val title: String, val subtitle: String, val artworkUrl: String?) : DesignLabRoute
    data class Playlist(val id: String, val title: String, val subtitle: String, val artworkUrl: String?) : DesignLabRoute
    data class Artist(val id: String, val name: String, val artworkUrl: String?) : DesignLabRoute
    data object Lyrics : DesignLabRoute
    data object DesignStudio : DesignLabRoute
    data class NativeSettings(val initialPage: SettingsPageId? = null, val title: String = "Settings") : DesignLabRoute
    data object Login : DesignLabRoute
}

enum class DesignLabSheet { None, Queue, Cast, SleepTimer, Account }

fun shouldShowFloatingTopHeader(route: DesignLabRoute): Boolean = when (route) {
    is DesignLabRoute.Album,
    is DesignLabRoute.Playlist,
    is DesignLabRoute.Artist,
    is DesignLabRoute.NativeSettings,
    DesignLabRoute.Login,
    DesignLabRoute.Lyrics,
    -> false
    else -> true
}

fun shouldShowBottomChrome(route: DesignLabRoute): Boolean = when (route) {
    DesignLabRoute.Login,
    is DesignLabRoute.NativeSettings,
    -> false
    else -> true
}

fun shouldShowBottomMiniPlayer(route: DesignLabRoute, language: DesignLanguage = DesignLanguage.LITETUNE_RENDITION_I): Boolean =
    route == DesignLabRoute.Root && language.dockStyle != DockStyle.SOMA_HARDWARE_DECK

private data class PlaybackMetaState(
    val currentSong: SongItem? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val queue: List<SongItem> = emptyList(),
    val currentQueueIndex: Int = -1,
    val isShuffled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val sleepTimerState: SleepTimerState = SleepTimerState(),
)

private fun PlaybackUiState.toMetaState(): PlaybackMetaState = PlaybackMetaState(
    currentSong = currentSong,
    isPlaying = isPlaying,
    durationMs = durationMs,
    queue = queue,
    currentQueueIndex = currentQueueIndex,
    isShuffled = isShuffled,
    repeatMode = repeatMode,
    sleepTimerState = sleepTimerState,
)

@Composable
private fun DesignLabSystemBarsEffect(darkContentScreen: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insets = WindowCompat.getInsetsController(window, view)
            insets.isAppearanceLightStatusBars = !darkContentScreen
            insets.isAppearanceLightNavigationBars = !darkContentScreen
        }
    }
}

@Composable
fun SyncotubeRedesignApp(
    incomingIntent: Intent? = null,
    incomingPlaybackSong: Deferred<SongItem>? = null,
    onConsumeIncomingIntent: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val playerConnection: PlayerConnection = koinInject()
    val playbackController = remember(playerConnection) { AndroidPlaybackController(playerConnection, scope) }
    val homeVm: HomeViewModel = koinViewModel()
    val searchVm: SearchViewModel = koinViewModel()
    val libraryVm: LibraryViewModel = koinViewModel()
    val historyVm: HistoryViewModel = koinViewModel()
    val playerVm: PlayerViewModel = koinInject()
    val database: MusicDatabase = koinInject()
    val downloadManager: SongDownloadManager = koinInject()

    LaunchedEffect(playerConnection) { playerConnection.ensureConnected() }
    LaunchedEffect(libraryVm) { libraryVm.setActive(true); libraryVm.refresh(false) }
    LaunchedEffect(historyVm) { historyVm.loadHistory() }

    // Isolate positionMs from root recomposition: only metadata changes recompose the root!
    // Keep State<Long> holders without delegating `.value` here so snapshot reads stay in leaf/draw scopes.
    val playbackMeta by remember(playbackController) {
        playbackController.state.map { it.toMetaState() }.distinctUntilChanged()
    }.collectAsState(initial = PlaybackMetaState())
    val positionState = playerConnection.currentPosition.collectAsState()
    val durationState = playerConnection.duration.collectAsState()
    val progressProvider = remember(positionState, durationState) {
        createProgressProvider(positionState, durationState)
    }
    val volume by playbackController.playbackVolume.collectAsState(initial = 0.7f)

    val homeState by homeVm.shared.uiState.collectAsState()
    val searchState by searchVm.shared.uiState.collectAsState()
    val libraryState by libraryVm.uiState.collectAsState()
    val historyState by historyVm.uiState.collectAsState()
    val playerUiState by playerVm.uiState.collectAsState()
    val downloadRequests by downloadManager.requests.collectAsState()
    val cachedSongIds by remember(database) {
        database.dao().cachedAudioIds().map { it.toSet() }.distinctUntilChanged()
    }.collectAsState(initial = emptySet())

    val prefs = rememberDesignLabPreferences()
    val somaPlayerConfig = rememberSomaPlayerVisualConfigState()

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val backStack = remember { mutableStateListOf<DesignLabRoute>(DesignLabRoute.Root) }
    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }
    var activeSheet by remember { mutableStateOf(DesignLabSheet.None) }
    var toastMsg by remember { mutableStateOf<String?>(null) }

    val playerExpand = remember { Animatable(0f) }
    val flowyNoBounceSpring = remember { spring<Float>(dampingRatio = 1.0f, stiffness = 320f) }
    val tabNoBounceSpring = remember { spring<Float>(dampingRatio = 1.0f, stiffness = 420f) }

    fun showToast(msg: String) {
        toastMsg = msg
    }

    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(1800L)
            toastMsg = null
        }
    }

    fun pushRoute(route: DesignLabRoute) {
        if (backStack.lastOrNull() != route) backStack.add(route)
    }

    fun openPlayer() {
        scope.launch { playerExpand.animateTo(1f, flowyNoBounceSpring) }
    }

    fun closePlayer() {
        scope.launch { playerExpand.animateTo(0f, flowyNoBounceSpring) }
    }

    fun onDragPlayer(fraction: Float) {
        scope.launch { playerExpand.snapTo(fraction.coerceIn(0f, 1f)) }
    }

    fun onDragPlayerEnd(fraction: Float) {
        scope.launch { playerExpand.animateTo(if (fraction > 0.28f) 1f else 0f, flowyNoBounceSpring) }
    }

    fun selectRootTab(index: Int) {
        scope.launch { pagerState.animateScrollToPage(index.coerceIn(0, 2), animationSpec = tabNoBounceSpring) }
    }

    val latestCachedSongIds by rememberUpdatedState(cachedSongIds)
    val menuController = remember(scope) {
        ContextMenuDragController(scope) { actionId, song ->
            when (actionId) {
                "play_next" -> {
                    playbackController.playNext(listOf(song))
                    showToast("Playing next: ${song.title}")
                }
                "add_queue" -> {
                    playbackController.addToQueue(listOf(song))
                    showToast("Added to queue")
                }
                "start_radio" -> {
                    playbackController.startRadio(song)
                    showToast("Starting radio")
                }
                "toggle_like" -> {
                    scope.launch { SongLikeState.toggleLike(song) }
                }
                "go_artist" -> {
                    val artist = song.artists.firstOrNull()
                    if (artist?.id != null) {
                        closePlayer()
                        pushRoute(DesignLabRoute.Artist(artist.id!!, artist.name, null))
                    }
                }
                "toggle_download" -> {
                    val offline = song.isAvailableOffline(latestCachedSongIds)
                    scope.launch {
                        if (offline) {
                            downloadManager.removeDownload(song)
                            showToast("Removed download")
                        } else {
                            downloadManager.download(song)
                            showToast("Download started")
                        }
                    }
                }
            }
        }
    }

    val currentSong = playbackMeta.currentSong
    val topRoute = backStack.last()
    val isOverlayAbovePlayer = topRoute == DesignLabRoute.Lyrics || topRoute == DesignLabRoute.DesignStudio
    val isPlayerOnTop = playerExpand.value > 0.5f && !isOverlayAbovePlayer

    fun popRoute() {
        if (activeSheet != DesignLabSheet.None) {
            activeSheet = DesignLabSheet.None
            return
        }
        if (menuController.activeTarget != null) {
            menuController.dismiss()
            return
        }
        if (isPlayerOnTop) {
            closePlayer()
            return
        }
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
            if (backStack.last() == DesignLabRoute.Root) searchVm.shared.searchQuery("")
        }
    }

    // Dynamic album palette extraction
    var albumPrimary by remember { mutableStateOf(Color(0xFF6750A4)) }
    var albumSecondary by remember { mutableStateOf(Color(0xFF8C6BB1)) }
    val currentArtUrl = currentSong?.thumbnail
    LaunchedEffect(currentArtUrl) {
        if (currentArtUrl.isNullOrBlank()) {
            albumPrimary = Color(0xFF6750A4)
            albumSecondary = Color(0xFF8C6BB1)
        } else {
            val extracted = runCatching {
                PlayerColorExtractor.extractColors(
                    context = context,
                    imageLoader = context.imageLoader,
                    artworkUrl = currentArtUrl,
                    fallbackColor = Color(0xFF6750A4),
                )
            }.getOrNull()
            if (extracted != null) {
                albumPrimary = extracted.dominant
                albumSecondary = extracted.gradient.getOrNull(1) ?: extracted.gradient.firstOrNull() ?: extracted.dominant
            }
        }
    }

    // Incoming deep links & playback intents
    LaunchedEffect(incomingIntent) {
        val dest = incomingIntent?.toIncomingDestination() ?: return@LaunchedEffect
        when (dest) {
            IncomingDestination.Home -> { backStack.clear(); backStack.add(DesignLabRoute.Root); selectRootTab(0) }
            IncomingDestination.Library -> { backStack.clear(); backStack.add(DesignLabRoute.Root); selectRootTab(1) }
            IncomingDestination.Downloads -> pushRoute(DesignLabRoute.Downloads)
            IncomingDestination.Settings -> { backStack.clear(); backStack.add(DesignLabRoute.Root); selectRootTab(2) }
            IncomingDestination.Login -> pushRoute(DesignLabRoute.Login)
            IncomingDestination.BackupRestore -> pushRoute(DesignLabRoute.NativeSettings(SettingsPageId.BACKUP_RESTORE, "Backup & restore"))
            IncomingDestination.Updates -> pushRoute(DesignLabRoute.NativeSettings(SettingsPageId.UPDATES, "Updates"))
            IncomingDestination.Player -> openPlayer()
            is IncomingDestination.Search -> {
                dest.query?.takeIf { it.isNotBlank() }?.let { searchVm.shared.searchQuery(it); searchVm.shared.search(recordSearchHistory = true) }
                pushRoute(DesignLabRoute.Search)
            }
            is IncomingDestination.PlaySearch -> {
                searchVm.shared.searchQuery(dest.query)
                searchVm.shared.search(recordSearchHistory = true)
                pushRoute(DesignLabRoute.Search)
            }
            is IncomingDestination.Album -> pushRoute(DesignLabRoute.Album(dest.id, "Album", "", null))
            is IncomingDestination.Playlist -> pushRoute(DesignLabRoute.Playlist(dest.id, "Playlist", "", null))
            is IncomingDestination.Artist -> pushRoute(DesignLabRoute.Artist(dest.id, "Artist", null))
            is IncomingDestination.PlayVideo -> {
                val song = runCatching { incomingPlaybackSong?.await() }.getOrNull()
                if (song != null) {
                    playbackController.play(song, listOf(song))
                    openPlayer()
                }
            }
            else -> Unit
        }
        onConsumeIncomingIntent()
    }

    PredictiveBackHandler(
        enabled = backStack.size > 1 || menuController.activeTarget != null || activeSheet != DesignLabSheet.None || isPlayerOnTop,
    ) { flow ->
        val handlingPlayer = menuController.activeTarget == null && activeSheet == DesignLabSheet.None && isPlayerOnTop
        try {
            flow.collect { event ->
                if (handlingPlayer) {
                    playerExpand.snapTo((1f - event.progress * 0.92f).coerceIn(0f, 1f))
                } else {
                    predictiveBackProgress = event.progress
                }
            }
            if (handlingPlayer) {
                playerExpand.animateTo(0f, flowyNoBounceSpring)
            } else {
                predictiveBackProgress = 0f
                popRoute()
            }
        } catch (_: CancellationException) {
            if (handlingPlayer) playerExpand.animateTo(1f, flowyNoBounceSpring) else predictiveBackProgress = 0f
        }
    }

    val libraryAlbums = remember(libraryState.items) { libraryState.items.filterIsInstance<AlbumItem>() }
    val downloadedCount = remember(libraryState.items, cachedSongIds) {
        libraryState.items.filterIsInstance<SongItem>().count { it.isAvailableOffline(cachedSongIds) }
    }

    SyncotubeDesignLabTheme(
        language = prefs.activeLanguage,
        themeMode = prefs.themeMode,
        seedIndex = prefs.seedIndex,
        colorSource = prefs.colorSource,
        albumPrimary = albumPrimary,
        albumSecondary = albumSecondary,
    ) {
        val addToPlaylist = rememberSongsPlaylistAdder(database) { completion ->
            val suffix = if (completion.count == 1) "song" else "songs"
            toastMsg = "Added ${completion.count} $suffix to ${completion.playlistName}"
        }
        CompositionLocalProvider(
            LocalPlayerConnection provides playerConnection,
            LocalPlayerSession provides playerConnection,
            LocalPlaybackController provides playbackController,
            LocalDownloadedSongIds provides cachedSongIds,
            LocalMiniPlayerBottomInset provides 120.dp,
            LocalPlaylistAdder provides addToPlaylist,
        ) {
            val tokens = LocalLanguageTokens.current
            val homeScroll = rememberScrollState()
            val libraryScroll = rememberScrollState()
            val settingsScroll = rememberScrollState()
            val selectedRootTab = pagerState.currentPage
            val pagerProgress = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 2f)
            val isScrolled = if (selectedRootTab == 0) homeScroll.value > 70 else if (selectedRootTab == 1) libraryScroll.value > 70 else false

            val isDarkFullBleedStage = (isPlayerOnTop || topRoute == DesignLabRoute.Lyrics) &&
                prefs.activeLanguage == DesignLanguage.LITETUNE_RENDITION_I
            DesignLabSystemBarsEffect(darkContentScreen = tokens.isDark || isDarkFullBleedStage)

            val dockMode = when {
                !shouldShowBottomChrome(topRoute) -> NavDockMode.HIDDEN
                isOverlayAbovePlayer -> NavDockMode.SUB_PAGE
                playerExpand.value > 0.35f && !prefs.activeLanguage.usesFloatingMorphBarOnPlayer -> NavDockMode.HIDDEN
                playerExpand.value > 0.35f -> NavDockMode.PLAYER
                topRoute == DesignLabRoute.Root -> NavDockMode.ROOT_TABS
                topRoute == DesignLabRoute.Search -> NavDockMode.SEARCH
                else -> NavDockMode.SUB_PAGE
            }

            val centerTitle = when (topRoute) {
                DesignLabRoute.Lyrics -> "Lyrics"
                is DesignLabRoute.Album -> topRoute.title
                is DesignLabRoute.Artist -> topRoute.name
                is DesignLabRoute.Playlist -> topRoute.title
                DesignLabRoute.History -> "History"
                DesignLabRoute.Downloads -> "Downloads"
                DesignLabRoute.DesignStudio -> "Theme Studio"
                is DesignLabRoute.NativeSettings -> topRoute.title
                else -> currentSong?.title.orEmpty()
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize().background(tokens.background)) {
                val screenWidthDp = maxWidth
                val screenHeightDp = maxHeight
                val density = LocalDensity.current
                val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val navBarBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

                if (prefs.gradientMode == GradientMode.MOTION && prefs.activeLanguage != DesignLanguage.BOP_UI && playerExpand.value < 0.98f && topRoute != DesignLabRoute.Lyrics) {
                    MotionAlbumGradientBackground(albumPrimary, albumSecondary, tokens.background, fullBleed = false, isPlaying = playbackMeta.isPlaying)
                } else {
                    StaticAlbumGradientBackground(
                        color1 = albumPrimary,
                        color2 = albumSecondary,
                        baseColor = tokens.background,
                        fullBleed = false,
                        matteTintOnly = prefs.activeLanguage == DesignLanguage.SOMA_UI,
                        enabled = prefs.gradientMode != GradientMode.OFF && prefs.activeLanguage != DesignLanguage.BOP_UI,
                    )
                }
                DotGridCanvasBackground()

                // Layer 0: Root 3-Tab HorizontalPager
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    when (page) {
                        0 -> DesignLabHomeScreen(
                            homeState = homeState,
                            historyState = historyState,
                            currentSongId = currentSong?.id,
                            cachedSongIds = cachedSongIds,
                            scrollState = homeScroll,
                            menuController = menuController,
                            onToggleChip = { homeVm.shared.toggleChip(it) },
                            onPlaySong = { song, queue -> playbackController.play(song, queue); openPlayer() },
                            onOpenItem = { item ->
                                when (item) {
                                    is AlbumItem -> pushRoute(DesignLabRoute.Album(item.id, item.title, item.artists.joinToString(", ") { it.name }, item.thumbnail))
                                    is PlaylistItem -> pushRoute(DesignLabRoute.Playlist(item.id, item.title, item.author.orEmpty(), item.thumbnail))
                                    is ArtistItem -> pushRoute(DesignLabRoute.Artist(item.id, item.title, item.thumbnail))
                                    is SongItem -> { playbackController.play(item, listOf(item)); openPlayer() }
                                    else -> Unit
                                }
                            },
                            onOpenLiked = { pushRoute(DesignLabRoute.Playlist("LM", "Liked songs", "", null)) },
                            onOpenHistory = { pushRoute(DesignLabRoute.History) },
                            onOpenDownloads = { pushRoute(DesignLabRoute.Downloads) },
                            onOpenAccount = { activeSheet = DesignLabSheet.Account },
                            onRetry = { homeVm.shared.refresh {} },
                        )
                        1 -> DesignLabLibraryScreen(
                            libraryState = libraryState,
                            currentSongId = currentSong?.id,
                            cachedSongIds = cachedSongIds,
                            scrollState = libraryScroll,
                            menuController = menuController,
                            onPlaySong = { song, queue -> playbackController.play(song, queue); openPlayer() },
                            onOpenItem = { item ->
                                when (item) {
                                    is AlbumItem -> pushRoute(DesignLabRoute.Album(item.id, item.title, item.artists.joinToString(", ") { it.name }, item.thumbnail))
                                    is PlaylistItem -> pushRoute(DesignLabRoute.Playlist(item.id, item.title, item.author.orEmpty(), item.thumbnail))
                                    is ArtistItem -> pushRoute(DesignLabRoute.Artist(item.id, item.title, item.thumbnail))
                                    is SongItem -> { playbackController.play(item, listOf(item)); openPlayer() }
                                    else -> Unit
                                }
                            },
                            onOpenHistory = { pushRoute(DesignLabRoute.History) },
                            onOpenDownloads = { pushRoute(DesignLabRoute.Downloads) },
                            onOpenLiked = { pushRoute(DesignLabRoute.Playlist("LM", "Liked songs", "", null)) },
                        )
                        else -> DesignLabSettingsRootScreen(
                            activeLanguage = prefs.activeLanguage,
                            themeMode = prefs.themeMode,
                            scrollState = settingsScroll,
                            onOpenStudio = { pushRoute(DesignLabRoute.DesignStudio) },
                            onOpenLogin = { pushRoute(DesignLabRoute.Login) },
                            onOpenNativeSettings = { pageId, title -> pushRoute(DesignLabRoute.NativeSettings(pageId, title)) },
                        )
                    }
                }

                // Layer 1: Sub-page stack (except Lyrics & DesignStudio which render above Player)
                if (topRoute != DesignLabRoute.Root && !isOverlayAbovePlayer) {
                    Box(modifier = Modifier.fillMaxSize().background(tokens.background)) {
                        when (topRoute) {
                            DesignLabRoute.Search -> DesignLabSearchScreen(
                                searchState = searchState,
                                currentSongId = currentSong?.id,
                                cachedSongIds = cachedSongIds,
                                menuController = menuController,
                                onPickHistory = { searchVm.shared.searchFromHistory(it) },
                                onRemoveHistory = { searchVm.shared.removeSearchHistoryItem(it) },
                                onPlaySong = { song, queue -> playbackController.play(song, queue); openPlayer() },
                                onOpenItem = { item ->
                                    when (item) {
                                        is AlbumItem -> pushRoute(DesignLabRoute.Album(item.id, item.title, item.artists.joinToString(", ") { it.name }, item.thumbnail))
                                        is PlaylistItem -> pushRoute(DesignLabRoute.Playlist(item.id, item.title, item.author.orEmpty(), item.thumbnail))
                                        is ArtistItem -> pushRoute(DesignLabRoute.Artist(item.id, item.title, item.thumbnail))
                                        is SongItem -> { playbackController.play(item, listOf(item)); openPlayer() }
                                        else -> Unit
                                    }
                                },
                            )
                            DesignLabRoute.History -> DesignLabHistoryScreen(
                                historyState = historyState,
                                currentSongId = currentSong?.id,
                                cachedSongIds = cachedSongIds,
                                menuController = menuController,
                                onPlaySong = { song, queue -> playbackController.play(song, queue); openPlayer() },
                            )
                            DesignLabRoute.Downloads -> DesignLabDownloadsScreen(
                                libraryState = libraryState,
                                cachedSongIds = cachedSongIds,
                                downloadRequests = downloadRequests,
                                currentSongId = currentSong?.id,
                                menuController = menuController,
                                onPauseDownload = { downloadManager.pause(it) },
                                onResumeDownload = { downloadManager.resume(it) },
                                onCancelDownload = { scope.launch { downloadManager.removeDownload(it) } },
                                onRetryDownload = { downloadManager.retryFailed(it) },
                                onPlaySong = { song, queue -> playbackController.play(song, queue); openPlayer() },
                            )
                            is DesignLabRoute.Album -> AlbumScreen(
                                albumId = topRoute.id,
                                onBackClick = { popRoute() },
                                onArtistClick = { artistId -> pushRoute(DesignLabRoute.Artist(artistId, "Artist", null)) },
                                onAlbumClick = { albumId -> pushRoute(DesignLabRoute.Album(albumId, "Album", "", null)) },
                            )
                            is DesignLabRoute.Playlist -> PlaylistScreen(
                                playlistId = topRoute.id,
                                thumbnailHint = topRoute.artworkUrl,
                                onBackClick = { popRoute() },
                                onArtistClick = { artistId -> pushRoute(DesignLabRoute.Artist(artistId, "Artist", null)) },
                                onAlbumClick = { albumId -> pushRoute(DesignLabRoute.Album(albumId, "Album", "", null)) },
                            )
                            is DesignLabRoute.Artist -> ArtistScreenHost(
                                artistId = topRoute.id,
                                onNavigateToAlbum = { albumId, _, _ -> pushRoute(DesignLabRoute.Album(albumId, "Album", "", null)) },
                                onNavigateToPlaylist = { playlistId, thumb -> pushRoute(DesignLabRoute.Playlist(playlistId, "Playlist", "", thumb)) },
                                onNavigateToArtist = { artistId -> pushRoute(DesignLabRoute.Artist(artistId, "Artist", null)) },
                                onBackClick = { popRoute() },
                            )
                            is DesignLabRoute.NativeSettings -> {
                                if (topRoute.initialPage == SettingsPageId.DEVICE_CONNECT) {
                                    com.metrolist.android.ui.screens.settings.IntegrationsScreen(
                                        onNavigateBack = { popRoute() },
                                        initialPage = SettingsPageId.DEVICE_CONNECT,
                                    )
                                } else {
                                    SettingsScreen(
                                        onNavigateBack = { popRoute() },
                                        onNavigateToDownloads = { pushRoute(DesignLabRoute.Downloads) },
                                        onNavigateToArtist = { artistId -> pushRoute(DesignLabRoute.Artist(artistId, "Artist", null)) },
                                        initialPage = topRoute.initialPage,
                                    )
                                }
                            }
                            DesignLabRoute.Login -> LoginScreen(
                                onNavigateBack = { popRoute() },
                                onNavigateToTokenLogin = { showToast("Use Web login above") },
                            )
                            else -> Unit
                        }
                    }
                }

                // Layer 2: Unified Morphing Mini-Player <-> Full-Screen Player
                val showFloatingMiniAtRest = shouldShowBottomMiniPlayer(topRoute, prefs.activeLanguage) && currentSong != null
                val showUnifiedPlayer = showFloatingMiniAtRest || playerExpand.value > 0.005f

                if (showUnifiedPlayer) {
                    val expand = playerExpand.value.coerceIn(0f, 1f)
                    val isLiteTune = prefs.activeLanguage == DesignLanguage.LITETUNE_RENDITION_I
                    val miniW = (screenWidthDp.value - 32f).coerceAtLeast(240f)
                    val miniH = if (isLiteTune) 60f else 62f
                    val miniX = 16f
                    val miniY = (screenHeightDp.value - navBarBottomDp.value - 70f - miniH).coerceAtLeast(0f)

                    val curW = lerp(miniW, screenWidthDp.value, expand).dp
                    val curH = lerp(miniH, screenHeightDp.value, expand).dp
                    val curX = with(density) { lerp(miniX, 0f, expand).dp.toPx() }
                    val curY = with(density) { lerp(miniY, 0f, expand).dp.toPx() }
                    val startCorner = if (isLiteTune) 30f else tokens.cardRadius.value
                    val shape = RoundedCornerShape(lerp(startCorner, 0f, expand).dp)

                    val miniAlpha = (1f - expand * 3.2f).coerceIn(0f, 1f)
                    val fullAlpha = ((expand - 0.14f) / 0.56f).coerceIn(0f, 1f)
                    val restBg = if (isLiteTune) tokens.dockContainer else tokens.surface
                    val containerBg = lerp(restBg, tokens.background, (expand * 2.5f).coerceIn(0f, 1f))

                    Surface(
                        shape = shape,
                        color = containerBg,
                        shadowElevation = if (prefs.activeLanguage == DesignLanguage.BOP_UI) 0.dp else lerp(8f, 0f, expand).dp,
                        modifier = Modifier
                            .offset { IntOffset(curX.roundToInt(), curY.roundToInt()) }
                            .size(width = curW, height = curH)
                            .then(
                                if (expand < 0.25f && tokens.outline != Color.Transparent) {
                                    Modifier.border(if (prefs.activeLanguage == DesignLanguage.BOP_UI) 2.dp else 1.dp, tokens.outline, shape)
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (fullAlpha > 0.01f) {
                                Box(modifier = Modifier.fillMaxSize().alpha(fullAlpha)) {
                                    DesignLabPlayerScreen(
                                        song = currentSong,
                                        libraryAlbums = libraryAlbums,
                                        somaPlayerConfig = somaPlayerConfig,
                                        artworkStyle = prefs.playerArtworkStyle,
                                        progressStyle = prefs.progressStyle,
                                        gradientMode = prefs.gradientMode,
                                        isPlaying = playbackMeta.isPlaying,
                                        isLiked = currentSong?.let { SongLikeState.isLiked(it.id) } == true,
                                        shuffleOn = playbackMeta.isShuffled,
                                        repeatMode = playbackMeta.repeatMode,
                                        durationMs = playbackMeta.durationMs,
                                        progressProvider = progressProvider,
                                        accentPrimary = albumPrimary,
                                        accentSecondary = albumSecondary,
                                        onCollapse = { closePlayer() },
                                        onDragPlayerExpand = { onDragPlayer(it) },
                                        onDragPlayerEnd = { onDragPlayerEnd(it) },
                                        onTogglePlay = { playbackController.togglePlayPause() },
                                        onPrev = { playbackController.skipToPrevious() },
                                        onNext = { playbackController.skipToNext() },
                                        onSeek = { frac -> playbackController.seekTo((playbackMeta.durationMs * frac).toLong()) },
                                        onToggleLike = { currentSong?.let { s -> scope.launch { SongLikeState.toggleLike(s) } } },
                                        onToggleShuffle = { playerConnection.toggleShuffle() },
                                        onCycleRepeat = { playerConnection.cycleRepeatMode() },
                                        onOpenLyrics = { pushRoute(DesignLabRoute.Lyrics) },
                                        onOpenCastSheet = { activeSheet = DesignLabSheet.Cast },
                                        onOpenQueueSheet = { activeSheet = DesignLabSheet.Queue },
                                        onOpenTimerSheet = { activeSheet = DesignLabSheet.SleepTimer },
                                        onOpenDesignSwitcher = { pushRoute(DesignLabRoute.DesignStudio) },
                                        onOpenAlbum = {
                                            val alb = currentSong?.album
                                            val albId = alb?.id?.takeIf { it.isNotBlank() }
                                            if (alb != null && albId != null) {
                                                closePlayer()
                                                pushRoute(DesignLabRoute.Album(albId, alb.name, "", currentSong.thumbnail))
                                            }
                                        },
                                    )
                                }
                            }
                            if (miniAlpha > 0.01f && showFloatingMiniAtRest && currentSong != null) {
                                UnifiedMiniPlayerContent(
                                    song = currentSong,
                                    isPlaying = playbackMeta.isPlaying,
                                    progressProvider = progressProvider,
                                    accentOverride = if (prefs.colorSource != ColorSource.ANDROID_DYNAMIC) albumPrimary else null,
                                    onOpenPlayer = { openPlayer() },
                                    onDragPlayerExpand = { onDragPlayer(it) },
                                    onDragPlayerEnd = { onDragPlayerEnd(it) },
                                    onTogglePlay = { playbackController.togglePlayPause() },
                                    onNextTrack = { playbackController.skipToNext() },
                                    modifier = Modifier.fillMaxSize().alpha(miniAlpha),
                                )
                            }
                        }
                    }
                }

                // Layer 2.5: Overlays above Player (Lyrics & Theme Studio)
                if (isOverlayAbovePlayer) {
                    Box(modifier = Modifier.fillMaxSize().background(tokens.background)) {
                        when (topRoute) {
                            DesignLabRoute.Lyrics -> DesignLabLyricsScreen(
                                song = currentSong,
                                syncedLyrics = playerUiState.lyrics,
                                isLoading = playerUiState.isLyricsLoading,
                                lyricsText = playerUiState.rawLyrics,
                                positionMsFlow = playerConnection.currentPosition,
                                isPlaying = playbackMeta.isPlaying,
                                backgroundStyle = prefs.lyricsBackgroundStyle,
                                textStyle = prefs.lyricsTextStyle,
                                accentPrimary = albumPrimary,
                                accentSecondary = albumSecondary,
                                onSeek = { playbackController.seekTo(it) },
                                onBack = { popRoute() },
                            )
                            DesignLabRoute.DesignStudio -> DesignLanguageStudioScreen(
                                prefs = prefs,
                                somaPlayerConfig = somaPlayerConfig,
                                currentSong = currentSong,
                                libraryAlbums = libraryAlbums,
                                accentPrimary = albumPrimary,
                                accentSecondary = albumSecondary,
                            )
                            else -> Unit
                        }
                    }
                }

                // Top Status Bar Feather
                val topFeatherColor = if (isDarkFullBleedStage) Color(0xFF14101C) else tokens.background
                if (prefs.featherTopBarEnabled) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(statusBarTopDp + 16.dp)
                            .background(Brush.verticalGradient(0f to topFeatherColor, 0.55f to topFeatherColor.copy(alpha = 0.80f), 1f to Color.Transparent)),
                    )
                }

                // Layer 3: Top Header (suppressed on native detail/settings/login/lyrics)
                if (playerExpand.value < 0.25f && shouldShowFloatingTopHeader(topRoute)) {
                    val headerTitle = when (topRoute) {
                        DesignLabRoute.Root -> listOf("Listen Now", "Library", "Settings")[selectedRootTab]
                        DesignLabRoute.Search -> "Search"
                        DesignLabRoute.History -> "History"
                        DesignLabRoute.Downloads -> "Downloads"
                        DesignLabRoute.DesignStudio -> "Theme Studio"
                        else -> ""
                    }
                    FloatingPillTopHeader(
                        title = headerTitle,
                        subtitle = prefs.activeLanguage.displayName,
                        onOpenLanguageSwitcher = { pushRoute(DesignLabRoute.DesignStudio) },
                        clockFlipEnabled = prefs.clockFlipEnabled,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }

                // Layer 4: Adaptive Bottom Chrome
                AdaptiveBottomChrome(
                    dockMode = dockMode,
                    selectedRootTab = selectedRootTab,
                    pagerProgress = pagerProgress,
                    centerTitle = centerTitle,
                    searchQuery = searchState.query,
                    onSearchQueryChange = {
                        searchVm.shared.searchQuery(it)
                        if (it.isNotBlank()) searchVm.shared.search(recordSearchHistory = false)
                    },
                    onSearchSubmit = {
                        if (searchState.query.isNotBlank()) searchVm.shared.search(recordSearchHistory = true)
                    },
                    isScrolled = isScrolled,
                    predictiveBackProgress = predictiveBackProgress,
                    currentSong = currentSong,
                    currentSongLiked = currentSong?.let { SongLikeState.isLiked(it.id) } == true,
                    currentSongOffline = currentSong?.isAvailableOffline(cachedSongIds) == true,
                    isPlaying = playbackMeta.isPlaying,
                    progressProvider = progressProvider,
                    durationMs = playbackMeta.durationMs,
                    volume = volume,
                    longPressBarMode = prefs.longPressBarMode,
                    menuController = menuController,
                    onVolumeChange = { playerConnection.setVolume(it) },
                    onSeek = { frac -> playbackController.seekTo((playbackMeta.durationMs * frac).toLong()) },
                    onSelectRootTab = { selectRootTab(it) },
                    onOpenSearch = { pushRoute(DesignLabRoute.Search) },
                    onOpenPlayer = { openPlayer() },
                    onDragPlayerExpand = { onDragPlayer(it) },
                    onDragPlayerEnd = { onDragPlayerEnd(it) },
                    onOpenLyrics = { pushRoute(DesignLabRoute.Lyrics) },
                    onOpenQueue = { activeSheet = DesignLabSheet.Queue },
                    onOpenCast = { activeSheet = DesignLabSheet.Cast },
                    onTogglePlay = { playbackController.togglePlayPause() },
                    onPrevTrack = { playbackController.skipToPrevious() },
                    onNextTrack = { playbackController.skipToNext() },
                    onBack = { popRoute() },
                    onOpenDesignStudio = { pushRoute(DesignLabRoute.DesignStudio) },
                    onShowToast = { showToast(it) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )

                // Layer 5: Context Menu Overlay
                LayeredContextMenuOverlay(
                    controller = menuController,
                    onAction = { actionId, song ->
                        when (actionId) {
                            "play_next" -> { playbackController.playNext(listOf(song)); showToast("Playing next") }
                            "add_queue" -> { playbackController.addToQueue(listOf(song)); showToast("Added to queue") }
                            "start_radio" -> { playbackController.startRadio(song); showToast("Starting radio") }
                            "toggle_like" -> scope.launch { SongLikeState.toggleLike(song) }
                            "go_artist" -> song.artists.firstOrNull()?.id?.let { id ->
                                closePlayer()
                                pushRoute(DesignLabRoute.Artist(id, song.artists.first().name, null))
                            }
                            "toggle_download" -> {
                                val offline = song.isAvailableOffline(cachedSongIds)
                                scope.launch {
                                    if (offline) downloadManager.removeDownload(song) else downloadManager.download(song)
                                }
                            }
                        }
                    },
                )

                // Layer 6: Modal Sheets
                when (activeSheet) {
                    DesignLabSheet.Queue -> DesignLabQueueSheet(
                        queue = playbackMeta.queue,
                        currentIndex = playbackMeta.currentQueueIndex,
                        currentSongId = currentSong?.id,
                        onSelectIndex = { playerConnection.skipToQueueItem(it) },
                        onRemoveIndex = { playerConnection.removeQueueItems(setOf(it)) },
                        onDismiss = { activeSheet = DesignLabSheet.None },
                    )
                    DesignLabSheet.Cast -> PlayerDeviceConnectSheet(
                        onDismissRequest = { activeSheet = DesignLabSheet.None },
                        onNavigateToIntegrations = {
                            activeSheet = DesignLabSheet.None
                            pushRoute(DesignLabRoute.NativeSettings(SettingsPageId.DEVICE_CONNECT, "Connected devices"))
                        },
                    )
                    DesignLabSheet.SleepTimer -> DesignLabSleepTimerSheet(
                        sleepTimerState = playbackMeta.sleepTimerState,
                        onStartTimer = { mins -> playerConnection.startSleepTimer(durationMs = mins * 60 * 1000L, fadeOut = false, finishCurrentSong = false) },
                        onEndOfTrack = { playerConnection.startSleepTimer(durationMs = 0L, fadeOut = false, finishCurrentSong = true) },
                        onCancelTimer = { playerConnection.cancelSleepTimer() },
                        onDismiss = { activeSheet = DesignLabSheet.None },
                    )
                    DesignLabSheet.Account -> DesignLabAccountSheet(
                        accountName = Settings.shared.accountName,
                        accountEmail = Settings.shared.accountEmail,
                        accountThumbnail = Settings.shared.accountThumbnail,
                        downloadedCount = downloadedCount,
                        onOpenLogin = { pushRoute(DesignLabRoute.Login) },
                        onOpenHistory = { pushRoute(DesignLabRoute.History) },
                        onOpenDownloads = { pushRoute(DesignLabRoute.Downloads) },
                        onOpenSettings = { selectRootTab(2) },
                        onDismiss = { activeSheet = DesignLabSheet.None },
                    )
                    DesignLabSheet.None -> Unit
                }

                // Toast Pill
                val toastBottomClearance = if (currentSong != null && playerExpand.value < 0.25f) 144.dp else 80.dp
                AnimatedVisibility(
                    visible = toastMsg != null,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = navBarBottomDp + toastBottomClearance),
                ) {
                    Surface(shape = CircleShape, color = tokens.onBackground, shadowElevation = 6.dp) {
                        Text(
                            text = toastMsg.orEmpty(),
                            color = tokens.background,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedMiniPlayerContent(
    song: SongItem,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    accentOverride: Color?,
    onOpenPlayer: () -> Unit,
    onDragPlayerExpand: (Float) -> Unit,
    onDragPlayerEnd: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = LocalDesignLanguage.current
    val tokens = LocalLanguageTokens.current
    val isLiteTune = language == DesignLanguage.LITETUNE_RENDITION_I
    val currentOnDrag by rememberUpdatedState(onDragPlayerExpand)
    val currentOnEnd by rememberUpdatedState(onDragPlayerEnd)

    val swipeUpMod = Modifier.pointerInput(Unit) {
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

    val titleColor = if (isLiteTune) tokens.dockOnContainer else tokens.onSurface
    val subColor = if (isLiteTune) tokens.dockOnContainer.copy(alpha = 0.72f) else tokens.onSurfaceVariant
    val playerAccent = accentOverride ?: tokens.primary

    Box(modifier = modifier.then(swipeUpMod).langPress(onClick = onOpenPlayer)) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ArtworkTile(
                imageUrl = song.thumbnail,
                label = song.title,
                modifier = Modifier.size(42.dp),
                radius = if (isLiteTune) 21.dp else 10.dp,
                fallbackColor = playerAccent,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(song.title, style = MaterialTheme.typography.titleMedium, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artists.joinToString(", ") { it.name }.ifBlank { "Track" }, style = MaterialTheme.typography.bodySmall, color = subColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                modifier = Modifier
                    .size(if (isLiteTune) 40.dp else 38.dp)
                    .clip(if (isLiteTune) CircleShape else RoundedCornerShape(10.dp))
                    .background(playerAccent)
                    .langPress(onClick = onTogglePlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = tokens.onPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).langPress(onClick = onNextTrack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MetrolistIcons.Rounded.SkipNext, contentDescription = "Next", tint = titleColor, modifier = Modifier.size(20.dp))
            }
        }
        if (!isLiteTune) {
            val trk = tokens.surfaceHigh
            Canvas(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.5.dp)) {
                drawRect(color = trk, size = size)
                drawRect(color = playerAccent, size = Size(size.width * progressProvider().coerceIn(0f, 1f), size.height))
            }
        }
    }
}
