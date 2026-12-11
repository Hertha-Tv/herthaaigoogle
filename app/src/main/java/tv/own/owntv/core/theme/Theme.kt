package tv.own.owntv.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tv.own.owntv.R

private val OwnDarkColorScheme = darkColorScheme(
    primary = OwnElectricBlue,
    onPrimary = OwnWhite,
    primaryContainer = OwnRoyalBlue,
    onPrimaryContainer = OwnWhite,
    secondary = OwnFocusGlow,
    onSecondary = OwnAbyss,
    secondaryContainer = OwnSurfaceElevated,
    onSecondaryContainer = OwnSkyAccent,
    tertiary = OwnEmerald,
    onTertiary = OwnAbyss,
    background = OwnAbyss,
    onBackground = OwnWhite,
    surface = OwnNavy,
    onSurface = OwnWhite,
    surfaceVariant = OwnSurface,
    onSurfaceVariant = OwnTextMuted,
    outline = OwnBorderSubtle,
    error = OwnLiveRed,
    onError = OwnWhite
)

private val OwnShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

private val OwnTypography = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily(Font(R.font.outfit)), fontWeight = FontWeight.Bold, fontSize = 30.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily(Font(R.font.outfit)), fontWeight = FontWeight.Bold, fontSize = 24.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily(Font(R.font.outfit)), fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleLarge = TextStyle(fontFamily = FontFamily(Font(R.font.plus_jakarta_sans)), fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleMedium = TextStyle(fontFamily = FontFamily(Font(R.font.plus_jakarta_sans)), fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = FontFamily(Font(R.font.plus_jakarta_sans)), fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily(Font(R.font.plus_jakarta_sans)), fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily(Font(R.font.plus_jakarta_sans)), fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = FontFamily(Font(R.font.plus_jakarta_sans)), fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = FontFamily(Font(R.font.plus_jakarta_sans)), fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = FontFamily(Font(R.font.plus_jakarta_sans)), fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = FontFamily(Font(R.font.plus_jakarta_sans)), fontWeight = FontWeight.Medium, fontSize = 11.sp)
)

@Composable
fun German4KTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = OwnDarkColorScheme,
        typography = OwnTypography,
        shapes = OwnShapes,
        content = content
    )
}
