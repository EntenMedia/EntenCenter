package com.example.ui.screens

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Rational
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.upstream.DefaultAllocator
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.EntenMediaItem
import com.example.data.PlayerSettings
import com.example.data.SceneBookmark
import com.example.data.TvHygieneStats
import com.example.data.TvPlayerCacheHygieneManager
import com.example.ui.components.EntenPrimaryButton
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.LocalEntenPalette
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private enum class ActivePlayerSheet { NONE, TRACKS, OPTIONS }
private enum class OptionsSubView { MENU, EQUALIZER, SLEEP_TIMER, BOOKMARKS, QUEUE }

private data class PlayerOptionTool(
    val id: String,
    val label: String,
    val description: String,
    val icon: ImageVector
)

/**
 * 1:1 Nachbau der Enten-Player-Steuerungen aus EntenCenter2 (MediaPlayerModal.tsx)
 * mit echten Implementierungen für alle Werkzeuge im nativen TV-Pfad:
 * - NextRenderersFactory (HW bevorzugt + FFmpeg-SW-Fallback)
 * - Echte Audio- & Untertitelspur-Auswahl (TrackSelectionOverride)
 * - Echter Audio-Equalizer & LoudnessEnhancer (Stimmen-Boost, Nachtmodus, Bass-Boost, Kino)
 * - Echter Sleep-Timer-Countdown mit Auto-Pause
 * - Persistente Szenen-Lesezeichen / Kapitel-Sprung
 * - Echte Warteschlange & Nächster-Titel-Wiedergabe
 * - Echtes PiP & Screenshot (PixelCopy)
 * - Echte NAS-Aufrufe für Handover & Watch Together
 */
@OptIn(UnstableApi::class)
@Composable
fun MediaPlayerTvScreen(
    mediaItem: EntenMediaItem,
    queueItems: List<EntenMediaItem>,
    bookmarks: List<SceneBookmark>,
    settings: PlayerSettings,
    onClose: () -> Unit,
    onPlayItem: (EntenMediaItem) -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleAspect: () -> Unit,
    onUpdateEqPreset: (String) -> Unit,
    onAddBookmark: (positionMs: Long, label: String) -> Unit,
    onRemoveBookmark: (bookmarkId: String) -> Unit,
    onSendHandover: suspend (positionSec: Long) -> String,
    onCreateWatchTogether: suspend () -> String,
    onReportProgress: (positionMs: Long, durationMs: Long, completed: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeSheet by remember { mutableStateOf(ActivePlayerSheet.NONE) }
    var optionsSubView by remember { mutableStateOf(OptionsSubView.MENU) }
    var toolNotice by remember { mutableStateOf<String?>(null) }
    var currentTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    BackHandler {
        when {
            activeSheet == ActivePlayerSheet.OPTIONS && optionsSubView != OptionsSubView.MENU ->
                optionsSubView = OptionsSubView.MENU
            activeSheet != ActivePlayerSheet.NONE -> activeSheet = ActivePlayerSheet.NONE
            else -> onClose()
        }
    }

    val latestMediaItem by rememberUpdatedState(mediaItem)
    val latestOnReportProgress by rememberUpdatedState(onReportProgress)
    val latestEqPreset by rememberUpdatedState(settings.equalizerPreset)
    val playButtonFocusRequester = remember { FocusRequester() }
    val topScrim = remember {
        Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.85f), Color.Transparent))
    }
    val bottomScrim = remember {
        Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f), Color.Black.copy(alpha = 0.94f))
        )
    }

    // Begrenzter TV-Puffer (max. 24 MB, 5 s Rückpuffer) + geteilte Allocator-Referenz für aktives Segment-Trimming
    val hygieneManager = remember(context) { TvPlayerCacheHygieneManager(context.applicationContext) }
    val bufferAllocator = remember { DefaultAllocator(true, C.DEFAULT_BUFFER_SEGMENT_SIZE) }
    var playerGeneration by remember { mutableIntStateOf(0) }
    var pendingPressureRecycle by remember { mutableStateOf(false) }
    var hygieneStats by remember {
        mutableStateOf(
            TvHygieneStats(
                sessionStartedMs = System.currentTimeMillis(),
                lastCleanupAtMs = System.currentTimeMillis(),
                lastHeapPercent = hygieneManager.captureSnapshot(null).heapPercent
            )
        )
    }

    val loadControl = remember(bufferAllocator) {
        DefaultLoadControl.Builder()
            .setAllocator(bufferAllocator)
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 40_000,
                /* bufferForPlaybackMs = */ 1_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_000
            )
            .setTargetBufferBytes(24 * 1024 * 1024)
            .setPrioritizeTimeOverSizeThresholds(false)
            .setBackBuffer(5_000, false)
            .build()
    }

    val mediaAudioAttributes = remember {
        AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
    }

    // HW-bevorzugt + echtes Nextlib-FFmpeg-Extension-Fallback
    val renderersFactory = remember(settings.preferHardwareDecoder, settings.allowSoftwareFallback) {
        NextRenderersFactory(context).apply {
            setExtensionRendererMode(
                when {
                    settings.preferHardwareDecoder && settings.allowSoftwareFallback ->
                        DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                    !settings.preferHardwareDecoder && settings.allowSoftwareFallback ->
                        DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
                    else -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
                }
            )
            setEnableDecoderFallback(settings.allowSoftwareFallback)
        }
    }

    // Kontrolliert wiederverwendete ExoPlayer-Instanz: wird beim Folgenwechsel nach N Folgen / 2,5 h / Speicherdruck neu aufgebaut
    val exoPlayer = remember(renderersFactory, loadControl, playerGeneration) {
        ExoPlayer.Builder(context, renderersFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(mediaAudioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
    }

    // Echter Android Audio-DSP (Equalizer + LoudnessEnhancer für Stimmen-/Nachtmodus)
    var audioEqualizer by remember { mutableStateOf<Equalizer?>(null) }
    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }

    fun releaseAudioDsp() {
        runCatching { audioEqualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        audioEqualizer = null
        loudnessEnhancer = null
    }

    fun applyAudioPreset(preset: String, sessionId: Int) {
        if (sessionId <= 0) return
        runCatching {
            val eq = audioEqualizer ?: Equalizer(0, sessionId).also { audioEqualizer = it }
            val le = loudnessEnhancer ?: LoudnessEnhancer(sessionId).also { loudnessEnhancer = it }
            val bands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minLv = range[0].toInt()
            val maxLv = range[1].toInt()
            fun clampLv(v: Int): Short = v.coerceIn(minLv, maxLv).toShort()
            for (b in 0 until bands) {
                val frac = if (bands > 1) b.toFloat() / (bands - 1) else 0.5f
                val level = when (preset) {
                    "Stimmen-Boost" -> if (frac in 0.3f..0.75f) (maxLv * 0.55f).toInt() else (minLv * 0.15f).toInt()
                    "Nachtmodus" -> if (frac < 0.25f) -(maxLv * 0.35f).toInt() else if (frac in 0.35f..0.7f) (maxLv * 0.45f).toInt() else 0
                    "Bass-Boost" -> if (frac < 0.3f) (maxLv * 0.65f).toInt() else 0
                    "Kino" -> if (frac < 0.25f || frac > 0.75f) (maxLv * 0.5f).toInt() else (maxLv * 0.15f).toInt()
                    else -> 0
                }
                eq.setBandLevel(b.toShort(), clampLv(level))
            }
            eq.enabled = preset != "Flat"
            when (preset) {
                "Stimmen-Boost" -> {
                    le.setTargetGain(450)
                    le.enabled = true
                }
                "Nachtmodus" -> {
                    le.setTargetGain(650)
                    le.enabled = true
                }
                else -> {
                    le.setTargetGain(0)
                    le.enabled = false
                }
            }
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var retryToken by remember(mediaItem.id) { mutableIntStateOf(0) }
    var sliderDrag by remember(mediaItem.id) { mutableFloatStateOf(-1f) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var shuffleOn by remember { mutableStateOf(false) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }
    var didResumeProgress by remember(mediaItem.id) { mutableStateOf(false) }

    var lastLoadedItem by remember { mutableStateOf<EntenMediaItem?>(null) }

    // System-Speicherdruck-Listener: trimmt sofort Allokator & Bild-Cache und plant Decoder-Reset für den nächsten Folgenwechsel
    DisposableEffect(context, bufferAllocator) {
        val appCtx = context.applicationContext
        val memCallback = object : ComponentCallbacks2 {
            @Suppress("DEPRECATION")
            override fun onTrimMemory(level: Int) {
                if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE || level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
                    scope.launch {
                        val freed = hygieneManager.performSoftCleanup(bufferAllocator, clearTempFiles = level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW)
                        val snap = hygieneManager.captureSnapshot(bufferAllocator)
                        hygieneStats = hygieneStats.copy(
                            cleanupCount = hygieneStats.cleanupCount + 1,
                            lastCleanupAtMs = System.currentTimeMillis(),
                            lastFreedBytesEstimate = freed,
                            lastHeapPercent = snap.heapPercent
                        )
                        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW || TvPlayerCacheHygieneManager.isMemoryPressureHigh(snap.heapUsageRatio, snap.systemLowMemory)) {
                            pendingPressureRecycle = true
                        }
                    }
                }
            }

            override fun onConfigurationChanged(newConfig: Configuration) = Unit

            @Deprecated("Deprecated in Java")
            override fun onLowMemory() {
                pendingPressureRecycle = true
                scope.launch {
                    val freed = hygieneManager.performSoftCleanup(bufferAllocator, clearTempFiles = true)
                    val snap = hygieneManager.captureSnapshot(bufferAllocator)
                    hygieneStats = hygieneStats.copy(
                        cleanupCount = hygieneStats.cleanupCount + 1,
                        lastCleanupAtMs = System.currentTimeMillis(),
                        lastFreedBytesEstimate = freed,
                        lastHeapPercent = snap.heapPercent
                    )
                }
            }
        }
        appCtx.registerComponentCallbacks(memCallback)
        onDispose {
            runCatching { appCtx.unregisterComponentCallbacks(memCallback) }
        }
    }

    // Beim Start und bei jedem Folgenwechsel: alten Stand sichern, DSP/Puffer/Cache bereinigen, ggf. ExoPlayer komplett neu aufbauen
    LaunchedEffect(exoPlayer, mediaItem.id, mediaItem.streamUrl) {
        val previous = lastLoadedItem
        val isEpisodeSwitch = previous != null && previous.id != mediaItem.id
        if (isEpisodeSwitch) {
            val prevPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val prevDur = exoPlayer.duration.coerceAtLeast(0L)
            if (!previous.streamUrl.isNullOrBlank() && prevPos > 0L) {
                latestOnReportProgress(prevPos, prevDur, prevDur > 0L && prevPos >= (prevDur * 0.95).toLong())
            }
            val nextEpCount = hygieneStats.episodesSinceRecycle + 1
            val snap = hygieneManager.captureSnapshot(bufferAllocator)
            val sessionAgeMs = (System.currentTimeMillis() - hygieneStats.sessionStartedMs).coerceAtLeast(0L)
            if (TvPlayerCacheHygieneManager.shouldRecyclePlayerAtBoundary(
                    episodesSinceRecycle = nextEpCount,
                    sessionDurationMs = sessionAgeMs,
                    heapUsageRatio = snap.heapUsageRatio,
                    systemLowMemory = snap.systemLowMemory,
                    pendingPressureFlag = pendingPressureRecycle
                )
            ) {
                // Vollständigen Neuaufbau der ExoPlayer-Instanz auslösen (gibt alle MediaCodec-/FFmpeg-Puffer sicher frei)
                pendingPressureRecycle = false
                releaseAudioDsp()
                val (freed, afterSnap) = hygieneManager.performBoundaryCleanup(bufferAllocator, suggestGcIfHighHeap = true)
                hygieneStats = hygieneStats.copy(
                    cleanupCount = hygieneStats.cleanupCount + 1,
                    fullRecycleCount = hygieneStats.fullRecycleCount + 1,
                    episodesSinceRecycle = 0,
                    sessionStartedMs = System.currentTimeMillis(),
                    lastCleanupAtMs = System.currentTimeMillis(),
                    lastFreedBytesEstimate = freed,
                    lastHeapPercent = afterSnap.heapPercent
                )
                lastLoadedItem = null
                playerGeneration++
                return@LaunchedEffect
            } else {
                releaseAudioDsp()
                hygieneStats = hygieneStats.copy(episodesSinceRecycle = nextEpCount)
            }
        }

        // Puffer der vorigen Folge explizit verwerfen & Caches trimmen (kein RAM-Stau bei 4+ Stunden Serien)
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        val (freed, snapAfter) = hygieneManager.performBoundaryCleanup(bufferAllocator, suggestGcIfHighHeap = isEpisodeSwitch)
        hygieneStats = hygieneStats.copy(
            cleanupCount = hygieneStats.cleanupCount + if (isEpisodeSwitch) 1 else 0,
            lastCleanupAtMs = System.currentTimeMillis(),
            lastFreedBytesEstimate = if (isEpisodeSwitch) freed else hygieneStats.lastFreedBytesEstimate,
            lastHeapPercent = snapAfter.heapPercent
        )

        playerError = null
        currentTracks = Tracks.EMPTY
        didResumeProgress = false
        positionMs = 0L
        durationMs = 0L
        sliderDrag = -1f
        lastLoadedItem = mediaItem

        exoPlayer.setPlaybackSpeed(settings.playbackSpeed)
        exoPlayer.volume = settings.volume.coerceIn(0f, 1f)
        if (settings.preferredAudioLang.isNotBlank() || settings.preferredSubtitleLang.isNotBlank()) {
            val builder = exoPlayer.trackSelectionParameters.buildUpon()
            if (settings.preferredAudioLang.isNotBlank()) {
                builder.setPreferredAudioLanguage(settings.preferredAudioLang)
            }
            if (settings.preferredSubtitleLang.isNotBlank()) {
                builder.setPreferredTextLanguage(settings.preferredSubtitleLang)
            }
            exoPlayer.trackSelectionParameters = builder.build()
        }
        if (!mediaItem.streamUrl.isNullOrBlank()) {
            exoPlayer.setMediaItem(MediaItem.fromUri(mediaItem.streamUrl))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    // Play/Pause-Button erhält beim Öffnen direkt Fokus für sofortige OK-Bedienung
    LaunchedEffect(activeSheet) {
        if (activeSheet == ActivePlayerSheet.NONE) {
            runCatching { playButtonFocusRequester.requestFocus() }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                val cur = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                positionMs = cur
                durationMs = dur
                val active = latestMediaItem
                if (!playing && !active.streamUrl.isNullOrBlank() && cur > 0L) {
                    latestOnReportProgress(cur, dur, false)
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val cur = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                positionMs = cur
                durationMs = dur
                val active = latestMediaItem
                if (playbackState == Player.STATE_READY && !didResumeProgress && dur > 0L) {
                    didResumeProgress = true
                    if (active.progressFraction in 0.01f..0.94f && cur < 5_000L) {
                        val resumeMs = (dur * active.progressFraction).toLong()
                        exoPlayer.seekTo(resumeMs)
                        positionMs = resumeMs
                    }
                } else if (playbackState == Player.STATE_ENDED && !active.streamUrl.isNullOrBlank()) {
                    latestOnReportProgress(dur, dur, true)
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                applyAudioPreset(latestEqPreset, audioSessionId)
            }

            override fun onPlayerError(error: PlaybackException) {
                playerError = "${error.errorCodeName}: ${error.localizedMessage ?: "Stream konnte nicht dekodiert werden."}"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            // Letzten Stand beim Schließen sofort sichern & alle Puffer-/Surface-/DSP-Ressourcen sauber freigeben
            // Guard: Beim gezielten Folgenwechsel-Reset wurde lastLoadedItem bereits geleert und der Stand der vorigen Folge gesichert.
            val finalPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val finalDur = exoPlayer.duration.coerceAtLeast(0L)
            val boundItem = lastLoadedItem
            val active = latestMediaItem
            if (boundItem != null && boundItem.id == active.id && !active.streamUrl.isNullOrBlank() && finalPos > 0L) {
                latestOnReportProgress(finalPos, finalDur, finalDur > 0L && finalPos >= (finalDur * 0.95).toLong())
            }
            releaseAudioDsp()
            exoPlayer.removeListener(listener)
            runCatching { exoPlayer.clearVideoSurface() }
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.release()
            runCatching { bufferAllocator.trim() }
        }
    }

    LaunchedEffect(settings.playbackSpeed) { exoPlayer.setPlaybackSpeed(settings.playbackSpeed) }
    LaunchedEffect(settings.equalizerPreset) { applyAudioPreset(settings.equalizerPreset, exoPlayer.audioSessionId) }
    LaunchedEffect(retryToken) {
        if (retryToken > 0 && !mediaItem.streamUrl.isNullOrBlank()) {
            playerError = null
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }
    // Nur während aktiver Wiedergabe pollen (1s UI-Takt, alle 15s NAS-Sync)
    LaunchedEffect(exoPlayer, isPlaying, mediaItem.streamUrl) {
        if (isPlaying && !mediaItem.streamUrl.isNullOrBlank()) {
            var tick = 0
            while (true) {
                val cur = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(0L)
                positionMs = cur
                durationMs = dur
                tick++
                if (tick % 15 == 0 && cur > 0L) {
                    onReportProgress(cur, dur, dur > 0L && cur >= (dur * 0.95).toLong())
                }
                delay(1_000L)
            }
        }
    }
    // Regelmäßige unterbrechungsfreie Marathon-Cache-Bereinigung (prüft jede Minute; trimmt alle 10 Min. oder ab 68% Heap)
    LaunchedEffect(hygieneManager, bufferAllocator) {
        while (true) {
            delay(60_000L)
            val snap = hygieneManager.captureSnapshot(bufferAllocator)
            val elapsed = (System.currentTimeMillis() - hygieneStats.lastCleanupAtMs).coerceAtLeast(0L)
            if (TvPlayerCacheHygieneManager.shouldRunPeriodicCleanup(elapsed, snap.heapUsageRatio, snap.systemLowMemory)) {
                val freed = hygieneManager.performSoftCleanup(bufferAllocator, clearTempFiles = true)
                val after = hygieneManager.captureSnapshot(bufferAllocator)
                hygieneStats = hygieneStats.copy(
                    cleanupCount = hygieneStats.cleanupCount + 1,
                    lastCleanupAtMs = System.currentTimeMillis(),
                    lastFreedBytesEstimate = freed,
                    lastHeapPercent = after.heapPercent
                )
                if (TvPlayerCacheHygieneManager.isMemoryPressureHigh(after.heapUsageRatio, after.systemLowMemory)) {
                    pendingPressureRecycle = true
                }
            } else {
                hygieneStats = hygieneStats.copy(lastHeapPercent = snap.heapPercent)
            }
        }
    }
    // Echter Sleep-Timer-Countdown
    LaunchedEffect(sleepRemainingSec > 0) {
        while (sleepRemainingSec > 0) {
            delay(1000L)
            sleepRemainingSec = (sleepRemainingSec - 1).coerceAtLeast(0)
            if (sleepRemainingSec == 0) {
                exoPlayer.pause()
                toolNotice = "Sleep-Timer abgelaufen — Wiedergabe pausiert."
            }
        }
    }

    fun playNextFromQueue() {
        if (queueItems.isEmpty()) {
            toolNotice = "Keine weiteren Titel in der Warteschlange."
            return
        }
        val currentIdx = queueItems.indexOfFirst { it.id == mediaItem.id }
        val next = if (shuffleOn && queueItems.size > 1) {
            queueItems.filterNot { it.id == mediaItem.id }.random()
        } else {
            val idx = if (currentIdx >= 0) (currentIdx + 1) % queueItems.size else 0
            queueItems[idx]
        }
        onPlayItem(next)
    }

    fun captureScreenshot() {
        val pv = playerViewRef
        val surface = pv?.videoSurfaceView as? SurfaceView
        if (surface == null || surface.width <= 0 || surface.height <= 0 || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            toolNotice = "Screenshot nur während aktiver Videowiedergabe möglich (Android 8+)."
            return
        }
        val bmp = Bitmap.createBitmap(surface.width, surface.height, Bitmap.Config.ARGB_8888)
        PixelCopy.request(
            surface,
            bmp,
            { result ->
                if (result == PixelCopy.SUCCESS) {
                    scope.launch {
                        val savedName = withContext(Dispatchers.IO) {
                            try {
                                val dir = File(context.cacheDir, "screenshots").apply { mkdirs() }
                                val out = File(dir, "enten_${System.currentTimeMillis()}.png")
                                FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
                                out.name
                            } catch (_: Exception) {
                                null
                            } finally {
                                bmp.recycle()
                            }
                        }
                        toolNotice = if (savedName != null) "Screenshot gespeichert: $savedName" else "Speichern fehlgeschlagen."
                    }
                } else {
                    bmp.recycle()
                    toolNotice = "Screenshot fehlgeschlagen (PixelCopy-Code $result)."
                }
            },
            Handler(Looper.getMainLooper())
        )
    }

    fun enterPip() {
        val activity = context as? Activity
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                activity.enterPictureInPictureMode(params)
            }.onFailure {
                toolNotice = "Bild-in-Bild auf diesem Gerät nicht verfügbar: ${it.localizedMessage}"
            }
        } else {
            toolNotice = "Bild-in-Bild benötigt Android 8+."
        }
    }

    val optionTools = remember(sleepRemainingSec, bookmarks.size, queueItems.size, settings.equalizerPreset, hygieneStats) {
        listOf(
            PlayerOptionTool("equalizer", "Stimmen & Equalizer", "Aktiv: ${settings.equalizerPreset}", Icons.Rounded.GraphicEq),
            PlayerOptionTool("chapters", "Kapitel & Marken", "${bookmarks.size} gespeichert", Icons.AutoMirrored.Rounded.ListAlt),
            PlayerOptionTool("bookmark", "Szene merken", "Aktuelle Position sichern", Icons.Rounded.BookmarkAdd),
            PlayerOptionTool("handover", "Weiterführen", "Übergabe an NAS/Geräte", Icons.Rounded.Devices),
            PlayerOptionTool("watch_together", "Watch Together", "Raum auf NAS starten", Icons.Rounded.Group),
            PlayerOptionTool("queue", "Warteschlange", "${queueItems.size} Titel bereit", Icons.AutoMirrored.Rounded.QueueMusic),
            PlayerOptionTool("pip", "Bild-in-Bild", "Schwebendes PiP-Fenster", Icons.Rounded.PictureInPictureAlt),
            PlayerOptionTool(
                "sleep",
                "Sleep-Timer",
                if (sleepRemainingSec > 0) "Noch ${formatDuration(sleepRemainingSec * 1000L)}" else "Aus",
                Icons.Rounded.Nightlight
            ),
            PlayerOptionTool("shuffle", "Shuffle", "Zufallswiedergabe", Icons.Rounded.Shuffle),
            PlayerOptionTool("repeat", "Wiederholen", "Aus / Ein / Alle", Icons.Rounded.Repeat),
            PlayerOptionTool("screenshot", "Screenshot", "Einzelbild sichern", Icons.Rounded.CameraAlt),
            PlayerOptionTool(
                "cleanup_cache",
                "Cache bereinigen",
                "RAM ${hygieneStats.lastHeapPercent}% · ${hygieneStats.cleanupCount}× gepflegt",
                Icons.Rounded.CleaningServices
            ),
        )
    }

    fun seekBy(deltaMs: Long) {
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        val rawTarget = (exoPlayer.currentPosition + deltaMs).coerceAtLeast(0L)
        val target = if (dur > 0L) rawTarget.coerceAtMost(dur) else rawTarget
        exoPlayer.seekTo(target)
        positionMs = target
    }

    val targetResizeMode = remember(settings.aspectMode) {
        when (settings.aspectMode) {
            "fill" -> AspectRatioFrameLayout.RESIZE_MODE_FILL
            "zoom" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (keyEvent.nativeKeyEvent.keyCode) {
                    android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                    android.view.KeyEvent.KEYCODE_SPACE -> {
                        if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> {
                        exoPlayer.play()
                        true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                        exoPlayer.pause()
                        true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        seekBy(30_000L)
                        true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_REWIND -> {
                        seekBy(-30_000L)
                        true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_NEXT -> {
                        playNextFromQueue()
                        true
                    }
                    android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                        seekBy(-30_000L)
                        true
                    }
                    else -> false
                }
            }
    ) {
        if (!mediaItem.streamUrl.isNullOrBlank()) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        keepScreenOn = true
                        player = exoPlayer
                        resizeMode = targetResizeMode
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        playerViewRef = this
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) view.player = exoPlayer
                    if (view.resizeMode != targetResizeMode) view.resizeMode = targetResizeMode
                    if (playerViewRef !== view) playerViewRef = view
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
                .background(topScrim)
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
                    text = "${if (isPlaying) "Direkte Wiedergabe" else "Pausiert"} · ${mediaItem.resolutionBadge} · ${mediaItem.codecBadge} · ${if (settings.preferHardwareDecoder) "HW+FFmpeg" else "FFmpeg-SW"}" +
                        if (sleepRemainingSec > 0) " · Timer ${formatDuration(sleepRemainingSec * 1000L)}" else "",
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

        // Hinweis-/Fehlerkarte in der Mitte
        val centerMessage = when {
            playerError != null -> playerError
            mediaItem.streamUrl.isNullOrBlank() ->
                "Lokale Vorschau ohne Stream-URL. Verbinde deinen NAS-Server unter Anmeldung, um echte Streams direkt im Enten Player abzuspielen."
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

        // Aufklappbares Sheet: Ton & Untertitel ODER Optionen & Werkzeuge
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
                    .padding(bottom = 178.dp)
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activeSheet == ActivePlayerSheet.OPTIONS && optionsSubView != OptionsSubView.MENU) {
                            IconButton(onClick = { optionsSubView = OptionsSubView.MENU }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück", tint = palette.textPrimary)
                            }
                        }
                        Text(
                            text = when {
                                activeSheet == ActivePlayerSheet.TRACKS -> "Ton & Untertitel"
                                optionsSubView == OptionsSubView.EQUALIZER -> "Stimmen & Equalizer"
                                optionsSubView == OptionsSubView.SLEEP_TIMER -> "Sleep-Timer"
                                optionsSubView == OptionsSubView.BOOKMARKS -> "Kapitel & Szenen-Lesezeichen"
                                optionsSubView == OptionsSubView.QUEUE -> "Warteschlange"
                                else -> "Optionen & Werkzeuge"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.accent300
                        )
                    }
                    IconButton(onClick = { activeSheet = ActivePlayerSheet.NONE }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Menü schließen", tint = palette.textPrimary)
                    }
                }

                if (activeSheet == ActivePlayerSheet.TRACKS) {
                    val audioGroups = currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                    val textGroups = currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
                    Text("Tonspuren (${audioGroups.size})", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    if (audioGroups.isEmpty()) {
                        Text("Keine alternativen Tonspuren im aktuellen Stream.", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                    } else {
                        audioGroups.forEachIndexed { idx, grp ->
                            val fmt = grp.getTrackFormat(0)
                            val label = fmt.label ?: fmt.language?.uppercase() ?: "Spur ${idx + 1}"
                            TvFocusCard(
                                onClick = {
                                    exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                        .buildUpon()
                                        .setOverrideForType(TrackSelectionOverride(grp.mediaTrackGroup, 0))
                                        .build()
                                    toolNotice = "Tonspur gewechselt: $label"
                                },
                                testTag = "audio_track_$idx",
                                containerColor = if (grp.isSelected) palette.accent400.copy(alpha = 0.22f) else palette.surfaceElevated,
                                contentPadding = PaddingValues(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Tonspur ${idx + 1}: $label", color = palette.textPrimary)
                            }
                        }
                    }
                    Text("Untertitel (${textGroups.size})", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                    TvFocusCard(
                        onClick = {
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                .build()
                            toolNotice = "Untertitel deaktiviert."
                        },
                        testTag = "subtitle_track_off",
                        containerColor = if (textGroups.none { it.isSelected }) palette.accent400.copy(alpha = 0.22f) else palette.surfaceElevated,
                        contentPadding = PaddingValues(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Aus", color = palette.textPrimary)
                    }
                    textGroups.forEachIndexed { idx, grp ->
                        val fmt = grp.getTrackFormat(0)
                        val label = fmt.label ?: fmt.language?.uppercase() ?: "Untertitel ${idx + 1}"
                        TvFocusCard(
                            onClick = {
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                    .buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    .setOverrideForType(TrackSelectionOverride(grp.mediaTrackGroup, 0))
                                    .build()
                                toolNotice = "Untertitel aktiviert: $label"
                            },
                            testTag = "subtitle_track_$idx",
                            containerColor = if (grp.isSelected) palette.accent400.copy(alpha = 0.22f) else palette.surfaceElevated,
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Untertitel ${idx + 1}: $label", color = palette.textPrimary)
                        }
                    }
                } else {
                    when (optionsSubView) {
                        OptionsSubView.MENU -> {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = 180.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.height(210.dp)
                            ) {
                                items(optionTools, key = { it.id }) { tool ->
                                    val isActive = (tool.id == "shuffle" && shuffleOn) ||
                                        (tool.id == "repeat" && repeatMode != Player.REPEAT_MODE_OFF) ||
                                        (tool.id == "sleep" && sleepRemainingSec > 0) ||
                                        (tool.id == "equalizer" && settings.equalizerPreset != "Flat")
                                    TvFocusCard(
                                        onClick = {
                                            when (tool.id) {
                                                "equalizer" -> optionsSubView = OptionsSubView.EQUALIZER
                                                "sleep" -> optionsSubView = OptionsSubView.SLEEP_TIMER
                                                "chapters" -> optionsSubView = OptionsSubView.BOOKMARKS
                                                "bookmark" -> {
                                                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                                                    onAddBookmark(pos, "Szene bei ${formatDuration(pos)}")
                                                    toolNotice = "Lesezeichen bei ${formatDuration(pos)} gespeichert."
                                                }
                                                "queue" -> optionsSubView = OptionsSubView.QUEUE
                                                "pip" -> enterPip()
                                                "screenshot" -> captureScreenshot()
                                                "handover" -> {
                                                    val posSec = exoPlayer.currentPosition.coerceAtLeast(0L) / 1000L
                                                    scope.launch { toolNotice = onSendHandover(posSec) }
                                                }
                                                "watch_together" -> {
                                                    scope.launch { toolNotice = onCreateWatchTogether() }
                                                }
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
                                                "cleanup_cache" -> {
                                                    scope.launch {
                                                        val (freed, after) = hygieneManager.performBoundaryCleanup(bufferAllocator, suggestGcIfHighHeap = true)
                                                        hygieneStats = hygieneStats.copy(
                                                            cleanupCount = hygieneStats.cleanupCount + 1,
                                                            lastCleanupAtMs = System.currentTimeMillis(),
                                                            lastFreedBytesEstimate = freed,
                                                            lastHeapPercent = after.heapPercent
                                                        )
                                                        val kb = freed / 1024L
                                                        toolNotice = "Cache & Puffer bereinigt (${kb} KB frei, RAM ${after.heapPercent}%)."
                                                    }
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

                        OptionsSubView.EQUALIZER -> {
                            val presets = listOf("Flat", "Stimmen-Boost", "Nachtmodus", "Bass-Boost", "Kino")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                presets.forEach { preset ->
                                    TvFocusCard(
                                        onClick = {
                                            onUpdateEqPreset(preset)
                                            applyAudioPreset(preset, exoPlayer.audioSessionId)
                                            toolNotice = "Klangprofil aktiv: $preset"
                                        },
                                        testTag = "eq_preset_$preset",
                                        containerColor = if (settings.equalizerPreset == preset) palette.accent400.copy(alpha = 0.25f) else palette.surfaceElevated,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(preset, style = MaterialTheme.typography.labelLarge, color = palette.textPrimary, maxLines = 1)
                                    }
                                }
                            }
                        }

                        OptionsSubView.SLEEP_TIMER -> {
                            val minutes = listOf(0, 15, 30, 45, 60, 90)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                minutes.forEach { m ->
                                    TvFocusCard(
                                        onClick = {
                                            sleepRemainingSec = m * 60
                                            toolNotice = if (m == 0) "Sleep-Timer deaktiviert." else "Sleep-Timer auf $m Min gesetzt."
                                        },
                                        testTag = "sleep_timer_$m",
                                        containerColor = if ((m == 0 && sleepRemainingSec == 0) || (m > 0 && sleepRemainingSec in ((m - 1) * 60 + 1)..(m * 60))) {
                                            palette.accent400.copy(alpha = 0.25f)
                                        } else palette.surfaceElevated,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (m == 0) "Aus" else "${m}m", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                                    }
                                }
                            }
                        }

                        OptionsSubView.BOOKMARKS -> {
                            if (bookmarks.isEmpty()) {
                                Text("Noch keine Lesezeichen für diesen Titel.", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                            } else {
                                LazyColumn(modifier = Modifier.height(170.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(bookmarks, key = { it.id }) { bm ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            TvFocusCard(
                                                onClick = {
                                                    exoPlayer.seekTo(bm.positionMs)
                                                    toolNotice = "Zu ${formatDuration(bm.positionMs)} gesprungen."
                                                },
                                                testTag = "bookmark_jump_${bm.id}",
                                                containerColor = palette.surfaceElevated,
                                                contentPadding = PaddingValues(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("${formatDuration(bm.positionMs)} · ${bm.label}", color = palette.textPrimary)
                                            }
                                            IconButton(onClick = { onRemoveBookmark(bm.id) }) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Löschen", tint = palette.textMuted)
                                            }
                                        }
                                    }
                                }
                            }
                            EntenSecondaryButton(
                                onClick = {
                                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                                    onAddBookmark(pos, "Szene bei ${formatDuration(pos)}")
                                    toolNotice = "Lesezeichen bei ${formatDuration(pos)} hinzugefügt."
                                },
                                testTag = "bookmark_add_now"
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Aktuelle Stelle merken")
                            }
                        }

                        OptionsSubView.QUEUE -> {
                            LazyColumn(modifier = Modifier.height(190.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(queueItems, key = { it.id }) { q ->
                                    TvFocusCard(
                                        onClick = {
                                            activeSheet = ActivePlayerSheet.NONE
                                            onPlayItem(q)
                                        },
                                        testTag = "queue_item_${q.id}",
                                        containerColor = if (q.id == mediaItem.id) palette.accent400.copy(alpha = 0.22f) else palette.surfaceElevated,
                                        contentPadding = PaddingValues(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("${q.title} · ${q.genre} (${q.year})", color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                .background(bottomScrim)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Timeline + Monospace-Zeitanzeige darunter
            val safeDur = durationMs.coerceAtLeast(1L).toFloat()
            val curVal = if (sliderDrag >= 0f) sliderDrag else positionMs.toFloat().coerceIn(0f, safeDur)
            val progressPct = if (durationMs > 0L) ((curVal / safeDur) * 100f).toInt().coerceIn(0, 100) else 0
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = curVal,
                    onValueChange = { sliderDrag = it },
                    onValueChangeFinished = {
                        if (sliderDrag >= 0f) {
                            val targetMs = sliderDrag.toLong()
                            exoPlayer.seekTo(targetMs)
                            positionMs = targetMs
                            sliderDrag = -1f
                            if (!mediaItem.streamUrl.isNullOrBlank()) {
                                onReportProgress(targetMs, durationMs, durationMs > 0L && targetMs >= (durationMs * 0.95).toLong())
                            }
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
                            onReportProgress(durationMs, durationMs, true)
                            toolNotice = "Titel als abgeschlossen markiert & synchronisiert."
                        }
                    )
                }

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
                            onClick = { seekBy(-30_000L) }
                        )
                        Spacer(Modifier.width(70.dp))
                        CapsuleSeekButton(
                            leadingIcon = null,
                            trailingIcon = Icons.Rounded.SkipNext,
                            label = "+30s",
                            contentDescription = "30 Sekunden vor",
                            testTag = "player_forward_button",
                            onClick = { seekBy(30_000L) }
                        )
                    }

                    var playFocused by remember { mutableStateOf(false) }
                    val playBorderColor = if (playFocused) Color.White else palette.accent200.copy(alpha = 0.85f)
                    Box(
                        modifier = Modifier
                            .size(70.dp)
                            .shadow(
                                elevation = 14.dp,
                                shape = CircleShape,
                                ambientColor = palette.accent400,
                                spotColor = palette.accent400
                            )
                            .background(palette.accent400, CircleShape)
                            .border(
                                width = if (playFocused) 3.5.dp else 2.dp,
                                color = playBorderColor,
                                shape = CircleShape
                            )
                            .focusRequester(playButtonFocusRequester)
                            .onFocusChanged { playFocused = it.isFocused }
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
                        onClick = { playNextFromQueue() }
                    )
                }
            }

            // 3. Untere Fußzeile: exakt DEFAULT_PLAYER_BOTTOM_BAR_RIGHT = ['tracks', 'options']
            val audioTrackCount = currentTracks.groups.count { it.type == C.TRACK_TYPE_AUDIO }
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
                            if (activeSheet == ActivePlayerSheet.OPTIONS) {
                                activeSheet = ActivePlayerSheet.NONE
                            } else {
                                optionsSubView = OptionsSubView.MENU
                                activeSheet = ActivePlayerSheet.OPTIONS
                            }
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
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    val mm = if (m < 10L) "0$m" else "$m"
    val ss = if (s < 10L) "0$s" else "$s"
    return if (h > 0L) "$h:$mm:$ss" else "$mm:$ss"
}
