package com.example.data

import android.app.ActivityManager
import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.upstream.DefaultAllocator
import coil.Coil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class TvMemorySnapshot(
    val heapUsedBytes: Long,
    val heapMaxBytes: Long,
    val heapUsageRatio: Float,
    val systemLowMemory: Boolean,
    val allocatorBytes: Long
) {
    val heapPercent: Int get() = (heapUsageRatio * 100f).toInt().coerceIn(0, 100)
}

data class TvHygieneStats(
    val cleanupCount: Int = 0,
    val fullRecycleCount: Int = 0,
    val episodesSinceRecycle: Int = 0,
    val sessionStartedMs: Long = System.currentTimeMillis(),
    val lastCleanupAtMs: Long = 0L,
    val lastFreedBytesEstimate: Long = 0L,
    val lastHeapPercent: Int = 0
)

/**
 * Verwaltet regelmäßige Cache-Bereinigung und Ressourcenfreigabe im Android-TV-Player,
 * damit stundenlange Serien-Marathons (4+ Stunden, viele Folgen hintereinander) ohne
 * Ruckler, Audio-/Decoder-Leaks oder Speicherüberlauf laufen.
 *
 * Wichtige Sicherheitsregeln:
 * - Während aktiver Wiedergabe werden NUR ungenutzte Speichersegmente, Bild-RAM-Caches
 *   und alte temporäre Dateien entfernt (kein Stopp, kein Decoder-Reset, kein aggressives GC).
 * - Ein vollständiger Neuaufbau der ExoPlayer-Instanz (inkl. MediaCodec-/FFmpeg-Freigabe)
 *   erfolgt kontrolliert beim Folgenwechsel (alle [RECYCLE_AFTER_EPISODES] Folgen,
 *   nach [RECYCLE_AFTER_SESSION_MS] oder bei hohem Speicherdruck).
 */
@UnstableApi
class TvPlayerCacheHygieneManager(private val context: Context) {

    fun captureSnapshot(allocator: DefaultAllocator?): TvMemorySnapshot {
        val rt = Runtime.getRuntime()
        val heapMax = rt.maxMemory().coerceAtLeast(1L)
        val heapUsed = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0L)
        val ratio = (heapUsed.toFloat() / heapMax.toFloat()).coerceIn(0f, 1f)

        val lowMem = runCatching {
            val am = context.getSystemService(ActivityManager::class.java)
            if (am != null) {
                val info = ActivityManager.MemoryInfo()
                am.getMemoryInfo(info)
                info.lowMemory
            } else {
                false
            }
        }.getOrDefault(false)

        val allocBytes = runCatching { allocator?.totalBytesAllocated?.toLong() ?: 0L }.getOrDefault(0L)
        return TvMemorySnapshot(
            heapUsedBytes = heapUsed,
            heapMaxBytes = heapMax,
            heapUsageRatio = ratio,
            systemLowMemory = lowMem,
            allocatorBytes = allocBytes
        )
    }

    /**
     * Führt eine unterbrechungsfreie Laufzeit-Bereinigung durch:
     * - Gibt ungenutzte ExoPlayer-Allokator-Segmente frei (`allocator.trim()`)
     * - Leert den Coil-RAM-Bildcache
     * - Bereinigt veraltete temporäre Player-Dateien (Screenshots > 2 h, übergröße Bild-Disk-Cache-Reste)
     */
    suspend fun performSoftCleanup(
        allocator: DefaultAllocator?,
        clearTempFiles: Boolean = true
    ): Long = withContext(Dispatchers.IO) {
        val beforeAlloc = runCatching { allocator?.totalBytesAllocated?.toLong() ?: 0L }.getOrDefault(0L)
        var freedFilesBytes = 0L

        // 1. Ungenutzte Buffer-Segmente im Media3-Allokator freigeben (kein Einfluss auf laufenden Stream)
        withContext(Dispatchers.Main.immediate) {
            runCatching { allocator?.trim() }
            runCatching { Coil.imageLoader(context).memoryCache?.clear() }
        }

        // 2. Temporäre Dateien und überalterte Cache-Einträge bereinigen
        if (clearTempFiles) {
            freedFilesBytes += pruneOldFiles(
                dir = File(context.cacheDir, "screenshots"),
                maxAgeMs = SCREENSHOT_MAX_AGE_MS
            )
            freedFilesBytes += pruneOldFiles(
                dir = File(context.cacheDir, "media3_tv_cache"),
                maxAgeMs = MEDIA_TEMP_MAX_AGE_MS
            )
            freedFilesBytes += capDirectorySize(
                dir = File(context.cacheDir, "enten_tv_img_cache"),
                maxBytes = IMAGE_DISK_CACHE_LIMIT_BYTES
            )
        }

        val afterAlloc = runCatching { allocator?.totalBytesAllocated?.toLong() ?: 0L }.getOrDefault(0L)
        val allocFreed = (beforeAlloc - afterAlloc).coerceAtLeast(0L)
        allocFreed + freedFilesBytes
    }

    /**
     * Bereinigt Cache-Dateien nach einem vollständigen ExoPlayer-Reset (zwischen Folgen).
     * Ruft `Runtime.getRuntime().gc()` ausschließlich nach einem kompletten Release
     * und nur bei tatsächlich hoher Heap-Auslastung auf.
     */
    suspend fun performBoundaryCleanup(
        allocator: DefaultAllocator?,
        suggestGcIfHighHeap: Boolean
    ): Pair<Long, TvMemorySnapshot> {
        val freed = performSoftCleanup(allocator = allocator, clearTempFiles = true)
        val snapshotBeforeGc = captureSnapshot(allocator)
        if (suggestGcIfHighHeap && (snapshotBeforeGc.heapUsageRatio >= GC_SUGGEST_HEAP_RATIO || snapshotBeforeGc.systemLowMemory)) {
            withContext(Dispatchers.IO) {
                runCatching { Runtime.getRuntime().gc() }
            }
        }
        return freed to captureSnapshot(allocator)
    }

    private fun pruneOldFiles(dir: File, maxAgeMs: Long): Long {
        if (!dir.exists() || !dir.isDirectory) return 0L
        val now = System.currentTimeMillis()
        var freed = 0L
        val files = dir.listFiles() ?: return 0L
        for (file in files) {
            if (file.isFile && (now - file.lastModified()) > maxAgeMs) {
                val len = file.length()
                if (runCatching { file.delete() }.getOrDefault(false)) {
                    freed += len
                }
            }
        }
        return freed
    }

    private fun capDirectorySize(dir: File, maxBytes: Long): Long {
        if (!dir.exists() || !dir.isDirectory) return 0L
        val files = dir.listFiles()?.filter { it.isFile }?.sortedBy { it.lastModified() } ?: return 0L
        var total = files.sumOf { it.length() }
        if (total <= maxBytes) return 0L
        var freed = 0L
        for (file in files) {
            if (total <= maxBytes) break
            val len = file.length()
            if (runCatching { file.delete() }.getOrDefault(false)) {
                total -= len
                freed += len
            }
        }
        return freed
    }

    companion object {
        const val PERIODIC_CLEANUP_INTERVAL_MS = 10L * 60L * 1000L // Alle 10 Minuten
        const val RECYCLE_AFTER_EPISODES = 3                       // Nach 3 Folgen vollständiger Decoder-Reset
        const val RECYCLE_AFTER_SESSION_MS = 150L * 60L * 1000L    // Spätestens nach 2,5 Stunden am Stück
        const val SOFT_CLEANUP_HEAP_RATIO = 0.68f                  // Ab 68% Heap proaktiv trimmen
        const val HIGH_MEMORY_PRESSURE_RATIO = 0.80f               // Ab 80% Heap Voll-Reset einplanen
        const val GC_SUGGEST_HEAP_RATIO = 0.75f                    // GC-Hinweis nur beim Folgenwechsel & >= 75%
        private const val SCREENSHOT_MAX_AGE_MS = 2L * 60L * 60L * 1000L
        private const val MEDIA_TEMP_MAX_AGE_MS = 3L * 60L * 60L * 1000L
        private const val IMAGE_DISK_CACHE_LIMIT_BYTES = 40L * 1024L * 1024L

        fun shouldRunPeriodicCleanup(
            elapsedSinceLastCleanupMs: Long,
            heapUsageRatio: Float,
            systemLowMemory: Boolean
        ): Boolean =
            systemLowMemory ||
                heapUsageRatio >= SOFT_CLEANUP_HEAP_RATIO ||
                elapsedSinceLastCleanupMs >= PERIODIC_CLEANUP_INTERVAL_MS

        fun shouldRecyclePlayerAtBoundary(
            episodesSinceRecycle: Int,
            sessionDurationMs: Long,
            heapUsageRatio: Float,
            systemLowMemory: Boolean,
            pendingPressureFlag: Boolean
        ): Boolean =
            pendingPressureFlag ||
                systemLowMemory ||
                episodesSinceRecycle >= RECYCLE_AFTER_EPISODES ||
                sessionDurationMs >= RECYCLE_AFTER_SESSION_MS ||
                heapUsageRatio >= HIGH_MEMORY_PRESSURE_RATIO

        fun isMemoryPressureHigh(heapUsageRatio: Float, systemLowMemory: Boolean): Boolean =
            systemLowMemory || heapUsageRatio >= HIGH_MEMORY_PRESSURE_RATIO
    }
}
