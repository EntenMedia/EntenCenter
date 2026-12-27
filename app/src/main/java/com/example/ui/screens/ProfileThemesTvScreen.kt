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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.data.PlayerSettings
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.AutoThemeConfig
import com.example.ui.theme.AutoThemeDayTarget
import com.example.ui.theme.AutoThemeMode
import com.example.ui.theme.Design4AccentPresets
import com.example.ui.theme.Design4BasePresets
import com.example.ui.theme.Design4ColorSelection
import com.example.ui.theme.Design5AccentPresets
import com.example.ui.theme.Design5TilePresets
import com.example.ui.theme.HomeDesignId
import com.example.ui.theme.LocalEntenPalette
import com.example.ui.theme.ThemePresetId
import com.example.ui.theme.paletteFor
import com.example.vm.EntenUiState

@Composable
fun ProfileThemesTvScreen(
    state: EntenUiState,
    onSelectTheme: (ThemePresetId) -> Unit,
    onSelectHomeDesign: (HomeDesignId) -> Unit,
    onUpdateAutoTheme: (AutoThemeConfig) -> Unit,
    onUpdateDesign4Colors: (Design4ColorSelection) -> Unit,
    onUpdateDesign5Colors: (String, String) -> Unit,
    onUpdatePlayerSettings: ((PlayerSettings) -> PlayerSettings) -> Unit,
    onToggleTvBackLongPress: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    val prefs = state.preferences

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionCard("Aktives Profil & Legacy-Speicher") {
                Text(
                    text = "Angemeldeter Benutzer: ${state.nasStatus.activeUser}",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = "Gespeicherte Server-URL (entencenter_prefs): ${state.nasStatus.serverUrl.ifBlank { "nicht hinterlegt" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Text(
                    text = "Verschlüsselter NAS-Vault (entencenter_secure_vault): ${if (state.hasLegacyVault) "gefunden" else "nicht vorhanden"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted
                )
            }
        }

        // Alle 11 Themes
        item {
            SectionCard("Alle 11 Farbschemata (Themes)") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ThemePresetId.entries) { preset ->
                        val preview = paletteFor(preset)
                        val selected = prefs.themePreset == preset
                        TvFocusCard(
                            onClick = { onSelectTheme(preset) },
                            testTag = "theme_preset_${preset.id}",
                            containerColor = if (selected) palette.accent400.copy(alpha = 0.2f) else palette.surfaceElevated,
                            modifier = Modifier.width(172.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(preview.bg)
                                        .border(3.dp, preview.accent400, CircleShape)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Design 1–5
        item {
            SectionCard("Startseiten-Design (Design 1 – Design 5)") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(HomeDesignId.entries) { d ->
                        val active = prefs.homeDesign == d
                        TvFocusCard(
                            onClick = { onSelectHomeDesign(d) },
                            testTag = "home_design_${d.id}",
                            containerColor = if (active) palette.accent400 else palette.surfaceElevated,
                            modifier = Modifier.width(200.dp)
                        ) {
                            Column {
                                Text(
                                    text = d.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) palette.onAccent else palette.textPrimary
                                )
                                Text(
                                    text = d.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) palette.onAccent.copy(alpha = 0.85f) else palette.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Design 4 Farben (Nachtviolett)
        item {
            SectionCard("Design 4 Farben (Nachtviolett)") {
                Text("Akzentfarbe", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Design4AccentPresets) { p ->
                        val hex = String.format("#%06X", 0xFFFFFF and p.color.toArgb())
                        ColorPresetChip(
                            label = p.label,
                            color = p.color,
                            onClick = { onUpdateDesign4Colors(prefs.design4Colors.copy(accentHex = hex)) }
                        )
                    }
                }
                Text("Grundfarbe", style = MaterialTheme.typography.labelLarge, color = palette.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Design4BasePresets) { p ->
                        val hex = String.format("#%06X", 0xFFFFFF and p.color.toArgb())
                        ColorPresetChip(
                            label = p.label,
                            color = p.color,
                            onClick = { onUpdateDesign4Colors(prefs.design4Colors.copy(baseHex = hex)) }
                        )
                    }
                }
            }
        }

        // Design 5 Farbpalette
        item {
            SectionCard("Design 5 Farbpalette") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Design5AccentPresets) { p ->
                        val hex = String.format("#%06X", 0xFFFFFF and p.color.toArgb())
                        ColorPresetChip(
                            label = "Akzent: ${p.label}",
                            color = p.color,
                            onClick = { onUpdateDesign5Colors(hex, prefs.design5BaseHex) }
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(Design5TilePresets.take(8)) { p ->
                        val hex = String.format("#%06X", 0xFFFFFF and p.color.toArgb())
                        ColorPresetChip(
                            label = p.label,
                            color = p.color,
                            onClick = { onUpdateDesign5Colors(prefs.design5AccentHex, hex) }
                        )
                    }
                }
            }
        }

        // Auto-Theme
        item {
            SectionCard("Automatisches Theme (Tag / Nacht)") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutoThemeMode.entries.forEach { m ->
                        val active = prefs.autoTheme.mode == m
                        TvFocusCard(
                            onClick = { onUpdateAutoTheme(prefs.autoTheme.copy(mode = m)) },
                            testTag = "auto_theme_${m.id}",
                            containerColor = if (active) palette.accent400 else palette.surfaceElevated,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = m.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) palette.onAccent else palette.textPrimary
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutoThemeDayTarget.entries.forEach { t ->
                        val active = prefs.autoTheme.dayTarget == t
                        TvFocusCard(
                            onClick = { onUpdateAutoTheme(prefs.autoTheme.copy(dayTarget = t)) },
                            testTag = "auto_day_${t.id}",
                            containerColor = if (active) palette.accent400.copy(alpha = 0.25f) else palette.surfaceElevated,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Tag: ${t.label}",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Player- & TV-Steuerungs-Einstellungen
        item {
            SectionCard("Player & Fernbedienung") {
                ToggleRow(
                    label = "Hardware-Dekodierung bevorzugen (TV-Leistung)",
                    checked = prefs.playerSettings.preferHardwareDecoder,
                    onCheckedChange = { v -> onUpdatePlayerSettings { it.copy(preferHardwareDecoder = v) } }
                )
                ToggleRow(
                    label = "Software-Dekoder als Fallback erlauben",
                    checked = prefs.playerSettings.allowSoftwareFallback,
                    onCheckedChange = { v -> onUpdatePlayerSettings { it.copy(allowSoftwareFallback = v) } }
                )
                ToggleRow(
                    label = "TV Zurück-Taste lang drücken für Startseite",
                    checked = prefs.tvBackLongPressEnabled,
                    onCheckedChange = onToggleTvBackLongPress
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("off" to "Nachtmodus Aus", "voice" to "Sprache betonen", "night" to "Nachtmodus").forEach { (id, label) ->
                        val active = prefs.playerSettings.nightMode == id
                        TvFocusCard(
                            onClick = { onUpdatePlayerSettings { it.copy(nightMode = id) } },
                            testTag = "night_mode_$id",
                            containerColor = if (active) palette.accent400 else palette.surfaceElevated,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) palette.onAccent else palette.textPrimary
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("off", "15", "30", "45", "60", "90", "end_of_item").forEach { s ->
                        val active = prefs.playerSettings.sleepTimerMode == s
                        TvFocusCard(
                            onClick = { onUpdatePlayerSettings { it.copy(sleepTimerMode = s) } },
                            testTag = "sleep_timer_$s",
                            containerColor = if (active) palette.accent400 else palette.surfaceElevated,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = when (s) {
                                    "off" -> "Timer Aus"
                                    "end_of_item" -> "Titelende"
                                    else -> "${s}m"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) palette.onAccent else palette.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    val palette = LocalEntenPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surface)
            .border(1.dp, palette.border, RoundedCornerShape(14.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = palette.accent300)
        content()
    }
}

@Composable
private fun ColorPresetChip(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    val palette = LocalEntenPalette.current
    TvFocusCard(
        onClick = onClick,
        testTag = "color_chip_$label",
        containerColor = palette.surfaceElevated,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, palette.borderStrong, CircleShape)
            )
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val palette = LocalEntenPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.textPrimary, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
