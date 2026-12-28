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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.AdminErrorReport
import com.example.data.AdminLibraryItem
import com.example.data.AdminSection
import com.example.ui.components.EntenPrimaryButton
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.LocalEntenPalette
import com.example.vm.EntenUiState
import org.json.JSONArray
import org.json.JSONObject

/**
 * Vollständiger TV-Admin-Bereich für alle 12 Unterpunkte aus EntenSidebar.kt.
 * Jeder Bereich lädt und speichert echte Daten am verbundenen NAS (/api/nas/admin/...).
 */
@Composable
fun AdminTvFullScreen(
    state: EntenUiState,
    onSelectSection: (AdminSection) -> Unit,
    onSendBroadcast: (String, String, String) -> Unit,
    onLoadSection: (AdminSection) -> Unit,
    onUpdateErrorReportStatus: (String, String) -> Unit,
    onDeleteErrorReport: (String) -> Unit,
    onUpdateAssistantAvatar: (String?) -> Unit,
    onSaveLibraryItem: (AdminLibraryItem) -> Unit,
    onDeleteLibraryItem: (String) -> Unit,
    onCreateProfile: (username: String, displayName: String, password: String, role: String, fskLimit: Int) -> Unit,
    onPutAdminJson: (path: String, payload: JSONObject, successMsg: String) -> Unit,
    onPostAdminJson: (path: String, payload: JSONObject, successMsg: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    val active = state.activeAdminSection

    LaunchedEffect(active) {
        if (active != AdminSection.OVERVIEW && active != AdminSection.BROADCAST && active != AdminSection.PROFILES && active != AdminSection.ASSISTANT_AVATAR) {
            onLoadSection(active)
        }
    }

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
            Column(modifier = Modifier.weight(1f)) {
                Text("Admin • ${active.label}", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
                Text(active.description, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            }
            if (active != AdminSection.OVERVIEW && active != AdminSection.BROADCAST && active != AdminSection.PROFILES) {
                EntenSecondaryButton(onClick = { onLoadSection(active) }, testTag = "admin_refresh_section_button") {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Laden")
                }
            }
        }

        // Horizontale Schnellauswahl für alle 12 Admin-Bereiche (synchron mit Sidebar)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AdminSection.entries, key = { it.id }) { section ->
                val selected = section == active
                TvFocusCard(
                    onClick = { onSelectSection(section) },
                    testTag = "admin_tab_${section.id}",
                    shape = RoundedCornerShape(10.dp),
                    containerColor = if (selected) palette.accent400 else palette.surfaceElevated,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = section.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) palette.onAccent else palette.textPrimary
                    )
                }
            }
        }

        if (state.isLoadingAdmin) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = palette.accent400, strokeWidth = 2.dp)
                Text("Kommuniziere mit NAS-Admin-API...", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
            }
        }
        state.adminStatusMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.statusOnline.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) { Text(msg, style = MaterialTheme.typography.bodyMedium, color = palette.statusOnline) }
        }
        state.adminErrorMessage?.let { err ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.statusErrorBg)
                    .border(1.dp, palette.statusError.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) { Text(err, style = MaterialTheme.typography.bodyMedium, color = palette.statusError) }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (active) {
                AdminSection.OVERVIEW -> AdminOverviewGrid(onSelectSection = onSelectSection)
                AdminSection.BROADCAST -> AdminTvScreen(state = state, onSendBroadcast = onSendBroadcast)
                AdminSection.ERROR_REPORTS -> AdminErrorReportsPane(
                    reports = state.adminErrorReports,
                    onUpdateStatus = onUpdateErrorReportStatus,
                    onDelete = onDeleteErrorReport
                )
                AdminSection.ASSISTANT_AVATAR -> AdminAssistantAvatarPane(
                    onUpdateAvatar = onUpdateAssistantAvatar
                )
                AdminSection.LIBRARY -> AdminLibraryPane(
                    items = state.adminLibraryItems,
                    onSave = onSaveLibraryItem,
                    onDelete = onDeleteLibraryItem
                )
                AdminSection.PROFILES -> AdminCreateProfilePane(onCreate = onCreateProfile)
                AdminSection.GOOGLE_TV -> AdminGoogleTvPane(
                    googleTvJson = state.adminJsonSnapshots[AdminSection.GOOGLE_TV],
                    design5Json = state.adminDesign5Snapshot,
                    onSaveDesign5 = { payload ->
                        onPutAdminJson("/api/nas/admin/design5", payload, "Design-5-Einstellungen gespeichert.")
                    }
                )
                AdminSection.NETWORK -> AdminNetworkPane(
                    networkJson = state.adminJsonSnapshots[AdminSection.NETWORK],
                    fritzJson = state.adminFritzSnapshot,
                    onSaveNetwork = { payload ->
                        onPutAdminJson("/api/nas/admin/network-config", payload, "Netzwerk-Konfiguration gespeichert.")
                    },
                    onTestNetwork = {
                        onPostAdminJson("/api/nas/admin/network-config/test", JSONObject(), "Netzwerk-Test ausgeführt.")
                    },
                    onSaveFritz = { payload ->
                        onPutAdminJson("/api/nas/admin/fritz-discovery", payload, "Fritz!Box-Konfiguration gespeichert.")
                    },
                    onScanFritz = {
                        onPostAdminJson("/api/nas/admin/fritz-discovery/scan", JSONObject(), "Fritz!Box-Scan ausgeführt.")
                    }
                )
                AdminSection.PATHS -> AdminPathsPane(
                    pathJson = state.adminJsonSnapshots[AdminSection.PATHS],
                    scanFoldersJson = state.adminScanFoldersSnapshot,
                    onSavePaths = { payload ->
                        onPutAdminJson("/api/nas/admin/path-settings", payload, "Pfad-Einstellungen gespeichert.")
                    },
                    onSaveScanFolders = { payload ->
                        onPutAdminJson("/api/nas/admin/scan-folders", payload, "Scan-Ordner gespeichert.")
                    }
                )
                AdminSection.TMDB -> AdminTmdbPane(
                    tmdbJson = state.adminJsonSnapshots[AdminSection.TMDB],
                    onSave = { payload ->
                        onPutAdminJson("/api/nas/admin/tmdb-config", payload, "TMDB-Konfiguration gespeichert.")
                    },
                    onTest = { payload ->
                        onPostAdminJson("/api/nas/admin/tmdb-config/test", payload, "TMDB-Verbindungstest abgeschlossen.")
                    }
                )
                AdminSection.AUTH_METHODS -> AdminAuthMethodsPane(
                    authJson = state.adminJsonSnapshots[AdminSection.AUTH_METHODS],
                    onSave = { payload ->
                        onPutAdminJson("/api/nas/admin/nas-auth-methods", payload, "Anmeldewege gespeichert.")
                    }
                )
                AdminSection.USER_STORAGE -> AdminUserStoragePane(
                    storageJson = state.adminJsonSnapshots[AdminSection.USER_STORAGE],
                    onSave = { payload ->
                        onPutAdminJson("/api/nas/admin/user-storage", payload, "Speichereinstellungen gespeichert.")
                    }
                )
            }
        }
    }
}

@Composable
private fun AdminOverviewGrid(onSelectSection: (AdminSection) -> Unit) {
    val palette = LocalEntenPalette.current
    val sections = remember { AdminSection.entries.filter { it != AdminSection.OVERVIEW } }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(sections.chunked(2)) { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { sec ->
                    TvFocusCard(
                        onClick = { onSelectSection(sec) },
                        testTag = "admin_hub_${sec.id}",
                        containerColor = palette.surface,
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(sec.label, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(sec.description, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AdminErrorReportsPane(
    reports: List<AdminErrorReport>,
    onUpdateStatus: (String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    val palette = LocalEntenPalette.current
    if (reports.isEmpty()) {
        AdminEmptyCard("Keine Fehlermeldungen vorhanden (oder noch nicht vom NAS geladen).")
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(reports, key = { it.id }) { rep ->
            AdminCard {
                Text(rep.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                if (rep.message.isNotBlank()) Text(rep.message, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                Text(
                    "Status: ${rep.status} • Melder: ${rep.reporter.ifBlank { "—" }} • ${rep.createdAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent400
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EntenSecondaryButton(onClick = { onUpdateStatus(rep.id, "open") }, testTag = "err_open_${rep.id}") { Text("Offen") }
                    EntenSecondaryButton(onClick = { onUpdateStatus(rep.id, "in_progress") }, testTag = "err_prog_${rep.id}") { Text("In Arbeit") }
                    EntenPrimaryButton(onClick = { onUpdateStatus(rep.id, "resolved") }, testTag = "err_done_${rep.id}") { Text("Gelöst") }
                    EntenSecondaryButton(onClick = { onDelete(rep.id) }, testTag = "err_del_${rep.id}") {
                        Icon(Icons.Rounded.Delete, contentDescription = "Löschen", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAssistantAvatarPane(onUpdateAvatar: (String?) -> Unit) {
    var dataUrl by remember { mutableStateOf("") }
    AdminCard {
        Text("Enten-Assistent Avatar (PUT /api/nas/admin/assistant-avatar)", style = MaterialTheme.typography.titleLarge, color = LocalEntenPalette.current.textPrimary)
        Text(
            "Erwartet eine Base64-Data-URL (PNG/JPEG/WebP/GIF, max. ca. 1,3 MB) oder leer zum Zurücksetzen auf die Standard-Ente.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalEntenPalette.current.textSecondary
        )
        AdminField(value = dataUrl, onValueChange = { dataUrl = it }, label = "Data-URL (data:image/png;base64,...)", tag = "admin_avatar_input", singleLine = false)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EntenPrimaryButton(onClick = { onUpdateAvatar(dataUrl.trim().ifBlank { null }) }, testTag = "admin_avatar_save") {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Speichern")
            }
            EntenSecondaryButton(onClick = { onUpdateAvatar(null) }, testTag = "admin_avatar_reset") {
                Text("Auf Standard zurücksetzen")
            }
        }
    }
}

@Composable
private fun AdminLibraryPane(
    items: List<AdminLibraryItem>,
    onSave: (AdminLibraryItem) -> Unit,
    onDelete: (String) -> Unit
) {
    val palette = LocalEntenPalette.current
    var editing by remember { mutableStateOf<AdminLibraryItem?>(null) }

    editing?.let { current ->
        var title by remember(current.id) { mutableStateOf(current.title) }
        var genre by remember(current.id) { mutableStateOf(current.genre) }
        var year by remember(current.id) { mutableStateOf(current.year.toString()) }
        var fsk by remember(current.id) { mutableStateOf(current.fsk.toString()) }
        var nasPath by remember(current.id) { mutableStateOf(current.nasPath) }
        var synopsis by remember(current.id) { mutableStateOf(current.synopsis) }

        AdminCard {
            Text("Eintrag bearbeiten", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            AdminField(title, { title = it }, "Titel", "admin_lib_title")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { AdminField(genre, { genre = it }, "Genre", "admin_lib_genre") }
                Box(Modifier.weight(0.5f)) { AdminField(year, { year = it }, "Jahr", "admin_lib_year") }
                Box(Modifier.weight(0.5f)) { AdminField(fsk, { fsk = it }, "FSK", "admin_lib_fsk") }
            }
            AdminField(nasPath, { nasPath = it }, "NAS-Dateipfad", "admin_lib_path")
            AdminField(synopsis, { synopsis = it }, "Beschreibung", "admin_lib_synopsis", singleLine = false)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EntenPrimaryButton(
                    onClick = {
                        onSave(
                            current.copy(
                                title = title,
                                genre = genre,
                                year = year.toIntOrNull() ?: current.year,
                                fsk = fsk.toIntOrNull() ?: current.fsk,
                                nasPath = nasPath,
                                synopsis = synopsis
                            )
                        )
                        editing = null
                    },
                    testTag = "admin_lib_save"
                ) { Text("Speichern") }
                EntenSecondaryButton(onClick = { editing = null }, testTag = "admin_lib_cancel") { Text("Abbrechen") }
            }
        }
        return
    }

    if (items.isEmpty()) {
        AdminEmptyCard("Keine NAS-Katalogeinträge geladen. Bitte oben auf „Laden“ tippen (Admin-Anmeldung erforderlich).")
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(items, key = { it.id }) { item ->
            AdminCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Text("${item.kind} • ${item.genre} • ${item.year} • FSK ${item.fsk}", style = MaterialTheme.typography.labelSmall, color = palette.accent400)
                        if (item.nasPath.isNotBlank()) Text(item.nasPath, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EntenSecondaryButton(onClick = { editing = item }, testTag = "admin_lib_edit_${item.id}") { Text("Bearbeiten") }
                        EntenSecondaryButton(onClick = { onDelete(item.id) }, testTag = "admin_lib_del_${item.id}") {
                            Icon(Icons.Rounded.Delete, contentDescription = "Löschen", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCreateProfilePane(onCreate: (String, String, String, String, Int) -> Unit) {
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isAdmin by remember { mutableStateOf(false) }
    var fskLimit by remember { mutableIntStateOf(18) }
    val palette = LocalEntenPalette.current
    val fskOptions = remember { listOf(0, 6, 12, 16, 18) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminCard {
                Text("Neues Benutzerprofil anlegen (POST /api/nas/admin/profiles)", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                AdminField(username, { username = it }, "Benutzername (z. B. anna)", "admin_prof_user")
                AdminField(displayName, { displayName = it }, "Anzeigename", "admin_prof_display")
                AdminField(password, { password = it }, "Passwort (mind. 4 Zeichen)", "admin_prof_pass", isPassword = true)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Admin-Rechte:", color = palette.textPrimary)
                    Switch(checked = isAdmin, onCheckedChange = { isAdmin = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("FSK-Limit:", color = palette.textPrimary)
                    fskOptions.forEach { lvl ->
                        TvFocusCard(
                            onClick = { fskLimit = lvl },
                            testTag = "admin_fsk_$lvl",
                            containerColor = if (fskLimit == lvl) palette.accent400 else palette.surfaceElevated,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("FSK $lvl", color = if (fskLimit == lvl) palette.onAccent else palette.textPrimary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                EntenPrimaryButton(
                    onClick = {
                        onCreate(username, displayName, password, if (isAdmin) "admin" else "family", fskLimit)
                        password = ""
                    },
                    testTag = "admin_prof_create_btn"
                ) { Text("Profil anlegen") }
            }
        }
    }
}

@Composable
private fun AdminGoogleTvPane(
    googleTvJson: JSONObject?,
    design5Json: JSONObject?,
    onSaveDesign5: (JSONObject) -> Unit
) {
    val palette = LocalEntenPalette.current
    var blockedCsv by remember(design5Json) {
        val arr = design5Json?.optJSONArray("globalBlockedTiles") ?: JSONArray()
        mutableStateOf((0 until arr.length()).joinToString(", ") { arr.optString(it) })
    }
    var applyAll by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminCard {
                Text("Gekoppelte Google-TV-Geräte", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                val devices = googleTvJson?.optJSONObject("devices")
                if (devices == null || devices.length() == 0) {
                    Text("Keine Google-TV-Geräte gemeldet.", color = palette.textSecondary)
                } else {
                    val keys = devices.keys()
                    while (keys.hasNext()) {
                        val id = keys.next()
                        val d = devices.optJSONObject(id)
                        val name = d?.optString("label", d.optString("deviceName", id)).orEmpty()
                        val prio = d?.optString("priorityUsername", "—").orEmpty()
                        Text("• $name ($id) — Priorität: $prio", color = palette.textSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        item {
            AdminCard {
                Text("Design 5 Standard-Sperren (/api/nas/admin/design5)", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                AdminField(blockedCsv, { blockedCsv = it }, "Global gesperrte Kacheln (Kommagetrennt)", "admin_d5_blocked")
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Auf alle Profile anwenden:", color = palette.textPrimary)
                    Switch(checked = applyAll, onCheckedChange = { applyAll = it })
                }
                EntenPrimaryButton(
                    onClick = {
                        val arr = JSONArray()
                        blockedCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach(arr::put)
                        onSaveDesign5(JSONObject().put("globalBlockedTiles", arr).put("applyDefaultToAllProfiles", applyAll))
                    },
                    testTag = "admin_d5_save"
                ) { Text("Design-5-Regeln speichern") }
            }
        }
    }
}

@Composable
private fun AdminNetworkPane(
    networkJson: JSONObject?,
    fritzJson: JSONObject?,
    onSaveNetwork: (JSONObject) -> Unit,
    onTestNetwork: () -> Unit,
    onSaveFritz: (JSONObject) -> Unit,
    onScanFritz: () -> Unit
) {
    val cfg = networkJson?.optJSONObject("config") ?: JSONObject()
    val fCfg = fritzJson?.optJSONObject("config") ?: JSONObject()
    var lanAddress by remember(networkJson) { mutableStateOf(cfg.optString("lanAddress", "")) }
    var remoteAddress by remember(networkJson) { mutableStateOf(cfg.optString("remoteAddress", "")) }
    var autoFallback by remember(networkJson) { mutableStateOf(cfg.optBoolean("autoFallbackToRemote", true)) }
    var selfSigned by remember(networkJson) { mutableStateOf(cfg.optBoolean("allowLocalSelfSignedTls", true)) }
    var fritzEnabled by remember(fritzJson) { mutableStateOf(fCfg.optBoolean("enabled", false)) }
    var fritzSubnet by remember(fritzJson) { mutableStateOf(fCfg.optString("subnetCidr", "")) }
    var fritzPort by remember(fritzJson) { mutableStateOf(fCfg.optString("probePort", "3000")) }
    val palette = LocalEntenPalette.current

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminCard {
                Text("Netzwerk-Konfiguration", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                AdminField(lanAddress, { lanAddress = it }, "LAN-Adresse (z. B. http://192.168.178.100:3000)", "admin_net_lan")
                AdminField(remoteAddress, { remoteAddress = it }, "Remote-Adresse (DynDNS/VPN/Proxy)", "admin_net_remote")
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Auto-Fallback", color = palette.textPrimary)
                        Spacer(Modifier.width(6.dp))
                        Switch(checked = autoFallback, onCheckedChange = { autoFallback = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Self-Signed TLS", color = palette.textPrimary)
                        Spacer(Modifier.width(6.dp))
                        Switch(checked = selfSigned, onCheckedChange = { selfSigned = it })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EntenPrimaryButton(
                        onClick = {
                            onSaveNetwork(
                                JSONObject()
                                    .put("lanAddress", lanAddress.trim())
                                    .put("remoteAddress", remoteAddress.trim())
                                    .put("autoFallbackToRemote", autoFallback)
                                    .put("allowLocalSelfSignedTls", selfSigned)
                            )
                        },
                        testTag = "admin_net_save"
                    ) { Text("Speichern") }
                    EntenSecondaryButton(onClick = onTestNetwork, testTag = "admin_net_test") { Text("Verbindung testen") }
                }
            }
        }
        item {
            AdminCard {
                Text("Fritz!Box-Heimnetz-Erkennung", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Aktiv:", color = palette.textPrimary)
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = fritzEnabled, onCheckedChange = { fritzEnabled = it })
                }
                AdminField(fritzSubnet, { fritzSubnet = it }, "Subnetz (z. B. 192.168.178.0/24)", "admin_fritz_subnet")
                AdminField(fritzPort, { fritzPort = it }, "Probe-Port", "admin_fritz_port")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EntenPrimaryButton(
                        onClick = {
                            onSaveFritz(
                                JSONObject()
                                    .put("enabled", fritzEnabled)
                                    .put("subnetCidr", fritzSubnet.trim())
                                    .put("probePort", fritzPort.trim())
                            )
                        },
                        testTag = "admin_fritz_save"
                    ) { Text("Speichern") }
                    EntenSecondaryButton(onClick = onScanFritz, testTag = "admin_fritz_scan") { Text("Heimnetz scannen") }
                }
            }
        }
    }
}

@Composable
private fun AdminPathsPane(
    pathJson: JSONObject?,
    scanFoldersJson: JSONObject?,
    onSavePaths: (JSONObject) -> Unit,
    onSaveScanFolders: (JSONObject) -> Unit
) {
    val s = pathJson?.optJSONObject("settings") ?: JSONObject()
    val sc = scanFoldersJson?.optJSONObject("settings") ?: scanFoldersJson ?: JSONObject()
    var vaultBase by remember(pathJson) { mutableStateOf(s.optString("vaultBasePath", "")) }
    var vaultFile by remember(pathJson) { mutableStateOf(s.optString("vaultFileName", "")) }
    var uploadsSub by remember(pathJson) { mutableStateOf(s.optString("uploadsSubdir", "")) }
    var scanMode by remember(scanFoldersJson) { mutableStateOf(sc.optString("scanMode", "all")) }
    var foldersCsv by remember(scanFoldersJson) {
        val arr = sc.optJSONArray("selectedFolders") ?: JSONArray()
        mutableStateOf((0 until arr.length()).joinToString(", ") { arr.optString(it) })
    }
    val palette = LocalEntenPalette.current

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AdminCard {
                Text("NAS-Speicherpfade", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                AdminField(vaultBase, { vaultBase = it }, "Tresor-Basisverzeichnis", "admin_path_base")
                AdminField(vaultFile, { vaultFile = it }, "Tresor-Dateiname", "admin_path_file")
                AdminField(uploadsSub, { uploadsSub = it }, "Upload-Unterordner", "admin_path_uploads")
                EntenPrimaryButton(
                    onClick = {
                        onSavePaths(
                            JSONObject()
                                .put("vaultBasePath", vaultBase.trim())
                                .put("vaultFileName", vaultFile.trim())
                                .put("uploadsSubdir", uploadsSub.trim())
                        )
                    },
                    testTag = "admin_path_save"
                ) { Text("Pfade speichern") }
            }
        }
        item {
            AdminCard {
                Text("Scan-Ordner", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                AdminField(scanMode, { scanMode = it }, "Scan-Modus (all / selected)", "admin_scan_mode")
                AdminField(foldersCsv, { foldersCsv = it }, "Ausgewählte Ordner (Kommagetrennt)", "admin_scan_folders", singleLine = false)
                EntenPrimaryButton(
                    onClick = {
                        val arr = JSONArray()
                        foldersCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach(arr::put)
                        onSaveScanFolders(JSONObject().put("scanMode", scanMode.trim()).put("selectedFolders", arr))
                    },
                    testTag = "admin_scan_save"
                ) { Text("Scan-Ordner speichern") }
            }
        }
    }
}

@Composable
private fun AdminTmdbPane(
    tmdbJson: JSONObject?,
    onSave: (JSONObject) -> Unit,
    onTest: (JSONObject) -> Unit
) {
    val st = tmdbJson?.optJSONObject("status") ?: JSONObject()
    var apiKey by remember { mutableStateOf("") }
    var readToken by remember { mutableStateOf("") }
    val palette = LocalEntenPalette.current

    AdminCard {
        Text("TMDB API-Konfiguration", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Text(
            "Status auf NAS: API-Key ${if (st.optBoolean("hasApiKey")) "gesetzt" else "fehlt"} • Read-Token ${if (st.optBoolean("hasReadToken")) "gesetzt" else "fehlt"} (Quelle: ${st.optString("source", "—")})",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.accent400
        )
        AdminField(apiKey, { apiKey = it }, "Neuer TMDB API-Key (leer lassen = unverändert)", "admin_tmdb_key", isPassword = true)
        AdminField(readToken, { readToken = it }, "Neuer TMDB Read-Token (leer lassen = unverändert)", "admin_tmdb_token", isPassword = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EntenPrimaryButton(
                onClick = {
                    val p = JSONObject()
                    if (apiKey.isNotBlank()) p.put("apiKey", apiKey.trim())
                    if (readToken.isNotBlank()) p.put("readToken", readToken.trim())
                    onSave(p)
                    apiKey = ""
                    readToken = ""
                },
                testTag = "admin_tmdb_save"
            ) { Text("Speichern") }
            EntenSecondaryButton(
                onClick = {
                    val p = JSONObject()
                    if (apiKey.isNotBlank()) p.put("apiKey", apiKey.trim())
                    if (readToken.isNotBlank()) p.put("readToken", readToken.trim())
                    onTest(p)
                },
                testTag = "admin_tmdb_test"
            ) { Text("TMDB testen") }
        }
    }
}

@Composable
private fun AdminAuthMethodsPane(
    authJson: JSONObject?,
    onSave: (JSONObject) -> Unit
) {
    val palette = LocalEntenPalette.current
    val current = remember(authJson) {
        val arr = authJson?.optJSONArray("allowedProtocols") ?: JSONArray()
        (0 until arr.length()).map { arr.optString(it) }.toSet()
    }
    var protocolsCsv by remember(current) { mutableStateOf(current.joinToString(", ")) }

    AdminCard {
        Text("Erlaubte NAS-Anmeldewege", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Text("Aktive Protokolle kommagetrennt (z. B. https, http, smb, webdav):", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
        AdminField(protocolsCsv, { protocolsCsv = it }, "Protokolle", "admin_auth_protocols")
        EntenPrimaryButton(
            onClick = {
                val arr = JSONArray()
                protocolsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach(arr::put)
                onSave(JSONObject().put("allowedProtocols", arr))
            },
            testTag = "admin_auth_save"
        ) { Text("Speichern") }
    }
}

@Composable
private fun AdminUserStoragePane(
    storageJson: JSONObject?,
    onSave: (JSONObject) -> Unit
) {
    val cfg = storageJson?.optJSONObject("config") ?: JSONObject()
    var mode by remember(storageJson) { mutableStateOf(cfg.optString("mode", "nas")) }
    var provider by remember(storageJson) { mutableStateOf(cfg.optString("cloudProvider", "google_drive")) }
    var webdavUrl by remember(storageJson) { mutableStateOf(cfg.optString("webdavUrl", "")) }
    var webdavUser by remember(storageJson) { mutableStateOf(cfg.optString("webdavUsername", "")) }
    var webdavPath by remember(storageJson) { mutableStateOf(cfg.optString("webdavRemotePath", "")) }
    val palette = LocalEntenPalette.current

    AdminCard {
        Text("Nutzerdaten & Cloud-Speicher", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("nas" to "Lokal auf NAS", "cloud" to "Cloud-Sync").forEach { (id, lbl) ->
                TvFocusCard(
                    onClick = { mode = id },
                    testTag = "admin_storage_mode_$id",
                    containerColor = if (mode == id) palette.accent400 else palette.surfaceElevated,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) { Text(lbl, color = if (mode == id) palette.onAccent else palette.textPrimary) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("google_drive" to "Google Drive", "webdav" to "WebDAV").forEach { (id, lbl) ->
                TvFocusCard(
                    onClick = { provider = id },
                    testTag = "admin_storage_prov_$id",
                    containerColor = if (provider == id) palette.accent400 else palette.surfaceElevated,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) { Text(lbl, color = if (provider == id) palette.onAccent else palette.textPrimary) }
            }
        }
        if (provider == "webdav") {
            AdminField(webdavUrl, { webdavUrl = it }, "WebDAV-URL", "admin_webdav_url")
            AdminField(webdavUser, { webdavUser = it }, "WebDAV-Benutzer", "admin_webdav_user")
            AdminField(webdavPath, { webdavPath = it }, "WebDAV-Pfad", "admin_webdav_path")
        }
        EntenPrimaryButton(
            onClick = {
                onSave(
                    JSONObject()
                        .put("mode", mode)
                        .put("cloudProvider", provider)
                        .put("webdavUrl", webdavUrl.trim())
                        .put("webdavUsername", webdavUser.trim())
                        .put("webdavRemotePath", webdavPath.trim())
                )
            },
            testTag = "admin_storage_save"
        ) { Text("Speicher-Modus speichern") }
    }
}

@Composable
private fun AdminCard(content: @Composable () -> Unit) {
    val palette = LocalEntenPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) { content() }
}

@Composable
private fun AdminEmptyCard(text: String) {
    AdminCard {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = LocalEntenPalette.current.textSecondary)
    }
}

@Composable
private fun AdminField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    tag: String,
    singleLine: Boolean = true,
    isPassword: Boolean = false
) {
    val palette = LocalEntenPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = if (isPassword) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent400,
            unfocusedBorderColor = palette.borderStrong,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary
        ),
        modifier = Modifier.fillMaxWidth().testTag(tag)
    )
}
