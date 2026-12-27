package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NasStatus
import com.example.ui.theme.LocalEntenPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exakt angelehnt an die EntenCenter2-Header-Leiste:
 * Links Menü + Seitentitel/Untertitel, rechts grüne NAS-Latenz-Pill,
 * Benachrichtigungen-Pill und Live-Uhr (pausiert automatisch im Player).
 */
@Composable
fun EntenTopHeader(
    title: String,
    subtitle: String,
    nasStatus: NasStatus,
    unreadNotifications: Int,
    pauseClock: Boolean,
    showCompact: Boolean,
    onToggleMenu: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenNasSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    val clockFormatter = remember { SimpleDateFormat("HH:mm", Locale.GERMANY) }
    val reusableDate = remember { Date() }
    var clockText by remember {
        reusableDate.time = System.currentTimeMillis()
        mutableStateOf(clockFormatter.format(reusableDate))
    }
    LaunchedEffect(pauseClock, showCompact) {
        if (!pauseClock && !showCompact) {
            while (true) {
                reusableDate.time = System.currentTimeMillis()
                clockText = clockFormatter.format(reusableDate)
                delay(60_000L)
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.sidebar)
            .border(BorderStroke(1.dp, palette.border))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            IconButton(
                onClick = onToggleMenu,
                modifier = Modifier
                    .testTag("header_menu_button")
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceElevated)
                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = stringResource(R.string.cd_menu),
                    tint = palette.textPrimary
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvFocusCard(
                onClick = onOpenNasSettings,
                testTag = "header_nas_pill",
                shape = RoundedCornerShape(10.dp),
                containerColor = if (nasStatus.isConnected) {
                    palette.statusOnline.copy(alpha = 0.14f)
                } else {
                    palette.surfaceElevated
                },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (nasStatus.isConnected) palette.statusOnline else palette.accent400)
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = "NAS Status",
                        tint = if (nasStatus.isConnected) palette.statusOnline else palette.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (nasStatus.latencyMs != null) "${nasStatus.latencyMs} ms" else "NAS offline",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (nasStatus.isConnected) palette.statusOnline else palette.textSecondary
                    )
                }
            }

            if (!showCompact) {
                TvFocusCard(
                    onClick = onOpenNotifications,
                    testTag = "header_notifications_pill",
                    shape = RoundedCornerShape(10.dp),
                    containerColor = palette.surfaceElevated,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Benachrichtigungen",
                            tint = palette.accent400,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "($unreadNotifications)",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent300
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = "Uhrzeit",
                        tint = palette.accent400,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$clockText Uhr",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}
