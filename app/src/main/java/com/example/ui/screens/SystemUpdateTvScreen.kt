package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppUpdater
import com.example.ui.components.EntenPrimaryButton
import com.example.ui.components.EntenSecondaryButton
import com.example.ui.theme.LocalEntenPalette
import com.example.vm.EntenUiState

@Composable
fun SystemUpdateTvScreen(
    state: EntenUiState,
    onCheckUpdates: () -> Unit,
    onDownloadApk: () -> Unit,
    onInstallApk: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalEntenPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surface)
                .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("In-App-Update", style = MaterialTheme.typography.headlineMedium, color = palette.textPrimary)
            Text(
                text = "Quelle: https://api.github.com/repos/${AppUpdater.GITHUB_REPO}/releases/latest",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.accent400
            )
            Text(
                text = "Installierte Version: ${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE}) • Kennung: ${BuildConfig.APPLICATION_ID}",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EntenPrimaryButton(
                    onClick = onCheckUpdates,
                    enabled = !state.isCheckingUpdate && !state.isDownloadingApk,
                    testTag = "update_check_button"
                ) {
                    if (state.isCheckingUpdate) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = palette.onAccent)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Nach Update suchen")
                }

                if (state.updateInfo?.apkUrl != null) {
                    EntenSecondaryButton(
                        onClick = onDownloadApk,
                        enabled = !state.isDownloadingApk,
                        testTag = "update_download_button"
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("APK herunterladen")
                    }
                }

                if (state.downloadedApkFile != null) {
                    EntenPrimaryButton(
                        onClick = onInstallApk,
                        testTag = "update_install_button"
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Jetzt installieren")
                    }
                }
            }

            if (state.isDownloadingApk) {
                LinearProgressIndicator(
                    progress = { state.downloadProgress },
                    color = palette.accent400,
                    trackColor = palette.border,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
                Text(
                    text = "Download: ${(state.downloadProgress * 100).toInt()} %",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary
                )
            }

            state.updateInfo?.let { info ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.borderStrong, RoundedCornerShape(10.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(info.releaseName, style = MaterialTheme.typography.titleLarge, color = palette.accent300)
                    Text("Tag: ${info.tagName} • Veröffentlicht: ${info.publishedAt}", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    if (info.apkFileName != null) {
                        val mb = info.apkSizeBytes / (1024f * 1024f)
                        Text("APK: ${info.apkFileName} (${"%.1f".format(mb)} MB)", style = MaterialTheme.typography.bodyMedium, color = palette.textPrimary)
                    }
                    Text(info.notes, style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                }
            }

            state.updateError?.let { err ->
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
    }
}
