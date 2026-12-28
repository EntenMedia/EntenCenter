package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Scanner
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminSection
import com.example.data.EntenRoute
import com.example.ui.theme.LocalEntenPalette

/**
 * 1:1 Nachbau der Sidebar aus EntenCenter2/src/App.tsx (<aside data-app-sidebar="desktop">):
 * - Header mit Gummi-Ente + "EntenCenter" + Einklappen-Schalter
 * - Exakte navItems-Reihenfolge mit aufklappbaren Gruppen (Kalender, Admin, Über das EntenCenter)
 * - Badges für Enten Download & Benachrichtigungen
 * - Footer mit rundem Benutzer-Avatar (@user · Profil) + Abmelden-Knopf
 */
@Composable
fun EntenSidebar(
    currentRoute: EntenRoute,
    activeAdminSection: AdminSection = AdminSection.OVERVIEW,
    activeUser: String,
    downloadsBadge: Int,
    unreadNotifications: Int,
    onSelectRoute: (EntenRoute) -> Unit,
    onSelectAdminSection: (AdminSection) -> Unit = { onSelectRoute(EntenRoute.ADMIN) },
    onCollapse: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current
    var calendarExpanded by remember { mutableStateOf(true) }
    var adminExpanded by remember { mutableStateOf(false) }
    var aboutExpanded by remember { mutableStateOf(false) }

    val adminChildren = remember {
        listOf(
            Triple(AdminSection.OVERVIEW, "Alle Bereiche", Icons.Outlined.Layers),
            Triple(AdminSection.BROADCAST, "Benachrichtigungen", Icons.Outlined.Notifications),
            Triple(AdminSection.ERROR_REPORTS, "Fehlermeldungen", Icons.Outlined.WarningAmber),
            Triple(AdminSection.ASSISTANT_AVATAR, "Enten-Assistent", Icons.Outlined.AutoAwesome),
            Triple(AdminSection.LIBRARY, "NAS-Inhalte & Upload", Icons.Outlined.SdStorage),
            Triple(AdminSection.PROFILES, "Profile & FSK", Icons.Outlined.People),
            Triple(AdminSection.GOOGLE_TV, "Google TV & Geräte", Icons.Outlined.Tv),
            Triple(AdminSection.NETWORK, "Netzwerk-Konfig", Icons.Outlined.NetworkCheck),
            Triple(AdminSection.PATHS, "Pfad-Einstellungen", Icons.Outlined.FolderOpen),
            Triple(AdminSection.TMDB, "TMDB API", Icons.Outlined.Movie),
            Triple(AdminSection.AUTH_METHODS, "Anmeldewege", Icons.Outlined.Key),
            Triple(AdminSection.USER_STORAGE, "Nutzerdaten & Cloud", Icons.Outlined.Storage)
        )
    }

    Column(
        modifier = modifier
            .width(264.dp)
            .fillMaxHeight()
            .background(palette.sidebar)
            .border(1.dp, palette.border)
    ) {
        // Header (EntenCenter2: w-9/w-10 rounded-lg duck mascot + "EntenCenter" + collapse btn)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onSelectRoute(EntenRoute.HOME) }
                    .padding(vertical = 2.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.ec_marcente_duck_mascot),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, palette.borderStrong, RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "EntenCenter",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onCollapse,
                modifier = Modifier.testTag("sidebar_collapse_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Menüleiste einklappen",
                    tint = palette.textMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HorizontalDivider(color = palette.border)

        // Exakte navItems-Liste aus src/App.tsx
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            SidebarLeafItem(
                label = "EntenTheke",
                icon = Icons.Outlined.Movie,
                selected = currentRoute == EntenRoute.HOME || currentRoute == EntenRoute.LIBRARY,
                badge = null,
                testTag = "sidebar_library",
                onClick = { onSelectRoute(EntenRoute.HOME) }
            )
            SidebarLeafItem(
                label = "Enten Download",
                icon = Icons.Outlined.Download,
                selected = currentRoute == EntenRoute.DOWNLOADS,
                badge = downloadsBadge.takeIf { it > 0 },
                testTag = "sidebar_downloads",
                onClick = { onSelectRoute(EntenRoute.DOWNLOADS) }
            )

            // Gruppe: Kalender
            SidebarGroupHeader(
                label = "Kalender",
                icon = Icons.Outlined.CalendarMonth,
                expanded = calendarExpanded,
                testTag = "sidebar_calendar_group",
                onClick = { calendarExpanded = !calendarExpanded }
            )
            if (calendarExpanded) {
                Column(
                    modifier = Modifier.padding(start = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SidebarLeafItem(
                        label = "Serienkalender",
                        icon = Icons.Outlined.Tv,
                        selected = currentRoute == EntenRoute.CALENDAR,
                        badge = null,
                        testTag = "sidebar_calendar",
                        onClick = { onSelectRoute(EntenRoute.CALENDAR) }
                    )
                    SidebarLeafItem(
                        label = "Filmstarts",
                        icon = Icons.Outlined.Movie,
                        selected = currentRoute == EntenRoute.FILMSTARTS,
                        badge = null,
                        testTag = "sidebar_filmstarts",
                        onClick = { onSelectRoute(EntenRoute.FILMSTARTS) }
                    )
                }
            }

            SidebarLeafItem(
                label = "Statistiken",
                icon = Icons.Outlined.BarChart,
                selected = currentRoute == EntenRoute.STATISTICS,
                badge = null,
                testTag = "sidebar_statistics",
                onClick = { onSelectRoute(EntenRoute.STATISTICS) }
            )
            SidebarLeafItem(
                label = "Benachrichtigungen",
                icon = Icons.Outlined.Notifications,
                selected = currentRoute == EntenRoute.NOTIFICATIONS,
                badge = unreadNotifications.takeIf { it > 0 },
                testTag = "sidebar_notifications",
                onClick = { onSelectRoute(EntenRoute.NOTIFICATIONS) }
            )
            SidebarLeafItem(
                label = "Enten-Assistent",
                icon = Icons.Outlined.ChatBubbleOutline,
                selected = currentRoute == EntenRoute.ASSISTANT,
                badge = null,
                testTag = "sidebar_chat",
                onClick = { onSelectRoute(EntenRoute.ASSISTANT) }
            )
            SidebarLeafItem(
                label = "Bild-Scanner",
                icon = Icons.Outlined.Scanner,
                selected = currentRoute == EntenRoute.VISION,
                badge = null,
                testTag = "sidebar_vision",
                onClick = { onSelectRoute(EntenRoute.VISION) }
            )
            SidebarLeafItem(
                label = "Profil",
                icon = Icons.Outlined.ManageAccounts,
                selected = currentRoute == EntenRoute.PROFILE,
                badge = null,
                testTag = "sidebar_profile",
                onClick = { onSelectRoute(EntenRoute.PROFILE) }
            )

            // Gruppe: Admin (alle 12 Unterpunkte aus src/App.tsx)
            SidebarGroupHeader(
                label = "Admin",
                icon = Icons.Outlined.AdminPanelSettings,
                expanded = adminExpanded,
                testTag = "sidebar_admin_group",
                onClick = { adminExpanded = !adminExpanded }
            )
            if (adminExpanded) {
                Column(
                    modifier = Modifier.padding(start = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    adminChildren.forEach { (section, label, icon) ->
                        SidebarLeafItem(
                            label = label,
                            icon = icon,
                            selected = currentRoute == EntenRoute.ADMIN && activeAdminSection == section,
                            badge = null,
                            testTag = "sidebar_admin_${section.id}",
                            onClick = { onSelectAdminSection(section) }
                        )
                    }
                }
            }

            // Gruppe: Über das EntenCenter
            SidebarGroupHeader(
                label = "Über das EntenCenter",
                icon = Icons.Outlined.Info,
                expanded = aboutExpanded,
                testTag = "sidebar_about_group",
                onClick = { aboutExpanded = !aboutExpanded }
            )
            if (aboutExpanded) {
                Column(
                    modifier = Modifier.padding(start = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    SidebarLeafItem(
                        label = "Update",
                        icon = Icons.Outlined.Download,
                        selected = currentRoute == EntenRoute.UPDATE,
                        badge = null,
                        testTag = "sidebar_about_update",
                        onClick = { onSelectRoute(EntenRoute.UPDATE) }
                    )
                }
            }
        }

        HorizontalDivider(color = palette.border)

        // Exakter Footer aus src/App.tsx: Benutzer-Avatar (@user · Profil) + Abmelden-Knopf
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvFocusCard(
                onClick = { onSelectRoute(EntenRoute.PROFILE) },
                testTag = "sidebar_footer_profile",
                shape = RoundedCornerShape(10.dp),
                containerColor = palette.sidebar,
                borderWidthUnfocused = 0.dp,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.accent500),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeUser.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.onAccent
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeUser,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "@${activeUser.lowercase()} · Profil",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = onLogoutClick,
                modifier = Modifier
                    .testTag("sidebar_logout_button")
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.bg)
                    .border(1.dp, palette.border, RoundedCornerShape(8.dp))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = "Abmelden",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SidebarLeafItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badge: Int?,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalEntenPalette.current
    TvFocusCard(
        onClick = onClick,
        testTag = testTag,
        shape = RoundedCornerShape(8.dp),
        containerColor = if (selected) palette.accent400.copy(alpha = 0.14f) else palette.sidebar,
        borderWidthUnfocused = if (selected) 1.dp else 0.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) palette.accent400 else palette.textMuted,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) palette.accent300 else palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (badge != null) {
                Text(
                    text = "$badge",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onAccent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.accent400)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun SidebarGroupHeader(
    label: String,
    icon: ImageVector,
    expanded: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalEntenPalette.current
    TvFocusCard(
        onClick = onClick,
        testTag = testTag,
        shape = RoundedCornerShape(8.dp),
        containerColor = palette.sidebar,
        borderWidthUnfocused = 0.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.textMuted,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandMore else Icons.Outlined.ChevronRight,
                contentDescription = if (expanded) "Einklappen" else "Ausklappen",
                tint = palette.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
