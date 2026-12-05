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

private val DarkColorScheme = darkColorScheme(
    primary = LavenderPrimary,
    onPrimary = OnLavenderPrimary,
    primaryContainer = LavenderContainer,
    onPrimaryContainer = WarmIvoryText,
    secondary = ApricotSecondary,
    onSecondary = OnApricotSecondary,
    secondaryContainer = ApricotContainer,
    onSecondaryContainer = WarmIvoryText,
    tertiary = AquaTertiary,
    onTertiary = OnAquaTertiary,
    background = NocturneBackground,
    onBackground = WarmIvoryText,
    surface = NocturneSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = NocturneSurfaceVariant,
    onSurfaceVariant = MutedLilacText,
    outline = OutlineDark,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalPurple,
    onPrimary = Color.White,
    primaryContainer = RoyalPurpleContainer,
    onPrimaryContainer = OnRoyalPurpleContainer,
    secondary = TangerineOrange,
    onSecondary = Color.White,
    secondaryContainer = TangerineContainer,
    onSecondaryContainer = OnTangerineContainer,
    tertiary = DeepTeal,
    onTertiary = Color.White,
    tertiaryContainer = DeepTealContainer,
    onTertiaryContainer = OnDeepTealContainer,
    background = CreamBackground,
    onBackground = CharcoalInk,
    surface = CreamSurface,
    onSurface = CharcoalInk,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = PlumMuted,
    outline = OutlineWarm,
    error = ErrorCrimson,
    onError = Color.White
)

val AtelierShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AtelierTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AtelierShapes,
        content = content
    )
}
