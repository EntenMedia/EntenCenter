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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EntenMediaItem
import com.example.data.EntenRoute
import com.example.data.MediaCategory
import com.example.ui.components.EntenPrimaryButton
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.TvFocusCard
import com.example.ui.theme.Design3CategoryColorsDefault
import com.example.ui.theme.Design5TileId
import com.example.ui.theme.Design5TilePresets
import com.example.ui.theme.HomeDesignId
import com.example.ui.theme.LocalEntenPalette
import com.example.vm.EntenUiState

@Composable
fun HomeTvScreen(
    state: EntenUiState,
    onPlay: (EntenMediaItem) -> Unit,
    onOpenDetail: (EntenMediaItem) -> Unit,
    onToggleWatchlist: (String) -> Unit,
    onAskDuck: (String, String) -> Unit,
    onNavigate: (EntenRoute) -> Unit,
    onSelectCategoryAndOpenLibrary: (MediaCategory) -> Unit,
    onSyncNas: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    if (state.preferences.homeDesign == HomeDesignId.DESIGN_5) {
        Design5HomeTileGrid(
            onNavigate = onNavigate,
            onSelectCategoryAndOpenLibrary = onSelectCategoryAndOpenLibrary,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "home_status_bar", contentType = "status_bar") {
            HomeStatusActionBar(
                isDemoMode = state.nasStatus.isDemoMode,
                onSyncNas = onSyncNas
            )
        }

        // 1. "Frag die Ente" Card — eigener Rekompositions-Scope
        item(key = "duck_prompt_card", contentType = "duck_prompt") {
            DuckPromptCard(onAskDuck = onAskDuck)
        }

        // 2. Hero-Karussell — eigener Rekompositions-Scope
        if (state.mediaItems.isNotEmpty()) {
            item(key = "hero_carousel", contentType = "hero") {
                HeroCarouselSection(
                    mediaItems = state.mediaItems,
                    onPlay = onPlay,
                    onOpenDetail = onOpenDetail,
                    onToggleWatchlist = onToggleWatchlist,
                    onOpenAssistant = { onNavigate(EntenRoute.ASSISTANT) }
                )
            }
        }

        // 3. Hauptzeile "Weiterschauen & Highlights" oder ehrlicher Leerzustand (keine Demodaten)
        if (state.mediaItems.isEmpty()) {
            item(key = "home_empty_nas_card", contentType = "empty_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.surface, RoundedCornerShape(16.dp))
                        .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (state.nasStatus.isConnected) {
                            "NAS verbunden — noch keine Katalog-Einträge geladen"
                        } else {
                            "Noch nicht am Heim-NAS angemeldet"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (state.nasStatus.isConnected) {
                            "Tippe auf „NAS jetzt scannen“, um deinen Katalog zu laden, oder melde dich unter „Anmeldung“ mit Passwort an."
                        } else {
                            "Es werden bewusst keine Beispiel- oder Demodaten angezeigt. Melde dich unter „Anmeldung“ mit Benutzername, Passwort und NAS-Adresse an."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    EntenPrimaryButton(
                        onClick = { onNavigate(EntenRoute.LOGIN) },
                        testTag = "home_open_login_button"
                    ) {
                        Text("Zur NAS-Anmeldung")
                    }
                }
            }
        } else {
            item(key = "continue_watching_row", contentType = "media_row") {
                ContinueWatchingRow(
                    mediaItems = state.mediaItems,
                    homeDesign = state.preferences.homeDesign,
                    onOpenDetail = onOpenDetail
                )
            }
        }

        // 4. "Enten-Radar" Card — eigener Rekompositions-Scope
        item(key = "enten_radar_card", contentType = "radar") {
            EntenRadarCard(onNavigate = onNavigate)
        }
    }
}

@Composable
private fun HomeStatusActionBar(
    isDemoMode: Boolean,
    onSyncNas: () -> Unit
) {
    val palette = LocalEntenPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isDemoMode) {
            Box(
                modifier = Modifier
                    .background(palette.accent400.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                    .border(1.dp, palette.accent400.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Keine Demodaten aktiv • Bitte unter „Anmeldung“ mit dem NAS verbinden",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent300
                )
            }
        } else {
            Spacer(Modifier.width(1.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EntenSecondaryButton(
                onClick = onSyncNas,
                testTag = "home_refresh_nas_button"
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Aktualisieren", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Infos & Cover laden")
            }
            EntenPrimaryButton(
                onClick = onSyncNas,
                testTag = "home_scan_nas_button"
            ) {
                Text("NAS jetzt scannen")
            }
        }
    }
}

@Composable
private fun DuckPromptCard(
    onAskDuck: (String, String) -> Unit
) {
    val palette = LocalEntenPalette.current
    var duckMode by remember { mutableStateOf("auto") }
    var duckPrompt by remember { mutableStateOf("") }
    val duckModes = remember {
        listOf(
            "auto" to "Suche & Smart-KI",
            "watchlist" to "Watchlist erstellen",
            "playlist" to "Playlist erstellen"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(16.dp))
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ec_assistant_duck_avatar),
                contentDescription = stringResource(R.string.cd_assistant_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, palette.accent400.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Suche, Watchlisten & Playlists per Sprache oder Text",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent400
                )
                Text(
                    text = "Frag die Ente",
                    style = MaterialTheme.typography.headlineMedium,
                    color = palette.textPrimary
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            duckModes.forEach { (id, label) ->
                val active = duckMode == id
                TvFocusCard(
                    onClick = { duckMode = id },
                    testTag = "duck_mode_$id",
                    shape = RoundedCornerShape(10.dp),
                    containerColor = if (active) palette.accent400 else palette.surfaceElevated,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) palette.onAccent else palette.textPrimary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = duckPrompt,
                onValueChange = { duckPrompt = it },
                placeholder = { Text("z. B. Action mit etwas Krimi für heute Abend...") },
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
                    .weight(1f)
                    .testTag("duck_prompt_input")
            )
            EntenPrimaryButton(
                onClick = {
                    onAskDuck(duckPrompt.ifBlank { "Was kannst du mir heute Abend empfehlen?" }, duckMode)
                    duckPrompt = ""
                },
                testTag = "duck_ask_button"
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ente fragen")
            }
        }
    }
}

@Composable
private fun HeroCarouselSection(
    mediaItems: List<EntenMediaItem>,
    onPlay: (EntenMediaItem) -> Unit,
    onOpenDetail: (EntenMediaItem) -> Unit,
    onToggleWatchlist: (String) -> Unit,
    onOpenAssistant: () -> Unit
) {
    val palette = LocalEntenPalette.current
    var heroIndex by remember { mutableIntStateOf(0) }
    val heroItems = remember(mediaItems) { mediaItems.take(6) }
    val safeIndex = if (heroItems.isNotEmpty()) heroIndex % heroItems.size else 0
    val activeHero = heroItems.getOrNull(safeIndex) ?: return
    val heroScrim = remember(palette.bg) {
        Brush.horizontalGradient(
            listOf(
                palette.bg.copy(alpha = 0.94f),
                palette.bg.copy(alpha = 0.72f),
                palette.bg.copy(alpha = 0.35f)
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(16.dp))
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ec_assistant_duck_avatar),
                    contentDescription = stringResource(R.string.cd_assistant_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Analyse deines Nutzungsverhaltens & Sehverlaufs",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent400
                    )
                    Text(
                        text = "Dein Enten Assistent empfiehlt",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary
                    )
                }
            }
            EntenSecondaryButton(
                onClick = onOpenAssistant,
                testTag = "hero_open_assistant_button"
            ) {
                Text("Assistent")
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, palette.borderStrong, RoundedCornerShape(14.dp))
        ) {
            MediaArtwork(
                imageUrl = activeHero.imageUrl,
                fallbackRes = activeHero.backdropRes,
                contentDescription = activeHero.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(heroScrim)
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaArtwork(
                    imageUrl = activeHero.imageUrl,
                    fallbackRes = activeHero.posterRes,
                    contentDescription = activeHero.title,
                    modifier = Modifier
                        .width(116.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, palette.borderStrong, RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(18.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Empfehlung ${safeIndex + 1} von ${heroItems.size} • ${activeHero.subtitle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent400
                    )
                    Text(
                        text = activeHero.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = activeHero.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EntenPrimaryButton(
                            onClick = { onPlay(activeHero) },
                            testTag = "hero_play_button"
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Abspielen")
                        }
                        EntenSecondaryButton(
                            onClick = { onOpenDetail(activeHero) },
                            testTag = "hero_detail_button"
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Details")
                        }
                        EntenSecondaryButton(
                            onClick = { onToggleWatchlist(activeHero.id) },
                            testTag = "hero_watchlist_button"
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (activeHero.isInWatchlist) "Auf Merkliste" else "Merken")
                        }
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = {
                            heroIndex = if (safeIndex > 0) safeIndex - 1 else heroItems.lastIndex
                        },
                        modifier = Modifier.testTag("hero_prev_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Vorherige Empfehlung",
                            tint = palette.textPrimary
                        )
                    }
                    IconButton(
                        onClick = {
                            heroIndex = (safeIndex + 1) % heroItems.size
                        },
                        modifier = Modifier.testTag("hero_next_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Nächste Empfehlung",
                            tint = palette.textPrimary
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                heroItems.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (i == safeIndex) 26.dp else 10.dp)
                            .background(
                                color = if (i == safeIndex) palette.accent400 else palette.borderStrong,
                                shape = CircleShape
                            )
                    )
                }
            }
            Text(
                text = "${safeIndex + 1} / ${heroItems.size}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
        }
    }
}

@Composable
private fun ContinueWatchingRow(
    mediaItems: List<EntenMediaItem>,
    homeDesign: HomeDesignId,
    onOpenDetail: (EntenMediaItem) -> Unit
) {
    val palette = LocalEntenPalette.current
    val sectionAccent = if (homeDesign == HomeDesignId.DESIGN_3) {
        Design3CategoryColorsDefault["continue"] ?: palette.accent400
    } else {
        palette.accent400
    }
    val cardWidth = if (homeDesign == HomeDesignId.DESIGN_2) 156.dp else 184.dp
    val orderedContinue = remember(mediaItems) {
        mediaItems.sortedByDescending { item ->
            when {
                item.progressFraction in 0.01f..0.94f -> 2f + item.progressFraction
                item.progressFraction >= 0.95f -> 0.5f
                else -> 1f
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "Weiterschauen & Highlights",
            style = MaterialTheme.typography.titleLarge,
            color = sectionAccent
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(
                items = orderedContinue,
                key = { it.id },
                contentType = { "continue_media_card" }
            ) { item ->
                TvFocusCard(
                    onClick = { onOpenDetail(item) },
                    testTag = "home_media_card_${item.id}",
                    contentPadding = PaddingValues(8.dp),
                    modifier = Modifier.width(cardWidth)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box {
                            MediaArtwork(
                                imageUrl = item.imageUrl,
                                fallbackRes = item.posterRes,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 10f)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = item.resolutionBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onAccent,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .background(palette.accent400, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (item.progressFraction > 0f) {
                            LinearProgressIndicator(
                                progress = { item.progressFraction },
                                color = sectionAccent,
                                trackColor = palette.border,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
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
                            text = "${item.genre} • ${item.codecBadge}",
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

@Composable
private fun EntenRadarCard(
    onNavigate: (EntenRoute) -> Unit
) {
    val palette = LocalEntenPalette.current
    var radarTab by remember { mutableIntStateOf(0) }
    val radarTabs = remember { listOf("1. Serienstarts", "2. Neue Folgen", "3. Filmstarts") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.surface, RoundedCornerShape(16.dp))
            .border(1.dp, palette.border, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Serienkalender & Filmstarts im Überblick",
            style = MaterialTheme.typography.labelSmall,
            color = palette.accent400
        )
        Text(
            text = "Enten-Radar",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            radarTabs.forEachIndexed { idx, label ->
                val active = radarTab == idx
                TvFocusCard(
                    onClick = { radarTab = idx },
                    testTag = "radar_tab_$idx",
                    shape = RoundedCornerShape(10.dp),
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
            EntenSecondaryButton(
                onClick = {
                    onNavigate(if (radarTab == 2) EntenRoute.FILMSTARTS else EntenRoute.CALENDAR)
                },
                testTag = "radar_open_full_button"
            ) {
                Text("Alle öffnen")
            }
        }
    }
}

@Composable
private fun Design5HomeTileGrid(
    onNavigate: (EntenRoute) -> Unit,
    onSelectCategoryAndOpenLibrary: (MediaCategory) -> Unit,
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
        Text(
            text = "Design 5 • Kachel-Startseite (12 Kacheln)",
            style = MaterialTheme.typography.headlineMedium,
            color = palette.textPrimary
        )
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 180.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(
                items = Design5TileId.entries,
                key = { it.id },
                contentType = { "d5_tile" }
            ) { tile ->
                val color = Design5TilePresets[tile.ordinal % Design5TilePresets.size].color
                TvFocusCard(
                    onClick = {
                        when (tile) {
                            Design5TileId.CONTINUE -> onSelectCategoryAndOpenLibrary(MediaCategory.CONTINUE)
                            Design5TileId.MOVIE -> onSelectCategoryAndOpenLibrary(MediaCategory.MOVIE)
                            Design5TileId.SERIES -> onSelectCategoryAndOpenLibrary(MediaCategory.SERIES)
                            Design5TileId.MUSIC -> onSelectCategoryAndOpenLibrary(MediaCategory.MUSIC)
                            Design5TileId.IMAGE -> onSelectCategoryAndOpenLibrary(MediaCategory.IMAGE)
                            Design5TileId.WATCHLIST -> onSelectCategoryAndOpenLibrary(MediaCategory.WATCHLIST)
                            Design5TileId.NEW_EPISODES,
                            Design5TileId.RECENTLY_ADDED -> onSelectCategoryAndOpenLibrary(MediaCategory.ALL)
                            Design5TileId.CALENDAR -> onNavigate(EntenRoute.CALENDAR)
                            Design5TileId.DOWNLOADS -> onNavigate(EntenRoute.DOWNLOADS)
                            Design5TileId.ASSISTANT -> onNavigate(EntenRoute.ASSISTANT)
                            Design5TileId.SETTINGS -> onNavigate(EntenRoute.PROFILE)
                        }
                    },
                    testTag = "d5_tile_${tile.id}",
                    containerColor = color.copy(alpha = 0.85f),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.height(118.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = tile.label,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = tile.shortInfo,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }
    }
}
