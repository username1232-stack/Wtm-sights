package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TacticalDarkColorScheme = darkColorScheme(
    primary = BallisticAmber,
    onPrimary = BallisticAmberDark,
    primaryContainer = BallisticAmberContainer,
    onPrimaryContainer = BallisticAmberOnContainer,
    secondary = PhosphorGreen,
    onSecondary = PhosphorGreenDark,
    secondaryContainer = PhosphorGreenContainer,
    onSecondaryContainer = PhosphorGreenOnContainer,
    tertiary = TacticalSteel,
    onTertiary = ArmorVoid,
    tertiaryContainer = TacticalSteelContainer,
    onTertiaryContainer = TextPrimary,
    background = ArmorVoid,
    onBackground = TextPrimary,
    surface = ArmorSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArmorSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ArmorVoid,
    surfaceContainerLow = ArmorSurface,
    surfaceContainer = ArmorSurfaceElevated,
    surfaceContainerHigh = ArmorSurfaceHighest,
    surfaceContainerHighest = ArmorSurfaceHighest,
    outline = ArmorOutline,
    outlineVariant = ArmorOutlineVariant,
    error = OrdnanceRed,
    onError = OrdnanceRedContainer,
    errorContainer = OrdnanceRedContainer,
    onErrorContainer = OrdnanceRedOnContainer
)

val TacticalShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun WtmSightTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TacticalDarkColorScheme,
        typography = AppTypography,
        shapes = TacticalShapes,
        content = content
    )
}
