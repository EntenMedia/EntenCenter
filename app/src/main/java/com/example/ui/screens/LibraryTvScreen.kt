package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.EntenMediaItem
import com.example.data.MediaCategory
import com.example.ui.components.EntenPrimaryButton
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.LocalEntenPalette
import com.example.vm.EntenUiState

@Composable
fun LibraryTvScreen(
    state: EntenUiState,
    onSelectCategory: (MediaCategory) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenDetail: (EntenMediaItem) -> Unit,
    onDismissDetail: () -> Unit,
    onPlay: (EntenMediaItem) -> Unit,
    onOpenSlideshow: (EntenMediaItem) -> Unit = {},
    onDownloadItem: (EntenMediaItem) -> Unit = {},
    onToggleWatchlist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    val filtered = remember(state.mediaItems, state.selectedCategory, state.searchQuery) {
        state.mediaItems.filter { item ->
            val catOk = when (state.selectedCategory) {
                MediaCategory.ALL -> true
                MediaCategory.WATCHLIST -> item.isInWatchlist
                MediaCategory.CONTINUE -> item.progressFraction > 0f
                else -> item.category == state.selectedCategory
            }
            val q = state.searchQuery.trim().lowercase()
            val qOk = q.isEmpty() || item.title.lowercase().contains(q) || item.genre.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("In der EntenTheke suchen (Titel, Genre)...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent400,
                unfocusedBorderColor = palette.borderStrong,
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("library_search_input")
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(MediaCategory.entries, key = { it.id }, contentType = { "category_chip" }) { cat ->
                val active = state.selectedCategory == cat
                TvFocusCard(
                    onClick = { onSelectCategory(cat) },
                    testTag = "library_cat_${cat.id}",
                    shape = RoundedCornerShape(10.dp),
                    containerColor = if (active) palette.accent400 else palette.surfaceElevated,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) palette.onAccent else palette.textPrimary
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Keine passenden Titel gefunden.",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textMuted
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 170.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filtered, key = { it.id }, contentType = { "library_card" }) { item ->
                    TvFocusCard(
                        onClick = { onOpenDetail(item) },
                        testTag = "library_item_${item.id}",
                        contentPadding = PaddingValues(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box {
                                MediaArtwork(
                                    imageUrl = item.imageUrl,
                                    fallbackRes = item.posterRes,
                                    contentDescription = item.title,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Text(
                                    text = item.codecBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.bg.copy(alpha = 0.85f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.year} • ${item.genre}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    val detail = state.selectedMediaForDetail
    if (detail != null) {
        AlertDialog(
            onDismissRequest = onDismissDetail,
            containerColor = palette.surface,
            title = {
                Text(detail.title, style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MediaArtwork(
                            imageUrl = detail.imageUrl,
                            fallbackRes = detail.posterRes,
                            contentDescription = detail.title,
                            modifier = Modifier
                                .width(100.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${detail.year} • ${detail.genre} • ${detail.resolutionBadge} (${detail.codecBadge})",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent400
                            )
                            Text(
                                text = detail.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (detail.category == MediaCategory.IMAGE) {
                    EntenPrimaryButton(
                        onClick = { onOpenSlideshow(detail) },
                        testTag = "detail_slideshow_button"
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Diashow starten")
                    }
                } else {
                    EntenPrimaryButton(
                        onClick = { onPlay(detail) },
                        testTag = "detail_play_button"
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Abspielen")
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (detail.category != MediaCategory.IMAGE && !detail.streamUrl.isNullOrBlank()) {
                        EntenSecondaryButton(
                            onClick = { onDownloadItem(detail) },
                            testTag = "detail_download_button"
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Download")
                        }
                    }
                    EntenSecondaryButton(
                        onClick = { onToggleWatchlist(detail.id) },
                        testTag = "detail_watchlist_button"
                    ) {
                        Icon(
                            if (detail.isInWatchlist) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (detail.isInWatchlist) "Gemerkt" else "Merken")
                    }
                    EntenSecondaryButton(onClick = onDismissDetail, testTag = "detail_close_button") {
                        Text("Schließen")
                    }
                }
            }
        )
    }
}
