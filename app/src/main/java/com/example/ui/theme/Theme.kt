package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CyberArenaDarkScheme = darkColorScheme(
    primary = AccentViolet,
    onPrimary = TextPrimary,
    primaryContainer = AccentVioletSoft,
    onPrimaryContainer = AccentVioletBright,
    secondary = AccentCyan,
    onSecondary = BgPrimary,
    secondaryContainer = AccentCyanSoft,
    onSecondaryContainer = AccentCyanBright,
    tertiary = StatusSuccess,
    onTertiary = BgPrimary,
    tertiaryContainer = StatusSuccessSoft,
    onTertiaryContainer = StatusSuccess,
    background = BgPrimary,
    onBackground = TextPrimary,
    surface = BgSecondary,
    onSurface = TextPrimary,
    surfaceVariant = CardSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = BgPrimary,
    surfaceContainerLow = BgSecondary,
    surfaceContainer = CardSurface,
    surfaceContainerHigh = CardSurfaceElevated,
    surfaceContainerHighest = BorderSubtle,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle.copy(alpha = 0.6f),
    error = StatusDanger,
    onError = TextPrimary,
    errorContainer = StatusDangerSoft,
    onErrorContainer = StatusDanger
)

val CyberArenaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CyberArenaTheme(
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CyberArenaDarkScheme,
        typography = buildCyberArenaTypography(isArabic = isArabic),
        shapes = CyberArenaShapes,
        content = content
    )
}
