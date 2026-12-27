package com.example.data

import androidx.annotation.DrawableRes
import com.example.ui.theme.AutoThemeConfig
import com.example.ui.theme.Design4ColorSelection
import com.example.ui.theme.HomeDesignId
import com.example.ui.theme.ThemePresetId

enum class EntenRoute(val routeId: String, val label: String, val subtitle: String) {
    HOME("home", "EntenTheke", "Filme, Serien und zuletzt gesehene Inhalte"),
    LIBRARY("library", "EntenTheke", "Filme, Serien, Musik und Bilder vom NAS"),
    DOWNLOADS("downloads", "Enten Download", "Offline-Dateien & Warteschlange"),
    CALENDAR("calendar", "Serienkalender", "Neue Folgen & Ausstrahlungstermine"),
    FILMSTARTS("filmstarts", "Filmstarts", "Kommende Kinostarts & Trailer"),
    STATISTICS("statistics", "Statistiken", "Sehverlauf, Top-Genres & Enten Wrapped"),
    NOTIFICATIONS("notifications", "Benachrichtigungen", "System-, Film- & Admin-Hinweise"),
    ASSISTANT("chat", "Enten-Assistent", "Frag die Ente — Chat, Sprache & Bildgenerator"),
    VISION("vision", "Bild-Scanner", "Bilder erkennen & Medieninfos analysieren"),
    SMARTHOME("smarthome", "Smart Home", "Szenen, Heimkino & Webhooks"),
    PROFILE("profile", "Profil", "Designs, Farbschemata & Player-Einstellungen"),
    UPDATE("about-update", "Update", "GitHub Releases & direkte APK-Installation"),
    ADMIN("admin", "Admin-Bereich", "Profile, FSK, NAS-Inhalte & Datei-Upload"),
    LOGIN("login", "Anmeldung", "NAS-Server, Profilwahl & QR-Code"),
    PLAYER("player", "Enten Player", "Native Media3/ExoPlayer-Wiedergabe")
}

enum class MediaCategory(val id: String, val label: String) {
    ALL("all", "Alle"),
    MOVIE("movie", "Filme"),
    SERIES("series", "Serien"),
    MUSIC("music", "Musik"),
    IMAGE("image", "Bilder"),
    WATCHLIST("watchlist", "Merkliste"),
    CONTINUE("continue", "Weiterschauen")
}

data class EntenMediaItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val category: MediaCategory,
    val year: Int,
    val genre: String,
    val rating: Float,
    val durationMinutes: Int,
    val progressFraction: Float = 0f,
    val streamUrl: String? = null,
    val imageUrl: String? = null,
    @DrawableRes val posterRes: Int,
    @DrawableRes val backdropRes: Int = posterRes,
    val isInWatchlist: Boolean = false,
    val isFavorite: Boolean = false,
    val resolutionBadge: String = "1080p",
    val codecBadge: String = "H.265",
    val isDemoPreview: Boolean = false
)

data class PlayerSettings(
    val preferHardwareDecoder: Boolean = true,
    val allowSoftwareFallback: Boolean = true,
    val nightMode: String = "off", // off | voice | night
    val subtitleSize: String = "medium", // small | medium | large | xlarge
    val subtitleBackground: String = "soft", // none | soft | dark | box
    val subtitleColor: String = "white", // white | amber | cyan
    val subtitleDelayMs: Int = 0,
    val sleepTimerMode: String = "off", // off | 15 | 30 | 45 | 60 | 90 | end_of_item | clock
    val playbackSpeed: Float = 1.0f,
    val equalizerPreset: String = "Flat",
    val aspectMode: String = "fit", // fit | fill | zoom
    val bottomBarIconsOnly: Boolean = false
)

data class CalendarEntry(
    val id: String,
    val title: String,
    val episode: String,
    val dateLabel: String,
    val provider: String,
    val isFavorite: Boolean
)

data class FilmStartEntry(
    val id: String,
    val title: String,
    val releaseDate: String,
    val genre: String,
    val fsk: String,
    val summary: String,
    @DrawableRes val posterRes: Int
)

data class NotificationItem(
    val id: String,
    val title: String,
    val body: String,
    val type: String, // maintenance | media | general
    val timestampLabel: String,
    val isRead: Boolean = false
)

data class DownloadEntry(
    val id: String,
    val title: String,
    val sizeLabel: String,
    val progress: Float,
    val status: String
)

data class ChatMessage(
    val id: String,
    val role: String, // user | model
    val text: String,
    val modelLabel: String = "",
    val imageBytes: ByteArray? = null,
    val timestampLabel: String = ""
)

data class SceneBookmark(
    val id: String,
    val mediaId: String,
    val positionMs: Long,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class AppUpdateInfo(
    val tagName: String,
    val releaseName: String,
    val notes: String,
    val apkUrl: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val publishedAt: String
)

data class NasStatus(
    val serverUrl: String = "",
    val isConnected: Boolean = false,
    val latencyMs: Int? = null,
    val lastError: String? = null,
    val activeUser: String = "Gast",
    val isDemoMode: Boolean = true
)

data class EntenPreferences(
    val themePreset: ThemePresetId = ThemePresetId.CINEMA_AMBER,
    val homeDesign: HomeDesignId = HomeDesignId.DESIGN_1,
    val autoTheme: AutoThemeConfig = AutoThemeConfig(),
    val design4Colors: Design4ColorSelection = Design4ColorSelection(),
    val design5AccentHex: String = "#93C5FD",
    val design5BaseHex: String = "#0A0D18",
    val tvBackLongPressEnabled: Boolean = true,
    val allowLocalSelfSignedTls: Boolean = true,
    val playerSettings: PlayerSettings = PlayerSettings()
)
