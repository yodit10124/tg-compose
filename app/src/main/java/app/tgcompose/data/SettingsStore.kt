package app.tgcompose.data

import android.content.Context
import app.tgcompose.ui.theme.AppSettings
import app.tgcompose.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Persists appearance settings in SharedPreferences (no extra deps). */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings = AppSettings(
        dynamicColor = prefs.getBoolean(KEY_DYNAMIC, true),
        themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)!!)
        }.getOrDefault(ThemeMode.SYSTEM),
        // Default OFF, including for existing users upgrading (no stored value).
        glassTransparency = prefs.getBoolean(KEY_GLASS, false),
    )

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putBoolean(KEY_DYNAMIC, next.dynamicColor)
            .putString(KEY_THEME, next.themeMode.name)
            .putBoolean(KEY_GLASS, next.glassTransparency)
            .apply()
    }

    private companion object {
        const val KEY_DYNAMIC = "dynamic_color"
        const val KEY_THEME = "theme_mode"
        const val KEY_GLASS = "glass_transparency"
    }
}
