package com.example.data

import org.json.JSONObject

/** Von der alten App gespeicherte Anmeldedaten (liegen nach dem Update weiter auf dem Gerät). */
data class SavedLoginData(
    val profileJson: String = "",
    val vaultJson: String = "",
    val bufferJson: String = ""
)

data class DirectTarget(
    val host: String,
    val port: Int,
    val useTls: Boolean,
    val nasUser: String,
    val nasPassword: String,
    val username: String,
    val displayName: String,
    val role: String
)

/**
 * Wählt für die Direktanmeldung ohne Server Adresse und NAS-Zugang aus, wie EntenCenter2:
 * App-Benutzer und NAS-Zugang sind getrennt, gespeicherte NAS-Daten werden weiterverwendet.
 */
object DirectLoginResolver {
    private const val SECRET_KEY = "__saved_nas_profile__:secret"
    private const val FRITZ_KEY = "__saved_nas_profile__:fritz"
    private const val WRONG_LOGIN = "Benutzername oder Passwort ist ungültig."

    fun resolve(
        saved: SavedLoginData,
        url: String,
        appUser: String,
        appPassword: String,
        nasUser: String = "",
        nasPassword: String = ""
    ): Result<DirectTarget> = runCatching {
        val cleanUser = appUser.trim()
        val profile = parse(saved.profileJson)
        val buffer = parse(saved.bufferJson)
        val secrets = parse(saved.vaultJson)?.optJSONObject("secrets")

        // App-Benutzer prüfen, soweit die alte App dafür etwas gespeichert hat
        val bufUser = buffer?.optJSONObject("user")
        val bufName = bufUser.text("username")
        val profileName = profile.text("appUsername")
        if (bufName.isNotEmpty()) {
            val storedPassword = bufUser?.optString("password", "").orEmpty()
            require(bufName.equals(cleanUser, ignoreCase = true)) { WRONG_LOGIN }
            require(storedPassword.isEmpty() || storedPassword == appPassword) { WRONG_LOGIN }
        } else if (profileName.isNotEmpty()) {
            require(profileName.equals(cleanUser, ignoreCase = true)) { WRONG_LOGIN }
        }

        val bufConn = buffer?.optJSONObject("nasConnection")
        val savedConn = profile?.optJSONObject("nasConnection")
        val savedSecret = firstFilled(
            bufConn.raw("fritzPassword"),
            secrets.raw(FRITZ_KEY),
            savedConn.raw("fritzPassword"),
            bufConn.raw("secret"),
            secrets.raw(SECRET_KEY),
            savedConn.raw("secret")
        )
        val manual = nasPassword.isNotEmpty()

        val protocol = firstFilled(bufConn.text("protocol"), savedConn.text("protocol"), "fritz_upnp")
        require(manual || protocol == "fritz_upnp") {
            "Gespeichertes NAS-Protokoll „$protocol“ wird im TV-Modus ohne Server noch nicht unterstützt."
        }

        val savedHost = firstFilled(
            hostOf(bufConn.text("host")),
            hostOf(savedConn.text("host")),
            hostOf(profile.text("fritzHost"))
        )
        val formHost = hostOf(url)
        val host = if (manual) {
            firstFilled(formHost, savedHost, "fritz.box")
        } else {
            firstFilled(savedHost, formHost, "fritz.box")
        }

        val useTls = if (manual || savedHost.isEmpty()) {
            url.trim().startsWith("https://", ignoreCase = true)
        } else {
            listOfNotNull(bufConn, savedConn).firstOrNull { it.has("useTls") }?.optBoolean("useTls")
                ?: (profile?.optBoolean("fritzUseTls", false) == true)
        }
        val storedPort = firstFilled(bufConn.text("port"), savedConn.text("port")).toIntOrNull()
        // 3000/3001 sind EntenCenter-Server-Ports und gehören nicht zur FRITZ!Box
        val typedPort = portOf(url)?.takeIf { it != 3000 && it != 3001 }
        val port = (if (manual || savedHost.isEmpty()) typedPort else storedPort)
            ?: if (useTls) 443 else 80

        val user = when {
            manual -> nasUser.trim()
            savedSecret.isNotEmpty() -> firstFilled(
                bufConn.text("username"),
                savedConn.text("username"),
                profile.text("fritzUsername")
            )
            else -> firstFilled(nasUser.trim(), cleanUser)
        }

        DirectTarget(
            host = host,
            port = port,
            useTls = useTls,
            nasUser = user,
            nasPassword = firstFilled(nasPassword, savedSecret, appPassword),
            username = cleanUser,
            displayName = firstFilled(bufUser.text("displayName"), profile.text("appDisplayName"), cleanUser),
            role = firstFilled(bufUser.text("role"), "user")
        )
    }

    private fun parse(raw: String): JSONObject? =
        if (raw.isBlank()) null else runCatching { JSONObject(raw) }.getOrNull()

    private fun JSONObject?.raw(key: String): String =
        if (this == null || isNull(key)) "" else optString(key, "")

    private fun JSONObject?.text(key: String): String = raw(key).trim()

    private fun firstFilled(vararg values: String): String =
        values.firstOrNull { it.isNotEmpty() }.orEmpty()

    private fun authority(url: String): String =
        url.trim().substringAfter("://").substringBefore("/")

    fun hostOf(url: String): String {
        val value = authority(url)
        return if (value.startsWith("[")) value.substringBefore("]") + "]" else value.substringBefore(":")
    }

    private fun portOf(url: String): Int? {
        val value = authority(url)
        val rest = if (value.startsWith("[")) value.substringAfter("]") else value
        return rest.substringAfter(":", "").toIntOrNull()?.takeIf { it in 1..65535 }
    }
}
