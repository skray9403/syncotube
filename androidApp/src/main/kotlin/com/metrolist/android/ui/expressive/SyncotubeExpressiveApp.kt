@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.ui.expressive

import android.content.Intent
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import com.metrolist.android.LocalMiniPlayerBottomInset
import com.metrolist.android.LocalPlaylistAdder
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
import com.metrolist.android.ui.screens.settings.IntegrationsScreen
import com.metrolist.android.ui.theme.PlayerColorExtractor
import com.metrolist.android.ui.toIncomingDestination
import com.metrolist.android.viewmodels.HistoryViewModel
import com.metrolist.android.viewmodels.HomeViewModel
import com.metrolist.android.viewmodels.LibraryViewModel
import com.metrolist.android.viewmodels.SearchViewModel
import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.isAvailableOffline
import com.metrolist.shared.playback.LocalPlayerSession
import com.metrolist.shared.playback.SleepTimerState
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.components.LocalDownloadedSongIds
import com.metrolist.shared.ui.mobile.rememberSongsPlaylistAdder
import com.metrolist.shared.ui.playback.LocalPlaybackController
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

private sealed interface ExpressiveRoute {
    data object Root : ExpressiveRoute
    data object Search : ExpressiveRoute
    data object Settings : ExpressiveRoute
    data object Lyrics : ExpressiveRoute
    data class Album(val id: String, val title: String, val artworkUrl: String?) : ExpressiveRoute
    data class Playlist(val id: String, val title: String, val artworkUrl: String?) : ExpressiveRoute
    data class Artist(val id: String, val name: String) : ExpressiveRoute
    data class NativeSettings(val initialPage: SettingsPageId? = null, val title: String = "Settings") : ExpressiveRoute
    data object Login : ExpressiveRoute
}

private enum class ExpressiveSheet { None, Queue, Cast, SleepTimer }

private data class ExpressivePlaybackMeta(
    val currentSong: SongItem? = null,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val queue: List<SongItem> = emptyList(),
    val currentQueueIndex: Int = -1,
    val isShuffled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val sleepTimerState: SleepTimerState = SleepTimerState(),
)

private fun PlaybackUiState.toExpressiveMeta(): ExpressivePlaybackMeta = ExpressivePlaybackMeta(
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
private fun rememberScrollShrinkState(listState: LazyListState): Boolean {
    var shrunk by remember(listState) { mutableStateOf(false) }
    var prevIndex by remember(listState) { mutableIntStateOf(0) }
    var prevOffset by remember(listState) { mutableIntStateOf(0) }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (idx, off) ->
                if (idx == 0 && off < 24) {
                    shrunk = false
                } else {
                    val scrollingDown = idx > prevIndex || (idx == prevIndex && off > prevOffset + 10)
                    val scrollingUp = idx < prevIndex || (idx == prevIndex && off < prevOffset - 10)
                    if (scrollingDown) shrunk = true
                    else if (scrollingUp) shrunk = false
                }
                prevIndex = idx
                prevOffset = off
            }
    }
    return shrunk
}

@Composable
fun SyncotubeExpressiveApp(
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

    val playbackMeta by remember(playbackController) {
        playbackController.state.map { it.toExpressiveMeta() }.distinctUntilChanged()
    }.collectAsState(initial = ExpressivePlaybackMeta())
    val positionState = playerConnection.currentPosition.collectAsState()
    val durationState = playerConnection.duration.collectAsState()
    val progressProvider = remember(positionState, durationState) {
        {
            val dur = durationState.value.coerceAtLeast(1L)
            (positionState.value.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
        }
    }

    val homeState by homeVm.shared.uiState.collectAsState()
    val searchState by searchVm.shared.uiState.collectAsState()
    val libraryState by libraryVm.uiState.collectAsState()
    val historyState by historyVm.uiState.collectAsState()
    val playerUiState by playerVm.uiState.collectAsState()
    val downloadRequests by downloadManager.requests.collectAsState()
    val cachedSongIds by remember(database) {
        database.dao().cachedAudioIds().map { it.toSet() }.distinctUntilChanged()
    }.collectAsState(initial = emptySet())

    val systemDark = isSystemInDarkTheme()
    var darkTheme by remember { mutableStateOf(systemDark) }
    var useDynamicAlbumColor by remember { mutableStateOf(true) }
    var albumSeedColor by remember { mutableStateOf<Color?>(null) }

    val currentSong = playbackMeta.currentSong
    val currentArtUrl = currentSong?.thumbnail
    LaunchedEffect(currentArtUrl, useDynamicAlbumColor) {
        if (!useDynamicAlbumColor || currentArtUrl.isNullOrBlank()) {
            albumSeedColor = null
        } else {
            val extracted = runCatching {
                PlayerColorExtractor.extractColors(
                    context = context,
                    imageLoader = context.imageLoader,
                    artworkUrl = currentArtUrl,
                    fallbackColor = Color(0xFF9C4221),
                )
            }.getOrNull()
            albumSeedColor = extracted?.dominant
        }
    }

    var activeTab by remember { mutableStateOf(ExpressiveRootTab.HOME) }
    var isNavExpanded by remember { mutableStateOf(false) }
    val backStack = remember { mutableStateListOf<ExpressiveRoute>(ExpressiveRoute.Root) }
    var activeSheet by remember { mutableStateOf(ExpressiveSheet.None) }
    var actionSheetSong by remember { mutableStateOf<SongItem?>(null) }
    var toastMsg by remember { mutableStateOf<String?>(null) }
    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }

    val playerExpand = remember { Animatable(0f) }
    val playerSpring = remember { spring<Float>(dampingRatio = 0.92f, stiffness = 360f) }

    fun showToast(msg: String) {
        toastMsg = msg
    }

    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(1800L)
            toastMsg = null
        }
    }

    fun pushRoute(route: ExpressiveRoute) {
        isNavExpanded = false
        if (backStack.lastOrNull() != route) backStack.add(route)
    }

    fun openPlayer() {
        isNavExpanded = false
        scope.launch { playerExpand.animateTo(1f, playerSpring) }
    }

    fun closePlayer() {
        scope.launch { playerExpand.animateTo(0f, playerSpring) }
    }

    val topRoute = backStack.last()
    val isLyricsAbovePlayer = topRoute == ExpressiveRoute.Lyrics
    val isPlayerOnTop = playerExpand.value > 0.5f && !isLyricsAbovePlayer

    fun popRoute() {
        if (actionSheetSong != null) { actionSheetSong = null; return }
        if (activeSheet != ExpressiveSheet.None) { activeSheet = ExpressiveSheet.None; return }
        if (isNavExpanded) { isNavExpanded = false; return }
        if (isPlayerOnTop) { closePlayer(); return }
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
            if (backStack.last() == ExpressiveRoute.Root) searchVm.shared.searchQuery("")
        }
    }

    LaunchedEffect(incomingIntent) {
        val dest = incomingIntent?.toIncomingDestination() ?: return@LaunchedEffect
        when (dest) {
            IncomingDestination.Home -> { backStack.clear(); backStack.add(ExpressiveRoute.Root); activeTab = ExpressiveRootTab.HOME }
            IncomingDestination.Library -> { backStack.clear(); backStack.add(ExpressiveRoute.Root); activeTab = ExpressiveRootTab.LIBRARY }
            IncomingDestination.Downloads -> { backStack.clear(); backStack.add(ExpressiveRoute.Root); activeTab = ExpressiveRootTab.OFFLINE }
            IncomingDestination.Settings -> pushRoute(ExpressiveRoute.Settings)
            IncomingDestination.Login -> pushRoute(ExpressiveRoute.Login)
            IncomingDestination.BackupRestore -> pushRoute(ExpressiveRoute.NativeSettings(SettingsPageId.BACKUP_RESTORE, "Backup & Restore"))
            IncomingDestination.Updates -> pushRoute(ExpressiveRoute.NativeSettings(SettingsPageId.UPDATES, "Updates"))
            IncomingDestination.Player -> openPlayer()
            is IncomingDestination.Search -> {
                dest.query?.takeIf { it.isNotBlank() }?.let { searchVm.shared.searchQuery(it); searchVm.shared.search(recordSearchHistory = true) }
                pushRoute(ExpressiveRoute.Search)
            }
            is IncomingDestination.PlaySearch -> {
                searchVm.shared.searchQuery(dest.query)
                searchVm.shared.search(recordSearchHistory = true)
                pushRoute(ExpressiveRoute.Search)
            }
            is IncomingDestination.Album -> pushRoute(ExpressiveRoute.Album(dest.id, "Album", null))
            is IncomingDestination.Playlist -> pushRoute(ExpressiveRoute.Playlist(dest.id, "Playlist", null))
            is IncomingDestination.Artist -> pushRoute(ExpressiveRoute.Artist(dest.id, "Artist"))
            is IncomingDestination.PlayVideo -> {
                val song = runCatching { incomingPlaybackSong?.await() }.getOrNull()
                if (song != null) { playbackController.play(song, listOf(song)); openPlayer() }
            }
            else -> Unit
        }
        onConsumeIncomingIntent()
    }

    PredictiveBackHandler(
        enabled = backStack.size > 1 || isNavExpanded || activeSheet != ExpressiveSheet.None || actionSheetSong != null || isPlayerOnTop,
    ) { flow ->
        val handlingPlayer = actionSheetSong == null && activeSheet == ExpressiveSheet.None && !isNavExpanded && isPlayerOnTop
        try {
            flow.collect { event ->
                if (handlingPlayer) playerExpand.snapTo((1f - event.progress * 0.92f).coerceIn(0f, 1f))
                else predictiveBackProgress = event.progress
            }
            if (handlingPlayer) playerExpand.animateTo(0f, playerSpring)
            else { predictiveBackProgress = 0f; popRoute() }
        } catch (_: CancellationException) {
            if (handlingPlayer) playerExpand.animateTo(1f, playerSpring) else predictiveBackProgress = 0f
        }
    }

    val latestCachedSongIds by rememberUpdatedState(cachedSongIds)

    SyncotubeExpressiveTheme(
        darkTheme = darkTheme,
        dynamicAlbumColor = useDynamicAlbumColor,
        albumSeedColor = albumSeedColor,
    ) {
        ExpressiveSystemBarsEffect(darkContent = darkTheme)

        val addToPlaylist = rememberSongsPlaylistAdder(database) { completion ->
            val suffix = if (completion.count == 1) "song" else "songs"
            showToast("Added ${completion.count} $suffix to ${completion.playlistName}")
        }

        CompositionLocalProvider(
            LocalPlayerConnection provides playerConnection,
            LocalPlayerSession provides playerConnection,
            LocalPlaybackController provides playbackController,
            LocalDownloadedSongIds provides cachedSongIds,
            LocalMiniPlayerBottomInset provides 120.dp,
            LocalPlaylistAdder provides addToPlaylist,
        ) {
            val homeListState = rememberLazyListState()
            val libraryListState = rememberLazyListState()
            val offlineListState = rememberLazyListState()
            val historyListState = rememberLazyListState()

            val activeListState = when (activeTab) {
                ExpressiveRootTab.HOME -> homeListState
                ExpressiveRootTab.LIBRARY -> libraryListState
                ExpressiveRootTab.OFFLINE -> offlineListState
                ExpressiveRootTab.HISTORY -> historyListState
            }
            val isScrolledShrink = rememberScrollShrinkState(activeListState)

            val showTopChrome = topRoute == ExpressiveRoute.Root || topRoute == ExpressiveRoute.Search || topRoute == ExpressiveRoute.Settings
            val bottomMode = when {
                topRoute is ExpressiveRoute.NativeSettings || topRoute == ExpressiveRoute.Login -> ExpressiveBottomMode.HIDDEN
                isLyricsAbovePlayer -> ExpressiveBottomMode.SUB_PAGE
                playerExpand.value > 0.45f -> ExpressiveBottomMode.PLAYER
                topRoute == ExpressiveRoute.Root -> ExpressiveBottomMode.ROOT_DEFAULT
                topRoute == ExpressiveRoute.Search -> ExpressiveBottomMode.SEARCH
                else -> ExpressiveBottomMode.SUB_PAGE
            }
            val subPageTitle = when (topRoute) {
                ExpressiveRoute.Settings -> "Settings"
                ExpressiveRoute.Lyrics -> "Lyrics"
                is ExpressiveRoute.Album -> topRoute.title
                is ExpressiveRoute.Playlist -> topRoute.title
                is ExpressiveRoute.Artist -> topRoute.name
                is ExpressiveRoute.NativeSettings -> topRoute.title
                else -> "Syncotube"
            }

            Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                Box(
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        val s = 1f - predictiveBackProgress * 0.04f
                        scaleX = s
                        scaleY = s
                    },
                ) {
                    when (topRoute) {
                        ExpressiveRoute.Root -> when (activeTab) {
                            ExpressiveRootTab.HOME -> ExpressiveHomeScreen(
                                homeState = homeState,
                                currentSongId = currentSong?.id,
                                cachedSongIds = cachedSongIds,
                                listState = homeListState,
                                onToggleChip = { homeVm.shared.toggleChip(it) },
                                onRefresh = { homeVm.shared.refresh {} },
                                onPlaySong = { song, queue -> playbackController.play(song, queue) },
                                onOpenAlbum = { alb -> pushRoute(ExpressiveRoute.Album(alb.id, alb.title, alb.thumbnail)) },
                                onOpenPlaylist = { pl -> pushRoute(ExpressiveRoute.Playlist(pl.id, pl.title, pl.thumbnail)) },
                                onOpenArtist = { art -> pushRoute(ExpressiveRoute.Artist(art.id, art.title)) },
                                onTrackMore = { actionSheetSong = it },
                            )
                            ExpressiveRootTab.LIBRARY -> ExpressiveLibraryScreen(
                                libraryState = libraryState,
                                currentSongId = currentSong?.id,
                                cachedSongIds = cachedSongIds,
                                listState = libraryListState,
                                onRefresh = { libraryVm.refresh(true) },
                                onOpenDownloads = { activeTab = ExpressiveRootTab.OFFLINE },
                                onOpenHistory = { activeTab = ExpressiveRootTab.HISTORY },
                                onPlaySong = { song, queue -> playbackController.play(song, queue) },
                                onOpenAlbum = { alb -> pushRoute(ExpressiveRoute.Album(alb.id, alb.title, alb.thumbnail)) },
                                onOpenPlaylist = { pl -> pushRoute(ExpressiveRoute.Playlist(pl.id, pl.title, pl.thumbnail)) },
                                onOpenArtist = { art -> pushRoute(ExpressiveRoute.Artist(art.id, art.title)) },
                                onTrackMore = { actionSheetSong = it },
                            )
                            ExpressiveRootTab.OFFLINE -> ExpressiveDownloadsScreen(
                                libraryState = libraryState,
                                cachedSongIds = cachedSongIds,
                                downloadRequests = downloadRequests,
                                currentSongId = currentSong?.id,
                                listState = offlineListState,
                                onPauseDownload = { downloadManager.pause(it) },
                                onResumeDownload = { downloadManager.resume(it) },
                                onCancelDownload = { scope.launch { downloadManager.removeDownload(it) } },
                                onRetryDownload = { downloadManager.retryFailed(it) },
                                onPlaySong = { song, queue -> playbackController.play(song, queue) },
                                onTrackMore = { actionSheetSong = it },
                            )
                            ExpressiveRootTab.HISTORY -> ExpressiveHistoryScreen(
                                historyState = historyState,
                                currentSongId = currentSong?.id,
                                cachedSongIds = cachedSongIds,
                                listState = historyListState,
                                onPlaySong = { song, queue -> playbackController.play(song, queue) },
                                onTrackMore = { actionSheetSong = it },
                            )
                        }
                        ExpressiveRoute.Search -> ExpressiveSearchScreen(
                            searchState = searchState,
                            currentSongId = currentSong?.id,
                            cachedSongIds = cachedSongIds,
                            onSearchFromHistory = { searchVm.shared.searchFromHistory(it) },
                            onRemoveHistory = { searchVm.shared.removeSearchHistoryItem(it) },
                            onPlaySong = { song, queue -> playbackController.play(song, queue) },
                            onOpenAlbum = { alb -> pushRoute(ExpressiveRoute.Album(alb.id, alb.title, alb.thumbnail)) },
                            onOpenPlaylist = { pl -> pushRoute(ExpressiveRoute.Playlist(pl.id, pl.title, pl.thumbnail)) },
                            onOpenArtist = { art -> pushRoute(ExpressiveRoute.Artist(art.id, art.title)) },
                            onTrackMore = { actionSheetSong = it },
                        )
                        ExpressiveRoute.Settings -> ExpressiveSettingsScreen(
                            isDark = darkTheme,
                            useDynamicAlbumColor = useDynamicAlbumColor,
                            onToggleDark = { darkTheme = it },
                            onToggleDynamicAlbumColor = { useDynamicAlbumColor = it },
                            onOpenNativeSettings = { pageId, title -> pushRoute(ExpressiveRoute.NativeSettings(pageId, title)) },
                            onOpenLogin = { pushRoute(ExpressiveRoute.Login) },
                        )
                        ExpressiveRoute.Lyrics -> ExpressiveLyricsScreen(
                            song = currentSong,
                            playerUiState = playerUiState,
                            positionMs = positionState.value,
                            onSeekToMs = { playbackController.seekTo(it) },
                        )
                        is ExpressiveRoute.Album -> AlbumScreen(
                            albumId = topRoute.id,
                            onBackClick = { popRoute() },
                            onArtistClick = { artistId -> pushRoute(ExpressiveRoute.Artist(artistId, "Artist")) },
                            onAlbumClick = { albumId -> pushRoute(ExpressiveRoute.Album(albumId, "Album", null)) },
                        )
                        is ExpressiveRoute.Playlist -> PlaylistScreen(
                            playlistId = topRoute.id,
                            thumbnailHint = topRoute.artworkUrl,
                            onBackClick = { popRoute() },
                            onArtistClick = { artistId -> pushRoute(ExpressiveRoute.Artist(artistId, "Artist")) },
                            onAlbumClick = { albumId -> pushRoute(ExpressiveRoute.Album(albumId, "Album", null)) },
                        )
                        is ExpressiveRoute.Artist -> ArtistScreenHost(
                            artistId = topRoute.id,
                            onNavigateToAlbum = { albumId, _, _ -> pushRoute(ExpressiveRoute.Album(albumId, "Album", null)) },
                            onNavigateToPlaylist = { playlistId, thumb -> pushRoute(ExpressiveRoute.Playlist(playlistId, "Playlist", thumb)) },
                            onNavigateToArtist = { artistId -> pushRoute(ExpressiveRoute.Artist(artistId, "Artist")) },
                            onBackClick = { popRoute() },
                        )
                        is ExpressiveRoute.NativeSettings -> {
                            if (topRoute.initialPage == SettingsPageId.DEVICE_CONNECT) {
                                IntegrationsScreen(onNavigateBack = { popRoute() }, initialPage = SettingsPageId.DEVICE_CONNECT)
                            } else {
                                SettingsScreen(
                                    onNavigateBack = { popRoute() },
                                    onNavigateToDownloads = { backStack.clear(); backStack.add(ExpressiveRoute.Root); activeTab = ExpressiveRootTab.OFFLINE },
                                    onNavigateToArtist = { artistId -> pushRoute(ExpressiveRoute.Artist(artistId, "Artist")) },
                                    initialPage = topRoute.initialPage,
                                )
                            }
                        }
                        ExpressiveRoute.Login -> LoginScreen(
                            onNavigateBack = { popRoute() },
                            onNavigateToTokenLogin = { showToast("Use web login above") },
                        )
                    }
                }

                if (showTopChrome && playerExpand.value < 0.25f) {
                    ExpressiveFloatingTopChrome(
                        accountInitial = "S",
                        onBrandClick = { backStack.clear(); backStack.add(ExpressiveRoute.Root); activeTab = ExpressiveRootTab.HOME; isNavExpanded = false },
                        onOpenDownloads = { backStack.clear(); backStack.add(ExpressiveRoute.Root); activeTab = ExpressiveRootTab.OFFLINE; isNavExpanded = false },
                        onOpenHistory = { backStack.clear(); backStack.add(ExpressiveRoute.Root); activeTab = ExpressiveRootTab.HISTORY; isNavExpanded = false },
                        onOpenSettings = { pushRoute(ExpressiveRoute.Settings) },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                }

                AnimatedVisibility(
                    visible = playerExpand.value > 0.02f && !isLyricsAbovePlayer,
                    enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it } + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                    exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it } + fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                ) {
                    ExpressiveNowPlayingScreen(
                        song = currentSong,
                        isPlaying = playbackMeta.isPlaying,
                        isLiked = currentSong?.let { SongLikeState.isLiked(it.id) } == true,
                        isShuffled = playbackMeta.isShuffled,
                        repeatMode = playbackMeta.repeatMode,
                        sleepTimerState = playbackMeta.sleepTimerState,
                        durationMs = playbackMeta.durationMs,
                        positionProvider = { positionState.value },
                        progressProvider = progressProvider,
                        onCollapse = { closePlayer() },
                        onTogglePlayPause = { playbackController.togglePlayPause() },
                        onPrev = { playbackController.skipToPrevious() },
                        onNext = { playbackController.skipToNext() },
                        onSeek = { frac -> playbackController.seekTo((playbackMeta.durationMs * frac).toLong()) },
                        onToggleLike = { currentSong?.let { s -> scope.launch { SongLikeState.toggleLike(s) } } },
                        onToggleShuffle = { playerConnection.toggleShuffle() },
                        onCycleRepeat = { playerConnection.cycleRepeatMode() },
                        onOpenAlbum = {
                            val alb = currentSong?.album
                            val albId = alb?.id?.takeIf { it.isNotBlank() }
                            if (alb != null && albId != null) { closePlayer(); pushRoute(ExpressiveRoute.Album(albId, alb.name, currentSong.thumbnail)) }
                        },
                        onOpenMore = { currentSong?.let { actionSheetSong = it } },
                    )
                }

                ExpressiveBottomChrome(
                    mode = bottomMode,
                    activeTab = activeTab,
                    isNavExpanded = isNavExpanded,
                    isScrolledShrink = isScrolledShrink,
                    currentSong = currentSong,
                    isPlaying = playbackMeta.isPlaying,
                    progressProvider = progressProvider,
                    searchQuery = searchState.query,
                    subPageTitle = subPageTitle,
                    onSelectTab = { activeTab = it },
                    onToggleNavExpanded = { isNavExpanded = !isNavExpanded },
                    onCollapseNav = { isNavExpanded = false },
                    onOpenSearch = { pushRoute(ExpressiveRoute.Search) },
                    onSearchQueryChange = { searchVm.shared.searchQuery(it) },
                    onSearchSubmit = { searchVm.shared.search(recordSearchHistory = true) },
                    onBack = { popRoute() },
                    onOpenPlayer = { openPlayer() },
                    onTogglePlayPause = { playbackController.togglePlayPause() },
                    onNextTrack = { playbackController.skipToNext() },
                    onPrevTrack = { playbackController.skipToPrevious() },
                    onOpenLyrics = { pushRoute(ExpressiveRoute.Lyrics) },
                    onOpenQueue = { activeSheet = ExpressiveSheet.Queue },
                    onOpenCast = { activeSheet = ExpressiveSheet.Cast },
                    onOpenSleepTimer = { activeSheet = ExpressiveSheet.SleepTimer },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )

                AnimatedVisibility(
                    visible = toastMsg != null,
                    enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                    exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
                    modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp),
                ) {
                    toastMsg?.let { msg ->
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.inverseSurface, shadowElevation = 4.dp) {
                            Text(msg, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.inverseOnSurface, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                        }
                    }
                }

                when (activeSheet) {
                    ExpressiveSheet.Queue -> ExpressiveQueueSheet(
                        queue = playbackMeta.queue,
                        currentIndex = playbackMeta.currentQueueIndex,
                        onDismiss = { activeSheet = ExpressiveSheet.None },
                        onSelectIndex = { playerConnection.skipToQueueItem(it) },
                        onRemoveIndex = { playerConnection.removeQueueItems(setOf(it)) },
                    )
                    ExpressiveSheet.SleepTimer -> ExpressiveSleepTimerSheet(
                        sleepTimerState = playbackMeta.sleepTimerState,
                        onStartTimer = { ms, finishSong ->
                            playerConnection.startSleepTimer(ms, fadeOut = true, finishCurrentSong = finishSong)
                            showToast(if (finishSong) "Stopping after current track" else "Sleep timer started")
                        },
                        onCancelTimer = { playerConnection.cancelSleepTimer(); showToast("Sleep timer cancelled") },
                        onDismiss = { activeSheet = ExpressiveSheet.None },
                    )
                    ExpressiveSheet.Cast -> PlayerDeviceConnectSheet(
                        onDismissRequest = { activeSheet = ExpressiveSheet.None },
                        onNavigateToIntegrations = {
                            activeSheet = ExpressiveSheet.None
                            closePlayer()
                            pushRoute(ExpressiveRoute.NativeSettings(SettingsPageId.DEVICE_CONNECT, "Integrations"))
                        },
                    )
                    ExpressiveSheet.None -> Unit
                }

                actionSheetSong?.let { song ->
                    ExpressiveTrackActionSheet(
                        song = song,
                        isOffline = song.isAvailableOffline(latestCachedSongIds),
                        isLiked = SongLikeState.isLiked(song.id),
                        onPlayNext = { playbackController.playNext(listOf(song)); showToast("Playing next: ${song.title}") },
                        onAddToQueue = { playbackController.addToQueue(listOf(song)); showToast("Added to queue") },
                        onStartRadio = { playbackController.startRadio(song); showToast("Starting radio") },
                        onToggleLike = { scope.launch { SongLikeState.toggleLike(song) } },
                        onToggleDownload = {
                            val offline = song.isAvailableOffline(latestCachedSongIds)
                            scope.launch {
                                if (offline) { downloadManager.removeDownload(song); showToast("Removed download") }
                                else { downloadManager.download(song); showToast("Download started") }
                            }
                        },
                        onGoToArtist = {
                            val artist = song.artists.firstOrNull()
                            if (artist?.id != null) { closePlayer(); pushRoute(ExpressiveRoute.Artist(artist.id!!, artist.name)) }
                        },
                        onDismiss = { actionSheetSong = null },
                    )
                }
            }
        }
    }
}
