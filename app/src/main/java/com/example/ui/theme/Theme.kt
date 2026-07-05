package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = SmartPrimaryDark,
    secondary = SmartSecondaryDark,
    tertiary = SmartTertiaryDark,
    background = SmartBackgroundDark,
    surface = SmartSurfaceDark,
    onPrimary = SmartBackgroundDark,
    onSecondary = SmartBackgroundDark,
    onBackground = SmartSurface,
    onSurface = SmartSurface
)

private val LightColorScheme = lightColorScheme(
    primary = SmartPrimary,
    secondary = SmartSecondary,
    tertiary = SmartTertiary,
    background = SmartBackground,
    surface = SmartSurface,
    onPrimary = SmartSurface,
    onSecondary = SmartSurface,
    onBackground = SmartTextPrimary,
    onSurface = SmartTextPrimary
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set to false to enforce our sophisticated brand identity
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
