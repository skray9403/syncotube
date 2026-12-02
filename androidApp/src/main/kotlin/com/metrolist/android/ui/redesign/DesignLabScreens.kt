package com.metrolist.android.ui.redesign

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.metrolist.android.BuildConfig
import com.metrolist.android.playback.DownloadQueueState
import com.metrolist.android.playback.DownloadRequest
import com.metrolist.android.viewmodels.HistoryUiState
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.Chip
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.isAvailableOffline
import com.metrolist.shared.model.toSongItem
import com.metrolist.shared.playback.SleepTimerState
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.settings.SettingsPageId
import com.metrolist.shared.viewmodels.HomeViewModel
import com.metrolist.shared.viewmodels.LibraryViewModel
import com.metrolist.shared.viewmodels.SearchViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private val RecommendedSectionKeywords = listOf("quick picks", "listen again", "recommended", "speed dial")

internal fun selectRecommendedSongs(sections: List<com.metrolist.shared.model.HomeSection>): List<SongItem> {
    val preferred = sections.firstOrNull { section ->
        section.items.any { it is SongItem } &&
            RecommendedSectionKeywords.any { kw -> section.title.contains(kw, ignoreCase = true) }
    } ?: sections.firstOrNull { it.items.any { item -> item is SongItem } }
    return preferred?.items?.filterIsInstance<SongItem>().orEmpty().distinctBy { it.id }.take(8)
}

@Composable
fun DesignLabHomeScreen(
    homeState: HomeViewModel.HomeUiState,
    historyState: HistoryUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    scrollState: ScrollState,
    menuController: ContextMenuDragController,
    onToggleChip: (Chip) -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    onOpenLiked: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAccount: () -> Unit,
    onRetry: () -> Unit,
) {
    val language = LocalDesignLanguage.current
    val tokens = LocalLanguageTokens.current
    val recommended = remember(homeState.sections) { selectRecommendedSongs(homeState.sections) }
    val recentSongs = remember(historyState.uiDisplayedEntries) {
        historyState.uiDisplayedEntries.map { it.toSongItem() }.distinctBy { it.id }.take(8)
    }
    val topPadding = if (language.dockStyle == DockStyle.CLOCK_DETACHED_FAB) 98.dp else 112.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .statusBarsPadding()
            .padding(top = topPadding, bottom = 190.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Quick access row: Liked / Downloads / History / Account
        HorizontalEdgeFadeRow {
            QuickShortcutPill("Liked", MetrolistIcons.Filled.Favorite, onOpenLiked)
            QuickShortcutPill("Downloads", MetrolistIcons.Filled.Download, onOpenDownloads)
            QuickShortcutPill("History", MetrolistIcons.Filled.History, onOpenHistory)
            QuickShortcutPill(
                Settings.shared.accountName.ifBlank { "Account" },
                MetrolistIcons.Filled.Person,
                onOpenAccount,
            )
        }

        if (homeState.chips.isNotEmpty()) {
            HorizontalEdgeFadeRow {
                homeState.chips.forEach { chip ->
                    val active = chip == homeState.selectedChip
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(if (language == DesignLanguage.SOMA_UI) 8.dp else 20.dp))
                            .background(if (active) tokens.primaryContainer else tokens.surfaceHigh)
                            .border(tokens.borderWidth, if (active) tokens.primary else tokens.outline, RoundedCornerShape(if (language == DesignLanguage.SOMA_UI) 8.dp else 20.dp))
                            .langPress(onClick = { onToggleChip(chip) })
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                    ) {
                        Text(
                            chip.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) tokens.onPrimaryContainer else tokens.onSurface,
                        )
                    }
                }
            }
        }

        if (homeState.isLoading && recommended.isEmpty() && homeState.sections.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = tokens.primary)
            }
        } else if (homeState.error != null && homeState.sections.isEmpty()) {
            LanguageSurfaceCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                onClick = onRetry,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Could not load Home feed", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                    Text("Tap to retry", style = MaterialTheme.typography.bodySmall, color = tokens.primary)
                }
            }
        }

        if (recommended.isNotEmpty()) {
            SectionHeader("Recommended", actionLabel = "Play all", onAction = { onPlaySong(recommended.first(), recommended) })
            if (language == DesignLanguage.LITETUNE_RENDITION_I) {
                // 3-column grid signature for LiteTune
                val gridItems = recommended.take(6)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    gridItems.chunked(3).forEach { rowItems ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowItems.forEach { song ->
                                LanguageSurfaceCard(
                                    modifier = Modifier.weight(1f),
                                    onClick = { onPlaySong(song, recommended) },
                                ) {
                                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ArtworkTile(
                                            imageUrl = song.thumbnail,
                                            label = song.title,
                                            modifier = Modifier.fillMaxWidth().height(92.dp),
                                            radius = 16.dp,
                                        )
                                        Text(song.title, style = MaterialTheme.typography.labelLarge, color = tokens.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            song.artists.joinToString(", ") { it.name }.ifBlank { "Track" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = tokens.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    recommended.forEachIndexed { idx, song ->
                        DesignLabSongRow(
                            index = idx + 1,
                            song = song,
                            isCurrent = song.id == currentSongId,
                            isLiked = SongLikeState.isLiked(song.id),
                            isOffline = song.isAvailableOffline(cachedSongIds),
                            menuController = menuController,
                            onPlay = { onPlaySong(song, recommended) },
                        )
                    }
                }
            }
        }

        if (recentSongs.isNotEmpty()) {
            SectionHeader("Recently played", actionLabel = "History", onAction = onOpenHistory)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                recentSongs.take(5).forEachIndexed { idx, song ->
                    DesignLabSongRow(
                        index = idx + 1,
                        song = song,
                        isCurrent = song.id == currentSongId,
                        isLiked = SongLikeState.isLiked(song.id),
                        isOffline = song.isAvailableOffline(cachedSongIds),
                        menuController = menuController,
                        onPlay = { onPlaySong(song, recentSongs) },
                    )
                }
            }
        }

        homeState.sections.take(6).forEach { section ->
            if (section.items.isNotEmpty()) {
                SectionHeader(section.title)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(section.items.take(10), key = { idx, item -> "${section.title}_${item.id}_$idx" }) { _, item ->
                        LanguageSurfaceCard(
                            modifier = Modifier.width(142.dp),
                            onClick = { onOpenItem(item) },
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ArtworkTile(
                                    imageUrl = item.thumbnail,
                                    label = item.title,
                                    modifier = Modifier.size(122.dp),
                                    radius = (tokens.cardRadius - 10.dp).coerceAtLeast(4.dp),
                                )
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = tokens.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sub = when (item) {
                                    is SongItem -> item.artists.joinToString(", ") { it.name }
                                    is AlbumItem -> item.artists.joinToString(", ") { it.name }
                                    is PlaylistItem -> item.author.orEmpty()
                                    is ArtistItem -> "Artist"
                                    else -> ""
                                }
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
fun DesignLabLibraryScreen(
    libraryState: LibraryViewModel.LibraryUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    scrollState: ScrollState,
    menuController: ContextMenuDragController,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLiked: () -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val albums = remember(libraryState.items) { libraryState.items.filterIsInstance<AlbumItem>() }
    val playlists = remember(libraryState.items) { libraryState.items.filterIsInstance<PlaylistItem>() }
    val songs = remember(libraryState.items) { libraryState.items.filterIsInstance<SongItem>() }
    val offlineCount = remember(songs, cachedSongIds) { songs.count { it.isAvailableOffline(cachedSongIds) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .statusBarsPadding()
            .padding(top = 112.dp, bottom = 190.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LanguageSurfaceCard(modifier = Modifier.weight(1f), containerColor = tokens.primaryContainer, onClick = onOpenLiked) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(MetrolistIcons.Filled.Favorite, contentDescription = null, tint = tokens.onPrimaryContainer, modifier = Modifier.size(20.dp))
                    Text("Liked songs", style = MaterialTheme.typography.titleMedium, color = tokens.onPrimaryContainer)
                }
            }
            LanguageSurfaceCard(modifier = Modifier.weight(1f), containerColor = tokens.surfaceHigh, onClick = onOpenDownloads) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(MetrolistIcons.Filled.Download, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(20.dp))
                    Text("Downloads ($offlineCount)", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                }
            }
        }
        LanguageSurfaceCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenHistory) {
            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(MetrolistIcons.Filled.History, contentDescription = null, tint = tokens.primary)
                    Text("Listening history", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                }
                Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = tokens.onSurfaceVariant)
            }
        }

        if (libraryState.isLoading && libraryState.items.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = tokens.primary)
            }
        }

        if (playlists.isNotEmpty()) {
            Text("PLAYLISTS", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
            playlists.take(8).forEach { playlist ->
                LanguageSurfaceCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenItem(playlist) }) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ArtworkTile(playlist.thumbnail, playlist.title, Modifier.size(48.dp), radius = 12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(playlist.title, style = MaterialTheme.typography.titleMedium, color = tokens.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(playlist.author.orEmpty().ifBlank { "Playlist" }, style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant, maxLines = 1)
                        }
                        Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = tokens.onSurfaceVariant)
                    }
                }
            }
        }

        if (albums.isNotEmpty()) {
            Text("ALBUMS", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
            albums.take(8).forEach { album ->
                LanguageSurfaceCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenItem(album) }) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ArtworkTile(album.thumbnail, album.title, Modifier.size(48.dp), radius = 12.dp)
                        Column(Modifier.weight(1f)) {
                            Text(album.title, style = MaterialTheme.typography.titleMedium, color = tokens.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(album.artists.joinToString(", ") { it.name }.ifBlank { "Album" }, style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant, maxLines = 1)
                        }
                        Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = tokens.onSurfaceVariant)
                    }
                }
            }
        }

        if (songs.isNotEmpty()) {
            Text("SAVED SONGS", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
            songs.take(16).forEachIndexed { idx, song ->
                DesignLabSongRow(
                    index = idx + 1,
                    song = song,
                    isCurrent = song.id == currentSongId,
                    isLiked = SongLikeState.isLiked(song.id),
                    isOffline = song.isAvailableOffline(cachedSongIds),
                    menuController = menuController,
                    onPlay = { onPlaySong(song, songs) },
                )
            }
        }
    }
}

@Composable
fun DesignLabSearchScreen(
    searchState: SearchViewModel.SearchUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    menuController: ContextMenuDragController,
    onPickHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenItem: (YTItem) -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val allResults = remember(searchState.searchSummary?.summaries.orEmpty(), searchState.filteredResults) {
        (searchState.filteredResults?.items.orEmpty() +
            searchState.searchSummary?.summaries.orEmpty().flatMap { it.items }).distinctBy { it.id }
    }
    val songResults = remember(allResults) { allResults.filterIsInstance<SongItem>() }

    LazyColumn(
        contentPadding = PaddingValues(top = 112.dp, bottom = 190.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
    ) {
        if (searchState.query.isBlank()) {
            item {
                Text("RECENT SEARCHES", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
            }
            if (searchState.searchHistory.isEmpty()) {
                item {
                    Text("Type in the bottom bar to search YouTube Music.", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurfaceVariant)
                }
            } else {
                itemsIndexed(searchState.searchHistory.take(12), key = { idx, term -> "hist_${term}_$idx" }) { _, term ->
                    LanguageSurfaceCard(modifier = Modifier.fillMaxWidth(), onClick = { onPickHistory(term) }) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(term, style = MaterialTheme.typography.bodyMedium, color = tokens.onSurface, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Icon(
                                MetrolistIcons.Filled.Close,
                                contentDescription = "Remove search",
                                tint = tokens.onSurfaceVariant,
                                modifier = Modifier.size(18.dp).clickable { onRemoveHistory(term) },
                            )
                        }
                    }
                }
            }
        } else if (searchState.isSearching && allResults.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = tokens.primary)
                }
            }
        } else if (allResults.isEmpty()) {
            item {
                Text("No results for \"${searchState.query.trim()}\".", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurfaceVariant)
            }
        } else {
            itemsIndexed(allResults, key = { idx, item -> "res_${item.id}_$idx" }) { idx, item ->
                if (item is SongItem) {
                    DesignLabSongRow(
                        index = idx + 1,
                        song = item,
                        isCurrent = item.id == currentSongId,
                        isLiked = SongLikeState.isLiked(item.id),
                        isOffline = item.isAvailableOffline(cachedSongIds),
                        menuController = menuController,
                        onPlay = { onPlaySong(item, songResults.ifEmpty { listOf(item) }) },
                    )
                } else {
                    LanguageSurfaceCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenItem(item) }) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ArtworkTile(item.thumbnail, item.title, Modifier.size(48.dp), radius = 12.dp)
                            Column(Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = tokens.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val kind = when (item) {
                                    is AlbumItem -> "Album"
                                    is ArtistItem -> "Artist"
                                    is PlaylistItem -> "Playlist"
                                    else -> ""
                                }
                                Text(kind, style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant)
                            }
                            Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = tokens.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesignLabHistoryScreen(
    historyState: HistoryUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    menuController: ContextMenuDragController,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val songs = remember(historyState.uiDisplayedEntries) { historyState.uiDisplayedEntries.map { it.toSongItem() } }
    LazyColumn(
        contentPadding = PaddingValues(top = 112.dp, bottom = 190.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
    ) {
        if (historyState.isLoading && songs.isEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = tokens.primary) } }
        } else if (songs.isEmpty()) {
            item { Text("No playback history yet.", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurfaceVariant) }
        } else {
            itemsIndexed(songs, key = { idx, s -> "hist_${s.id}_$idx" }) { idx, song ->
                DesignLabSongRow(
                    index = idx + 1,
                    song = song,
                    isCurrent = song.id == currentSongId,
                    isLiked = SongLikeState.isLiked(song.id),
                    isOffline = song.isAvailableOffline(cachedSongIds),
                    menuController = menuController,
                    onPlay = { onPlaySong(song, songs) },
                )
            }
        }
    }
}

@Composable
internal fun DesignLabDownloadsScreen(
    libraryState: LibraryViewModel.LibraryUiState,
    cachedSongIds: Set<String>,
    downloadRequests: List<DownloadRequest>,
    currentSongId: String?,
    menuController: ContextMenuDragController,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onCancelDownload: (SongItem) -> Unit,
    onRetryDownload: (String) -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val offlineSongs = remember(libraryState.items, cachedSongIds) {
        libraryState.items.filterIsInstance<SongItem>().filter { it.isAvailableOffline(cachedSongIds) }
    }
    val activeTransfers = remember(downloadRequests) {
        downloadRequests.filter { it.state == DownloadQueueState.QUEUED || it.state == DownloadQueueState.RUNNING || it.state == DownloadQueueState.PAUSED }
    }
    val failedTransfers = remember(downloadRequests) {
        downloadRequests.filter { it.state == DownloadQueueState.FAILED }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 112.dp, bottom = 190.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
    ) {
        if (activeTransfers.isNotEmpty()) {
            item { Text("ACTIVE TRANSFERS", style = MaterialTheme.typography.labelSmall, color = tokens.primary) }
            itemsIndexed(activeTransfers, key = { _, req -> "dl_${req.song.id}" }) { _, req ->
                val isPaused = req.state == DownloadQueueState.PAUSED
                LanguageSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ArtworkTile(req.song.thumbnail, req.song.title, Modifier.size(44.dp), radius = 10.dp)
                        Column(Modifier.weight(1f)) {
                            Text(req.song.title, style = MaterialTheme.typography.titleMedium, color = tokens.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val pct = req.totalBytes?.takeIf { it > 0L }?.let { "${(req.downloadedBytes * 100L / it).coerceIn(0L, 100L)}%" } ?: "..."
                            Text(if (isPaused) "Paused" else "Downloading $pct", style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant)
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { if (isPaused) onResumeDownload(req.song.id) else onPauseDownload(req.song.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (isPaused) MetrolistIcons.Filled.PlayArrow else MetrolistIcons.Filled.Pause,
                                contentDescription = if (isPaused) "Resume" else "Pause",
                                tint = tokens.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { onCancelDownload(req.song) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                MetrolistIcons.Filled.Close,
                                contentDescription = "Cancel",
                                tint = tokens.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
        if (failedTransfers.isNotEmpty()) {
            item { Text("FAILED", style = MaterialTheme.typography.labelSmall, color = tokens.tertiary) }
            itemsIndexed(failedTransfers, key = { _, req -> "dl_fail_${req.song.id}" }) { _, req ->
                LanguageSurfaceCard(modifier = Modifier.fillMaxWidth(), onClick = { onRetryDownload(req.song.id) }) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(req.song.title, style = MaterialTheme.typography.titleMedium, color = tokens.onSurface, modifier = Modifier.weight(1f), maxLines = 1)
                        Text("Retry", style = MaterialTheme.typography.labelLarge, color = tokens.primary)
                    }
                }
            }
        }
        item { Text("${offlineSongs.size} OFFLINE TRACKS", style = MaterialTheme.typography.labelSmall, color = tokens.primary) }
        if (offlineSongs.isEmpty()) {
            item { Text("No offline downloads yet.", style = MaterialTheme.typography.bodyMedium, color = tokens.onSurfaceVariant) }
        } else {
            itemsIndexed(offlineSongs, key = { idx, s -> "off_${s.id}_$idx" }) { idx, song ->
                DesignLabSongRow(
                    index = idx + 1,
                    song = song,
                    isCurrent = song.id == currentSongId,
                    isLiked = SongLikeState.isLiked(song.id),
                    isOffline = true,
                    menuController = menuController,
                    onPlay = { onPlaySong(song, offlineSongs) },
                )
            }
        }
    }
}

private data class SettingsCategoryEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val pageId: SettingsPageId,
)

@Composable
fun DesignLabSettingsRootScreen(
    activeLanguage: DesignLanguage,
    themeMode: ThemeMode,
    scrollState: ScrollState,
    onOpenStudio: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenNativeSettings: (SettingsPageId, String) -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val categories = remember {
        buildList {
            add(SettingsCategoryEntry("Appearance", "Dynamic theme, fonts & player style", MetrolistIcons.Outlined.Tune, SettingsPageId.APPEARANCE))
            add(SettingsCategoryEntry("Playback & audio", "Equalizer, normalization & queue", MetrolistIcons.Outlined.Equalizer, SettingsPageId.PLAYER))
            add(SettingsCategoryEntry("Lyrics", "Providers, AI translation & romanization", MetrolistIcons.Filled.Lyrics, SettingsPageId.LYRICS))
            add(SettingsCategoryEntry("Content & filters", "Region, explicit & hidden items", MetrolistIcons.Filled.Search, SettingsPageId.CONTENT))
            add(SettingsCategoryEntry("Privacy", "Listening history & search history", MetrolistIcons.Filled.Settings, SettingsPageId.PRIVACY))
            add(SettingsCategoryEntry("Storage & cache", "Offline downloads & audio cache", MetrolistIcons.Filled.Download, SettingsPageId.STORAGE))
            add(SettingsCategoryEntry("Backup & restore", "Export & restore database backups", MetrolistIcons.Filled.History, SettingsPageId.BACKUP_RESTORE))
            add(SettingsCategoryEntry("Connected devices", "Cast, NectarCast & Android Auto", MetrolistIcons.Filled.Cast, SettingsPageId.DEVICE_CONNECT))
            add(SettingsCategoryEntry("Listen Together", "Synced group listening sessions", MetrolistIcons.Filled.Groups, SettingsPageId.LISTEN_TOGETHER))
            add(SettingsCategoryEntry("Last.fm & scrobbling", "Scrobble listening history", MetrolistIcons.Filled.Link, SettingsPageId.LAST_FM))
            add(SettingsCategoryEntry("Supported links", "Open YouTube & YT Music URLs", MetrolistIcons.Filled.Link, SettingsPageId.SUPPORTED_LINKS))
            if (BuildConfig.UPDATER_ENABLED) {
                add(SettingsCategoryEntry("Updates", "Check for updates & changelog", MetrolistIcons.Filled.Refresh, SettingsPageId.UPDATES))
            }
            add(SettingsCategoryEntry("About & DevTools", "Version info & playback benchmark", MetrolistIcons.Filled.Info, SettingsPageId.ABOUT))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .statusBarsPadding()
            .padding(top = 112.dp, bottom = 190.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LanguageSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = tokens.primaryContainer,
            onClick = onOpenStudio,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("THEME & MOTION STUDIO", style = MaterialTheme.typography.labelSmall, color = tokens.onPrimaryContainer.copy(alpha = 0.78f))
                Text(activeLanguage.displayName, style = MaterialTheme.typography.headlineSmall, color = tokens.onPrimaryContainer)
                Text("${themeMode.label} · 3 presets · Tap to customize", style = MaterialTheme.typography.bodySmall, color = tokens.onPrimaryContainer.copy(alpha = 0.80f))
            }
        }

        LanguageSurfaceCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenLogin) {
            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(MetrolistIcons.Filled.Person, contentDescription = null, tint = tokens.primary)
                Column(Modifier.weight(1f)) {
                    Text(Settings.shared.accountName.ifBlank { "YouTube Music Account" }, style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                    Text(if (Settings.shared.accountName.isBlank()) "Sign in to sync library" else "Connected", style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant)
                }
                Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = tokens.onSurfaceVariant)
            }
        }

        categories.forEach { cat ->
            LanguageSurfaceCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenNativeSettings(cat.pageId, cat.title) }) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(cat.icon, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text(cat.title, style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                        Text(cat.subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = tokens.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DesignLanguageStudioScreen(
    prefs: DesignLabPreferences,
    somaPlayerConfig: SomaPlayerVisualConfigState,
    currentSong: SongItem?,
    libraryAlbums: List<AlbumItem>,
    accentPrimary: Color,
    accentSecondary: Color,
) {
    val tokens = LocalLanguageTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(top = 112.dp, bottom = 190.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("3 DESIGN PRESETS · SHARED COMPOSE CORE", style = MaterialTheme.typography.labelSmall, color = tokens.primary)
            Text("Theme & Motion Studio", style = MaterialTheme.typography.headlineMedium, color = tokens.onBackground)
            Text("Choose a base preset, then independently tune colour, artwork, progress, and lyrics.", style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant)
        }

        StudioChoiceRow("APPEARANCE", ThemeMode.entries.map { it.label }, ThemeMode.entries.indexOf(prefs.themeMode)) {
            prefs.selectThemeMode(ThemeMode.entries[it])
        }
        StudioChoiceRow("DESIGN PRESET", selectableDesignLanguages.map { it.shortName }, selectableDesignLanguages.indexOf(prefs.activeLanguage).coerceAtLeast(0)) {
            prefs.selectLanguage(selectableDesignLanguages[it])
        }
        val colorSources = if (prefs.activeLanguage == DesignLanguage.SOMA_UI) {
            ColorSource.entries.filter { it != ColorSource.DYNAMIC_WITH_ALBUM_MINIPLAYER }
        } else {
            ColorSource.entries
        }
        StudioChoiceRow(
            "COLOUR SOURCE",
            colorSources.map { it.label },
            colorSources.indexOf(prefs.colorSource).coerceAtLeast(0),
        ) { prefs.selectColorSource(colorSources[it]) }

        StudioChoiceRow("ALBUM GRADIENT", GradientMode.entries.map { it.label }, GradientMode.entries.indexOf(prefs.gradientMode)) {
            prefs.selectGradientMode(GradientMode.entries[it])
        }

        if (prefs.activeLanguage != DesignLanguage.SOMA_UI) {
            StudioChoiceRow("PLAYER ARTWORK", PlayerArtworkStyle.entries.map { it.label }, PlayerArtworkStyle.entries.indexOf(prefs.playerArtworkStyle)) {
                prefs.selectPlayerArtworkStyle(PlayerArtworkStyle.entries[it])
            }
        } else {
            SomaPlayerCustomizationPanel(
                configState = somaPlayerConfig,
                song = currentSong,
                albums = libraryAlbums,
                accentPrimary = accentPrimary,
                accentSecondary = accentSecondary,
            )
        }

        StudioChoiceRow("PROGRESS BAR", ProgressStyle.entries.map { it.label }, ProgressStyle.entries.indexOf(prefs.progressStyle)) {
            prefs.selectProgressStyle(ProgressStyle.entries[it])
        }
        StudioChoiceRow("LYRICS BACKGROUND", LyricsBackgroundStyle.entries.map { it.label }, LyricsBackgroundStyle.entries.indexOf(prefs.lyricsBackgroundStyle)) {
            prefs.selectLyricsBackgroundStyle(LyricsBackgroundStyle.entries[it])
        }
        StudioChoiceRow("LYRICS TEXT", LyricsTextStyle.entries.map { it.label }, LyricsTextStyle.entries.indexOf(prefs.lyricsTextStyle)) {
            prefs.selectLyricsTextStyle(LyricsTextStyle.entries[it])
        }

        StudioSwitchCard("Feather top bar", "Status-bar gradient fade", prefs.featherTopBarEnabled) { prefs.updateFeatherTopBarEnabled(it) }
        StudioSwitchCard("Clock flip text", "Vertical flip animation on header titles", prefs.clockFlipEnabled) { prefs.updateClockFlipEnabled(it) }

        StudioChoiceRow("LONG-PRESS CENTER BAR", LongPressBarMode.entries.map { it.label }, LongPressBarMode.entries.indexOf(prefs.longPressBarMode)) {
            prefs.selectLongPressBarMode(LongPressBarMode.entries[it])
        }
        if (prefs.colorSource != ColorSource.ANDROID_DYNAMIC) {
            StudioChoiceRow("PALETTE SEED", listOf("01", "02", "03", "04"), prefs.seedIndex % 4) {
                prefs.selectSeed(it)
            }
        }
    }
}

@Composable
fun DesignLabPlayerScreen(
    song: SongItem?,
    libraryAlbums: List<AlbumItem>,
    somaPlayerConfig: SomaPlayerVisualConfigState,
    artworkStyle: PlayerArtworkStyle,
    progressStyle: ProgressStyle,
    gradientMode: GradientMode,
    isPlaying: Boolean,
    isLiked: Boolean,
    shuffleOn: Boolean,
    repeatMode: RepeatMode,
    durationMs: Long,
    progressProvider: () -> Float,
    accentPrimary: Color,
    accentSecondary: Color,
    onCollapse: () -> Unit,
    onDragPlayerExpand: (Float) -> Unit,
    onDragPlayerEnd: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Float) -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenCastSheet: () -> Unit,
    onOpenQueueSheet: () -> Unit,
    onOpenTimerSheet: () -> Unit,
    onOpenDesignSwitcher: () -> Unit,
    onOpenAlbum: () -> Unit,
) {
    val language = LocalDesignLanguage.current
    val tokens = LocalLanguageTokens.current
    val motion = LocalMotionProfile.current
    var confettiTick by remember { mutableIntStateOf(0) }

    val currentOnDrag by rememberUpdatedState(onDragPlayerExpand)
    val currentOnEnd by rememberUpdatedState(onDragPlayerEnd)

    val swipeDownModifier = Modifier.pointerInput(Unit) {
        var totalDy = 0f
        detectVerticalDragGestures(
            onDragStart = { totalDy = 0f },
            onDragEnd = { currentOnEnd((1f - totalDy / 440f).coerceIn(0f, 1f)); totalDy = 0f },
            onDragCancel = { currentOnEnd(1f); totalDy = 0f },
        ) { change, dy ->
            change.consume()
            totalDy = (totalDy + dy).coerceAtLeast(0f)
            currentOnDrag((1f - totalDy / 440f).coerceIn(0f, 1f))
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(tokens.background).then(swipeDownModifier)) {
        if (gradientMode == GradientMode.MOTION && language != DesignLanguage.BOP_UI) {
            MotionAlbumGradientBackground(
                color1 = accentPrimary,
                color2 = accentSecondary,
                baseColor = tokens.background,
                fullBleed = language != DesignLanguage.SOMA_UI,
                isPlaying = isPlaying,
            )
        } else {
            StaticAlbumGradientBackground(
                color1 = accentPrimary,
                color2 = accentSecondary,
                baseColor = tokens.background,
                fullBleed = language != DesignLanguage.SOMA_UI,
                matteTintOnly = language == DesignLanguage.SOMA_UI,
                enabled = gradientMode != GradientMode.OFF && language != DesignLanguage.BOP_UI,
            )
        }
        if (language == DesignLanguage.BOP_UI) DotGridCanvasBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = if (language.usesFloatingMorphBarOnPlayer) 108.dp else 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CirclePlayerButton(MetrolistIcons.Rounded.KeyboardArrowDown, "Collapse", onClick = onCollapse)
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).clickable(enabled = song?.album?.id != null, onClick = onOpenAlbum)) {
                    Text(language.displayName.uppercase(), style = MaterialTheme.typography.labelSmall, color = tokens.primary)
                    Text(song?.album?.name.orEmpty().ifBlank { "Now Playing" }, style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                CirclePlayerButton(MetrolistIcons.Outlined.Tune, "Theme Studio", onClick = onOpenDesignSwitcher)
            }

            Spacer(Modifier.weight(0.55f))

            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                if (language == DesignLanguage.SOMA_UI) {
                    SomaArtworkStage(
                        song = song,
                        albums = libraryAlbums,
                        configState = somaPlayerConfig,
                        isPlaying = isPlaying,
                        accentPrimary = accentPrimary,
                        accentSecondary = accentSecondary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    when (artworkStyle) {
                        PlayerArtworkStyle.LITETUNE_FULLSCREEN -> ArtworkTile(
                            imageUrl = song?.thumbnail,
                            label = song?.title ?: "",
                            modifier = Modifier.size(276.dp).shadow(10.dp, RoundedCornerShape(24.dp)),
                            radius = 24.dp,
                            fallbackColor = accentPrimary,
                        )
                        PlayerArtworkStyle.SOMA_TURNTABLE -> TurntablePlatterView(
                            isPlaying = isPlaying,
                            primaryColor = accentPrimary,
                            secondaryColor = accentSecondary,
                        )
                        PlayerArtworkStyle.CLOCK_WAVY -> Wavy12LobeRing(
                            progressProvider = progressProvider,
                            isPlaying = isPlaying,
                            imageUrl = song?.thumbnail,
                            primaryColor = accentPrimary,
                            label = song?.title ?: "",
                        )
                        PlayerArtworkStyle.BOP_CASSETTE -> PeekingVinylArtwork(
                            isPlaying = isPlaying,
                            imageUrl = song?.thumbnail,
                            primaryColor = accentPrimary,
                            label = song?.title ?: "",
                        )
                        PlayerArtworkStyle.MONOLITH_MINIMAL -> ArtworkTile(
                            imageUrl = song?.thumbnail,
                            label = song?.title ?: "",
                            modifier = Modifier.size(240.dp),
                            radius = 4.dp,
                            fallbackColor = accentPrimary,
                        )
                    }
                }
                ConfettiBurstOverlay(triggerKey = confettiTick, modifier = Modifier.size(240.dp))
            }

            Spacer(Modifier.weight(0.75f))

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val title = song?.title ?: "Nothing playing"
                        if (language.usesRollingText) {
                            DesignLabMechanicalText(title, style = MaterialTheme.typography.headlineMedium, color = tokens.onBackground)
                        } else {
                            Text(title, style = MaterialTheme.typography.headlineMedium, color = tokens.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(
                            song?.artists?.joinToString(", ") { it.name }.orEmpty().ifBlank { "Select a track" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = tokens.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (language == DesignLanguage.SOMA_UI) {
                            DotMatrixLedEqualizer(isPlaying = isPlaying, columns = 5, rows = 5)
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (isLiked) tokens.primaryContainer else tokens.surfaceHigh)
                                .langPress(onClick = {
                                    onToggleLike()
                                    if (!isLiked) confettiTick++
                                }),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Filled.FavoriteBorder,
                                contentDescription = "Like",
                                tint = if (isLiked) tokens.primary else tokens.onSurface,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SelectedProgressScrubber(style = progressStyle, progressProvider = progressProvider, onProgressChange = onSeek)
                    ElapsedTimeRow(durationMs = durationMs, progressProvider = progressProvider, textColor = tokens.onSurfaceVariant)
                }

                if (language.playerChoreography == PlayerChoreography.BOP_VINYL_KEYCAP) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BopTransportKeycap("PREV", tokens.surface, Modifier.weight(1f), onPrev)
                        BopTransportKeycap(if (isPlaying) "PAUSE" else "PLAY", tokens.primary, Modifier.weight(1.4f), onTogglePlay)
                        BopTransportKeycap("NEXT", tokens.secondaryContainer, Modifier.weight(1f), onNext)
                    }
                } else {
                    val centerW by animateDpAsState(if (isPlaying) 98.dp else 74.dp, motion.fastSpatial(), label = "cW")
                    val centerR by animateDpAsState(if (isPlaying) 22.dp else 38.dp, motion.fastSpatial(), label = "cR")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CirclePlayerButton(MetrolistIcons.Rounded.Shuffle, "Shuffle", active = shuffleOn, onClick = onToggleShuffle)
                        CirclePlayerButton(MetrolistIcons.Rounded.SkipPrevious, "Previous", onClick = onPrev)
                        Box(
                            modifier = Modifier
                                .size(width = centerW, height = 68.dp)
                                .clip(RoundedCornerShape(centerR))
                                .background(tokens.primary)
                                .langPress(onClick = onTogglePlay),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = tokens.onPrimary,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        CirclePlayerButton(MetrolistIcons.Rounded.SkipNext, "Next", onClick = onNext)
                        CirclePlayerButton(
                            if (repeatMode == RepeatMode.ONE) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
                            "Repeat",
                            active = repeatMode != RepeatMode.OFF,
                            onClick = onCycleRepeat,
                        )
                    }
                }
            }

            if (!language.usesFloatingMorphBarOnPlayer) {
                Spacer(Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerUtilityChip("Lyrics", Modifier.weight(1f), onOpenLyrics)
                    PlayerUtilityChip("Cast", Modifier.weight(1f), onOpenCastSheet)
                    PlayerUtilityChip("Queue", Modifier.weight(1f), onOpenQueueSheet)
                    PlayerUtilityChip("Timer", Modifier.weight(1f), onOpenTimerSheet)
                }
            }
        }
    }
}

@Composable
fun DesignLabLyricsScreen(
    song: SongItem?,
    syncedLyrics: List<LyricsEntry>,
    isLoading: Boolean,
    lyricsText: String?,
    positionMsFlow: StateFlow<Long>,
    isPlaying: Boolean,
    backgroundStyle: LyricsBackgroundStyle,
    textStyle: LyricsTextStyle,
    accentPrimary: Color,
    accentSecondary: Color,
    onSeek: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val positionMs by positionMsFlow.collectAsState()
    val validSynced = remember(syncedLyrics) { syncedLyrics.filter { it.text.isNotBlank() } }
    val staticLines = remember(lyricsText) { lyricsText.orEmpty().lines().map { it.trim() }.filter { it.isNotBlank() } }
    val activeIdx = remember(validSynced, positionMs) {
        validSynced.indexOfLast { it.time <= positionMs }.coerceAtLeast(0)
    }

    val listState = rememberLazyListState()
    var manualScrollPaused by remember { mutableStateOf(false) }

    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) manualScrollPaused = true
        }
    }
    LaunchedEffect(manualScrollPaused) {
        if (manualScrollPaused) {
            delay(4000L)
            manualScrollPaused = false
        }
    }
    LaunchedEffect(activeIdx, validSynced.size, manualScrollPaused) {
        if (!manualScrollPaused && validSynced.isNotEmpty() && activeIdx in validSynced.indices) {
            listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
        }
    }

    val useGradientStage = backgroundStyle == LyricsBackgroundStyle.STATIC_GRADIENT || backgroundStyle == LyricsBackgroundStyle.MOTION_GRADIENT
    val litColor = when (textStyle) {
        LyricsTextStyle.MONOCHROME -> if (useGradientStage) Color.White else tokens.onBackground
        LyricsTextStyle.KINETIC_ACCENT -> tokens.primary
        LyricsTextStyle.SHINY_SWEEP -> if (useGradientStage) Color.White else tokens.primary
        LyricsTextStyle.HIGH_CONTRAST -> if (tokens.isDark) Color.White else Color.Black
    }
    val dimColor = if (useGradientStage) Color.White.copy(alpha = 0.34f) else tokens.onSurfaceVariant.copy(alpha = 0.38f)
    val pastColor = if (useGradientStage) Color.White.copy(alpha = 0.24f) else tokens.onSurfaceVariant.copy(alpha = 0.28f)
    val headTextColor = if (useGradientStage) Color.White else tokens.onBackground

    Box(modifier = Modifier.fillMaxSize().background(tokens.background)) {
        when (backgroundStyle) {
            LyricsBackgroundStyle.BOP_DOT_GRID -> DotGridCanvasBackground()
            LyricsBackgroundStyle.SOLID_ACCENT -> Canvas(Modifier.fillMaxSize()) {
                drawRect(color = tokens.primary.copy(alpha = if (tokens.isDark) 0.13f else 0.08f))
            }
            LyricsBackgroundStyle.STATIC_GRADIENT -> StaticAlbumGradientBackground(
                color1 = accentPrimary,
                color2 = accentSecondary,
                baseColor = if (tokens.isDark) Color(0xFF181220) else tokens.background,
                fullBleed = true,
            )
            LyricsBackgroundStyle.MOTION_GRADIENT -> MotionAlbumGradientBackground(
                color1 = accentPrimary,
                color2 = accentSecondary,
                baseColor = if (tokens.isDark) Color(0xFF181220) else tokens.background,
                fullBleed = true,
                isPlaying = isPlaying,
            )
        }

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f).clickable(onClick = onBack),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ArtworkTile(song?.thumbnail, song?.title ?: "Lyrics", Modifier.size(44.dp), radius = 12.dp, fallbackColor = accentPrimary)
                    Column(Modifier.weight(1f)) {
                        Text(song?.title ?: "Lyrics", style = MaterialTheme.typography.titleMedium, color = headTextColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song?.artists?.joinToString(", ") { it.name }.orEmpty(), style = MaterialTheme.typography.bodySmall, color = headTextColor.copy(alpha = 0.72f), maxLines = 1)
                    }
                }
                if (manualScrollPaused && validSynced.isNotEmpty()) {
                    FilledTonalButton(onClick = { manualScrollPaused = false }) { Text("Sync") }
                }
            }

            if (isLoading && validSynced.isEmpty() && staticLines.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = headTextColor)
                        Text("Loading lyrics…", style = MaterialTheme.typography.bodyMedium, color = headTextColor.copy(alpha = 0.78f))
                    }
                }
            } else if (validSynced.isNotEmpty()) {
                val posSec = positionMs / 1000.0
                val listMod = if (backgroundStyle == LyricsBackgroundStyle.BOP_DOT_GRID) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier.fillMaxSize().topBottomFeatherFade(topFraction = 0.08f, bottomFraction = 0.78f)
                }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 26.dp, end = 26.dp, top = 24.dp, bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = listMod,
                ) {
                    itemsIndexed(validSynced, key = { idx, entry -> "${entry.time}_$idx" }) { idx, entry ->
                        val isActive = idx == activeIdx
                        val isPast = idx < activeIdx
                        val words = entry.words
                        val scale by animateFloatAsState(if (isActive) 1.04f else 0.96f, spring(dampingRatio = 1f, stiffness = 360f), label = "lyrScale")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { scaleX = scale; scaleY = scale; transformOrigin = TransformOrigin(0f, 0.5f) }
                                .clickable { onSeek(entry.time) },
                        ) {
                            if (isActive && !words.isNullOrEmpty() && textStyle == LyricsTextStyle.SHINY_SWEEP) {
                                val annotated = buildAnnotatedString {
                                    words.forEach { w ->
                                        val wordFrac = ((posSec - w.startTime) / (w.endTime - w.startTime).coerceAtLeast(0.05)).toFloat().coerceIn(0f, 1f)
                                        val c = lerp(dimColor, litColor, wordFrac)
                                        withStyle(SpanStyle(color = c)) {
                                            append(w.text)
                                            if (w.hasTrailingSpace) append(" ")
                                        }
                                    }
                                }
                                Text(annotated, fontSize = 27.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Text(
                                    text = entry.text,
                                    fontSize = 27.sp,
                                    lineHeight = 34.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isActive -> litColor
                                        isPast -> pastColor
                                        else -> dimColor
                                    },
                                )
                            }
                        }
                    }
                }
            } else if (staticLines.isNotEmpty()) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 26.dp, end = 26.dp, top = 24.dp, bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    itemsIndexed(staticLines, key = { idx, _ -> "st_$idx" }) { _, line ->
                        Text(line, fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold, color = headTextColor)
                    }
                }
            } else {
                Box(Modifier.fillMaxSize().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("No lyrics found for this track", style = MaterialTheme.typography.titleMedium, color = headTextColor.copy(alpha = 0.85f))
                        Text("Synced and plain lyrics aren't available from providers right now.", style = MaterialTheme.typography.bodySmall, color = headTextColor.copy(alpha = 0.62f))
                        FilledTonalButton(onClick = onBack) { Text("Back to player") }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesignLabSongRow(
    index: Int,
    song: SongItem,
    isCurrent: Boolean,
    isLiked: Boolean,
    isOffline: Boolean,
    menuController: ContextMenuDragController,
    onPlay: () -> Unit,
) {
    val language = LocalDesignLanguage.current
    val tokens = LocalLanguageTokens.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var moreOrigin by remember { mutableStateOf(Offset.Zero) }

    LanguageSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = if (isCurrent) tokens.primaryContainer else tokens.surface,
        onClick = onPlay,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (language == DesignLanguage.SOMA_UI) {
                Text(
                    "%02d".format(index),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = if (isCurrent) tokens.primary else tokens.onSurfaceVariant,
                    modifier = Modifier.width(24.dp),
                    textAlign = TextAlign.Center,
                )
            }
            ArtworkTile(song.thumbnail, song.title, Modifier.size(46.dp), radius = 12.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    song.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) tokens.onPrimaryContainer else tokens.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artists.joinToString(", ") { it.name }.ifBlank { "Track" },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isCurrent) tokens.onPrimaryContainer.copy(alpha = 0.78f) else tokens.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .onGloballyPositioned { moreOrigin = it.positionInRoot() }
                    .pointerInput(song.id, isLiked, isOffline) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var held = false
                            val job: Job = scope.launch {
                                delay(220L)
                                held = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuController.open(song, isLiked, isOffline, moreOrigin + down.position, fromLongPress = true)
                            }
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull() ?: break
                                if (!ch.pressed) {
                                    job.cancel()
                                    if (held) {
                                        menuController.endPointer(haptic)
                                    } else {
                                        menuController.open(song, isLiked, isOffline, moreOrigin + down.position, fromLongPress = false)
                                    }
                                    break
                                }
                                if (held) {
                                    ch.consume()
                                    menuController.updatePointer(moreOrigin + ch.position, haptic)
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(MetrolistIcons.Rounded.MoreVert, contentDescription = "More", tint = tokens.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun QuickShortcutPill(label: String, icon: ImageVector, onClick: () -> Unit) {
    val tokens = LocalLanguageTokens.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.surfaceHigh)
            .langPress(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tokens.primary, modifier = Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = tokens.onSurface, maxLines = 1)
    }
}

@Composable
private fun SectionHeader(title: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    val tokens = LocalLanguageTokens.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = tokens.onBackground)
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel, color = tokens.primary) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudioChoiceRow(label: String, options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    val tokens = LocalLanguageTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = tokens.onSurfaceVariant)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            options.forEachIndexed { idx, opt ->
                val active = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) tokens.primaryContainer else tokens.surfaceHigh)
                        .clickable { onSelect(idx) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(opt, fontSize = 12.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium, color = if (active) tokens.onPrimaryContainer else tokens.onSurface)
                }
            }
        }
    }
}

@Composable
private fun StudioSwitchCard(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val tokens = LocalLanguageTokens.current
    Surface(color = tokens.surface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun ElapsedTimeRow(
    durationMs: Long,
    progressProvider: () -> Float,
    textColor: Color,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val tnumStyle = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
        Text(formatDesignLabMs((durationMs * progressProvider()).toLong()), style = tnumStyle, color = textColor)
        Text(formatDesignLabMs(durationMs), style = tnumStyle, color = textColor)
    }
}

@Composable
private fun CirclePlayerButton(icon: ImageVector, contentDescription: String, active: Boolean = false, onClick: () -> Unit) {
    val tokens = LocalLanguageTokens.current
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (active) tokens.primaryContainer else tokens.surfaceHigh)
            .langPress(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = if (active) tokens.primary else tokens.onSurface, modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun BopTransportKeycap(label: String, fill: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tokens = LocalLanguageTokens.current
    Box(modifier = modifier) {
        Box(Modifier.fillMaxWidth().height(54.dp).padding(top = 4.dp).clip(RoundedCornerShape(14.dp)).background(tokens.outline))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(fill)
                .border(2.dp, tokens.outline, RoundedCornerShape(14.dp))
                .langPress(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black), color = Color(0xFF1C1917))
        }
    }
}

@Composable
private fun PlayerUtilityChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val tokens = LocalLanguageTokens.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tokens.surfaceHigh)
            .langPress(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = tokens.onSurface)
    }
}
