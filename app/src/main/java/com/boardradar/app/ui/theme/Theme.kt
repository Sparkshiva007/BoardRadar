package com.boardradar.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val BoardRadarColorScheme = darkColorScheme(
    primary = AccentBlue,
    onPrimary = TextOnAccent,
    primaryContainer = CharcoalElevated,
    onPrimaryContainer = TextPrimary,
    secondary = AccentCyan,
    onSecondary = TextOnAccent,
    secondaryContainer = CharcoalElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = AccentViolet,
    onTertiary = TextOnAccent,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CharcoalBase,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderSubtle,
    outlineVariant = GlassBorderBottom,
    error = AccentCoral,
    onError = TextOnAccent
)

@Composable
fun BoardRadarTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = BoardRadarColorScheme,
        typography = BoardRadarTypography,
        content = content
    )
}
