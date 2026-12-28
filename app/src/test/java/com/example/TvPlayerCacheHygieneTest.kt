package com.example

import com.example.data.TvPlayerCacheHygieneManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TvPlayerCacheHygieneTest {

    @Test
    fun periodicCleanup_triggersAfterTenMinutesOrHighHeapOrLowMemory() {
        // Under all thresholds: no cleanup needed
        assertFalse(
            TvPlayerCacheHygieneManager.shouldRunPeriodicCleanup(
                elapsedSinceLastCleanupMs = 5L * 60L * 1000L,
                heapUsageRatio = 0.45f,
                systemLowMemory = false
            )
        )
        // Elapsed >= 10 minutes
        assertTrue(
            TvPlayerCacheHygieneManager.shouldRunPeriodicCleanup(
                elapsedSinceLastCleanupMs = TvPlayerCacheHygieneManager.PERIODIC_CLEANUP_INTERVAL_MS,
                heapUsageRatio = 0.40f,
                systemLowMemory = false
            )
        )
        // High heap >= 68%
        assertTrue(
            TvPlayerCacheHygieneManager.shouldRunPeriodicCleanup(
                elapsedSinceLastCleanupMs = 60_000L,
                heapUsageRatio = 0.70f,
                systemLowMemory = false
            )
        )
        // System low memory
        assertTrue(
            TvPlayerCacheHygieneManager.shouldRunPeriodicCleanup(
                elapsedSinceLastCleanupMs = 10_000L,
                heapUsageRatio = 0.30f,
                systemLowMemory = true
            )
        )
    }

    @Test
    fun recycleAtBoundary_triggersOnEpisodesSessionAgePressureOrLowMemory() {
        // Early marathon, low RAM: reuse ExoPlayer instance
        assertFalse(
            TvPlayerCacheHygieneManager.shouldRecyclePlayerAtBoundary(
                episodesSinceRecycle = 2,
                sessionDurationMs = 90L * 60L * 1000L,
                heapUsageRatio = 0.55f,
                systemLowMemory = false,
                pendingPressureFlag = false
            )
        )
        // 3 consecutive episodes -> full recycle
        assertTrue(
            TvPlayerCacheHygieneManager.shouldRecyclePlayerAtBoundary(
                episodesSinceRecycle = 3,
                sessionDurationMs = 90L * 60L * 1000L,
                heapUsageRatio = 0.50f,
                systemLowMemory = false,
                pendingPressureFlag = false
            )
        )
        // 2.5h session age -> full recycle
        assertTrue(
            TvPlayerCacheHygieneManager.shouldRecyclePlayerAtBoundary(
                episodesSinceRecycle = 1,
                sessionDurationMs = TvPlayerCacheHygieneManager.RECYCLE_AFTER_SESSION_MS,
                heapUsageRatio = 0.40f,
                systemLowMemory = false,
                pendingPressureFlag = false
            )
        )
        // Pending memory pressure callback -> full recycle
        assertTrue(
            TvPlayerCacheHygieneManager.shouldRecyclePlayerAtBoundary(
                episodesSinceRecycle = 1,
                sessionDurationMs = 20L * 60L * 1000L,
                heapUsageRatio = 0.40f,
                systemLowMemory = false,
                pendingPressureFlag = true
            )
        )
        // Heap >= 80% -> full recycle
        assertTrue(
            TvPlayerCacheHygieneManager.shouldRecyclePlayerAtBoundary(
                episodesSinceRecycle = 1,
                sessionDurationMs = 20L * 60L * 1000L,
                heapUsageRatio = 0.82f,
                systemLowMemory = false,
                pendingPressureFlag = false
            )
        )
    }
}
