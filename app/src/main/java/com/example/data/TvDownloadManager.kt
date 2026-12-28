package com.example.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Nativer Offline-Download-Manager für Android TV.
 * Speichert Medien im App-eigenen Download-Verzeichnis (keine breiten Speicherberechtigungen nötig),
 * persistiert den Download-Index als JSON und unterstützt Fortschritt, Abbruch, Löschen & Offline-Wiedergabe.
 */
class TvDownloadManager(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val activeCalls = ConcurrentHashMap<String, Call>()

    private fun downloadsDir(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
        val dir = File(base, "enten_offline")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun manifestFile(): File = File(downloadsDir(), "downloads_manifest.json")

    fun loadSavedDownloads(): List<DownloadEntry> {
        val file = manifestFile()
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val localPath = o.optString("localPath", "")
                    val localFile = localPath.takeIf { it.isNotBlank() }?.let(::File)
                    val status = o.optString("status", "Bereit")
                    val effectiveStatus = if (status == "Heruntergeladen" && (localFile == null || !localFile.exists())) {
                        "Datei fehlt"
                    } else if (status == "Lädt...") {
                        "Abgebrochen"
                    } else status
                    add(
                        DownloadEntry(
                            id = o.optString("id", "dl-$i"),
                            title = o.optString("title", "Medium"),
                            sizeLabel = o.optString("sizeLabel", "—"),
                            progress = if (effectiveStatus == "Heruntergeladen") 1f else o.optDouble("progress", 0.0).toFloat(),
                            status = effectiveStatus,
                            mediaId = o.optString("mediaId", ""),
                            streamUrl = o.optString("streamUrl", ""),
                            localPath = localPath,
                            bytesDownloaded = o.optLong("bytesDownloaded", 0L),
                            totalBytes = o.optLong("totalBytes", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveManifest(entries: List<DownloadEntry>) {
        runCatching {
            val arr = JSONArray()
            entries.forEach { e ->
                arr.put(
                    JSONObject()
                        .put("id", e.id)
                        .put("title", e.title)
                        .put("sizeLabel", e.sizeLabel)
                        .put("progress", e.progress.toDouble())
                        .put("status", e.status)
                        .put("mediaId", e.mediaId)
                        .put("streamUrl", e.streamUrl)
                        .put("localPath", e.localPath)
                        .put("bytesDownloaded", e.bytesDownloaded)
                        .put("totalBytes", e.totalBytes)
                )
            }
            manifestFile().writeText(arr.toString())
        }
    }

    suspend fun downloadMedia(
        entryId: String,
        title: String,
        url: String,
        authToken: String,
        onProgress: (bytesRead: Long, totalBytes: Long, progress: Float, sizeLabel: String) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val safeName = title.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9._-]"), "_")
            .take(48)
            .ifBlank { "media" }
        val ext = guessExtension(url)
        val outFile = File(downloadsDir(), "${safeName}_${entryId.takeLast(6)}.$ext")
        val tmpFile = File(downloadsDir(), "${outFile.name}.part")

        val reqBuilder = Request.Builder().url(url).get()
        if (authToken.isNotBlank()) reqBuilder.header("Authorization", "Bearer $authToken")
        val call = client.newCall(reqBuilder.build())
        activeCalls[entryId] = call

        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("HTTP ${resp.code}"))
                }
                val body = resp.body ?: return@withContext Result.failure(IllegalStateException("Leere Server-Antwort."))
                val total = body.contentLength()
                var readTotal = 0L
                var lastEmitMs = 0L
                val buf = ByteArray(16 * 1024)
                body.byteStream().use { input ->
                    FileOutputStream(tmpFile).use { output ->
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            readTotal += n
                            val now = System.currentTimeMillis()
                            if (now - lastEmitMs >= 200L) {
                                lastEmitMs = now
                                val progress = if (total > 0L) (readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                onProgress(readTotal, total, progress, formatBytesLabel(readTotal, total))
                            }
                        }
                    }
                }
                if (outFile.exists()) outFile.delete()
                tmpFile.renameTo(outFile)
                onProgress(readTotal, readTotal, 1f, formatBytes(readTotal))
                Result.success(outFile)
            }
        } catch (e: Exception) {
            if (tmpFile.exists()) tmpFile.delete()
            Result.failure(e)
        } finally {
            activeCalls.remove(entryId)
        }
    }

    fun cancel(entryId: String) {
        activeCalls.remove(entryId)?.cancel()
    }

    fun deleteFile(localPath: String) {
        if (localPath.isBlank()) return
        runCatching { File(localPath).delete() }
    }

    fun toPlaybackUri(localPath: String): String? {
        val f = File(localPath)
        return if (localPath.isNotBlank() && f.exists()) Uri.fromFile(f).toString() else null
    }

    private fun guessExtension(url: String): String {
        val clean = url.substringBefore('?').substringBefore('#').lowercase(Locale.US)
        return when {
            clean.endsWith(".mkv") -> "mkv"
            clean.endsWith(".mp3") -> "mp3"
            clean.endsWith(".flac") -> "flac"
            clean.endsWith(".webm") -> "webm"
            clean.endsWith(".m4a") -> "m4a"
            else -> "mp4"
        }
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb >= 1024.0) String.format(Locale.GERMANY, "%.2f GB", mb / 1024.0)
            else String.format(Locale.GERMANY, "%.1f MB", mb)
        }

        private fun formatBytesLabel(read: Long, total: Long): String =
            if (total > 0L) "${formatBytes(read)} / ${formatBytes(total)}" else formatBytes(read)
    }
}
