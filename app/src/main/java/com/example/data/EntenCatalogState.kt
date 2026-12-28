package com.example.data

/**
 * Keine Beispiel- oder Demodaten, die wie echte Medieninhalte aussehen (Nachbesserung Punkt 15).
 * Alle Katalog-, Kalender-, Filmstarts-, Smart-Home- und Statistikdaten werden ausschließlich
 * live über die authentifizierten EntenCenter2-NAS-Endpunkte geladen.
 */
object EntenCatalogState {
    val previewItems: List<EntenMediaItem> = emptyList()
    val previewCalendar: List<CalendarEntry> = emptyList()
    val previewFilmStarts: List<FilmStartEntry> = emptyList()
}
