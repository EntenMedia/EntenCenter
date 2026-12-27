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

/**
 * Echter HTTP-Client für die bestehenden EntenCenter2-Schnittstellen (/api/nas/...).
 * Respektiert das bestehende data/marcente-nas JSON-Schema und löscht beim Speichern
 * keine unbekannten Felder.
 */
class NasApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    suspend fun pingHealth(baseUrl: String): Result<Int> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val start = System.nanoTime()
            val req = Request.Builder().url("$clean/api/nas/health").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                }
                val ms = ((System.nanoTime() - start) / 1_000_000L).toInt().coerceAtLeast(1)
                Result.success(ms)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchCatalog(baseUrl: String, authToken: String = ""): Result<List<EntenMediaItem>> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val reqBuilder = Request.Builder().url("$clean/api/nas/catalog").get()
            if (authToken.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer $authToken")
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                val body = resp.body?.string().orEmpty()
                val arr = JSONArray(body)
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
                            MediaCategory.SERIES -> R.drawable.ec_poster_dark_matter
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
                                imageUrl = obj.optString("posterUrl", "").takeIf { it.isNotBlank() }?.let {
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

    /**
     * Sendet Admin-Broadcast über die vorhandene Schnittstelle. Unbekannte Felder
     * im Server-JSON bleiben serverseitig erhalten.
     */
    suspend fun sendAdminBroadcast(
        baseUrl: String,
        type: String,
        title: String,
        message: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val clean = normalizeBaseUrl(baseUrl)
        if (clean.isBlank()) return@withContext Result.failure(IllegalArgumentException("Keine NAS-URL gesetzt."))
        try {
            val payload = JSONObject()
                .put("type", type)
                .put("title", title)
                .put("message", message)
            val req = Request.Builder()
                .url("$clean/api/nas/notifications/broadcast")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Sendet eine Weiterführen-Anfrage (Handover) an den konfigurierten Heim-NAS-Server.
     */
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
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                Result.success("Wiedergabe-Übergabe für '$title' (${positionSec}s) an NAS gesendet.")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Erstellt einen Watch-Together-Raum über den bestehenden Heim-NAS-Server.
     */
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
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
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

    /**
     * Synchronisiert den Wiedergabefortschritt exakt im Format von EntenCenter2
     * (POST /api/nas/watch-state), sodass server.ts ihn per WebSocket sofort an
     * Smartphone & Tablet weiterleitet.
     */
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
            val reqBuilder = Request.Builder()
                .url("$clean/api/nas/watch-state")
                .post(payload.toString().toRequestBody("application/json".toMediaType()))
            if (authToken.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer $authToken")
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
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
}
