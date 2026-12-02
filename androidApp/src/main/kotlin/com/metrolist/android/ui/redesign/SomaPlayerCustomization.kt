package com.metrolist.android.ui.redesign

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import com.metrolist.shared.model.AlbumItem
import com.metrolist.shared.model.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class SomaArtworkSource(val label: String) {
    CURRENT_TRACK("Current track"),
    SELECTED_ALBUM("Selected album"),
    CUSTOM_IMAGE("Custom image"),
}

enum class SomaArtworkPresentation(val label: String) {
    ALBUM_SLEEVE("Album sleeve"),
    VINYL("Vinyl"),
    TURNTABLE("Turntable"),
    FULL_BLEED("Full bleed"),
    MINIMAL_TILE("Minimal tile"),
}

enum class SomaArtworkMotion(val label: String) {
    STATIC("Static"),
    VINYL_ROTATION("Vinyl rotation"),
    NEEDLE_DROP("Needle drop"),
    PARALLAX("Parallax"),
    ARTWORK_REVEAL("Artwork reveal"),
    MECHANICAL("Mechanical"),
}

data class SomaPlayerVisualConfig(
    val source: SomaArtworkSource = SomaArtworkSource.CURRENT_TRACK,
    val presentation: SomaArtworkPresentation = SomaArtworkPresentation.TURNTABLE,
    val motion: SomaArtworkMotion = SomaArtworkMotion.VINYL_ROTATION,
    val selectedAlbumId: String = "",
    val customArtworkUri: String? = null,
    val motionSpeed: Float = 0.48f,
    val motionIntensity: Float = 0.55f,
)

@Stable
class SomaPlayerVisualConfigState(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("syncotube_soma_visuals", Context.MODE_PRIVATE)
    var value by mutableStateOf(readConfig())
        private set

    fun update(persist: Boolean = true, transform: (SomaPlayerVisualConfig) -> SomaPlayerVisualConfig) {
        val candidate = transform(value)
        val supported = compatibleSomaMotions(candidate.presentation)
        val safe = candidate.copy(
            motion = if (candidate.motion in supported) candidate.motion else SomaArtworkMotion.STATIC,
            motionSpeed = candidate.motionSpeed.coerceIn(0f, 1f),
            motionIntensity = candidate.motionIntensity.coerceIn(0f, 1f),
        )
        value = safe
        if (persist) persistConfig(safe)
    }

    fun persist() {
        persistConfig(value)
    }

    private fun persistConfig(safe: SomaPlayerVisualConfig) {
        prefs.edit()
            .putString("source", safe.source.name)
            .putString("presentation", safe.presentation.name)
            .putString("motion", safe.motion.name)
            .putString("selected_album", safe.selectedAlbumId)
            .putString("custom_art_uri", safe.customArtworkUri)
            .putFloat("motion_speed", safe.motionSpeed)
            .putFloat("motion_intensity", safe.motionIntensity)
            .apply()
    }

    private fun readConfig(): SomaPlayerVisualConfig {
        val presentation = enumPref("presentation", SomaArtworkPresentation.TURNTABLE)
        val motion = enumPref("motion", SomaArtworkMotion.VINYL_ROTATION)
        val allowed = compatibleSomaMotions(presentation)
        return SomaPlayerVisualConfig(
            source = enumPref("source", SomaArtworkSource.CURRENT_TRACK),
            presentation = presentation,
            motion = if (motion in allowed) motion else SomaArtworkMotion.STATIC,
            selectedAlbumId = prefs.getString("selected_album", null).orEmpty(),
            customArtworkUri = prefs.getString("custom_art_uri", null),
            motionSpeed = prefs.getFloat("motion_speed", 0.48f).coerceIn(0f, 1f),
            motionIntensity = prefs.getFloat("motion_intensity", 0.55f).coerceIn(0f, 1f),
        )
    }

    private inline fun <reified T : Enum<T>> enumPref(key: String, fallback: T): T =
        runCatching { enumValueOf<T>(prefs.getString(key, null) ?: "") }.getOrDefault(fallback)
}

@Composable
fun rememberSomaPlayerVisualConfigState(): SomaPlayerVisualConfigState {
    val context = LocalContext.current.applicationContext
    return remember(context) { SomaPlayerVisualConfigState(context) }
}

fun compatibleSomaMotions(presentation: SomaArtworkPresentation): List<SomaArtworkMotion> = buildList {
    add(SomaArtworkMotion.STATIC)
    add(SomaArtworkMotion.PARALLAX)
    add(SomaArtworkMotion.ARTWORK_REVEAL)
    if (presentation == SomaArtworkPresentation.VINYL || presentation == SomaArtworkPresentation.TURNTABLE) {
        add(SomaArtworkMotion.VINYL_ROTATION)
    }
    if (presentation == SomaArtworkPresentation.TURNTABLE) {
        add(SomaArtworkMotion.NEEDLE_DROP)
        add(SomaArtworkMotion.MECHANICAL)
    }
}

data class SomaArtworkDescriptor(
    val key: String,
    val title: String,
    val imageUrl: String?,
    val customUri: String?,
)

fun resolveSomaArtwork(
    song: SongItem?,
    albums: List<AlbumItem>,
    config: SomaPlayerVisualConfig,
): SomaArtworkDescriptor = when (config.source) {
    SomaArtworkSource.CURRENT_TRACK -> SomaArtworkDescriptor(
        key = "track:${song?.id ?: "none"}",
        title = song?.title ?: "No track",
        imageUrl = song?.thumbnail,
        customUri = null,
    )
    SomaArtworkSource.SELECTED_ALBUM -> {
        val album = albums.firstOrNull { it.id == config.selectedAlbumId } ?: albums.firstOrNull()
        if (album != null) {
            SomaArtworkDescriptor(
                key = "album:${album.id}",
                title = album.title,
                imageUrl = album.thumbnail,
                customUri = null,
            )
        } else {
            SomaArtworkDescriptor(
                key = "track:${song?.id ?: "none"}",
                title = song?.title ?: "No track",
                imageUrl = song?.thumbnail,
                customUri = null,
            )
        }
    }
    SomaArtworkSource.CUSTOM_IMAGE -> SomaArtworkDescriptor(
        key = "custom:${config.customArtworkUri ?: song?.id ?: "none"}",
        title = song?.title ?: "Custom artwork",
        imageUrl = song?.thumbnail,
        customUri = config.customArtworkUri,
    )
}

private val customArtworkCache = LruCache<String, ImageBitmap>(4)

@Composable
fun SomaArtworkStage(
    song: SongItem?,
    albums: List<AlbumItem>,
    configState: SomaPlayerVisualConfigState,
    isPlaying: Boolean,
    accentPrimary: Color,
    accentSecondary: Color,
    modifier: Modifier = Modifier,
) {
    val config = configState.value
    val artwork = remember(song?.id, song?.thumbnail, albums, config.source, config.selectedAlbumId, config.customArtworkUri) {
        resolveSomaArtwork(song, albums, config)
    }
    val needsSpin = isPlaying && (config.motion == SomaArtworkMotion.VINYL_ROTATION || config.motion == SomaArtworkMotion.MECHANICAL)
    val needsParallax = isPlaying && config.motion == SomaArtworkMotion.PARALLAX

    val rotationProvider: () -> Float = if (needsSpin) {
        val transition = rememberInfiniteTransition(label = "somaSpin")
        val spinDuration = lerp(3600f, 1150f, config.motionSpeed).toInt().coerceAtLeast(700)
        val rotationState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(spinDuration, easing = LinearEasing)),
            label = "somaVinyl",
        )
        val provider: () -> Float = { rotationState.value }
        provider
    } else {
        { 0f }
    }

    val parallaxProvider: () -> Float = if (needsParallax) {
        val transition = rememberInfiniteTransition(label = "somaParallax")
        val parallaxState = transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
            label = "somaParallaxValue",
        )
        val amp = 3f + config.motionIntensity * 9f
        val provider: () -> Float = { parallaxState.value * amp }
        provider
    } else {
        { 0f }
    }

    val armAngle by animateFloatAsState(
        targetValue = if (isPlaying && (config.motion == SomaArtworkMotion.NEEDLE_DROP || config.motion == SomaArtworkMotion.MECHANICAL)) {
            25f + config.motionIntensity * 6f
        } else {
            4f
        },
        animationSpec = spring(dampingRatio = 1f, stiffness = lerp(680f, 300f, config.motionSpeed)),
        label = "somaArm",
    )

    val parallaxMod = Modifier.graphicsLayer {
        val offsetDp = parallaxProvider()
        translationX = offsetDp.dp.toPx()
        translationY = (-offsetDp * 0.55f).dp.toPx()
    }
    val reveal = config.motion == SomaArtworkMotion.ARTWORK_REVEAL

    when (config.presentation) {
        SomaArtworkPresentation.ALBUM_SLEEVE -> Box(modifier.fillMaxWidth().height(244.dp), contentAlignment = Alignment.Center) {
            SomaArtworkContent(artwork, RoundedCornerShape(18.dp), Modifier.size(226.dp).then(parallaxMod), reveal, accentPrimary, accentSecondary)
        }
        SomaArtworkPresentation.VINYL -> Box(modifier.fillMaxWidth().height(244.dp), contentAlignment = Alignment.Center) {
            SomaVinylDisc(artwork, rotationProvider, Modifier.then(parallaxMod), 226.dp, reveal, accentPrimary, accentSecondary)
        }
        SomaArtworkPresentation.TURNTABLE -> Box(modifier.fillMaxWidth().height(244.dp), contentAlignment = Alignment.Center) {
            SomaTurntable(artwork, rotationProvider, armAngle, reveal, parallaxMod, accentPrimary, accentSecondary)
        }
        SomaArtworkPresentation.FULL_BLEED -> Box(modifier.fillMaxWidth().height(244.dp).clip(RoundedCornerShape(14.dp))) {
            SomaArtworkContent(artwork, RoundedCornerShape(14.dp), Modifier.fillMaxSize().then(parallaxMod), reveal, accentPrimary, accentSecondary)
        }
        SomaArtworkPresentation.MINIMAL_TILE -> Box(modifier.fillMaxWidth().height(214.dp), contentAlignment = Alignment.Center) {
            SomaArtworkContent(artwork, RoundedCornerShape(8.dp), Modifier.size(176.dp).then(parallaxMod), reveal, accentPrimary, accentSecondary)
        }
    }
}

@Composable
private fun SomaTurntable(
    artwork: SomaArtworkDescriptor,
    rotationProvider: () -> Float,
    armAngle: Float,
    reveal: Boolean,
    parallaxModifier: Modifier,
    accentPrimary: Color,
    accentSecondary: Color,
) {
    val tokens = LocalLanguageTokens.current
    Box(
        Modifier.size(268.dp, 220.dp).shadow(3.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp)).background(tokens.surfaceHigh),
    ) {
        SomaVinylDisc(
            artwork = artwork,
            rotationProvider = rotationProvider,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp).then(parallaxModifier),
            size = 190.dp,
            reveal = reveal,
            accentPrimary = accentPrimary,
            accentSecondary = accentSecondary,
        )
        Canvas(Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.83f, size.height * 0.17f)
            val head = Offset(size.width * 0.63f, size.height * 0.76f)
            drawCircle(tokens.surfaceHighest, 13.dp.toPx(), pivot)
            drawCircle(tokens.onSurface, 5.dp.toPx(), pivot)
            rotate(armAngle, pivot) {
                drawLine(tokens.onSurface, pivot, head, 3.5.dp.toPx(), cap = StrokeCap.Round)
                drawRoundRect(
                    tokens.primary,
                    Offset(head.x - 5.dp.toPx(), head.y - 8.dp.toPx()),
                    Size(10.dp.toPx(), 16.dp.toPx()),
                    CornerRadius(3.dp.toPx()),
                )
            }
        }
        Text(
            "33⅓ RPM",
            Modifier.align(Alignment.BottomEnd).padding(14.dp),
            color = tokens.onSurfaceVariant,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
        )
    }
}

@Composable
private fun SomaVinylDisc(
    artwork: SomaArtworkDescriptor,
    rotationProvider: () -> Float,
    modifier: Modifier,
    size: Dp,
    reveal: Boolean,
    accentPrimary: Color,
    accentSecondary: Color,
) {
    Box(
        modifier
            .size(size)
            .graphicsLayer { rotationZ = rotationProvider() }
            .clip(CircleShape)
            .background(Color(0xFF171817)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            for (i in 1..9) {
                drawCircle(
                    Color.White.copy(alpha = 0.055f),
                    this.size.minDimension * (0.28f + i * 0.035f),
                    style = Stroke(0.8.dp.toPx()),
                )
            }
            drawCircle(Color(0xFF30312F), this.size.minDimension * 0.17f)
        }
        SomaArtworkContent(artwork, CircleShape, Modifier.size(size * 0.38f), reveal, accentPrimary, accentSecondary)
        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFDFDAD0)))
    }
}

@Composable
private fun SomaArtworkContent(
    artwork: SomaArtworkDescriptor,
    shape: Shape,
    modifier: Modifier,
    reveal: Boolean,
    accentPrimary: Color,
    accentSecondary: Color,
) {
    if (reveal) {
        AnimatedContent(
            targetState = artwork,
            transitionSpec = {
                (fadeIn(tween(260)) + scaleIn(initialScale = 0.92f, animationSpec = tween(300)))
                    .togetherWith(fadeOut(tween(160)))
            },
            label = "somaArtworkReveal",
        ) { target ->
            SomaArtworkImage(target, shape, modifier, accentPrimary, accentSecondary)
        }
    } else {
        SomaArtworkImage(artwork, shape, modifier, accentPrimary, accentSecondary)
    }
}

@Composable
private fun SomaArtworkImage(
    artwork: SomaArtworkDescriptor,
    shape: Shape,
    modifier: Modifier,
    accentPrimary: Color,
    accentSecondary: Color,
) {
    val context = LocalContext.current
    val customBitmap by produceState<ImageBitmap?>(customArtworkCache.get(artwork.customUri.orEmpty()), artwork.customUri) {
        val uriStr = artwork.customUri
        if (uriStr == null) {
            value = null
        } else {
            val cached = customArtworkCache.get(uriStr)
            if (cached != null) {
                value = cached
            } else {
                val loaded = loadArtworkBitmap(context, uriStr)
                if (loaded != null) customArtworkCache.put(uriStr, loaded)
                value = loaded
            }
        }
    }

    Box(modifier.clip(shape).background(accentPrimary)) {
        when {
            customBitmap != null -> {
                Image(
                    bitmap = customBitmap!!,
                    contentDescription = "${artwork.title} artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            !artwork.imageUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = artwork.imageUrl,
                    contentDescription = "${artwork.title} artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            else -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(accentSecondary.copy(alpha = 0.35f)),
                )
            }
        }
    }
}

private suspend fun loadArtworkBitmap(context: Context, value: String): ImageBitmap? = withContext(Dispatchers.IO) {
    runCatching {
        val uri = Uri.parse(value)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1024) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options)?.asImageBitmap() }
    }.getOrNull()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SomaPlayerCustomizationPanel(
    configState: SomaPlayerVisualConfigState,
    song: SongItem?,
    albums: List<AlbumItem>,
    accentPrimary: Color,
    accentSecondary: Color,
) {
    val context = LocalContext.current
    val config = configState.value
    val tokens = LocalLanguageTokens.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            configState.update { it.copy(source = SomaArtworkSource.CUSTOM_IMAGE, customArtworkUri = uri.toString()) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("SOMA PLAYER STAGE", color = tokens.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
            Text("Choose artwork, presentation and motion independently. These settings stay with SOMA.", color = tokens.onSurfaceVariant, fontSize = 12.sp, style = TextStyle(lineHeight = 17.sp))
        }
        Surface(color = tokens.surface, shape = RoundedCornerShape(22.dp), tonalElevation = 1.dp) {
            Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                var previewPlaying by remember { mutableStateOf(false) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("LIVE PREVIEW", color = tokens.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (previewPlaying) tokens.primaryContainer else tokens.surfaceHigh)
                            .clickable { previewPlaying = !previewPlaying }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (previewPlaying) "${config.motion.label} · Playing" else "${config.motion.label} · Tap to preview",
                            color = if (previewPlaying) tokens.onPrimaryContainer else tokens.primary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                SomaArtworkStage(song, albums, configState, isPlaying = previewPlaying, accentPrimary = accentPrimary, accentSecondary = accentSecondary)
            }
        }
        val availableSources = if (albums.isEmpty()) {
            SomaArtworkSource.entries.filter { it != SomaArtworkSource.SELECTED_ALBUM }
        } else {
            SomaArtworkSource.entries
        }
        SomaChoiceGroup("ARTWORK SOURCE", availableSources.map { it.label }, config.source.label) { label ->
            val selected = SomaArtworkSource.entries.first { it.label == label }
            configState.update { it.copy(source = selected) }
        }
        if (config.source == SomaArtworkSource.SELECTED_ALBUM && albums.isNotEmpty()) {
            val shownAlbums = albums.take(12)
            SomaChoiceGroup(
                "SELECTED ALBUM",
                shownAlbums.map { it.title },
                shownAlbums.firstOrNull { it.id == config.selectedAlbumId }?.title ?: shownAlbums.first().title,
            ) { title ->
                val selected = shownAlbums.first { it.title == title }
                configState.update { it.copy(selectedAlbumId = selected.id) }
            }
        }
        if (config.source == SomaArtworkSource.CUSTOM_IMAGE) {
            Surface(color = tokens.surface, shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(if (config.customArtworkUri == null) "No custom image selected" else "Custom artwork selected", color = tokens.onSurface, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Choose an image from device storage.", color = tokens.onSurfaceVariant, fontSize = 11.sp)
                    }
                    TextButton(onClick = { picker.launch(arrayOf("image/*")) }) { Text("Choose image") }
                }
            }
        }
        SomaChoiceGroup("PRESENTATION", SomaArtworkPresentation.entries.map { it.label }, config.presentation.label) { label ->
            val selected = SomaArtworkPresentation.entries.first { it.label == label }
            configState.update { it.copy(presentation = selected) }
        }
        val motions = compatibleSomaMotions(config.presentation)
        SomaChoiceGroup("MOTION", motions.map { it.label }, config.motion.label) { label ->
            val selected = motions.first { it.label == label }
            configState.update { it.copy(motion = selected) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MOTION SPEED", color = tokens.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("${(config.motionSpeed * 100).toInt()}%", color = tokens.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Slider(
                value = config.motionSpeed,
                onValueChange = { v -> configState.update(persist = false) { it.copy(motionSpeed = v) } },
                onValueChangeFinished = { configState.persist() },
                valueRange = 0f..1f,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("MOTION INTENSITY", color = tokens.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("${(config.motionIntensity * 100).toInt()}%", color = tokens.onSurface, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Slider(
                value = config.motionIntensity,
                onValueChange = { v -> configState.update(persist = false) { it.copy(motionIntensity = v) } },
                onValueChangeFinished = { configState.persist() },
                valueRange = 0f..1f,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SomaChoiceGroup(label: String, choices: List<String>, selected: String, onSelect: (String) -> Unit) {
    val tokens = LocalLanguageTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, color = tokens.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            choices.forEach { choice ->
                val active = choice == selected
                Box(
                    Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) tokens.primaryContainer else tokens.surfaceHigh)
                        .clickable { onSelect(choice) }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(choice, color = if (active) tokens.onPrimaryContainer else tokens.onSurface, fontSize = 12.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium)
                }
            }
        }
    }
}
