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
    val volume: Float = 1.0f,
    val preferredAudioLang: String = "",
    val preferredSubtitleLang: String = "",
    val equalizerPreset: String = "Flat",
    val aspectMode: String = "fit", // fit | fill | zoom
    val bottomBarIconsOnly: Boolean = false,
    val controlsTimeoutSec: Int = 3,
    val seekBackwardSec: Int = 30,
    val seekForwardSec: Int = 30,
    val showSkipIntro: Boolean = true,
    val autoNextCountdownSec: Int = 10,
    val crossfadeSec: Int = 0,
    val replayGainEnabled: Boolean = true,
    val endlessMixEnabled: Boolean = true,
    val audioPlayerMode: String = "internal"
)

data class CalendarEntry(
    val id: String,
    val title: String,
    val episode: String,
    val dateLabel: String,
    val provider: String,
    val isFavorite: Boolean,
    val synopsis: String = "",
    val isAvailableNow: Boolean = false,
    val fsk: Int = 0,
    val posterUrl: String? = null,
    val isManual: Boolean = false
)

enum class AdminSection(val id: String, val label: String, val description: String) {
    OVERVIEW("overview", "Alle Bereiche", "Übersicht über alle Verwaltungsmodule"),
    BROADCAST("broadcast", "Benachrichtigungen", "Mitteilungen an alle NAS-Benutzer senden"),
    ERROR_REPORTS("error-reports", "Fehlermeldungen", "Gemeldete Medienfehler prüfen & bearbeiten"),
    ASSISTANT_AVATAR("assistant-avatar", "Enten-Assistent", "Avatar-Bild des Assistenten verwalten"),
    LIBRARY("library", "NAS-Inhalte & Upload", "Katalogeinträge bearbeiten oder löschen"),
    PROFILES("profiles", "Profile & FSK", "Benutzerkonten und FSK-Limits anlegen"),
    GOOGLE_TV("google-tv", "Google TV & Geräte", "Gekoppelte TV-Geräte & Design-5-Defaults"),
    NETWORK("network", "Netzwerk-Konfig", "LAN/WAN, TLS-Optionen & Fritz!Box-Scan"),
    PATHS("paths", "Pfad-Einstellungen", "Speicherpfade, Tresordatei & Scan-Ordner"),
    TMDB("tmdb", "TMDB API", "Metadaten-API-Schlüssel setzen & testen"),
    AUTH_METHODS("auth-methods", "Anmeldewege", "Erlaubte NAS-Anmeldeprotokolle"),
    USER_STORAGE("user-storage", "Nutzerdaten & Cloud", "NAS- oder Cloud-/WebDAV-Speicher")
}

data class CalendarSearchCandidate(
    val title: String,
    val year: String = "",
    val provider: String = "",
    val genre: String = "",
    val synopsis: String = "",
    val posterUrl: String? = null,
    val sourceLabel: String = ""
)

data class AdminErrorReport(
    val id: String,
    val title: String,
    val message: String,
    val status: String,
    val reporter: String = "",
    val createdAt: String = ""
)

data class AdminLibraryItem(
    val id: String,
    val title: String,
    val kind: String,
    val genre: String,
    val year: Int,
    val fsk: Int,
    val synopsis: String,
    val nasPath: String
)

data class FilmStartEntry(
    val id: String,
    val title: String,
    val releaseDate: String,
    val genre: String,
    val fsk: String,
    val summary: String,
    @DrawableRes val posterRes: Int = 0,
    val posterUrl: String? = null,
    val channel: String = "",
    val provider: String = "",
    val isFavorite: Boolean = false,
    val isReleasedNow: Boolean = false
)

data class SmartHomeLogEntry(
    val id: String,
    val action: String,
    val source: String,
    val message: String,
    val timestamp: String
)

data class SmartHomeSnapshot(
    val googleHomeEnabled: Boolean = false,
    val alexaEnabled: Boolean = false,
    val deviceName: String = "",
    val roomName: String = "",
    val alexaInvocationName: String = "",
    val hasWebhookToken: Boolean = false,
    val webhookTokenPreview: String = "",
    val powerOn: Boolean = false,
    val activeTitle: String = "",
    val volume: Int = 50,
    val muted: Boolean = false,
    val playbackRate: Float = 1.0f,
    val isPlaying: Boolean = false,
    val recentLogs: List<SmartHomeLogEntry> = emptyList()
)

data class GenreStatEntry(
    val genre: String,
    val minutes: Int,
    val count: Int
)

data class StatisticsSnapshot(
    val totalMinutes: Int = 0,
    val weekMinutes: Int = 0,
    val monthMinutes: Int = 0,
    val yearMinutes: Int = 0,
    val moviesWatched: Int = 0,
    val seriesWatched: Int = 0,
    val episodesWatched: Int = 0,
    val topGenres: List<GenreStatEntry> = emptyList(),
    val lastUpdatedIso: String = ""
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
    val status: String,
    val mediaId: String = "",
    val streamUrl: String = "",
    val localPath: String = "",
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L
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
