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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Storage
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
import androidx.compose.ui.unit.dp
import com.example.data.EntenCatalogState
import com.example.ui.components.EntenPrimaryButton
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.LocalEntenPalette
import com.example.vm.EntenUiState

@Composable
fun DownloadsTvScreen(state: EntenUiState, modifier: Modifier = Modifier) {
    val palette = LocalEntenPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Enten Download", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        if (state.downloads.isEmpty()) {
            InfoBannerCard("Keine aktiven Downloads. Offline-Dateien werden im freigegebenen Download-Ordner gespeichert.")
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.downloads, key = { it.id }) { dl ->
                    InfoBannerCard("${dl.title} • ${dl.sizeLabel} • ${dl.status} (${(dl.progress * 100).toInt()} %)")
                }
            }
        }
    }
}

@Composable
fun CalendarTvScreen(modifier: Modifier = Modifier) {
    val palette = LocalEntenPalette.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Serienkalender", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary) }
        items(EntenCatalogState.previewCalendar, key = { it.id }) { entry ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(entry.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                Text("${entry.episode} • ${entry.provider} • ${entry.dateLabel}", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
            }
        }
    }
}

@Composable
fun FilmStartsTvScreen(modifier: Modifier = Modifier) {
    val palette = LocalEntenPalette.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Filmstarts", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary) }
        items(EntenCatalogState.previewFilmStarts, key = { it.id }) { fs ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaArtwork(
                    imageUrl = null,
                    fallbackRes = fs.posterRes,
                    contentDescription = fs.title,
                    modifier = Modifier
                        .size(width = 76.dp, height = 112.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(fs.title, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                    Text("${fs.genre} • ${fs.releaseDate} • FSK ${fs.fsk}", style = MaterialTheme.typography.labelSmall, color = palette.accent400)
                    Text(fs.summary, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
            }
        }
    }
}

@Composable
fun StatisticsTvScreen(state: EntenUiState, modifier: Modifier = Modifier) {
    val palette = LocalEntenPalette.current
    val movieCount = state.mediaItems.count { it.category.id == "movie" }
    val seriesCount = state.mediaItems.count { it.category.id == "series" }
    val watchCount = state.mediaItems.count { it.isInWatchlist }
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Statistiken & Enten Wrapped", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("Filme im Katalog", "$movieCount", Modifier.weight(1f))
            StatTile("Serien im Katalog", "$seriesCount", Modifier.weight(1f))
            StatTile("Auf Merkliste", "$watchCount", Modifier.weight(1f))
        }
        InfoBannerCard(
            if (state.nasStatus.isDemoMode) {
                "Werte basieren aktuell auf den lokalen Vorschau-Grafiken. Nach NAS-Verbindung werden Sehverlauf und Top-Genres aus user-db.json ausgewertet."
            } else {
                "Verbunden mit NAS: ${state.nasStatus.serverUrl}"
            }
        )
    }
}

@Composable
fun NotificationsTvScreen(
    state: EntenUiState,
    onMarkAllRead: () -> Unit,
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
            EntenSecondaryButton(onClick = onMarkAllRead, testTag = "notif_mark_read_button") {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Alle gelesen")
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
fun SmartHomeTvScreen(modifier: Modifier = Modifier) {
    val palette = LocalEntenPalette.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Smart Home", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
        InfoBannerCard("Szenen & Webhooks werden über /api/smarthome/* deines EntenCenter2-Servers gesteuert, sobald eine NAS-URL verbunden ist.")
    }
}

/**
 * Admin-Bereich inklusive Broadcast-Formular exakt nach dem echten EC2-Screenshot.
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

                // Live-Vorschau
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text("Vorschau bei Benutzern • Typ: $type", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    Text("[$type] ${title.ifBlank { "Titel" }}", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                    Text(message.ifBlank { "Nachrichtentext..." }, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }

                state.adminBroadcastStatus?.let { status ->
                    val isErr = "fehlgeschlagen" in status.lowercase() || "bitte" in status.lowercase()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isErr) palette.statusErrorBg else palette.statusOnline.copy(alpha = 0.14f))
                            .border(
                                1.dp,
                                if (isErr) palette.statusError.copy(alpha = 0.45f) else palette.statusOnline.copy(alpha = 0.45f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(status, style = MaterialTheme.typography.bodyMedium, color = if (isErr) palette.statusError else palette.statusOnline)
                    }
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
    onConnect: (String, String) -> Unit,
    onRunMigration: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    var username by remember { mutableStateOf(state.nasStatus.activeUser) }
    var serverUrl by remember { mutableStateOf(state.nasStatus.serverUrl) }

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
                text = "Greift auf deine bestehende EntenCenter2-Datenbank (data/marcente-nas) über die gewohnten /api/nas/*-Schnittstellen zu. Es wird keine zweite Datenbank angelegt.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Benutzername / Profil") },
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
                value = serverUrl,
                onValueChange = { serverUrl = it },
                label = { Text("NAS-Server-URL (z. B. http://192.168.178.100:3000)") },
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

            state.nasStatus.lastError?.let { err ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.statusErrorBg)
                        .border(1.dp, palette.statusError.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(err, style = MaterialTheme.typography.bodyMedium, color = palette.statusError)
                }
            }

            EntenPrimaryButton(
                onClick = { onConnect(username, serverUrl) },
                testTag = "login_connect_button"
            ) {
                Text("Speichern & NAS verbinden")
            }

            if (state.hasLegacyVault) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Hinweis: Verschlüsselter EntenCenter2-Tresor (entencenter_secure_vault) erkannt.",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.statusOnline
                )
            }
        }

        // Detaillierter Import-Bericht (SharedPreferences & SecureVaultHelper)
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
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = palette.accent400,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Datenübernahme-Bericht (EntenCenter2)",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                }
                EntenSecondaryButton(
                    onClick = onRunMigration,
                    testTag = "login_run_migration_button"
                ) {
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
