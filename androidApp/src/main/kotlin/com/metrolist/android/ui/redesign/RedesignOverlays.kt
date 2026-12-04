@file:OptIn(ExperimentalMaterial3Api::class)

package com.metrolist.android.ui.redesign

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlin.math.roundToInt

data class RedesignMenuAction(
    val label: String,
    val icon: ImageVector,
    val dividerBefore: Boolean = false,
    val onClick: () -> Unit,
)

data class RedesignContextMenuRequest(
    val title: String,
    val anchor: Rect,
    val forceDarkSurface: Boolean = false,
    val actions: List<RedesignMenuAction>,
)

enum class RedesignSheet { None, Queue, Account, Cast }

/**
 * Theme-matched, zero-border grouped context menu with 48.dp touch targets.
 * Uses dark tonal surface (#1F2228) over the dark Player/Lyrics and theme surface elsewhere.
 */
@Composable
fun RedesignContextMenuOverlay(
    request: RedesignContextMenuRequest?,
    onDismiss: () -> Unit,
) {
    val density = LocalDensity.current
    AnimatedVisibility(
        visible = request != null,
        enter = fadeIn(RedesignMotion.effectsTween(120)),
        exit = fadeOut(RedesignMotion.effectsTween(110)),
    ) {
        val req = request ?: return@AnimatedVisibility
        val bgColor = if (req.forceDarkSurface) Color(0xFF1F2228) else MaterialTheme.colorScheme.surfaceContainerLowest
        val fgColor = if (req.forceDarkSurface) Color(0xFFF3F4F8) else MaterialTheme.colorScheme.onSurface
        val subColor = if (req.forceDarkSurface) Color(0xFFA1A7B5) else MaterialTheme.colorScheme.onSurfaceVariant
        val divColor = if (req.forceDarkSurface) Color.White.copy(alpha = 0.09f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.20f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        ) {
            val menuW = 232.dp
            val menuWPx = with(density) { menuW.toPx() }
            val maxWPx = with(density) { maxWidth.toPx() }
            val maxHPx = with(density) { maxHeight.toPx() }
            val estHPx = with(density) { (44 + req.actions.size * 48).dp.toPx() }

            val xPx = (req.anchor.right - menuWPx).coerceIn(with(density) { 14.dp.toPx() }, maxWPx - menuWPx - with(density) { 14.dp.toPx() })
            val openAbove = req.anchor.bottom + estHPx > maxHPx - with(density) { 96.dp.toPx() }
            val yPx = if (openAbove) {
                (req.anchor.top - estHPx - with(density) { 8.dp.toPx() }).coerceAtLeast(with(density) { 56.dp.toPx() })
            } else {
                (req.anchor.bottom + with(density) { 6.dp.toPx() }).coerceAtMost(maxHPx - estHPx - with(density) { 20.dp.toPx() })
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = bgColor,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .semantics { paneTitle = req.title }
                    .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                    .width(menuW)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(Modifier.padding(6.dp)) {
                    Text(
                        text = req.title,
                        color = subColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                    req.actions.forEach { act ->
                        if (act.dividerBefore) {
                            HorizontalDivider(
                                color = divColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .elasticPress(0.97f)
                                .clickable {
                                    onDismiss()
                                    act.onClick()
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(act.icon, contentDescription = null, tint = fgColor, modifier = Modifier.size(19.dp))
                            Text(
                                text = act.label,
                                color = fgColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RedesignQueueSheet(
    queue: List<SongItem>,
    currentIndex: Int,
    currentSongId: String?,
    onSelectIndex: (Int) -> Unit,
    onRemoveIndex: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
                Text("Up next", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text("${queue.size} tracks", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(10.dp))
            if (queue.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        "Queue is empty. Play any song to build your queue.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        itemsIndexed(queue, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
                            val active = idx == currentIndex || (currentIndex < 0 && song.id == currentSongId)
                            if (idx > 0) {
                                HorizontalDivider(
                                    color = LocalSyncotubeChrome.current.divider,
                                    modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (active) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
                                    .elasticPress(0.98f)
                                    .clickable {
                                        onSelectIndex(idx)
                                        onDismiss()
                                    }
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
                                    Text(song.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown artist" },
                                        fontSize = 12.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
fun RedesignAccountSheet(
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val signedIn = accountName.isNotBlank()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                "Account",
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(10.dp))

            // Account identity card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .elasticPress(0.98f)
                    .clickable {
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
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (signedIn) {
                                Text(
                                    text = accountName.first().uppercase(),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                )
                            } else {
                                Icon(
                                    imageVector = MetrolistIcons.Filled.Person,
                                    contentDescription = "Signed out account",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = accountName.ifBlank { "Sign in to YouTube Music" },
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (signedIn) {
                                accountEmail.ifBlank { "YouTube Music account · Synced" }
                            } else {
                                "Sync playlists, likes & listening history"
                            },
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }

            Spacer(Modifier.height(14.dp))

            // Single cohesive grouped destinations list (zero white-on-white card nesting!)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    AccountSheetRow(
                        icon = MetrolistIcons.Filled.History,
                        title = "Listening history",
                        subtitle = "Recently played tracks & sessions",
                        onClick = { onDismiss(); onOpenHistory() },
                    )
                    HorizontalDivider(color = LocalSyncotubeChrome.current.divider, modifier = Modifier.padding(start = 64.dp, end = 16.dp))
                    AccountSheetRow(
                        icon = MetrolistIcons.Filled.Download,
                        title = "Offline downloads",
                        subtitle = if (downloadedCount > 0) "$downloadedCount songs ready offline" else "Manage offline tracks",
                        onClick = { onDismiss(); onOpenDownloads() },
                    )
                    HorizontalDivider(color = LocalSyncotubeChrome.current.divider, modifier = Modifier.padding(start = 64.dp, end = 16.dp))
                    AccountSheetRow(
                        icon = MetrolistIcons.Filled.Settings,
                        title = "Manage settings",
                        subtitle = "Audio, appearance, downloads & privacy",
                        onClick = { onDismiss(); onOpenSettings() },
                    )
                }
            }
        }
    }
}

@Composable
private fun AccountSheetRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .elasticPress(0.98f)
            .clickable(onClick = onClick)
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
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(19.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
