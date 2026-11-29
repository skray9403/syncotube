package com.metrolist.android.ui.redesign

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.Chip
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.state.SongLikeState
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.playback.PlaybackUiState
import com.metrolist.shared.viewmodels.HomeViewModel
import com.metrolist.shared.viewmodels.LibraryViewModel
import com.metrolist.shared.viewmodels.SearchViewModel.SearchUiState
import kotlinx.coroutines.flow.distinctUntilChanged

private fun formatMs(ms: Long): String {
    val sec = (ms / 1000L).coerceAtLeast(0L)
    val m = sec / 60L
    val r = sec % 60L
    return "$m:${if (r < 10) "0" else ""}$r"
}

@Composable
fun RedesignHomeScreen(
    homeState: HomeViewModel.HomeUiState,
    currentSongId: String?,
    onScrollChanged: (Boolean) -> Unit,
    onSelectChip: (Chip?) -> Unit,
    onRefresh: () -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    onSongMenuButton: (SongItem, Rect) -> Unit,
    onSongMenuLongPress: (SongItem, Offset) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 80 }
            .distinctUntilChanged()
            .collect { onScrollChanged(it) }
    }

    val quickSongs = remember(homeState.quickPicks, homeState.sections) {
        if (homeState.quickPicks.isNotEmpty()) homeState.quickPicks.take(6)
        else homeState.sections.flatMap { it.items }.filterIsInstance<SongItem>().distinctBy { it.id }.take(6)
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 104.dp, bottom = 196.dp, start = 16.dp, end = 16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (homeState.chips.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp), contentPadding = PaddingValues(vertical = 2.dp)) {
                        item {
                            MorphFilterChip("All", homeState.selectedChip == null) { onSelectChip(null) }
                        }
                        items(homeState.chips) { chip ->
                            MorphFilterChip(chip.title, homeState.selectedChip?.title == chip.title) { onSelectChip(chip) }
                        }
                    }
                }
            }

            if (homeState.isLoading && quickSongs.isEmpty() && homeState.sections.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 72.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            if (quickSongs.isNotEmpty()) {
                item { SectionHeading("Quick picks") }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        quickSongs.forEachIndexed { idx, song ->
                            SegmentedSongRow(
                                song = song,
                                index = idx,
                                count = quickSongs.size,
                                isCurrent = song.id == currentSongId,
                                onPlay = { onPlaySong(song, quickSongs) },
                                onMenuFromButton = { onSongMenuButton(song, it) },
                                onMenuFromLongPress = { onSongMenuLongPress(song, it) },
                            )
                        }
                    }
                }
            }

            items(homeState.sections.filter { it.items.isNotEmpty() }) { section ->
                SectionHeading(section.title)
                val songsOnly = section.items.filterIsInstance<SongItem>()
                if (section.isListStyle && songsOnly.size >= 2) {
                    val rows = songsOnly.take(5)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        rows.forEachIndexed { idx, song ->
                            SegmentedSongRow(
                                song = song,
                                index = idx,
                                count = rows.size,
                                isCurrent = song.id == currentSongId,
                                onPlay = { onPlaySong(song, rows) },
                                onMenuFromButton = { onSongMenuButton(song, it) },
                                onMenuFromLongPress = { onSongMenuLongPress(song, it) },
                            )
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        items(section.items.take(12)) { item ->
                            val isArtist = item is ArtistItem
                            Column(
                                modifier = Modifier
                                    .width(148.dp)
                                    .clickable {
                                        if (item is SongItem) onPlaySong(item, songsOnly.ifEmpty { listOf(item) })
                                        else onOpenItem(item)
                                    },
                            ) {
                                AsyncImage(
                                    model = item.thumbnail,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(148.dp)
                                        .clip(if (isArtist) CircleShape else RoundedCornerShape(18.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sub = when (item) {
                                    is SongItem -> item.artistSummary()
                                    is AlbumItem -> item.artists.joinToString(", ") { it.name }.ifBlank { "Album" }
                                    is ArtistItem -> "Artist"
                                    is PlaylistItem -> "Playlist"
                                    else -> ""
                                }
                                if (sub.isNotEmpty()) {
                                    Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
        TopFeatherScrim(Modifier.align(Alignment.TopCenter))
        FloatingTopBar("Syncotube", onRefresh, onOpenSettings, onOpenAccount, Modifier.align(Alignment.TopCenter))
    }
}

@Composable
fun RedesignLibraryScreen(
    libraryState: LibraryViewModel.LibraryUiState,
    currentSongId: String?,
    onScrollChanged: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    onSongMenuButton: (SongItem, Rect) -> Unit,
    onSongMenuLongPress: (SongItem, Offset) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 80 }
            .distinctUntilChanged()
            .collect { onScrollChanged(it) }
    }

    var filter by remember { mutableStateOf("All") }
    var sortAsc by remember { mutableStateOf(true) }
    var gridCols by remember { mutableStateOf(1) } // 1 = list, 2 = grid2, 3 = grid3

    val filtered = remember(libraryState.items, filter, sortAsc) {
        val base = when (filter) {
            "Songs" -> libraryState.items.filterIsInstance<SongItem>()
            "Playlists" -> libraryState.items.filterIsInstance<PlaylistItem>()
            "Albums" -> libraryState.items.filterIsInstance<AlbumItem>()
            "Artists" -> libraryState.items.filterIsInstance<ArtistItem>()
            else -> libraryState.items
        }
        if (sortAsc) base.sortedBy { it.title.lowercase() } else base.sortedByDescending { it.title.lowercase() }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 104.dp, bottom = 196.dp, start = 16.dp, end = 16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(listOf("All", "Songs", "Playlists", "Albums", "Artists")) { f ->
                        MorphFilterChip(f, filter == f) { filter = f }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MorphFilterChip("Sort: ${if (sortAsc) "A–Z" else "Z–A"}", true) { sortAsc = !sortAsc }
                    MorphFilterChip(when (gridCols) { 1 -> "LIST"; 2 -> "GRID 2"; else -> "GRID 3" }, true) {
                        gridCols = if (gridCols == 3) 1 else gridCols + 1
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            if (libraryState.isLoading && filtered.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 64.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(20.dp),
                    ) {
                        Text("No library items yet. Sign in from Account or play/save music to populate your library.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
            } else if (gridCols == 1) {
                val songsList = filtered.filterIsInstance<SongItem>()
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        filtered.forEachIndexed { idx, item ->
                            if (item is SongItem) {
                                SegmentedSongRow(
                                    song = item, index = idx, count = filtered.size, isCurrent = item.id == currentSongId,
                                    onPlay = { onPlaySong(item, songsList) },
                                    onMenuFromButton = { onSongMenuButton(item, it) },
                                    onMenuFromLongPress = { onSongMenuLongPress(item, it) },
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(segmentedCardShape(idx, filtered.size))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLowest).clickable { onOpenItem(item) }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    AsyncImage(
                                        model = item.thumbnail, contentDescription = item.title, contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(56.dp).clip(if (item is ArtistItem) CircleShape else RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(item.title, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val label = when (item) {
                                            is AlbumItem -> "Album"
                                            is ArtistItem -> "Artist"
                                            is PlaylistItem -> "Playlist"
                                            else -> "Collection"
                                        }
                                        Text(label, fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null)
                                }
                            }
                        }
                    }
                }
            } else {
                val songsList = filtered.filterIsInstance<SongItem>()
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        filtered.chunked(gridCols).forEach { rowItems ->
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                rowItems.forEach { item ->
                                    Column(
                                        Modifier.weight(1f).clickable {
                                            if (item is SongItem) onPlaySong(item, songsList) else onOpenItem(item)
                                        },
                                    ) {
                                        AsyncImage(
                                            model = item.thumbnail, contentDescription = item.title, contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                                                .clip(if (item is ArtistItem) CircleShape else RoundedCornerShape(16.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant),
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(item.title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                repeat(gridCols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
        TopFeatherScrim(Modifier.align(Alignment.TopCenter))
        FloatingTopBar("Library", onRefresh, onOpenSettings, onOpenAccount, Modifier.align(Alignment.TopCenter))
    }
}

@Composable
fun RedesignSearchScreen(
    searchState: SearchUiState,
    currentSongId: String?,
    onPickHistory: (String) -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    onSongMenuButton: (SongItem, Rect) -> Unit,
    onSongMenuLongPress: (SongItem, Offset) -> Unit,
) {
    val q = searchState.query.trim()
    val allResults = remember(searchState.searchSummary, searchState.filteredResults) {
        searchState.filteredResults?.items
            ?: searchState.searchSummary?.summaries?.flatMap { it.items }
            ?: emptyList()
    }
    val songs = allResults.filterIsInstance<SongItem>()

    LazyColumn(
        contentPadding = PaddingValues(top = 64.dp, bottom = 148.dp, start = 16.dp, end = 16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (q.isEmpty()) {
            item { SectionHeading("Recent searches") }
            if (searchState.searchHistory.isEmpty()) {
                item {
                    Text("Type in the floating bar below to search YouTube Music.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        searchState.searchHistory.forEachIndexed { idx, term ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(segmentedCardShape(idx, searchState.searchHistory.size))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest).clickable { onPickHistory(term) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(MetrolistIcons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(term, modifier = Modifier.weight(1f), fontSize = 15.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        } else {
            item { SectionHeading("Results (${allResults.size})") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    allResults.forEachIndexed { idx, item ->
                        if (item is SongItem) {
                            SegmentedSongRow(
                                song = item, index = idx, count = allResults.size, isCurrent = item.id == currentSongId,
                                onPlay = { onPlaySong(item, songs) },
                                onMenuFromButton = { onSongMenuButton(item, it) },
                                onMenuFromLongPress = { onSongMenuLongPress(item, it) },
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(segmentedCardShape(idx, allResults.size))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest).clickable { onOpenItem(item) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                AsyncImage(
                                    model = item.thumbnail, contentDescription = item.title, contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(56.dp).clip(if (item is ArtistItem) CircleShape else RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(item.title, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item::class.simpleName?.removeSuffix("Item") ?: "", fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RedesignCollectionScreen(
    id: String,
    isAlbum: Boolean,
    title: String,
    subtitle: String,
    thumbnail: String?,
    currentSongId: String?,
    onPlaySongs: (List<SongItem>, Int) -> Unit,
    onShuffleSongs: (List<SongItem>) -> Unit,
    onSongMenuButton: (SongItem, Rect) -> Unit,
    onSongMenuLongPress: (SongItem, Offset) -> Unit,
) {
    var songs by remember(id) { mutableStateOf<List<SongItem>>(emptyList()) }
    var loading by remember(id) { mutableStateOf(true) }
    var heroThumb by remember(id) { mutableStateOf(thumbnail) }

    LaunchedEffect(id, isAlbum) {
        loading = true
        runCatching {
            if (isAlbum) {
                val page = GlobalYouTubeRepository.instance.getAlbum(id)
                if (page != null) {
                    songs = page.songs
                    if (heroThumb == null) heroThumb = page.album.thumbnail
                }
            } else {
                val page = GlobalYouTubeRepository.instance.getPlaylistPlaybackPage(id)
                songs = page.sections.values.flatten().filterIsInstance<SongItem>()
            }
        }
        loading = false
    }

    val bg = MaterialTheme.colorScheme.background
    LazyColumn(contentPadding = PaddingValues(bottom = 196.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Box(modifier = Modifier.fillMaxWidth().height(400.dp)) {
                AsyncImage(
                    model = heroThumb, contentDescription = title, contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                )
                Box(modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.28f), 0.26f to Color.Transparent, 0.64f to bg.copy(alpha = 0.38f), 0.88f to bg.copy(alpha = 0.94f), 1f to bg)
                ))
            }
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle.isNotBlank()) Text(subtitle, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    CompactCircleIcon(MetrolistIcons.Filled.Shuffle, "Shuffle", { if (songs.isNotEmpty()) onShuffleSongs(songs) }, background = MaterialTheme.colorScheme.surfaceContainerLowest, sizeDp = 48)
                    Row(
                        modifier = Modifier.height(48.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface)
                            .clickable { if (songs.isNotEmpty()) onPlaySongs(songs, 0) }.padding(horizontal = 28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(MetrolistIcons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.background)
                        Text("Play", color = MaterialTheme.colorScheme.background, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
        if (loading) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        } else {
            item {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    songs.forEachIndexed { idx, song ->
                        SegmentedSongRow(
                            song = song, index = idx, count = songs.size, isCurrent = song.id == currentSongId, trackNumber = idx + 1,
                            onPlay = { onPlaySongs(songs, idx) },
                            onMenuFromButton = { onSongMenuButton(song, it) },
                            onMenuFromLongPress = { onSongMenuLongPress(song, it) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RedesignArtistScreen(
    id: String,
    name: String,
    thumbnail: String?,
    currentSongId: String?,
    onPlaySongs: (List<SongItem>, Int) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    onSongMenuButton: (SongItem, Rect) -> Unit,
    onSongMenuLongPress: (SongItem, Offset) -> Unit,
) {
    var sections by remember(id) { mutableStateOf<Map<String, List<YTItem>>>(emptyMap()) }
    var loading by remember(id) { mutableStateOf(true) }

    LaunchedEffect(id) {
        loading = true
        runCatching { sections = GlobalYouTubeRepository.instance.getArtist(id).sections }
        loading = false
    }

    val topSongs = remember(sections) { sections.values.flatten().filterIsInstance<SongItem>().distinctBy { it.id }.take(8) }
    val bg = MaterialTheme.colorScheme.background

    LazyColumn(contentPadding = PaddingValues(bottom = 196.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Box(modifier = Modifier.fillMaxWidth().height(360.dp)) {
                AsyncImage(model = thumbnail, contentDescription = name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant))
                Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent, 0.62f to bg.copy(alpha = 0.4f), 1f to bg)))
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(name, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.height(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface)
                        .clickable { if (topSongs.isNotEmpty()) onPlaySongs(topSongs, 0) }.padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(MetrolistIcons.Filled.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.background)
                    Spacer(Modifier.width(6.dp))
                    Text("Play top tracks", color = MaterialTheme.colorScheme.background, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (loading) {
            item { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        } else if (topSongs.isNotEmpty()) {
            item {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    SectionHeading("Top tracks")
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        topSongs.forEachIndexed { idx, s ->
                            SegmentedSongRow(
                                song = s, index = idx, count = topSongs.size, isCurrent = s.id == currentSongId, trackNumber = idx + 1,
                                onPlay = { onPlaySongs(topSongs, idx) },
                                onMenuFromButton = { onSongMenuButton(s, it) },
                                onMenuFromLongPress = { onSongMenuLongPress(s, it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun playerBaseFrom(dominant: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(dominant.toArgb(), hsv)
    hsv[1] = (hsv[1] * 0.72f).coerceIn(0.12f, 0.68f)
    hsv[2] = hsv[2].coerceIn(0.14f, 0.26f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

@Composable
fun RedesignPlayerScreen(
    playbackState: PlaybackUiState,
    dominantColor: Color = Color(0xFF1F1B24),
    onCollapseClick: () -> Unit,
    onDragProgress: (Float) -> Unit,
    onDragEnd: (Boolean) -> Unit,
    onSeekMs: (Long) -> Unit,
    onToggleLike: (SongItem) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenCast: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenMenu: (Rect) -> Unit,
) {
    val song = playbackState.currentSong ?: return
    val liked = SongLikeState.isLiked(song.id)
    val duration = playbackState.durationMs.coerceAtLeast(1L)
    val progress = (playbackState.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    val baseColor by animateColorAsState(
        targetValue = playerBaseFrom(dominantColor),
        animationSpec = tween(450),
        label = "playerBase",
    )
    var menuRect by remember { mutableStateOf(Rect.Zero) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(baseColor)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dragAccum = (dragAccum + dragAmount).coerceAtLeast(0f)
                        onDragProgress((dragAccum / 720f).coerceIn(0f, 1f))
                    },
                    onDragEnd = { onDragEnd(dragAccum > 240f); dragAccum = 0f },
                    onDragCancel = { onDragEnd(false); dragAccum = 0f },
                )
            },
    ) {
        // Zero-blur full-bleed feathered artwork
        Box(modifier = Modifier.fillMaxWidth().weight(1.15f)) {
            AsyncImage(
                model = song.thumbnail, contentDescription = song.title, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().background(Color(0xFF2B2632)),
            )
            Box(modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.34f), 0.24f to Color.Transparent, 0.52f to Color.Transparent, 0.86f to baseColor.copy(alpha = 0.92f), 1f to baseColor)
            ))
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.34f)).clickable(onClick = onCollapseClick), contentAlignment = Alignment.Center) {
                    Icon(MetrolistIcons.Rounded.KeyboardArrowDown, contentDescription = "Collapse", tint = Color.White)
                }
                Text(
                    text = song.album?.name ?: "Now Playing", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clip(CircleShape).background(Color.Black.copy(alpha = 0.34f)).padding(horizontal = 15.dp, vertical = 7.dp),
                )
                Box(
                    modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.34f))
                        .onGloballyPositioned { menuRect = it.boundsInRoot() }.clickable { onOpenMenu(menuRect) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MetrolistIcons.Filled.MoreVert, contentDescription = "Player menu", tint = Color.White)
                }
            }
        }

        // Apple Music–spaced lower controls (NO Video button; morphed transport dock sits below)
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 96.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(song.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(3.dp))
                    Text(song.artistSummary(), color = Color.White.copy(alpha = 0.76f), fontSize = 15.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)).clickable { onToggleLike(song) }, contentAlignment = Alignment.Center) {
                    Icon(if (liked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Filled.FavoriteBorder, contentDescription = "Like", tint = if (liked) Color(0xFFFFD9C7) else Color.White, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(24.dp))
            RedesignSlimSlider(progress = progress, onSeek = { p -> onSeekMs((duration * p).toLong()) })
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatMs(playbackState.positionMs), color = Color.White.copy(alpha = 0.70f), fontSize = 12.5.sp)
                Text("-${formatMs((duration - playbackState.positionMs).coerceAtLeast(0L))}", color = Color.White.copy(alpha = 0.70f), fontSize = 12.5.sp)
            }

            Spacer(Modifier.height(34.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RedesignPlayerUtil(MetrolistIcons.Filled.Lyrics, "Lyrics", onOpenLyrics, Modifier.weight(1f))
                RedesignPlayerUtil(MetrolistIcons.Filled.Cast, "Cast", onOpenCast, Modifier.weight(1f))
                RedesignPlayerUtil(MetrolistIcons.AutoMirrored.Filled.QueueMusic, "Queue", onOpenQueue, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RedesignSlimSlider(progress: Float, onSeek: (Float) -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().height(24.dp)
            .pointerInput(Unit) { detectTapGestures { offset -> onSeek((offset.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> change.consume(); onSeek((change.position.x / size.width).coerceIn(0f, 1f)) } },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
            val y = size.height / 2f
            val stroke = 4.5.dp.toPx()
            val thumbR = 6.5.dp.toPx()
            val fillX = (size.width * progress.coerceIn(0f, 1f)).coerceIn(thumbR, size.width - thumbR)
            drawLine(Color.White.copy(alpha = 0.26f), Offset(0f, y), Offset(size.width, y), strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(0f, y), Offset(fillX, y), strokeWidth = stroke, cap = StrokeCap.Round)
            drawCircle(Color.White, radius = thumbR, center = Offset(fillX, y))
        }
    }
}

@Composable
private fun RedesignPlayerUtil(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.height(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.11f)).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = label, tint = Color.White.copy(alpha = 0.90f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(6.dp))
        Text(label, color = Color.White.copy(alpha = 0.90f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun RedesignLyricsScreen(
    playbackState: PlaybackUiState,
    lyrics: List<LyricsEntry>,
    onBack: () -> Unit,
    onSeekMs: (Long) -> Unit,
) {
    val song = playbackState.currentSong
    val pos = playbackState.positionMs
    val activeIdx = remember(lyrics, pos) {
        lyrics.indexOfLast { it.time <= pos }.coerceAtLeast(0)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF473752), Color(0xFF211C28), Color(0xFF131316)))),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = song?.thumbnail, contentDescription = song?.title, contentScale = ContentScale.Crop,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onBack),
            )
            Column(Modifier.weight(1f).clickable(onClick = onBack)) {
                Text(song?.title ?: "Lyrics", color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song?.artistSummary() ?: "", color = Color.White.copy(alpha = 0.72f), fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        if (lyrics.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("No synced lyrics found for this track yet.", color = Color.White.copy(alpha = 0.72f), fontSize = 16.sp)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.fillMaxSize()) {
                itemsIndexed(lyrics) { idx, entry ->
                    val isActive = idx == activeIdx
                    val nextTime = lyrics.getOrNull(idx + 1)?.time ?: (entry.time + 3500L)
                    val span = (nextTime - entry.time).coerceAtLeast(800L)
                    val sweep = if (isActive) ((pos - entry.time).toFloat() / span).coerceIn(0f, 1f) else 0f
                    val alphaVal = when { isActive -> 1f; idx < activeIdx -> 0.24f; else -> 0.38f }
                    val brush = if (isActive) {
                        Brush.horizontalGradient(
                            0f to Color.White,
                            sweep.coerceAtLeast(0.01f) to Color.White,
                            (sweep + 0.12f).coerceAtMost(1f) to Color.White.copy(alpha = 0.35f),
                            1f to Color.White.copy(alpha = 0.35f),
                        )
                    } else null

                    Text(
                        text = entry.text,
                        style = if (brush != null) {
                            TextStyle(brush = brush, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 33.sp, letterSpacing = (-0.5).sp)
                        } else {
                            TextStyle(color = Color.White.copy(alpha = alphaVal), fontSize = 27.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 33.sp, letterSpacing = (-0.5).sp)
                        },
                        modifier = Modifier.fillMaxWidth()
                            .graphicsLayer { scaleX = if (isActive) 1.02f else 0.97f; scaleY = if (isActive) 1.02f else 0.97f }
                            .clickable { onSeekMs(entry.time) },
                    )
                }
            }
        }
    }
}

@Composable
fun RedesignSettingsScreen(
    darkOverride: Boolean?,
    dynamicColor: Boolean,
    onToggleDark: (Boolean) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSwitchToClassicUi: () -> Unit,
    onToast: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var hideVideos by remember { mutableStateOf(Settings.shared.hideVideoSongs) }
    var hidePodcasts by remember { mutableStateOf(Settings.shared.hidePodcasts) }
    val darkNow = darkOverride ?: false

    LazyColumn(contentPadding = PaddingValues(top = 60.dp, bottom = 148.dp, start = 16.dp, end = 16.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(26.dp))
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(MetrolistIcons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                BasicTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (query.isEmpty()) Text("Search Settings", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp)
                        inner()
                    },
                )
            }
        }

        item {
            Text("Appearance & Content", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SettingsSwitchRow("Dark theme", "Toggle dark surface palette", darkNow, 0, 4) { onToggleDark(it) }
                SettingsSwitchRow("Dynamic color (Monet)", "Tint surfaces from Android wallpaper", dynamicColor, 1, 4) { onToggleDynamicColor(it) }
                SettingsSwitchRow("Hide video songs", "Audio-first playback in feeds & search", hideVideos, 2, 4) {
                    hideVideos = it; Settings.shared.hideVideoSongs = it
                }
                SettingsSwitchRow("Hide podcasts", "Keep music feeds focused on tracks", hidePodcasts, 3, 4) {
                    hidePodcasts = it; Settings.shared.hidePodcasts = it
                }
            }
        }

        item {
            Text("Advanced Backend Tools", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, top = 18.dp, bottom = 8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest).clickable(onClick = onSwitchToClassicUi)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFF5B880)), contentAlignment = Alignment.Center) {
                    Icon(MetrolistIcons.Outlined.Tune, contentDescription = null, tint = Color(0xFF161518), modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text("Open Classic Metrolist UI", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Text("Access YouTube Login, Backup/Restore, MetroEQ & full legacy settings", fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null)
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(title: String, sub: String, checked: Boolean, index: Int, count: Int, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(segmentedCardShape(index, count))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest).clickable { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(sub, fontSize = 13.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
