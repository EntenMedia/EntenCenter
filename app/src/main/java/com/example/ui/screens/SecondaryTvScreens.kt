package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.components.EntenPrimaryButton
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.TvFocusCard
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import com.example.data.DownloadEntry
import com.example.ui.components.QrCodeImage
import com.example.ui.theme.LocalEntenPalette
import com.example.vm.EntenUiState
import de.entencenter.app.LocalMediaProxyServer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import androidx.compose.ui.platform.LocalContext

@Composable
fun DownloadsTvScreen(
    state: EntenUiState,
    onCancelDownload: (String) -> Unit = {},
    onDeleteDownload: (String) -> Unit = {},
    onPlayOffline: (DownloadEntry) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Enten Download (Offline)", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        if (state.downloads.isEmpty()) {
            InfoBannerCard("Keine Offline-Downloads vorhanden. Öffne in der EntenTheke einen Film, eine Serie oder Musik und tippe auf „Download“, um die Datei lokal für Offline-Wiedergabe zu speichern.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.downloads, key = { it.id }) { dl ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface)
                            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dl.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    "${dl.status} • ${dl.sizeLabel} (${(dl.progress * 100).toInt()} %)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent400
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (dl.status == "Lädt...") {
                                    EntenSecondaryButton(
                                        onClick = { onCancelDownload(dl.id) },
                                        testTag = "dl_cancel_${dl.id}"
                                    ) {
                                        Icon(Icons.Rounded.Cancel, contentDescription = "Abbrechen", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Stopp")
                                    }
                                }
                                if (dl.status == "Heruntergeladen" && dl.localPath.isNotBlank()) {
                                    EntenPrimaryButton(
                                        onClick = { onPlayOffline(dl) },
                                        testTag = "dl_play_${dl.id}"
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Offline abspielen")
                                    }
                                }
                                EntenSecondaryButton(
                                    onClick = { onDeleteDownload(dl.id) },
                                    testTag = "dl_delete_${dl.id}"
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Löschen", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        if (dl.status == "Lädt..." || dl.progress in 0.01f..0.99f) {
                            LinearProgressIndicator(
                                progress = { dl.progress.coerceIn(0f, 1f) },
                                color = palette.accent400,
                                trackColor = palette.surfaceElevated,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarTvScreen(
    state: EntenUiState,
    onRefresh: () -> Unit,
    onInternetRefresh: () -> Unit = {},
    onSearchSeries: (String) -> Unit = {},
    onAddManualSeries: (title: String, season: Int?, episode: Int?, releaseDate: String, provider: String, genre: String, synopsis: String, pinFavorite: Boolean) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteManualSeries: (String) -> Unit = {},
    onToggleFavorite: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Serienkalender", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EntenSecondaryButton(onClick = onInternetRefresh, testTag = "calendar_internet_refresh_button") {
                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Internet-Update")
                    }
                    EntenSecondaryButton(onClick = onRefresh, testTag = "calendar_refresh_button") {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Aktualisieren")
                    }
                }
            }
        }
        item {
            CalendarSearchAndManualPanel(
                candidates = state.calendarSearchCandidates,
                isSearching = state.isSearchingCalendar,
                statusMessage = state.calendarActionStatus,
                onSearchSeries = onSearchSeries,
                onAddManualSeries = onAddManualSeries
            )
        }
        if (state.isLoadingCalendar) {
            item { LoadingBannerCard("Lade Serienkalender von /api/nas/calendar...") }
        }
        state.calendarError?.let { err ->
            item { ErrorBannerCard(err) }
        }
        if (!state.isLoadingCalendar && state.calendarEntries.isEmpty()) {
            item {
                InfoBannerCard(
                    if (state.nasStatus.serverUrl.isBlank() || !state.hasAuthToken) {
                        "Bitte melde dich unter „Anmeldung“ mit Benutzername und Passwort an deinem NAS an, um den echten Serienkalender zu laden."
                    } else {
                        "Keine kommenden Serienstarts im NAS-Kalender gefunden."
                    }
                )
            }
        } else {
            items(state.calendarEntries, key = { it.id }) { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface)
                        .border(1.dp, if (entry.isAvailableNow) palette.statusOnline.copy(alpha = 0.5f) else palette.border, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!entry.posterUrl.isNullOrBlank()) {
                        MediaArtwork(
                            imageUrl = entry.posterUrl,
                            fallbackRes = com.example.R.drawable.ec_missing_media_cover,
                            contentDescription = entry.title,
                            modifier = Modifier
                                .size(width = 62.dp, height = 92.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(
                            "${entry.episode} • ${entry.provider} • ${entry.dateLabel}" + if (entry.isAvailableNow) " • Verfügbar" else "" + if (entry.isManual) " • Manuell" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent400
                        )
                        if (entry.synopsis.isNotBlank()) {
                            Text(entry.synopsis, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 2)
                        }
                    }
                    if (entry.isManual) {
                        EntenSecondaryButton(
                            onClick = { onDeleteManualSeries(entry.id) },
                            testTag = "calendar_del_${entry.id}"
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Manuellen Eintrag löschen", modifier = Modifier.size(16.dp))
                        }
                    }
                    EntenSecondaryButton(
                        onClick = { onToggleFavorite(entry.id, !entry.isFavorite) },
                        testTag = "calendar_fav_${entry.id}"
                    ) {
                        Icon(
                            imageVector = if (entry.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (entry.isFavorite) "Favorit entfernen" else "Favorisieren",
                            tint = if (entry.isFavorite) palette.accent400 else palette.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FilmStartsTvScreen(
    state: EntenUiState,
    onRefresh: () -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Filmstarts", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                EntenSecondaryButton(onClick = onRefresh, testTag = "filmstarts_refresh_button") {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aktualisieren")
                }
            }
        }
        if (state.isLoadingFilmStarts) {
            item { LoadingBannerCard("Lade Filmstarts von /api/nas/filmstarts...") }
        }
        state.filmStartsError?.let { err ->
            item { ErrorBannerCard(err) }
        }
        if (!state.isLoadingFilmStarts && state.filmStartEntries.isEmpty()) {
            item {
                InfoBannerCard(
                    if (state.nasStatus.serverUrl.isBlank() || !state.hasAuthToken) {
                        "Bitte melde dich unter „Anmeldung“ mit Benutzername und Passwort an deinem NAS an, um echte Filmstarts aus film_starts.json zu laden."
                    } else {
                        "Aktuell keine Filmstarts im NAS-Cache vorhanden."
                    }
                )
            }
        } else {
            items(state.filmStartEntries, key = { it.id }) { fs ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface)
                        .border(1.dp, if (fs.isReleasedNow) palette.statusOnline.copy(alpha = 0.5f) else palette.border, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MediaArtwork(
                        imageUrl = fs.posterUrl,
                        fallbackRes = com.example.R.drawable.ec_missing_media_cover,
                        contentDescription = fs.title,
                        modifier = Modifier
                            .size(width = 76.dp, height = 112.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(fs.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                        val meta = listOf(fs.genre, fs.releaseDate, "FSK ${fs.fsk}", fs.provider.ifBlank { fs.channel })
                            .filter { it.isNotBlank() && it != "—" }
                            .joinToString(" • ")
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = palette.accent400)
                        if (fs.summary.isNotBlank()) {
                            Text(fs.summary, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary, maxLines = 3)
                        }
                    }
                    EntenSecondaryButton(
                        onClick = { onToggleFavorite(fs.id, !fs.isFavorite) },
                        testTag = "filmstarts_fav_${fs.id}"
                    ) {
                        Icon(
                            imageVector = if (fs.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (fs.isFavorite) "Favorit entfernen" else "Favorisieren",
                            tint = if (fs.isFavorite) palette.accent400 else palette.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StatisticsTvScreen(
    state: EntenUiState,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    val stats = state.statistics
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Statistiken & Enten Wrapped", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                EntenSecondaryButton(onClick = onRefresh, testTag = "stats_refresh_button") {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aktualisieren")
                }
            }
        }
        if (state.isLoadingStatistics) {
            item { LoadingBannerCard("Lade Auswertung von /api/nas/statistics...") }
        }
        state.statisticsError?.let { err -> item { ErrorBannerCard(err) } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("Filme im Katalog", "${state.mediaItems.count { it.category.id == "movie" }}", Modifier.weight(1f))
                StatTile("Serien im Katalog", "${state.mediaItems.count { it.category.id == "series" }}", Modifier.weight(1f))
                StatTile("Auf Merkliste", "${state.mediaItems.count { it.isInWatchlist }}", Modifier.weight(1f))
            }
        }
        if (stats != null) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Gesamt (Min.)", "${stats.totalMinutes}", Modifier.weight(1f))
                    StatTile("Woche (Min.)", "${stats.weekMinutes}", Modifier.weight(1f))
                    StatTile("Monat (Min.)", "${stats.monthMinutes}", Modifier.weight(1f))
                    StatTile("Episoden", "${stats.episodesWatched}", Modifier.weight(1f))
                }
            }
            if (stats.topGenres.isNotEmpty()) {
                item { Text("Top-Genres", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary) }
                items(stats.topGenres, key = { it.genre }) { g ->
                    InfoBannerCard("${g.genre}: ${g.minutes} Min. (${g.count} Titel)")
                }
            }
        } else if (!state.isLoadingStatistics) {
            item {
                InfoBannerCard(
                    if (state.nasStatus.serverUrl.isBlank() || !state.hasAuthToken) {
                        "Bitte melde dich am NAS an, um echte Sehzeit-, Wochen-, Monats- und Genre-Statistiken aus /api/nas/statistics zu laden."
                    } else {
                        "Verbunden mit NAS: ${state.nasStatus.serverUrl} — noch keine Sehzeit-Auswertung vorhanden."
                    }
                )
            }
        }
    }
}

@Composable
fun NotificationsTvScreen(
    state: EntenUiState,
    onMarkAllRead: () -> Unit,
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Benachrichtigungen", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EntenSecondaryButton(onClick = onRefresh, testTag = "notif_refresh_button") {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Laden")
                }
                EntenSecondaryButton(onClick = onMarkAllRead, testTag = "notif_mark_read_button") {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Alle gelesen")
                }
            }
        }
        if (state.notifications.isEmpty()) {
            InfoBannerCard("Keine neuen Benachrichtigungen.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.notifications, key = { it.id }) { n ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.surface)
                            .border(1.dp, if (n.isRead) palette.border else palette.accent400, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(n.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text(n.body, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        Text(n.timestampLabel, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    }
                }
            }
        }
    }
}

@Composable
fun SmartHomeTvScreen(
    state: EntenUiState,
    onRefresh: () -> Unit,
    onCommand: (String, Int?, Boolean?, Boolean?) -> Unit,
    onSaveConfig: (Boolean, Boolean, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onRevealToken: () -> Unit = {},
    onHideToken: () -> Unit = {},
    onRotateToken: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    val sh = state.smartHome
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Smart Home", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                EntenSecondaryButton(onClick = onRefresh, testTag = "smarthome_refresh_button") {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Aktualisieren")
                }
            }
        }
        if (state.isLoadingSmartHome) {
            item { LoadingBannerCard("Lade Smart-Home-Status von /api/nas/smarthome...") }
        }
        state.smartHomeError?.let { err -> item { ErrorBannerCard(err) } }
        state.smartHomeStatus?.let { ok -> item { InfoBannerCard(ok) } }
        if (sh == null) {
            if (!state.isLoadingSmartHome) {
                item {
                    InfoBannerCard(
                        if (state.nasStatus.serverUrl.isBlank() || !state.hasAuthToken) {
                            "Bitte melde dich unter „Anmeldung“ mit Benutzername und Passwort an deinem NAS an, um Google Home / Alexa und die Wiedergabesteuerung über /api/nas/smarthome zu nutzen."
                        } else {
                            "Noch keine Smart-Home-Daten vom NAS geladen."
                        }
                    )
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile("Google Home", if (sh.googleHomeEnabled) "Aktiv" else "Aus", Modifier.weight(1f))
                    StatTile("Alexa", if (sh.alexaEnabled) "Aktiv" else "Aus", Modifier.weight(1f))
                    StatTile("Lautstärke", "${sh.volume} %", Modifier.weight(1f))
                    StatTile("Status", if (sh.isPlaying) "Läuft" else "Pause", Modifier.weight(1f))
                }
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Gerät: ${sh.deviceName.ifBlank { "EntenCenter" }} • Raum: ${sh.roomName.ifBlank { "—" }}",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                    if (sh.activeTitle.isNotBlank()) {
                        Text("Aktiver Titel: ${sh.activeTitle}", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EntenPrimaryButton(onClick = { onCommand("play", null, null, null) }, testTag = "sh_play") {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Play")
                        }
                        EntenSecondaryButton(onClick = { onCommand("pause", null, null, null) }, testTag = "sh_pause") {
                            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Pause")
                        }
                        EntenSecondaryButton(onClick = { onCommand("stop", null, null, null) }, testTag = "sh_stop") {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Stop")
                        }
                        EntenSecondaryButton(onClick = { onCommand("previous", null, null, null) }, testTag = "sh_prev") {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Zurück", modifier = Modifier.size(18.dp))
                        }
                        EntenSecondaryButton(onClick = { onCommand("next", null, null, null) }, testTag = "sh_next") {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Weiter", modifier = Modifier.size(18.dp))
                        }
                        EntenSecondaryButton(onClick = { onCommand("mute", null, !sh.muted, null) }, testTag = "sh_mute") {
                            Icon(
                                if (sh.muted) Icons.AutoMirrored.Rounded.VolumeMute else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Ton",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        EntenSecondaryButton(onClick = { onCommand("power", null, null, !sh.powerOn) }, testTag = "sh_power") {
                            Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Power", modifier = Modifier.size(18.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EntenSecondaryButton(
                            onClick = { onCommand("volume_set", (sh.volume - 10).coerceAtLeast(0), null, null) },
                            testTag = "sh_vol_down"
                        ) { Text("Leiser -10 %") }
                        EntenSecondaryButton(
                            onClick = { onCommand("volume_set", (sh.volume + 10).coerceAtMost(100), null, null) },
                            testTag = "sh_vol_up"
                        ) { Text("Lauter +10 %") }
                    }
                }
            }
            item {
                SmartHomeAdminConfigPanel(
                    snapshot = sh,
                    revealedToken = state.smartHomeRevealedToken,
                    onSaveConfig = onSaveConfig,
                    onRevealToken = onRevealToken,
                    onHideToken = onHideToken,
                    onRotateToken = onRotateToken
                )
            }
            if (sh.recentLogs.isNotEmpty()) {
                item { Text("Letzte Befehle", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary) }
                items(sh.recentLogs, key = { it.id }) { log ->
                    InfoBannerCard("[${log.source}] ${log.action} ${if (log.message.isNotBlank()) "— ${log.message}" else ""} (${log.timestamp})")
                }
            }
        }
    }
}

/**
 * Admin-Bereich inklusive Broadcast-Formular (POST /api/nas/admin/notifications).
 */
@Composable
fun AdminTvScreen(
    state: EntenUiState,
    onSendBroadcast: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    var type by remember { mutableStateOf("Wartung") }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Benachrichtigungen an alle Benutzer", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                Text(
                    "Verfasse eine Mitteilung vom Administrator, die in der Glocke aller registrierten NAS-Benutzer erscheint.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        Triple("Wartung", "Systemupdates & Neustarts", Icons.Rounded.Build),
                        Triple("Neue Inhalte", "Filme, Serien, Musik", Icons.Rounded.Movie),
                        Triple("Allgemein", "Familien-Hinweise", Icons.Rounded.Campaign)
                    ).forEach { (id, desc, icon) ->
                        val active = type == id
                        TvFocusCard(
                            onClick = { type = id },
                            testTag = "admin_type_$id",
                            containerColor = if (active) palette.accent400.copy(alpha = 0.14f) else palette.surfaceElevated,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(icon, contentDescription = null, tint = if (active) palette.accent400 else palette.textMuted, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(id, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                }
                                Text(desc, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Betreff / Titel") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent400,
                        unfocusedBorderColor = palette.borderStrong,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_broadcast_title")
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(2000) },
                    label = { Text("Nachricht an alle Benutzer (${message.length} / 2000)") },
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent400,
                        unfocusedBorderColor = palette.borderStrong,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_broadcast_message")
                )

                state.adminBroadcastStatus?.let { status ->
                    val isErr = "fehlgeschlagen" in status.lowercase() || "bitte" in status.lowercase()
                    if (isErr) ErrorBannerCard(status) else InfoBannerCard(status)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    EntenPrimaryButton(
                        onClick = { onSendBroadcast(type, title, message) },
                        enabled = !state.isSendingBroadcast,
                        testTag = "admin_send_broadcast_button"
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.isSendingBroadcast) "Sende..." else "An alle Benutzer senden")
                    }
                }
            }
        }
    }
}

@Composable
fun LoginNasTvScreen(
    state: EntenUiState,
    onLogin: (String, String, String, String, String) -> Unit,
    onReconnectWithToken: (String, String) -> Unit,
    onRunMigration: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    var username by remember(state.nasStatus.activeUser) {
        mutableStateOf(if (state.nasStatus.activeUser == "Gast") "" else state.nasStatus.activeUser)
    }
    var password by remember { mutableStateOf("") }
    var nasUser by remember { mutableStateOf("") }
    var nasPassword by remember { mutableStateOf("") }
    var serverUrl by remember(state.nasStatus.serverUrl) { mutableStateOf(state.nasStatus.serverUrl) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Storage, contentDescription = null, tint = palette.accent400, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Text("Anmeldung & Heim-NAS verbinden", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            }
            Text(
                text = "Anmeldung am EntenCenter-Server. Antwortet keiner, wird die FRITZ!Box direkt mit den gespeicherten NAS-Daten verbunden. Die NAS-Felder sind nur ohne gespeicherte Daten nötig.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Benutzername") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent400,
                    unfocusedBorderColor = palette.borderStrong,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_username_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Passwort") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent400,
                    unfocusedBorderColor = palette.borderStrong,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_password_input")
            )

            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text("Server- oder NAS-Adresse (optional, z. B. fritz.box)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent400,
                    unfocusedBorderColor = palette.borderStrong,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_server_url_input")
            )

            OutlinedTextField(
                value = nasUser,
                onValueChange = { nasUser = it },
                label = { Text("NAS-Benutzer (optional)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent400,
                    unfocusedBorderColor = palette.borderStrong,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_nas_user_input")
            )

            OutlinedTextField(
                value = nasPassword,
                onValueChange = { nasPassword = it },
                label = { Text("NAS-Passwort (optional)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent400,
                    unfocusedBorderColor = palette.borderStrong,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_nas_password_input")
            )

            state.nasStatus.lastError?.let { err -> ErrorBannerCard(err) }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                EntenPrimaryButton(
                    onClick = { onLogin(username, password, serverUrl, nasUser, nasPassword) },
                    enabled = !state.isLoggingIn,
                    testTag = "login_connect_button"
                ) {
                    Text(if (state.isLoggingIn) "Prüfe am NAS..." else "Anmelden & NAS verbinden")
                }
                if (state.hasAuthToken) {
                    EntenSecondaryButton(
                        onClick = { onReconnectWithToken(username, serverUrl) },
                        testTag = "login_reconnect_token_button"
                    ) {
                        Text("Mit gespeichertem Token verbinden")
                    }
                }
            }

            if (state.hasAuthToken) {
                Text(
                    text = "Aktives Login-Token vorhanden (verschlüsselt im Android Keystore gespeichert).",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.statusOnline
                )
            }
            if (state.hasLegacyVault) {
                Text(
                    text = "Hinweis: Verschlüsselter EntenCenter2-Tresor (entencenter_secure_vault) erkannt.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.statusOnline
                )
            }
        }

        // QR-Code-Handy-Eingabe (nutzt den bestehenden LocalMediaProxyServer /tv-remote)
        val appContext = LocalContext.current.applicationContext
        val qrProxyServer = remember(appContext) { LocalMediaProxyServer(appContext.cacheDir) }
        var qrActive by remember { mutableStateOf(false) }
        var qrUrl by remember { mutableStateOf("") }
        var qrCode by remember { mutableStateOf("") }
        var qrTargetField by remember { mutableStateOf("password") } // server | username | password
        var qrStatus by remember { mutableStateOf<String?>(null) }

        DisposableEffect(qrProxyServer) {
            onDispose {
                qrActive = false
                runCatching { qrProxyServer.stop() }
            }
        }

        LaunchedEffect(qrActive, qrCode) {
            if (!qrActive || qrCode.isBlank()) return@LaunchedEffect
            var lastSeq = 0L
            while (qrActive) {
                val raw = withContext(Dispatchers.IO) {
                    runCatching { qrProxyServer.pollTvRemoteEvents(qrCode, lastSeq) }.getOrNull()
                }
                if (!raw.isNullOrBlank()) {
                    val events = runCatching { JSONObject(raw).optJSONArray("events") }.getOrNull()
                    if (events != null) {
                        for (i in 0 until events.length()) {
                            val ev = events.optJSONObject(i) ?: continue
                            val seq = ev.optLong("seq", lastSeq)
                            if (seq > lastSeq) lastSeq = seq
                            val txt = ev.optString("text", "")
                            if (ev.has("text")) {
                                when (qrTargetField) {
                                    "server" -> serverUrl = txt
                                    "username" -> username = txt
                                    else -> password = txt
                                }
                                qrStatus = "Eingabe vom Smartphone für „${when (qrTargetField) { "server" -> "Server-URL"; "username" -> "Benutzername"; else -> "Passwort" }}“ übernommen."
                            }
                            if (ev.optString("action") == "clear") {
                                when (qrTargetField) {
                                    "server" -> serverUrl = ""
                                    "username" -> username = ""
                                    else -> password = ""
                                }
                            }
                        }
                    }
                }
                delay(900L)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = palette.accent400, modifier = Modifier.size(22.dp))
                    Text("Mit Smartphone eingeben (QR-Code)", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                }
                EntenSecondaryButton(
                    onClick = {
                        if (qrActive) {
                            qrActive = false
                            qrUrl = ""
                            qrCode = ""
                            runCatching { qrProxyServer.stop() }
                        } else {
                            val res = runCatching { JSONObject(qrProxyServer.createTvRemoteSession()) }.getOrNull()
                            if (res != null && res.optBoolean("ok", false)) {
                                qrCode = res.optString("code", "")
                                qrUrl = res.optString("remoteUrl", "")
                                qrActive = qrUrl.isNotBlank()
                                qrStatus = "QR-Code im Heimnetz scannen und Text direkt senden."
                            } else {
                                qrStatus = res?.optString("error", "QR-Sitzung konnte nicht gestartet werden.") ?: "QR-Sitzung fehlgeschlagen."
                            }
                        }
                    },
                    testTag = "login_qr_toggle_button"
                ) {
                    Text(if (qrActive) "QR schließen" else "QR-Code anzeigen")
                }
            }

            if (qrActive && qrUrl.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    QrCodeImage(content = qrUrl, size = 168.dp, contentDescriptionText = "QR-Code für TV-Fernbedienung")
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Text("Kopplungscode: $qrCode", style = MaterialTheme.typography.titleMedium, color = palette.accent400)
                        Text("Ziel-Eingabefeld wählen:", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("username" to "Benutzer", "password" to "Passwort", "server" to "Server-URL").forEach { (id, lbl) ->
                                TvFocusCard(
                                    onClick = { qrTargetField = id },
                                    testTag = "qr_target_$id",
                                    containerColor = if (qrTargetField == id) palette.accent400 else palette.surfaceElevated,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(lbl, color = if (qrTargetField == id) palette.onAccent else palette.textPrimary, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        Text(qrUrl, style = MaterialTheme.typography.labelSmall, color = palette.textMuted, maxLines = 2)
                    }
                }
            }
            qrStatus?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary) }
        }

        // Detaillierter Import-Bericht (SharedPreferences, SecureVaultHelper & WebView-localStorage)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = palette.accent400, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Datenübernahme-Bericht (EntenCenter2)", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                }
                EntenSecondaryButton(onClick = onRunMigration, testTag = "login_run_migration_button") {
                    Text("Jetzt übernehmen")
                }
            }

            val report = state.migrationReport
            if (report == null) {
                Text(
                    text = "Noch kein Übernahme-Bericht gespeichert. Tippe auf „Jetzt übernehmen“, um SharedPreferences und den SecureVaultHelper-Tresor erneut auszulesen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            } else {
                Text(
                    text = if (report.succeeded) {
                        "Status: Erfolgreich (${report.migratedItems.size} übernommen, ${report.unmigratableItems.size} Hinweise)"
                    } else {
                        "Status: Unvollständig — ${report.error ?: "Neuversuch beim nächsten Start"}"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (report.succeeded) palette.statusOnline else palette.statusError
                )
                if (report.migratedItems.isNotEmpty()) {
                    Text("Übernommene Werte:", style = MaterialTheme.typography.labelLarge, color = palette.accent300)
                    report.migratedItems.forEach { entry ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.statusOnline, modifier = Modifier.size(16.dp))
                            Text(entry, style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                        }
                    }
                }
                if (report.unmigratableItems.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Nicht übernommen / Hinweise:", style = MaterialTheme.typography.labelLarge, color = palette.accent400)
                    report.unmigratableItems.forEach { entry ->
                        Text("• $entry", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalEntenPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(value, style = MaterialTheme.typography.displayLarge, color = palette.accent400)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
}

@Composable
private fun InfoBannerCard(text: String) {
    val palette = LocalEntenPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
}

@Composable
private fun ErrorBannerCard(text: String) {
    val palette = LocalEntenPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.statusErrorBg)
            .border(1.dp, palette.statusError.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.statusError)
    }
}

@Composable
private fun LoadingBannerCard(text: String) {
    val palette = LocalEntenPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(12.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = palette.accent400, strokeWidth = 2.dp)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
    }
}
