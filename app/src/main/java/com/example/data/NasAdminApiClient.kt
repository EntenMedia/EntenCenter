package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Modulare Erweiterung des NAS-Clients für:
 * - Erweiterte Serienkalender-Aktionen (Internet-Refresh, Online-Suche, Manuell hinzufügen/löschen)
 * - Erweiterte Smart-Home-Admin-Aktionen (Konfiguration, Token anzeigen/rotieren)
 * - Alle 10 weiteren Admin-Bereiche aus EntenCenter2 (`server.ts`)
 */
class NasAdminApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private fun Request.Builder.withAuth(authToken: String): Request.Builder {
        if (authToken.isNotBlank()) header("Authorization", "Bearer $authToken")
        return this
    }

    private fun normalizeBaseUrl(raw: String): String =
        raw.trim().trimEnd('/').let {
            when {
                it.isEmpty() -> ""
                it.startsWith("http://") || it.startsWith("https://") -> it
                else -> "http://$it"
            }
        }

    private fun extractError(code: Int, body: String): String {
        val serverMsg = runCatching { JSONObject(body).optString("error", "") }.getOrDefault("")
        return serverMsg.ifBlank { "HTTP $code" }
    }

    private suspend fun executeJson(
        baseUrl: String,
        authToken: String,
        method: String,
        path: String,
        jsonBody: JSONObject? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val bodyReq = (jsonBody ?: JSONObject()).toString().toRequestBody(JSON_MEDIA_TYPE)
            val builder = Request.Builder()
                .url("$clean$path")
                .withAuth(authToken)
            when (method.uppercase()) {
                "GET" -> builder.get()
                "POST" -> builder.post(bodyReq)
                "PUT" -> builder.put(bodyReq)
                "PATCH" -> builder.patch(bodyReq)
                "DELETE" -> if (jsonBody != null) builder.delete(bodyReq) else builder.delete()
                else -> builder.get()
            }
            client.newCall(builder.build()).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException(extractError(resp.code, text)))
                }
                Result.success(text)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Kalender-Erweiterungen ---
    suspend fun refreshCalendarInternet(baseUrl: String, authToken: String): Result<Unit> =
        executeJson(baseUrl, authToken, "POST", "/api/nas/calendar/refresh").map { Unit }

    suspend fun searchCalendarSeries(
        baseUrl: String,
        authToken: String,
        query: String
    ): Result<List<CalendarSearchCandidate>> = executeJson(
        baseUrl,
        authToken,
        "POST",
        "/api/nas/calendar/search-series",
        JSONObject().put("query", query.trim())
    ).map { body ->
        val clean = normalizeBaseUrl(baseUrl)
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return@map emptyList()
        val arr = root.optJSONArray("candidates") ?: JSONArray()
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title", "").ifBlank { continue }
                val posterRaw = o.optString("coverUrl", o.optString("posterUrl", "")).takeIf { it.isNotBlank() }?.let {
                    if (it.startsWith("http")) it else "$clean$it"
                }
                add(
                    CalendarSearchCandidate(
                        title = title,
                        year = o.optString("year", if (o.optInt("year", 0) > 0) "${o.optInt("year")}" else ""),
                        provider = o.optString("provider", ""),
                        genre = o.optString("genre", ""),
                        synopsis = o.optString("synopsis", ""),
                        posterUrl = posterRaw,
                        sourceLabel = o.optString("sourceLabel", "")
                    )
                )
            }
        }
    }

    suspend fun addManualCalendarSeries(
        baseUrl: String,
        authToken: String,
        title: String,
        season: Int?,
        episode: Int?,
        releaseDate: String,
        provider: String,
        genre: String,
        synopsis: String,
        pinAsFavorite: Boolean
    ): Result<Unit> {
        val payload = JSONObject()
            .put("title", title.trim())
            .put("pinAsFavorite", pinAsFavorite)
        season?.takeIf { it > 0 }?.let { payload.put("season", it) }
        episode?.takeIf { it > 0 }?.let { payload.put("episode", it) }
        if (releaseDate.isNotBlank()) payload.put("releaseDate", releaseDate.trim())
        if (provider.isNotBlank()) payload.put("provider", provider.trim())
        if (genre.isNotBlank()) payload.put("genre", genre.trim())
        if (synopsis.isNotBlank()) payload.put("synopsis", synopsis.trim())
        return executeJson(baseUrl, authToken, "POST", "/api/nas/calendar/manual-series", payload).map { Unit }
    }

    suspend fun deleteManualCalendarSeries(baseUrl: String, authToken: String, id: String): Result<Unit> {
        val encoded = URLEncoder.encode(id, "UTF-8")
        return executeJson(baseUrl, authToken, "DELETE", "/api/nas/calendar/manual-series/$encoded").map { Unit }
    }

    // --- Smart-Home-Admin-Erweiterungen ---
    suspend fun updateSmartHomeConfig(
        baseUrl: String,
        authToken: String,
        googleHomeEnabled: Boolean,
        alexaEnabled: Boolean,
        deviceName: String,
        roomName: String,
        alexaInvocationName: String
    ): Result<Unit> = executeJson(
        baseUrl,
        authToken,
        "PUT",
        "/api/nas/smarthome/config",
        JSONObject()
            .put("googleHomeEnabled", googleHomeEnabled)
            .put("alexaEnabled", alexaEnabled)
            .put("deviceName", deviceName.trim())
            .put("roomName", roomName.trim())
            .put("alexaInvocationName", alexaInvocationName.trim())
    ).map { Unit }

    suspend fun fetchSmartHomeToken(baseUrl: String, authToken: String): Result<String> =
        executeJson(baseUrl, authToken, "GET", "/api/nas/smarthome/token").map { body ->
            JSONObject(body).optString("webhookToken", "")
        }

    suspend fun rotateSmartHomeToken(baseUrl: String, authToken: String): Result<String> =
        executeJson(baseUrl, authToken, "POST", "/api/nas/smarthome/rotate-token").map { body ->
            JSONObject(body).optString("webhookToken", "")
        }

    // --- Admin: Fehlermeldungen ---
    suspend fun fetchErrorReports(baseUrl: String, authToken: String): Result<List<AdminErrorReport>> =
        executeJson(baseUrl, authToken, "GET", "/api/nas/admin/error-reports").map { body ->
            val arr = runCatching { JSONObject(body).optJSONArray("reports") }.getOrNull() ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        AdminErrorReport(
                            id = o.optString("id", "err-$i"),
                            title = o.optString("mediaTitle", o.optString("title", "Fehlermeldung")),
                            message = o.optString("message", o.optString("reason", "")),
                            status = o.optString("status", "open"),
                            reporter = o.optString("reportedBy", o.optString("username", "")),
                            createdAt = o.optString("createdAt", "")
                        )
                    )
                }
            }
        }

    suspend fun updateErrorReportStatus(
        baseUrl: String,
        authToken: String,
        id: String,
        status: String
    ): Result<Unit> {
        val enc = URLEncoder.encode(id, "UTF-8")
        return executeJson(
            baseUrl, authToken, "PATCH", "/api/nas/admin/error-reports/$enc",
            JSONObject().put("status", status)
        ).map { Unit }
    }

    suspend fun deleteErrorReport(baseUrl: String, authToken: String, id: String): Result<Unit> {
        val enc = URLEncoder.encode(id, "UTF-8")
        return executeJson(baseUrl, authToken, "DELETE", "/api/nas/admin/error-reports/$enc").map { Unit }
    }

    // --- Admin: Enten-Assistent Avatar ---
    suspend fun updateAssistantAvatar(baseUrl: String, authToken: String, dataUrlOrNull: String?): Result<Unit> =
        executeJson(
            baseUrl,
            authToken,
            "PUT",
            "/api/nas/admin/assistant-avatar",
            JSONObject().apply {
                if (dataUrlOrNull.isNullOrBlank()) put("avatarUrl", JSONObject.NULL)
                else put("avatarUrl", dataUrlOrNull.trim())
            }
        ).map { Unit }

    // --- Admin: NAS-Inhalte & Bibliothek ---
    suspend fun fetchAdminLibrary(baseUrl: String, authToken: String): Result<List<AdminLibraryItem>> =
        executeJson(baseUrl, authToken, "GET", "/api/nas/admin/library").map { body ->
            val arr = when {
                body.trim().startsWith("[") -> runCatching { JSONArray(body) }.getOrNull()
                else -> runCatching {
                    val r = JSONObject(body)
                    r.optJSONArray("items") ?: r.optJSONArray("catalog")
                }.getOrNull()
            } ?: JSONArray()
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        AdminLibraryItem(
                            id = o.optString("id", "lib-$i"),
                            title = o.optString("title", "Ohne Titel"),
                            kind = o.optString("kind", o.optString("type", "movie")),
                            genre = o.optString("genre", ""),
                            year = o.optInt("year", 2025),
                            fsk = o.optInt("fsk", 0),
                            synopsis = o.optString("synopsis", o.optString("overview", "")),
                            nasPath = o.optString("nasPath", "")
                        )
                    )
                }
            }
        }

    suspend fun updateAdminLibraryItem(
        baseUrl: String,
        authToken: String,
        item: AdminLibraryItem
    ): Result<Unit> {
        val enc = URLEncoder.encode(item.id, "UTF-8")
        return executeJson(
            baseUrl,
            authToken,
            "PUT",
            "/api/nas/admin/library/$enc",
            JSONObject()
                .put("title", item.title.trim())
                .put("kind", item.kind.trim())
                .put("genre", item.genre.trim())
                .put("year", item.year)
                .put("fsk", item.fsk)
                .put("synopsis", item.synopsis.trim())
                .put("nasPath", item.nasPath.trim())
        ).map { Unit }
    }

    suspend fun deleteAdminLibraryItem(baseUrl: String, authToken: String, id: String): Result<Unit> {
        val enc = URLEncoder.encode(id, "UTF-8")
        return executeJson(baseUrl, authToken, "DELETE", "/api/nas/admin/library/$enc").map { Unit }
    }

    // --- Admin: Profile & FSK ---
    suspend fun createAdminProfile(
        baseUrl: String,
        authToken: String,
        username: String,
        displayName: String,
        password: String,
        role: String,
        fskLimit: Int
    ): Result<Unit> = executeJson(
        baseUrl,
        authToken,
        "POST",
        "/api/nas/admin/profiles",
        JSONObject()
            .put("username", username.trim())
            .put("displayName", displayName.trim().ifBlank { username.trim() })
            .put("password", password)
            .put("role", if (role == "admin") "admin" else "family")
            .put("fskLimit", fskLimit)
    ).map { Unit }

    // --- Generische JSON-Helfer für Konfigurationsbereiche (verlieren keine unbekannten Felder) ---
    suspend fun getJson(baseUrl: String, authToken: String, path: String): Result<JSONObject> =
        executeJson(baseUrl, authToken, "GET", path).map { body ->
            runCatching { JSONObject(body) }.getOrElse { JSONObject().put("raw", body) }
        }

    suspend fun putJson(baseUrl: String, authToken: String, path: String, payload: JSONObject): Result<JSONObject> =
        executeJson(baseUrl, authToken, "PUT", path, payload).map { body ->
            runCatching { JSONObject(body) }.getOrElse { JSONObject().put("raw", body) }
        }

    suspend fun postJson(baseUrl: String, authToken: String, path: String, payload: JSONObject = JSONObject()): Result<JSONObject> =
        executeJson(baseUrl, authToken, "POST", path, payload).map { body ->
            runCatching { JSONObject(body) }.getOrElse { JSONObject().put("raw", body) }
        }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}
