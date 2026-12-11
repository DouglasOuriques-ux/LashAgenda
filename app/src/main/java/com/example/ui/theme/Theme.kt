package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LashLightColorScheme = lightColorScheme(
    primary = CrimsonRed,
    onPrimary = PureWhite,
    primaryContainer = CrimsonLightContainer,
    onPrimaryContainer = CrimsonDeep,
    secondary = ObsidianBlack,
    onSecondary = PureWhite,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = ObsidianBlack,
    tertiary = CrimsonBright,
    onTertiary = PureWhite,
    tertiaryContainer = LightSurfaceVariant,
    onTertiaryContainer = ObsidianBlack,
    background = SoftWhite,
    onBackground = ObsidianBlack,
    surface = PureWhite,
    onSurface = ObsidianBlack,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMutedText,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = CrimsonAlert,
    onError = PureWhite,
    errorContainer = CrimsonAlertContainerLight,
    onErrorContainer = CrimsonDeep
)

private val LashDarkColorScheme = darkColorScheme(
    primary = CrimsonRed,
    onPrimary = PureWhite,
    primaryContainer = CrimsonDarkContainer,
    onPrimaryContainer = PureWhite,
    secondary = PureWhite,
    onSecondary = ObsidianBlack,
    secondaryContainer = NoirSurfaceElevated,
    onSecondaryContainer = PureWhite,
    tertiary = CrimsonBright,
    onTertiary = PureWhite,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = NoirSurface,
    onSurface = PureWhite,
    surfaceVariant = NoirSurfaceElevated,
    onSurfaceVariant = DarkMutedText,
    outline = NoirBorder,
    outlineVariant = NoirBorder,
    error = CrimsonBright,
    onError = PureWhite,
    errorContainer = CrimsonAlertContainerDark,
    onErrorContainer = PureWhite
)

val LashShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LashAgendaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LashDarkColorScheme else LashLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = LashTypography,
        shapes = LashShapes,
        content = content
    )
}
