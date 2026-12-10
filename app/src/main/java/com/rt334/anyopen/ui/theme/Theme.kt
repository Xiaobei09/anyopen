package com.rt334.anyopen.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = LuminousCobalt,
    onPrimary = OnLuminousCobalt,
    primaryContainer = DeepCobaltContainer,
    onPrimaryContainer = OnDeepCobaltContainer,
    secondary = LuminousAmber,
    onSecondary = OnLuminousAmber,
    secondaryContainer = DeepAmberContainer,
    onSecondaryContainer = OnDeepAmberContainer,
    tertiary = LuminousEmerald,
    onTertiary = OnLuminousEmerald,
    tertiaryContainer = DeepEmeraldContainer,
    onTertiaryContainer = OnDeepEmeraldContainer,
    background = ObsidianCanvas,
    onBackground = FrostText,
    surface = CarbonSurface,
    onSurface = FrostText,
    surfaceVariant = CarbonVariant,
    onSurfaceVariant = SlateTextDark,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = CarbonSurface,
    surfaceContainer = CarbonVariant,
    surfaceContainerHigh = CarbonHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorDark,
    errorContainer = ErrorContainerDark
)

private val LightColorScheme = lightColorScheme(
    primary = SignalCobalt,
    onPrimary = OnSignalCobalt,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = OnCobaltContainer,
    secondary = AmberRoute,
    onSecondary = OnAmberRoute,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = OnAmberContainer,
    tertiary = EmeraldActive,
    onTertiary = OnEmeraldActive,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    background = AlabasterCanvas,
    onBackground = InkCharcoal,
    surface = CrispSurface,
    onSurface = InkCharcoal,
    surfaceVariant = SurfaceSubtle,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLowest = CrispSurface,
    surfaceContainerLow = AlabasterCanvas,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceSubtle,
    outline = HairlineOutline,
    outlineVariant = HairlineVariant,
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

val AnyOpenShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AnyOpenTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AnyOpenShapes,
        content = content
    )
}
