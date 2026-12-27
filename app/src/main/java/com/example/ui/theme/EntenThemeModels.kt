package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class ThemePresetId(val id: String, val label: String, val isDark: Boolean) {
    CINEMA_AMBER("cinema-amber", "Cinema Amber", true),
    NORDIC_CYAN("nordic-cyan", "Nordic Cyan", true),
    EMERALD_VAULT("emerald-vault", "Emerald Vault", true),
    CRIMSON_PREMIERE("crimson-premiere", "Crimson Premiere", true),
    AMETHYST_STUDIO("amethyst-studio", "Amethyst Studio", true),
    SILVER_GLASS("silver-glass", "Silver Glass", true),
    OBSIDIAN_GOLD("obsidian-gold", "Obsidian Gold", true),
    NACHTVIOLETT("nachtviolett", "Nachtviolett (Design 4)", true),
    DESIGN5("design5", "Kachel-Home (Design 5)", true),
    LIGHT("light", "Heller Modus", false),
    HIGH_CONTRAST("high-contrast", "Hoher Kontrast", true);

    companion object {
        fun fromId(raw: String?): ThemePresetId =
            entries.firstOrNull { it.id == raw } ?: CINEMA_AMBER
    }
}

enum class HomeDesignId(val id: String, val label: String, val subtitle: String) {
    DESIGN_1("design1", "Design 1", "Klassische Kino-Startseite"),
    DESIGN_2("design2", "Design 2", "Kompakte Medienreihen"),
    DESIGN_3("design3", "Design 3", "Farbige Kategorie-Akzente"),
    DESIGN_4("design4", "Design 4", "Nachtviolett mit eigenem Akzent"),
    DESIGN_5("design5", "Design 5", "Anpassbares Kachelraster (12 Kacheln)")
}

enum class AutoThemeMode(val id: String, val label: String) {
    OFF("off", "Aus"),
    TIME("time", "Nach Uhrzeit"),
    LOCATION("location", "Nach Sonnenstand")
}

enum class AutoThemeDayTarget(val id: String, val label: String) {
    LIGHT("light", "Heller Modus"),
    HIGH_CONTRAST("high-contrast", "Hoher Kontrast")
}

data class AutoThemeConfig(
    val mode: AutoThemeMode = AutoThemeMode.OFF,
    val dayTarget: AutoThemeDayTarget = AutoThemeDayTarget.LIGHT,
    val nightTarget: ThemePresetId = ThemePresetId.CINEMA_AMBER,
    val dayStartTime: String = "07:00",
    val nightStartTime: String = "19:00",
)

enum class Design5TileSize(val id: String, val spanCols: Int, val spanRows: Int) {
    ONE_BY_ONE("1x1", 1, 1),
    TWO_BY_ONE("2x1", 2, 1),
    ONE_BY_TWO("1x2", 1, 2),
    TWO_BY_TWO("2x2", 2, 2),
    THREE_BY_TWO("3x2", 3, 2)
}

enum class Design5TileId(val id: String, val label: String, val shortInfo: String) {
    CONTINUE("continue", "Weiterschauen", "Aktuelle Wiedergabe"),
    MOVIE("movie", "Filme", "Spielfilme vom NAS"),
    SERIES("series", "Serien", "Staffeln & Episoden"),
    MUSIC("music", "Musik", "Alben & Mixe"),
    NEW_EPISODES("new_episodes", "Neue Folgen", "Frisch erschienen"),
    WATCHLIST("watchlist", "Merkliste", "Gespeicherte Titel"),
    CALENDAR("calendar", "Serienkalender", "Termine & Starts"),
    IMAGE("image", "Bilder", "Fotos & Diashow"),
    DOWNLOADS("downloads", "Downloads", "Offline verfügbar"),
    RECENTLY_ADDED("recently_added", "Zuletzt hinzugefügt", "Neu auf dem NAS"),
    ASSISTANT("assistant", "Assistent", "Frag die Ente KI"),
    SETTINGS("settings", "Einstellungen", "Themes & System")
}

data class Design4ColorSelection(
    val accentHex: String = "#7DA2FF",
    val baseHex: String = "#0E0B1A"
)

data class Design5ColorPreset(val id: String, val label: String, val color: Color)

data class EntenPalette(
    val presetId: ThemePresetId,
    val bg: Color,
    val sidebar: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent200: Color,
    val accent300: Color,
    val accent400: Color,
    val accent500: Color,
    val onAccent: Color,
    val statusOnline: Color,
    val statusError: Color,
    val statusErrorBg: Color,
    val focusRing: Color,
    val isDark: Boolean
)
