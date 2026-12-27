package app.tgcompose.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"), LIGHT("浅色"), DARK("深色")
}

data class AppSettings(
    val dynamicColor: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** Liquid-glass translucency for bottom bar / input bar. Default OFF. */
    val glassTransparency: Boolean = false,
)

/**
 * Whether floating bars (bottom nav, chat input, reply/panel, search button)
 * render as translucent liquid glass. Provided by [TGComposeTheme] from
 * [AppSettings.glassTransparency]; defaults to false (opaque) everywhere.
 */
val LocalGlassTransparency = staticCompositionLocalOf { false }

// Fallback palette (used below Android 12, or when dynamic color is off).
// Telegram-ish blue as primary, everything else Material defaults.
private val LightColors = lightColorScheme(
    primary = Color(0xFF2AABEE),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F0FD),
    onPrimaryContainer = Color(0xFF0B3A52),
    secondary = Color(0xFF5B7C99),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF5AC8FA),
    onPrimary = Color(0xFF00354D),
    primaryContainer = Color(0xFF0B4A66),
    onPrimaryContainer = Color(0xFFD6F0FD),
    secondary = Color(0xFFA9C6DE),
)

/** Pure helper, unit-tested: is dynamic color actually usable here? */
fun useDynamicColor(requested: Boolean, sdkInt: Int): Boolean =
    requested && sdkInt >= Build.VERSION_CODES.S

@Composable
fun TGComposeTheme(
    settings: AppSettings = AppSettings(),
    content: @Composable () -> Unit,
) {
    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colorScheme = when {
        // Material You: colors generated from the user's wallpaper / system.
        useDynamicColor(settings.dynamicColor, Build.VERSION.SDK_INT) ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> DarkColors
        else -> LightColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = colorScheme.surface.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalGlassTransparency provides settings.glassTransparency,
    ) {
        MaterialTheme(colorScheme = colorScheme, typography = Typography(), content = content)
    }
}
