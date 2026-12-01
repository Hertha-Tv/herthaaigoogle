package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HerthaDarkColorScheme = darkColorScheme(
    primary = HerthaElectricBlue,
    onPrimary = HerthaWhite,
    primaryContainer = HerthaRoyalBlue,
    onPrimaryContainer = HerthaWhite,
    secondary = HerthaFocusGlow,
    onSecondary = HerthaAbyss,
    secondaryContainer = HerthaSurfaceElevated,
    onSecondaryContainer = HerthaSkyAccent,
    tertiary = PitchEmerald,
    onTertiary = HerthaAbyss,
    background = HerthaAbyss,
    onBackground = HerthaWhite,
    surface = HerthaNavy,
    onSurface = HerthaWhite,
    surfaceVariant = HerthaSurface,
    onSurfaceVariant = HerthaTextMuted,
    outline = HerthaBorderSubtle,
    error = LiveRed,
    onError = HerthaWhite,
)

private val HerthaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = HerthaDarkColorScheme,
        typography = Typography,
        shapes = HerthaShapes,
        content = content
    )
}
