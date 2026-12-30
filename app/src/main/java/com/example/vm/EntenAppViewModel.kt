package com.example.vm

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.AiResult
import com.example.data.AiTaskModel
import com.example.data.AppUpdateInfo
import com.example.data.AppUpdater
import com.example.data.ChatMessage
import com.example.data.DownloadEntry
import com.example.data.EntenCatalogState
import com.example.data.EntenMediaItem
import com.example.data.EntenPreferences
import com.example.data.EntenPrefsStore
import com.example.data.EntenRoute
import com.example.data.FirebaseEntenAiRepository
import com.example.data.ImageGenSize
import com.example.data.MediaCategory
import com.example.data.NasApiClient
import com.example.data.SavedLoginData
import com.example.data.NasStatus
import com.example.data.NotificationItem
import com.example.data.PlayerSettings
import com.example.data.SceneBookmark
import com.example.ui.theme.AutoThemeConfig
import com.example.ui.theme.Design4ColorSelection
import com.example.ui.theme.HomeDesignId
import com.example.ui.theme.ThemePresetId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.data.AdminErrorReport
import com.example.data.AdminLibraryItem
import com.example.data.AdminSection
import com.example.data.CalendarEntry
import com.example.data.CalendarSearchCandidate
import com.example.data.FilmStartEntry
import com.example.data.NasAdminApiClient
import com.example.data.SmartHomeSnapshot
import com.example.data.StatisticsSnapshot
import com.example.data.TvDownloadManager
import org.json.JSONObject

data class EntenUiState(
    val currentRoute: EntenRoute = EntenRoute.HOME,
    val backStack: List<EntenRoute> = emptyList(),
    val isSidebarOpen: Boolean = true,
    val preferences: EntenPreferences = EntenPreferences(),
    val nasStatus: NasStatus = NasStatus(),
    val isLoggingIn: Boolean = false,
    val hasAuthToken: Boolean = false,
    val hasLegacyVault: Boolean = false,
    val mediaItems: List<EntenMediaItem> = EntenCatalogState.previewItems,
    val selectedCategory: MediaCategory = MediaCategory.ALL,
    val searchQuery: String = "",
    val selectedMediaForDetail: EntenMediaItem? = null,
    val activePlaybackItem: EntenMediaItem? = null,
    val isPlayerOpen: Boolean = false,
    val calendarEntries: List<CalendarEntry> = emptyList(),
    val isLoadingCalendar: Boolean = false,
    val calendarError: String? = null,
    val filmStartEntries: List<FilmStartEntry> = emptyList(),
    val isLoadingFilmStarts: Boolean = false,
    val filmStartsError: String? = null,
    val smartHome: SmartHomeSnapshot? = null,
    val isLoadingSmartHome: Boolean = false,
    val smartHomeError: String? = null,
    val smartHomeStatus: String? = null,
    val statistics: StatisticsSnapshot? = null,
    val isLoadingStatistics: Boolean = false,
    val statisticsError: String? = null,
    val notifications: List<NotificationItem> = emptyList(),
    val downloads: List<DownloadEntry> = emptyList(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val isAiLoading: Boolean = false,
    val aiError: String? = null,
    val aiMode: String = "auto",
    val selectedAiModel: AiTaskModel = AiTaskModel.GENERAL,
    val selectedImageSize: ImageGenSize = ImageGenSize.SIZE_1K,
    val isGeneratingImage: Boolean = false,
    val generatedImageBitmap: Bitmap? = null,
    val lastGeneratedImageStatus: String? = null,
    val lastTtsStatus: String? = null,
    val updateInfo: AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val updateError: String? = null,
    val downloadProgress: Float = 0f,
    val isDownloadingApk: Boolean = false,
    val downloadedApkFile: File? = null,
    val statusBanner: String? = null,
    val adminBroadcastStatus: String? = null,
    val isSendingBroadcast: Boolean = false,
    val bookmarksByMediaId: Map<String, List<SceneBookmark>> = emptyMap(),
    val visionBitmap: Bitmap? = null,
    val isAnalyzingVision: Boolean = false,
    val visionResult: String? = null,
    val visionError: String? = null,
    val migrationReport: com.example.data.MigrationReport? = null,
    // Foto-Diashow
    val isSlideshowOpen: Boolean = false,
    val slideshowPhotos: List<EntenMediaItem> = emptyList(),
    val slideshowInitialIndex: Int = 0,
    // Kalender-Erweiterungen
    val calendarSearchCandidates: List<CalendarSearchCandidate> = emptyList(),
    val isSearchingCalendar: Boolean = false,
    val calendarActionStatus: String? = null,
    // Smart-Home-Token (standardmäßig maskiert = null)
    val smartHomeRevealedToken: String? = null,
    // Alle 12 Admin-Bereiche
    val activeAdminSection: AdminSection = AdminSection.OVERVIEW,
    val isLoadingAdmin: Boolean = false,
    val adminStatusMessage: String? = null,
    val adminErrorMessage: String? = null,
    val adminErrorReports: List<AdminErrorReport> = emptyList(),
    val adminLibraryItems: List<AdminLibraryItem> = emptyList(),
    val adminJsonSnapshots: Map<AdminSection, JSONObject> = emptyMap(),
    val adminDesign5Snapshot: JSONObject? = null,
    val adminFritzSnapshot: JSONObject? = null,
    val adminScanFoldersSnapshot: JSONObject? = null
)

class EntenAppViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsStore = EntenPrefsStore(application)
    private val nasClient = NasApiClient {
        SavedLoginData(
            profileJson = prefsStore.readMigratedJson(EntenPrefsStore.KEY_MIGRATED_SAVED_NAS_PROFILE),
            vaultJson = de.entencenter.app.SecureVaultHelper.loadMultiNasVault(application),
            bufferJson = prefsStore.readOnboardingBuffer()
        )
    }
    private val nasAdminClient = NasAdminApiClient()
    private val downloadManager = TvDownloadManager(application)
    val updater = AppUpdater(application)
    private val aiRepository: AiRepository = FirebaseEntenAiRepository.createDefault(application)

    private val _uiState = MutableStateFlow(
        EntenUiState(
            preferences = prefsStore.loadPreferences(),
            nasStatus = NasStatus(
                serverUrl = prefsStore.readSavedServerUrl(),
                activeUser = prefsStore.readActiveUserLabel(),
                isDemoMode = prefsStore.readSavedServerUrl().isBlank()
            ),
            hasLegacyVault = prefsStore.readHasLegacyVault(),
            hasAuthToken = prefsStore.readAuthToken().isNotBlank(),
            downloads = downloadManager.loadSavedDownloads(),
            bookmarksByMediaId = prefsStore.loadAllBookmarks(),
            migrationReport = com.example.data.LegacyMigrationManager(application, prefsStore).loadCombinedReport()
        )
    )
    val uiState: StateFlow<EntenUiState> = _uiState.asStateFlow()

    val isFirebaseAiReady: Boolean
        get() = aiRepository.isFirebaseConfigured

    private var watchProgressMap: Map<String, com.example.data.WatchProgressEntry> =
        prefsStore.loadWatchProgress()

    private var authToken: String = prefsStore.readAuthToken()

    private fun applyProgressToList(items: List<EntenMediaItem>): List<EntenMediaItem> {
        if (watchProgressMap.isEmpty()) return items
        return items.map { item ->
            val local = watchProgressMap[item.id]
            if (local != null && local.positionFraction > 0f) {
                item.copy(progressFraction = local.positionFraction.coerceIn(0f, 1f))
            } else item
        }
    }

    init {
        val initial = applyProgressToList(_uiState.value.mediaItems)
        if (initial !== _uiState.value.mediaItems) {
            _uiState.update { it.copy(mediaItems = initial) }
        }
        val savedUrl = prefsStore.readSavedServerUrl()
        if (savedUrl.isNotBlank()) {
            connectAndSyncNas(savedUrl)
        }
    }

    fun reloadAfterMigration(report: com.example.data.MigrationReport) {
        watchProgressMap = prefsStore.loadWatchProgress()
        authToken = prefsStore.readAuthToken()
        val migratedUrl = prefsStore.readSavedServerUrl()
        val migratedUser = prefsStore.readActiveUserLabel()
        val migratedPrefs = prefsStore.loadPreferences()
        val combinedReport = com.example.data.LegacyMigrationManager(getApplication(), prefsStore).loadCombinedReport() ?: report
        _uiState.update { state ->
            state.copy(
                preferences = migratedPrefs,
                nasStatus = state.nasStatus.copy(
                    serverUrl = migratedUrl,
                    activeUser = migratedUser,
                    isDemoMode = migratedUrl.isBlank()
                ),
                hasLegacyVault = prefsStore.readHasLegacyVault(),
                hasAuthToken = authToken.isNotBlank(),
                mediaItems = applyProgressToList(state.mediaItems),
                migrationReport = combinedReport,
                statusBanner = if (report.succeeded && report.migratedItems.isNotEmpty()) {
                    "Daten aus EntenCenter2 übernommen (${combinedReport.migratedItems.size} Punkte)."
                } else {
                    state.statusBanner
                }
            )
        }
        if (migratedUrl.isNotBlank()) {
            connectAndSyncNas(migratedUrl)
        }
    }

    fun runNativeMigrationNow() {
        val manager = com.example.data.LegacyMigrationManager(getApplication(), prefsStore)
        val report = manager.migrateNativeSources()
        val combined = manager.loadCombinedReport() ?: report
        val url = prefsStore.readSavedServerUrl()
        _uiState.update { state ->
            state.copy(
                preferences = prefsStore.loadPreferences(),
                nasStatus = state.nasStatus.copy(
                    serverUrl = url,
                    activeUser = prefsStore.readActiveUserLabel(),
                    isDemoMode = url.isBlank()
                ),
                hasLegacyVault = prefsStore.readHasLegacyVault(),
                migrationReport = combined,
                statusBanner = if (report.succeeded) {
                    "SharedPreferences & Tresor geprüft (${report.migratedItems.size} übernommen)."
                } else {
                    "Übernahme unvollständig: ${report.error ?: "siehe Detailbericht"}"
                }
            )
        }
        if (url.isNotBlank() && report.migratedItems.any { it.contains("Fallback-NAS-URL") }) {
            connectAndSyncNas(url)
        }
    }

    fun navigateTo(route: EntenRoute) {
        if (route == EntenRoute.PLAYER) return
        _uiState.update { state ->
            if (state.currentRoute == route) state
            else state.copy(
                backStack = (state.backStack + state.currentRoute).takeLast(12),
                currentRoute = route,
                statusBanner = null
            )
        }
        // Live-Daten beim Öffnen der jeweiligen Ansicht vom NAS nachladen
        when (route) {
            EntenRoute.CALENDAR -> refreshCalendar()
            EntenRoute.FILMSTARTS -> refreshFilmStarts()
            EntenRoute.SMARTHOME -> refreshSmartHome()
            EntenRoute.NOTIFICATIONS -> refreshNotifications()
            EntenRoute.STATISTICS -> refreshStatistics()
            else -> Unit
        }
    }

    fun navigateBack(): Boolean {
        val s = _uiState.value
        if (s.isSlideshowOpen) {
            closePhotoSlideshow()
            return true
        }
        if (s.isPlayerOpen) {
            closePlayer()
            return true
        }
        if (s.selectedMediaForDetail != null) {
            dismissDetail()
            return true
        }
        if (s.backStack.isNotEmpty()) {
            val prev = s.backStack.last()
            _uiState.update {
                it.copy(currentRoute = prev, backStack = it.backStack.dropLast(1))
            }
            return true
        }
        if (s.currentRoute != EntenRoute.HOME) {
            _uiState.update { it.copy(currentRoute = EntenRoute.HOME) }
            return true
        }
        return false
    }

    fun toggleSidebar() {
        _uiState.update { it.copy(isSidebarOpen = !it.isSidebarOpen) }
    }

    fun selectCategory(category: MediaCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openDetail(item: EntenMediaItem) {
        _uiState.update { it.copy(selectedMediaForDetail = item) }
    }

    fun dismissDetail() {
        _uiState.update { it.copy(selectedMediaForDetail = null) }
    }

    fun openPlayer(item: EntenMediaItem) {
        _uiState.update {
            it.copy(
                selectedMediaForDetail = null,
                activePlaybackItem = item,
                isPlayerOpen = true
            )
        }
    }

    fun closePlayer() {
        _uiState.update { it.copy(isPlayerOpen = false) }
    }

    // --- Vollbild-Foto-Diashow ---
    fun openPhotoSlideshow(item: EntenMediaItem) {
        val photos = _uiState.value.mediaItems.filter { it.category == MediaCategory.IMAGE }.ifEmpty { listOf(item) }
        val startIdx = photos.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        _uiState.update {
            it.copy(
                selectedMediaForDetail = null,
                isSlideshowOpen = true,
                slideshowPhotos = photos,
                slideshowInitialIndex = startIdx
            )
        }
    }

    fun closePhotoSlideshow() {
        _uiState.update { it.copy(isSlideshowOpen = false) }
    }

    // --- Nativer TV-Offline-Download-Manager ---
    fun startDownload(item: EntenMediaItem) {
        val url = item.streamUrl?.takeIf { it.isNotBlank() } ?: run {
            _uiState.update { it.copy(statusBanner = "Kein direkter Stream-Link zum Herunterladen vorhanden.") }
            return
        }
        val entryId = "dl-${item.id}-${System.currentTimeMillis()}"
        val initialEntry = DownloadEntry(
            id = entryId,
            title = item.title,
            sizeLabel = "Startet...",
            progress = 0f,
            status = "Lädt...",
            mediaId = item.id,
            streamUrl = url
        )
        _uiState.update { state ->
            val updated = listOf(initialEntry) + state.downloads
            downloadManager.saveManifest(updated)
            state.copy(
                selectedMediaForDetail = null,
                downloads = updated,
                statusBanner = "Download gestartet: ${item.title}"
            )
        }
        viewModelScope.launch {
            val res = downloadManager.downloadMedia(entryId, item.title, url, authToken) { bytes, total, progress, label ->
                _uiState.update { state ->
                    val updated = state.downloads.map { d ->
                        if (d.id == entryId) d.copy(
                            bytesDownloaded = bytes,
                            totalBytes = total,
                            progress = progress,
                            sizeLabel = label,
                            status = "Lädt..."
                        ) else d
                    }
                    state.copy(downloads = updated)
                }
            }
            res.fold(
                onSuccess = { file ->
                    _uiState.update { state ->
                        val updated = state.downloads.map { d ->
                            if (d.id == entryId) d.copy(
                                localPath = file.absolutePath,
                                progress = 1f,
                                status = "Heruntergeladen",
                                sizeLabel = TvDownloadManager.formatBytes(file.length())
                            ) else d
                        }
                        downloadManager.saveManifest(updated)
                        state.copy(downloads = updated, statusBanner = "Offline verfügbar: ${item.title}")
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        val updated = state.downloads.map { d ->
                            if (d.id == entryId) d.copy(status = "Fehler: ${err.localizedMessage ?: "abgebrochen"}") else d
                        }
                        downloadManager.saveManifest(updated)
                        state.copy(downloads = updated)
                    }
                }
            )
        }
    }

    fun cancelDownload(entryId: String) {
        downloadManager.cancel(entryId)
        _uiState.update { state ->
            val updated = state.downloads.map { d ->
                if (d.id == entryId) d.copy(status = "Abgebrochen") else d
            }
            downloadManager.saveManifest(updated)
            state.copy(downloads = updated)
        }
    }

    fun deleteDownload(entryId: String) {
        val target = _uiState.value.downloads.firstOrNull { it.id == entryId }
        if (target != null) {
            downloadManager.cancel(entryId)
            downloadManager.deleteFile(target.localPath)
        }
        _uiState.update { state ->
            val updated = state.downloads.filterNot { it.id == entryId }
            downloadManager.saveManifest(updated)
            state.copy(downloads = updated)
        }
    }

    fun playOfflineDownload(entry: DownloadEntry) {
        val uri = downloadManager.toPlaybackUri(entry.localPath) ?: run {
            _uiState.update { it.copy(statusBanner = "Lokale Datei nicht gefunden.") }
            return
        }
        val base = _uiState.value.mediaItems.firstOrNull { it.id == entry.mediaId }
        val offlineItem = (base ?: EntenMediaItem(
            id = entry.mediaId.ifBlank { entry.id },
            title = entry.title,
            subtitle = "Offline gespeichert",
            description = "Lokale Offline-Wiedergabe",
            category = MediaCategory.MOVIE,
            year = 2025,
            genre = "Offline",
            rating = 0f,
            durationMinutes = 0,
            posterRes = com.example.R.drawable.ec_cover_nas_video
        )).copy(streamUrl = uri)
        openPlayer(offlineItem)
    }

    fun toggleWatchlist(itemId: String) {
        _uiState.update { state ->
            state.copy(
                mediaItems = state.mediaItems.map {
                    if (it.id == itemId) it.copy(isInWatchlist = !it.isInWatchlist) else it
                }
            )
        }
    }

    fun updateThemePreset(preset: ThemePresetId) {
        updatePreferences { it.copy(themePreset = preset) }
    }

    fun updateHomeDesign(design: HomeDesignId) {
        updatePreferences { it.copy(homeDesign = design) }
    }

    fun updateAutoTheme(auto: AutoThemeConfig) {
        updatePreferences { it.copy(autoTheme = auto) }
    }

    fun updateDesign4Colors(colors: Design4ColorSelection) {
        updatePreferences { it.copy(design4Colors = colors) }
    }

    fun updateDesign5Colors(accentHex: String, baseHex: String) {
        updatePreferences { it.copy(design5AccentHex = accentHex, design5BaseHex = baseHex) }
    }

    fun updatePlayerSettings(transform: (PlayerSettings) -> PlayerSettings) {
        updatePreferences { it.copy(playerSettings = transform(it.playerSettings)) }
    }

    fun updateTvBackLongPress(enabled: Boolean) {
        updatePreferences { it.copy(tvBackLongPressEnabled = enabled) }
    }

    private fun updatePreferences(transform: (EntenPreferences) -> EntenPreferences) {
        val next = transform(_uiState.value.preferences)
        prefsStore.savePreferences(next)
        _uiState.update { it.copy(preferences = next) }
    }

    fun loginWithPassword(
        username: String,
        password: String,
        serverUrl: String,
        nasUser: String = "",
        nasPassword: String = ""
    ) {
        val cleanUrl = serverUrl.trim()
        val cleanUser = username.trim()
        if (cleanUser.isBlank() || password.isBlank()) {
            _uiState.update {
                it.copy(
                    nasStatus = it.nasStatus.copy(
                        lastError = "Bitte Benutzername und Passwort eingeben."
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoggingIn = true,
                    nasStatus = it.nasStatus.copy(lastError = null, serverUrl = cleanUrl)
                )
            }
            nasClient.loginNas(cleanUrl, cleanUser, password, nasUser, nasPassword).fold(
                onSuccess = { result ->
                    val targetUrl = result.directUrl ?: cleanUrl
                    prefsStore.saveServerUrl(targetUrl)
                    prefsStore.saveActiveUserLabel(result.displayName)
                    val stored = prefsStore.saveAuthToken(result.token)
                    authToken = result.token
                    _uiState.update {
                        it.copy(
                            isLoggingIn = false,
                            hasAuthToken = stored,
                            nasStatus = it.nasStatus.copy(
                                serverUrl = targetUrl,
                                activeUser = result.displayName,
                                lastError = null,
                                isConnected = true,
                                isDemoMode = false
                            ),
                            statusBanner = "Erfolgreich am NAS angemeldet als ${result.displayName}."
                        )
                    }
                    connectAndSyncNas(targetUrl)
                    refreshCalendar()
                    refreshFilmStarts()
                    refreshSmartHome()
                    refreshNotifications()
                    refreshStatistics()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoggingIn = false,
                            nasStatus = it.nasStatus.copy(
                                serverUrl = cleanUrl,
                                lastError = err.localizedMessage ?: "Anmeldung fehlgeschlagen."
                            )
                        )
                    }
                }
            )
        }
    }

    fun saveUserAndConnect(username: String, serverUrl: String) {
        val cleanUser = username.trim().ifEmpty { "Gast" }
        prefsStore.saveActiveUserLabel(cleanUser)
        prefsStore.saveServerUrl(serverUrl)
        _uiState.update {
            it.copy(
                nasStatus = it.nasStatus.copy(activeUser = cleanUser, serverUrl = serverUrl.trim())
            )
        }
        connectAndSyncNas(serverUrl)
    }

    fun refreshCalendar() {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCalendar = true, calendarError = null) }
            nasClient.fetchCalendar(url, authToken).fold(
                onSuccess = { list -> _uiState.update { it.copy(isLoadingCalendar = false, calendarEntries = list) } },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingCalendar = false,
                            calendarError = err.localizedMessage ?: "Kalender konnte nicht geladen werden."
                        )
                    }
                }
            )
        }
    }

    fun toggleCalendarFavorite(releaseId: String, favorite: Boolean) {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            nasClient.toggleCalendarFavorite(url, authToken, releaseId, favorite).onSuccess {
                _uiState.update { state ->
                    state.copy(
                        calendarEntries = state.calendarEntries.map {
                            if (it.id == releaseId) it.copy(isFavorite = favorite) else it
                        }
                    )
                }
            }
        }
    }

    fun refreshFilmStarts() {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFilmStarts = true, filmStartsError = null) }
            nasClient.fetchFilmStarts(url, authToken).fold(
                onSuccess = { list -> _uiState.update { it.copy(isLoadingFilmStarts = false, filmStartEntries = list) } },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingFilmStarts = false,
                            filmStartsError = err.localizedMessage ?: "Filmstarts konnten nicht geladen werden."
                        )
                    }
                }
            )
        }
    }

    fun toggleFilmStartFavorite(filmId: String, favorite: Boolean) {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            nasClient.toggleFilmStartFavorite(url, authToken, filmId, favorite).onSuccess {
                _uiState.update { state ->
                    state.copy(
                        filmStartEntries = state.filmStartEntries.map {
                            if (it.id == filmId) it.copy(isFavorite = favorite) else it
                        }
                    )
                }
            }
        }
    }

    fun refreshSmartHome() {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSmartHome = true, smartHomeError = null) }
            nasClient.fetchSmartHome(url, authToken).fold(
                onSuccess = { snap -> _uiState.update { it.copy(isLoadingSmartHome = false, smartHome = snap) } },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingSmartHome = false,
                            smartHomeError = err.localizedMessage ?: "Smart-Home-Status nicht erreichbar."
                        )
                    }
                }
            )
        }
    }

    fun sendSmartHomeAction(
        action: String,
        volume: Int? = null,
        muted: Boolean? = null,
        powerOn: Boolean? = null
    ) {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            nasClient.sendSmartHomeCommand(url, authToken, action, volume = volume, muted = muted, powerOn = powerOn).fold(
                onSuccess = {
                    _uiState.update { it.copy(smartHomeStatus = "Befehl „$action“ an NAS gesendet.") }
                    refreshSmartHome()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(smartHomeError = "Befehl fehlgeschlagen: ${err.localizedMessage ?: "Fehler"}")
                    }
                }
            )
        }
    }

    fun refreshNotifications() {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            nasClient.fetchNotifications(url, authToken).onSuccess { list ->
                _uiState.update { it.copy(notifications = list) }
            }
        }
    }

    fun refreshStatistics() {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingStatistics = true, statisticsError = null) }
            nasClient.fetchStatistics(url, authToken).fold(
                onSuccess = { stats -> _uiState.update { it.copy(isLoadingStatistics = false, statistics = stats) } },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingStatistics = false,
                            statisticsError = err.localizedMessage ?: "Statistiken konnten nicht geladen werden."
                        )
                    }
                }
            )
        }
    }

    fun connectAndSyncNas(rawUrl: String) {
        val cleanUrl = rawUrl.trim()
        if (cleanUrl.isBlank()) {
            _uiState.update {
                it.copy(
                    nasStatus = it.nasStatus.copy(
                        isConnected = false,
                        latencyMs = null,
                        lastError = "Bitte NAS-Adresse eingeben (z. B. http://192.168.178.100:3000).",
                        isDemoMode = true
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            val tokenSnapshot = authToken
            val (health, catalog) = coroutineScope {
                val healthDeferred = async { nasClient.pingHealth(cleanUrl, tokenSnapshot) }
                val catalogDeferred = async { nasClient.fetchCatalog(cleanUrl, tokenSnapshot) }
                healthDeferred.await() to catalogDeferred.await().getOrNull()
            }
            health.fold(
                onSuccess = { ms ->
                    _uiState.update { state ->
                        state.copy(
                            nasStatus = state.nasStatus.copy(
                                serverUrl = cleanUrl,
                                isConnected = true,
                                latencyMs = ms,
                                lastError = null,
                                isDemoMode = catalog.isNullOrEmpty()
                            ),
                            mediaItems = if (!catalog.isNullOrEmpty()) applyProgressToList(catalog) else state.mediaItems,
                            statusBanner = if (!catalog.isNullOrEmpty()) {
                                "NAS verbunden (${catalog.size} Einträge geladen)."
                            } else {
                                "NAS erreichbar ($ms ms). Anmeldung oder Katalog-Sync erforderlich."
                            }
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { state ->
                        state.copy(
                            nasStatus = state.nasStatus.copy(
                                serverUrl = cleanUrl,
                                isConnected = false,
                                latencyMs = null,
                                lastError = err.localizedMessage ?: "NAS nicht erreichbar.",
                                isDemoMode = true
                            )
                        )
                    }
                }
            )
        }
    }

    fun sendAdminBroadcast(type: String, title: String, message: String) {
        val url = _uiState.value.nasStatus.serverUrl
        if (title.isBlank() || message.isBlank()) {
            _uiState.update { it.copy(adminBroadcastStatus = "Bitte Titel und Nachricht ausfüllen.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingBroadcast = true, adminBroadcastStatus = null) }
            val result = nasClient.sendAdminBroadcast(url, authToken, type, title, message)
            result.fold(
                onSuccess = {
                    val time = SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date())
                    _uiState.update {
                        it.copy(
                            isSendingBroadcast = false,
                            adminBroadcastStatus = "Erfolgreich an alle Benutzer gesendet.",
                            notifications = listOf(
                                NotificationItem(
                                    id = "bc-${System.currentTimeMillis()}",
                                    title = "[$type] $title",
                                    body = message,
                                    type = type,
                                    timestampLabel = "$time Uhr"
                                )
                            ) + it.notifications
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isSendingBroadcast = false,
                            adminBroadcastStatus = "Verbindung zum NAS beim Senden fehlgeschlagen: ${err.localizedMessage ?: "Fehler"}"
                        )
                    }
                }
            )
        }
    }

    // --- KI (Enten-Assistent) ---
    fun setAiMode(mode: String) {
        _uiState.update { it.copy(aiMode = mode) }
    }

    fun setAiModel(model: AiTaskModel) {
        _uiState.update { it.copy(selectedAiModel = model) }
    }

    fun setImageGenSize(size: ImageGenSize) {
        _uiState.update { it.copy(selectedImageSize = size) }
    }

    fun sendChatMessage(input: String) {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return
        val time = SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date())
        val userMsg = ChatMessage(
            id = "u-${System.currentTimeMillis()}",
            role = "user",
            text = trimmed,
            timestampLabel = time
        )
        val botId = "m-${System.currentTimeMillis() + 1}"
        val historyWithUser = _uiState.value.chatMessages + userMsg
        _uiState.update {
            it.copy(
                chatMessages = historyWithUser,
                isAiLoading = true,
                aiError = null
            )
        }
        viewModelScope.launch {
            val state = _uiState.value
            val result = aiRepository.chatStream(
                history = historyWithUser,
                userMessage = trimmed,
                model = state.selectedAiModel,
                mode = state.aiMode,
                onDelta = { partial ->
                    _uiState.update { cur ->
                        val exists = cur.chatMessages.any { it.id == botId }
                        val updatedList = if (exists) {
                            cur.chatMessages.map { if (it.id == botId) it.copy(text = partial) else it }
                        } else {
                            cur.chatMessages + ChatMessage(
                                id = botId,
                                role = "model",
                                text = partial,
                                modelLabel = "${state.selectedAiModel.label} (Stream)",
                                timestampLabel = SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date())
                            )
                        }
                        cur.copy(chatMessages = updatedList, isAiLoading = false)
                    }
                }
            )
            when (result) {
                is AiResult.Success -> {
                    _uiState.update { cur ->
                        val exists = cur.chatMessages.any { it.id == botId }
                        val finalMsg = ChatMessage(
                            id = botId,
                            role = "model",
                            text = result.data,
                            modelLabel = result.modelUsed,
                            timestampLabel = SimpleDateFormat("HH:mm", Locale.GERMANY).format(Date())
                        )
                        val updated = if (exists) {
                            cur.chatMessages.map { if (it.id == botId) finalMsg else it }
                        } else {
                            cur.chatMessages + finalMsg
                        }
                        cur.copy(chatMessages = updated, isAiLoading = false)
                    }
                }
                is AiResult.Error -> {
                    _uiState.update { it.copy(isAiLoading = false, aiError = result.message) }
                }
            }
        }
    }

    fun askTtsForText(text: String) {
        viewModelScope.launch {
            when (val res = aiRepository.synthesizeSpeechSummary(text)) {
                is AiResult.Success -> _uiState.update { it.copy(lastTtsStatus = res.data) }
                is AiResult.Error -> _uiState.update { it.copy(lastTtsStatus = "Fehler: ${res.message}") }
            }
        }
    }

    fun requestGeneratedImage(prompt: String) {
        if (prompt.isBlank()) return
        val size = _uiState.value.selectedImageSize
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isGeneratingImage = true,
                    lastGeneratedImageStatus = "Generiere Bild (${size.label}) mit gemini-nano-banana-2.1 (kann 30–60s dauern)..."
                )
            }
            when (val res = aiRepository.generatePosterImage(prompt, size)) {
                is AiResult.Success -> _uiState.update {
                    it.copy(
                        isGeneratingImage = false,
                        generatedImageBitmap = res.data,
                        lastGeneratedImageStatus = "Bild erstellt (${res.modelUsed})."
                    )
                }
                is AiResult.Error -> _uiState.update {
                    it.copy(
                        isGeneratingImage = false,
                        lastGeneratedImageStatus = "Fehler: ${res.message}"
                    )
                }
            }
        }
    }

    // --- In-App-Updater ---
    fun checkForUpdates() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdate = true, updateError = null) }
            updater.fetchLatestRelease().fold(
                onSuccess = { info ->
                    _uiState.update { it.copy(isCheckingUpdate = false, updateInfo = info) }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            updateError = err.localizedMessage ?: "Update-Prüfung fehlgeschlagen."
                        )
                    }
                }
            )
        }
    }

    fun downloadLatestApk() {
        val info = _uiState.value.updateInfo ?: return
        val apkUrl = info.apkUrl ?: run {
            _uiState.update { it.copy(updateError = "Dieses Release enthält keine APK-Datei.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloadingApk = true, downloadProgress = 0f, updateError = null) }
            updater.downloadApk(apkUrl, info.apkFileName ?: "EntenCenter-release.apk") { p ->
                _uiState.update { it.copy(downloadProgress = p) }
            }.fold(
                onSuccess = { file ->
                    _uiState.update {
                        it.copy(
                            isDownloadingApk = false,
                            downloadedApkFile = file,
                            statusBanner = "APK heruntergeladen. Bereit zur Installation."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isDownloadingApk = false,
                            updateError = err.localizedMessage ?: "APK-Download fehlgeschlagen."
                        )
                    }
                }
            )
        }
    }

    fun installDownloadedApk() {
        val file = _uiState.value.downloadedApkFile ?: return
        if (!updater.canRequestPackageInstalls()) {
            runCatching { getApplication<Application>().startActivity(updater.buildInstallPermissionIntent()) }
            _uiState.update {
                it.copy(updateError = "Bitte 'Unbekannte Apps installieren' für EntenCenter erlauben und erneut tippen.")
            }
            return
        }
        updater.launchApkInstaller(file).onFailure { err ->
            _uiState.update { it.copy(updateError = "Installation fehlgeschlagen: ${err.localizedMessage}") }
        }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun clearNotificationsRead() {
        val url = _uiState.value.nasStatus.serverUrl
        _uiState.update { state ->
            state.copy(notifications = state.notifications.map { it.copy(isRead = true) })
        }
        if (url.isNotBlank() && authToken.isNotBlank()) {
            viewModelScope.launch {
                nasClient.markAllNotificationsRead(url, authToken)
            }
        }
    }

    // --- Persistente Szenen-Lesezeichen ---
    fun addBookmark(mediaId: String, positionMs: Long, label: String) {
        val currentMap = _uiState.value.bookmarksByMediaId.toMutableMap()
        val list = currentMap[mediaId].orEmpty().toMutableList()
        val bm = SceneBookmark(
            id = "bm-${System.currentTimeMillis()}",
            mediaId = mediaId,
            positionMs = positionMs.coerceAtLeast(0L),
            label = label.trim().ifEmpty { "Szene" }
        )
        list.add(bm)
        currentMap[mediaId] = list.sortedBy { it.positionMs }
        prefsStore.saveAllBookmarks(currentMap)
        _uiState.update { it.copy(bookmarksByMediaId = currentMap) }
    }

    fun removeBookmark(mediaId: String, bookmarkId: String) {
        val currentMap = _uiState.value.bookmarksByMediaId.toMutableMap()
        val filtered = currentMap[mediaId].orEmpty().filterNot { it.id == bookmarkId }
        currentMap[mediaId] = filtered
        prefsStore.saveAllBookmarks(currentMap)
        _uiState.update { it.copy(bookmarksByMediaId = currentMap) }
    }

    // --- Bild-Scanner (Gemini Vision via Firebase AI Logic) ---
    fun selectVisionBitmap(bitmap: Bitmap) {
        _uiState.update { it.copy(visionBitmap = bitmap, visionResult = null, visionError = null) }
    }

    fun analyzeVisionImage(prompt: String) {
        val bmp = _uiState.value.visionBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingVision = true, visionResult = null, visionError = null) }
            when (val res = aiRepository.analyzeImage(bmp, prompt)) {
                is AiResult.Success -> _uiState.update {
                    it.copy(isAnalyzingVision = false, visionResult = res.data)
                }
                is AiResult.Error -> _uiState.update {
                    it.copy(isAnalyzingVision = false, visionError = res.message)
                }
            }
        }
    }

    // --- Echte NAS-Aktionen für Handover & Watch Together ---
    suspend fun sendHandover(item: EntenMediaItem, positionSec: Long): String {
        val url = _uiState.value.nasStatus.serverUrl
        return nasClient.sendHandover(url, item.id, item.title, positionSec).fold(
            onSuccess = { it },
            onFailure = { "Handover fehlgeschlagen: ${it.localizedMessage ?: "NAS nicht erreichbar."}" }
        )
    }

    suspend fun createWatchTogetherRoom(item: EntenMediaItem): String {
        val url = _uiState.value.nasStatus.serverUrl
        return nasClient.createWatchTogetherRoom(url, item.id, item.title).fold(
            onSuccess = { it },
            onFailure = { "Watch Together fehlgeschlagen: ${it.localizedMessage ?: "NAS nicht erreichbar."}" }
        )
    }

    // --- Schneller Fortschritts-Sync (TV <-> NAS <-> Smartphone/Tablet) ---
    fun reportPlaybackProgress(
        item: EntenMediaItem,
        positionMs: Long,
        durationMs: Long,
        completed: Boolean
    ) {
        val safePosMs = positionMs.coerceAtLeast(0L)
        val safeDurMs = durationMs.coerceAtLeast(0L)
        val nowMs = System.currentTimeMillis()
        val frac = when {
            completed -> 1f
            safeDurMs > 0L -> (safePosMs.toFloat() / safeDurMs.toFloat()).coerceIn(0f, 1f)
            else -> item.progressFraction
        }
        val isDone = completed || frac >= 0.95f
        val entry = com.example.data.WatchProgressEntry(
            positionFraction = if (isDone) 1f else frac,
            positionMs = safePosMs,
            updatedAtMs = nowMs,
            completed = isDone
        )
        val snapshot = watchProgressMap + (item.id to entry)
        watchProgressMap = snapshot
        viewModelScope.launch(Dispatchers.IO) {
            prefsStore.saveWatchProgress(snapshot)
        }

        // Sofortige Aktualisierung auf der Startseite ("Weiterschauen" / Fortschrittsbalken)
        _uiState.update { state ->
            val updated = state.mediaItems.map { m ->
                if (m.id == item.id) m.copy(progressFraction = entry.positionFraction) else m
            }
            val updatedActive = if (state.activePlaybackItem?.id == item.id) {
                state.activePlaybackItem.copy(progressFraction = entry.positionFraction)
            } else state.activePlaybackItem
            state.copy(mediaItems = updated, activePlaybackItem = updatedActive)
        }

        // Sofortiges Push an EntenCenter2-NAS (/api/nas/watch-state -> WebSocket-Push an Handy/Tablet)
        val serverUrl = _uiState.value.nasStatus.serverUrl
        val tokenSnapshot = authToken
        if (serverUrl.isNotBlank()) {
            viewModelScope.launch {
                val watchedSeconds = safePosMs / 1000L
                val watchedMinutes = (watchedSeconds / 60L).toInt()
                nasClient.syncWatchState(
                    baseUrl = serverUrl,
                    authToken = tokenSnapshot,
                    mediaId = item.id,
                    watchedMinutes = watchedMinutes,
                    watchedSeconds = watchedSeconds,
                    positionUpdatedAtMs = nowMs,
                    completed = isDone
                )
            }
        }
    }

    fun refreshWatchStateOnResume() {
        val serverUrl = _uiState.value.nasStatus.serverUrl
        if (serverUrl.isBlank()) return
        val tokenSnapshot = authToken
        viewModelScope.launch {
            val catalog = nasClient.fetchCatalog(serverUrl, tokenSnapshot).getOrNull() ?: return@launch
            if (catalog.isEmpty()) return@launch
            // Server-Fortschritt übernehmen, sofern vorhanden (Cross-Device-Sync Handy -> TV)
            val merged = catalog.map { srv ->
                val local = watchProgressMap[srv.id]
                if (srv.progressFraction > 0f) srv
                else if (local != null) srv.copy(progressFraction = local.positionFraction)
                else srv
            }
            _uiState.update { it.copy(mediaItems = merged) }
        }
    }

    // --- Erweiterte Kalender-Aktionen ---
    fun refreshCalendarInternet() {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCalendar = true, calendarActionStatus = "Aktualisiere Kalender aus dem Internet...") }
            nasAdminClient.refreshCalendarInternet(url, authToken).fold(
                onSuccess = {
                    _uiState.update { it.copy(calendarActionStatus = "Serienkalender online aktualisiert.") }
                    refreshCalendar()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isLoadingCalendar = false, calendarError = err.localizedMessage) }
                }
            )
        }
    }

    fun searchCalendarSeries(query: String) {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSearchingCalendar = true, calendarActionStatus = null) }
            nasAdminClient.searchCalendarSeries(url, authToken, query).fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(
                            isSearchingCalendar = false,
                            calendarSearchCandidates = list,
                            calendarActionStatus = if (list.isEmpty()) "Keine Treffer für „$query“." else "${list.size} Treffer gefunden."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isSearchingCalendar = false, calendarActionStatus = "Suche fehlgeschlagen: ${err.localizedMessage}") }
                }
            )
        }
    }

    fun addManualCalendarSeries(
        title: String,
        season: Int?,
        episode: Int?,
        releaseDate: String,
        provider: String,
        genre: String,
        synopsis: String,
        pinFavorite: Boolean
    ) {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            nasAdminClient.addManualCalendarSeries(
                url, authToken, title, season, episode, releaseDate, provider, genre, synopsis, pinFavorite
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(calendarActionStatus = "„$title“ zum Kalender hinzugefügt.", calendarSearchCandidates = emptyList()) }
                    refreshCalendar()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(calendarActionStatus = "Hinzufügen fehlgeschlagen: ${err.localizedMessage}") }
                }
            )
        }
    }

    fun deleteManualCalendarSeries(id: String) {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            nasAdminClient.deleteManualCalendarSeries(url, authToken, id).fold(
                onSuccess = {
                    _uiState.update { it.copy(calendarActionStatus = "Manueller Eintrag gelöscht.") }
                    refreshCalendar()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(calendarActionStatus = "Löschen fehlgeschlagen: ${err.localizedMessage}") }
                }
            )
        }
    }

    // --- Erweiterte Smart-Home-Admin-Aktionen ---
    fun saveSmartHomeConfig(
        googleHome: Boolean,
        alexa: Boolean,
        deviceName: String,
        roomName: String,
        invocationName: String
    ) {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            nasAdminClient.updateSmartHomeConfig(url, authToken, googleHome, alexa, deviceName, roomName, invocationName).fold(
                onSuccess = {
                    _uiState.update { it.copy(smartHomeStatus = "Smart-Home-Konfiguration gespeichert.") }
                    refreshSmartHome()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(smartHomeError = "Speichern fehlgeschlagen: ${err.localizedMessage}") }
                }
            )
        }
    }

    fun revealSmartHomeToken() {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            nasAdminClient.fetchSmartHomeToken(url, authToken).fold(
                onSuccess = { tok -> _uiState.update { it.copy(smartHomeRevealedToken = tok) } },
                onFailure = { err -> _uiState.update { it.copy(smartHomeError = "Token-Abruf fehlgeschlagen: ${err.localizedMessage}") } }
            )
        }
    }

    fun hideSmartHomeToken() {
        _uiState.update { it.copy(smartHomeRevealedToken = null) }
    }

    fun rotateSmartHomeToken() {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) return
        viewModelScope.launch {
            nasAdminClient.rotateSmartHomeToken(url, authToken).fold(
                onSuccess = { tok ->
                    _uiState.update { it.copy(smartHomeRevealedToken = tok, smartHomeStatus = "Webhook-Token neu erzeugt.") }
                    refreshSmartHome()
                },
                onFailure = { err -> _uiState.update { it.copy(smartHomeError = "Rotation fehlgeschlagen: ${err.localizedMessage}") } }
            )
        }
    }

    // --- Alle 12 Admin-Bereiche ---
    fun selectAdminSection(section: AdminSection) {
        _uiState.update {
            it.copy(
                activeAdminSection = section,
                adminStatusMessage = null,
                adminErrorMessage = null
            )
        }
        if (_uiState.value.currentRoute != EntenRoute.ADMIN) {
            navigateTo(EntenRoute.ADMIN)
        }
    }

    fun loadAdminSection(section: AdminSection) {
        val url = _uiState.value.nasStatus.serverUrl
        if (url.isBlank()) {
            _uiState.update { it.copy(adminErrorMessage = "Bitte zuerst am NAS anmelden.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAdmin = true, adminErrorMessage = null, adminStatusMessage = null) }
            when (section) {
                AdminSection.ERROR_REPORTS -> nasAdminClient.fetchErrorReports(url, authToken).fold(
                    onSuccess = { list -> _uiState.update { it.copy(isLoadingAdmin = false, adminErrorReports = list) } },
                    onFailure = { err -> _uiState.update { it.copy(isLoadingAdmin = false, adminErrorMessage = err.localizedMessage) } }
                )
                AdminSection.LIBRARY -> nasAdminClient.fetchAdminLibrary(url, authToken).fold(
                    onSuccess = { list -> _uiState.update { it.copy(isLoadingAdmin = false, adminLibraryItems = list) } },
                    onFailure = { err -> _uiState.update { it.copy(isLoadingAdmin = false, adminErrorMessage = err.localizedMessage) } }
                )
                AdminSection.GOOGLE_TV -> coroutineScope {
                    val gtv = async { nasAdminClient.getJson(url, authToken, "/api/nas/admin/google-tv") }
                    val d5 = async { nasAdminClient.getJson(url, authToken, "/api/nas/admin/design5") }
                    val gtvRes = gtv.await()
                    val d5Res = d5.await()
                    _uiState.update { s ->
                        s.copy(
                            isLoadingAdmin = false,
                            adminJsonSnapshots = gtvRes.getOrNull()?.let { s.adminJsonSnapshots + (section to it) } ?: s.adminJsonSnapshots,
                            adminDesign5Snapshot = d5Res.getOrNull() ?: s.adminDesign5Snapshot,
                            adminErrorMessage = gtvRes.exceptionOrNull()?.localizedMessage ?: d5Res.exceptionOrNull()?.localizedMessage
                        )
                    }
                }
                AdminSection.NETWORK -> coroutineScope {
                    val net = async { nasAdminClient.getJson(url, authToken, "/api/nas/admin/network-config") }
                    val fritz = async { nasAdminClient.getJson(url, authToken, "/api/nas/admin/fritz-discovery") }
                    val netRes = net.await()
                    val fritzRes = fritz.await()
                    _uiState.update { s ->
                        s.copy(
                            isLoadingAdmin = false,
                            adminJsonSnapshots = netRes.getOrNull()?.let { s.adminJsonSnapshots + (section to it) } ?: s.adminJsonSnapshots,
                            adminFritzSnapshot = fritzRes.getOrNull() ?: s.adminFritzSnapshot,
                            adminErrorMessage = netRes.exceptionOrNull()?.localizedMessage ?: fritzRes.exceptionOrNull()?.localizedMessage
                        )
                    }
                }
                AdminSection.PATHS -> coroutineScope {
                    val p = async { nasAdminClient.getJson(url, authToken, "/api/nas/admin/path-settings") }
                    val sc = async { nasAdminClient.getJson(url, authToken, "/api/nas/admin/scan-folders") }
                    val pRes = p.await()
                    val scRes = sc.await()
                    _uiState.update { s ->
                        s.copy(
                            isLoadingAdmin = false,
                            adminJsonSnapshots = pRes.getOrNull()?.let { s.adminJsonSnapshots + (section to it) } ?: s.adminJsonSnapshots,
                            adminScanFoldersSnapshot = scRes.getOrNull() ?: s.adminScanFoldersSnapshot,
                            adminErrorMessage = pRes.exceptionOrNull()?.localizedMessage ?: scRes.exceptionOrNull()?.localizedMessage
                        )
                    }
                }
                AdminSection.TMDB -> nasAdminClient.getJson(url, authToken, "/api/nas/admin/tmdb-config").fold(
                    onSuccess = { obj -> _uiState.update { it.copy(isLoadingAdmin = false, adminJsonSnapshots = it.adminJsonSnapshots + (section to obj)) } },
                    onFailure = { err -> _uiState.update { it.copy(isLoadingAdmin = false, adminErrorMessage = err.localizedMessage) } }
                )
                AdminSection.AUTH_METHODS -> nasAdminClient.getJson(url, authToken, "/api/nas/admin/nas-auth-methods").fold(
                    onSuccess = { obj -> _uiState.update { it.copy(isLoadingAdmin = false, adminJsonSnapshots = it.adminJsonSnapshots + (section to obj)) } },
                    onFailure = { err -> _uiState.update { it.copy(isLoadingAdmin = false, adminErrorMessage = err.localizedMessage) } }
                )
                AdminSection.USER_STORAGE -> nasAdminClient.getJson(url, authToken, "/api/nas/admin/user-storage").fold(
                    onSuccess = { obj -> _uiState.update { it.copy(isLoadingAdmin = false, adminJsonSnapshots = it.adminJsonSnapshots + (section to obj)) } },
                    onFailure = { err -> _uiState.update { it.copy(isLoadingAdmin = false, adminErrorMessage = err.localizedMessage) } }
                )
                else -> _uiState.update { it.copy(isLoadingAdmin = false) }
            }
        }
    }

    fun updateAdminErrorReportStatus(id: String, status: String) {
        val url = _uiState.value.nasStatus.serverUrl
        viewModelScope.launch {
            nasAdminClient.updateErrorReportStatus(url, authToken, id, status).fold(
                onSuccess = {
                    _uiState.update { it.copy(adminStatusMessage = "Status aktualisiert ($status).") }
                    loadAdminSection(AdminSection.ERROR_REPORTS)
                },
                onFailure = { err -> _uiState.update { it.copy(adminErrorMessage = err.localizedMessage) } }
            )
        }
    }

    fun deleteAdminErrorReport(id: String) {
        val url = _uiState.value.nasStatus.serverUrl
        viewModelScope.launch {
            nasAdminClient.deleteErrorReport(url, authToken, id).fold(
                onSuccess = {
                    _uiState.update { it.copy(adminStatusMessage = "Fehlermeldung gelöscht.") }
                    loadAdminSection(AdminSection.ERROR_REPORTS)
                },
                onFailure = { err -> _uiState.update { it.copy(adminErrorMessage = err.localizedMessage) } }
            )
        }
    }

    fun updateAdminAssistantAvatar(dataUrlOrNull: String?) {
        val url = _uiState.value.nasStatus.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAdmin = true, adminErrorMessage = null, adminStatusMessage = null) }
            nasAdminClient.updateAssistantAvatar(url, authToken, dataUrlOrNull).fold(
                onSuccess = { _uiState.update { it.copy(isLoadingAdmin = false, adminStatusMessage = "Assistenten-Avatar aktualisiert.") } },
                onFailure = { err -> _uiState.update { it.copy(isLoadingAdmin = false, adminErrorMessage = err.localizedMessage) } }
            )
        }
    }

    fun saveAdminLibraryItem(item: AdminLibraryItem) {
        val url = _uiState.value.nasStatus.serverUrl
        viewModelScope.launch {
            nasAdminClient.updateAdminLibraryItem(url, authToken, item).fold(
                onSuccess = {
                    _uiState.update { it.copy(adminStatusMessage = "Eintrag gespeichert.") }
                    loadAdminSection(AdminSection.LIBRARY)
                },
                onFailure = { err -> _uiState.update { it.copy(adminErrorMessage = err.localizedMessage) } }
            )
        }
    }

    fun deleteAdminLibraryItem(id: String) {
        val url = _uiState.value.nasStatus.serverUrl
        viewModelScope.launch {
            nasAdminClient.deleteAdminLibraryItem(url, authToken, id).fold(
                onSuccess = {
                    _uiState.update { it.copy(adminStatusMessage = "Eintrag gelöscht.") }
                    loadAdminSection(AdminSection.LIBRARY)
                },
                onFailure = { err -> _uiState.update { it.copy(adminErrorMessage = err.localizedMessage) } }
            )
        }
    }

    fun createAdminProfile(username: String, displayName: String, password: String, role: String, fskLimit: Int) {
        val url = _uiState.value.nasStatus.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAdmin = true, adminErrorMessage = null, adminStatusMessage = null) }
            nasAdminClient.createAdminProfile(url, authToken, username, displayName, password, role, fskLimit).fold(
                onSuccess = { _uiState.update { it.copy(isLoadingAdmin = false, adminStatusMessage = "Profil „$username“ angelegt.") } },
                onFailure = { err -> _uiState.update { it.copy(isLoadingAdmin = false, adminErrorMessage = err.localizedMessage) } }
            )
        }
    }

    fun putAdminJson(path: String, payload: JSONObject, successMsg: String) {
        val url = _uiState.value.nasStatus.serverUrl
        val section = _uiState.value.activeAdminSection
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAdmin = true, adminErrorMessage = null, adminStatusMessage = null) }
            nasAdminClient.putJson(url, authToken, path, payload).fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoadingAdmin = false, adminStatusMessage = successMsg) }
                    loadAdminSection(section)
                },
                onFailure = { err -> _uiState.update { it.copy(isLoadingAdmin = false, adminErrorMessage = err.localizedMessage) } }
            )
        }
    }

    fun postAdminJson(path: String, payload: JSONObject, successMsg: String) {
        val url = _uiState.value.nasStatus.serverUrl
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingAdmin = true, adminErrorMessage = null, adminStatusMessage = null) }
            nasAdminClient.postJson(url, authToken, path, payload).fold(
                onSuccess = { res ->
                    val detail = res.optString("message", res.optString("status", "")).takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    _uiState.update { it.copy(isLoadingAdmin = false, adminStatusMessage = "$successMsg$detail") }
                },
                onFailure = { err -> _uiState.update { it.copy(isLoadingAdmin = false, adminErrorMessage = err.localizedMessage) } }
            )
        }
    }
}
