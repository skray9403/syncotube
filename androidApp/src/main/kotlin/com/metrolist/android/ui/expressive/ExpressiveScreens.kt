@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.android.ui.expressive

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.metrolist.android.playback.DownloadQueueState
import com.metrolist.android.playback.DownloadRequest
import com.metrolist.android.viewmodels.HistoryUiState
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.Chip
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.isAvailableOffline
import com.metrolist.shared.model.toSongItem
import com.metrolist.shared.playback.SleepTimerState
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.settings.SettingsPageId
import com.metrolist.shared.viewmodels.HomeViewModel
import com.metrolist.shared.viewmodels.LibraryViewModel
import com.metrolist.shared.viewmodels.PlayerViewModel
import com.metrolist.shared.viewmodels.SearchViewModel

@Composable
fun ExpressiveHomeScreen(
    homeState: HomeViewModel.HomeUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    listState: LazyListState,
    onToggleChip: (Chip) -> Unit,
    onRefresh: () -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenAlbum: (AlbumItem) -> Unit,
    onOpenPlaylist: (PlaylistItem) -> Unit,
    onOpenArtist: (ArtistItem) -> Unit,
    onTrackMore: (SongItem) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val sections = remember(homeState.sections, homeState.data) {
        homeState.sections.ifEmpty { homeState.data.orEmpty() }
    }
    val allSongs = remember(sections) {
        sections.flatMap { it.items }.filterIsInstance<SongItem>().distinctBy { it.id }
    }
    val speedDialSongs = remember(allSongs) { allSongs.take(6) }
    val quickPickSongs = remember(allSongs) { allSongs.drop(6).ifEmpty { allSongs }.take(8) }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 112.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize().background(colors.background),
    ) {
        if (homeState.chips.isNotEmpty()) {
            item(key = "home_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    homeState.chips.forEach { chip ->
                        ExpressiveMorphingChip(
                            label = chip.title,
                            selected = homeState.selectedChip == chip,
                            onClick = { onToggleChip(chip) },
                        )
                    }
                }
            }
        }

        if (homeState.isLoading && sections.isEmpty()) {
            item(key = "home_loading") { ExpressiveLoadingPlaceholder("Tuning your feed...") }
        } else if (!homeState.error.isNullOrBlank() && sections.isEmpty()) {
            item(key = "home_error") {
                ExpressiveEmptyStateCard(
                    title = "Couldn't load Home",
                    subtitle = homeState.error ?: "Check your connection and try again.",
                    actionLabel = "Retry",
                    onAction = onRefresh,
                )
            }
        } else if (sections.isEmpty()) {
            item(key = "home_empty") {
                ExpressiveEmptyStateCard(
                    title = "Nothing here yet",
                    subtitle = "Pull fresh recommendations or search for a track to start listening.",
                    actionLabel = "Refresh",
                    onAction = onRefresh,
                )
            }
        } else {
            if (speedDialSongs.isNotEmpty()) {
                item(key = "speed_dial_header") {
                    ExpressiveSectionHeader(title = "Speed dial", subtitle = "Jump back in")
                }
                item(key = "speed_dial_grid") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        speedDialSongs.chunked(3).forEach { rowSongs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                rowSongs.forEach { song ->
                                    SpeedDialTile(
                                        song = song,
                                        isActive = song.id == currentSongId,
                                        onClick = { onPlaySong(song, allSongs) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(3 - rowSongs.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }

            if (quickPickSongs.isNotEmpty()) {
                item(key = "quick_picks_header") {
                    ExpressiveSectionHeader(title = "Quick picks", subtitle = "Start radio from a track")
                }
                item(key = "quick_picks_group") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        quickPickSongs.forEachIndexed { idx, song ->
                            ExpressiveGroupedTrackRow(
                                song = song,
                                index = idx,
                                count = quickPickSongs.size,
                                isActive = song.id == currentSongId,
                                isOffline = song.isAvailableOffline(cachedSongIds),
                                onClick = { onPlaySong(song, quickPickSongs) },
                                onMoreClick = { onTrackMore(song) },
                            )
                        }
                    }
                }
            }

            sections.forEachIndexed { sIdx, section ->
                val shelfItems = section.items.filter { it !is SongItem }.ifEmpty { section.items }
                if (shelfItems.isNotEmpty()) {
                    item(key = "section_${sIdx}_${section.title}") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ExpressiveSectionHeader(title = section.title)
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(shelfItems, key = { "${sIdx}_${it.id}" }) { ytItem ->
                                    ExpressiveMediaShelfCard(
                                        item = ytItem,
                                        onClick = {
                                            when (ytItem) {
                                                is SongItem -> onPlaySong(ytItem, allSongs)
                                                is AlbumItem -> onOpenAlbum(ytItem)
                                                is PlaylistItem -> onOpenPlaylist(ytItem)
                                                is ArtistItem -> onOpenArtist(ytItem)
                                                else -> Unit
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressiveLibraryScreen(
    libraryState: LibraryViewModel.LibraryUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    listState: LazyListState,
    onRefresh: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenHistory: () -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenAlbum: (AlbumItem) -> Unit,
    onOpenPlaylist: (PlaylistItem) -> Unit,
    onOpenArtist: (ArtistItem) -> Unit,
    onTrackMore: (SongItem) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var activeFilter by remember { mutableStateOf("All") }
    val filters = listOf("All", "Songs", "Albums", "Playlists", "Artists")

    val songs = remember(libraryState.items) { libraryState.items.filterIsInstance<SongItem>() }
    val albums = remember(libraryState.items) { libraryState.items.filterIsInstance<AlbumItem>() }
    val playlists = remember(libraryState.items) { libraryState.items.filterIsInstance<PlaylistItem>() }
    val artists = remember(libraryState.items) { libraryState.items.filterIsInstance<ArtistItem>() }
    val offlineCount = remember(songs, cachedSongIds) { songs.count { it.isAvailableOffline(cachedSongIds) } }

    val filteredItems = remember(activeFilter, libraryState.items) {
        when (activeFilter) {
            "Songs" -> songs
            "Albums" -> albums
            "Playlists" -> playlists
            "Artists" -> artists
            else -> libraryState.items
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 112.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize().background(colors.background),
    ) {
        item(key = "lib_chips") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                filters.forEach { label ->
                    ExpressiveMorphingChip(
                        label = label,
                        selected = activeFilter == label,
                        onClick = { activeFilter = label },
                    )
                }
            }
        }

        item(key = "lib_smart_tiles") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LibrarySmartTile(
                        title = "Offline",
                        countText = "$offlineCount tracks",
                        icon = MetrolistIcons.Filled.Download,
                        containerColor = colors.tertiaryContainer,
                        contentColor = colors.onTertiaryContainer,
                        onClick = onOpenDownloads,
                        modifier = Modifier.weight(1f),
                    )
                    LibrarySmartTile(
                        title = "History",
                        countText = "Recent plays",
                        icon = MetrolistIcons.Filled.History,
                        containerColor = colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer,
                        onClick = onOpenHistory,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LibrarySmartTile(
                        title = "Albums",
                        countText = "${albums.size} saved",
                        icon = MetrolistIcons.Filled.LibraryMusic,
                        containerColor = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer,
                        onClick = { activeFilter = "Albums" },
                        modifier = Modifier.weight(1f),
                    )
                    LibrarySmartTile(
                        title = "Playlists",
                        countText = "${playlists.size} lists",
                        icon = MetrolistIcons.AutoMirrored.Filled.QueueMusic,
                        containerColor = colors.surfaceContainerHigh,
                        contentColor = colors.onSurface,
                        onClick = { activeFilter = "Playlists" },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        if (libraryState.isLoading && libraryState.items.isEmpty()) {
            item(key = "lib_loading") { ExpressiveLoadingPlaceholder("Loading your library...") }
        } else if (filteredItems.isEmpty()) {
            item(key = "lib_empty") {
                ExpressiveEmptyStateCard(
                    title = "No $activeFilter items",
                    subtitle = "Save songs, albums, or playlists to see them organized here.",
                    actionLabel = "Refresh",
                    onAction = onRefresh,
                )
            }
        } else {
            item(key = "lib_section_title") {
                ExpressiveSectionHeader(title = if (activeFilter == "All") "Your collection" else activeFilter)
            }
            item(key = "lib_grouped_list") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    filteredItems.forEachIndexed { idx, item ->
                        when (item) {
                            is SongItem -> ExpressiveGroupedTrackRow(
                                song = item,
                                index = idx,
                                count = filteredItems.size,
                                isActive = item.id == currentSongId,
                                isOffline = item.isAvailableOffline(cachedSongIds),
                                onClick = { onPlaySong(item, songs) },
                                onMoreClick = { onTrackMore(item) },
                            )
                            else -> ExpressiveGroupedCollectionRow(
                                item = item,
                                index = idx,
                                count = filteredItems.size,
                                onClick = {
                                    when (item) {
                                        is AlbumItem -> onOpenAlbum(item)
                                        is PlaylistItem -> onOpenPlaylist(item)
                                        is ArtistItem -> onOpenArtist(item)
                                        else -> Unit
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExpressiveDownloadsScreen(
    libraryState: LibraryViewModel.LibraryUiState,
    cachedSongIds: Set<String>,
    downloadRequests: List<DownloadRequest>,
    currentSongId: String?,
    listState: LazyListState,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onCancelDownload: (SongItem) -> Unit,
    onRetryDownload: (String) -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onTrackMore: (SongItem) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val offlineSongs = remember(libraryState.items, cachedSongIds) {
        libraryState.items.filterIsInstance<SongItem>().filter { it.isAvailableOffline(cachedSongIds) }
    }
    val activeRequests = remember(downloadRequests) {
        downloadRequests.filter {
            it.state == DownloadQueueState.QUEUED ||
                it.state == DownloadQueueState.RUNNING ||
                it.state == DownloadQueueState.PAUSED ||
                it.state == DownloadQueueState.FAILED
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 112.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize().background(colors.background),
    ) {
        if (activeRequests.isNotEmpty()) {
            item(key = "dl_queue_header") {
                ExpressiveSectionHeader(title = "Download queue", subtitle = "${activeRequests.size} active")
            }
            item(key = "dl_queue_group") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    activeRequests.forEachIndexed { idx, req ->
                        DownloadRequestRow(
                            request = req,
                            index = idx,
                            count = activeRequests.size,
                            onPause = { onPauseDownload(req.song.id) },
                            onResume = { onResumeDownload(req.song.id) },
                            onRetry = { onRetryDownload(req.song.id) },
                            onCancel = { onCancelDownload(req.song) },
                        )
                    }
                }
            }
        }

        item(key = "dl_offline_header") {
            ExpressiveSectionHeader(title = "Offline library", subtitle = "${offlineSongs.size} ready without internet")
        }

        if (offlineSongs.isEmpty()) {
            item(key = "dl_empty") {
                ExpressiveEmptyStateCard(
                    title = "No offline tracks yet",
                    subtitle = "Tap the menu on any song to download it for offline listening.",
                    actionLabel = null,
                    onAction = {},
                )
            }
        } else {
            item(key = "dl_offline_list") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    offlineSongs.forEachIndexed { idx, song ->
                        ExpressiveGroupedTrackRow(
                            song = song,
                            index = idx,
                            count = offlineSongs.size,
                            isActive = song.id == currentSongId,
                            isOffline = true,
                            onClick = { onPlaySong(song, offlineSongs) },
                            onMoreClick = { onTrackMore(song) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressiveHistoryScreen(
    historyState: HistoryUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    listState: LazyListState,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onTrackMore: (SongItem) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val historySongs = remember(historyState.uiDisplayedEntries) {
        historyState.uiDisplayedEntries.map { it.toSongItem() }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 112.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize().background(colors.background),
    ) {
        item(key = "hist_header") {
            ExpressiveSectionHeader(title = "Listening history", subtitle = "${historySongs.size} recent plays")
        }
        if (historyState.isLoading && historySongs.isEmpty()) {
            item(key = "hist_loading") { ExpressiveLoadingPlaceholder("Loading history...") }
        } else if (historySongs.isEmpty()) {
            item(key = "hist_empty") {
                ExpressiveEmptyStateCard(
                    title = "No listening history",
                    subtitle = "Tracks you play will appear here in chronological order.",
                    actionLabel = null,
                    onAction = {},
                )
            }
        } else {
            item(key = "hist_list") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    historySongs.forEachIndexed { idx, song ->
                        ExpressiveGroupedTrackRow(
                            song = song,
                            index = idx,
                            count = historySongs.size,
                            isActive = song.id == currentSongId,
                            isOffline = song.isAvailableOffline(cachedSongIds),
                            onClick = { onPlaySong(song, historySongs) },
                            onMoreClick = { onTrackMore(song) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressiveSearchScreen(
    searchState: SearchViewModel.SearchUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    onSearchFromHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenAlbum: (AlbumItem) -> Unit,
    onOpenPlaylist: (PlaylistItem) -> Unit,
    onOpenArtist: (ArtistItem) -> Unit,
    onTrackMore: (SongItem) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val summaryItems = remember(searchState.searchSummary, searchState.filteredResults) {
        searchState.filteredResults?.items?.takeIf { it.isNotEmpty() }
            ?: searchState.searchSummary?.summaries?.flatMap { it.items }.orEmpty()
    }
    val songs = remember(summaryItems) { summaryItems.filterIsInstance<SongItem>() }

    LazyColumn(
        contentPadding = PaddingValues(top = 112.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize().background(colors.background),
    ) {
        if (searchState.query.isBlank()) {
            if (searchState.searchHistory.isNotEmpty()) {
                item(key = "search_recent_header") { ExpressiveSectionHeader(title = "Recent searches") }
                item(key = "search_recent_list") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        searchState.searchHistory.forEachIndexed { idx, term ->
                            Surface(
                                onClick = { onSearchFromHistory(term) },
                                shape = expressiveGroupShape(idx, searchState.searchHistory.size),
                                color = colors.surfaceContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Icon(MetrolistIcons.Filled.History, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    Text(term, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    IconButton(onClick = { onRemoveHistory(term) }, modifier = Modifier.size(32.dp)) {
                                        Icon(MetrolistIcons.Filled.Close, contentDescription = "Remove $term", tint = colors.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "search_prompt") {
                    ExpressiveEmptyStateCard(
                        title = "Search Syncotube",
                        subtitle = "Type in the floating search bar below to find songs, albums, and artists.",
                        actionLabel = null,
                        onAction = {},
                    )
                }
            }
        } else if (searchState.isSearching && summaryItems.isEmpty()) {
            item(key = "search_loading") { ExpressiveLoadingPlaceholder("Searching...") }
        } else if (summaryItems.isEmpty()) {
            item(key = "search_no_results") {
                ExpressiveEmptyStateCard(
                    title = "No results for \"${searchState.query}\"",
                    subtitle = "Try another keyword, artist, or album title.",
                    actionLabel = null,
                    onAction = {},
                )
            }
        } else {
            item(key = "search_results_header") {
                ExpressiveSectionHeader(title = "Results", subtitle = "${summaryItems.size} matches")
            }
            item(key = "search_results_list") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    summaryItems.forEachIndexed { idx, item ->
                        when (item) {
                            is SongItem -> ExpressiveGroupedTrackRow(
                                song = item,
                                index = idx,
                                count = summaryItems.size,
                                isActive = item.id == currentSongId,
                                isOffline = item.isAvailableOffline(cachedSongIds),
                                onClick = { onPlaySong(item, songs) },
                                onMoreClick = { onTrackMore(item) },
                            )
                            else -> ExpressiveGroupedCollectionRow(
                                item = item,
                                index = idx,
                                count = summaryItems.size,
                                onClick = {
                                    when (item) {
                                        is AlbumItem -> onOpenAlbum(item)
                                        is PlaylistItem -> onOpenPlaylist(item)
                                        is ArtistItem -> onOpenArtist(item)
                                        else -> Unit
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressiveNowPlayingScreen(
    song: SongItem?,
    isPlaying: Boolean,
    isLiked: Boolean,
    isShuffled: Boolean,
    repeatMode: RepeatMode,
    sleepTimerState: SleepTimerState,
    durationMs: Long,
    positionProvider: () -> Long,
    progressProvider: () -> Float,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenAlbum: () -> Unit,
    onOpenMore: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    if (song == null) return

    val artistText = remember(song.artists) { song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown artist" } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .pointerInput(Unit) {
                var dragY = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragY = 0f },
                    onDragEnd = { if (dragY > 72f) onCollapse(); dragY = 0f },
                    onVerticalDrag = { _, dy -> dragY += dy },
                )
            },
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(0.95f)) {
            AsyncImage(
                model = song.thumbnail,
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().background(colors.surfaceContainerHighest),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to colors.background.copy(alpha = 0.25f),
                            0.45f to Color.Transparent,
                            0.78f to colors.background.copy(alpha = 0.85f),
                            1.0f to colors.background,
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(onClick = onCollapse, shape = CircleShape, color = colors.surfaceContainerHigh, modifier = Modifier.size(42.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(MetrolistIcons.Rounded.KeyboardArrowDown, contentDescription = "Minimize player", tint = colors.onSurface)
                    }
                }

                if (sleepTimerState.isActive) {
                    Surface(shape = CircleShape, color = colors.tertiaryContainer) {
                        Text("Sleep timer active", style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                } else {
                    Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp), color = colors.onSurfaceVariant)
                }

                Surface(onClick = onOpenMore, shape = CircleShape, color = colors.surfaceContainerHigh, modifier = Modifier.size(42.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(MetrolistIcons.Rounded.MoreVert, contentDescription = "Track options", tint = colors.onSurface)
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenAlbum)) {
                    Text(song.title, style = MaterialTheme.typography.headlineMedium, color = colors.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(artistText, style = MaterialTheme.typography.titleMedium, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalIconButton(
                    onClick = onToggleLike,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (isLiked) colors.primaryContainer else colors.surfaceContainerHigh,
                        contentColor = if (isLiked) colors.primary else colors.onSurfaceVariant,
                    ),
                    modifier = Modifier.size(46.dp),
                ) {
                    Icon(if (isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Filled.FavoriteBorder, contentDescription = if (isLiked) "Unlike" else "Like")
                }
            }

            Spacer(Modifier.height(16.dp))

            ExpressiveLinearScrubber(progressProvider = progressProvider, onSeek = onSeek)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDurationMs(positionProvider()), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Text(formatDurationMs(durationMs), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(
                    onClick = onToggleShuffle,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (isShuffled) colors.secondaryContainer else colors.surfaceContainer,
                        contentColor = if (isShuffled) colors.onSecondaryContainer else colors.onSurfaceVariant,
                    ),
                    modifier = Modifier.size(46.dp),
                ) {
                    Icon(MetrolistIcons.Rounded.Shuffle, contentDescription = "Shuffle")
                }

                Surface(
                    onClick = onPrev,
                    shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 12.dp, bottomEnd = 12.dp),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.size(width = 62.dp, height = 56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(MetrolistIcons.Rounded.SkipPrevious, contentDescription = "Previous", tint = colors.onSurface, modifier = Modifier.size(28.dp))
                    }
                }

                ExpressiveMorphingPlayButton(
                    isPlaying = isPlaying,
                    onClick = onTogglePlayPause,
                    width = 76.dp,
                    height = 64.dp,
                    playingCorner = 20.dp,
                    iconSize = 32.dp,
                )

                Surface(
                    onClick = onNext,
                    shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 28.dp, bottomEnd = 28.dp),
                    color = colors.surfaceContainerHigh,
                    modifier = Modifier.size(width = 62.dp, height = 56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(MetrolistIcons.Rounded.SkipNext, contentDescription = "Next", tint = colors.onSurface, modifier = Modifier.size(28.dp))
                    }
                }

                FilledTonalIconButton(
                    onClick = onCycleRepeat,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (repeatMode != RepeatMode.OFF) colors.secondaryContainer else colors.surfaceContainer,
                        contentColor = if (repeatMode != RepeatMode.OFF) colors.onSecondaryContainer else colors.onSurfaceVariant,
                    ),
                    modifier = Modifier.size(46.dp),
                ) {
                    Icon(if (repeatMode == RepeatMode.ONE) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat, contentDescription = "Repeat")
                }
            }

            Spacer(Modifier.height(78.dp))
        }
    }
}

@Composable
fun ExpressiveLyricsScreen(
    song: SongItem?,
    playerUiState: PlayerViewModel.PlayerUiState,
    positionMs: Long,
    onSeekToMs: (Long) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val entries = playerUiState.lyrics
    val activeIdx = remember(entries, positionMs) {
        entries.indexOfLast { it.time <= positionMs }.coerceAtLeast(0)
    }

    LaunchedEffect(activeIdx) {
        if (entries.isNotEmpty() && activeIdx in entries.indices) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surfaceContainerLow)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp)) {
            Text(song?.title ?: "Lyrics", style = MaterialTheme.typography.headlineSmall, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song?.artists?.joinToString(", ") { it.name }.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 1)
        }

        when {
            playerUiState.isLyricsLoading -> ExpressiveLoadingPlaceholder("Fetching synced lyrics...")
            entries.isNotEmpty() -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(entries, key = { i, e -> "${i}_${e.time}" }) { idx, entry ->
                        val isCurrent = idx == activeIdx
                        val textColor by animateColorAsState(
                            targetValue = if (isCurrent) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.55f),
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "lyric_line_color",
                        )
                        Text(
                            text = entry.text.ifBlank { "···" },
                            style = if (isCurrent) MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold) else MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = textColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSeekToMs(entry.time) }
                                .padding(vertical = 4.dp),
                        )
                    }
                }
            }
            !playerUiState.rawLyrics.isNullOrBlank() -> {
                LazyColumn(contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 140.dp)) {
                    item { Text(playerUiState.rawLyrics.orEmpty(), style = MaterialTheme.typography.titleLarge, color = colors.onSurface) }
                }
            }
            else -> ExpressiveEmptyStateCard("No lyrics available", "Synced or plain lyrics were not found for this track.", null, {})
        }
    }
}

@Composable
fun ExpressiveSettingsScreen(
    isDark: Boolean,
    useDynamicAlbumColor: Boolean,
    onToggleDark: (Boolean) -> Unit,
    onToggleDynamicAlbumColor: (Boolean) -> Unit,
    onOpenNativeSettings: (SettingsPageId?, String) -> Unit,
    onOpenLogin: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nativePages = listOf(
        Triple(SettingsPageId.APPEARANCE, "Appearance & Theme", "Full theme, typography & layout controls"),
        Triple(SettingsPageId.PLAYER, "Player & Audio", "Playback engine, crossfade, equalizer"),
        Triple(SettingsPageId.CONTENT, "Content & Country", "Region, language & explicit filter"),
        Triple(SettingsPageId.STORAGE, "Storage & Downloads", "Cache size & offline audio quality"),
        Triple(SettingsPageId.DEVICE_CONNECT, "Integrations & Cast", "Connected devices & scrobbling"),
        Triple(SettingsPageId.BACKUP_RESTORE, "Backup & Restore", "Export or restore your Syncotube library"),
        Triple(SettingsPageId.ABOUT, "About Syncotube", "Version, licenses & open-source credits"),
    )

    LazyColumn(
        contentPadding = PaddingValues(top = 112.dp, bottom = 140.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize().background(colors.background),
    ) {
        item(key = "settings_expressive_header") { ExpressiveSectionHeader("Material 3 Expressive", "Quick appearance controls") }
        item(key = "settings_quick_toggles") {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingsToggleRow("Dark theme", "Use dark tonal surfaces across the app", isDark, onToggleDark, 0, 2)
                SettingsToggleRow("Dynamic album palette", "Adapt Expressive color tokens to the active track", useDynamicAlbumColor, onToggleDynamicAlbumColor, 1, 2)
            }
        }
        item(key = "settings_account_header") { ExpressiveSectionHeader("Account & Sync") }
        item(key = "settings_login_row") {
            Surface(onClick = onOpenLogin, shape = expressiveGroupShape(0, 1), color = colors.primaryContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(MetrolistIcons.Filled.Person, contentDescription = null, tint = colors.onPrimaryContainer)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("YouTube Music Sign-In", style = MaterialTheme.typography.titleMedium, color = colors.onPrimaryContainer)
                        Text("Sync playlists, likes, and history", style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer.copy(alpha = 0.8f))
                    }
                    Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = colors.onPrimaryContainer)
                }
            }
        }
        item(key = "settings_native_header") { ExpressiveSectionHeader("All settings") }
        item(key = "settings_native_group") {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                nativePages.forEachIndexed { idx, (pageId, title, subtitle) ->
                    Surface(onClick = { onOpenNativeSettings(pageId, title) }, shape = expressiveGroupShape(idx, nativePages.size), color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            }
                            Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressiveQueueSheet(
    queue: List<SongItem>,
    currentIndex: Int,
    onDismiss: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceContainerLow) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("Up next (${queue.size})", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
            Spacer(Modifier.height(12.dp))
            if (queue.isEmpty()) {
                Text("Queue is empty.", style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant, modifier = Modifier.padding(vertical = 24.dp))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp), contentPadding = PaddingValues(bottom = 28.dp), modifier = Modifier.fillMaxWidth().height(380.dp)) {
                    itemsIndexed(queue, key = { idx, s -> "${idx}_${s.id}" }) { idx, song ->
                        Surface(
                            onClick = { onSelectIndex(idx) },
                            shape = expressiveGroupShape(idx, queue.size),
                            color = if (idx == currentIndex) colors.primaryContainer else colors.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AsyncImage(model = song.thumbnail, contentDescription = song.title, contentScale = ContentScale.Crop, modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(song.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(song.artists.joinToString(", ") { it.name }, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onRemoveIndex(idx) }) { Icon(MetrolistIcons.Filled.Close, contentDescription = "Remove from queue") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpressiveSleepTimerSheet(
    sleepTimerState: SleepTimerState,
    onStartTimer: (Long, Boolean) -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val presets = listOf(15 to 15 * 60_000L, 30 to 30 * 60_000L, 45 to 45 * 60_000L, 60 to 60 * 60_000L)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceContainerLow) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Sleep timer", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
            presets.forEachIndexed { idx, (mins, ms) ->
                Surface(onClick = { onStartTimer(ms, false); onDismiss() }, shape = expressiveGroupShape(idx, presets.size + 1), color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Text("$mins minutes", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
                }
            }
            Surface(onClick = { onStartTimer(0L, true); onDismiss() }, shape = expressiveGroupShape(presets.size, presets.size + 1), color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Text("End of current track", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
            }
            if (sleepTimerState.isActive) {
                FilledTonalButton(onClick = { onCancelTimer(); onDismiss() }, modifier = Modifier.fillMaxWidth()) { Text("Cancel active sleep timer") }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun ExpressiveTrackActionSheet(
    song: SongItem,
    isOffline: Boolean,
    isLiked: Boolean,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onStartRadio: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDownload: () -> Unit,
    onGoToArtist: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val actions = listOf(
        Triple("Play next", MetrolistIcons.Rounded.SkipNext, onPlayNext),
        Triple("Add to queue", MetrolistIcons.AutoMirrored.Filled.QueueMusic, onAddToQueue),
        Triple("Start radio", MetrolistIcons.Filled.Radio, onStartRadio),
        Triple(if (isLiked) "Remove from Likes" else "Add to Likes", if (isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Filled.FavoriteBorder, onToggleLike),
        Triple(if (isOffline) "Remove download" else "Download offline", MetrolistIcons.Filled.Download, onToggleDownload),
        Triple("Go to artist", MetrolistIcons.Filled.Person, onGoToArtist),
    )
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = colors.surfaceContainerLow) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(song.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artists.joinToString(", ") { it.name }, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))
            actions.forEachIndexed { idx, (label, icon, cb) ->
                Surface(onClick = { cb(); onDismiss() }, shape = expressiveGroupShape(idx, actions.size), color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
                        Text(label, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ExpressiveSectionHeader(title: String, subtitle: String? = null) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = colors.onSurface)
        if (!subtitle.isNullOrBlank()) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun SpeedDialTile(song: SongItem, isActive: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = RoundedCornerShape(18.dp), color = if (isActive) colors.primaryContainer else colors.surfaceContainer, modifier = modifier.aspectRatio(1f)) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(model = song.thumbnail, contentDescription = song.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.72f))))
            Text(song.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).padding(8.dp))
        }
    }
}

@Composable
private fun ExpressiveMediaShelfCard(item: YTItem, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isArtist = item is ArtistItem
    Column(modifier = Modifier.width(142.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick)) {
        AsyncImage(model = item.thumbnail, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.size(142.dp).clip(if (isArtist) CircleShape else RoundedCornerShape(18.dp)).background(colors.surfaceContainerHighest))
        Spacer(Modifier.height(8.dp))
        Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = if (isArtist) TextAlign.Center else TextAlign.Start, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LibrarySmartTile(title: String, countText: String, icon: ImageVector, containerColor: Color, contentColor: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = containerColor, modifier = modifier.height(88.dp)) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = contentColor)
                Text(countText, style = MaterialTheme.typography.labelMedium, color = contentColor.copy(alpha = 0.8f))
            }
        }
    }
}

@Composable
private fun ExpressiveGroupedCollectionRow(item: YTItem, index: Int, count: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = onClick, shape = expressiveGroupShape(index, count), color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AsyncImage(model = item.thumbnail, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.size(46.dp).clip(if (item is ArtistItem) CircleShape else RoundedCornerShape(10.dp)).background(colors.surfaceContainerHighest))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val kind = when (item) { is AlbumItem -> "Album"; is PlaylistItem -> "Playlist"; is ArtistItem -> "Artist"; else -> "Item" }
                Text(kind, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun DownloadRequestRow(request: DownloadRequest, index: Int, count: Int, onPause: () -> Unit, onResume: () -> Unit, onRetry: () -> Unit, onCancel: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val progress = remember(request.downloadedBytes, request.totalBytes) {
        val total = request.totalBytes ?: 0L
        if (total > 0L) (request.downloadedBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    }
    Surface(shape = expressiveGroupShape(index, count), color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AsyncImage(model = request.song.thumbnail, contentDescription = request.song.title, contentScale = ContentScale.Crop, modifier = Modifier.size(42.dp).clip(RoundedCornerShape(8.dp)))
                Column(modifier = Modifier.weight(1f)) {
                    Text(request.song.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(request.state.name.lowercase().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium, color = colors.primary)
                }
                when (request.state) {
                    DownloadQueueState.RUNNING, DownloadQueueState.QUEUED -> IconButton(onClick = onPause) { Icon(MetrolistIcons.Filled.Pause, contentDescription = "Pause download") }
                    DownloadQueueState.PAUSED -> IconButton(onClick = onResume) { Icon(MetrolistIcons.Filled.PlayArrow, contentDescription = "Resume download") }
                    DownloadQueueState.FAILED -> IconButton(onClick = onRetry) { Icon(MetrolistIcons.Filled.Refresh, contentDescription = "Retry download") }
                    else -> Unit
                }
                IconButton(onClick = onCancel) { Icon(MetrolistIcons.Filled.Close, contentDescription = "Cancel download") }
            }
            if (request.state == DownloadQueueState.RUNNING && progress > 0f) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SettingsToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, index: Int, count: Int) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = { onCheckedChange(!checked) }, shape = expressiveGroupShape(index, count), color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun ExpressiveLoadingPlaceholder(message: String) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        CircularProgressIndicator(color = colors.primary)
        Text(message, style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun ExpressiveEmptyStateCard(title: String, subtitle: String, actionLabel: String?, onAction: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(24.dp), color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.onSurface, textAlign = TextAlign.Center)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            if (!actionLabel.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}
