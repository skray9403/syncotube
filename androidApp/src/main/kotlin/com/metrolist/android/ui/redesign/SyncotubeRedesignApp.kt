package com.metrolist.android.ui.redesign

import android.content.Intent
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.imageLoader
import com.metrolist.android.LocalMiniPlayerBottomInset
import com.metrolist.android.playback.AndroidPlaybackController
import com.metrolist.android.playback.LocalPlayerConnection
import com.metrolist.android.playback.PlayerConnection
import com.metrolist.android.playback.SongDownloadManager
import com.metrolist.android.ui.IncomingDestination
import com.metrolist.android.ui.screens.AlbumScreen
import com.metrolist.android.ui.screens.ArtistScreenHost
import com.metrolist.android.ui.screens.PlayerDeviceConnectSheet
import com.metrolist.android.ui.screens.PlaylistScreen
import com.metrolist.android.ui.toIncomingDestination
import com.metrolist.android.ui.screens.LoginScreen
import com.metrolist.android.ui.screens.SettingsScreen
import com.metrolist.android.ui.theme.PlayerColorExtractor
import com.metrolist.android.viewmodels.HistoryViewModel
import com.metrolist.android.viewmodels.HomeViewModel
import com.metrolist.android.viewmodels.LibraryViewModel
import com.metrolist.android.viewmodels.SearchViewModel
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.isAvailableOffline
import com.metrolist.shared.settings.ThemeMode
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.settings.SettingsPageId
import com.metrolist.shared.viewmodels.PlayerViewModel
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import kotlin.math.pow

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

    val playbackState by playbackController.state.collectAsState()
    val homeState by homeVm.shared.uiState.collectAsState()
    val searchState by searchVm.shared.uiState.collectAsState()
    val libraryState by libraryVm.uiState.collectAsState()
    val historyState by historyVm.uiState.collectAsState()
    val playerUiState by playerVm.uiState.collectAsState()
    val downloadRequests by downloadManager.requests.collectAsState()
    val cachedSongIds by remember(database) {
        database.dao().cachedAudioIds().map { it.toSet() }.distinctUntilChanged()
    }.collectAsState(initial = emptySet())

    var backStack by remember { mutableStateOf<List<RedesignRoute>>(listOf(RedesignRoute.Home)) }
    var rootTab by remember { mutableStateOf<RedesignRoute>(RedesignRoute.Home) }
    var scrolledDown by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(RedesignSheet.None) }
    var contextMenu by remember { mutableStateOf<RedesignContextMenuRequest?>(null) }
    var toastMsg by remember { mutableStateOf<String?>(null) }
    var settingsQuery by remember { mutableStateOf("") }
    var settingsSearchActive by remember { mutableStateOf(false) }

    var backProgress by remember { mutableFloatStateOf(0f) }
    var backEdgeDir by remember { mutableIntStateOf(1) }
    var isLiveDragging by remember { mutableStateOf(false) }
    var lastCommitWasPredictive by remember { mutableStateOf(false) }
    var lastNavWasPop by remember { mutableStateOf(false) }

    // Smooth, glitch-free Mini-Player <-> Full-Player expansion progress (0f = collapsed, 1f = expanded)
    val playerExpand = remember { Animatable(0f) }
    val currentRoute = backStack.last()
    val previousRoute = if (backStack.size > 1) backStack[backStack.size - 2] else null

    LaunchedEffect(currentRoute) {
        if (currentRoute == RedesignRoute.Player && !lastCommitWasPredictive) {
            playerExpand.snapTo(0.18f)
            playerExpand.animateTo(1f, RedesignMotion.playerExpandSpring())
        } else {
            playerExpand.snapTo(1f)
        }
        lastCommitWasPredictive = false
    }

    // Dynamic artwork-derived Player & Lyrics ambient palette
    var playerAmbient by remember { mutableStateOf(Color(0xFF16131C)) }
    val currentArtUrl = playbackState.currentSong?.thumbnail
    LaunchedEffect(currentArtUrl) {
        if (currentArtUrl.isNullOrBlank()) {
            playerAmbient = Color(0xFF16131C)
        } else {
            val extracted = runCatching {
                PlayerColorExtractor.extractColors(
                    context = context,
                    imageLoader = context.imageLoader,
                    artworkUrl = currentArtUrl,
                    fallbackColor = Color(0xFF16131C),
                )
            }.getOrNull()
            playerAmbient = clampPlayerAmbientColor(extracted?.dominant)
        }
    }

    fun showToast(msg: String) {
        toastMsg = msg
        scope.launch {
            delay(1800L)
            if (toastMsg == msg) toastMsg = null
        }
    }

    fun push(route: RedesignRoute) {
        if (backStack.lastOrNull() == route) return
        lastNavWasPop = false
        scrolledDown = false
        if (route == RedesignRoute.Home || route == RedesignRoute.Library) {
            rootTab = route
            backStack = listOf(route)
        } else {
            backStack = backStack + route
        }
    }

    fun pop() {
        if (backStack.size > 1) {
            lastNavWasPop = true
            scrolledDown = false
            backStack = backStack.dropLast(1)
        }
    }

    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = when (Settings.shared.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.PURE_BLACK -> true
        ThemeMode.AUTO -> systemDark
    }
    val pureBlack = Settings.shared.themeMode == ThemeMode.PURE_BLACK
    val dynamicColor = Settings.shared.dynamicTheme

    val isDarkContentRoute = currentRoute == RedesignRoute.Player || currentRoute == RedesignRoute.Lyrics || isDarkTheme

    fun openSongContextMenu(song: SongItem, anchor: Rect, forceDark: Boolean) {
        val liked = SongLikeState.isLiked(song.id)
        val offline = song.isAvailableOffline(cachedSongIds)
        contextMenu = RedesignContextMenuRequest(
            title = song.title,
            anchor = anchor,
            forceDarkSurface = forceDark,
            actions = listOf(
                RedesignMenuAction("Play next", MetrolistIcons.Filled.PlayArrow) {
                    playbackController.playNext(listOf(song))
                    showToast("Playing next: ${song.title}")
                },
                RedesignMenuAction("Add to queue", MetrolistIcons.AutoMirrored.Filled.QueueMusic) {
                    playbackController.addToQueue(listOf(song))
                    showToast("Added to queue")
                },
                RedesignMenuAction("Start radio", MetrolistIcons.Filled.Radio) {
                    playbackController.startRadio(song)
                    showToast("Radio started")
                },
                RedesignMenuAction(
                    label = if (liked) "Unlike" else "Like song",
                    icon = if (liked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Filled.FavoriteBorder,
                    dividerBefore = true,
                ) {
                    scope.launch {
                        SongLikeState.toggleLike(song)
                        showToast(if (liked) "Removed from Liked songs" else "Added to Liked songs")
                    }
                },
                RedesignMenuAction("Go to artist", MetrolistIcons.Filled.Person) {
                    val artist = song.artists.firstOrNull()
                    if (artist != null) {
                        push(RedesignRoute.Artist(artist.id.orEmpty(), artist.name, song.thumbnail))
                    } else {
                        showToast("Artist details unavailable")
                    }
                },
                RedesignMenuAction(
                    label = if (offline) "Remove download" else "Download",
                    icon = MetrolistIcons.Filled.Download,
                    dividerBefore = true,
                ) {
                    scope.launch {
                        if (offline) {
                            downloadManager.removeDownload(song)
                            showToast("Removed download")
                        } else {
                            downloadManager.download(song)
                            showToast("Download started")
                        }
                    }
                },
            ),
        )
    }

    // Route incoming deep links, shortcuts, widgets, and onboarding redirects (UX-02)
    LaunchedEffect(incomingIntent) {
        val dest = incomingIntent?.toIncomingDestination() ?: return@LaunchedEffect
        when (dest) {
            IncomingDestination.Home -> push(RedesignRoute.Home)
            IncomingDestination.Library -> push(RedesignRoute.Library)
            IncomingDestination.Downloads -> push(RedesignRoute.Downloads)
            IncomingDestination.Settings -> push(RedesignRoute.Settings)
            IncomingDestination.Login -> push(RedesignRoute.Login)
            IncomingDestination.BackupRestore -> push(RedesignRoute.NativeSettings(SettingsPageId.BACKUP_RESTORE, "Backup & restore"))
            IncomingDestination.Updates -> push(RedesignRoute.NativeSettings(SettingsPageId.UPDATES, "Updates"))
            IncomingDestination.Player -> push(RedesignRoute.Player)
            is IncomingDestination.Search -> {
                dest.query?.takeIf { it.isNotBlank() }?.let { searchVm.shared.searchQuery(it); searchVm.shared.search(recordSearchHistory = true) }
                push(RedesignRoute.Search)
            }
            is IncomingDestination.PlaySearch -> {
                searchVm.shared.searchQuery(dest.query)
                searchVm.shared.search(recordSearchHistory = true)
                push(RedesignRoute.Search)
            }
            is IncomingDestination.Album -> push(RedesignRoute.Album(dest.id, "Album", "", null))
            is IncomingDestination.Playlist -> push(RedesignRoute.Playlist(dest.id, "Playlist", "", null))
            is IncomingDestination.Artist -> push(RedesignRoute.Artist(dest.id, "Artist", null))
            is IncomingDestination.PlayVideo -> {
                val song = runCatching { incomingPlaybackSong?.await() }.getOrNull()
                if (song != null) {
                    playbackController.play(song, listOf(song))
                    push(RedesignRoute.Player)
                }
            }
            else -> Unit
        }
        onConsumeIncomingIntent()
    }

    // Native 1:1 Predictive Back (Continuous C1 opacity & dock crossfade — zero discontinuity!)
    PredictiveBackHandler(enabled = backStack.size > 1 || contextMenu != null || activeSheet != RedesignSheet.None) { progressFlow ->
        if (contextMenu != null) {
            contextMenu = null
            return@PredictiveBackHandler
        }
        if (activeSheet != RedesignSheet.None) {
            activeSheet = RedesignSheet.None
            return@PredictiveBackHandler
        }
        if (settingsSearchActive) {
            settingsQuery = ""
            settingsSearchActive = false
            return@PredictiveBackHandler
        }
        val isPlayerBack = currentRoute == RedesignRoute.Player
        try {
            isLiveDragging = true
            progressFlow.collect { event ->
                val prog = event.progress.coerceIn(0f, 1f)
                if (isPlayerBack) {
                    playerExpand.snapTo((1f - prog).coerceIn(0f, 1f))
                } else {
                    backProgress = prog
                    backEdgeDir = if (event.swipeEdge == BackEventCompat.EDGE_RIGHT) -1 else 1
                }
            }
            isLiveDragging = false
            lastCommitWasPredictive = true
            if (isPlayerBack) {
                playerExpand.animateTo(0f, RedesignMotion.playerExpandSpring())
                pop()
                playerExpand.snapTo(1f)
            } else {
                pop()
                backProgress = 0f
            }
        } catch (_: CancellationException) {
            isLiveDragging = false
            if (isPlayerBack) {
                playerExpand.animateTo(1f, RedesignMotion.playerExpandSpring())
            } else {
                backProgress = 0f
            }
        }
    }

    val downloadedCount = remember(libraryState.items, cachedSongIds) {
        libraryState.items.filterIsInstance<SongItem>().count { it.isAvailableOffline(cachedSongIds) }
    }

    CompositionLocalProvider(
        LocalPlayerConnection provides playerConnection,
        LocalMiniPlayerBottomInset provides 120.dp,
    ) {
        SyncotubeRedesignTheme(darkTheme = isDarkTheme, pureBlack = pureBlack, dynamicColor = dynamicColor) {
            RedesignSystemBarsEffect(darkContentScreen = isDarkContentRoute)

            @Composable
            fun RenderRoute(route: RedesignRoute) {
                when (route) {
                    RedesignRoute.Home -> RedesignHomeScreen(
                        homeState = homeState,
                        historyState = historyState,
                        currentSongId = playbackState.currentSong?.id,
                        cachedSongIds = cachedSongIds,
                        onScrollChanged = { scrolledDown = it },
                        onToggleChip = { homeVm.shared.toggleChip(it) },
                        onPlaySong = { song, queue -> playbackController.play(song, queue) },
                        onOpenItem = { item ->
                            when (item) {
                                is AlbumItem -> push(RedesignRoute.Album(item.id, item.title, item.artists.joinToString(", ") { it.name }, item.thumbnail))
                                is PlaylistItem -> push(RedesignRoute.Playlist(item.id, item.title, item.author.orEmpty(), item.thumbnail))
                                is ArtistItem -> push(RedesignRoute.Artist(item.id, item.title, item.thumbnail))
                                is SongItem -> playbackController.play(item, listOf(item))
                                else -> Unit
                            }
                        },
                        onSongMenu = { song, rect -> openSongContextMenu(song, rect, forceDark = false) },
                        onOpenLiked = { push(RedesignRoute.Playlist("LM", "Liked songs", "", null)) },
                        onOpenHistory = { push(RedesignRoute.History) },
                        onOpenDownloads = { push(RedesignRoute.Downloads) },
                        onOpenSettings = { push(RedesignRoute.Settings) },
                        onOpenAccount = { activeSheet = RedesignSheet.Account },
                        onRetry = { homeVm.shared.refresh {} },
                    )
                    RedesignRoute.Library -> RedesignLibraryScreen(
                        libraryState = libraryState,
                        currentSongId = playbackState.currentSong?.id,
                        cachedSongIds = cachedSongIds,
                        onScrollChanged = { scrolledDown = it },
                        onPlaySong = { song, queue -> playbackController.play(song, queue) },
                        onOpenItem = { item ->
                            when (item) {
                                is AlbumItem -> push(RedesignRoute.Album(item.id, item.title, item.artists.joinToString(", ") { it.name }, item.thumbnail))
                                is PlaylistItem -> push(RedesignRoute.Playlist(item.id, item.title, item.author.orEmpty(), item.thumbnail))
                                is ArtistItem -> push(RedesignRoute.Artist(item.id, item.title, item.thumbnail))
                                is SongItem -> playbackController.play(item, listOf(item))
                                else -> Unit
                            }
                        },
                        onSongMenu = { song, rect -> openSongContextMenu(song, rect, forceDark = false) },
                        onOpenHistory = { push(RedesignRoute.History) },
                        onOpenDownloads = { push(RedesignRoute.Downloads) },
                        onOpenSettings = { push(RedesignRoute.Settings) },
                        onOpenAccount = { activeSheet = RedesignSheet.Account },
                    )
                    RedesignRoute.Search -> RedesignSearchScreen(
                        searchState = searchState,
                        currentSongId = playbackState.currentSong?.id,
                        cachedSongIds = cachedSongIds,
                        onPickHistory = { searchVm.shared.searchFromHistory(it) },
                        onRemoveHistory = { searchVm.shared.removeSearchHistoryItem(it) },
                        onPlaySong = { song, queue -> playbackController.play(song, queue) },
                        onOpenItem = { item ->
                            when (item) {
                                is AlbumItem -> push(RedesignRoute.Album(item.id, item.title, item.artists.joinToString(", ") { it.name }, item.thumbnail))
                                is PlaylistItem -> push(RedesignRoute.Playlist(item.id, item.title, item.author.orEmpty(), item.thumbnail))
                                is ArtistItem -> push(RedesignRoute.Artist(item.id, item.title, item.thumbnail))
                                is SongItem -> playbackController.play(item, listOf(item))
                                else -> Unit
                            }
                        },
                        onSongMenu = { song, rect -> openSongContextMenu(song, rect, forceDark = false) },
                    )
                    RedesignRoute.History -> RedesignHistoryScreen(
                        historyState = historyState,
                        currentSongId = playbackState.currentSong?.id,
                        cachedSongIds = cachedSongIds,
                        onPlaySong = { song, queue -> playbackController.play(song, queue) },
                        onSongMenu = { song, rect -> openSongContextMenu(song, rect, forceDark = false) },
                    )
                    RedesignRoute.Downloads -> RedesignDownloadsScreen(
                        libraryState = libraryState,
                        cachedSongIds = cachedSongIds,
                        downloadRequests = downloadRequests,
                        currentSongId = playbackState.currentSong?.id,
                        onPauseDownload = { downloadManager.pause(it) },
                        onResumeDownload = { downloadManager.resume(it) },
                        onCancelDownload = { downloadManager.cancel(it) },
                        onRetryDownload = { downloadManager.retryFailed(it) },
                        onPlaySong = { song, queue -> playbackController.play(song, queue) },
                        onSongMenu = { song, rect -> openSongContextMenu(song, rect, forceDark = false) },
                    )
                    is RedesignRoute.Album -> AlbumScreen(
                        albumId = route.id,
                        onBackClick = ::pop,
                        onArtistClick = { artistId -> push(RedesignRoute.Artist(artistId, "Artist", null)) },
                        onAlbumClick = { albumId -> push(RedesignRoute.Album(albumId, "Album", "", null)) },
                    )
                    is RedesignRoute.Playlist -> PlaylistScreen(
                        playlistId = route.id,
                        thumbnailHint = route.artworkUrl,
                        onBackClick = ::pop,
                        onArtistClick = { artistId -> push(RedesignRoute.Artist(artistId, "Artist", null)) },
                        onAlbumClick = { albumId -> push(RedesignRoute.Album(albumId, "Album", "", null)) },
                    )
                    is RedesignRoute.Artist -> ArtistScreenHost(
                        artistId = route.id,
                        onNavigateToAlbum = { albumId, _, _ -> push(RedesignRoute.Album(albumId, "Album", "", null)) },
                        onNavigateToPlaylist = { playlistId, thumb -> push(RedesignRoute.Playlist(playlistId, "Playlist", "", thumb)) },
                        onNavigateToArtist = { artistId -> push(RedesignRoute.Artist(artistId, "Artist", null)) },
                        onBackClick = ::pop,
                    )
                    RedesignRoute.Player -> RedesignPlayerScreen(
                        playbackState = playbackState,
                        isLiked = playbackState.currentSong?.let { SongLikeState.isLiked(it.id) } == true,
                        ambientColor = playerAmbient,
                        onCollapse = ::pop,
                        onToggleLike = {
                            playbackState.currentSong?.let { song ->
                                scope.launch { SongLikeState.toggleLike(song) }
                            }
                        },
                        onTogglePlay = { playbackController.togglePlayPause() },
                        onSkipPrev = { playbackController.skipToPrevious() },
                        onSkipNext = { playbackController.skipToNext() },
                        onSeek = { playbackController.seekTo(it) },
                        onOpenLyrics = { push(RedesignRoute.Lyrics) },
                        onOpenQueue = { activeSheet = RedesignSheet.Queue },
                        onCastClick = { activeSheet = RedesignSheet.Cast },
                        onMoreClick = { rect ->
                            playbackState.currentSong?.let { song ->
                                openSongContextMenu(song, rect, forceDark = true)
                            }
                        },
                        onToggleShuffle = { playerConnection.toggleShuffle() },
                        onCycleRepeat = { playerConnection.cycleRepeatMode() },
                        onOpenAlbum = {
                            val alb = playbackState.currentSong?.album
                            val albumId = alb?.id?.takeIf { it.isNotBlank() }
                            if (alb != null && albumId != null) {
                                push(RedesignRoute.Album(albumId, alb.name, "", playbackState.currentSong?.thumbnail))
                            }
                        },
                    )
                    RedesignRoute.Lyrics -> RedesignLyricsScreen(
                        playbackState = playbackState,
                        isLiked = playbackState.currentSong?.let { SongLikeState.isLiked(it.id) } == true,
                        syncedLyrics = playerUiState.lyrics,
                        isLoading = playerUiState.isLyricsLoading,
                        lyricsText = playerUiState.rawLyrics,
                        ambientColor = playerAmbient,
                        onToggleLike = {
                            playbackState.currentSong?.let { song ->
                                scope.launch { SongLikeState.toggleLike(song) }
                            }
                        },
                        onMoreClick = { rect ->
                            playbackState.currentSong?.let { song ->
                                openSongContextMenu(song, rect, forceDark = true)
                            }
                        },
                        onSeek = { playbackController.seekTo(it) },
                        onBack = ::pop,
                    )
                    RedesignRoute.Settings -> RedesignSettingsRootScreen(
                        searchQuery = settingsQuery,
                        onOpenLogin = { push(RedesignRoute.Login) },
                        onOpenNativeSettings = { pageId, title -> push(RedesignRoute.NativeSettings(pageId, title)) },
                    )
                    is RedesignRoute.NativeSettings -> SettingsScreen(
                        onNavigateBack = ::pop,
                        onNavigateToDownloads = { push(RedesignRoute.Downloads) },
                        onNavigateToArtist = { artistId -> push(RedesignRoute.Artist(artistId, "Artist", null)) },
                        initialPage = route.initialPage,
                    )
                    RedesignRoute.Login -> LoginScreen(
                        onNavigateBack = ::pop,
                        onNavigateToTokenLogin = { showToast("Use Web login above") },
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                val p = backProgress.coerceIn(0f, 1f)
                val eased = 1f - (1f - p).pow(1.45f)

                // Live Underlay during 1:1 Predictive Back OR smooth Mini-Player -> Player expand
                if (previousRoute != null && (p > 0.002f || (currentRoute == RedesignRoute.Player && playerExpand.value < 0.995f))) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (p > 0.002f) {
                                    translationX = -backEdgeDir * (1f - eased) * 16.dp.toPx()
                                    val sc = 0.94f + eased * 0.06f
                                    scaleX = sc
                                    scaleY = sc
                                    alpha = 0.72f + eased * 0.28f
                                } else {
                                    val sc = 1f - playerExpand.value * 0.04f
                                    scaleX = sc
                                    scaleY = sc
                                    alpha = 1f - playerExpand.value * 0.35f
                                }
                            },
                    ) {
                        RenderRoute(previousRoute)
                    }
                }

                // Foreground Screen with smooth, glitch-free transitions
                val expand = playerExpand.value
                val isExpandingPlayer = currentRoute == RedesignRoute.Player && expand < 0.995f && p <= 0.002f
                val fgCorner = when {
                    p > 0.002f -> (eased * 30f).coerceAtMost(28f).dp
                    isExpandingPlayer -> ((1f - expand) * 28f).dp
                    else -> 0.dp
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (p > 0.002f) {
                                translationX = backEdgeDir * eased * 26.dp.toPx()
                                val sc = 1f - eased * 0.11f
                                scaleX = sc
                                scaleY = sc
                                // Continuous C1 opacity (zero jump at 62%)
                                alpha = (1f - p.pow(1.8f) * 0.92f).coerceIn(0.08f, 1f)
                            } else if (isExpandingPlayer) {
                                translationY = (1f - expand) * size.height * 0.18f
                                val sc = 0.94f + expand * 0.06f
                                scaleX = sc
                                scaleY = sc
                                alpha = (0.35f + expand * 0.65f).coerceIn(0f, 1f)
                            }
                            shape = RoundedCornerShape(fgCorner)
                            clip = fgCorner > 0.dp
                        },
                ) {
                    AnimatedContent(
                        targetState = currentRoute,
                        transitionSpec = {
                            val isRootSwitch = (initialState == RedesignRoute.Home && targetState == RedesignRoute.Library) ||
                                (initialState == RedesignRoute.Library && targetState == RedesignRoute.Home)
                            val isLyricsAmbient = (initialState == RedesignRoute.Player && targetState == RedesignRoute.Lyrics) ||
                                (initialState == RedesignRoute.Lyrics && targetState == RedesignRoute.Player)
                            val dir = if (lastNavWasPop) -1 else 1
                            when {
                                isLiveDragging || lastCommitWasPredictive -> {
                                    fadeIn(RedesignMotion.effectsTween(1)) togetherWith fadeOut(RedesignMotion.effectsTween(1))
                                }
                                isLyricsAmbient -> {
                                    // Symmetric Player <-> Lyrics shared ambient crossfade
                                    fadeIn(RedesignMotion.effectsTween(200)) togetherWith fadeOut(RedesignMotion.effectsTween(160))
                                }
                                targetState == RedesignRoute.Player -> {
                                    fadeIn(RedesignMotion.effectsTween(1)) togetherWith fadeOut(RedesignMotion.effectsTween(1))
                                }
                                isRootSwitch -> {
                                    fadeIn(RedesignMotion.effectsTween(150)) togetherWith fadeOut(RedesignMotion.effectsTween(120))
                                }
                                targetState == RedesignRoute.Search -> {
                                    (fadeIn(RedesignMotion.effectsTween(170)) + scaleIn(initialScale = 0.985f, animationSpec = RedesignMotion.spatialSpring())) togetherWith
                                        fadeOut(RedesignMotion.effectsTween(120))
                                }
                                else -> {
                                    // Directional M3 Shared Axis X (±30dp glide, 260ms)
                                    (slideInHorizontally(RedesignMotion.effectsTween(260)) { dir * (it * 0.08f).toInt() } +
                                        fadeIn(RedesignMotion.effectsTween(180))) togetherWith
                                        (slideOutHorizontally(RedesignMotion.effectsTween(220)) { -dir * (it * 0.06f).toInt() } +
                                            fadeOut(RedesignMotion.effectsTween(100)))
                                }
                            }
                        },
                        label = "routeTransition",
                    ) { target ->
                        RenderRoute(target)
                    }
                }

                // Persistent Unified Morphing Dock + Mini-Player Shell
                val effectivePlayerProgress = when (currentRoute) {
                    RedesignRoute.Player -> playerExpand.value.coerceIn(0f, 1f)
                    RedesignRoute.Lyrics -> 1f
                    else -> 0f
                }
                RedesignMorphingDock(
                    currentRoute = currentRoute,
                    rootTab = rootTab,
                    searchQuery = searchState.query,
                    settingsQuery = settingsQuery,
                    settingsSearchActive = settingsSearchActive,
                    playerExpandProgress = effectivePlayerProgress,
                    onSelectRoot = { push(it) },
                    onOpenSearch = { push(RedesignRoute.Search) },
                    onSearchChange = { searchVm.shared.searchQuery(it) },
                    onSearchSubmit = { searchVm.shared.search(recordSearchHistory = true) },
                    onToggleSettingsSearch = { settingsSearchActive = it },
                    onSettingsQueryChange = { settingsQuery = it },
                    onBack = {
                        if (settingsSearchActive) {
                            settingsQuery = ""
                            settingsSearchActive = false
                        } else {
                            pop()
                        }
                    },
                    hasActiveTrack = playbackState.currentSong != null,
                    miniPlayer = {
                        FloatingMiniPlayer(
                            playbackState = playbackState,
                            onOpenPlayer = { push(RedesignRoute.Player) },
                            onTogglePlay = { playbackController.togglePlayPause() },
                            onSkipNext = { playbackController.skipToNext() },
                        )
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )

                // Theme-Matched Context Menu
                RedesignContextMenuOverlay(
                    request = contextMenu,
                    onDismiss = { contextMenu = null },
                )

                // Queue & Account Sheets
                if (activeSheet == RedesignSheet.Queue) {
                    RedesignQueueSheet(
                        queue = playbackState.queue,
                        currentIndex = playbackState.currentQueueIndex,
                        currentSongId = playbackState.currentSong?.id,
                        onSelectIndex = { idx -> playerConnection.skipToQueueItem(idx) },
                        onRemoveIndex = { idx ->
                            playerConnection.removeQueueItems(setOf(idx))
                            showToast("Removed from queue")
                        },
                        onDismiss = { activeSheet = RedesignSheet.None },
                    )
                } else if (activeSheet == RedesignSheet.Cast) {
                    PlayerDeviceConnectSheet(
                        onDismissRequest = { activeSheet = RedesignSheet.None },
                        onNavigateToIntegrations = {
                            activeSheet = RedesignSheet.None
                            push(RedesignRoute.NativeSettings(SettingsPageId.DEVICE_CONNECT, "Connected devices"))
                        },
                    )
                } else if (activeSheet == RedesignSheet.Account) {
                    RedesignAccountSheet(
                        accountName = Settings.shared.accountName,
                        accountEmail = Settings.shared.accountEmail,
                        accountThumbnail = Settings.shared.accountThumbnail,
                        downloadedCount = downloadedCount,
                        onOpenLogin = { push(RedesignRoute.Login) },
                        onOpenHistory = { push(RedesignRoute.History) },
                        onOpenDownloads = { push(RedesignRoute.Downloads) },
                        onOpenSettings = { push(RedesignRoute.Settings) },
                        onDismiss = { activeSheet = RedesignSheet.None },
                    )
                }

                // Floating Toast Pill
                AnimatedVisibility(
                    visible = toastMsg != null,
                    enter = fadeIn(RedesignMotion.effectsTween(140)) + slideInVertically { -it / 2 },
                    exit = fadeOut(RedesignMotion.effectsTween(120)) + slideOutVertically { -it / 2 },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 140.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = LocalSyncotubeChrome.current.toastSurface,
                        shadowElevation = 6.dp,
                    ) {
                        Text(
                            text = toastMsg.orEmpty(),
                            color = LocalSyncotubeChrome.current.toastOnSurface,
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
