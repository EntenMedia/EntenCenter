package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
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
import com.example.data.CalendarSearchCandidate
import com.example.data.SmartHomeSnapshot
import com.example.ui.components.EntenPrimaryButton
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.theme.LocalEntenPalette

/**
 * Erweiterungen für den Serienkalender:
 * - Online-Suche (POST /api/nas/calendar/search-series)
 * - Manuelle Serie anlegen (POST /api/nas/calendar/manual-series)
 */
@Composable
fun CalendarSearchAndManualPanel(
    candidates: List<CalendarSearchCandidate>,
    isSearching: Boolean,
    statusMessage: String?,
    onSearchSeries: (String) -> Unit,
    onAddManualSeries: (title: String, season: Int?, episode: Int?, releaseDate: String, provider: String, genre: String, synopsis: String, pinFavorite: Boolean) -> Unit
) {
    val palette = LocalEntenPalette.current
    var query by remember { mutableStateOf("") }
    var manualTitle by remember { mutableStateOf("") }
    var manualSeason by remember { mutableStateOf("") }
    var manualEpisode by remember { mutableStateOf("") }
    var manualDate by remember { mutableStateOf("") }
    var manualProvider by remember { mutableStateOf("") }
    var manualGenre by remember { mutableStateOf("") }
    var pinFavorite by remember { mutableStateOf(true) }
    var showManual by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Serie online suchen (TMDB / Kalender)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent400,
                    unfocusedBorderColor = palette.borderStrong,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.weight(1f).testTag("calendar_search_input")
            )
            EntenPrimaryButton(
                onClick = { if (query.isNotBlank()) onSearchSeries(query.trim()) },
                enabled = !isSearching,
                testTag = "calendar_search_button"
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isSearching) "Suche..." else "Suchen")
            }
            EntenSecondaryButton(
                onClick = { showManual = !showManual },
                testTag = "calendar_manual_toggle"
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Manuell")
            }
        }

        statusMessage?.let { msg ->
            Text(msg, style = MaterialTheme.typography.labelSmall, color = palette.accent400)
        }

        if (candidates.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Suchtreffer:", style = MaterialTheme.typography.labelLarge, color = palette.textPrimary)
                candidates.take(6).forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surfaceElevated)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${c.title}${if (c.year.isNotBlank()) " (${c.year})" else ""}",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                listOf(c.provider, c.genre, c.sourceLabel).filter { it.isNotBlank() }.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                        }
                        EntenPrimaryButton(
                            onClick = {
                                onAddManualSeries(c.title, null, null, "", c.provider, c.genre, c.synopsis, true)
                            },
                            testTag = "calendar_add_candidate_${c.title.take(12)}"
                        ) { Text("Hinzufügen") }
                    }
                }
            }
        }

        if (showManual) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = manualTitle,
                    onValueChange = { manualTitle = it },
                    label = { Text("Serientitel*") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent400,
                        unfocusedBorderColor = palette.borderStrong,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("calendar_manual_title")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = manualSeason, onValueChange = { manualSeason = it }, label = { Text("Staffel") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent400, unfocusedBorderColor = palette.borderStrong, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = manualEpisode, onValueChange = { manualEpisode = it }, label = { Text("Folge") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent400, unfocusedBorderColor = palette.borderStrong, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = manualDate, onValueChange = { manualDate = it }, label = { Text("Datum (JJJJ-MM-TT)") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent400, unfocusedBorderColor = palette.borderStrong, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                        modifier = Modifier.weight(1.3f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = manualProvider, onValueChange = { manualProvider = it }, label = { Text("Anbieter") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent400, unfocusedBorderColor = palette.borderStrong, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = manualGenre, onValueChange = { manualGenre = it }, label = { Text("Genre") }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent400, unfocusedBorderColor = palette.borderStrong, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Direkt als Favorit anheften", color = palette.textPrimary)
                    Switch(checked = pinFavorite, onCheckedChange = { pinFavorite = it })
                    Spacer(Modifier.weight(1f))
                    EntenPrimaryButton(
                        onClick = {
                            if (manualTitle.isNotBlank()) {
                                onAddManualSeries(
                                    manualTitle,
                                    manualSeason.toIntOrNull(),
                                    manualEpisode.toIntOrNull(),
                                    manualDate,
                                    manualProvider,
                                    manualGenre,
                                    "",
                                    pinFavorite
                                )
                                manualTitle = ""
                                showManual = false
                            }
                        },
                        testTag = "calendar_manual_save"
                    ) { Text("Eintragen") }
                }
            }
        }
    }
}

/**
 * Admin-Konfigurationspanel für Smart Home:
 * - PUT /api/nas/smarthome/config
 * - GET /api/nas/smarthome/token (maskiert by default)
 * - POST /api/nas/smarthome/rotate-token
 */
@Composable
fun SmartHomeAdminConfigPanel(
    snapshot: SmartHomeSnapshot,
    revealedToken: String?,
    onSaveConfig: (googleHome: Boolean, alexa: Boolean, deviceName: String, roomName: String, invocationName: String) -> Unit,
    onRevealToken: () -> Unit,
    onHideToken: () -> Unit,
    onRotateToken: () -> Unit
) {
    val palette = LocalEntenPalette.current
    var googleHome by remember(snapshot.googleHomeEnabled) { mutableStateOf(snapshot.googleHomeEnabled) }
    var alexa by remember(snapshot.alexaEnabled) { mutableStateOf(snapshot.alexaEnabled) }
    var deviceName by remember(snapshot.deviceName) { mutableStateOf(snapshot.deviceName) }
    var roomName by remember(snapshot.roomName) { mutableStateOf(snapshot.roomName) }
    var invocation by remember(snapshot.alexaInvocationName) { mutableStateOf(snapshot.alexaInvocationName) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Admin-Konfiguration & Webhook-Token", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Google Home", color = palette.textPrimary)
                Spacer(Modifier.width(6.dp))
                Switch(checked = googleHome, onCheckedChange = { googleHome = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Alexa", color = palette.textPrimary)
                Spacer(Modifier.width(6.dp))
                Switch(checked = alexa, onCheckedChange = { alexa = it })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = deviceName, onValueChange = { deviceName = it }, label = { Text("Gerätename") }, singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent400, unfocusedBorderColor = palette.borderStrong, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                modifier = Modifier.weight(1f).testTag("sh_cfg_device")
            )
            OutlinedTextField(
                value = roomName, onValueChange = { roomName = it }, label = { Text("Raum") }, singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent400, unfocusedBorderColor = palette.borderStrong, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                modifier = Modifier.weight(1f).testTag("sh_cfg_room")
            )
            OutlinedTextField(
                value = invocation, onValueChange = { invocation = it }, label = { Text("Alexa-Aufrufname") }, singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.accent400, unfocusedBorderColor = palette.borderStrong, focusedTextColor = palette.textPrimary, unfocusedTextColor = palette.textPrimary),
                modifier = Modifier.weight(1f).testTag("sh_cfg_invocation")
            )
        }
        EntenPrimaryButton(
            onClick = { onSaveConfig(googleHome, alexa, deviceName, roomName, invocation) },
            testTag = "sh_cfg_save"
        ) { Text("Konfiguration speichern") }

        val maskedDisplay = when {
            !revealedToken.isNullOrBlank() -> revealedToken
            snapshot.webhookTokenPreview.isNotBlank() -> snapshot.webhookTokenPreview
            snapshot.hasWebhookToken -> "••••••••••••••••"
            else -> "Kein Token gesetzt"
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surfaceElevated)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Key, contentDescription = null, tint = palette.accent400, modifier = Modifier.size(18.dp))
            Text("Token: $maskedDisplay", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary, modifier = Modifier.weight(1f))
            EntenSecondaryButton(
                onClick = { if (revealedToken.isNullOrBlank()) onRevealToken() else onHideToken() },
                testTag = "sh_token_toggle"
            ) {
                Icon(
                    if (revealedToken.isNullOrBlank()) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = "Token ein-/ausblenden",
                    modifier = Modifier.size(16.dp)
                )
            }
            EntenSecondaryButton(onClick = onRotateToken, testTag = "sh_token_rotate") {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Rotieren")
            }
        }
    }
}
