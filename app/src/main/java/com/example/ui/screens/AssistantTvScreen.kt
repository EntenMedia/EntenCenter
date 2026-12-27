package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Image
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiTaskModel
import com.example.data.ImageGenSize
import com.example.ui.components.EntenPrimaryButton
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.LocalEntenPalette
import com.example.vm.EntenUiState

@Composable
fun AssistantTvScreen(
    state: EntenUiState,
    isFirebaseReady: Boolean,
    onSendMessage: (String) -> Unit,
    onSelectModel: (AiTaskModel) -> Unit,
    onSelectMode: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onSelectImageSize: (ImageGenSize) -> Unit,
    onGenerateImage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    var input by remember { mutableStateOf("") }
    var imagePrompt by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ec_assistant_duck_avatar),
                    contentDescription = stringResource(R.string.cd_assistant_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Enten-Assistent (Nativ • Gemini)",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (isFirebaseReady) {
                            "Firebase AI Logic aktiv • kein API-Key nötig"
                        } else {
                            "Firebase wird initialisiert..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFirebaseReady) palette.statusOnline else palette.accent400
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AiTaskModel.entries.forEach { m ->
                    val selected = state.selectedAiModel == m
                    TvFocusCard(
                        onClick = { onSelectModel(m) },
                        testTag = "ai_model_${m.name.lowercase()}",
                        shape = RoundedCornerShape(8.dp),
                        containerColor = if (selected) palette.accent400 else palette.surfaceElevated,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = m.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) palette.onAccent else palette.textPrimary
                        )
                    }
                }
            }
        }

        // Moduswahl + Bildgenerierung (1K / 2K / 4K)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("auto" to "Chat & Suche", "watchlist" to "Watchlist", "playlist" to "Playlist").forEach { (id, label) ->
                val active = state.aiMode == id
                TvFocusCard(
                    onClick = { onSelectMode(id) },
                    testTag = "ai_mode_$id",
                    shape = RoundedCornerShape(8.dp),
                    containerColor = if (active) palette.accent400.copy(alpha = 0.22f) else palette.surface,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) palette.accent300 else palette.textSecondary
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text("Bildgröße:", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
            ImageGenSize.entries.forEach { sz ->
                val active = state.selectedImageSize == sz
                TvFocusCard(
                    onClick = { onSelectImageSize(sz) },
                    testTag = "ai_img_size_${sz.label}",
                    shape = RoundedCornerShape(8.dp),
                    containerColor = if (active) palette.accent400 else palette.surfaceElevated,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = sz.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) palette.onAccent else palette.textPrimary
                    )
                }
            }
        }

        // Chat-Verlauf
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.chatMessages.isEmpty()) {
                item {
                    Text(
                        text = "Quak! Stell mir eine Frage zu Filmen, Serien, Watchlists oder Playlists.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textMuted
                    )
                }
            }
            items(state.chatMessages, key = { it.id }) { msg ->
                val isUser = msg.role == "user"
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                ) {
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isUser) palette.accent400.copy(alpha = 0.2f) else palette.surfaceElevated)
                            .border(
                                1.dp,
                                if (isUser) palette.accent400.copy(alpha = 0.5f) else palette.border,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.textPrimary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = listOfNotNull(
                                    msg.timestampLabel.takeIf { it.isNotBlank() },
                                    msg.modelLabel.takeIf { it.isNotBlank() }
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted
                            )
                            if (!isUser) {
                                EntenSecondaryButton(
                                    onClick = { onSpeakText(msg.text) },
                                    testTag = "ai_tts_${msg.id}"
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Vorlesen", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Vorlesen (TTS)")
                                }
                            }
                        }
                    }
                }
            }
            if (state.isAiLoading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = palette.accent400)
                        Spacer(Modifier.width(8.dp))
                        Text("Die Ente denkt nach...", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                    }
                }
            }
            state.aiError?.let { err ->
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.statusErrorBg)
                            .border(1.dp, palette.statusError.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(12.dp)
                    ) {
                        Text(err, style = MaterialTheme.typography.bodyMedium, color = palette.statusError)
                    }
                }
            }
            state.lastTtsStatus?.let { info ->
                item { Text("TTS: $info", style = MaterialTheme.typography.labelSmall, color = palette.accent300) }
            }
            if (state.isGeneratingImage) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = palette.accent400)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            state.lastGeneratedImageStatus ?: "Generiere Bild...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.accent300
                        )
                    }
                }
            } else {
                state.lastGeneratedImageStatus?.let { info ->
                    item {
                        Text(
                            "Bildgenerator: $info",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (info.startsWith("Fehler:")) palette.statusError else palette.accent300
                        )
                    }
                }
            }
            state.generatedImageBitmap?.let { bmp ->
                item {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "KI-generiertes Cover",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, palette.accent400.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    )
                }
            }
        }

        // Chat Eingabe
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Nachricht an den Enten-Assistenten...") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent400,
                    unfocusedBorderColor = palette.borderStrong,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input")
            )
            EntenPrimaryButton(
                onClick = {
                    onSendMessage(input)
                    input = ""
                },
                enabled = !state.isAiLoading,
                testTag = "ai_send_button"
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Senden", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Senden")
            }
        }

        // Bildgenerator (1K / 2K / 4K)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = imagePrompt,
                onValueChange = { imagePrompt = it },
                placeholder = { Text("Cover-/Banner-Idee für ${state.selectedImageSize.label}-Bildgenerator...") },
                leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent400,
                    unfocusedBorderColor = palette.borderStrong,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_image_prompt_input")
            )
            EntenSecondaryButton(
                onClick = { onGenerateImage(imagePrompt) },
                testTag = "ai_generate_image_button"
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("${state.selectedImageSize.label} Bild")
            }
        }
    }
}
