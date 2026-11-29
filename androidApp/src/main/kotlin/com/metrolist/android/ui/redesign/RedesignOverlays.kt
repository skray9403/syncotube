package com.metrolist.android.ui.redesign

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.playback.PlaybackUiState
import kotlin.math.roundToInt

@Composable
fun RedesignContextMenuOverlay(
    request: RedesignContextMenuRequest?,
    onDismiss: () -> Unit,
) {
    if (request == null) return

    var openSubIndex by remember(request) { mutableStateOf<Int?>(null) }
    val density = LocalDensity.current
    val parentScale by animateFloatAsState(if (openSubIndex != null) 0.96f else 1f, RedesignMotion.microSpring(), label = "parentScale")
    val parentAlpha by animateFloatAsState(if (openSubIndex != null) 0.58f else 1f, RedesignMotion.microSpring(), label = "parentAlpha")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.14f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
    ) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val menuW = with(density) { 232.dp.toPx() }
        val estH = with(density) { (44 + request.entries.size * 44).dp.toPx() }
        val pad = with(density) { 12.dp.toPx() }
        val topSafe = with(density) { 52.dp.toPx() }
        val botSafe = with(density) { 28.dp.toPx() }

        val (xPx, yPx) = remember(request, screenW, screenH) {
            when {
                request.tapPosition != null -> {
                    val tx = request.tapPosition.x
                    val ty = request.tapPosition.y
                    val lx = (tx - menuW * 0.5f).coerceIn(pad, (screenW - menuW - pad).coerceAtLeast(pad))
                    val flipUp = ty + estH + pad > screenH - botSafe
                    val ly = if (flipUp) (ty - estH - 8f).coerceAtLeast(topSafe) else (ty + 8f).coerceAtLeast(topSafe)
                    lx to ly
                }
                request.anchorRect != null -> {
                    val r = request.anchorRect
                    val alignRight = r.right > screenW * 0.5f
                    val lx = if (alignRight) {
                        (r.right - menuW).coerceIn(pad, (screenW - menuW - pad).coerceAtLeast(pad))
                    } else {
                        r.left.coerceIn(pad, (screenW - menuW - pad).coerceAtLeast(pad))
                    }
                    val flipUp = r.bottom + estH + 8f > screenH - botSafe
                    val ly = if (flipUp) (r.top - estH - 8f).coerceAtLeast(topSafe) else (r.bottom + 8f).coerceAtLeast(topSafe)
                    lx to ly
                }
                else -> (screenW - menuW - pad) to topSafe
            }
        }

        val cardBg = MaterialTheme.colorScheme.surfaceContainerLowest
        val border = MaterialTheme.colorScheme.outlineVariant

        Column(
            modifier = Modifier
                .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                .width(232.dp)
                .graphicsLayer { scaleX = parentScale; scaleY = parentScale; alpha = parentAlpha }
                .shadow(18.dp, RoundedCornerShape(22.dp), clip = false)
                .clip(RoundedCornerShape(22.dp))
                .background(cardBg)
                .border(BorderStroke(1.dp, border), RoundedCornerShape(22.dp))
                .padding(vertical = 6.dp),
        ) {
            Text(
                text = request.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            request.entries.forEachIndexed { idx, entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (entry.subItems.isNotEmpty()) openSubIndex = idx
                            else { onDismiss(); entry.onClick() }
                        }
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = entry.label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (entry.danger) Color(0xFFD93025) else MaterialTheme.colorScheme.onSurface,
                    )
                    if (entry.subItems.isNotEmpty()) {
                        Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        val subIdx = openSubIndex
        if (subIdx != null) {
            val parentEntry = request.entries[subIdx]
            val subY = (yPx + with(density) { (36 + subIdx * 42).dp.toPx() }).coerceAtMost(screenH - with(density) { 210.dp.toPx() })
            val subX = (xPx - with(density) { 14.dp.toPx() }).coerceIn(pad, (screenW - menuW - pad).coerceAtLeast(pad))

            Column(
                modifier = Modifier
                    .offset { IntOffset(subX.roundToInt(), subY.roundToInt()) }
                    .width(232.dp)
                    .shadow(24.dp, RoundedCornerShape(22.dp), clip = false)
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBg)
                    .border(BorderStroke(1.dp, border), RoundedCornerShape(22.dp))
                    .padding(vertical = 6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { openSubIndex = null }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(parentEntry.label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Icon(MetrolistIcons.Rounded.KeyboardArrowDown, contentDescription = "Close submenu", modifier = Modifier.size(18.dp))
                }
                HorizontalDivider(color = border)
                parentEntry.subItems.forEach { (label, action) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onDismiss(); action() }.padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RedesignModalSheets(
    sheet: RedesignSheet,
    playbackState: PlaybackUiState,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchToClassicUi: () -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onToast: (String) -> Unit,
) {
    if (sheet == RedesignSheet.None) return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            when (sheet) {
                RedesignSheet.Account -> {
                    val rows = listOf(
                        Triple("Settings", "Theme, audio quality, lyrics & privacy") { onDismiss(); onOpenSettings() },
                        Triple("Classic Metrolist UI", "Switch to full legacy screens (Login, Backup, MetroEQ)") { onDismiss(); onSwitchToClassicUi() },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(segmentedCardShape(0, rows.size + 1))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                            Icon(MetrolistIcons.Filled.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                        Column {
                            Text("Syncotube Account", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text("Connected to YouTube Music backend", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    rows.forEachIndexed { idx, (title, sub, action) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(segmentedCardShape(idx + 1, rows.size + 1))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest).clickable(onClick = action)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(sub, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null)
                        }
                    }
                }
                RedesignSheet.Cast -> {
                    Text("Play media on", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                    Text("Cast & Audio Output", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
                    val devices = playbackState.castDevices
                    if (devices.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(18.dp),
                        ) {
                            Text("Playing on this device. No external Cast devices discovered on LAN.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        devices.forEachIndexed { idx, dev ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(segmentedCardShape(idx, devices.size))
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                    .clickable { onDismiss(); onToast("Cast: ${dev.name}") }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(dev.name, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                                Icon(MetrolistIcons.Filled.Cast, contentDescription = null)
                            }
                        }
                    }
                }
                RedesignSheet.Queue -> {
                    Text("Up next (${playbackState.queue.size})", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp))
                    Spacer(Modifier.height(6.dp))
                    if (playbackState.queue.isEmpty()) {
                        Text("Queue is empty — tap any song to play.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(380.dp)) {
                            itemsIndexed(playbackState.queue) { idx, song ->
                                SegmentedSongRow(
                                    song = song,
                                    index = idx,
                                    count = playbackState.queue.size,
                                    isCurrent = idx == playbackState.currentQueueIndex,
                                    onPlay = { onPlayQueueIndex(idx); onDismiss() },
                                    onMenuFromButton = {},
                                    onMenuFromLongPress = {},
                                )
                            }
                        }
                    }
                }
                RedesignSheet.None -> Unit
            }
        }
    }
}
