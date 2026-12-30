package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = SjAccent,
    onPrimary = Color.White,
    primaryContainer = SjTint,
    onPrimaryContainer = SjInk,
    secondary = SjOnline,
    onSecondary = Color.White,
    secondaryContainer = SjOnlineSoft,
    onSecondaryContainer = SjOnlineDeep,
    tertiary = SjConnecting,
    onTertiary = Color.White,
    tertiaryContainer = SjNoticeBg,
    onTertiaryContainer = SjNoticeInk,
    background = SjPaper,
    onBackground = SjInk,
    surface = SjSurface,
    onSurface = SjInk,
    surfaceVariant = SjSurfaceMuted,
    onSurfaceVariant = SjSub,
    outline = SjLine,
    outlineVariant = SjLineSoft,
    error = SjOffline,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = DarkCoral,
    onPrimary = DarkObsidian,
    primaryContainer = DarkCoralSoft,
    onPrimaryContainer = DarkInk,
    secondary = DarkSage,
    onSecondary = DarkObsidian,
    secondaryContainer = DarkSageSoft,
    onSecondaryContainer = DarkInk,
    tertiary = DarkAmber,
    onTertiary = DarkObsidian,
    tertiaryContainer = DarkAmberSoft,
    onTertiaryContainer = DarkInk,
    background = DarkObsidian,
    onBackground = DarkInk,
    surface = DarkSlate,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkOutline,
    outlineVariant = Color(0xFF312D28),
    error = Color(0xFFF29D8F),
    onError = DarkObsidian
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun ShengJianTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = ShengJianTypography,
        shapes = StudioShapes,
        content = content
    )
}
