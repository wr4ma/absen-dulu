package com.i3arc.absen.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Color(0xFF0A4D52),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBCECE8),
    onPrimaryContainer = Color(0xFF002022),
    secondary = Color(0xFF3E585A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE7E9),
    onSecondaryContainer = Color(0xFF051F21),
    tertiary = Color(0xFF475E7B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD0E4FF),
    onTertiaryContainer = Color(0xFF001D35),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF4F8F8),
    onBackground = Color(0xFF111819),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111819),
    surfaceVariant = Color(0xFFDCE5E6),
    onSurfaceVariant = Color(0xFF2B3536),
    surfaceTint = Color(0xFF0A4D52),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F5F5),
    surfaceContainer = Color(0xFFEBF0F0),
    surfaceContainerHigh = Color(0xFFE4EAEA),
    surfaceContainerHighest = Color(0xFFDEE4E4),
    outline = Color(0xFF6B7778),
    outlineVariant = Color(0xFFBCC8C9),
    inverseSurface = Color(0xFF273132),
    inverseOnSurface = Color(0xFFECF2F2),
    inversePrimary = Color(0xFF80D4D0)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF80D4D0),
    onPrimary = Color(0xFF00373A),
    primaryContainer = Color(0xFF004F54),
    onPrimaryContainer = Color(0xFFBCECE8),
    secondary = Color(0xFFB1CCCE),
    onSecondary = Color(0xFF1B3437),
    secondaryContainer = Color(0xFF324B4D),
    onSecondaryContainer = Color(0xFFCCE8EA),
    tertiary = Color(0xFFAEC8EA),
    onTertiary = Color(0xFF16314C),
    tertiaryContainer = Color(0xFF2E4863),
    onTertiaryContainer = Color(0xFFD0E4FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0E1415),
    onBackground = Color(0xFFE2E8E8),
    surface = Color(0xFF141B1C),
    onSurface = Color(0xFFE2E8E8),
    surfaceVariant = Color(0xFF3A4445),
    onSurfaceVariant = Color(0xFFC4CECF),
    surfaceTint = Color(0xFF80D4D0),
    surfaceContainerLowest = Color(0xFF090F10),
    surfaceContainerLow = Color(0xFF161D1E),
    surfaceContainer = Color(0xFF1B2223),
    surfaceContainerHigh = Color(0xFF252D2E),
    surfaceContainerHighest = Color(0xFF303839),
    outline = Color(0xFF899394),
    outlineVariant = Color(0xFF3F4849),
    inverseSurface = Color(0xFFDEE4E4),
    inverseOnSurface = Color(0xFF273132),
    inversePrimary = Color(0xFF0A4D52)
)

@Composable
fun AbsenDuluAhTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                view.isForceDarkAllowed = false
            }
            val window = (view.context as? Activity)?.window
            if (window != null) {
                @Suppress("DEPRECATION")
                window.statusBarColor = colorScheme.background.toArgb()
                @Suppress("DEPRECATION")
                window.navigationBarColor = colorScheme.background.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(),
        content = {
            CompositionLocalProvider(
                LocalContentColor provides colorScheme.onSurface
            ) {
                content()
            }
        }
    )
}
