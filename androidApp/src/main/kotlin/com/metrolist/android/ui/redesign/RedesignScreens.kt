package com.metrolist.android.ui.redesign

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.metrolist.android.BuildConfig
import androidx.compose.material3.TextButton
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AssistChip
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.imageLoader
import com.metrolist.android.playback.DownloadQueueState
import com.metrolist.android.playback.DownloadRequest
import com.metrolist.android.ui.theme.PlayerColorExtractor
import com.metrolist.android.viewmodels.HistoryUiState
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.model.RepeatMode
import com.metrolist.shared.model.ArtistItem
import com.metrolist.shared.model.PlaylistItem
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.YTItem
import com.metrolist.shared.model.isAvailableOffline
import com.metrolist.shared.model.toSongItem
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.playback.PlaybackUiState
import com.metrolist.shared.ui.settings.SettingsPageId
import com.metrolist.shared.viewmodels.HomeViewModel
import com.metrolist.shared.viewmodels.LibraryViewModel
import com.metrolist.shared.viewmodels.SearchViewModel.SearchUiState
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Calendar

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "$m:${if (s < 10) "0" else ""}$s"
}

private fun timeOfDayGreeting(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "GOOD MORNING"
        hour < 17 -> "GOOD AFTERNOON"
        else -> "GOOD EVENING"
    }
}

@Composable
fun FloatingMiniPlayer(
    playbackState: PlaybackUiState,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = playbackState.currentSong ?: return
    val chrome = LocalSyncotubeChrome.current
    val progress = (playbackState.positionMs.toFloat() / playbackState.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = chrome.miniSurface,
        contentColor = chrome.miniOnSurface,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(20.dp))
            .elasticPress(0.985f)
            .clickable(onClick = onOpenPlayer),
    ) {
        Box(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 10.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = song.thumbnail,
                    contentDescription = song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)),
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    MechanicalText(
                        text = song.title,
                        color = chrome.miniOnSurface,
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
                        digits = false,
                        centered = false,
                    )
                    Text(
                        text = song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown artist" },
                        color = chrome.miniOnSurfaceMuted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(10.dp))
                IconButton(
                    onClick = onTogglePlay,
                    modifier = Modifier.size(48.dp).elasticPress(0.968f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.size(48.dp).elasticPress(0.968f),
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = chrome.miniOnSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            // Thin 2dp progress track along bottom edge
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(chrome.miniOnSurface.copy(alpha = 0.10f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
private fun CoordinatedTopHeader(
    kicker: String,
    title: String,
    accountName: String,
    accountThumbnail: String?,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit,
    showDownloads: Boolean = true,
) {
    val chrome = LocalSyncotubeChrome.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = kicker,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
            )
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(
            shape = CircleShape,
            color = chrome.topPillSurface,
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier.height(48.dp).padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopToolbarIcon(MetrolistIcons.Filled.Settings, "Settings", chrome.topPillContent, onOpenSettings)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .elasticPress(0.90f)
                        .clickable(onClick = onOpenAccount),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!accountThumbnail.isNullOrBlank()) {
                            AsyncImage(
                                model = accountThumbnail,
                                contentDescription = "Account",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else if (accountName.isNotBlank()) {
                            Text(
                                text = accountName.first().uppercase(),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.semantics { contentDescription = "Account" },
                            )
                        } else {
                            Icon(
                                imageVector = MetrolistIcons.Filled.Person,
                                contentDescription = "Account",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopToolbarIcon(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(RedesignTokens.touchTargetMin).elasticPress(0.96f),
    ) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(RedesignTokens.iconStandard))
    }
}

@Composable
private fun MorphFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        },
        shape = if (selected) RedesignTokens.shapeFull else RedesignTokens.shapeMedium,
        border = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        modifier = Modifier
            .defaultMinSize(minHeight = RedesignTokens.touchTargetMin)
            .elasticPress(0.96f),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GroupedSongList(
    songs: List<SongItem>,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onSongMenu: (SongItem, Rect) -> Unit,
) {
    val divider = LocalSyncotubeChrome.current.divider
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            songs.forEachIndexed { idx, song ->
                val isCurrent = song.id == currentSongId
                if (idx > 0) {
                    HorizontalDivider(color = divider, modifier = Modifier.padding(start = 72.dp, end = 16.dp))
                }
                var moreBounds by remember { mutableStateOf(Rect.Zero) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .elasticPress(0.98f)
                        .combinedClickable(onClick = { onPlaySong(song, songs) }, onLongClick = { onSongMenu(song, moreBounds) })
                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = song.thumbnail,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val offlineTag = if (song.isAvailableOffline(cachedSongIds)) " · Offline" else ""
                        Text(
                            text = song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown artist" } + offlineTag,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .onGloballyPositioned { moreBounds = it.boundsInRoot() }
                            .elasticPress(0.90f)
                            .clickable { onSongMenu(song, moreBounds) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            MetrolistIcons.Filled.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private val RecommendedSectionKeywords = listOf(
    "quick picks", "recommended", "listen again", "mixed for you", "start radio", "forgotten favorites",
)

internal fun selectRecommendedSongs(sections: List<com.metrolist.shared.model.HomeSection>): List<SongItem> {
    val preferred = sections.firstOrNull { section ->
        section.items.any { it is SongItem } &&
            RecommendedSectionKeywords.any { kw -> section.title.contains(kw, ignoreCase = true) }
    } ?: sections.firstOrNull { it.items.any { item -> item is SongItem } }
    return preferred?.items?.filterIsInstance<SongItem>().orEmpty().distinctBy { it.id }.take(8)
}

@Composable
fun RedesignHomeScreen(
    homeState: HomeViewModel.HomeUiState,
    historyState: HistoryUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    onScrollChanged: (Boolean) -> Unit,
    onToggleChip: (com.metrolist.shared.model.Chip) -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    onSongMenu: (SongItem, Rect) -> Unit,
    onOpenLiked: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit,
    onRetry: () -> Unit = {},
) {
    val listState = rememberLazyListState()
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 64 }
            .distinctUntilChanged()
            .collect(onScrollChanged)
    }

    // Real YouTube Music feed recommendations (explicit shelf match, preserving provider order)
    val recommendedSongs = remember(homeState.sections) { selectRecommendedSongs(homeState.sections) }
    // Real listening history sorted by most recent (deduplicated)
    val recentlyHeardSongs = remember(historyState.uiDisplayedEntries) {
        historyState.uiDisplayedEntries
            .map { it.toSongItem() }
            .distinctBy { it.id }
            .take(8)
    }

    val bottomClearance = if (currentSongId != null) 146.dp else 84.dp
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomClearance, start = 16.dp, end = 16.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
        item(key = "header") {
            CoordinatedTopHeader(
                kicker = timeOfDayGreeting(),
                title = "LiteTune",
                accountName = Settings.shared.accountName,
                accountThumbnail = Settings.shared.accountThumbnail,
                onOpenHistory = onOpenHistory,
                onOpenDownloads = onOpenDownloads,
                onOpenSettings = onOpenSettings,
                onOpenAccount = onOpenAccount,
            )
        }

        // Three stock AssistChip shortcuts: Liked, Downloads, Pinned
        item(key = "quick_shortcuts") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 18.dp),
            ) {
                item(key = "chip_liked") {
                    AssistChip(
                        onClick = onOpenLiked,
                        label = { Text("Liked", style = MaterialTheme.typography.labelLarge) },
                        leadingIcon = { Icon(MetrolistIcons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.defaultMinSize(minHeight = RedesignTokens.touchTargetMin),
                    )
                }
                item(key = "chip_downloads") {
                    AssistChip(
                        onClick = onOpenDownloads,
                        label = { Text("Downloads", style = MaterialTheme.typography.labelLarge) },
                        leadingIcon = { Icon(MetrolistIcons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.defaultMinSize(minHeight = RedesignTokens.touchTargetMin),
                    )
                }
                item(key = "chip_history") {
                    AssistChip(
                        onClick = onOpenHistory,
                        label = { Text("History", style = MaterialTheme.typography.labelLarge) },
                        leadingIcon = { Icon(MetrolistIcons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.defaultMinSize(minHeight = RedesignTokens.touchTargetMin),
                    )
                }
            }
        }

        // Section 1: Recommended (YouTube Music feed)
        item(key = "rec_header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Recommended",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (recommendedSongs.isNotEmpty()) {
                    TextButton(
                        onClick = { onPlaySong(recommendedSongs.first(), recommendedSongs) },
                        modifier = Modifier.defaultMinSize(minHeight = RedesignTokens.touchTargetMin),
                    ) {
                        Text("Play all", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (homeState.isLoading && recommendedSongs.isEmpty()) {
            item(key = "rec_loading") {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (recommendedSongs.isEmpty()) {
            item(key = "rec_empty") {
                ElevatedCard(
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp, pressedElevation = 3.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Unable to load recommendations", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Check your connection to refresh YouTube Music recommendations, or listen to your downloads.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = onRetry, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                                Text("Retry")
                            }
                            TextButton(onClick = onOpenDownloads, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                                Text("Downloads")
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "rec_list") {
                GroupedSongList(recommendedSongs, currentSongId, cachedSongIds, onPlaySong, onSongMenu)
            }
        }

        // Section 2: Recently heard (Real listening history)
        item(key = "recent_header") {
            Spacer(Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Recently heard",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.defaultMinSize(minHeight = RedesignTokens.touchTargetMin),
                ) {
                    Text("More", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (recentlyHeardSongs.isEmpty()) {
            item(key = "recent_empty") {
                ElevatedCard(
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Songs you listen to will appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            item(key = "recent_list") {
                GroupedSongList(recentlyHeardSongs, currentSongId, cachedSongIds, onPlaySong, onSongMenu)
            }
        }
    }
}

@Composable
fun RedesignLibraryScreen(
    libraryState: LibraryViewModel.LibraryUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    onScrollChanged: (Boolean) -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    onSongMenu: (SongItem, Rect) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    val listState = rememberLazyListState()
    var filter by remember { mutableStateOf("All") }
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 64 }
            .distinctUntilChanged()
            .collect(onScrollChanged)
    }

    val songs = remember(libraryState.items) { libraryState.items.filterIsInstance<SongItem>() }
    val offlineCount = remember(songs, cachedSongIds) { songs.count { it.isAvailableOffline(cachedSongIds) } }
    val visibleItems = remember(libraryState.items, filter, cachedSongIds) {
        when (filter) {
            "Songs" -> libraryState.items.filterIsInstance<SongItem>()
            "Albums" -> libraryState.items.filterIsInstance<AlbumItem>()
            "Playlists" -> libraryState.items.filterIsInstance<PlaylistItem>()
            "Artists" -> libraryState.items.filterIsInstance<ArtistItem>()
            "Offline" -> libraryState.items.filterIsInstance<SongItem>().filter { it.isAvailableOffline(cachedSongIds) }
            else -> libraryState.items
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 8.dp, bottom = 196.dp, start = 16.dp, end = 16.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
        item {
            CoordinatedTopHeader(
                kicker = "YOUR COLLECTION",
                title = "Library",
                accountName = Settings.shared.accountName,
                accountThumbnail = Settings.shared.accountThumbnail,
                onOpenHistory = onOpenHistory,
                onOpenDownloads = onOpenDownloads,
                onOpenSettings = onOpenSettings,
                onOpenAccount = onOpenAccount,
                showDownloads = false,
            )
        }
        item {
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LibraryBentoCard(
                    icon = MetrolistIcons.Filled.History,
                    title = "History",
                    subtitle = "Recent plays",
                    onClick = onOpenHistory,
                    modifier = Modifier.weight(1f),
                )
                LibraryBentoCard(
                    icon = MetrolistIcons.Filled.Download,
                    title = "Downloads",
                    subtitle = "$offlineCount offline",
                    onClick = onOpenDownloads,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                items(listOf("All", "Songs", "Albums", "Playlists", "Artists", "Offline")) { chip ->
                    MorphFilterChip(chip, filter == chip) { filter = chip }
                }
            }
        }
        if (visibleItems.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "No items in this view yet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            item {
                GroupedEntityList(
                    items = visibleItems,
                    currentSongId = currentSongId,
                    cachedSongIds = cachedSongIds,
                    onPlaySong = onPlaySong,
                    onOpenItem = onOpenItem,
                    onSongMenu = onSongMenu,
                )
            }
        }
    }
}

@Composable
private fun LibraryBentoCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.elasticPress(0.96f).clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(19.dp))
            }
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun RedesignHistoryScreen(
    historyState: HistoryUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onSongMenu: (SongItem, Rect) -> Unit,
) {
    val songs = remember(historyState.uiDisplayedEntries) {
        historyState.uiDisplayedEntries.map { it.toSongItem() }
    }
    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 196.dp, start = 16.dp, end = 16.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
        item {
            Text("RECENTLY PLAYED", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Text("History", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, modifier = Modifier.padding(bottom = 16.dp))
        }
        if (historyState.isLoading && songs.isEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        } else if (songs.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                    Text("No listening history yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.padding(18.dp))
                }
            }
        } else {
            item {
                GroupedSongList(songs, currentSongId, cachedSongIds, onPlaySong, onSongMenu)
            }
        }
    }
}

@Composable
internal fun RedesignDownloadsScreen(
    libraryState: LibraryViewModel.LibraryUiState,
    cachedSongIds: Set<String>,
    downloadRequests: List<DownloadRequest> = emptyList(),
    currentSongId: String?,
    onPauseDownload: (String) -> Unit = {},
    onResumeDownload: (String) -> Unit = {},
    onCancelDownload: (SongItem) -> Unit = {},
    onRetryDownload: (String) -> Unit = {},
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onSongMenu: (SongItem, Rect) -> Unit,
) {
    val offlineSongs = remember(libraryState.items, cachedSongIds) {
        libraryState.items.filterIsInstance<SongItem>().filter { it.isAvailableOffline(cachedSongIds) }
    }
    val activeTransfers = remember(downloadRequests) {
        downloadRequests.filter {
            it.state == DownloadQueueState.QUEUED ||
                it.state == DownloadQueueState.RUNNING ||
                it.state == DownloadQueueState.PAUSED
        }
    }
    val failedTransfers = remember(downloadRequests) {
        downloadRequests.filter { it.state == DownloadQueueState.FAILED }
    }
    val divider = LocalSyncotubeChrome.current.divider
    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 196.dp, start = 16.dp, end = 16.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
        item {
            Text("${offlineSongs.size} OFFLINE TRACKS", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Text("Downloads", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp, modifier = Modifier.padding(bottom = 16.dp))
        }
        if (activeTransfers.isNotEmpty()) {
            item(key = "active_dl_head") {
                Text("Active transfers", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 8.dp))
            }
            item(key = "active_dl_list") {
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        activeTransfers.forEachIndexed { idx, req ->
                            if (idx > 0) HorizontalDivider(color = divider, modifier = Modifier.padding(start = 72.dp, end = 16.dp))
                            val statusText = when (req.state) {
                                DownloadQueueState.QUEUED -> "Queued"
                                DownloadQueueState.PAUSED -> "Paused"
                                DownloadQueueState.RUNNING -> {
                                    val total = req.totalBytes
                                    if (total != null && total > 0L) {
                                        "Downloading ${(req.downloadedBytes * 100L / total).coerceIn(0L, 100L)}%"
                                    } else {
                                        "Downloading..."
                                    }
                                }
                                else -> ""
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AsyncImage(
                                    model = req.song.thumbnail,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(req.song.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(statusText, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                val isPaused = req.state == DownloadQueueState.PAUSED
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { if (isPaused) onResumeDownload(req.song.id) else onPauseDownload(req.song.id) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isPaused) MetrolistIcons.Filled.PlayArrow else MetrolistIcons.Filled.Pause,
                                        contentDescription = if (isPaused) "Resume download" else "Pause download",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier.size(48.dp).clip(CircleShape).clickable { onCancelDownload(req.song) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(MetrolistIcons.Filled.Close, contentDescription = "Cancel download", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
        if (failedTransfers.isNotEmpty()) {
            item(key = "failed_dl_head") {
                Text("Failed downloads", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 8.dp))
            }
            item(key = "failed_dl_list") {
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        failedTransfers.forEachIndexed { idx, req ->
                            if (idx > 0) HorizontalDivider(color = divider, modifier = Modifier.padding(start = 72.dp, end = 16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AsyncImage(
                                    model = req.song.thumbnail,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(11.dp)),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(req.song.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(req.lastError?.takeIf { it.isNotBlank() } ?: "Download failed", fontSize = 12.sp, color = MaterialTheme.colorScheme.error, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Box(
                                    modifier = Modifier.size(48.dp).clip(CircleShape).clickable { onRetryDownload(req.song.id) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(MetrolistIcons.Filled.Refresh, contentDescription = "Retry download", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
        if (offlineSongs.isEmpty() && activeTransfers.isEmpty() && failedTransfers.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                    Text("No downloaded tracks yet.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.padding(18.dp))
                }
            }
        } else if (offlineSongs.isNotEmpty()) {
            item {
                GroupedSongList(offlineSongs, currentSongId, cachedSongIds, onPlaySong, onSongMenu)
            }
        }
    }
}

@Composable
fun RedesignSearchScreen(
    searchState: SearchUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    onPickHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit = {},
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    onSongMenu: (SongItem, Rect) -> Unit,
) {
    var filter by remember { mutableStateOf("All") }
    val allResults = remember(searchState.searchSummary?.summaries.orEmpty(), searchState.filteredResults) {
        (searchState.filteredResults?.items.orEmpty() +
            searchState.searchSummary?.summaries.orEmpty().flatMap { it.items })
            .distinctBy { it.id }
    }
    val visibleResults = remember(allResults, filter) {
        when (filter) {
            "Songs" -> allResults.filterIsInstance<SongItem>()
            "Albums" -> allResults.filterIsInstance<AlbumItem>()
            "Playlists" -> allResults.filterIsInstance<PlaylistItem>()
            "Artists" -> allResults.filterIsInstance<ArtistItem>()
            else -> allResults
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 196.dp, start = 16.dp, end = 16.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
        item {
            val hasQ = searchState.query.isNotBlank()
            Text(
                if (hasQ) "SEARCH RESULTS" else "DISCOVER",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            )
            Text(
                if (hasQ) "\"${searchState.query.trim()}\"" else "Search",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }

        if (searchState.query.isBlank()) {
            item {
                Text("Recent searches", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(bottom = 10.dp))
                if (searchState.searchHistory.isEmpty()) {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                        Text("Type in the bottom search bar to find songs, albums, or artists.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.padding(18.dp))
                    }
                } else {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            searchState.searchHistory.take(12).forEachIndexed { idx, term ->
                                if (idx > 0) HorizontalDivider(color = LocalSyncotubeChrome.current.divider, modifier = Modifier.padding(start = 64.dp, end = 16.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .elasticPress(0.98f)
                                        .clickable { onPickHistory(term) }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(MetrolistIcons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(18.dp))
                                    }
                                    Text(term, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    Box(
                                        modifier = Modifier.size(48.dp).clip(CircleShape).clickable { onRemoveHistory(term) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(MetrolistIcons.Filled.Close, contentDescription = "Remove search history", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (searchState.isSearching && allResults.isEmpty()) {
            item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                    items(listOf("All", "Songs", "Albums", "Playlists", "Artists")) { chip ->
                        MorphFilterChip(chip, filter == chip) { filter = chip }
                    }
                }
            }
            if (visibleResults.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = Modifier.fillMaxWidth()) {
                        Text("No matching results found.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.padding(18.dp))
                    }
                }
            } else {
                item {
                    GroupedEntityList(visibleResults, currentSongId, cachedSongIds, onPlaySong, onOpenItem, onSongMenu)
                }
            }
        }
    }
}

/**
 * Recomposed v6.2 Now Playing Screen:
 * - Solid #141518 zero-border header pills
 * - Framed 1:1 rounded (24.dp) artwork + Progressive Edge Bleed behind it
 * - Adaptive 2-line track title + fixed 48.dp spring Like button
 * - High-contrast progress slider
 * - Equal-weight borderless Lyrics / Cast / Queue secondary actions (ZERO Video button)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RedesignPlayerScreen(
    playbackState: PlaybackUiState,
    isLiked: Boolean,
    ambientColor: Color,
    onCollapse: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlay: () -> Unit = {},
    onSkipPrev: () -> Unit = {},
    onSkipNext: () -> Unit = {},
    onSeek: (Long) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onCastClick: () -> Unit,
    onMoreClick: (Rect) -> Unit,
    onToggleShuffle: () -> Unit = {},
    onCycleRepeat: () -> Unit = {},
    onOpenAlbum: () -> Unit = {},
) {
    val song = playbackState.currentSong
    val animatedBg by animateColorAsState(ambientColor, RedesignMotion.effectsTween(320), label = "playerAmbient")
    var draggingSeek by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(0f) }
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val currentPos = if (draggingSeek) dragPos.toLong() else playbackState.positionMs.coerceIn(0L, durationMs)
    val sliderVal = (currentPos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    var moreBounds by remember { mutableStateOf(Rect.Zero) }

    Box(modifier = Modifier.fillMaxSize().background(animatedBg)) {
        // Static full-screen softened artwork backdrop (API 31+ static blur + balanced contrast scrim)
        if (song?.thumbnail != null) {
            AsyncImage(
                model = song.thumbnail,
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(26.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                        } else Modifier
                    ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to animatedBg.copy(alpha = 0.36f),
                        0.42f to animatedBg.copy(alpha = 0.32f),
                        0.66f to animatedBg.copy(alpha = 0.86f),
                        1.0f to animatedBg.copy(alpha = 0.98f),
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Minimal top affordance (prioritizes artwork)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                IconButton(
                    onClick = onCollapse,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        MetrolistIcons.Rounded.KeyboardArrowDown,
                        contentDescription = "Minimize player",
                        tint = Color.White.copy(alpha = 0.88f),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            // Recognizable 300x300dp Foreground Artwork anchored over the ambient backdrop (Section 5)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    shadowElevation = 10.dp,
                    modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(1f),
                ) {
                    AsyncImage(
                        model = song?.thumbnail,
                        contentDescription = song?.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Track Info + Scrubber + Central Transport + Secondary Row
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f).clickable(enabled = song?.album?.id != null, onClick = onOpenAlbum)) {
                        MechanicalText(
                            text = song?.title ?: "Nothing playing",
                            color = Color.White,
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, lineHeight = 30.sp),
                            digits = false,
                            centered = false,
                        )
                        Spacer(Modifier.height(2.dp))
                        MechanicalText(
                            text = song?.artists?.joinToString(", ") { it.name }.orEmpty().ifBlank { "Select a track" },
                            color = Color.White.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp),
                            digits = false,
                            centered = false,
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onToggleLike,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = if (isLiked) Color(0xFFFF9BC0) else Color.White,
                        ),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = if (isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Filled.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike" else "Like",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    FilledTonalIconButton(
                        onClick = { onMoreClick(moreBounds) },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.size(48.dp).onGloballyPositioned { moreBounds = it.boundsInRoot() },
                    ) {
                        Icon(MetrolistIcons.Filled.MoreVert, contentDescription = "More options", modifier = Modifier.size(22.dp))
                    }
                }

                // Stock Material 3 Slider + MechanicalText elapsed / remaining timestamps
                Column {
                    val sliderState = remember { SliderState(value = sliderVal, trackRange = 0f..1f) }
                    LaunchedEffect(sliderVal, draggingSeek) {
                        if (!draggingSeek) sliderState.value = sliderVal
                    }
                    Slider(
                        state = sliderState,
                        onValueChange = { newVal ->
                            draggingSeek = true
                            sliderState.value = newVal
                            dragPos = newVal * durationMs
                        },
                        onValueChangeFinished = {
                            draggingSeek = false
                            onSeek(dragPos.toLong())
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = Color.White,
                            inactiveTrackColor = Color.White.copy(alpha = 0.26f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        MechanicalText(
                            text = formatMs(currentPos),
                            color = Color.White.copy(alpha = 0.80f),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
                            digits = true,
                            minWidth = 44.dp,
                        )
                        MechanicalText(
                            text = "-${formatMs((durationMs - currentPos).coerceAtLeast(0L))}",
                            color = Color.White.copy(alpha = 0.80f),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp),
                            digits = true,
                            minWidth = 44.dp,
                        )
                    }
                }

                // Central Primary Transport Controls (Previous / Play-Pause / Next — dock is hidden while Player is open)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onSkipPrev, modifier = Modifier.size(64.dp)) {
                        Icon(MetrolistIcons.Rounded.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(42.dp))
                    }
                    IconButton(onClick = onTogglePlay, modifier = Modifier.size(80.dp)) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(54.dp),
                        )
                    }
                    IconButton(onClick = onSkipNext, modifier = Modifier.size(64.dp)) {
                        Icon(MetrolistIcons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(42.dp))
                    }
                }

                // Secondary utility row: Shuffle, Lyrics, Cast, Queue, Repeat (all 48dp targets)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.size(48.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(
                                MetrolistIcons.Filled.Shuffle,
                                contentDescription = if (playbackState.isShuffled) "Shuffle on" else "Shuffle off",
                                tint = if (playbackState.isShuffled) Color.White else Color.White.copy(alpha = 0.58f),
                                modifier = Modifier.size(22.dp),
                            )
                            if (playbackState.isShuffled) {
                                Box(Modifier.size(4.dp).clip(CircleShape).background(Color.White))
                            }
                        }
                    }
                    IconButton(onClick = onOpenLyrics, modifier = Modifier.size(48.dp)) {
                        Icon(MetrolistIcons.Filled.Lyrics, contentDescription = "Lyrics", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = onCastClick, modifier = Modifier.size(48.dp)) {
                        Icon(MetrolistIcons.Filled.Cast, contentDescription = "Cast", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(24.dp))
                    }
                    IconButton(onClick = onOpenQueue, modifier = Modifier.size(48.dp)) {
                        Icon(MetrolistIcons.AutoMirrored.Filled.QueueMusic, contentDescription = "Queue", tint = Color.White.copy(alpha = 0.88f), modifier = Modifier.size(24.dp))
                    }
                    val repeatIcon = if (playbackState.repeatMode == RepeatMode.ONE) MetrolistIcons.Filled.RepeatOne else MetrolistIcons.Filled.Repeat
                    val repeatActive = playbackState.repeatMode != RepeatMode.OFF
                    IconButton(onClick = onCycleRepeat, modifier = Modifier.size(48.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(
                                repeatIcon,
                                contentDescription = "Repeat mode",
                                tint = if (repeatActive) Color.White else Color.White.copy(alpha = 0.58f),
                                modifier = Modifier.size(22.dp),
                            )
                            if (repeatActive) {
                                Box(Modifier.size(4.dp).clip(CircleShape).background(Color.White))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RedesignLyricsScreen(
    playbackState: PlaybackUiState,
    isLiked: Boolean = false,
    syncedLyrics: List<LyricsEntry>,
    isLoading: Boolean,
    lyricsText: String?,
    ambientColor: Color,
    onToggleLike: () -> Unit = {},
    onMoreClick: (Rect) -> Unit = {},
    onSeek: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val song = playbackState.currentSong
    val validSynced = remember(syncedLyrics) { syncedLyrics.filter { it.text.isNotBlank() } }
    val staticLines = remember(lyricsText) {
        lyricsText.orEmpty().lines().map { it.trim() }.filter { it.isNotBlank() }
    }
    val activeIdx = remember(validSynced, playbackState.positionMs) {
        validSynced.indexOfLast { it.time <= playbackState.positionMs }.coerceAtLeast(0)
    }
    val listState = rememberLazyListState()
    var manualScrollPaused by remember { mutableStateOf(false) }
    var moreBounds by remember { mutableStateOf(Rect.Zero) }
    // Only deliberate user DragInteraction pauses auto-follow; programmatic animateScrollToItem never does
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                manualScrollPaused = true
            }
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

    Box(modifier = Modifier.fillMaxSize().background(ambientColor)) {
        // Shared full-screen ambient artwork backdrop (matches Player seamlessly, NO dock or mini-player)
        if (song?.thumbnail != null) {
            AsyncImage(
                model = song.thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(20.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                        } else Modifier
                    ),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to ambientColor.copy(alpha = 0.72f),
                        0.5f to ambientColor.copy(alpha = 0.68f),
                        1.0f to ambientColor.copy(alpha = 0.82f),
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Sticky compact track header (tap artwork/title returns to Player)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onBack)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = song?.thumbnail,
                        contentDescription = "Return to player",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(song?.title ?: "Lyrics", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(song?.artists?.joinToString(", ") { it.name }.orEmpty(), color = Color.White.copy(alpha = 0.74f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (manualScrollPaused && validSynced.isNotEmpty()) {
                    FilledTonalButton(onClick = { manualScrollPaused = false }, modifier = Modifier.defaultMinSize(minHeight = RedesignTokens.touchTargetMin)) {
                        Text("Sync", style = MaterialTheme.typography.labelLarge)
                    }
                }
                FilledTonalIconButton(
                    onClick = onToggleLike,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = if (isLiked) Color(0xFFFF9BC0) else Color.White,
                    ),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(if (isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Filled.FavoriteBorder, contentDescription = if (isLiked) "Unlike" else "Like", modifier = Modifier.size(20.dp))
                }
                FilledTonalIconButton(
                    onClick = { onMoreClick(moreBounds) },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.size(48.dp).onGloballyPositioned { moreBounds = it.boundsInRoot() },
                ) {
                    Icon(MetrolistIcons.Filled.MoreVert, contentDescription = "More", modifier = Modifier.size(20.dp))
                }
            }

            if (isLoading && validSynced.isEmpty() && staticLines.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            } else if (validSynced.isNotEmpty()) {
                val posSec = playbackState.positionMs / 1000.0
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 24.dp, bottom = 64.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(validSynced.size, key = { idx -> "${validSynced[idx].time}_$idx" }) { idx ->
                        val entry = validSynced[idx]
                        val isActive = idx == activeIdx
                        val words = entry.words
                        if (isActive && !words.isNullOrEmpty()) {
                            val annotated = buildAnnotatedString {
                                words.forEach { w ->
                                    val wordFrac = ((posSec - w.startTime) / (w.endTime - w.startTime).coerceAtLeast(0.05)).toFloat().coerceIn(0f, 1f)
                                    val c = lerp(Color.White.copy(alpha = 0.36f), Color.White, wordFrac)
                                    withStyle(SpanStyle(color = c)) {
                                        append(w.text)
                                        if (w.hasTrailingSpace) append(" ")
                                    }
                                }
                            }
                            Text(
                                text = annotated,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 32.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSeek(entry.time) }
                                    .padding(vertical = 4.dp),
                            )
                        } else {
                            Text(
                                text = entry.text,
                                color = if (isActive) Color.White else Color.White.copy(alpha = 0.34f),
                                fontSize = if (isActive) 24.sp else 21.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                lineHeight = if (isActive) 32.sp else 29.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSeek(entry.time) }
                                    .padding(vertical = 4.dp),
                            )
                        }
                    }
                }
            } else if (staticLines.isNotEmpty()) {
                LazyColumn(
                    contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 24.dp, bottom = 64.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(staticLines) { line ->
                        Text(line, color = Color.White.copy(alpha = 0.86f), fontSize = 21.sp, fontWeight = FontWeight.Medium, lineHeight = 29.sp)
                    }
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No lyrics available for this track.", color = Color.White.copy(alpha = 0.65f), fontSize = 16.sp)
                }
            }
        }
    }
}

private data class SettingsCategoryItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val pageId: SettingsPageId,
)

/**
 * Clean, user-facing Settings root screen (ZERO "Classic UI" button, ZERO dev copy, 2-line subtitles).
 * Tapping any category opens the real native 35-page SettingsScreen directly at that SettingsPageId!
 */
internal fun filterSettingsGroups(
    groups: List<Pair<String, List<Pair<String, String>>>>,
    query: String,
): List<Pair<String, List<Pair<String, String>>>> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return groups
    return groups.mapNotNull { (heading, items) ->
        val matched = items.filter { (t, s) -> t.lowercase().contains(q) || s.lowercase().contains(q) }
        if (matched.isNotEmpty()) heading to matched else null
    }
}

@Composable
fun RedesignSettingsRootScreen(
    searchQuery: String = "",
    onOpenLogin: () -> Unit,
    onOpenNativeSettings: (SettingsPageId, String) -> Unit,
) {
    val query = searchQuery
    val allGroups = remember {
        listOf(
            "Experience" to listOf(
                SettingsCategoryItem("Appearance", "Theme, Pure Black, dynamic color & fonts", MetrolistIcons.Outlined.Tune, SettingsPageId.APPEARANCE),
                SettingsCategoryItem("Playback & audio", "Equalizer, normalization, silence skip & queue", MetrolistIcons.Outlined.Equalizer, SettingsPageId.PLAYER),
                SettingsCategoryItem("Lyrics", "Synced providers, AI translation & romanization", MetrolistIcons.Filled.Lyrics, SettingsPageId.LYRICS),
            ),
            "Content & privacy" to listOf(
                SettingsCategoryItem("Content & filters", "Region, explicit filter & hidden items", MetrolistIcons.Filled.Search, SettingsPageId.CONTENT),
                SettingsCategoryItem("Privacy", "Listening history, search history & telemetry", MetrolistIcons.Filled.Settings, SettingsPageId.PRIVACY),
                SettingsCategoryItem("Storage & cache", "Offline downloads & audio cache limits", MetrolistIcons.Filled.Download, SettingsPageId.STORAGE),
                SettingsCategoryItem("Backup & restore", "Export & restore database backups", MetrolistIcons.Filled.History, SettingsPageId.BACKUP_RESTORE),
            ),
            "Devices & integrations" to listOf(
                SettingsCategoryItem("Connected devices", "Cast, NectarCast & Android Auto", MetrolistIcons.Filled.Cast, SettingsPageId.DEVICE_CONNECT),
                SettingsCategoryItem("Listen Together", "Synced group listening sessions", MetrolistIcons.Filled.Groups, SettingsPageId.LISTEN_TOGETHER),
                SettingsCategoryItem("Last.fm & scrobbling", "Scrobble listening history & integrations", MetrolistIcons.Filled.Link, SettingsPageId.LAST_FM),
            ),
            "System & app" to listOf(
                SettingsCategoryItem("Supported links", "Open YouTube & YouTube Music URLs", MetrolistIcons.Filled.Link, SettingsPageId.SUPPORTED_LINKS),
                *(if (BuildConfig.UPDATER_ENABLED) arrayOf(SettingsCategoryItem("Updates", "Check for updates & release changelog", MetrolistIcons.Filled.Refresh, SettingsPageId.UPDATES)) else emptyArray()),
                SettingsCategoryItem("About & DevTools", "Version info, licenses & playback benchmark", MetrolistIcons.Filled.Info, SettingsPageId.ABOUT),
            ),
        )
    }
    val q = query.trim().lowercase()
    val filteredGroups = remember(q) {
        allGroups.mapNotNull { (heading, items) ->
            val matched = if (q.isEmpty()) items else items.filter { it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
            if (matched.isNotEmpty()) heading to matched else null
        }
    }
    val accountName = Settings.shared.accountName
    val accountEmail = Settings.shared.accountEmail
    val accountThumb = Settings.shared.accountThumbnail

    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 136.dp, start = 16.dp, end = 16.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
        item(key = "settings_heading") {
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Settings",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 36.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 44.sp,
                modifier = Modifier.padding(bottom = 20.dp),
            )
        }

        item(key = "account") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth().elasticPress(0.98f).clickable(onClick = onOpenLogin),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (!accountThumb.isNullOrBlank()) {
                        AsyncImage(
                            model = accountThumb,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(44.dp).clip(CircleShape),
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (accountName.isNotBlank()) {
                                Text(accountName.first().uppercase(), color = MaterialTheme.colorScheme.onPrimary, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                            } else {
                                Icon(MetrolistIcons.Filled.Person, contentDescription = "Signed out account", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            accountName.ifBlank { "Sign in to YouTube Music" },
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (accountName.isNotBlank()) accountEmail.ifBlank { "YouTube Music account · Synced" } else "Sync your library & recommendations",
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Spacer(Modifier.height(20.dp))
        }

        if (filteredGroups.isEmpty()) {
            item(key = "no_settings") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "No matching settings found.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            filteredGroups.forEach { (heading, items) ->
                item(key = "grp_$heading") {
                    SettingsGroupBlock(heading, items, onOpenNativeSettings)
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupBlock(
    heading: String,
    items: List<SettingsCategoryItem>,
    onOpen: (SettingsPageId, String) -> Unit,
) {
    val divider = LocalSyncotubeChrome.current.divider
    Column {
        Text(
            text = heading,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                items.forEachIndexed { idx, item ->
                    if (idx > 0) HorizontalDivider(color = divider, modifier = Modifier.padding(start = 64.dp, end = 16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .elasticPress(0.98f)
                            .clickable { onOpen(item.pageId, item.title) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(item.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(19.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(item.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                item.subtitle,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun RedesignSimpleDetailScreen(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    songs: List<SongItem>,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onSongMenu: (SongItem, Rect) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(top = 14.dp, bottom = 176.dp, start = 16.dp, end = 16.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(20.dp)),
                )
                Column(Modifier.weight(1f)) {
                    Text(title, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (subtitle.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (songs.isNotEmpty()) {
            item {
                GroupedSongList(songs, currentSongId, cachedSongIds, onPlaySong, onSongMenu)
            }
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GroupedEntityList(
    items: List<YTItem>,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    onSongMenu: (SongItem, Rect) -> Unit,
) {
    val divider = LocalSyncotubeChrome.current.divider
    val allSongs = remember(items) { items.filterIsInstance<SongItem>() }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            items.forEachIndexed { idx, item ->
                val isCurrent = item is SongItem && item.id == currentSongId
                if (idx > 0) {
                    HorizontalDivider(color = divider, modifier = Modifier.padding(start = 72.dp, end = 16.dp))
                }
                var moreBounds by remember { mutableStateOf(Rect.Zero) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isCurrent) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                        .elasticPress(0.98f)
                        .combinedClickable(
                            onClick = {
                                if (item is SongItem) onPlaySong(item, allSongs.ifEmpty { listOf(item) })
                                else onOpenItem(item)
                            },
                            onLongClick = {
                                if (item is SongItem) onSongMenu(item, moreBounds)
                            },
                        )
                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = item.thumbnail,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(if (item is ArtistItem) CircleShape else RoundedCornerShape(12.dp)),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sub = when (item) {
                            is SongItem -> {
                                val off = if (item.isAvailableOffline(cachedSongIds)) " · Offline" else ""
                                item.artists.joinToString(", ") { it.name }.ifBlank { "Unknown artist" } + off
                            }
                            is AlbumItem -> item.artists.joinToString(", ") { it.name }.ifBlank { "Album" }
                            is PlaylistItem -> item.author ?: "Playlist"
                            is ArtistItem -> "Artist"
                            else -> ""
                        }
                        Text(
                            text = sub,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (item is SongItem) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .onGloballyPositioned { moreBounds = it.boundsInRoot() }
                                .elasticPress(0.90f)
                                .clickable { onSongMenu(item, moreBounds) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                MetrolistIcons.Filled.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else {
                        Icon(
                            MetrolistIcons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                    }
                }
            }
        }
    }
}
