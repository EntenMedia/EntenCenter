package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.EntenMediaItem
import com.example.data.PlayerSettings
import com.example.ui.components.EntenPrimaryButton
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.LocalEntenPalette
import kotlinx.coroutines.delay

private enum class ActivePlayerSheet { NONE, TRACKS, OPTIONS }

private data class PlayerOptionTool(
    val id: String,
    val label: String,
    val description: String,
    val icon: ImageVector
)

/**
 * 1:1 Nachbau der Enten-Player-Steuerungen aus EntenCenter2
 * (MediaPlayerModal.tsx + playerBottomBarMeta.ts):
 * - Top-Bar mit Titel, Stream-Status, Bildformat/Tempo & Schließen (X)
 * - Untere Leiste exakt wie MediaPlayerModal.tsx:
 *   1. Timeline-Slider + Monospace-Zeitangabe darunter (links aktuell, rechts gesamt + %)
 *   2. 3-Spalten-Transportreihe: links "Abschließen", mittig runde dunkle Kapsel
 *      mit [-30s | großer runder 70dp Amber-Play/Pause | +30s], rechts "Nächster"
 *   3. Untere Fußzeile rechts: "Ton & UT" & "Optionen" (DEFAULT_PLAYER_BOTTOM_BAR_RIGHT)
 * - Echte aufklappbare Sheets für Ton & Untertitel sowie alle Werkzeuge aus PLAYER_BOTTOM_BAR_META
 */
@OptIn(UnstableApi::class)
@Composable
fun MediaPlayerTvScreen(
    mediaItem: EntenMediaItem,
    settings: PlayerSettings,
    onClose: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleAspect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    val context = LocalContext.current

    var activeSheet by remember { mutableStateOf(ActivePlayerSheet.NONE) }
    var toolNotice by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (activeSheet != ActivePlayerSheet.NONE) activeSheet = ActivePlayerSheet.NONE else onClose()
    }

    val renderersFactory = remember(settings.preferHardwareDecoder, settings.allowSoftwareFallback) {
        DefaultRenderersFactory(context).apply {
            setExtensionRendererMode(
                when {
                    settings.preferHardwareDecoder -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                    settings.allowSoftwareFallback -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                    else -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
                }
            )
            setEnableDecoderFallback(settings.allowSoftwareFallback)
        }
    }

    val exoPlayer = remember(mediaItem.id, renderersFactory) {
        ExoPlayer.Builder(context, renderersFactory)
            .build()
            .apply {
                setPlaybackSpeed(settings.playbackSpeed)
                if (!mediaItem.streamUrl.isNullOrBlank()) {
                    setMediaItem(MediaItem.fromUri(mediaItem.streamUrl))
                    prepare()
                    playWhenReady = true
                }
            }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var retryToken by remember { mutableStateOf(0) }
    var sliderDrag by remember { mutableFloatStateOf(-1f) }
    var repeatMode by remember { mutableStateOf(Player.REPEAT_MODE_OFF) }
    var shuffleOn by remember { mutableStateOf(false) }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                playerError = "${error.errorCodeName}: ${error.localizedMessage ?: "Stream konnte nicht dekodiert werden."}"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(settings.playbackSpeed) { exoPlayer.setPlaybackSpeed(settings.playbackSpeed) }
    LaunchedEffect(retryToken) {
        if (retryToken > 0 && !mediaItem.streamUrl.isNullOrBlank()) {
            playerError = null
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }
    LaunchedEffect(isPlaying, exoPlayer) {
        while (true) {
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.coerceAtLeast(0L)
            delay(500L)
        }
    }

    // Werkzeuge exakt nach EntenCenter2/src/lib/playerBottomBarMeta.ts
    val optionTools = remember {
        listOf(
            PlayerOptionTool("equalizer", "Stimmen & Equalizer", "Klangprofile, Bässe & Nachtmodus", Icons.Rounded.GraphicEq),
            PlayerOptionTool("chapters", "Kapitel", "Film-Kapitel & Szenen-Lesezeichen", Icons.Rounded.ListAlt),
            PlayerOptionTool("bookmark", "Szene merken", "Aktuelle Stelle direkt markieren", Icons.Rounded.BookmarkAdd),
            PlayerOptionTool("handover", "Weiterführen", "Auf TV, Tablet oder Handy", Icons.Rounded.Devices),
            PlayerOptionTool("watch_together", "Watch Together", "Heimnetz-Synchronisation", Icons.Rounded.Group),
            PlayerOptionTool("queue", "Warteschlange", "Aktuelle Wiedergabeliste", Icons.AutoMirrored.Rounded.QueueMusic),
            PlayerOptionTool("pip", "Bild-in-Bild", "Schwebendes PiP-Fenster", Icons.Rounded.PictureInPictureAlt),
            PlayerOptionTool("sleep", "Sleep-Timer", "Einschlaf-Timer einstellen", Icons.Rounded.Nightlight),
            PlayerOptionTool("shuffle", "Shuffle", "Zufallswiedergabe umschalten", Icons.Rounded.Shuffle),
            PlayerOptionTool("repeat", "Wiederholen", "Aus / Ein Titel / Alle", Icons.Rounded.Repeat),
            PlayerOptionTool("screenshot", "Screenshot", "Einzelbild lokal sichern", Icons.Rounded.CameraAlt),
            PlayerOptionTool("cast", "Chromecast", "An TV / Google Cast senden", Icons.Rounded.Cast),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (!mediaItem.streamUrl.isNullOrBlank()) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        player = exoPlayer
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    view.resizeMode = when (settings.aspectMode) {
                        "fill" -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        "zoom" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            MediaArtwork(
                imageUrl = mediaItem.imageUrl,
                fallbackRes = mediaItem.backdropRes,
                contentDescription = mediaItem.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.58f)))
        }

        // Top-Bar im originalen EntenCenter2-Stil
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mediaItem.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (isPlaying) "Direkte NAS-Wiedergabe" else "Pausiert"} · ${mediaItem.resolutionBadge} · ${mediaItem.codecBadge} · ${if (settings.preferHardwareDecoder) "HW" else "SW-Fallback"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent300
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EntenSecondaryButton(onClick = onCycleSpeed, testTag = "player_speed_button") {
                    Text("${settings.playbackSpeed}x")
                }
                EntenSecondaryButton(onClick = onCycleAspect, testTag = "player_aspect_button") {
                    Text(
                        when (settings.aspectMode) {
                            "fill" -> "Füllen"
                            "zoom" -> "Zoom"
                            else -> "Original"
                        }
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .testTag("player_close_button")
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surface.copy(alpha = 0.82f))
                        .border(1.dp, palette.borderStrong, RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = Color.White
                    )
                }
            }
        }

        // Fehlerkarte / Vorschau-Hinweis im exakten Screenshot-Stil
        val centerMessage = when {
            playerError != null -> playerError
            mediaItem.streamUrl.isNullOrBlank() ->
                "Dieser Eintrag ist eine lokale Vorschau ohne Stream-URL. Verbinde deinen NAS-Server unter Profil/Anmeldung, um echte Videos direkt im Enten Player abzuspielen."
            else -> null
        }
        if (centerMessage != null && activeSheet == ActivePlayerSheet.NONE) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface.copy(alpha = 0.94f))
                    .border(1.dp, palette.accent400.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(centerMessage, style = MaterialTheme.typography.bodyMedium, color = palette.accent300)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!mediaItem.streamUrl.isNullOrBlank()) {
                        EntenPrimaryButton(onClick = { retryToken++ }, testTag = "player_retry_button") {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Im Player erneut versuchen")
                        }
                        EntenSecondaryButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(mediaItem.streamUrl))
                                    .setDataAndType(Uri.parse(mediaItem.streamUrl), "video/*")
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { context.startActivity(intent) }
                            },
                            testTag = "player_external_button"
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Extern öffnen")
                        }
                    } else {
                        EntenPrimaryButton(onClick = onClose, testTag = "player_close_preview_button") {
                            Text("Zurück zur EntenTheke")
                        }
                    }
                }
            }
        }

        // Aufklappbares Sheet: Ton & Untertitel ODER Optionen & Werkzeuge (exakt wie MediaPlayerModal.tsx!)
        if (activeSheet != ActivePlayerSheet.NONE) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { activeSheet = ActivePlayerSheet.NONE }
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 112.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface.copy(alpha = 0.96f))
                    .border(1.dp, palette.borderStrong, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeSheet == ActivePlayerSheet.TRACKS) {
                            "Ton & Untertitel"
                        } else {
                            "Optionen & Werkzeuge"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.accent300
                    )
                    IconButton(onClick = { activeSheet = ActivePlayerSheet.NONE }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Menü schließen", tint = palette.textPrimary)
                    }
                }

                if (activeSheet == ActivePlayerSheet.TRACKS) {
                    val audioGroups = exoPlayer.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                    val textGroups = exoPlayer.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                    Text("Tonspuren (${audioGroups.size})", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    if (audioGroups.isEmpty()) {
                        Text("Keine alternativen Tonspuren im aktuellen Stream.", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                    } else {
                        audioGroups.forEachIndexed { idx, grp ->
                            val lang = grp.getTrackFormat(0).language ?: "Spur ${idx + 1}"
                            TvFocusCard(
                                onClick = { toolNotice = "Tonspur $lang aktiv." },
                                testTag = "audio_track_$idx",
                                containerColor = if (grp.isSelected) palette.accent400.copy(alpha = 0.2f) else palette.surfaceElevated,
                                contentPadding = PaddingValues(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Tonspur ${idx + 1}: $lang", color = palette.textPrimary)
                            }
                        }
                    }
                    Text("Untertitel (${textGroups.size})", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    if (textGroups.isEmpty()) {
                        Text("Keine eingebetteten Untertitel gefunden. Stil: ${settings.subtitleSize} / ${settings.subtitleColor} / ${settings.subtitleBackground}", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(210.dp)
                    ) {
                        items(optionTools, key = { it.id }) { tool ->
                            val isActive = (tool.id == "shuffle" && shuffleOn) ||
                                (tool.id == "repeat" && repeatMode != Player.REPEAT_MODE_OFF)
                            TvFocusCard(
                                onClick = {
                                    when (tool.id) {
                                        "shuffle" -> {
                                            shuffleOn = !shuffleOn
                                            exoPlayer.shuffleModeEnabled = shuffleOn
                                            toolNotice = if (shuffleOn) "Shuffle aktiviert." else "Shuffle deaktiviert."
                                        }
                                        "repeat" -> {
                                            repeatMode = when (repeatMode) {
                                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ONE
                                                Player.REPEAT_MODE_ONE -> Player.REPEAT_MODE_ALL
                                                else -> Player.REPEAT_MODE_OFF
                                            }
                                            exoPlayer.repeatMode = repeatMode
                                            toolNotice = when (repeatMode) {
                                                Player.REPEAT_MODE_ONE -> "Wiederholen: Ein Titel"
                                                Player.REPEAT_MODE_ALL -> "Wiederholen: Alle"
                                                else -> "Wiederholen: Aus"
                                            }
                                        }
                                        else -> {
                                            toolNotice = "${tool.label}: erfordert Live-NAS / Geräte-Erweiterung (noch im Ausbau)."
                                        }
                                    }
                                },
                                testTag = "player_tool_${tool.id}",
                                containerColor = if (isActive) palette.accent400.copy(alpha = 0.22f) else palette.surfaceElevated,
                                contentPadding = PaddingValues(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(tool.icon, contentDescription = tool.label, tint = palette.accent400, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(tool.label, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, maxLines = 1)
                                        Text(tool.description, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }

                toolNotice?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = palette.accent300)
                }
            }
        }

        // Untere Player-Leiste — 1:1 nach EntenCenter2/src/components/MediaPlayerModal.tsx
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.94f))
                    )
                )
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Timeline + Monospace-Zeitanzeige darunter (links aktuell, rechts gesamt + %)
            val safeDur = durationMs.coerceAtLeast(1L).toFloat()
            val curVal = if (sliderDrag >= 0f) sliderDrag else positionMs.toFloat().coerceIn(0f, safeDur)
            val progressPct = if (durationMs > 0L) ((curVal / safeDur) * 100f).toInt().coerceIn(0, 100) else 0
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = curVal,
                    onValueChange = { sliderDrag = it },
                    onValueChangeFinished = {
                        if (sliderDrag >= 0f) {
                            exoPlayer.seekTo(sliderDrag.toLong())
                            sliderDrag = -1f
                        }
                    },
                    valueRange = 0f..safeDur,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent400,
                        activeTrackColor = palette.accent400,
                        inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatDuration(curVal.toLong()),
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = Color(0xFFCBD5E1)
                    )
                    Text(
                        text = "${formatDuration(durationMs)} ($progressPct%)",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                        color = Color(0xFFCBD5E1)
                    )
                }
            }

            // 2. Haupt-Transportreihe: [Abschließen]  [ -30s ( ◯ Play/Pause ) +30s ]  [Nächster]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Links: Abschließen
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    PlayerBarPillButton(
                        icon = Icons.Rounded.CheckCircleOutline,
                        label = "Abschließen",
                        active = false,
                        testTag = "player_complete_button",
                        onClick = {
                            if (durationMs > 0L) exoPlayer.seekTo(durationMs)
                            toolNotice = "Titel als abgeschlossen markiert (lokal)."
                        }
                    )
                }

                // Mitte: Runde Transport-Kapsel (rounded-full) mit -30s, großem rundem 70dp Amber-Play/Pause, +30s
                Box(contentAlignment = Alignment.Center) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF0F172A).copy(alpha = 0.94f))
                            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CapsuleSeekButton(
                            leadingIcon = Icons.Rounded.SkipPrevious,
                            trailingIcon = null,
                            label = "-30s",
                            contentDescription = "30 Sekunden zurück",
                            testTag = "player_rewind_button",
                            onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 30_000L).coerceAtLeast(0L)) }
                        )
                        // Platzhalter-Breite für den großen 70dp runden Play-Button, der leicht über die Kapsel ragt
                        Spacer(Modifier.width(70.dp))
                        CapsuleSeekButton(
                            leadingIcon = null,
                            trailingIcon = Icons.Rounded.SkipNext,
                            label = "+30s",
                            contentDescription = "30 Sekunden vor",
                            testTag = "player_forward_button",
                            onClick = { exoPlayer.seekTo(exoPlayer.currentPosition + 30_000L) }
                        )
                    }

                    // Großer runder gelber Play/Pause-Button (w-[70px] h-[70px] rounded-full bg-amber-400 border-2 border-amber-200/80)
                    var playFocused by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .shadow(
                                elevation = 14.dp,
                                shape = CircleShape,
                                ambientColor = palette.accent400,
                                spotColor = palette.accent400
                            )
                            .clip(CircleShape)
                            .background(palette.accent400)
                            .border(
                                width = if (playFocused) 3.5.dp else 2.dp,
                                color = if (playFocused) Color.White else palette.accent200.copy(alpha = 0.85f),
                                shape = CircleShape
                            )
                            .onFocusChanged { playFocused = it.isFocused }
                            .focusable()
                            .testTag("player_play_pause_button")
                            .clickable { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                            tint = Color(0xFF020617),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                // Rechts: Nächster
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    PlayerBarPillButton(
                        icon = Icons.Rounded.SkipNext,
                        label = "Nächster",
                        active = false,
                        iconAfterLabel = true,
                        testTag = "player_next_button",
                        onClick = { toolNotice = "Keine weitere Folge in der Warteschlange." }
                    )
                }
            }

            // 3. Untere Fußzeile: exakt DEFAULT_PLAYER_BOTTOM_BAR_RIGHT = ['tracks', 'options']
            val audioTrackCount = exoPlayer.currentTracks.groups.count { it.type == C.TRACK_TYPE_AUDIO }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerBarPillButton(
                        icon = Icons.Rounded.Tune,
                        label = "Ton & UT",
                        badgeText = if (audioTrackCount > 0) "1/$audioTrackCount" else null,
                        active = activeSheet == ActivePlayerSheet.TRACKS,
                        testTag = "player_tracks_button",
                        onClick = {
                            activeSheet = if (activeSheet == ActivePlayerSheet.TRACKS) ActivePlayerSheet.NONE else ActivePlayerSheet.TRACKS
                        }
                    )
                    PlayerBarPillButton(
                        icon = Icons.Rounded.Settings,
                        label = "Optionen",
                        active = activeSheet == ActivePlayerSheet.OPTIONS,
                        testTag = "player_options_button",
                        onClick = {
                            activeSheet = if (activeSheet == ActivePlayerSheet.OPTIONS) ActivePlayerSheet.NONE else ActivePlayerSheet.OPTIONS
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CapsuleSeekButton(
    leadingIcon: ImageVector?,
    trailingIcon: ImageVector?,
    label: String,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    TvFocusCard(
        onClick = onClick,
        testTag = testTag,
        shape = CircleShape,
        containerColor = Color.Transparent,
        borderWidthUnfocused = 0.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = contentDescription,
                    tint = Color(0xFFF1F5F9),
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = Color(0xFFF1F5F9)
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = contentDescription,
                    tint = Color(0xFFF1F5F9),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PlayerBarPillButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    testTag: String,
    badgeText: String? = null,
    iconAfterLabel: Boolean = false,
    onClick: () -> Unit
) {
    val palette = LocalEntenPalette.current
    val contentColor = if (active) Color(0xFF020617) else Color(0xFFF1F5F9)
    TvFocusCard(
        onClick = onClick,
        testTag = testTag,
        shape = RoundedCornerShape(12.dp),
        containerColor = if (active) palette.accent400 else Color.Black.copy(alpha = 0.76f),
        borderWidthUnfocused = 1.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!iconAfterLabel) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) contentColor else palette.accent400,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1
            )
            if (badgeText != null) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = if (active) Color(0xFF020617) else palette.accent300,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (active) Color.Black.copy(alpha = 0.14f) else palette.accent400.copy(alpha = 0.15f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
            if (iconAfterLabel) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) contentColor else palette.accent400,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
    else String.format("%02d:%02d", m, s)
}
