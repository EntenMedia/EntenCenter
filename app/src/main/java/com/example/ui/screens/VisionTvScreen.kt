package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ImageSearch
import androidx.compose.material.icons.rounded.PhotoLibrary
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.EntenPrimaryButton
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.LocalEntenPalette
import com.example.vm.EntenUiState

/**
 * Nativer Bild-Scanner (EntenRoute.VISION) mit echtem Firebase-AI-Logic-Gemini-Vision.
 * Nutzt den berechtigungsfreien Android Photo Picker (PickVisualMedia) oder Katalog-Cover.
 */
@Composable
fun VisionTvScreen(
    state: EntenUiState,
    isFirebaseReady: Boolean,
    onSelectBitmap: (Bitmap) -> Unit,
    onAnalyze: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var promptText by remember {
        mutableStateOf("Erkenne Titel, Genre, Stimmung und wichtige Details in diesem Bild.")
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                @Suppress("DEPRECATION")
                val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                        decoder.isMutableRequired = false
                    }
                } else {
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                val scaled = scaleBitmapForVision(raw, 1280)
                onSelectBitmap(scaled)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bild-Scanner",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary
                )
                Text(
                    text = if (isFirebaseReady) {
                        "Gemini Vision aktiv (Firebase AI Logic · ohne API-Key)"
                    } else {
                        "Firebase AI Logic nicht initialisiert"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isFirebaseReady) palette.accent300 else palette.textMuted
                )
            }
            EntenSecondaryButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                testTag = "vision_pick_photo_button"
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Bild wählen")
            }
        }

        // Katalog-Poster direkt zum Testen/Scannen auswählbar
        Text(
            text = "Oder Poster aus deiner EntenTheke scannen:",
            style = MaterialTheme.typography.labelLarge,
            color = palette.textSecondary
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(state.mediaItems.take(8), key = { it.id }) { item ->
                TvFocusCard(
                    onClick = {
                        scope.launch {
                            val bmp = withContext(Dispatchers.IO) {
                                runCatching {
                                    val raw = BitmapFactory.decodeResource(context.resources, item.posterRes)
                                    raw?.let { scaleBitmapForVision(it, 1024) }
                                }.getOrNull()
                            }
                            if (bmp != null) onSelectBitmap(bmp)
                        }
                    },
                    testTag = "vision_sample_${item.id}",
                    contentPadding = PaddingValues(6.dp),
                    modifier = Modifier.width(120.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MediaArtwork(
                            imageUrl = item.imageUrl,
                            fallbackRes = item.posterRes,
                            contentDescription = item.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Vorschau + Frage
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .width(240.dp)
                    .height(180.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface)
                    .border(1.dp, palette.borderStrong, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = state.visionBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Ausgewähltes Scan-Bild",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Icon(
                            Icons.Rounded.ImageSearch,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Noch kein Bild gewählt",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("Was soll die Ente erkennen?") },
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent400,
                        unfocusedBorderColor = palette.borderStrong,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedLabelColor = palette.accent300,
                        unfocusedLabelColor = palette.textMuted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vision_prompt_input")
                )

                EntenPrimaryButton(
                    onClick = { onAnalyze(promptText) },
                    enabled = state.visionBitmap != null && !state.isAnalyzingVision,
                    testTag = "vision_analyze_button"
                ) {
                    if (state.isAnalyzingVision) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.onAccent
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Analysiere…")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Mit KI analysieren")
                    }
                }
            }
        }

        // Ergebnis / Fehler
        state.visionError?.let { err ->
            Text(
                text = "Fehler: $err",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surface)
                    .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(14.dp)
            )
        }

        state.visionResult?.let { result ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceElevated)
                    .border(1.dp, palette.accent400.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Analyse-Ergebnis",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent300
                )
                Text(
                    text = result,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary
                )
            }
        }
    }
}

private fun scaleBitmapForVision(src: Bitmap, maxDim: Int): Bitmap {
    val w = src.width
    val h = src.height
    if (w <= maxDim && h <= maxDim) return src
    val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
    val nw = (w * ratio).toInt().coerceAtLeast(1)
    val nh = (h * ratio).toInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(src, nw, nh, true)
    if (scaled !== src) src.recycle()
    return scaled
}
