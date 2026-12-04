package com.metrolist.shared.ui.expressive

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ContextMenuAction(
    val label: String,
    val onClick: () -> Unit,
)

/**
 * Anchored Floating Context Menu with quick-action grid, dimmed parent card
 * when opening the "Add to Playlist" submenu, and M3 Expressive corners.
 */
@Composable
fun AnchoredContextMenuOverlay(
    visible: Boolean,
    title: String,
    subtitle: String,
    quickActions: List<ContextMenuAction>,
    rows: List<ContextMenuAction>,
    playlists: List<ContextMenuAction>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    var showPlaylistSubmenu by remember { mutableStateOf(false) }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color(0x6B000000))
                .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Box {
            // Parent Card (dims & blurs when submenu is open)
            Surface(
                modifier =
                    Modifier
                        .width(240.dp)
                        .alpha(if (showPlaylistSubmenu) 0.4f else 1f)
                        .then(if (showPlaylistSubmenu) Modifier.blur(1.dp) else Modifier)
                        .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF231D21),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x1FFFFFFF)),
                shadowElevation = 20.dp,
            ) {
                Column {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(title, color = LiteTuneTokens.DockText, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(subtitle, color = LiteTuneTokens.DockMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    HorizontalDivider(color = Color(0x14FFFFFF))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        quickActions.take(4).forEach { act ->
                            Box(
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0x0DFFFFFF))
                                        .clickable {
                                            onDismiss()
                                            act.onClick()
                                        }.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(act.label, color = LiteTuneTokens.DockText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    HorizontalDivider(color = Color(0x14FFFFFF))
                    rows.forEach { row ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clickable {
                                        if (row.label == "Add to Playlist") {
                                            showPlaylistSubmenu = true
                                        } else {
                                            onDismiss()
                                            row.onClick()
                                        }
                                    }.padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(row.label, color = LiteTuneTokens.DockText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            if (row.label == "Add to Playlist") {
                                Text("›", color = LiteTuneTokens.DockMuted, fontSize = 16.sp)
                            }
                        }
                    }
                }
            }

            // Submenu Card
            if (showPlaylistSubmenu) {
                Surface(
                    modifier = Modifier.width(240.dp).padding(top = 90.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF2D252A),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x4DF4C4D4)),
                    shadowElevation = 24.dp,
                ) {
                    Column {
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clickable { showPlaylistSubmenu = false }
                                    .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Add to Playlist", color = LiteTuneTokens.DockAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("⌄", color = LiteTuneTokens.DockAccent, fontSize = 14.sp)
                        }
                        HorizontalDivider(color = Color(0x14FFFFFF))
                        playlists.forEach { pl ->
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .clickable {
                                            showPlaylistSubmenu = false
                                            onDismiss()
                                            pl.onClick()
                                        }.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(pl.label, color = LiteTuneTokens.DockText, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
