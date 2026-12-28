package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.EntenPrefsStore
import com.example.data.LegacyMigrationManager
import com.example.ui.theme.AutoThemeDayTarget
import com.example.ui.theme.AutoThemeMode
import com.example.ui.theme.HomeDesignId
import com.example.ui.theme.ThemePresetId
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LegacyMigrationRobolectricTest {

    private val fakeEncrypt: (String) -> String = { "enc:test:$it" }
    private val fakeDecrypt: (String?) -> String = { raw ->
        raw?.removePrefix("enc:test:").orEmpty()
    }

    @Test
    fun `update over EntenCenter2 migrates prefs vault and webview data without deleting old keys`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()

        // 1. Alten Zustand von EntenCenter2 simulieren
        val legacyPrefs = ctx.getSharedPreferences(EntenPrefsStore.PREFS_NAME, Context.MODE_PRIVATE)
        legacyPrefs.edit()
            .putString(EntenPrefsStore.KEY_SAVED_SERVER_URL, "http://192.168.178.55:3000")
            .putInt(EntenPrefsStore.KEY_PREFERRED_ALT_PORT, 3443)
            .putBoolean(EntenPrefsStore.KEY_ALLOW_LOCAL_SELF_SIGNED_TLS, false)
            .putBoolean(EntenPrefsStore.KEY_TV_BACK_LONG_PRESS_ENABLED, false)
            .putBoolean(EntenPrefsStore.KEY_STORAGE_CONSENT_GRANTED, true)
            .putString(EntenPrefsStore.KEY_ONBOARDING_BUFFER, "{\"step\":\"done\"}")
            .putString(EntenPrefsStore.KEY_SHARED_CERT_PEM, "-----BEGIN CERT-----\nABC\n-----END CERT-----")
            .putString(EntenPrefsStore.KEY_LAST_LAUNCHED_APP_VERSION, "2.4.1")
            .commit()

        val vaultPrefs = ctx.getSharedPreferences(EntenPrefsStore.PREFS_VAULT, Context.MODE_PRIVATE)
        vaultPrefs.edit()
            .putString(EntenPrefsStore.KEY_MULTI_NAS_VAULT, "enc:v1:mockIv:mockCipher")
            .commit()

        val vaultJson = JSONObject()
            .put(
                "entries",
                JSONArray().put(
                    JSONObject()
                        .put("id", "nas-1")
                        .put("host", "192.168.178.55")
                        .put("port", "3000")
                        .put("useTls", false)
                )
            )
            .put(
                "secrets",
                JSONObject()
                    .put("nas-1:pass", "enc:v1:iv1:ct1")
                    .put("__saved_nas_profile__:secret", "enc:v1:iv2:ct2")
            )
            .put("updatedAt", "2026-12-20T18:00:00Z")
            .toString()

        val store = EntenPrefsStore(ctx)
        val manager = LegacyMigrationManager(
            context = ctx,
            prefsStore = store,
            encryptor = fakeEncrypt,
            vaultLoader = { vaultJson }
        )

        // 2. Native Quellen migrieren
        val nativeReport = manager.migrateNativeSources()
        assertTrue(nativeReport.succeeded)
        assertTrue(nativeReport.migratedItems.any { it.contains("saved_server_url: http://192.168.178.55:3000") })
        assertTrue(nativeReport.migratedItems.any { it.contains("preferred_alt_port: 3443") })
        assertTrue(nativeReport.migratedItems.any { it.contains("shared_nas_cert_pem: vorhanden") })
        assertTrue(nativeReport.migratedItems.any { it.contains("onboarding_buffer_v1: vorhanden") })
        assertTrue(nativeReport.migratedItems.any { it.contains("device_storage_consent_granted: true") })
        assertTrue(nativeReport.migratedItems.any { it.contains("1 NAS-Einträge, 2 verschlüsselte Secrets") })

        // 3. Einmalige WebView-localStorage-Payload simulieren
        val webPayload = JSONObject()
            .put(
                "entencenter_auth_session",
                JSONObject()
                    .put("token", "nas-live-token-xyz")
                    .put(
                        "user",
                        JSONObject()
                            .put("username", "moa")
                            .put("displayName", "Marc")
                    )
                    .toString()
            )
            .put(
                "entencenter_user_preferences",
                JSONObject()
                    .put("theme", "cinema-amber")
                    .put("tvTheme", "nordic-cyan")
                    .put("tvBackLongPressMode", "fast")
                    .put(
                        "design4Colors",
                        JSONObject()
                            .put("accentColor", "#FFAA00")
                            .put("baseColor", "#111827")
                    )
                    .put(
                        "autoTheme",
                        JSONObject()
                            .put("mode", "time")
                            .put("dayTarget", "light")
                            .put("nightTarget", "emerald-vault")
                            .put("dayStartTime", "08:00")
                            .put("nightStartTime", "20:00")
                    )
                    .toString()
            )
            .put(
                "entencenter_early_theme_cache_v1",
                JSONObject()
                    .put("theme", "nordic-cyan")
                    .put("designVariant", "design4")
                    .toString()
            )
            .put(
                "entencenter_design5_early_cache_v1",
                JSONObject()
                    .put("active", true)
                    .put(
                        "customPalette",
                        JSONObject()
                            .put("accent", "#38BDF8")
                            .put("background", "#081226")
                    )
                    .toString()
            )
            .put(
                "entencenter_bridge_watch_history_v1",
                JSONArray().put(
                    JSONObject()
                        .put("mediaId", "movie-42")
                        .put("watchedSeconds", 900)
                        .put("durationMinutes", 60)
                        .put("positionUpdatedAtMs", 1735000000000L)
                        .put("completed", false)
                ).toString()
            )
            .put(
                "entencenter_multi_nas_vault_v1",
                """{"secrets":{"k1":{"v":1,"alg":"AES-GCM-256","iv":"aa","ct":"bb"}}}"""
            )
            .put(
                "__indexedDbNames",
                JSONArray().put("entencenter_offline_db").put("entencenter_catalog_db")
            )

        val webReport = manager.applyWebStoragePayload(webPayload)
        assertTrue(webReport.succeeded)
        assertTrue(store.isWebViewMigrationDone())

        val combined = manager.loadCombinedReport()
        assertNotNull(combined)
        assertTrue(combined!!.succeeded)
        assertTrue(combined.migratedItems.size >= nativeReport.migratedItems.size + webReport.migratedItems.size)

        println("=== IMPORT-REPORT (SIMULIERTES UPDATE) ===")
        println("STATUS: OK (${combined.migratedItems.size} uebernommen, ${combined.unmigratableItems.size} Hinweise)")
        combined.migratedItems.forEach { println("  [OK] $it") }
        combined.unmigratableItems.forEach { println("  [HINWEIS] $it") }
        println("=========================================")

        // 4. Prüfen: Alle Werte korrekt nativ übernommen
        assertEquals("http://192.168.178.55:3000", store.readSavedServerUrl())
        assertEquals("Marc", store.readActiveUserLabel())
        assertEquals("nas-live-token-xyz", store.readAuthToken(fakeDecrypt))

        val loadedPrefs = store.loadPreferences()
        assertEquals(ThemePresetId.NORDIC_CYAN, loadedPrefs.themePreset)
        assertEquals(HomeDesignId.DESIGN_5, loadedPrefs.homeDesign)
        assertEquals("#FFAA00", loadedPrefs.design4Colors.accentHex)
        assertEquals("#111827", loadedPrefs.design4Colors.baseHex)
        assertEquals("#38BDF8", loadedPrefs.design5AccentHex)
        assertEquals("#081226", loadedPrefs.design5BaseHex)
        assertEquals(AutoThemeMode.TIME, loadedPrefs.autoTheme.mode)
        assertEquals(AutoThemeDayTarget.LIGHT, loadedPrefs.autoTheme.dayTarget)
        assertEquals(ThemePresetId.EMERALD_VAULT, loadedPrefs.autoTheme.nightTarget)
        assertEquals("08:00", loadedPrefs.autoTheme.dayStartTime)
        assertEquals("20:00", loadedPrefs.autoTheme.nightStartTime)
        assertTrue(loadedPrefs.tvBackLongPressEnabled)
        assertFalse(loadedPrefs.allowLocalSelfSignedTls)

        val progress = store.loadWatchProgress()["movie-42"]
        assertEquals(0.25f, progress?.positionFraction ?: 0f, 0.01f)
        assertEquals(900_000L, progress?.positionMs)

        // 5. Ehrliche Meldung zu nicht migrierbaren WebCrypto-/IndexedDB-Werten
        assertTrue(webReport.unmigratableItems.any { it.contains("entencenter_web_keystore_db") })
        assertTrue(webReport.unmigratableItems.any { it.contains("entencenter_offline_db") })

        // 6. Alte Daten wurden NICHT gelöscht
        assertEquals("http://192.168.178.55:3000", legacyPrefs.getString(EntenPrefsStore.KEY_SAVED_SERVER_URL, null))
        assertEquals(3443, legacyPrefs.getInt(EntenPrefsStore.KEY_PREFERRED_ALT_PORT, 0))
        assertEquals("2.4.1", legacyPrefs.getString(EntenPrefsStore.KEY_LAST_LAUNCHED_APP_VERSION, null))
        assertTrue(legacyPrefs.getString(EntenPrefsStore.KEY_SHARED_CERT_PEM, "").orEmpty().contains("CERT"))
        assertEquals("enc:v1:mockIv:mockCipher", vaultPrefs.getString(EntenPrefsStore.KEY_MULTI_NAS_VAULT, null))
    }

    @Test
    fun `vault decryption failure is reported accurately and does not lose raw vault`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val vaultPrefs = ctx.getSharedPreferences(EntenPrefsStore.PREFS_VAULT, Context.MODE_PRIVATE)
        vaultPrefs.edit()
            .putString(EntenPrefsStore.KEY_MULTI_NAS_VAULT, "enc:v1:badIv:badCt")
            .commit()

        val store = EntenPrefsStore(ctx)
        val manager = LegacyMigrationManager(
            context = ctx,
            prefsStore = store,
            encryptor = fakeEncrypt,
            vaultLoader = { "" } // simuliert fehlgeschlagene Keystore-Entschlüsselung
        )

        val report = manager.migrateNativeSources()
        assertFalse(report.succeeded)
        assertNotNull(report.error)
        assertTrue(report.unmigratableItems.any { it.contains("Entschlüsselung fehlgeschlagen") })
        // Alter Roh-Tresor bleibt unverändert
        assertEquals("enc:v1:badIv:badCt", vaultPrefs.getString(EntenPrefsStore.KEY_MULTI_NAS_VAULT, null))
    }

    @Test
    fun `failed webview migration keeps done flag false so next launch retries`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val store = EntenPrefsStore(ctx)
        store.markWebViewMigrationDone(false)

        val manager = LegacyMigrationManager(
            context = ctx,
            prefsStore = store,
            encryptor = { "" }, // simuliert Keystore-Fehler beim Speichern des Tokens
            vaultLoader = { "" }
        )

        val payload = JSONObject().put(
            "entencenter_auth_session",
            JSONObject()
                .put("token", "secret-token")
                .put("user", JSONObject().put("username", "moa"))
                .toString()
        )

        val report = manager.applyWebStoragePayload(payload)
        assertFalse(report.succeeded)
        assertFalse(store.isWebViewMigrationDone())
    }

    @Test
    fun `fallback server url recovered from vault when legacy prefs url is blank`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val legacyPrefs = ctx.getSharedPreferences(EntenPrefsStore.PREFS_NAME, Context.MODE_PRIVATE)
        legacyPrefs.edit().clear().commit()

        val vaultJson = JSONObject()
            .put(
                "entries",
                JSONArray().put(
                    JSONObject()
                        .put("host", "nas.home.local")
                        .put("port", "3443")
                        .put("useTls", true)
                )
            )
            .toString()

        val store = EntenPrefsStore(ctx)
        val manager = LegacyMigrationManager(
            context = ctx,
            prefsStore = store,
            encryptor = fakeEncrypt,
            vaultLoader = { vaultJson }
        )

        val report = manager.migrateNativeSources()
        assertTrue(report.succeeded)
        assertEquals("https://nas.home.local:3443", store.readSavedServerUrl())
        assertTrue(report.migratedItems.any { it.contains("Fallback-NAS-URL aus Tresor übernommen: https://nas.home.local:3443") })
    }

    @Test
    fun `design2 is detected via silver-glass theme, customTheme activeFor, and earlyTheme designVariant`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val store = EntenPrefsStore(ctx)
        val manager = LegacyMigrationManager(ctx, store, fakeEncrypt) { "" }

        // Fall 1: silver-glass in entencenter_user_preferences
        val p1 = JSONObject().put(
            "entencenter_user_preferences",
            JSONObject().put("theme", "silver-glass").toString()
        )
        assertTrue(manager.applyWebStoragePayload(p1).succeeded)
        assertEquals(HomeDesignId.DESIGN_2, store.loadPreferences().homeDesign)

        // Fall 2: customTheme.activeFor == "design2"
        val p2 = JSONObject().put(
            "entencenter_user_preferences",
            JSONObject()
                .put("theme", "cinema-amber")
                .put("customTheme", JSONObject().put("activeFor", "design2"))
                .toString()
        )
        assertTrue(manager.applyWebStoragePayload(p2).succeeded)
        assertEquals(HomeDesignId.DESIGN_2, store.loadPreferences().homeDesign)

        // Fall 3: entencenter_early_theme_cache_v1.designVariant == "design2"
        val p3 = JSONObject().put(
            "entencenter_early_theme_cache_v1",
            JSONObject().put("designVariant", "design2").toString()
        )
        assertTrue(manager.applyWebStoragePayload(p3).succeeded)
        assertEquals(HomeDesignId.DESIGN_2, store.loadPreferences().homeDesign)
    }

    @Test
    fun `all persisted player settings and scene bookmarks are migrated and unstored fields are disclosed`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val store = EntenPrefsStore(ctx)
        val manager = LegacyMigrationManager(ctx, store, fakeEncrypt) { "" }

        val userPrefs = JSONObject()
            .put("playerNightMode", "voice")
            .put("playerSubtitleSize", "xlarge")
            .put("playerSubtitleBg", "box")
            .put("playerSubtitleColor", "amber")
            .put("playerEqualizerPreset", "cinema")
            .put("playerControlsTimeoutSec", 7)
            .put("playerSeekBackwardSec", 15)
            .put("playerSeekForwardSec", 45)
            .put("playerShowSkipIntro", false)
            .put("playerAutoNextCountdownSec", 20)
            .put("playerCrossfadeSec", 4)
            .put("playerReplayGainEnabled", false)
            .put("playerEndlessMixEnabled", false)
            .put("playerBottomBarDisplayMode", "icons_only")
            .put("audioPlayerMode", "external")
            .put("playerVolume", 0.75)
            .put("playbackRate", 1.25)
            .put("preferredAudioLanguage", "de")
            .put("preferredSubtitleLanguage", "en")

        val bookmarks = JSONObject().put(
            "entencenter_bookmarks_movie-99",
            JSONArray().put(
                JSONObject()
                    .put("id", "bm-ec2-1")
                    .put("timeSec", 123.5)
                    .put("label", "Lieblingsszene")
            ).toString()
        )

        val payload = JSONObject()
            .put("entencenter_user_preferences", userPrefs.toString())
            .put("__bookmarks", bookmarks)

        val report = manager.applyWebStoragePayload(payload)
        assertTrue(report.succeeded)

        val ps = store.loadPreferences().playerSettings
        assertEquals("voice", ps.nightMode)
        assertEquals("xlarge", ps.subtitleSize)
        assertEquals("box", ps.subtitleBackground)
        assertEquals("amber", ps.subtitleColor)
        assertEquals("Kino", ps.equalizerPreset)
        assertEquals(7, ps.controlsTimeoutSec)
        assertEquals(15, ps.seekBackwardSec)
        assertEquals(45, ps.seekForwardSec)
        assertFalse(ps.showSkipIntro)
        assertEquals(20, ps.autoNextCountdownSec)
        assertEquals(4, ps.crossfadeSec)
        assertFalse(ps.replayGainEnabled)
        assertFalse(ps.endlessMixEnabled)
        assertTrue(ps.bottomBarIconsOnly)
        assertEquals("external", ps.audioPlayerMode)
        assertEquals(0.75f, ps.volume, 0.01f)
        assertEquals(1.25f, ps.playbackSpeed, 0.01f)
        assertEquals("de", ps.preferredAudioLang)
        assertEquals("en", ps.preferredSubtitleLang)

        val bm = store.loadAllBookmarks()["movie-99"]
        assertNotNull(bm)
        assertEquals(1, bm!!.size)
        assertEquals(123_500L, bm.first().positionMs)
        assertEquals("Lieblingsszene", bm.first().label)

        assertTrue(
            report.unmigratableItems.any { it.contains("Lautstärke") && it.contains("Ton-/Untertitelspur") }
        )
    }
}

