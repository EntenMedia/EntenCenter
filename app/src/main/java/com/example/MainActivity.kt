package com.example

import android.app.UiModeManager
import android.content.ComponentCallbacks2
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import de.entencenter.app.PhoneTabletWebActivity
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.EntenPrefsStore
import com.example.data.EntenRoute
import com.example.data.LegacyMigrationManager
import com.example.data.configureAppCheck
import com.example.ui.components.EntenSidebar
import com.example.ui.components.EntenTopHeader
import com.example.ui.screens.AdminTvFullScreen
import com.example.ui.screens.AssistantTvScreen
import com.example.ui.screens.CalendarTvScreen
import com.example.ui.screens.DownloadsTvScreen
import com.example.ui.screens.FilmStartsTvScreen
import com.example.ui.screens.HomeTvScreen
import com.example.ui.screens.LibraryTvScreen
import com.example.ui.screens.LoginNasTvScreen
import com.example.ui.screens.MediaPlayerTvScreen
import com.example.ui.screens.NotificationsTvScreen
import com.example.ui.screens.PhotoSlideshowTvScreen
import com.example.ui.screens.ProfileThemesTvScreen
import com.example.ui.screens.SmartHomeTvScreen
import com.example.ui.screens.StatisticsTvScreen
import com.example.ui.screens.SystemUpdateTvScreen
import com.example.ui.screens.VisionTvScreen
import com.example.ui.theme.EntenCenterTheme
import com.example.ui.theme.LocalEntenPalette
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.resolveEffectiveTheme
import com.example.vm.EntenAppViewModel
import com.example.vm.EntenUiState

class MainActivity : ComponentActivity() {

    private val viewModel: EntenAppViewModel by viewModels()
    private var isTvDeviceCached: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val isTvDevice = detectTvDevice()
        isTvDeviceCached = isTvDevice
        if (!isTvDevice) {
            // Smartphone & Tablet: 100% originaler EntenCenter2-WebView-Pfad (assets/www + Bridge)
            val phoneIntent = Intent(this, PhoneTabletWebActivity::class.java).apply {
                action = intent?.action
                data = intent?.data
                intent?.extras?.let { putExtras(it) }
            }
            startActivity(phoneIntent)
            finish()
            return
        }

        // TV-spezifischer, RAM-sparender Bild-Cache (RGB_565 halbiert Bitmap-RAM, 48 MB Disk-Cache)
        val appCtx = applicationContext
        Coil.setImageLoader {
            ImageLoader.Builder(appCtx)
                .memoryCache {
                    MemoryCache.Builder(appCtx)
                        .maxSizePercent(0.15)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(appCtx.cacheDir.resolve("enten_tv_img_cache"))
                        .maxSizeBytes(48L * 1024L * 1024L)
                        .build()
                }
                .allowRgb565(true)
                .crossfade(false)
                .respectCacheHeaders(false)
                .build()
        }

        // Android TV & Google TV: reiner nativer Compose-Pfad
        // Datenübernahme aus EntenCenter2: SharedPrefs + Tresor sofort nativ, WebView einmalig unsichtbar & danach zerstört
        val migrationPrefs = EntenPrefsStore(appCtx)
        val migrationManager = LegacyMigrationManager(appCtx, migrationPrefs)
        val nativeReport = migrationManager.migrateNativeSources()
        if (!migrationPrefs.isWebViewMigrationDone()) {
            migrationManager.runOneTimeWebViewMigration { webReport ->
                viewModel.reloadAfterMigration(webReport)
            }
        } else if (nativeReport.migratedItems.any { it.contains("Fallback-NAS-URL") }) {
            viewModel.reloadAfterMigration(nativeReport)
        }

        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val effectiveTheme = remember(state.preferences.themePreset, state.preferences.autoTheme) {
                resolveEffectiveTheme(
                    selectedPreset = state.preferences.themePreset,
                    autoConfig = state.preferences.autoTheme
                )
            }
            val d5Accent = remember(state.preferences.design5AccentHex) {
                parseHexColor(state.preferences.design5AccentHex, Color(0xFF93C5FD))
            }
            val d5Base = remember(state.preferences.design5BaseHex) {
                parseHexColor(state.preferences.design5BaseHex, Color(0xFF0A0D18))
            }

            EntenCenterTheme(
                presetId = effectiveTheme,
                design4Colors = state.preferences.design4Colors,
                design5Accent = d5Accent,
                design5Base = d5Base
            ) {
                EntenCenterRootShell(
                    state = state,
                    viewModel = viewModel,
                    isTvDevice = isTvDevice
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (isTvDeviceCached) {
            viewModel.refreshWatchStateOnResume()
        }
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // Bild-Cache bei Speicherknappheit oder Hintergrund sofort freigeben (TV-RAM-Anforderung)
        if (isTvDeviceCached && (
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                    level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
                )
        ) {
            Coil.imageLoader(this).memoryCache?.clear()
        }
    }

    private fun detectTvDevice(): Boolean {
        val uiModeManager = getSystemService(UiModeManager::class.java)
        val isTvMode = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
        val hasLeanback = packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
        return isTvMode || hasLeanback
    }
}

@Composable
private fun EntenCenterRootShell(
    state: EntenUiState,
    viewModel: EntenAppViewModel,
    isTvDevice: Boolean
) {
    val palette = LocalEntenPalette.current

    BackHandler(enabled = state.isSlideshowOpen || state.isPlayerOpen || state.selectedMediaForDetail != null || state.currentRoute != EntenRoute.HOME) {
        viewModel.navigateBack()
    }

    if (state.isSlideshowOpen && state.slideshowPhotos.isNotEmpty()) {
        PhotoSlideshowTvScreen(
            photos = state.slideshowPhotos,
            initialIndex = state.slideshowInitialIndex,
            onClose = { viewModel.closePhotoSlideshow() }
        )
        return
    }

    if (state.isPlayerOpen && state.activePlaybackItem != null) {
        val active = state.activePlaybackItem
        MediaPlayerTvScreen(
            mediaItem = active,
            queueItems = state.mediaItems,
            bookmarks = state.bookmarksByMediaId[active.id].orEmpty(),
            settings = state.preferences.playerSettings,
            onClose = { viewModel.closePlayer() },
            onPlayItem = { viewModel.openPlayer(it) },
            onCycleSpeed = {
                val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                val next = speeds[(speeds.indexOf(state.preferences.playerSettings.playbackSpeed) + 1) % speeds.size]
                viewModel.updatePlayerSettings { it.copy(playbackSpeed = next) }
            },
            onCycleAspect = {
                val modes = listOf("fit", "fill", "zoom")
                val next = modes[(modes.indexOf(state.preferences.playerSettings.aspectMode) + 1) % modes.size]
                viewModel.updatePlayerSettings { it.copy(aspectMode = next) }
            },
            onUpdateEqPreset = { preset ->
                viewModel.updatePlayerSettings { it.copy(equalizerPreset = preset) }
            },
            onAddBookmark = { posMs, label -> viewModel.addBookmark(active.id, posMs, label) },
            onRemoveBookmark = { bmId -> viewModel.removeBookmark(active.id, bmId) },
            onSendHandover = { posSec -> viewModel.sendHandover(active, posSec) },
            onCreateWatchTogether = { viewModel.createWatchTogetherRoom(active) },
            onReportProgress = { posMs, durMs, done -> viewModel.reportPlaybackProgress(active, posMs, durMs, done) }
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isCompact = maxWidth < 720.dp
        val showSidebar = state.isSidebarOpen && (!isCompact || isTvDevice)

        Column(modifier = Modifier.fillMaxSize()) {
            EntenTopHeader(
                title = state.currentRoute.label,
                subtitle = state.currentRoute.subtitle,
                nasStatus = state.nasStatus,
                unreadNotifications = state.notifications.count { !it.isRead },
                pauseClock = state.isPlayerOpen,
                showCompact = isCompact,
                onToggleMenu = { viewModel.toggleSidebar() },
                onOpenNotifications = { viewModel.navigateTo(EntenRoute.NOTIFICATIONS) },
                onOpenNasSettings = { viewModel.navigateTo(EntenRoute.LOGIN) }
            )

            state.statusBanner?.let { banner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accent400.copy(alpha = 0.14f))
                        .border(1.dp, palette.accent400.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(banner, style = MaterialTheme.typography.bodyMedium, color = palette.accent300)
                }
            }

            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (showSidebar || (isCompact && state.isSidebarOpen)) {
                    EntenSidebar(
                        currentRoute = state.currentRoute,
                        activeAdminSection = state.activeAdminSection,
                        activeUser = state.nasStatus.activeUser,
                        downloadsBadge = state.downloads.size,
                        unreadNotifications = state.notifications.count { !it.isRead },
                        onSelectRoute = { route ->
                            viewModel.navigateTo(route)
                            if (isCompact) viewModel.toggleSidebar()
                        },
                        onSelectAdminSection = { sec ->
                            viewModel.selectAdminSection(sec)
                            if (isCompact) viewModel.toggleSidebar()
                        },
                        onCollapse = { viewModel.toggleSidebar() },
                        onLogoutClick = { viewModel.navigateTo(EntenRoute.LOGIN) }
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (state.currentRoute) {
                        EntenRoute.HOME -> HomeTvScreen(
                            state = state,
                            onPlay = { viewModel.openPlayer(it) },
                            onOpenDetail = { viewModel.openDetail(it) },
                            onToggleWatchlist = { viewModel.toggleWatchlist(it) },
                            onAskDuck = { prompt, mode ->
                                viewModel.setAiMode(mode)
                                viewModel.navigateTo(EntenRoute.ASSISTANT)
                                viewModel.sendChatMessage(prompt)
                            },
                            onNavigate = { viewModel.navigateTo(it) },
                            onSelectCategoryAndOpenLibrary = { cat ->
                                viewModel.selectCategory(cat)
                                viewModel.navigateTo(EntenRoute.LIBRARY)
                            },
                            onSyncNas = { viewModel.connectAndSyncNas(state.nasStatus.serverUrl) }
                        )
                        EntenRoute.LIBRARY -> LibraryTvScreen(
                            state = state,
                            onSelectCategory = { viewModel.selectCategory(it) },
                            onSearchChange = { viewModel.updateSearchQuery(it) },
                            onOpenDetail = { viewModel.openDetail(it) },
                            onDismissDetail = { viewModel.dismissDetail() },
                            onPlay = { viewModel.openPlayer(it) },
                            onOpenSlideshow = { viewModel.openPhotoSlideshow(it) },
                            onDownloadItem = { viewModel.startDownload(it) },
                            onToggleWatchlist = { viewModel.toggleWatchlist(it) }
                        )
                        EntenRoute.DOWNLOADS -> DownloadsTvScreen(
                            state = state,
                            onCancelDownload = { viewModel.cancelDownload(it) },
                            onDeleteDownload = { viewModel.deleteDownload(it) },
                            onPlayOffline = { viewModel.playOfflineDownload(it) }
                        )
                        EntenRoute.CALENDAR -> CalendarTvScreen(
                            state = state,
                            onRefresh = { viewModel.refreshCalendar() },
                            onInternetRefresh = { viewModel.refreshCalendarInternet() },
                            onSearchSeries = { viewModel.searchCalendarSeries(it) },
                            onAddManualSeries = { title, season, ep, date, prov, genre, syn, pin ->
                                viewModel.addManualCalendarSeries(title, season, ep, date, prov, genre, syn, pin)
                            },
                            onDeleteManualSeries = { viewModel.deleteManualCalendarSeries(it) },
                            onToggleFavorite = { id, fav -> viewModel.toggleCalendarFavorite(id, fav) }
                        )
                        EntenRoute.FILMSTARTS -> FilmStartsTvScreen(
                            state = state,
                            onRefresh = { viewModel.refreshFilmStarts() },
                            onToggleFavorite = { id, fav -> viewModel.toggleFilmStartFavorite(id, fav) }
                        )
                        EntenRoute.STATISTICS -> StatisticsTvScreen(
                            state = state,
                            onRefresh = { viewModel.refreshStatistics() }
                        )
                        EntenRoute.NOTIFICATIONS -> NotificationsTvScreen(
                            state = state,
                            onMarkAllRead = { viewModel.clearNotificationsRead() },
                            onRefresh = { viewModel.refreshNotifications() }
                        )
                        EntenRoute.ASSISTANT -> AssistantTvScreen(
                            state = state,
                            isFirebaseReady = viewModel.isFirebaseAiReady,
                            onSendMessage = { viewModel.sendChatMessage(it) },
                            onSelectModel = { viewModel.setAiModel(it) },
                            onSelectMode = { viewModel.setAiMode(it) },
                            onSpeakText = { viewModel.askTtsForText(it) },
                            onSelectImageSize = { viewModel.setImageGenSize(it) },
                            onGenerateImage = { viewModel.requestGeneratedImage(it) }
                        )
                        EntenRoute.VISION -> VisionTvScreen(
                            state = state,
                            isFirebaseReady = viewModel.isFirebaseAiReady,
                            onSelectBitmap = { viewModel.selectVisionBitmap(it) },
                            onAnalyze = { viewModel.analyzeVisionImage(it) }
                        )
                        EntenRoute.SMARTHOME -> SmartHomeTvScreen(
                            state = state,
                            onRefresh = { viewModel.refreshSmartHome() },
                            onCommand = { action, vol, muted, power ->
                                viewModel.sendSmartHomeAction(action, vol, muted, power)
                            },
                            onSaveConfig = { gh, ax, dev, room, inv ->
                                viewModel.saveSmartHomeConfig(gh, ax, dev, room, inv)
                            },
                            onRevealToken = { viewModel.revealSmartHomeToken() },
                            onHideToken = { viewModel.hideSmartHomeToken() },
                            onRotateToken = { viewModel.rotateSmartHomeToken() }
                        )
                        EntenRoute.PROFILE -> ProfileThemesTvScreen(
                            state = state,
                            onSelectTheme = { viewModel.updateThemePreset(it) },
                            onSelectHomeDesign = { viewModel.updateHomeDesign(it) },
                            onUpdateAutoTheme = { viewModel.updateAutoTheme(it) },
                            onUpdateDesign4Colors = { viewModel.updateDesign4Colors(it) },
                            onUpdateDesign5Colors = { acc, base -> viewModel.updateDesign5Colors(acc, base) },
                            onUpdatePlayerSettings = { viewModel.updatePlayerSettings(it) },
                            onToggleTvBackLongPress = { viewModel.updateTvBackLongPress(it) }
                        )
                        EntenRoute.UPDATE -> SystemUpdateTvScreen(
                            state = state,
                            onCheckUpdates = { viewModel.checkForUpdates() },
                            onDownloadApk = { viewModel.downloadLatestApk() },
                            onInstallApk = { viewModel.installDownloadedApk() }
                        )
                        EntenRoute.ADMIN -> AdminTvFullScreen(
                            state = state,
                            onSelectSection = { viewModel.selectAdminSection(it) },
                            onSendBroadcast = { t, ti, m -> viewModel.sendAdminBroadcast(t, ti, m) },
                            onLoadSection = { viewModel.loadAdminSection(it) },
                            onUpdateErrorReportStatus = { id, st -> viewModel.updateAdminErrorReportStatus(id, st) },
                            onDeleteErrorReport = { id -> viewModel.deleteAdminErrorReport(id) },
                            onUpdateAssistantAvatar = { dataUrl -> viewModel.updateAdminAssistantAvatar(dataUrl) },
                            onSaveLibraryItem = { item -> viewModel.saveAdminLibraryItem(item) },
                            onDeleteLibraryItem = { id -> viewModel.deleteAdminLibraryItem(id) },
                            onCreateProfile = { u, d, p, r, fsk -> viewModel.createAdminProfile(u, d, p, r, fsk) },
                            onPutAdminJson = { path, body, msg -> viewModel.putAdminJson(path, body, msg) },
                            onPostAdminJson = { path, body, msg -> viewModel.postAdminJson(path, body, msg) }
                        )
                        EntenRoute.LOGIN -> LoginNasTvScreen(
                            state = state,
                            onLogin = { u, p, url, nasUser, nasPassword ->
                                viewModel.loginWithPassword(u, p, url, nasUser, nasPassword)
                            },
                            onReconnectWithToken = { u, url -> viewModel.saveUserAndConnect(u, url) },
                            onRunMigration = { viewModel.runNativeMigrationNow() }
                        )
                        EntenRoute.PLAYER -> Unit
                    }
                }
            }
        }
    }
}
