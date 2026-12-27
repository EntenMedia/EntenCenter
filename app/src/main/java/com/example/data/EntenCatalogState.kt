package com.example.data

import com.example.R

/**
 * Lokale Vorschaukarten mit den originalen Grafiken aus EntenCenter2/public/assets/,
 * ausschließlich sichtbar solange keine Live-NAS-Verbindung aktiv ist.
 * Sobald eine NAS-URL verbunden wird, ersetzt fetchCatalog() diese Einträge komplett.
 */
object EntenCatalogState {

    val previewItems: List<EntenMediaItem> = listOf(
        EntenMediaItem(
            id = "prev-dark-matter",
            title = "Dark Matter",
            subtitle = "Serie • Sci-Fi • Vorschau",
            description = "Original-Vorschau aus den EntenCenter2-Grafiken. Verbinde deinen NAS-Server unter Anmeldung, um deinen echten Katalog zu laden.",
            category = MediaCategory.SERIES,
            year = 2025,
            genre = "Sci-Fi, Thriller",
            rating = 8.4f,
            durationMinutes = 52,
            progressFraction = 0.62f,
            posterRes = R.drawable.ec_poster_dark_matter,
            backdropRes = R.drawable.ec_still_frankfurt_datacenter,
            isInWatchlist = true,
            isFavorite = true,
            resolutionBadge = "4K",
            codecBadge = "HEVC",
            isDemoPreview = true
        ),
        EntenMediaItem(
            id = "prev-cyber-berlin",
            title = "Cyber Berlin",
            subtitle = "Film • Action • Vorschau",
            description = "Original-Vorschau-Artwork aus EntenCenter2. Echte NAS-Streams laufen nativ über Media3/ExoPlayer.",
            category = MediaCategory.MOVIE,
            year = 2025,
            genre = "Action, Cyber",
            rating = 7.9f,
            durationMinutes = 118,
            progressFraction = 0.25f,
            posterRes = R.drawable.ec_poster_cyber_berlin,
            backdropRes = R.drawable.ec_still_elbe_harbor,
            isInWatchlist = true,
            resolutionBadge = "4K HDR",
            codecBadge = "HEVC",
            isDemoPreview = true
        ),
        EntenMediaItem(
            id = "prev-nordic-crime",
            title = "Nordic Crime",
            subtitle = "Serie • Krimi • Vorschau",
            description = "Original-Cover aus EntenCenter2. Mit NAS-Verbindung erscheinen hier deine Serien, Staffeln und Episoden.",
            category = MediaCategory.SERIES,
            year = 2024,
            genre = "Krimi, Drama",
            rating = 8.2f,
            durationMinutes = 48,
            progressFraction = 0.85f,
            posterRes = R.drawable.ec_poster_nordic_crime,
            backdropRes = R.drawable.ec_still_nordsee_lighthouse,
            isFavorite = true,
            resolutionBadge = "1080p",
            codecBadge = "H.264",
            isDemoPreview = true
        ),
        EntenMediaItem(
            id = "prev-alpine-doc",
            title = "Grenzgrat: Alpen-Doku",
            subtitle = "Film • Doku • Vorschau",
            description = "Original-Doku-Poster aus EntenCenter2.",
            category = MediaCategory.MOVIE,
            year = 2024,
            genre = "Dokumentation",
            rating = 8.6f,
            durationMinutes = 94,
            posterRes = R.drawable.ec_poster_alpine_doc,
            backdropRes = R.drawable.ec_still_grenzgrat_glacier,
            resolutionBadge = "4K",
            codecBadge = "AV1",
            isDemoPreview = true
        ),
        EntenMediaItem(
            id = "prev-nas-musik",
            title = "NAS Musik-Bibliothek",
            subtitle = "Audio • Alben & Mixe",
            description = "Deine Musiksammlung vom NAS wird hier nach Verbindung gruppiert angezeigt.",
            category = MediaCategory.MUSIC,
            year = 2026,
            genre = "Musik",
            rating = 0f,
            durationMinutes = 42,
            posterRes = R.drawable.ec_cover_nas_musik,
            backdropRes = R.drawable.ec_still_schattenwald_forest,
            resolutionBadge = "FLAC",
            codecBadge = "Stereo",
            isDemoPreview = true
        ),
        EntenMediaItem(
            id = "prev-nas-bilder",
            title = "NAS Foto-Alben",
            subtitle = "Bilder • Diashow",
            description = "Fotos und Urlaubsalben vom NAS im Diashow-Modus (Fit / Cover).",
            category = MediaCategory.IMAGE,
            year = 2026,
            genre = "Fotos",
            rating = 0f,
            durationMinutes = 0,
            posterRes = R.drawable.ec_cover_nas_bilder,
            backdropRes = R.drawable.ec_still_nordsee_lighthouse,
            resolutionBadge = "RAW/JPG",
            codecBadge = "Diashow",
            isDemoPreview = true
        ),
        EntenMediaItem(
            id = "prev-nas-video",
            title = "NAS Video-Archiv",
            subtitle = "Videos • Heimaufnahmen",
            description = "Alle übrigen Video-Ordner vom NAS direkt abspielbar.",
            category = MediaCategory.MOVIE,
            year = 2026,
            genre = "Archiv",
            rating = 0f,
            durationMinutes = 65,
            posterRes = R.drawable.ec_cover_nas_video,
            backdropRes = R.drawable.ec_still_elbe_harbor,
            resolutionBadge = "1080p",
            codecBadge = "MKV",
            isDemoPreview = true
        ),
        EntenMediaItem(
            id = "prev-nas-sonstiges",
            title = "Weitere NAS-Dateien",
            subtitle = "Sonstiges • Übersicht",
            description = "Zusätzliche Medienordner auf deinem NAS.",
            category = MediaCategory.MOVIE,
            year = 2026,
            genre = "Sonstiges",
            rating = 0f,
            durationMinutes = 0,
            posterRes = R.drawable.ec_cover_nas_sonstiges,
            backdropRes = R.drawable.ec_missing_media_cover,
            resolutionBadge = "NAS",
            codecBadge = "Datei",
            isDemoPreview = true
        )
    )

    val previewCalendar: List<CalendarEntry> = listOf(
        CalendarEntry("c1", "Noch keine NAS-Kalenderdaten geladen", "Verbinde deinen Server für Live-Termine", "—", "NAS", false)
    )

    val previewFilmStarts: List<FilmStartEntry> = listOf(
        FilmStartEntry(
            id = "fs1",
            title = "Verbindung zu /api/nas/film-starts ausstehend",
            releaseDate = "—",
            genre = "Hinweis",
            fsk = "—",
            summary = "Sobald deine NAS-URL gespeichert ist, werden die echten Filmstarts aus film_starts.json geladen.",
            posterRes = R.drawable.ec_poster_alpine_doc
        )
    )
}
