package com.v2ray.ang.ui.mobile.compose

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.ProvideTextStyle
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
    primary = Color(0xFF2563EB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF0B3A8C),
    secondary = Color(0xFF6366F1),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B75),
    tertiary = Color(0xFF10B981),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onError = Color(0xFFFFFFFF),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF1A1C22),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1C22),
    surfaceVariant = Color(0xFFE3E6EF),
    onSurfaceVariant = Color(0xFF44474F),
    outline = Color(0xFF74777F),
    outlineVariant = Color(0xFFC4C6D0),
    inverseSurface = Color(0xFF2F3033),
    inverseOnSurface = Color(0xFFF1F0F4),
    inversePrimary = Color(0xFFA6C8FF),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF2563EB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F8FC),
    surfaceContainer = Color(0xFFF1F2F6),
    surfaceContainerHigh = Color(0xFFEBEDF2),
    surfaceContainerHighest = Color(0xFFE5E7EC),
)

private val DarkColor = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF062033),
    primaryContainer = Color(0xFF1D4ED8),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF22D37A),
    onSecondary = Color(0xFF1E1B75),
    secondaryContainer = Color(0xFF174B3A),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFFF5C451),
    onTertiary = Color(0xFF064E3B),
    tertiaryContainer = Color(0xFF065F46),
    onTertiaryContainer = Color(0xFFD1FAE5),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onError = Color(0xFF690005),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0B1829),
    onBackground = Color(0xFFE8F1FB),
    surface = Color(0xFF1C2438),
    onSurface = Color(0xFFE8F1FB),
    surfaceVariant = Color(0xFF263048),
    onSurfaceVariant = Color(0xFF9FB2C8),
    outline = Color(0xFF7890AA),
    outlineVariant = Color(0xFF3A4B63),
    inverseSurface = Color(0xFFE4E6EB),
    inverseOnSurface = Color(0xFF2F3033),
    inversePrimary = Color(0xFF2563EB),
    scrim = Color(0xFF000000),
    surfaceTint = Color(0xFF38BDF8),
    surfaceContainerLowest = Color(0xFF081321),
    surfaceContainerLow = Color(0xFF111E31),
    surfaceContainer = Color(0xFF1C2438),
    surfaceContainerHigh = Color(0xFF263048),
    surfaceContainerHighest = Color(0xFF33415A),
)

private val GhandPersianFont = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

private val GhandEnglishFont = FontFamily(
    Font(R.font.montserrat_thin, FontWeight.Normal),
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

/** App-wide typography: explicit Material styles no longer bypass the brand fonts. */
val GhandTypography: Typography = Typography().let { base ->
    Typography(
        displayLarge = base.displayLarge.copy(fontFamily = GhandEnglishFont),
        displayMedium = base.displayMedium.copy(fontFamily = GhandEnglishFont),
        displaySmall = base.displaySmall.copy(fontFamily = GhandEnglishFont),
        headlineLarge = base.headlineLarge.copy(fontFamily = GhandEnglishFont),
        headlineMedium = base.headlineMedium.copy(fontFamily = GhandEnglishFont),
        headlineSmall = base.headlineSmall.copy(fontFamily = GhandEnglishFont),
        titleLarge = base.titleLarge.copy(fontFamily = GhandEnglishFont),
        titleMedium = base.titleMedium.copy(fontFamily = GhandEnglishFont),
        titleSmall = base.titleSmall.copy(fontFamily = GhandEnglishFont),
        bodyLarge = base.bodyLarge.copy(fontFamily = GhandEnglishFont),
        bodyMedium = base.bodyMedium.copy(fontFamily = GhandEnglishFont),
        bodySmall = base.bodySmall.copy(fontFamily = GhandEnglishFont),
        labelLarge = base.labelLarge.copy(fontFamily = GhandEnglishFont),
        labelMedium = base.labelMedium.copy(fontFamily = GhandEnglishFont),
        labelSmall = base.labelSmall.copy(fontFamily = GhandEnglishFont)
    )
}

// Semantic Colors
val colorPing = Color(0xFF10B981)
val colorPingRed = Color(0xFFF43F5E)
val colorConfigType = Color(0xFF6366F1)
val colorFabActive = Color(0xFF22C55E)
val colorFabInactiveLight = Color(0xFF94A3B8)
val colorFabInactiveDark = Color(0xFF64748B)
val dividerColorLight = Color(0xFFE3E6EF)
val dividerColorDark = Color(0xFF303642)

object ThemeManager {
    private val _themeMode = MutableStateFlow(
        MmkvManager.decodeSettingsString(AppConfig.PREF_UI_MODE_NIGHT, "0") ?: "0"
    )
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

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
        MaterialTheme(colorScheme = colorScheme, typography = GhandTypography) {
            ProvideTextStyle(value = TextStyle(fontFamily = GhandPersianFont)) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AppNotificationBridge()
                    content()
                }
            }
        }
    }
}
