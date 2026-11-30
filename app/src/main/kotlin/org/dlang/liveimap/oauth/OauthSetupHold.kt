package org.dlang.liveimap.oauth

import android.content.Context
import java.io.File
import org.dlang.liveimap.settings.Settings
import org.dlang.liveimap.settings.decodeSettings
import org.dlang.liveimap.settings.encode

/** Token exchange for a provider sign-in that has not created an account yet. */
internal data class OauthSetupResult(
    val settings: Settings,
    val token: OauthTokenState?,
    val error: String?,
)

/**
 * Pending PKCE and the token grant live in app files, shared by the window process and the redirect activity.
 * Nothing is an account until both logins succeed.
 */
internal object OauthSetupHold {
    private const val dirName = "oauth-setup"
    private val gate = Any()

    private fun dir(context: Context): File = File(context.applicationContext.filesDir, dirName)

    private fun write(file: File, text: String) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) {
            file.writeText(text)
            tmp.delete()
        }
    }

    fun begin(context: Context, provider: String, settings: Settings, pending: OauthPending) = synchronized(gate) {
        val dir = dir(context)
        dir.mkdirs()
        File(dir, "result.txt").delete()
        write(File(dir, "provider.txt"), provider)
        write(File(dir, "settings.json"), settings.encode())
        write(File(dir, "pending.txt"), encodePending(pending))
    }

    fun readPending(context: Context): OauthPending? {
        val file = File(dir(context), "pending.txt")
        if (!file.isFile) return null
        return decodePending(file.readText())
    }

    fun readSettings(context: Context): Settings? {
        val file = File(dir(context), "settings.json")
        if (!file.isFile) return null
        return try {
            decodeSettings(file.readText())
        } catch (_: Exception) {
            null
        }
    }

    fun writeResult(context: Context, token: OauthTokenState?, error: String?) = synchronized(gate) {
        val dir = dir(context)
        File(dir, "pending.txt").delete()
        val body = when {
            error != null -> "error=$error"
            token != null -> encodeTokenState(token)
            else -> "error=browser sign-in: failed"
        }
        write(File(dir, "result.txt"), body)
    }

    /** Null when this provider has no finished redirect. A taken result is removed. */
    fun takeResult(context: Context, provider: String): OauthSetupResult? = synchronized(gate) {
        val dir = dir(context)
        val marker = File(dir, "provider.txt")
        if (!marker.isFile || marker.readText() != provider) return null
        val result = File(dir, "result.txt")
        if (!result.isFile) return null
        val settings = readSettings(context) ?: Settings()
        val text = result.readText()
        result.delete()
        marker.delete()
        File(dir, "settings.json").delete()
        File(dir, "pending.txt").delete()
        if (text.startsWith("error=")) {
            return OauthSetupResult(settings, null, text.substringAfter("error=").ifBlank { "browser sign-in: failed" })
        }
        val token = decodeTokenState(text) ?: return OauthSetupResult(settings, null, "browser sign-in: failed")
        if (token.access.isEmpty()) return OauthSetupResult(settings, null, "token exchange: no access token")
        OauthSetupResult(settings, token, null)
    }
}
