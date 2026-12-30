package com.v2ray.ang.ui.mobile.compose

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Typography
import com.v2ray.ang.R
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.v2ray.ang.AppConfig
import com.v2ray.ang.handler.AppNotificationManager
import com.v2ray.ang.handler.MmkvManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Ghand Sheckan: a Hiddify-like blue-led scheme, clean in the light, deep in the dark.
private val LightColor = lightColorScheme(
    primary = Color(0xFF2563EB), // Ghand Blue
    onPrimary = Color(0xFFFFFFFF), // White
    primaryContainer = Color(0xFFDBEAFE), // Pale Blue
    onPrimaryContainer = Color(0xFF0B3A8C), // Deep Blue
    secondary = Color(0xFF6366F1), // Indigo
    onSecondary = Color(0xFFFFFFFF), // White
    secondaryContainer = Color(0xFFE0E7FF), // Pale Indigo
    onSecondaryContainer = Color(0xFF1E1B75), // Deep Indigo
    tertiary = Color(0xFF10B981), // Emerald
    onTertiary = Color(0xFFFFFFFF), // White
    tertiaryContainer = Color(0xFFD1FAE5), // Pale Emerald
    onTertiaryContainer = Color(0xFF064E3B), // Deep Emerald
    error = Color(0xFFBA1A1A), // Red
    errorContainer = Color(0xFFFFDAD6), // Light Red
    onError = Color(0xFFFFFFFF), // White
    onErrorContainer = Color(0xFF410002), // Dark Red
    background = Color(0xFFF6F7FB), // Off-white Blue-tinted
    onBackground = Color(0xFF1A1C22), // Near Black
    surface = Color(0xFFFFFFFF), // White
    onSurface = Color(0xFF1A1C22), // Near Black
    surfaceVariant = Color(0xFFE3E6EF), // Light Blue-gray
    onSurfaceVariant = Color(0xFF44474F), // Dark Gray
    outline = Color(0xFF74777F), // Medium Gray
    outlineVariant = Color(0xFFC4C6D0), // Light Gray
    inverseSurface = Color(0xFF2F3033), // Dark Gray
    inverseOnSurface = Color(0xFFF1F0F4), // Very Light Gray
    inversePrimary = Color(0xFFA6C8FF), // Light Blue
    scrim = Color(0xFF000000), // Black
    surfaceTint = Color(0xFF2563EB), // Ghand Blue
    surfaceContainerLowest = Color(0xFFFFFFFF), // White
    surfaceContainerLow = Color(0xFFF7F8FC), // Near White
    surfaceContainer = Color(0xFFF1F2F6), // Light Gray
    surfaceContainerHigh = Color(0xFFEBEDF2), // Light Gray
    surfaceContainerHighest = Color(0xFFE5E7EC), // Light Gray
)

private val DarkColor = darkColorScheme(
    primary = Color(0xFF38BDF8), // Light Ghand Blue
    onPrimary = Color(0xFF062033), // Deep Blue
    primaryContainer = Color(0xFF1D4ED8), // Ghand Blue
    onPrimaryContainer = Color(0xFFDBEAFE), // Pale Blue
    secondary = Color(0xFF22D37A), // Light Indigo
    onSecondary = Color(0xFF1E1B75), // Deep Indigo
    secondaryContainer = Color(0xFF174B3A), // Indigo
    onSecondaryContainer = Color(0xFFD1FAE5), // Pale Indigo
    tertiary = Color(0xFFF5C451), // Light Emerald
    onTertiary = Color(0xFF064E3B), // Deep Emerald
    tertiaryContainer = Color(0xFF065F46), // Emerald
    onTertiaryContainer = Color(0xFFD1FAE5), // Pale Emerald
    error = Color(0xFFFFB4AB), // Light Red
    errorContainer = Color(0xFF93000A), // Dark Red
    onError = Color(0xFF690005), // Deep Red
    onErrorContainer = Color(0xFFFFDAD6), // Light Red
    background = Color(0xFF0B1829), // Deep Blue-black
    onBackground = Color(0xFFE8F1FB), // Light Gray
    surface = Color(0xFF1C2438), // Dark Blue-gray
    onSurface = Color(0xFFE8F1FB), // Light Gray
    surfaceVariant = Color(0xFF263048), // Dark Gray
    onSurfaceVariant = Color(0xFF9FB2C8), // Light Gray
    outline = Color(0xFF7890AA), // Grayish
    outlineVariant = Color(0xFF3A4B63), // Dark Gray
    inverseSurface = Color(0xFFE4E6EB), // Light Gray
    inverseOnSurface = Color(0xFF2F3033), // Dark Gray
    inversePrimary = Color(0xFF2563EB), // Ghand Blue
    scrim = Color(0xFF000000), // Black
    surfaceTint = Color(0xFF38BDF8), // Light Ghand Blue
    surfaceContainerLowest = Color(0xFF081321), // Near Black
    surfaceContainerLow = Color(0xFF111E31), // Dark Blue-gray
    surfaceContainer = Color(0xFF1C2438), // Dark Blue-gray
    surfaceContainerHigh = Color(0xFF263048), // Dark Blue-gray
    surfaceContainerHighest = Color(0xFF33415A), // Dark Blue-gray
)

private val GhandPersianFont = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)
private val GhandTypography = Typography(defaultFontFamily = GhandPersianFont)

// Semantic Colors
val colorPing = Color(0xFF10B981) // Emerald Green
val colorPingRed = Color(0xFFF43F5E) // Rose Red
val colorConfigType = Color(0xFF6366F1) // Indigo
val colorFabActive = Color(0xFF22C55E) // Connected Green
val colorFabInactiveLight = Color(0xFF94A3B8) // Slate Gray
val colorFabInactiveDark = Color(0xFF64748B) // Dark Slate Gray
val dividerColorLight = Color(0xFFE3E6EF) // Light Blue-gray
val dividerColorDark = Color(0xFF303642) // Dark Blue-gray

object ThemeManager {
    private val _themeMode = MutableStateFlow(
        MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"
    )
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    // Ghand Sheckan: the brand palette leads, so the look stays the one the app was made with;
    // the system colors stay a choice in the settings.
    private val _dynamicColorEnabled = MutableStateFlow(
        MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, false)
    )
    val dynamicColorEnabled: StateFlow<Boolean> = _dynamicColorEnabled.asStateFlow()

    fun setThemeMode(mode: String) {
        MmkvManager.encodeSettings(AppConfig.PREF_UI_MODE_NIGHT, mode)
        _themeMode.value = mode
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        MmkvManager.encodeSettings(AppConfig.PREF_DYNAMIC_COLOR, enabled)
        _dynamicColorEnabled.value = enabled
    }

    fun refresh() {
        _themeMode.value =
            MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"
        _dynamicColorEnabled.value =
            MmkvManager.decodeSettingsBool(AppConfig.PREF_DYNAMIC_COLOR, true)
    }
}

@Composable
fun resolveDarkTheme(): Boolean {
    val mode by ThemeManager.themeMode.collectAsState()
    return when (mode) {
        "1" -> false
        "2" -> true
        else -> isSystemInDarkTheme()
    }
}

val LocalDarkTheme = compositionLocalOf { false }

@Composable
fun AppTheme(
    darkTheme: Boolean = resolveDarkTheme(),
    content: @Composable () -> Unit
) {
    val dynamicColor by ThemeManager.dynamicColorEnabled.collectAsState()
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColor
        else -> LightColor
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalDarkTheme provides darkTheme,
        LocalAppNotification provides AppNotificationManager
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GhandTypography
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppNotificationBridge()
                content()
            }
        }
    }
}
