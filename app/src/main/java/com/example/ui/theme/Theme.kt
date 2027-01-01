package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = Terracotta,
    onPrimary = PaperSurface,
    primaryContainer = TerracottaSoft,
    onPrimaryContainer = Terracotta,
    secondary = Sage,
    onSecondary = PaperSurface,
    secondaryContainer = SageSoft,
    onSecondaryContainer = Sage,
    tertiary = Cobalt,
    onTertiary = PaperSurface,
    tertiaryContainer = CobaltSoft,
    onTertiaryContainer = Cobalt,
    background = PaperBg,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = PaperElevated,
    onSurfaceVariant = InkSecondary,
    outline = PaperBorder,
    outlineVariant = PaperBorderSoft,
    error = RecordRed,
    onError = PaperSurface,
    errorContainer = RecordRedSoft,
    onErrorContainer = RecordRed
)

private val DarkColors = darkColorScheme(
    primary = TerracottaLight,
    onPrimary = TheaterBg,
    background = TheaterBg,
    onBackground = TheaterInk,
    surface = TheaterSurface,
    onSurface = TheaterInk,
    surfaceVariant = TheaterBorder,
    onSurfaceVariant = TheaterInkMuted,
    outline = TheaterBorder
)

@Composable
fun HuiShengTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
