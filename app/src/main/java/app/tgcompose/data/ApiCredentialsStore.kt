package app.tgcompose.data

import android.content.Context

enum class BackendMode { DEMO, REAL }

/**
 * Local-only storage for the user's OWN Telegram api_id/api_hash and the
 * demo/real mode choice. Credentials are entered in-app, never hardcoded
 * and never committed. Plain SharedPreferences in the app sandbox; see
 * README for the security note.
 */
class ApiCredentialsStore(context: Context) {
    private val prefs =
        context.getSharedPreferences("api_credentials", Context.MODE_PRIVATE)

    var mode: BackendMode
        get() = runCatching {
            BackendMode.valueOf(prefs.getString(KEY_MODE, BackendMode.DEMO.name)!!)
        }.getOrDefault(BackendMode.DEMO)
        set(value) = prefs.edit().putString(KEY_MODE, value.name).apply()

    val apiId: Int get() = prefs.getInt(KEY_API_ID, 0)
    val apiHash: String get() = prefs.getString(KEY_API_HASH, "").orEmpty()
    val hasCredentials: Boolean get() = apiId > 0 && apiHash.isNotBlank()

    fun save(apiId: Int, apiHash: String) {
        prefs.edit()
            .putInt(KEY_API_ID, apiId)
            .putString(KEY_API_HASH, apiHash.trim())
            .apply()
    }

    private companion object {
        const val KEY_MODE = "backend_mode"
        const val KEY_API_ID = "api_id"
        const val KEY_API_HASH = "api_hash"
    }
}
