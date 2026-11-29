package com.metrolist.android.ui.redesign

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings as AndroidSettings
import android.view.Window
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.ui.icons.MetrolistIcons
import androidx.core.view.WindowCompat

object RedesignMotion {
    fun <T> microSpring(): SpringSpec<T> = spring(dampingRatio = 0.82f, stiffness = 900f)
    fun <T> spatialSpring(): SpringSpec<T> = spring(dampingRatio = 0.76f, stiffness = 420f)
    fun dockDpSpring(): SpringSpec<Dp> = spring(dampingRatio = 0.95f, stiffness = 920f)
    val EmphasizedDecelerate = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
}

sealed interface RedesignRoute {
    data object Home : RedesignRoute
    data object Library : RedesignRoute
    data object Search : RedesignRoute
    data class Album(val id: String, val title: String, val subtitle: String, val thumbnail: String?) : RedesignRoute
    data class Playlist(val id: String, val title: String, val thumbnail: String?) : RedesignRoute
    data class Artist(val id: String, val name: String, val thumbnail: String?) : RedesignRoute
    data object Player : RedesignRoute
    data object Lyrics : RedesignRoute
    data object Settings : RedesignRoute
    data class SettingsSub(val sectionId: String, val title: String) : RedesignRoute
}

enum class RedesignSheet { None, Account, Cast, Queue }

data class RedesignContextMenuEntry(
    val label: String,
    val danger: Boolean = false,
    val subItems: List<Pair<String, () -> Unit>> = emptyList(),
    val onClick: () -> Unit = {},
)

data class RedesignContextMenuRequest(
    val title: String,
    val entries: List<RedesignContextMenuEntry>,
    val anchorRect: Rect? = null,
    val tapPosition: Offset? = null,
)

private val LightRedesignScheme = lightColorScheme(
    primary = Color(0xFF6D4C3D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF3DDD1),
    onPrimaryContainer = Color(0xFF28170F),
    secondaryContainer = Color(0xFFE7DFD8),
    onSecondaryContainer = Color(0xFF231B17),
    background = Color(0xFFF3F0EB),
    onBackground = Color(0xFF1B1B1F),
    surface = Color(0xFFF3F0EB),
    onSurface = Color(0xFF1B1B1F),
    surfaceVariant = Color(0xFFEAE5DF),
    onSurfaceVariant = Color(0xFF5D5956),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F0EB),
    surfaceContainer = Color(0xFFECE8E2),
    surfaceContainerHigh = Color(0xFFE6E1DA),
    outlineVariant = Color(0x181B1B1F),
)

private val DarkRedesignScheme = darkColorScheme(
    primary = Color(0xFFE2BEAE),
    onPrimary = Color(0xFF3E2419),
    primaryContainer = Color(0xFF47332A),
    onPrimaryContainer = Color(0xFFFFEDE4),
    secondaryContainer = Color(0xFF343038),
    onSecondaryContainer = Color(0xFFF3EFF6),
    background = Color(0xFF121215),
    onBackground = Color(0xFFF2F0F4),
    surface = Color(0xFF121215),
    onSurface = Color(0xFFF2F0F4),
    surfaceVariant = Color(0xFF26252B),
    onSurfaceVariant = Color(0xFFACA8B2),
    surfaceContainerLowest = Color(0xFF1D1C22),
    surfaceContainerLow = Color(0xFF121215),
    surfaceContainer = Color(0xFF242228),
    surfaceContainerHigh = Color(0xFF2C2A32),
    outlineVariant = Color(0x18FFFFFF),
)

private fun Context.findActivityWindow(): Window? =
    when (this) {
        is Activity -> window
        is ContextWrapper -> if (baseContext === this) null else baseContext.findActivityWindow()
        else -> null
    }

@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    fun readScaleDisabled(): Boolean =
        runCatching {
            AndroidSettings.Global.getFloat(
                context.contentResolver,
                AndroidSettings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)

    val reduced = remember(context) { mutableStateOf(readScaleDisabled()) }
    DisposableEffect(context) {
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    reduced.value = readScaleDisabled()
                }
            }
        val uri = AndroidSettings.Global.getUriFor(AndroidSettings.Global.ANIMATOR_DURATION_SCALE)
        context.contentResolver.registerContentObserver(uri, false, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return reduced.value
}

@Composable
fun RedesignTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    useLightSystemBarIcons: Boolean = darkTheme,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val window = remember(context) { context.findActivityWindow() }
    val scheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val base = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            if (darkTheme) {
                base.copy(
                    background = Color(0xFF121215),
                    surface = Color(0xFF121215),
                    surfaceContainerLowest = Color(0xFF1D1C22),
                    surfaceContainer = Color(0xFF242228),
                )
            } else {
                base.copy(
                    background = base.surfaceContainerLow,
                    surface = base.surfaceContainerLow,
                    surfaceContainerLowest = Color(0xFFFFFFFF),
                )
            }
        }
        darkTheme -> DarkRedesignScheme
        else -> LightRedesignScheme
    }

    SideEffect {
        window?.let {
            val controller = WindowCompat.getInsetsController(it, view)
            controller.isAppearanceLightStatusBars = !useLightSystemBarIcons
            controller.isAppearanceLightNavigationBars = !useLightSystemBarIcons
        }
    }

    MaterialTheme(colorScheme = scheme, content = content)
}

fun formatDurationSeconds(sec: Long?): String {
    if (sec == null || sec <= 0L) return ""
    val m = sec / 60
    val r = sec % 60
    return "$m:${if (r < 10) "0" else ""}$r"
}

fun SongItem.artistSummary(): String =
    artists.joinToString(", ") { it.name }.ifBlank { "YouTube Music" }

@Composable
fun TopFeatherScrim(modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier.fillMaxWidth().height(112.dp).background(
            Brush.verticalGradient(0f to bg, 0.5f to bg.copy(alpha = 0.92f), 0.82f to bg.copy(alpha = 0.36f), 1f to Color.Transparent)
        )
    )
}

@Composable
fun BottomFeatherScrim(modifier: Modifier = Modifier) {
    val bg = MaterialTheme.colorScheme.background
    Box(
        modifier = modifier.fillMaxWidth().height(176.dp).background(
            Brush.verticalGradient(0f to Color.Transparent, 0.28f to bg.copy(alpha = 0.45f), 0.60f to bg.copy(alpha = 0.94f), 1f to bg)
        )
    )
}

@Composable
fun FloatingTopBar(
    title: String,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
    onAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillBg = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.95f)
    val border = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.height(44.dp).shadow(6.dp, CircleShape, clip = false).clip(CircleShape)
                .background(pillBg).border(BorderStroke(1.dp, border), CircleShape).padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
        }

        Row(
            modifier = Modifier.height(44.dp).shadow(6.dp, CircleShape, clip = false).clip(CircleShape)
                .background(pillBg).border(BorderStroke(1.dp, border), CircleShape).padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            CompactCircleIcon(MetrolistIcons.Filled.Refresh, "Refresh", onRefresh, expandTouchTarget = false)
            CompactCircleIcon(MetrolistIcons.Filled.Settings, "Settings", onSettings, expandTouchTarget = false)
            Box(
                modifier = Modifier.padding(start = 2.dp).size(32.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary).clickable(onClick = onAccount),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MetrolistIcons.Filled.Person, contentDescription = "Account", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun CompactCircleIcon(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    background: Color = Color.Transparent,
    sizeDp: Int = 36,
    modifier: Modifier = Modifier,
    expandTouchTarget: Boolean = true,
) {
    Box(
        modifier = modifier
            .then(if (expandTouchTarget) Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp) else Modifier)
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun MorphFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val radius by animateDpAsState(if (selected) 20.dp else 11.dp, RedesignMotion.microSpring(), label = "chipRad")
    val bg = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest
    val fg = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(radius))
            .background(bg)
            .then(if (!selected) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(radius)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = fg, fontSize = 13.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
fun SectionHeading(title: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 12.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(MetrolistIcons.Filled.ChevronRight, contentDescription = null, modifier = Modifier.size(22.dp))
        }
    }
}

fun segmentedCardShape(index: Int, count: Int): RoundedCornerShape {
    val outer = 24.dp
    val inner = 4.dp
    return when {
        count <= 1 -> RoundedCornerShape(outer)
        index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
        index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
        else -> RoundedCornerShape(inner)
    }
}

@Composable
fun SegmentedSongRow(
    song: SongItem,
    index: Int,
    count: Int,
    isCurrent: Boolean,
    trackNumber: Int? = null,
    onPlay: () -> Unit,
    onMenuFromButton: (Rect) -> Unit,
    onMenuFromLongPress: (Offset) -> Unit,
) {
    val shape = segmentedCardShape(index, count)
    var rowRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var moreBtnRect by remember { mutableStateOf(Rect.Zero) }
    val dur = formatDurationSeconds(song.duration)
    val sub = if (dur.isNotEmpty()) "${song.artistSummary()} • $dur" else song.artistSummary()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .onGloballyPositioned { rowRootOrigin = it.positionInRoot() }
            .pointerInput(song.id) {
                detectTapGestures(
                    onTap = { onPlay() },
                    onLongPress = { localOffset -> onMenuFromLongPress(rowRootOrigin + localOffset) },
                )
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (trackNumber != null) {
            Box(modifier = Modifier.width(24.dp), contentAlignment = Alignment.Center) {
                if (isCurrent) {
                    Icon(MetrolistIcons.Outlined.Equalizer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                } else {
                    Text("$trackNumber", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            AsyncImage(
                model = song.thumbnail,
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isCurrent && trackNumber == null) {
                    Icon(MetrolistIcons.Outlined.Equalizer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                }
                Text(
                    text = song.title,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = sub,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .onGloballyPositioned { moreBtnRect = it.boundsInRoot() }
                .clickable { onMenuFromButton(moreBtnRect) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(MetrolistIcons.Filled.MoreVert, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun FloatingMiniPlayer(
    song: SongItem,
    isPlaying: Boolean,
    progress: Float,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f)
    val border = MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .height(60.dp)
            .shadow(8.dp, RoundedCornerShape(20.dp), clip = false)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(20.dp))
            .clickable(onClick = onExpand),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AsyncImage(
                model = song.thumbnail,
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(song.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artistSummary(), fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            CompactCircleIcon(if (isPlaying) MetrolistIcons.Filled.Pause else MetrolistIcons.Filled.PlayArrow, "Play or Pause", onTogglePlay)
            CompactCircleIcon(MetrolistIcons.Filled.SkipNext, "Next", onNext)
        }
        Box(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 16.dp).height(2.5.dp)
                .clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
        ) {
            Box(modifier = Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(2.5.dp).background(MaterialTheme.colorScheme.primary))
        }
    }
}
