package com.example.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.EntenMediaItem
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.theme.LocalEntenPalette
import kotlinx.coroutines.delay

/**
 * Vollbild-Foto-Diashow für Android TV:
 * - Fit / Cover-Umschalter
 * - Autoplay-Timer (Aus / 3s / 5s / 8s / 12s)
 * - D-Pad Links/Rechts (Blättern), OK/Enter (Play/Pause), Zurück (Schließen)
 */
@Composable
fun PhotoSlideshowTvScreen(
    photos: List<EntenMediaItem>,
    initialIndex: Int,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    val safePhotos = photos.ifEmpty { return }
    var index by remember(safePhotos) { mutableIntStateOf(initialIndex.coerceIn(0, safePhotos.lastIndex)) }
    var coverMode by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var intervalSec by remember { mutableIntStateOf(5) }
    var showHud by remember { mutableStateOf(true) }
    val focusRequester = remember { FocusRequester() }

    val intervals = remember { listOf(0, 3, 5, 8, 12) }

    BackHandler(onBack = onClose)

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(isPlaying, intervalSec, index, safePhotos.size) {
        if (isPlaying && intervalSec > 0 && safePhotos.size > 1) {
            delay(intervalSec * 1000L)
            index = (index + 1) % safePhotos.size
        }
    }

    val current = safePhotos[index]
    val scale = if (coverMode) ContentScale.Crop else ContentScale.Fit

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                when (ev.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        index = (index + 1) % safePhotos.size
                        showHud = true
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        index = (index - 1 + safePhotos.size) % safePhotos.size
                        showHud = true
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER,
                    KeyEvent.KEYCODE_ENTER,
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        isPlaying = !isPlaying
                        showHud = true
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_DPAD_DOWN,
                    KeyEvent.KEYCODE_MENU -> {
                        showHud = !showHud
                        true
                    }
                    else -> false
                }
            }
    ) {
        if (!current.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = current.imageUrl,
                contentDescription = current.title,
                contentScale = scale,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(current.posterRes),
                contentDescription = current.title,
                contentScale = scale,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showHud) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EntenSecondaryButton(onClick = onClose, testTag = "slideshow_close_button") {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Schließen")
                    }
                    Column {
                        Text(current.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                        if (current.subtitle.isNotBlank()) {
                            Text(current.subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
                        }
                    }
                }
                Text(
                    text = "${index + 1} / ${safePhotos.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent400,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // Bottom control capsule
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(palette.surface.copy(alpha = 0.9f))
                    .border(1.dp, palette.borderStrong, RoundedCornerShape(28.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EntenSecondaryButton(
                    onClick = { index = (index - 1 + safePhotos.size) % safePhotos.size },
                    testTag = "slideshow_prev_button"
                ) {
                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Vorheriges Bild", modifier = Modifier.size(20.dp))
                }
                EntenSecondaryButton(
                    onClick = {
                        if (intervalSec == 0) intervalSec = 5
                        isPlaying = !isPlaying
                    },
                    testTag = "slideshow_play_pause_button"
                ) {
                    Icon(
                        if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Diashow pausieren" else "Diashow starten",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isPlaying) "Pause" else "Start")
                }
                EntenSecondaryButton(
                    onClick = { index = (index + 1) % safePhotos.size },
                    testTag = "slideshow_next_button"
                ) {
                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Nächstes Bild", modifier = Modifier.size(20.dp))
                }
                EntenSecondaryButton(
                    onClick = {
                        val next = intervals[(intervals.indexOf(intervalSec) + 1) % intervals.size]
                        intervalSec = next
                        if (next == 0) isPlaying = false
                    },
                    testTag = "slideshow_timer_button"
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = "Autoplay-Intervall", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (intervalSec == 0) "Aus" else "${intervalSec}s")
                }
                EntenSecondaryButton(
                    onClick = { coverMode = !coverMode },
                    testTag = "slideshow_fit_cover_button"
                ) {
                    Icon(Icons.Rounded.AspectRatio, contentDescription = "Skalierung", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (coverMode) "Cover" else "Fit")
                }
            }
        }
    }
}
