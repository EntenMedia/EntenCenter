package com.example.data

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.example.ui.theme.AutoThemeDayTarget
import com.example.ui.theme.AutoThemeMode
import com.example.ui.theme.Design4ColorSelection
import com.example.ui.theme.HomeDesignId
import com.example.ui.theme.ThemePresetId
import de.entencenter.app.SecureVaultHelper
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicBoolean

data class MigrationReport(
    val succeeded: Boolean,
    val migratedItems: List<String> = emptyList(),
    val unmigratableItems: List<String> = emptyList(),
    val error: String? = null
)

/**
 * Übernimmt beim ersten TV-Start nach einem Update über EntenCenter2 alle Daten:
 * 1. SharedPreferences (`entencenter_prefs`) — direkt nativ, unverändert beibehalten.
 * 2. Verschlüsselter Tresor (`entencenter_secure_vault` via `SecureVaultHelper`, Android Keystore).
 * 3. Einmalige, unsichtbare WebView auf exakt derselben Herkunft (`https://app.entencenter.local/`),
 *    um `localStorage` (`entencenter_auth_session`, `entencenter_user_preferences`,
 *    Design-Caches, `entencenter_saved_nas_profile_v1`, Sehverlauf etc.) nativ zu sichern.
 *    Danach wird die WebView vollständig zerstört (`stopLoading`, `destroy`) — alte Daten werden
 *    niemals gelöscht. Bei Fehlern bleibt das Flag offen, sodass der nächste Start erneut versucht.
 */
class LegacyMigrationManager(
    private val context: Context,
    private val prefsStore: EntenPrefsStore = EntenPrefsStore(context),
    private val encryptor: (String) -> String = SecureVaultHelper::encryptString,
    private val vaultLoader: (Context) -> String = SecureVaultHelper::loadMultiNasVault
) {

    fun migrateNativeSources(): MigrationReport {
        val migrated = mutableListOf<String>()
        val unmigratable = mutableListOf<String>()

        val serverUrl = prefsStore.readSavedServerUrl()
        if (serverUrl.isNotBlank()) {
            migrated.add("saved_server_url: $serverUrl")
        } else {
            unmigratable.add("saved_server_url (entencenter_prefs): leer / nicht gesetzt")
        }

        val altPort = prefsStore.readPreferredAltPort()
        if (altPort > 0) {
            migrated.add("preferred_alt_port: $altPort")
        }

        if (prefsStore.readSharedCertPem().isNotBlank()) {
            migrated.add("shared_nas_cert_pem: vorhanden (Inhalt nicht im Protokoll ausgegeben)")
        }

        if (prefsStore.readOnboardingBuffer().isNotBlank()) {
            migrated.add("onboarding_buffer_v1: vorhanden")
        }

        val allowTls = prefsStore.readAllowLocalSelfSignedTls()
        migrated.add("allow_local_self_signed_tls: $allowTls")

        val backLongPress = prefsStore.readTvBackLongPressEnabled()
        migrated.add("tv_back_long_press_enabled: $backLongPress")

        val storageConsent = prefsStore.readStorageConsentGranted()
        migrated.add("device_storage_consent_granted: $storageConsent")

        val lastVersion = prefsStore.readLastLaunchedVersion()
        if (lastVersion.isNotBlank()) {
            migrated.add("last_launched_app_version_v1: $lastVersion")
        }

        // Android-Keystore-Tresor (AES-256-GCM) direkt auslesen ohne alte Daten anzufassen
        val hasRawVault = prefsStore.readHasLegacyVault()
        val vaultRaw = runCatching { vaultLoader(context) }.getOrDefault("")
        var vaultError: String? = null
        when {
            !hasRawVault && vaultRaw.isBlank() -> {
                unmigratable.add("entencenter_secure_vault (multi_nas_vault_v1): kein Tresor vorhanden")
            }
            hasRawVault && vaultRaw.isBlank() -> {
                vaultError = "SecureVaultHelper konnte multi_nas_vault_v1 nicht entschlüsseln."
                unmigratable.add("entencenter_secure_vault (multi_nas_vault_v1): Entschlüsselung fehlgeschlagen (Android-Keystore)")
            }
            else -> {
                runCatching {
                    val obj = JSONObject(vaultRaw)
                    val entries = obj.optJSONArray("entries")
                    val entryCount = entries?.length() ?: 0
                    val secretsCount = obj.optJSONObject("secrets")?.length() ?: 0
                    val updatedAt = obj.optString("updatedAt", "").trim()
                    val meta = if (updatedAt.isNotBlank()) ", Stand $updatedAt" else ""
                    migrated.add(
                        "SecureVaultHelper (multi_nas_vault_v1): entschlüsselt ($entryCount NAS-Einträge, $secretsCount verschlüsselte Secrets$meta)"
                    )
                    if (serverUrl.isBlank() && entries != null && entries.length() > 0) {
                        val first = entries.optJSONObject(0)
                        val host = first?.optString("host", "").orEmpty().trim()
                        val port = first?.optString("port", "").orEmpty().trim()
                        val useTls = first?.optBoolean("useTls", false) == true
                        if (host.isNotBlank()) {
                            val scheme = if (useTls) "https" else "http"
                            val candidate = if (port.isNotBlank()) "$scheme://$host:$port" else "$scheme://$host"
                            prefsStore.saveServerUrl(candidate)
                            migrated.add("Fallback-NAS-URL aus Tresor übernommen: $candidate")
                        }
                    }
                }.onFailure {
                    vaultError = "Tresor-JSON nicht lesbar: ${it.localizedMessage ?: it.javaClass.simpleName}"
                    unmigratable.add("entencenter_secure_vault (multi_nas_vault_v1): JSON nicht lesbar")
                }
            }
        }

        val report = MigrationReport(
            succeeded = vaultError == null,
            migratedItems = migrated,
            unmigratableItems = unmigratable,
            error = vaultError
        )
        prefsStore.saveMigratedJson(EntenPrefsStore.KEY_MIGRATED_NATIVE_REPORT_JSON, serializeReport(report))
        return report
    }

    fun loadCombinedReport(): MigrationReport? {
        val native = parseSavedReport(prefsStore.readMigratedJson(EntenPrefsStore.KEY_MIGRATED_NATIVE_REPORT_JSON))
        val web = parseSavedReport(prefsStore.readMigratedJson(EntenPrefsStore.KEY_MIGRATED_REPORT_JSON))
        if (native == null && web == null) return null
        val migrated = buildList {
            native?.migratedItems?.let(::addAll)
            web?.migratedItems?.let(::addAll)
        }
        val unmigratable = buildList {
            native?.unmigratableItems?.let(::addAll)
            web?.unmigratableItems?.let(::addAll)
        }
        val ok = (native?.succeeded ?: true) && (web?.succeeded ?: true)
        val err = listOfNotNull(native?.error, web?.error).joinToString(" | ").ifBlank { null }
        return MigrationReport(
            succeeded = ok,
            migratedItems = migrated,
            unmigratableItems = unmigratable,
            error = err
        )
    }

    private fun serializeReport(report: MigrationReport): String =
        JSONObject()
            .put("succeeded", report.succeeded)
            .put("migrated", JSONArray(report.migratedItems))
            .put("unmigratable", JSONArray(report.unmigratableItems))
            .apply { if (!report.error.isNullOrBlank()) put("error", report.error) }
            .toString()

    private fun parseSavedReport(raw: String): MigrationReport? {
        if (raw.isBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val migArr = obj.optJSONArray("migrated")
            val unArr = obj.optJSONArray("unmigratable")
            val migrated = buildList {
                if (migArr != null) for (i in 0 until migArr.length()) add(migArr.optString(i))
            }.filter { it.isNotBlank() }
            val unmigratable = buildList {
                if (unArr != null) for (i in 0 until unArr.length()) add(unArr.optString(i))
            }.filter { it.isNotBlank() }
            MigrationReport(
                succeeded = obj.optBoolean("succeeded", false),
                migratedItems = migrated,
                unmigratableItems = unmigratable,
                error = obj.optString("error", "").ifBlank { null }
            )
        }.getOrNull()
    }

    /**
     * Übernimmt ein aus `localStorage` der alten Origin gelesenes JSON-Objekt vollständig nativ.
     * Rein auf JVM/Robolectric testbar, ohne WebView zu starten.
     */
    fun applyWebStoragePayload(payload: JSONObject): MigrationReport {
        val migrated = mutableListOf<String>()
        val unmigratable = mutableListOf<String>()

        return try {
            // 1. Login-Session & Bearer-Token (`entencenter_auth_session` / Legacy `marcente_auth_session`)
            val sessionRaw = payload.optString("entencenter_auth_session", "")
                .ifBlank { payload.optString("marcente_auth_session", "") }
            if (sessionRaw.isNotBlank()) {
                val session = JSONObject(sessionRaw)
                val token = session.optString("token", "").trim()
                val userObj = session.optJSONObject("user")
                val displayName = userObj?.optString("displayName", "").orEmpty().trim()
                val username = userObj?.optString("username", "").orEmpty().trim()
                val activeLabel = displayName.ifBlank { username }
                if (activeLabel.isNotBlank()) {
                    prefsStore.saveActiveUserLabel(activeLabel)
                    migrated.add("Benutzerprofil ($activeLabel)")
                }
                if (token.isNotBlank()) {
                    val stored = prefsStore.saveAuthToken(token, encryptor)
                    if (stored) {
                        migrated.add("NAS-Login-Token (verschlüsselt übernommen)")
                    } else {
                        unmigratable.add("NAS-Login-Token: Verschlüsselung fehlgeschlagen (erneuter Versuch beim nächsten Start)")
                        return MigrationReport(
                            succeeded = false,
                            migratedItems = migrated,
                            unmigratableItems = unmigratable,
                            error = "Android Keystore konnte Token nicht verschlüsseln."
                        )
                    }
                }
            }

            // 2. NAS-Server-URL & Alt-Port Fallbacks aus localStorage
            val storedUrl = prefsStore.readSavedServerUrl()
            val lsBaseUrl = payload.optString("entencenter_nas_base_url", "").trim()
            val savedProfileRaw = payload.optString("entencenter_saved_nas_profile_v1", "")
            if (savedProfileRaw.isNotBlank()) {
                prefsStore.saveMigratedJson(EntenPrefsStore.KEY_MIGRATED_SAVED_NAS_PROFILE, savedProfileRaw)
                migrated.add("Gespeichertes NAS-Profil (entencenter_saved_nas_profile_v1)")
                runCatching {
                    val profile = JSONObject(savedProfileRaw)
                    if (storedUrl.isBlank()) {
                        val profileUrl = profile.optString("serverUrl", "").trim()
                        if (profileUrl.isNotBlank()) {
                            prefsStore.saveServerUrl(profileUrl)
                            migrated.add("NAS-URL aus gespeicherter Verbindung")
                        }
                    }
                    if (prefsStore.readActiveUserLabel() == "Gast") {
                        val pUser = profile.optString("appDisplayName", "")
                            .ifBlank { profile.optString("appUsername", "") }.trim()
                        if (pUser.isNotBlank()) prefsStore.saveActiveUserLabel(pUser)
                    }
                }
            }
            if (prefsStore.readSavedServerUrl().isBlank() && lsBaseUrl.isNotBlank()) {
                prefsStore.saveServerUrl(lsBaseUrl)
                migrated.add("NAS-URL (entencenter_nas_base_url)")
            }
            val altPortRaw = payload.optString("entencenter_preferred_alt_port", "").trim()
            altPortRaw.toIntOrNull()?.let { port ->
                if (prefsStore.readPreferredAltPort() <= 0 && port in 1..65535) {
                    prefsStore.savePreferredAltPort(port)
                    migrated.add("Alternativ-Port ($port)")
                }
            }

            // 3. Design-, Theme-, Auto-Theme- und Player-Einstellungen
            var prefs = prefsStore.loadPreferences()
            var prefsChanged = false

            val userPrefsRaw = payload.optString("entencenter_user_preferences", "")
            if (userPrefsRaw.isNotBlank()) {
                prefsStore.saveMigratedJson(EntenPrefsStore.KEY_MIGRATED_USER_PREFS_RAW, userPrefsRaw)
                val up = JSONObject(userPrefsRaw)
                val themeRaw = up.optString("tvTheme", "").ifBlank { up.optString("theme", "") }
                if (themeRaw.isNotBlank()) {
                    val preset = ThemePresetId.fromId(themeRaw)
                    prefs = prefs.copy(themePreset = preset)
                    // Korrekte Erkennung für Design 2/3/4/5 auch anhand des aktiven EC2-Presets
                    when (themeRaw) {
                        "silver-glass" -> prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_2)
                        "obsidian-gold" -> prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_3)
                        "nachtviolett" -> prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_4)
                        "design5" -> prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_5)
                    }
                    prefsChanged = true
                }
                val customActiveFor = up.optJSONObject("customTheme")?.optString("activeFor", "").orEmpty()
                when (customActiveFor) {
                    "design2" -> { prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_2); prefsChanged = true }
                    "design3" -> { prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_3); prefsChanged = true }
                    "design5" -> { prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_5); prefsChanged = true }
                }
                // Alle gespeicherten Player-Einstellungen aus entencenter_user_preferences übernehmen
                var ps = prefs.playerSettings
                val migratedPlayerFields = mutableListOf<String>()
                up.optString("playerNightMode", "").takeIf { it in listOf("off", "voice", "night") }?.let {
                    ps = ps.copy(nightMode = it); migratedPlayerFields.add("Nachtmodus=$it")
                }
                up.optString("playerSubtitleSize", "").takeIf { it in listOf("small", "medium", "large", "xlarge") }?.let {
                    ps = ps.copy(subtitleSize = it); migratedPlayerFields.add("UT-Größe=$it")
                }
                up.optString("playerSubtitleBg", "").takeIf { it in listOf("none", "soft", "dark", "box") }?.let {
                    ps = ps.copy(subtitleBackground = it); migratedPlayerFields.add("UT-Hintergrund=$it")
                }
                up.optString("playerSubtitleColor", "").takeIf { it in listOf("white", "amber", "cyan") }?.let {
                    ps = ps.copy(subtitleColor = it); migratedPlayerFields.add("UT-Farbe=$it")
                }
                up.optString("playerEqualizerPreset", "").takeIf { it.isNotBlank() }?.let { rawEq ->
                    val mapped = when (rawEq.lowercase()) {
                        "off", "flat" -> "Flat"
                        "voice", "vocal", "speech" -> "Stimmen-Boost"
                        "night" -> "Nachtmodus"
                        "bass" -> "Bass-Boost"
                        "cinema", "movie" -> "Kino"
                        else -> rawEq
                    }
                    ps = ps.copy(equalizerPreset = mapped); migratedPlayerFields.add("EQ=$mapped")
                }
                if (up.has("playerControlsTimeoutSec")) {
                    val t = up.optInt("playerControlsTimeoutSec", ps.controlsTimeoutSec).coerceIn(0, 60)
                    ps = ps.copy(controlsTimeoutSec = t); migratedPlayerFields.add("HUD-Timeout=${t}s")
                }
                if (up.has("playerSeekBackwardSec")) {
                    val s = up.optInt("playerSeekBackwardSec", ps.seekBackwardSec).coerceIn(5, 120)
                    ps = ps.copy(seekBackwardSec = s); migratedPlayerFields.add("Zurück=${s}s")
                }
                if (up.has("playerSeekForwardSec")) {
                    val s = up.optInt("playerSeekForwardSec", ps.seekForwardSec).coerceIn(5, 120)
                    ps = ps.copy(seekForwardSec = s); migratedPlayerFields.add("Vor=${s}s")
                }
                if (up.has("playerShowSkipIntro")) {
                    ps = ps.copy(showSkipIntro = up.optBoolean("playerShowSkipIntro", true))
                    migratedPlayerFields.add("Intro-Überspringen=${ps.showSkipIntro}")
                }
                if (up.has("playerAutoNextCountdownSec")) {
                    val c = up.optInt("playerAutoNextCountdownSec", ps.autoNextCountdownSec).coerceIn(0, 60)
                    ps = ps.copy(autoNextCountdownSec = c); migratedPlayerFields.add("Auto-Next=${c}s")
                }
                if (up.has("playerCrossfadeSec")) {
                    val cf = up.optInt("playerCrossfadeSec", ps.crossfadeSec).coerceIn(0, 12)
                    ps = ps.copy(crossfadeSec = cf); migratedPlayerFields.add("Crossfade=${cf}s")
                }
                if (up.has("playerReplayGainEnabled")) {
                    ps = ps.copy(replayGainEnabled = up.optBoolean("playerReplayGainEnabled", true))
                    migratedPlayerFields.add("ReplayGain=${ps.replayGainEnabled}")
                }
                if (up.has("playerEndlessMixEnabled")) {
                    ps = ps.copy(endlessMixEnabled = up.optBoolean("playerEndlessMixEnabled", true))
                    migratedPlayerFields.add("Endlos-Mix=${ps.endlessMixEnabled}")
                }
                up.optString("playerBottomBarDisplayMode", "").takeIf { it.isNotBlank() }?.let { mode ->
                    ps = ps.copy(bottomBarIconsOnly = mode == "icons_only")
                    migratedPlayerFields.add("Player-Leiste=$mode")
                }
                up.optString("audioPlayerMode", "").takeIf { it in listOf("internal", "external") }?.let { mode ->
                    ps = ps.copy(audioPlayerMode = mode)
                    migratedPlayerFields.add("Audio-Player=$mode")
                }
                // Optionale Felder (falls in künftigen/erweiterten EC2-Versionen gespeichert)
                if (up.has("playerVolume")) {
                    val vol = up.optDouble("playerVolume", ps.volume.toDouble()).toFloat().coerceIn(0f, 1f)
                    ps = ps.copy(volume = vol); migratedPlayerFields.add("Lautstärke=${(vol * 100).toInt()}%")
                }
                if (up.has("playbackRate") || up.has("playerPlaybackRate")) {
                    val rate = up.optDouble("playbackRate", up.optDouble("playerPlaybackRate", ps.playbackSpeed.toDouble())).toFloat().coerceIn(0.5f, 2.5f)
                    ps = ps.copy(playbackSpeed = rate); migratedPlayerFields.add("Tempo=${rate}x")
                }
                up.optString("preferredAudioLanguage", up.optString("playerAudioTrack", "")).takeIf { it.isNotBlank() }?.let {
                    ps = ps.copy(preferredAudioLang = it); migratedPlayerFields.add("Tonspur=$it")
                }
                up.optString("preferredSubtitleLanguage", up.optString("playerSubtitleTrack", "")).takeIf { it.isNotBlank() }?.let {
                    ps = ps.copy(preferredSubtitleLang = it); migratedPlayerFields.add("Untertitel=$it")
                }
                if (migratedPlayerFields.isNotEmpty()) {
                    prefs = prefs.copy(playerSettings = ps)
                    prefsChanged = true
                    migrated.add("Player-Einstellungen (${migratedPlayerFields.joinToString(", ")})")
                }
                up.optJSONObject("design4Colors")?.let { d4 ->
                    val acc = d4.optString("accentColor", "").ifBlank { d4.optString("accentHex", "") }
                    val base = d4.optString("baseColor", "").ifBlank { d4.optString("baseHex", "") }
                    if (acc.isNotBlank() || base.isNotBlank()) {
                        prefs = prefs.copy(
                            design4Colors = Design4ColorSelection(
                                accentHex = acc.ifBlank { prefs.design4Colors.accentHex },
                                baseHex = base.ifBlank { prefs.design4Colors.baseHex }
                            )
                        )
                        prefsChanged = true
                    }
                }
                up.optJSONObject("design5Config")?.let { d5 ->
                    val acc = d5.optString("accentColor", "")
                    val base = d5.optString("baseColor", "")
                    if (acc.isNotBlank() || base.isNotBlank()) {
                        prefs = prefs.copy(
                            design5AccentHex = acc.ifBlank { prefs.design5AccentHex },
                            design5BaseHex = base.ifBlank { prefs.design5BaseHex }
                        )
                        prefsChanged = true
                    }
                }
                up.optJSONObject("customTheme")?.optJSONObject("design5")?.let { d5c ->
                    val acc = d5c.optString("accent", "")
                    val bg = d5c.optString("background", "")
                    if (acc.isNotBlank() || bg.isNotBlank()) {
                        prefs = prefs.copy(
                            design5AccentHex = acc.ifBlank { prefs.design5AccentHex },
                            design5BaseHex = bg.ifBlank { prefs.design5BaseHex }
                        )
                        prefsChanged = true
                    }
                }
                up.optJSONObject("autoTheme")?.let { auto ->
                    val mode = AutoThemeMode.entries.firstOrNull { it.id == auto.optString("mode", "") }
                    val dayTarget = AutoThemeDayTarget.entries.firstOrNull { it.id == auto.optString("dayTarget", "") }
                    val nightTargetRaw = auto.optString("nightTarget", "")
                    prefs = prefs.copy(
                        autoTheme = prefs.autoTheme.copy(
                            mode = mode ?: prefs.autoTheme.mode,
                            dayTarget = dayTarget ?: prefs.autoTheme.dayTarget,
                            nightTarget = if (nightTargetRaw.isNotBlank()) ThemePresetId.fromId(nightTargetRaw) else prefs.autoTheme.nightTarget,
                            dayStartTime = auto.optString("dayStartTime", prefs.autoTheme.dayStartTime),
                            nightStartTime = auto.optString("nightStartTime", prefs.autoTheme.nightStartTime)
                        )
                    )
                    prefsChanged = true
                }
                if (up.has("tvBackLongPressMode")) {
                    prefs = prefs.copy(tvBackLongPressEnabled = up.optString("tvBackLongPressMode") == "fast")
                    prefsChanged = true
                }
                migrated.add("Benutzereinstellungen (entencenter_user_preferences)")
            }

            // Früher Design-Cache (design1 / design2 / design3 / design4)
            val earlyThemeRaw = payload.optString("entencenter_early_theme_cache_v1", "")
            if (earlyThemeRaw.isNotBlank()) {
                val early = JSONObject(earlyThemeRaw)
                val themeRaw = early.optString("theme", "")
                val variant = early.optString("designVariant", "")
                if (themeRaw.isNotBlank() && userPrefsRaw.isBlank()) {
                    prefs = prefs.copy(themePreset = ThemePresetId.fromId(themeRaw))
                    prefsChanged = true
                }
                when (variant) {
                    "design2" -> { prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_2); prefsChanged = true }
                    "design3" -> { prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_3); prefsChanged = true }
                    "design4" -> { prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_4); prefsChanged = true }
                    "design5" -> { prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_5); prefsChanged = true }
                    else -> if (themeRaw == "silver-glass") {
                        prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_2)
                        prefsChanged = true
                    }
                }
                early.optJSONObject("design4Colors")?.let { d4 ->
                    val acc = d4.optString("accentColor", "")
                    val base = d4.optString("baseColor", "")
                    if (acc.isNotBlank() || base.isNotBlank()) {
                        prefs = prefs.copy(
                            design4Colors = Design4ColorSelection(
                                accentHex = acc.ifBlank { prefs.design4Colors.accentHex },
                                baseHex = base.ifBlank { prefs.design4Colors.baseHex }
                            )
                        )
                        prefsChanged = true
                    }
                }
                migrated.add("Design-Auswahl (entencenter_early_theme_cache_v1 -> ${prefs.homeDesign.id})")
            }

            // Design-5-Cache (hat Vorrang, wenn active == true)
            val d5Raw = payload.optString("entencenter_design5_early_cache_v1", "")
            if (d5Raw.isNotBlank()) {
                val d5 = JSONObject(d5Raw)
                if (d5.optBoolean("active", false)) {
                    prefs = prefs.copy(homeDesign = HomeDesignId.DESIGN_5)
                    d5.optJSONObject("design5Config")?.let { cfg ->
                        val acc = cfg.optString("accentColor", "")
                        val base = cfg.optString("baseColor", "")
                        if (acc.isNotBlank()) prefs = prefs.copy(design5AccentHex = acc)
                        if (base.isNotBlank()) prefs = prefs.copy(design5BaseHex = base)
                    }
                    d5.optJSONObject("customPalette")?.let { cp ->
                        val acc = cp.optString("accent", "")
                        val bg = cp.optString("background", "")
                        if (acc.isNotBlank()) prefs = prefs.copy(design5AccentHex = acc)
                        if (bg.isNotBlank()) prefs = prefs.copy(design5BaseHex = bg)
                    }
                    prefsChanged = true
                    migrated.add("Design-5-Kachellayout & Farben")
                }
            }

            if (prefsChanged) {
                prefsStore.savePreferences(prefs)
            }

            // 4. Geräte-ID & Hero-Slider-Einstellung
            payload.optString("entencenter_device_id", "").takeIf { it.isNotBlank() }?.let {
                prefsStore.saveMigratedJson(EntenPrefsStore.KEY_MIGRATED_DEVICE_ID, it)
                migrated.add("Geräte-ID")
            }
            payload.optString("entencenter_hero_slider_autoplay", "").takeIf { it.isNotBlank() }?.let {
                prefsStore.saveMigratedJson(EntenPrefsStore.KEY_MIGRATED_HERO_AUTOPLAY, it)
                migrated.add("Hero-Slider-Autoplay-Einstellung")
            }

            // 5. Sehverlauf aus localStorage in WatchProgressEntry übernehmen (falls vorhanden)
            val watchRaw = payload.optString("entencenter_bridge_watch_history_v1", "")
            if (watchRaw.isNotBlank()) {
                val merged = prefsStore.loadWatchProgress().toMutableMap()
                val added = parseWatchHistoryInto(watchRaw, merged)
                if (added > 0) {
                    prefsStore.saveWatchProgress(merged)
                    migrated.add("Sehverlauf ($added Titel)")
                }
            }

            // 5b. Szenen-Lesezeichen (`entencenter_bookmarks_*`) übernehmen
            val bookmarksObj = payload.optJSONObject("__bookmarks")
            if (bookmarksObj != null && bookmarksObj.length() > 0) {
                val allBm = prefsStore.loadAllBookmarks().toMutableMap()
                var bmCount = 0
                val bmKeys = bookmarksObj.keys()
                while (bmKeys.hasNext()) {
                    val mediaKey = bmKeys.next().removePrefix("entencenter_bookmarks_")
                    val rawArr = bookmarksObj.optString("entencenter_bookmarks_$mediaKey", "")
                    runCatching {
                        val arr = JSONArray(rawArr)
                        val existing = allBm[mediaKey].orEmpty().toMutableList()
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val posMs = (o.optDouble("timeSec", o.optDouble("positionSec", 0.0)) * 1000.0).toLong()
                            val label = o.optString("label", "Szene").ifBlank { "Szene" }
                            val id = o.optString("id", "mig-bm-$i-$posMs")
                            if (existing.none { it.id == id }) {
                                existing.add(SceneBookmark(id = id, mediaId = mediaKey, positionMs = posMs, label = label))
                                bmCount++
                            }
                        }
                        allBm[mediaKey] = existing.sortedBy { it.positionMs }
                    }
                }
                if (bmCount > 0) {
                    prefsStore.saveAllBookmarks(allBm)
                    migrated.add("Szenen-Lesezeichen ($bmCount Einträge)")
                }
            }

            // 6. Ehrlich dokumentieren, was technisch nicht nativ lesbar oder in EntenCenter2 nicht dauerhaft gespeichert ist
            if (payload.optString("entencenter_multi_nas_vault_v1", "").contains("\"alg\":\"AES-GCM-256\"")) {
                unmigratable.add(
                    "WebCrypto-Schlüssel in IndexedDB (entencenter_web_keystore_db): nicht exportierbar; " +
                        "Android-Keystore-Kopie in SecureVaultHelper wird stattdessen nativ entschlüsselt."
                )
            }
            val idbNames = payload.optJSONArray("__indexedDbNames")
            if (idbNames != null) {
                for (i in 0 until idbNames.length()) {
                    when (val name = idbNames.optString(i)) {
                        "entencenter_offline_db" -> unmigratable.add("IndexedDB entencenter_offline_db: Offline-Videodateien bleiben im WebView-Speicher für Handy/Tablet erhalten")
                        "entencenter_catalog_db", "entencenter_ondevice_db" -> unmigratable.add("IndexedDB $name: temporärer Katalog-/Puffer-Cache (wird frisch vom NAS geladen)")
                    }
                }
            }
            unmigratable.add("Player-Lautstärke, Wiedergabetempo sowie zuletzt gewählte Ton-/Untertitelspur: in EntenCenter2 nur im temporären Player-Zustand gehalten (nicht in localStorage gespeichert) — nur falls zukünftig vorhanden, werden sie automatisch übernommen")
            unmigratable.add("sessionStorage (entencenter_manual_logout): nur für eine Sitzung gültig, nicht dauerhaft")

            val report = MigrationReport(succeeded = true, migratedItems = migrated, unmigratableItems = unmigratable)
            prefsStore.saveMigratedJson(
                EntenPrefsStore.KEY_MIGRATED_REPORT_JSON,
                JSONObject()
                    .put("succeeded", true)
                    .put("migrated", JSONArray(migrated))
                    .put("unmigratable", JSONArray(unmigratable))
                    .toString()
            )
            prefsStore.markWebViewMigrationDone(true)
            report
        } catch (e: Exception) {
            // Bei Fehler NICHT als erledigt markieren -> automatischer Neuversuch beim nächsten Start
            MigrationReport(
                succeeded = false,
                migratedItems = migrated,
                unmigratableItems = unmigratable,
                error = e.localizedMessage ?: e.javaClass.simpleName
            )
        }
    }

    private fun parseWatchHistoryInto(raw: String, target: MutableMap<String, WatchProgressEntry>): Int {
        var added = 0
        runCatching {
            val trimmed = raw.trim()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    if (mergeWatchEntry(o, o.optString("mediaId", o.optString("id", "")), target)) added++
                }
            } else if (trimmed.startsWith("{")) {
                val root = JSONObject(trimmed)
                val keys = root.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val o = root.optJSONObject(key) ?: continue
                    if (mergeWatchEntry(o, o.optString("mediaId", key), target)) added++
                }
            }
        }
        return added
    }

    private fun mergeWatchEntry(o: JSONObject, id: String, target: MutableMap<String, WatchProgressEntry>): Boolean {
        if (id.isBlank()) return false
        val completed = o.optBoolean("completed", false)
        val watchedSec = o.optLong("watchedSeconds", (o.optDouble("watchedMinutes", 0.0) * 60.0).toLong())
        val durMin = o.optInt("durationMinutes", o.optInt("totalDurationMinutes", 0))
        val frac = when {
            completed -> 1f
            o.has("progressFraction") -> o.optDouble("progressFraction", 0.0).toFloat()
            durMin > 0 -> (watchedSec.toFloat() / (durMin * 60f))
            else -> 0f
        }.coerceIn(0f, 1f)
        val ts = o.optLong("positionUpdatedAtMs", 0L)
        val existing = target[id]
        if (existing == null || ts >= existing.updatedAtMs) {
            target[id] = WatchProgressEntry(frac, watchedSec * 1000L, ts, completed)
            return true
        }
        return false
    }

    /**
     * Startet beim allerersten TV-Start genau einmal eine unsichtbare WebView auf exakt derselben
     * Herkunft (`https://app.entencenter.local/`), liest alle alten `localStorage`-Werte aus,
     * speichert sie nativ und zerstört die WebView sofort vollständig ohne alte Daten zu löschen.
     */
    @SuppressLint("SetJavaScriptEnabled")
    fun runOneTimeWebViewMigration(onComplete: (MigrationReport) -> Unit) {
        if (prefsStore.isWebViewMigrationDone()) return

        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            val finished = AtomicBoolean(false)
            var webView: WebView? = null

            fun cleanupAndFinish(report: MigrationReport) {
                if (!finished.compareAndSet(false, true)) return
                mainHandler.removeCallbacksAndMessages(null)
                runCatching {
                    webView?.stopLoading()
                    webView?.loadUrl("about:blank")
                    webView?.clearHistory()
                    webView?.removeAllViews()
                    webView?.destroy()
                }
                webView = null
                onComplete(report)
            }

            // Sicherheits-Timeout: schließt WebView garantiert und versucht beim nächsten Start erneut
            mainHandler.postDelayed(
                {
                    cleanupAndFinish(
                        MigrationReport(
                            succeeded = false,
                            error = "Zeitüberschreitung beim Lesen der WebView-Daten — wird beim nächsten Start wiederholt."
                        )
                    )
                },
                4_500L
            )

            try {
                val assetLoader = WebViewAssetLoader.Builder()
                    .setDomain(APP_HOST)
                    .addPathHandler("/") { _ ->
                        WebResourceResponse(
                            "text/html",
                            "UTF-8",
                            ByteArrayInputStream(BLANK_MIGRATION_HTML.toByteArray(Charsets.UTF_8))
                        )
                    }
                    .build()

                val wv = WebView(context.applicationContext).apply {
                    visibility = View.GONE
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    @Suppress("DEPRECATION")
                    settings.databaseEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val url = request?.url ?: return null
                            return if (url.host.equals(APP_HOST, ignoreCase = true)) {
                                assetLoader.shouldInterceptRequest(url)
                            } else {
                                null
                            }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (url == null || !url.startsWith("https://$APP_HOST/")) return
                            view?.evaluateJavascript(EXTRACTION_JS) { rawJson ->
                                val report = parseJsResult(rawJson)
                                cleanupAndFinish(report)
                            }
                        }
                    }
                }
                webView = wv
                wv.loadUrl("https://$APP_HOST/migration_bridge.html")
            } catch (e: Exception) {
                cleanupAndFinish(
                    MigrationReport(
                        succeeded = false,
                        error = "WebView-Migration fehlgeschlagen: ${e.localizedMessage ?: e.javaClass.simpleName}"
                    )
                )
            }
        }
    }

    private fun parseJsResult(rawJsString: String?): MigrationReport {
        if (rawJsString.isNullOrBlank() || rawJsString == "null") {
            return MigrationReport(
                succeeded = false,
                error = "Leere Antwort aus WebView-localStorage — wird beim nächsten Start wiederholt."
            )
        }
        return try {
            // evaluateJavascript liefert JSON-kodierten String -> sauber entpacken
            val unwrapped = JSONArray("[$rawJsString]").getString(0)
            applyWebStoragePayload(JSONObject(unwrapped))
        } catch (e: Exception) {
            MigrationReport(
                succeeded = false,
                error = "Ungültiges JSON aus WebView-localStorage: ${e.localizedMessage ?: e.javaClass.simpleName}"
            )
        }
    }

    companion object {
        const val APP_HOST = "app.entencenter.local"
        private const val BLANK_MIGRATION_HTML = "<!doctype html><html><head><meta charset=\"utf-8\"></head><body></body></html>"

        private val EXTRACTION_JS = """
            (function() {
              var keys = [
                'entencenter_auth_session',
                'marcente_auth_session',
                'entencenter_nas_base_url',
                'entencenter_preferred_alt_port',
                'entencenter_saved_nas_profile_v1',
                'entencenter_user_preferences',
                'entencenter_early_theme_cache_v1',
                'entencenter_design5_early_cache_v1',
                'entencenter_device_id',
                'entencenter_hero_slider_autoplay',
                'entencenter_multi_nas_vault_v1',
                'entencenter_bridge_watch_history_v1'
              ];
              var out = {};
              for (var i = 0; i < keys.length; i++) {
                try {
                  var v = window.localStorage.getItem(keys[i]);
                  if (v !== null) out[keys[i]] = v;
                } catch (e) {}
              }
              try {
                var bm = {};
                var bmCount = 0;
                for (var j = 0; j < window.localStorage.length; j++) {
                  var k = window.localStorage.key(j);
                  if (k && k.indexOf('entencenter_bookmarks_') === 0) {
                    var bv = window.localStorage.getItem(k);
                    if (bv !== null) { bm[k] = bv; bmCount++; }
                  }
                }
                if (bmCount > 0) out['__bookmarks'] = bm;
              } catch (e) {}
              return JSON.stringify(out);
            })();
        """.trimIndent()
    }
}
