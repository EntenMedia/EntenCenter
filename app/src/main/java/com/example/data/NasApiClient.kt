package com.example.data

import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class NasLoginResult(
    val token: String,
    val username: String,
    val displayName: String,
    val role: String,
    val directUrl: String? = null
)

/**
 * Echter HTTP-Client für die bestehenden EntenCenter2-Schnittstellen (/api/nas/...).
 * Endpunkte und Payload-Felder entsprechen exakt `server.ts`.
 * Antwortet kein Server, greift die Direktanmeldung [DirectNasBridge].
 */
class NasApiClient(private val savedLogin: () -> SavedLoginData = { SavedLoginData() }) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun Request.Builder.withAuth(authToken: String): Request.Builder {
        // Direkt-Token enthält Zugangsdaten und darf nie als Header gesendet werden
        if (authToken.isNotBlank() && !DirectNasBridge.isDirectToken(authToken)) {
            header("Authorization", "Bearer $authToken")
        }
        return this
    }

    suspend fun pingHealth(baseUrl: String, authToken: String = ""): Result<Int> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        val start = System.nanoTime()
        fun elapsed() = ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
        val serverResult: Result<Int> = try {
            val req = Request.Builder().url("$clean/api/nas/health").get().build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) Result.success(elapsed())
                else Result.failure(IllegalStateException("HTTP ${resp.code}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
        if (serverResult.isFailure && DirectNasBridge.isReachable(clean, authToken)) Result.success(elapsed()) else serverResult
    }

    suspend fun loginNas(
        baseUrl: String,
        username: String,
        password: String,
        nasUser: String = "",
        nasPassword: String = ""
    ): Result<NasLoginResult> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (username.isBlank() || password.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Bitte Benutzername und Passwort eingeben."))
        }
        fun direct(): Result<NasLoginResult> =
            DirectLoginResolver.resolve(savedLogin(), clean, username, password, nasUser, nasPassword)
                .fold(
                    onSuccess = { target ->
                        DirectNasBridge.login(target).map { result ->
                            if (clean.isNotBlank()) result else {
                                val scheme = if (target.useTls) "https" else "http"
                                result.copy(directUrl = "$scheme://${target.host}")
                            }
                        }
                    },
                    onFailure = { Result.failure(it) }
                )
        if (clean.isBlank()) return@withContext direct()
        try {
            val payload = JSONObject()
                .put("username", username.trim())
                .put("password", password)
            val req = Request.Builder()
                .url("$clean/api/nas/login")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.code == 400 || resp.code == 404) {
                    return@withContext direct()
                }
                if (!resp.isSuccessful) {
                    val serverError = runCatching { JSONObject(body).optString("error", "") }.getOrDefault("")
                    return@withContext Result.failure(
                        IllegalStateException(serverError.ifBlank { "Anmeldung fehlgeschlagen (HTTP ${resp.code})." })
                    )
                }
                val obj = JSONObject(body)
                val token = obj.optString("token", "").trim()
                if (token.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Server hat keinen gültigen Anmelde-Token geliefert."))
                }
                val userObj = obj.optJSONObject("user")
                val resolvedUser = userObj?.optString("username", username.trim()).orEmpty().ifBlank { username.trim() }
                val displayName = userObj?.optString("displayName", resolvedUser).orEmpty().ifBlank { resolvedUser }
                val role = userObj?.optString("role", "user").orEmpty().ifBlank { "user" }
                Result.success(
                    NasLoginResult(
                        token = token,
                        username = resolvedUser,
                        displayName = displayName,
                        role = role
                    )
                )
            }
        } catch (e: Exception) {
            direct()
        }
    }

    suspend fun fetchCatalog(baseUrl: String, authToken: String = ""): Result<List<EntenMediaItem>> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        if (DirectNasBridge.isDirectToken(authToken)) {
            return@withContext DirectNasBridge.catalog(clean, authToken)
        }
        try {
            val req = Request.Builder()
                .url("$clean/api/nas/catalog")
                .withAuth(authToken)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                val body = resp.body?.string().orEmpty().trim()
                val arr = when {
                    body.startsWith("[") -> JSONArray(body)
                    body.startsWith("{") -> {
                        val root = JSONObject(body)
                        root.optJSONArray("items")
                            ?: root.optJSONArray("catalog")
                            ?: root.optJSONArray("media")
                            ?: JSONArray()
                    }
                    else -> JSONArray()
                }
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val title = obj.optString("title", obj.optString("name", "")).ifBlank { continue }
                        val catRaw = obj.optString("type", obj.optString("category", "movie")).lowercase()
                        val category = when {
                            "series" in catRaw || "serie" in catRaw -> MediaCategory.SERIES
                            "music" in catRaw || "audio" in catRaw -> MediaCategory.MUSIC
                            "image" in catRaw || "photo" in catRaw -> MediaCategory.IMAGE
                            else -> MediaCategory.MOVIE
                        }
                        val fallbackRes = when (category) {
                            MediaCategory.MUSIC -> R.drawable.ec_cover_nas_musik
                            MediaCategory.IMAGE -> R.drawable.ec_cover_nas_bilder
                            MediaCategory.SERIES -> R.drawable.ec_cover_nas_video
                            else -> R.drawable.ec_cover_nas_video
                        }
                        val durationMin = obj.optInt("durationMinutes", obj.optInt("totalDurationMinutes", 0))
                        val watchedMin = obj.optDouble("watchedMinutes", 0.0)
                        val watchedSec = obj.optDouble("watchedSeconds", watchedMin * 60.0)
                        val completed = obj.optBoolean("completed", false)
                        val computedFraction = when {
                            completed -> 1f
                            obj.has("progressFraction") -> obj.optDouble("progressFraction", 0.0).toFloat()
                            durationMin > 0 -> (watchedSec / (durationMin * 60.0)).toFloat()
                            else -> 0f
                        }.coerceIn(0f, 1f)
                        add(
                            EntenMediaItem(
                                id = obj.optString("id", "nas-$i"),
                                title = title,
                                subtitle = obj.optString("subtitle", obj.optString("year", "")),
                                description = obj.optString("overview", obj.optString("description", "")),
                                category = category,
                                year = obj.optInt("year", 2025),
                                genre = obj.optString("genre", "NAS"),
                                rating = obj.optDouble("rating", 0.0).toFloat(),
                                durationMinutes = durationMin,
                                progressFraction = computedFraction,
                                streamUrl = obj.optString("streamUrl", "").takeIf { it.isNotBlank() }?.let {
                                    if (it.startsWith("http")) it else "$clean$it"
                                },
                                imageUrl = obj.optString("posterUrl", obj.optString("coverUrl", "")).takeIf { it.isNotBlank() }?.let {
                                    if (it.startsWith("http")) it else "$clean$it"
                                },
                                posterRes = fallbackRes,
                                backdropRes = fallbackRes,
                                isDemoPreview = false
                            )
                        )
                    }
                }
                Result.success(items)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchCalendar(baseUrl: String, authToken: String): Result<List<CalendarEntry>> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val req = Request.Builder()
                .url("$clean/api/nas/calendar")
                .withAuth(authToken)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("releases") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val id = o.optString("id", "cal-$i")
                        val title = o.optString("title", o.optString("seriesTitle", "")).ifBlank { continue }
                        val season = o.optInt("season", 0)
                        val episode = o.optInt("episode", o.optInt("episodeNumber", 0))
                        val epLabel = when {
                            season > 0 && episode > 0 -> "Staffel $season • Folge $episode"
                            season > 0 -> "Staffel $season"
                            else -> o.optString("episodeTitle", o.optString("info", ""))
                        }
                        val fav = o.optJSONObject("favorite")?.optBoolean("isFavorite", false) == true
                        val posterRaw = o.optString("posterUrl", o.optString("coverUrl", "")).takeIf { it.isNotBlank() }?.let {
                            if (it.startsWith("http")) it else "$clean$it"
                        }
                        add(
                            CalendarEntry(
                                id = id,
                                title = title,
                                episode = epLabel.ifBlank { "Angekündigt" },
                                dateLabel = o.optString("releaseDate", o.optString("airDate", "—")),
                                provider = o.optString("provider", "—"),
                                isFavorite = fav,
                                synopsis = o.optString("synopsis", o.optString("description", "")),
                                isAvailableNow = o.optBoolean("isAvailableNow", false),
                                fsk = o.optInt("fsk", 0),
                                posterUrl = posterRaw,
                                isManual = o.optBoolean("isManual", false) || o.optString("source", "").equals("manual", true) || id.startsWith("manual-")
                            )
                        )
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleCalendarFavorite(
        baseUrl: String,
        authToken: String,
        releaseId: String,
        favorite: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val payload = JSONObject()
                .put("releaseId", releaseId)
                .put("favorite", favorite)
            val req = Request.Builder()
                .url("$clean/api/nas/calendar/favorite")
                .withAuth(authToken)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchFilmStarts(baseUrl: String, authToken: String): Result<List<FilmStartEntry>> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val req = Request.Builder()
                .url("$clean/api/nas/filmstarts")
                .withAuth(authToken)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("releases") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val title = o.optString("title", "").ifBlank { continue }
                        val fav = o.optJSONObject("favorite")?.optBoolean("isFavorite", false) == true
                        val posterRaw = o.optString("posterUrl", o.optString("coverUrl", "")).takeIf { it.isNotBlank() }?.let {
                            if (it.startsWith("http")) it else "$clean$it"
                        }
                        add(
                            FilmStartEntry(
                                id = o.optString("id", "fs-$i"),
                                title = title,
                                releaseDate = o.optString("releaseDate", "—"),
                                genre = o.optString("genre", "Film"),
                                fsk = if (o.has("fsk")) o.optString("fsk", "—") else "—",
                                summary = o.optString("synopsis", ""),
                                posterRes = R.drawable.ec_missing_media_cover,
                                posterUrl = posterRaw,
                                channel = o.optString("channel", ""),
                                provider = o.optString("providerOrDistributor", ""),
                                isFavorite = fav,
                                isReleasedNow = o.optBoolean("isReleasedNow", false)
                            )
                        )
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleFilmStartFavorite(
        baseUrl: String,
        authToken: String,
        filmId: String,
        favorite: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val payload = JSONObject()
                .put("filmId", filmId)
                .put("favorite", favorite)
            val req = Request.Builder()
                .url("$clean/api/nas/filmstarts/favorite")
                .withAuth(authToken)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchSmartHome(baseUrl: String, authToken: String): Result<SmartHomeSnapshot> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val req = Request.Builder()
                .url("$clean/api/nas/smarthome")
                .withAuth(authToken)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                val root = JSONObject(resp.body?.string().orEmpty())
                val cfg = root.optJSONObject("config") ?: JSONObject()
                val rs = root.optJSONObject("remoteState") ?: JSONObject()
                val logsArr = root.optJSONArray("recentLogs") ?: JSONArray()
                val logs = buildList {
                    for (i in 0 until logsArr.length()) {
                        val l = logsArr.optJSONObject(i) ?: continue
                        add(
                            SmartHomeLogEntry(
                                id = l.optString("id", "log-$i"),
                                action = l.optString("action", ""),
                                source = l.optString("source", ""),
                                message = l.optString("message", l.optString("summary", "")),
                                timestamp = l.optString("timestamp", l.optString("createdAt", ""))
                            )
                        )
                    }
                }
                Result.success(
                    SmartHomeSnapshot(
                        googleHomeEnabled = cfg.optBoolean("googleHomeEnabled", false),
                        alexaEnabled = cfg.optBoolean("alexaEnabled", false),
                        deviceName = cfg.optString("deviceName", ""),
                        roomName = cfg.optString("roomName", ""),
                        alexaInvocationName = cfg.optString("alexaInvocationName", ""),
                        hasWebhookToken = cfg.optBoolean("hasWebhookToken", false),
                        webhookTokenPreview = cfg.optString("webhookTokenPreview", ""),
                        powerOn = rs.optBoolean("powerOn", false),
                        activeTitle = rs.optString("activeTitle", rs.optString("title", "")),
                        volume = rs.optInt("volume", 50).coerceIn(0, 100),
                        muted = rs.optBoolean("muted", false),
                        playbackRate = rs.optDouble("playbackRate", 1.0).toFloat(),
                        isPlaying = rs.optBoolean("isPlaying", false),
                        recentLogs = logs
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendSmartHomeCommand(
        baseUrl: String,
        authToken: String,
        action: String,
        volume: Int? = null,
        muted: Boolean? = null,
        playbackRate: Float? = null,
        powerOn: Boolean? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val payload = JSONObject()
                .put("source", "android-tv")
                .put("action", action)
                .apply {
                    volume?.let { put("volume", it.coerceIn(0, 100)) }
                    muted?.let { put("muted", it) }
                    playbackRate?.let { put("playbackRate", it.toDouble()) }
                    powerOn?.let { put("powerOn", it) }
                }
            val req = Request.Builder()
                .url("$clean/api/nas/smarthome/command")
                .withAuth(authToken)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchNotifications(baseUrl: String, authToken: String): Result<List<NotificationItem>> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val req = Request.Builder()
                .url("$clean/api/nas/notifications")
                .withAuth(authToken)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                val root = JSONObject(resp.body?.string().orEmpty())
                val arr = root.optJSONArray("alerts") ?: JSONArray()
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val a = arr.optJSONObject(i) ?: continue
                        add(
                            NotificationItem(
                                id = a.optString("id", "notif-$i"),
                                title = a.optString("seriesTitle", a.optString("title", "Hinweis")),
                                body = a.optString("info", a.optString("message", "")),
                                type = a.optString("provider", a.optString("type", "general")),
                                timestampLabel = a.optString("releaseDate", a.optString("createdAt", "")),
                                isRead = a.optBoolean("read", false) || a.optBoolean("isRead", false)
                            )
                        )
                    }
                }
                Result.success(list)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(baseUrl: String, authToken: String): Result<Unit> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val req = Request.Builder()
                .url("$clean/api/nas/notifications/read")
                .withAuth(authToken)
                .post("{}".toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchStatistics(baseUrl: String, authToken: String): Result<StatisticsSnapshot> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val req = Request.Builder()
                .url("$clean/api/nas/statistics")
                .withAuth(authToken)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                val root = JSONObject(resp.body?.string().orEmpty())
                val genresArr = root.optJSONArray("genres") ?: root.optJSONArray("topGenres") ?: JSONArray()
                val genres = buildList {
                    for (i in 0 until genresArr.length()) {
                        val g = genresArr.optJSONObject(i) ?: continue
                        val name = g.optString("genre", g.optString("name", "")).ifBlank { continue }
                        add(
                            GenreStatEntry(
                                genre = name,
                                minutes = g.optInt("minutes", g.optInt("totalMinutes", 0)),
                                count = g.optInt("count", g.optInt("titles", 0))
                            )
                        )
                    }
                }
                val summary = root.optJSONObject("summary") ?: root
                Result.success(
                    StatisticsSnapshot(
                        totalMinutes = summary.optInt("totalMinutes", root.optInt("totalMinutes", 0)),
                        weekMinutes = summary.optInt("weekMinutes", root.optInt("weekMinutes", 0)),
                        monthMinutes = summary.optInt("monthMinutes", root.optInt("monthMinutes", 0)),
                        yearMinutes = summary.optInt("yearMinutes", root.optInt("yearMinutes", 0)),
                        moviesWatched = summary.optInt("moviesWatched", root.optInt("moviesCount", 0)),
                        seriesWatched = summary.optInt("seriesWatched", root.optInt("seriesCount", 0)),
                        episodesWatched = summary.optInt("episodesWatched", root.optInt("episodesCount", 0)),
                        topGenres = genres,
                        lastUpdatedIso = root.optString("generatedAt", "")
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Sendet Admin-Broadcast über die echte EntenCenter2-Schnittstelle
     * `POST /api/nas/admin/notifications` (erfordert Admin-Bearer-Token).
     */
    suspend fun sendAdminBroadcast(
        baseUrl: String,
        authToken: String,
        type: String,
        title: String,
        message: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        val mappedType = when (type.lowercase()) {
            "wartung" -> "maintenance"
            "neue inhalte" -> "new_content"
            else -> "general"
        }
        try {
            val payload = JSONObject()
                .put("messageType", mappedType)
                .put("title", title.trim())
                .put("message", message.trim())
            val req = Request.Builder()
                .url("$clean/api/nas/admin/notifications")
                .withAuth(authToken)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val serverErr = runCatching { JSONObject(body).optString("error", "") }.getOrDefault("")
                    return@withContext Result.failure(
                        IllegalStateException(serverErr.ifBlank { "HTTP ${resp.code}" })
                    )
                }
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendHandover(
        baseUrl: String,
        mediaId: String,
        title: String,
        positionSec: Long
    ): Result<String> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Kein NAS-Server verbunden."))
        try {
            val payload = JSONObject()
                .put("mediaId", mediaId)
                .put("title", title)
                .put("positionSec", positionSec)
                .put("source", "android-tv-native")
            val req = Request.Builder()
                .url("$clean/api/nas/handover")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                Result.success("Wiedergabe-Übergabe für '$title' (${positionSec}s) an NAS gesendet.")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createWatchTogetherRoom(
        baseUrl: String,
        mediaId: String,
        title: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Kein NAS-Server verbunden."))
        try {
            val payload = JSONObject()
                .put("mediaId", mediaId)
                .put("title", title)
                .put("hostDevice", "android-tv-native")
            val req = Request.Builder()
                .url("$clean/api/nas/watch-together/rooms")
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                val code = runCatching { JSONObject(body).optString("code", JSONObject(body).optString("roomId", "")) }
                    .getOrDefault("")
                Result.success(if (code.isNotBlank()) "Raum aktiv: $code" else "Watch-Together-Raum auf NAS erstellt.")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncWatchState(
        baseUrl: String,
        authToken: String,
        mediaId: String,
        watchedMinutes: Int,
        watchedSeconds: Long,
        positionUpdatedAtMs: Long,
        completed: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val payload = JSONObject()
                .put("mediaId", mediaId)
                .put("watchedMinutes", watchedMinutes.coerceAtLeast(0))
                .put("watchedSeconds", watchedSeconds.coerceAtLeast(0L))
                .put("positionUpdatedAtMs", positionUpdatedAtMs)
                .put("incrementEpisode", false)
                .put("completed", completed)
            val req = Request.Builder()
                .url("$clean/api/nas/watch-state")
                .withAuth(authToken)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun normalizeBaseUrl(raw: String): String =
        raw.trim().trimEnd('/').let {
            if (it.isEmpty()) ""
            else if (it.startsWith("http://") || it.startsWith("https://")) it
            else "http://$it"
        }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
