package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.ui.theme.AutoThemeDayTarget
import com.example.ui.theme.AutoThemeMode
import com.example.ui.theme.Design4ColorSelection
import com.example.ui.theme.HomeDesignId
import com.example.ui.theme.ThemePresetId

/**
 * Kompatibel mit den exakten SharedPreferences-Namen und Schlüsseln aus EntenCenter2
 * (MainActivity.kt & SecureVaultHelper.kt), sodass Einstellungen beim In-Place-Update
 * nativ ohne WebView ausgelesen werden können.
 */
class EntenPrefsStore(context: Context) {

    private val legacyPrefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val vaultPrefs: SharedPreferences =
        context.getSharedPreferences(PREFS_VAULT, Context.MODE_PRIVATE)
    private val nativeTvPrefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NATIVE_TV, Context.MODE_PRIVATE)

    fun readSavedServerUrl(): String =
        legacyPrefs.getString(KEY_SAVED_SERVER_URL, "").orEmpty().trim()

    fun saveServerUrl(url: String) {
        legacyPrefs.edit().putString(KEY_SAVED_SERVER_URL, url.trim()).apply()
    }

    fun readPreferredAltPort(): Int =
        legacyPrefs.getInt(KEY_PREFERRED_ALT_PORT, 0)

    fun readHasLegacyVault(): Boolean =
        !vaultPrefs.getString(KEY_MULTI_NAS_VAULT, null).isNullOrBlank()

    fun readLastLaunchedVersion(): String =
        legacyPrefs.getString(KEY_LAST_LAUNCHED_APP_VERSION, "").orEmpty()

    fun saveLastLaunchedVersion(version: String) {
        legacyPrefs.edit().putString(KEY_LAST_LAUNCHED_APP_VERSION, version).apply()
    }

    fun readSharedCertPem(): String =
        legacyPrefs.getString(KEY_SHARED_CERT_PEM, "").orEmpty()

    fun readOnboardingBuffer(): String =
        legacyPrefs.getString(KEY_ONBOARDING_BUFFER, "").orEmpty()

    fun readAllowLocalSelfSignedTls(): Boolean =
        legacyPrefs.getBoolean(KEY_ALLOW_LOCAL_SELF_SIGNED_TLS, true)

    fun readTvBackLongPressEnabled(): Boolean =
        legacyPrefs.getBoolean(KEY_TV_BACK_LONG_PRESS_ENABLED, true)

    fun readStorageConsentGranted(): Boolean =
        legacyPrefs.getBoolean(KEY_STORAGE_CONSENT_GRANTED, false)

    fun savePreferredAltPort(port: Int) {
        if (port in 1..65535) {
            legacyPrefs.edit().putInt(KEY_PREFERRED_ALT_PORT, port).apply()
        }
    }

    fun saveAuthToken(
        token: String,
        encryptor: (String) -> String = de.entencenter.app.SecureVaultHelper::encryptString
    ): Boolean {
        val clean = token.trim()
        if (clean.isEmpty()) {
            nativeTvPrefs.edit().remove(KEY_AUTH_TOKEN_ENC).apply()
            return true
        }
        val encrypted = encryptor(clean)
        if (encrypted.isEmpty()) return false
        nativeTvPrefs.edit().putString(KEY_AUTH_TOKEN_ENC, encrypted).apply()
        return true
    }

    fun readAuthToken(
        decryptor: (String?) -> String = de.entencenter.app.SecureVaultHelper::decryptString
    ): String {
        val raw = nativeTvPrefs.getString(KEY_AUTH_TOKEN_ENC, null) ?: return ""
        return decryptor(raw)
    }

    fun isWebViewMigrationDone(): Boolean =
        nativeTvPrefs.getBoolean(KEY_WEBVIEW_MIGRATION_DONE, false)

    fun markWebViewMigrationDone(done: Boolean) {
        nativeTvPrefs.edit().putBoolean(KEY_WEBVIEW_MIGRATION_DONE, done).apply()
    }

    fun saveMigratedJson(key: String, raw: String) {
        if (raw.isBlank()) return
        nativeTvPrefs.edit().putString(key, raw).apply()
    }

    fun readMigratedJson(key: String): String =
        nativeTvPrefs.getString(key, "").orEmpty()

    fun loadPreferences(): EntenPreferences {
        val presetId = ThemePresetId.fromId(nativeTvPrefs.getString(KEY_THEME_PRESET, null))
        val designRaw = nativeTvPrefs.getString(KEY_HOME_DESIGN, null)
        val homeDesign = HomeDesignId.entries.firstOrNull { it.id == designRaw } ?: HomeDesignId.DESIGN_1
        val autoMode = AutoThemeMode.entries.firstOrNull {
            it.id == nativeTvPrefs.getString(KEY_AUTO_THEME_MODE, null)
        } ?: AutoThemeMode.OFF
        val dayTarget = AutoThemeDayTarget.entries.firstOrNull {
            it.id == nativeTvPrefs.getString(KEY_AUTO_DAY_TARGET, null)
        } ?: AutoThemeDayTarget.LIGHT
        val nightTarget = ThemePresetId.fromId(
            nativeTvPrefs.getString(KEY_AUTO_NIGHT_TARGET, ThemePresetId.CINEMA_AMBER.id)
        )
        return EntenPreferences(
            themePreset = presetId,
            homeDesign = homeDesign,
            autoTheme = com.example.ui.theme.AutoThemeConfig(
                mode = autoMode,
                dayTarget = dayTarget,
                nightTarget = nightTarget,
                dayStartTime = nativeTvPrefs.getString(KEY_AUTO_DAY_START, "07:00") ?: "07:00",
                nightStartTime = nativeTvPrefs.getString(KEY_AUTO_NIGHT_START, "19:00") ?: "19:00"
            ),
            design4Colors = Design4ColorSelection(
                accentHex = nativeTvPrefs.getString(KEY_D4_ACCENT, "#7DA2FF") ?: "#7DA2FF",
                baseHex = nativeTvPrefs.getString(KEY_D4_BASE, "#0E0B1A") ?: "#0E0B1A"
            ),
            design5AccentHex = nativeTvPrefs.getString(KEY_D5_ACCENT, "#93C5FD") ?: "#93C5FD",
            design5BaseHex = nativeTvPrefs.getString(KEY_D5_BASE, "#0A0D18") ?: "#0A0D18",
            tvBackLongPressEnabled = legacyPrefs.getBoolean(KEY_TV_BACK_LONG_PRESS_ENABLED, true),
            allowLocalSelfSignedTls = legacyPrefs.getBoolean(KEY_ALLOW_LOCAL_SELF_SIGNED_TLS, true),
            playerSettings = PlayerSettings(
                preferHardwareDecoder = nativeTvPrefs.getBoolean(KEY_PLAYER_HW, true),
                allowSoftwareFallback = nativeTvPrefs.getBoolean(KEY_PLAYER_SW_FALLBACK, true),
                nightMode = nativeTvPrefs.getString(KEY_PLAYER_NIGHT_MODE, "off") ?: "off",
                subtitleSize = nativeTvPrefs.getString(KEY_PLAYER_SUB_SIZE, "medium") ?: "medium",
                subtitleBackground = nativeTvPrefs.getString(KEY_PLAYER_SUB_BG, "soft") ?: "soft",
                subtitleColor = nativeTvPrefs.getString(KEY_PLAYER_SUB_COLOR, "white") ?: "white",
                subtitleDelayMs = nativeTvPrefs.getInt(KEY_PLAYER_SUB_DELAY, 0),
                sleepTimerMode = nativeTvPrefs.getString(KEY_PLAYER_SLEEP, "off") ?: "off",
                playbackSpeed = nativeTvPrefs.getFloat(KEY_PLAYER_SPEED, 1.0f),
                volume = nativeTvPrefs.getFloat(KEY_PLAYER_VOLUME, 1.0f),
                preferredAudioLang = nativeTvPrefs.getString(KEY_PLAYER_AUDIO_LANG, "") ?: "",
                preferredSubtitleLang = nativeTvPrefs.getString(KEY_PLAYER_SUB_LANG, "") ?: "",
                equalizerPreset = nativeTvPrefs.getString(KEY_PLAYER_EQ, "Flat") ?: "Flat",
                aspectMode = nativeTvPrefs.getString(KEY_PLAYER_ASPECT, "fit") ?: "fit",
                bottomBarIconsOnly = nativeTvPrefs.getBoolean(KEY_PLAYER_ICONS_ONLY, false),
                controlsTimeoutSec = nativeTvPrefs.getInt(KEY_PLAYER_TIMEOUT_SEC, 3),
                seekBackwardSec = nativeTvPrefs.getInt(KEY_PLAYER_SEEK_BACK_SEC, 30),
                seekForwardSec = nativeTvPrefs.getInt(KEY_PLAYER_SEEK_FWD_SEC, 30),
                showSkipIntro = nativeTvPrefs.getBoolean(KEY_PLAYER_SKIP_INTRO, true),
                autoNextCountdownSec = nativeTvPrefs.getInt(KEY_PLAYER_AUTO_NEXT_SEC, 10),
                crossfadeSec = nativeTvPrefs.getInt(KEY_PLAYER_CROSSFADE_SEC, 0),
                replayGainEnabled = nativeTvPrefs.getBoolean(KEY_PLAYER_REPLAY_GAIN, true),
                endlessMixEnabled = nativeTvPrefs.getBoolean(KEY_PLAYER_ENDLESS_MIX, true),
                audioPlayerMode = nativeTvPrefs.getString(KEY_PLAYER_AUDIO_MODE, "internal") ?: "internal"
            )
        )
    }

    fun savePreferences(prefs: EntenPreferences) {
        legacyPrefs.edit()
            .putBoolean(KEY_TV_BACK_LONG_PRESS_ENABLED, prefs.tvBackLongPressEnabled)
            .putBoolean(KEY_ALLOW_LOCAL_SELF_SIGNED_TLS, prefs.allowLocalSelfSignedTls)
            .apply()

        nativeTvPrefs.edit()
            .putString(KEY_THEME_PRESET, prefs.themePreset.id)
            .putString(KEY_HOME_DESIGN, prefs.homeDesign.id)
            .putString(KEY_AUTO_THEME_MODE, prefs.autoTheme.mode.id)
            .putString(KEY_AUTO_DAY_TARGET, prefs.autoTheme.dayTarget.id)
            .putString(KEY_AUTO_NIGHT_TARGET, prefs.autoTheme.nightTarget.id)
            .putString(KEY_AUTO_DAY_START, prefs.autoTheme.dayStartTime)
            .putString(KEY_AUTO_NIGHT_START, prefs.autoTheme.nightStartTime)
            .putString(KEY_D4_ACCENT, prefs.design4Colors.accentHex)
            .putString(KEY_D4_BASE, prefs.design4Colors.baseHex)
            .putString(KEY_D5_ACCENT, prefs.design5AccentHex)
            .putString(KEY_D5_BASE, prefs.design5BaseHex)
            .putBoolean(KEY_PLAYER_HW, prefs.playerSettings.preferHardwareDecoder)
            .putBoolean(KEY_PLAYER_SW_FALLBACK, prefs.playerSettings.allowSoftwareFallback)
            .putString(KEY_PLAYER_NIGHT_MODE, prefs.playerSettings.nightMode)
            .putString(KEY_PLAYER_SUB_SIZE, prefs.playerSettings.subtitleSize)
            .putString(KEY_PLAYER_SUB_BG, prefs.playerSettings.subtitleBackground)
            .putString(KEY_PLAYER_SUB_COLOR, prefs.playerSettings.subtitleColor)
            .putInt(KEY_PLAYER_SUB_DELAY, prefs.playerSettings.subtitleDelayMs)
            .putString(KEY_PLAYER_SLEEP, prefs.playerSettings.sleepTimerMode)
            .putFloat(KEY_PLAYER_SPEED, prefs.playerSettings.playbackSpeed)
            .putFloat(KEY_PLAYER_VOLUME, prefs.playerSettings.volume)
            .putString(KEY_PLAYER_AUDIO_LANG, prefs.playerSettings.preferredAudioLang)
            .putString(KEY_PLAYER_SUB_LANG, prefs.playerSettings.preferredSubtitleLang)
            .putString(KEY_PLAYER_EQ, prefs.playerSettings.equalizerPreset)
            .putString(KEY_PLAYER_ASPECT, prefs.playerSettings.aspectMode)
            .putBoolean(KEY_PLAYER_ICONS_ONLY, prefs.playerSettings.bottomBarIconsOnly)
            .putInt(KEY_PLAYER_TIMEOUT_SEC, prefs.playerSettings.controlsTimeoutSec)
            .putInt(KEY_PLAYER_SEEK_BACK_SEC, prefs.playerSettings.seekBackwardSec)
            .putInt(KEY_PLAYER_SEEK_FWD_SEC, prefs.playerSettings.seekForwardSec)
            .putBoolean(KEY_PLAYER_SKIP_INTRO, prefs.playerSettings.showSkipIntro)
            .putInt(KEY_PLAYER_AUTO_NEXT_SEC, prefs.playerSettings.autoNextCountdownSec)
            .putInt(KEY_PLAYER_CROSSFADE_SEC, prefs.playerSettings.crossfadeSec)
            .putBoolean(KEY_PLAYER_REPLAY_GAIN, prefs.playerSettings.replayGainEnabled)
            .putBoolean(KEY_PLAYER_ENDLESS_MIX, prefs.playerSettings.endlessMixEnabled)
            .putString(KEY_PLAYER_AUDIO_MODE, prefs.playerSettings.audioPlayerMode)
            .apply()
    }

    fun readActiveUserLabel(): String =
        nativeTvPrefs.getString(KEY_ACTIVE_USER, "Gast") ?: "Gast"

    fun saveActiveUserLabel(username: String) {
        nativeTvPrefs.edit().putString(KEY_ACTIVE_USER, username.trim().ifEmpty { "Gast" }).apply()
    }

    fun loadAllBookmarks(): Map<String, List<SceneBookmark>> {
        val raw = nativeTvPrefs.getString(KEY_BOOKMARKS_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val root = org.json.JSONObject(raw)
            val result = mutableMapOf<String, List<SceneBookmark>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val mediaId = keys.next()
                val arr = root.optJSONArray(mediaId) ?: continue
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            SceneBookmark(
                                id = o.optString("id", "bm-$i"),
                                mediaId = mediaId,
                                positionMs = o.optLong("pos", 0L),
                                label = o.optString("label", "Szene"),
                                createdAt = o.optLong("ts", 0L)
                            )
                        )
                    }
                }
                result[mediaId] = list
            }
            result.toMap()
        }.getOrDefault(emptyMap())
    }

    fun saveAllBookmarks(map: Map<String, List<SceneBookmark>>) {
        val root = org.json.JSONObject()
        map.forEach { (mediaId, list) ->
            val arr = org.json.JSONArray()
            list.forEach { bm ->
                arr.put(
                    org.json.JSONObject()
                        .put("id", bm.id)
                        .put("pos", bm.positionMs)
                        .put("label", bm.label)
                        .put("ts", bm.createdAt)
                )
            }
            root.put(mediaId, arr)
        }
        nativeTvPrefs.edit().putString(KEY_BOOKMARKS_JSON, root.toString()).apply()
    }

    fun loadWatchProgress(): Map<String, WatchProgressEntry> {
        val raw = nativeTvPrefs.getString(KEY_WATCH_PROGRESS_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val root = org.json.JSONObject(raw)
            val result = mutableMapOf<String, WatchProgressEntry>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val o = root.optJSONObject(id) ?: continue
                result[id] = WatchProgressEntry(
                    positionFraction = o.optDouble("frac", 0.0).toFloat().coerceIn(0f, 1f),
                    positionMs = o.optLong("posMs", 0L).coerceAtLeast(0L),
                    updatedAtMs = o.optLong("ts", 0L).coerceAtLeast(0L),
                    completed = o.optBoolean("done", false)
                )
            }
            result.toMap()
        }.getOrDefault(emptyMap())
    }

    fun saveWatchProgress(map: Map<String, WatchProgressEntry>) {
        val root = org.json.JSONObject()
        map.forEach { (id, entry) ->
            root.put(
                id,
                org.json.JSONObject()
                    .put("frac", entry.positionFraction.toDouble())
                    .put("posMs", entry.positionMs)
                    .put("ts", entry.updatedAtMs)
                    .put("done", entry.completed)
            )
        }
        nativeTvPrefs.edit().putString(KEY_WATCH_PROGRESS_JSON, root.toString()).apply()
    }

    companion object {
        // Exakte Legacy-Namen aus EntenCenter2
        const val PREFS_NAME = "entencenter_prefs"
        const val PREFS_VAULT = "entencenter_secure_vault"
        const val KEY_MULTI_NAS_VAULT = "multi_nas_vault_v1"
        const val KEY_SAVED_SERVER_URL = "saved_server_url"
        const val KEY_PREFERRED_ALT_PORT = "preferred_alt_port"
        const val KEY_ONBOARDING_BUFFER = "onboarding_buffer_v1"
        const val KEY_SHARED_CERT_PEM = "shared_nas_cert_pem"
        const val KEY_ALLOW_LOCAL_SELF_SIGNED_TLS = "allow_local_self_signed_tls"
        const val KEY_STORAGE_CONSENT_GRANTED = "device_storage_consent_granted"
        const val KEY_TV_BACK_LONG_PRESS_ENABLED = "tv_back_long_press_enabled"
        const val KEY_LAST_LAUNCHED_APP_VERSION = "last_launched_app_version_v1"

        // Neue native TV-Einstellungen (getrennt, zerstören keine alten Felder)
        private const val PREFS_NATIVE_TV = "entencenter_native_tv_prefs"
        private const val KEY_THEME_PRESET = "theme_preset"
        private const val KEY_HOME_DESIGN = "home_design"
        private const val KEY_AUTO_THEME_MODE = "auto_theme_mode"
        private const val KEY_AUTO_DAY_TARGET = "auto_day_target"
        private const val KEY_AUTO_NIGHT_TARGET = "auto_night_target"
        private const val KEY_AUTO_DAY_START = "auto_day_start"
        private const val KEY_AUTO_NIGHT_START = "auto_night_start"
        private const val KEY_D4_ACCENT = "d4_accent"
        private const val KEY_D4_BASE = "d4_base"
        private const val KEY_D5_ACCENT = "d5_accent"
        private const val KEY_D5_BASE = "d5_base"
        private const val KEY_ACTIVE_USER = "active_user"
        private const val KEY_AUTH_TOKEN_ENC = "migrated_auth_token_enc_v1"
        private const val KEY_WEBVIEW_MIGRATION_DONE = "legacy_webview_migration_done_v1"
        private const val KEY_PLAYER_HW = "player_hw"
        private const val KEY_PLAYER_SW_FALLBACK = "player_sw_fallback"
        private const val KEY_PLAYER_NIGHT_MODE = "player_night_mode"
        private const val KEY_PLAYER_SUB_SIZE = "player_sub_size"
        private const val KEY_PLAYER_SUB_BG = "player_sub_bg"
        private const val KEY_PLAYER_SUB_COLOR = "player_sub_color"
        private const val KEY_PLAYER_SUB_DELAY = "player_sub_delay"
        private const val KEY_PLAYER_SLEEP = "player_sleep"
        private const val KEY_PLAYER_SPEED = "player_speed"
        private const val KEY_PLAYER_VOLUME = "player_volume"
        private const val KEY_PLAYER_AUDIO_LANG = "player_audio_lang"
        private const val KEY_PLAYER_SUB_LANG = "player_sub_lang"
        private const val KEY_PLAYER_EQ = "player_eq"
        private const val KEY_PLAYER_ASPECT = "player_aspect"
        private const val KEY_PLAYER_ICONS_ONLY = "player_icons_only"
        private const val KEY_PLAYER_TIMEOUT_SEC = "player_timeout_sec"
        private const val KEY_PLAYER_SEEK_BACK_SEC = "player_seek_back_sec"
        private const val KEY_PLAYER_SEEK_FWD_SEC = "player_seek_fwd_sec"
        private const val KEY_PLAYER_SKIP_INTRO = "player_skip_intro"
        private const val KEY_PLAYER_AUTO_NEXT_SEC = "player_auto_next_sec"
        private const val KEY_PLAYER_CROSSFADE_SEC = "player_crossfade_sec"
        private const val KEY_PLAYER_REPLAY_GAIN = "player_replay_gain"
        private const val KEY_PLAYER_ENDLESS_MIX = "player_endless_mix"
        private const val KEY_PLAYER_AUDIO_MODE = "player_audio_mode"
        private const val KEY_BOOKMARKS_JSON = "player_scene_bookmarks_v1"
        private const val KEY_WATCH_PROGRESS_JSON = "player_watch_progress_v1"

        // Konservierte Raw-Snapshots aus der einmaligen WebView-Migration
        const val KEY_MIGRATED_SAVED_NAS_PROFILE = "migrated_saved_nas_profile_v1"
        const val KEY_MIGRATED_USER_PREFS_RAW = "migrated_user_prefs_raw_v1"
        const val KEY_MIGRATED_DEVICE_ID = "migrated_device_id_v1"
        const val KEY_MIGRATED_HERO_AUTOPLAY = "migrated_hero_slider_autoplay_v1"
        const val KEY_MIGRATED_NATIVE_REPORT_JSON = "migrated_native_report_v1"
        const val KEY_MIGRATED_REPORT_JSON = "migrated_report_v1"
    }
}

data class WatchProgressEntry(
    val positionFraction: Float,
    val positionMs: Long,
    val updatedAtMs: Long,
    val completed: Boolean
)
