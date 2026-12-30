package com.example.data

import android.util.Base64
import com.example.R
import de.entencenter.app.FritzBoxSessionHelper
import de.entencenter.app.LocalMediaProxyServer
import org.json.JSONObject

/**
 * Direktanmeldung an FRITZ!Box / FRITZ!NAS ohne EntenCenter-Server (nur TV-Oberfläche).
 * Die Zugangsdaten stecken im "Token", den die App verschlüsselt im Keystore speichert.
 */
object DirectNasBridge {
    private const val PREFIX = "direct:"
    private const val PER_PROXY = 2000
    private const val MAX_FILES = 10000

    private val proxies = mutableListOf<LocalMediaProxyServer>()
    private var cacheKey = ""
    private var cache: List<EntenMediaItem> = emptyList()

    fun isDirectToken(token: String): Boolean = token.startsWith(PREFIX)

    private fun hostOf(url: String): String = DirectLoginResolver.hostOf(url)

    private fun secretOf(token: String): JSONObject =
        JSONObject(String(Base64.decode(token.removePrefix(PREFIX), Base64.NO_WRAP), Charsets.UTF_8))

    fun isReachable(url: String, token: String = ""): Boolean = runCatching {
        val stored = if (isDirectToken(token)) secretOf(token).optString("h") else ""
        FritzBoxSessionHelper.probeLoginSid(stored.ifBlank { hostOf(url) }) != null
    }.getOrDefault(false)

    fun login(target: DirectTarget): Result<NasLoginResult> = runCatching {
        val request = JSONObject()
            .put("host", target.host)
            .put("port", target.port)
            .put("useTls", target.useTls)
            .put("username", target.nasUser)
            .put("password", target.nasPassword)
        val auth = JSONObject(FritzBoxSessionHelper.authenticateAndReuseSid(request.toString(), true))
        if (!auth.optBoolean("ok", false)) {
            throw IllegalStateException(auth.optString("error", "Direkte NAS-Anmeldung fehlgeschlagen."))
        }
        val user = auth.optString("selectedUser", "")
            .takeIf { it.isNotBlank() && it != "null" } ?: target.nasUser
        val secret = JSONObject()
            .put("u", user)
            .put("p", target.nasPassword)
            .put("h", target.host)
            .put("port", target.port)
            .put("tls", target.useTls)
            .toString()
        val token = PREFIX + Base64.encodeToString(secret.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        synchronized(this) { cacheKey = "" }
        NasLoginResult(
            token = token,
            username = target.username,
            displayName = target.displayName,
            role = target.role
        )
    }

    @Synchronized
    fun catalog(url: String, token: String): Result<List<EntenMediaItem>> = runCatching {
        val secret = secretOf(token)
        val host = secret.optString("h").ifBlank { hostOf(url) }
        val key = "$host|$token"
        if (key == cacheKey) return@runCatching cache

        val user = secret.getString("u")
        val password = secret.getString("p")
        val useTls = secret.optBoolean("tls", false)
        val nasPort = secret.optInt("port", if (useTls) 443 else 80)
        val request = JSONObject()
            .put("host", host)
            .put("port", nasPort)
            .put("useTls", useTls)
            .put("username", user)
            .put("password", password)
            .put("maxFiles", MAX_FILES)
        val scan = JSONObject(FritzBoxSessionHelper.scanFritzNasFoldersForMediaJson(request.toString()))
        if (!scan.optBoolean("ok", false)) {
            throw IllegalStateException(scan.optString("error", "NAS-Ordner nicht lesbar."))
        }
        val files = scan.getJSONArray("files")
        var registered = 0
        val items = buildList {
            for (i in 0 until files.length()) {
                val file = files.optJSONObject(i) ?: continue
                val category = when (file.optString("inferredKind")) {
                    "movie", "video" -> MediaCategory.MOVIE
                    "series" -> MediaCategory.SERIES
                    "music" -> MediaCategory.MUSIC
                    "image" -> MediaCategory.IMAGE
                    else -> continue
                }
                val path = file.optString("path")
                if (registered % PER_PROXY == 0 && registered / PER_PROXY >= proxies.size) {
                    proxies.add(LocalMediaProxyServer())
                }
                val stream = JSONObject(
                    proxies[registered / PER_PROXY].registerStreamUrl(
                        JSONObject()
                            .put("protocol", "fritz_upnp")
                            .put("host", host)
                            .put("port", nasPort)
                            .put("useTls", useTls)
                            .put("shareOrPath", "FRITZ.NAS")
                            .put("isFritzBox", true)
                            .put("username", user)
                            .put("password", password)
                            .put("targetPath", path)
                            .toString(),
                        true,
                        null
                    )
                ).optString("url", "")
                if (stream.isBlank()) continue
                registered++
                val cover = when (category) {
                    MediaCategory.MUSIC -> R.drawable.ec_cover_nas_musik
                    MediaCategory.IMAGE -> R.drawable.ec_cover_nas_bilder
                    else -> R.drawable.ec_cover_nas_video
                }
                add(
                    EntenMediaItem(
                        id = "direct-$path",
                        title = file.optString("name").substringBeforeLast('.'),
                        subtitle = file.optString("dirPath"),
                        description = path,
                        category = category,
                        year = 2025,
                        genre = "NAS",
                        rating = 0f,
                        durationMinutes = 0,
                        streamUrl = stream,
                        imageUrl = if (category == MediaCategory.IMAGE) stream else null,
                        posterRes = cover,
                        backdropRes = cover,
                        isDemoPreview = false
                    )
                )
            }
        }
        cache = items
        cacheKey = key
        items
    }
}
