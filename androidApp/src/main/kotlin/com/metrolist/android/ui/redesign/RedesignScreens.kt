package com.metrolist.android.ui.redesign

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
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
) {
    val song = playbackState.currentSong ?: return
    val chrome = LocalSyncotubeChrome.current
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val playRadius by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 12.dp else 21.dp,
        animationSpec = RedesignMotion.spatialSpring(),
        label = "miniPlayRadius",
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = chrome.miniSurface,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .elasticPress(0.978f)
            .clickable(onClick = onOpenPlayer),
    ) {
        Box(Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AsyncImage(
                    model = song.thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(42.dp).clip(RoundedCornerShape(11.dp)),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        color = chrome.miniOnSurface,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown artist" },
                        color = chrome.miniOnSurfaceMuted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .elasticPress(0.90f)
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(playRadius))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .elasticPress(0.90f)
                        .clickable(onClick = onSkipNext),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = chrome.miniOnSurface,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(chrome.divider),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.5.dp)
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
@Composable
fun RedesignHomeScreen(
    homeState: HomeViewModel.HomeUiState,
    currentSongId: String?,
    cachedSongIds: Set<String>,
    onScrollChanged: (Boolean) -> Unit,
    onToggleChip: (com.metrolist.shared.model.Chip) -> Unit,
    onPlaySong: (SongItem, List<SongItem>) -> Unit,
    onOpenItem: (YTItem) -> Unit,
    onSongMenu: (SongItem, Rect) -> Unit,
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

    val allSections = homeState.sections
    val quickPickSongs = remember(allSections) {
        allSections.firstOrNull { it.items.any { item -> item is SongItem } }
            ?.items?.filterIsInstance<SongItem>().orEmpty()
    }
    val speedDialSongs = remember(quickPickSongs) { quickPickSongs.take(6) }
    val remainingQuickPicks = remember(quickPickSongs) {
        if (quickPickSongs.size > 6) quickPickSongs.drop(6).take(4) else quickPickSongs.take(4)
    }
    val firstSectionTitle = remember(allSections) {
        allSections.firstOrNull { it.items.any { item -> item is SongItem } }?.title
    }
    val otherSections = remember(allSections, firstSectionTitle) {
        allSections.filter { it.title != firstSectionTitle && it.items.isNotEmpty() }.take(1)
    }
    val moodChips = remember(homeState.chips) {
        homeState.chips.filterNot { it.title.equals("Podcasts", ignoreCase = true) }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 8.dp, bottom = 196.dp, start = 16.dp, end = 16.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
    ) {
        item(key = "header") {
            CoordinatedTopHeader(
                kicker = timeOfDayGreeting(),
                title = "Syncotube",
                accountName = Settings.shared.accountName,
                accountThumbnail = Settings.shared.accountThumbnail,
                onOpenHistory = onOpenHistory,
                onOpenDownloads = onOpenDownloads,
                onOpenSettings = onOpenSettings,
                onOpenAccount = onOpenAccount,
            )
        }

        if (moodChips.isNotEmpty()) {
            item(key = "chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 18.dp),
                ) {
                    items(moodChips, key = { it.title }) { chip ->
                        MorphFilterChip(
                            label = chip.title,
                            selected = homeState.selectedChip == chip,
                            onClick = { onToggleChip(chip) },
                        )
                    }
                }
            }
        }

        if (homeState.isLoading && allSections.isEmpty()) {
            item(key = "loading") {
                Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (!homeState.isLoading && allSections.isEmpty()) {
            item(key = "offline_empty") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Unable to load Home", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Check your connection to refresh recommendations, or play your downloaded tracks offline.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.5.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f).height(48.dp).clickable(onClick = onRetry),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("Retry", color = MaterialTheme.colorScheme.onPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.weight(1f).height(48.dp).clickable(onClick = onOpenDownloads),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("Downloads", color = MaterialTheme.colorScheme.onSecondaryContainer, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3x2 Speed Dial Hero Grid with 2-line clamped titles
        if (speedDialSongs.isNotEmpty()) {
            item(key = "speed_dial_head") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text("Speed dial", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp)
                }
            }
            item(key = "speed_dial_grid") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    speedDialSongs.chunked(3).forEach { rowItems ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowItems.forEach { song ->
                                var tileBounds by remember { mutableStateOf(Rect.Zero) }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .onGloballyPositioned { tileBounds = it.boundsInRoot() }
                                        .elasticPress(0.95f)
                                        .combinedClickable(
                                            onClick = { onPlaySong(song, speedDialSongs) },
                                            onLongClick = { onSongMenu(song, tileBounds) },
                                        ),
                                ) {
                                    AsyncImage(
                                        model = song.thumbnail,
                                        contentDescription = song.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    0f to Color.Transparent,
                                                    0.48f to Color.Black.copy(alpha = 0.16f),
                                                    1f to Color.Black.copy(alpha = 0.80f),
                                                ),
                                            )
                                            .padding(8.dp),
                                        contentAlignment = Alignment.BottomStart,
                                    ) {
                                        Text(
                                            text = song.title,
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 14.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }

        // Single deduplicated Quick Picks grouped tonal list
        if (remainingQuickPicks.isNotEmpty()) {
            item(key = "qp_head") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = "Quick picks",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                    )
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPlaySong(remainingQuickPicks.first(), remainingQuickPicks) }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Play all",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            item(key = "qp_list") {
                GroupedSongList(
                    songs = remainingQuickPicks,
                    currentSongId = currentSongId,
                    cachedSongIds = cachedSongIds,
                    onPlaySong = onPlaySong,
                    onSongMenu = onSongMenu,
                )
                Spacer(Modifier.height(24.dp))
            }
        }

        // Editorial Horizontal Shelves (Made for you, Albums, Mixes)
        otherSections.forEach { section ->
            item(key = "sec_${section.title}") {
                Text(
                    text = section.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(section.items.take(8), key = { "${section.title}_${it.id}" }) { item ->
                        Column(
                            modifier = Modifier
                                .width(144.dp)
                                .elasticPress(0.96f)
                                .clickable {
                                    if (item is SongItem) onPlaySong(item, section.items.filterIsInstance<SongItem>())
                                    else onOpenItem(item)
                                },
                        ) {
                            AsyncImage(
                                model = item.thumbnail,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(144.dp)
                                    .clip(if (item is ArtistItem) CircleShape else RoundedCornerShape(18.dp)),
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = item.title,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val sub = when (item) {
                                is SongItem -> item.artists.joinToString(", ") { it.name }
                                is AlbumItem -> item.artists.joinToString(", ") { it.name }
                                is PlaylistItem -> item.author ?: "Playlist"
                                is ArtistItem -> "Artist"
                                else -> ""
                            }
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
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
    val chrome = LocalSyncotubeChrome.current

    var draggingSeek by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(0f) }
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val currentPos = if (draggingSeek) dragPos.toLong() else playbackState.positionMs.coerceIn(0L, durationMs)
    val sliderVal = (currentPos.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    var moreBounds by remember { mutableStateOf(Rect.Zero) }

    Box(modifier = Modifier.fillMaxSize().background(animatedBg)) {
        // Progressive Edge Bleed Layer (Android 12+ RenderEffect blur masked vertically into ambient base)
        if (song?.thumbnail != null) {
            AsyncImage(
                model = song.thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(480.dp)
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(48.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                        } else Modifier,
                    )
                    .graphicsLayer {
                        alpha = 0.58f
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black,
                                0.45f to Color.Black.copy(alpha = 0.78f),
                                1f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = 96.dp),
        ) {
            // Solid zero-border top pills (Google Photos 1000103312.png style)
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(chrome.mediaPillSurface)
                        .elasticPress(0.90f)
                        .clickable(onClick = onCollapse),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MetrolistIcons.Rounded.KeyboardArrowDown, contentDescription = "Minimize", tint = chrome.mediaPillContent, modifier = Modifier.size(24.dp))
                }
                Box(
                    modifier = Modifier
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(chrome.mediaPillSurface)
                            .elasticPress(0.95f)
                            .clickable(enabled = song?.album?.id != null, onClick = onOpenAlbum)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = song?.album?.name?.takeIf { it.isNotBlank() } ?: "Now Playing",
                            color = chrome.mediaPillContent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(chrome.mediaPillSurface)
                        .onGloballyPositioned { moreBounds = it.boundsInRoot() }
                        .elasticPress(0.90f)
                        .clickable { onMoreClick(moreBounds) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MetrolistIcons.Filled.MoreVert, contentDescription = "Track options", tint = chrome.mediaPillContent, modifier = Modifier.size(20.dp))
                }
            }

            // Framed 1:1 Hero Album Artwork
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RedesignTokens.shapeExtraLarge,
                    color = Color.White.copy(alpha = 0.06f),
                    shadowElevation = 0.dp,
                    modifier = Modifier.widthIn(max = 352.dp).fillMaxWidth().aspectRatio(1f),
                ) {
                    AsyncImage(
                        model = song?.thumbnail,
                        contentDescription = song?.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Track Info (Adaptive 2-line title + fixed 48.dp Like button)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = song?.title ?: "Nothing playing",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 26.sp,
                            letterSpacing = (-0.4).sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = song?.artists?.joinToString(", ") { it.name }.orEmpty().ifBlank { "Select a track" },
                            color = Color.White.copy(alpha = 0.74f),
                            fontSize = 14.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isLiked) Color(0xFFFF8AB4).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.12f))
                            .elasticPress(0.88f)
                            .clickable(onClick = onToggleLike),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isLiked) MetrolistIcons.Filled.Favorite else MetrolistIcons.Filled.FavoriteBorder,
                            contentDescription = if (isLiked) "Unlike" else "Like",
                            tint = if (isLiked) Color(0xFFFF9BC0) else Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                // High-contrast Scrubber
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
                            inactiveTrackColor = Color.White.copy(alpha = 0.24f),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(formatMs(currentPos), color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("-${formatMs((durationMs - currentPos).coerceAtLeast(0L))}", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Equal-weight borderless secondary actions (NO heavy outlined capsules, ZERO Video button)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (playbackState.isShuffled) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                            .elasticPress(0.90f)
                            .clickable(onClick = onToggleShuffle),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(
                                MetrolistIcons.Filled.Shuffle,
                                contentDescription = if (playbackState.isShuffled) "Shuffle on" else "Shuffle off",
                                tint = if (playbackState.isShuffled) Color.White else Color.White.copy(alpha = 0.62f),
                                modifier = Modifier.size(20.dp),
                            )
                            if (playbackState.isShuffled) {
                                Box(Modifier.size(4.dp).clip(CircleShape).background(Color.White))
                            }
                        }
                    }
                    PlayerSecondaryAction(MetrolistIcons.Filled.Lyrics, "Lyrics", onOpenLyrics, Modifier.weight(1f))
                    PlayerSecondaryAction(MetrolistIcons.Filled.Cast, "Cast", onCastClick, Modifier.weight(1f))
                    PlayerSecondaryAction(MetrolistIcons.AutoMirrored.Filled.QueueMusic, "Queue", onOpenQueue, Modifier.weight(1f))
                    val repeatIcon = if (playbackState.repeatMode == RepeatMode.ONE) MetrolistIcons.Filled.RepeatOne else MetrolistIcons.Filled.Repeat
                    val repeatActive = playbackState.repeatMode != RepeatMode.OFF
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (repeatActive) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                            .elasticPress(0.90f)
                            .clickable(onClick = onCycleRepeat),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Icon(
                                repeatIcon,
                                contentDescription = "Repeat mode",
                                tint = if (repeatActive) Color.White else Color.White.copy(alpha = 0.62f),
                                modifier = Modifier.size(20.dp),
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
private fun PlayerSecondaryAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .elasticPress(0.94f)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.90f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, color = Color.White.copy(alpha = 0.90f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun RedesignLyricsScreen(
    playbackState: PlaybackUiState,
    syncedLyrics: List<LyricsEntry>,
    isLoading: Boolean,
    lyricsText: String?,
    ambientColor: Color,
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
    val isUserScrolling = listState.isScrollInProgress
    LaunchedEffect(isUserScrolling) {
        if (isUserScrolling) {
            manualScrollPaused = true
        } else if (manualScrollPaused) {
            delay(4000L)
            manualScrollPaused = false
        }
    }
    LaunchedEffect(activeIdx, validSynced.size, manualScrollPaused) {
        if (!manualScrollPaused && validSynced.isNotEmpty() && activeIdx in validSynced.indices) {
            listState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
        }
    }
    val chrome = LocalSyncotubeChrome.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ambientColor)
            .statusBarsPadding()
            .padding(horizontal = RedesignTokens.space6, vertical = RedesignTokens.space3),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = RedesignTokens.space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RedesignTokens.space3),
        ) {
            FilledTonalIconButton(
                onClick = onBack,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = chrome.mediaPillSurface,
                    contentColor = chrome.mediaPillContent,
                ),
                modifier = Modifier.size(RedesignTokens.touchTargetMin).elasticPress(0.96f),
            ) {
                Icon(MetrolistIcons.Rounded.KeyboardArrowDown, contentDescription = "Back")
            }
            AsyncImage(
                model = song?.thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
            )
            Column(Modifier.weight(1f)) {
                Text(song?.title ?: "Lyrics", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song?.artists?.joinToString(", ") { it.name }.orEmpty(), color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (manualScrollPaused && validSynced.isNotEmpty()) {
                FilledTonalButton(
                    onClick = { manualScrollPaused = false },
                    modifier = Modifier.height(38.dp).elasticPress(0.96f),
                ) {
                    Text("Sync", style = MaterialTheme.typography.labelLarge)
                }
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
                contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(validSynced.size, key = { idx -> "${validSynced[idx].time}_$idx" }) { idx ->
                    val entry = validSynced[idx]
                    val isActive = idx == activeIdx
                    val words = entry.words
                    if (isActive && !words.isNullOrEmpty()) {
                        val annotated = buildAnnotatedString {
                            words.forEach { w ->
                                val activeWordColor = when {
                                    posSec >= w.endTime -> Color.White
                                    posSec >= w.startTime -> Color.White
                                    else -> Color.White.copy(alpha = 0.42f)
                                }
                                withStyle(SpanStyle(color = activeWordColor)) {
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
                                .heightIn(min = RedesignTokens.touchTargetMin)
                                .clip(RedesignTokens.shapeMedium)
                                .clickable { onSeek(entry.time) }
                                .padding(vertical = 4.dp),
                        )
                    } else {
                        Text(
                            text = entry.text,
                            color = if (isActive) Color.White else Color.White.copy(alpha = 0.45f),
                            fontSize = if (isActive) 24.sp else 21.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                            lineHeight = if (isActive) 32.sp else 28.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = RedesignTokens.touchTargetMin)
                                .clip(RedesignTokens.shapeMedium)
                                .clickable { onSeek(entry.time) }
                                .padding(vertical = 4.dp),
                        )
                    }
                }
            }
        } else if (staticLines.isNotEmpty()) {
            LazyColumn(
                contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(staticLines) { line ->
                    Text(
                        text = line,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 28.sp,
                    )
                }
            }
        } else {
            Box(Modifier.fillMaxSize().padding(bottom = 96.dp), contentAlignment = Alignment.Center) {
                Text("No lyrics available for this track.", color = Color.White.copy(alpha = 0.65f), fontSize = 16.sp)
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
@Composable
fun RedesignSettingsRootScreen(
    onOpenLogin: () -> Unit,
    onOpenNativeSettings: (SettingsPageId, String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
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
                SettingsCategoryItem("Updates", "Check for updates & release changelog", MetrolistIcons.Filled.Refresh, SettingsPageId.UPDATES),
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
        item(key = "search") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(MetrolistIcons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        if (query.isEmpty()) Text("Search settings", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        inner()
                    },
                    modifier = Modifier.weight(1f),
                )
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).clickable { query = "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(MetrolistIcons.Filled.Close, contentDescription = "Clear settings search", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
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
