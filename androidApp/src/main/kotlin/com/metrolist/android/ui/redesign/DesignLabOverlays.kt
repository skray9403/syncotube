package com.metrolist.android.ui.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.playback.SleepTimerState
import com.metrolist.shared.ui.icons.MetrolistIcons

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignLabQueueSheet(
    queue: List<SongItem>,
    currentIndex: Int,
    currentSongId: String?,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Up next", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = tokens.onSurface)
                Text("${queue.size} tracks", fontSize = 12.5.sp, color = tokens.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            if (queue.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = tokens.surfaceHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Queue is empty. Play any song to build your queue.",
                        color = tokens.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(tokens.cardRadius),
                    color = tokens.surfaceHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                        itemsIndexed(queue, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
                            val active = idx == currentIndex || (currentIndex < 0 && song.id == currentSongId)
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = tokens.outline.copy(alpha = 0.25f),
                                    modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (active) tokens.primaryContainer else Color.Transparent)
                                    .langPress(onClick = {
                                        onSelectIndex(idx)
                                        onDismiss()
                                    })
                                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AsyncImage(
                                    model = song.thumbnail,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(11.dp)),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        song.title,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) tokens.onPrimaryContainer else tokens.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown artist" },
                                        fontSize = 12.5.sp,
                                        color = if (active) tokens.onPrimaryContainer.copy(alpha = 0.78f) else tokens.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onRemoveIndex(idx) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = MetrolistIcons.Filled.Close,
                                        contentDescription = "Remove from queue",
                                        tint = tokens.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignLabSleepTimerSheet(
    sleepTimerState: SleepTimerState,
    onStartTimer: (Int) -> Unit,
    onEndOfTrack: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sleep timer", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = tokens.onSurface)
                if (sleepTimerState.isActive) {
                    TextButton(onClick = {
                        onCancelTimer()
                        onDismiss()
                    }) {
                        Text("Turn off", color = tokens.primary)
                    }
                }
            }
            if (sleepTimerState.isActive) {
                val status = when {
                    sleepTimerState.stopAfterCurrentSong -> "Stopping at end of current track"
                    sleepTimerState.remainingMs != null -> "Remaining: ${formatDesignLabMs(sleepTimerState.remainingMs!!)}"
                    else -> "Sleep timer active"
                }
                Text(status, color = tokens.primary, style = MaterialTheme.typography.labelLarge)
            }
            val presets = listOf(15, 30, 45, 60)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { mins ->
                    LanguageSurfaceCard(
                        modifier = Modifier.weight(1f),
                        containerColor = tokens.surfaceHigh,
                        onClick = {
                            onStartTimer(mins)
                            onDismiss()
                        },
                    ) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                            Text("${mins}m", style = MaterialTheme.typography.labelLarge, color = tokens.onSurface)
                        }
                    }
                }
            }
            LanguageSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (sleepTimerState.stopAfterCurrentSong) tokens.primaryContainer else tokens.surfaceHigh,
                onClick = {
                    onEndOfTrack()
                    onDismiss()
                },
            ) {
                Box(Modifier.fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                    Text(
                        "End of current track",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (sleepTimerState.stopAfterCurrentSong) tokens.onPrimaryContainer else tokens.onSurface,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignLabAccountSheet(
    accountName: String,
    accountEmail: String,
    accountThumbnail: String?,
    downloadedCount: Int,
    onOpenLogin: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val tokens = LocalLanguageTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val signedIn = accountName.isNotBlank()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Account", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = tokens.onSurface, modifier = Modifier.padding(horizontal = 4.dp))
            LanguageSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = tokens.primaryContainer,
                onClick = {
                    onDismiss()
                    onOpenLogin()
                },
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (!accountThumbnail.isNullOrBlank()) {
                        AsyncImage(
                            model = accountThumbnail,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(44.dp).clip(CircleShape),
                        )
                    } else {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(tokens.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (signedIn) {
                                Text(accountName.first().uppercase(), color = tokens.onPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                            } else {
                                Icon(MetrolistIcons.Filled.Person, contentDescription = null, tint = tokens.onPrimary, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            accountName.ifBlank { "Sign in to YouTube Music" },
                            color = tokens.onPrimaryContainer,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            if (signedIn) accountEmail.ifBlank { "YouTube Music account · Synced" } else "Tap to connect your account",
                            color = tokens.onPrimaryContainer.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LanguageSurfaceCard(modifier = Modifier.weight(1f), containerColor = tokens.surfaceHigh, onClick = { onDismiss(); onOpenHistory() }) {
                    Column(Modifier.padding(12.dp)) {
                        Text("History", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                        Text("Recently played", style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant)
                    }
                }
                LanguageSurfaceCard(modifier = Modifier.weight(1f), containerColor = tokens.surfaceHigh, onClick = { onDismiss(); onOpenDownloads() }) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Downloads", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                        Text("$downloadedCount offline", style = MaterialTheme.typography.bodySmall, color = tokens.onSurfaceVariant)
                    }
                }
            }
            LanguageSurfaceCard(modifier = Modifier.fillMaxWidth(), containerColor = tokens.surfaceHigh, onClick = { onDismiss(); onOpenSettings() }) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Settings & Theme Studio", style = MaterialTheme.typography.titleMedium, color = tokens.onSurface)
                    Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = tokens.onSurfaceVariant)
                }
            }
        }
    }
}
