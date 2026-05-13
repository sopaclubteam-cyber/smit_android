package app.smit.android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * SMIT theme — dark only, Charcoal + Mint.
 */
private val SmitColorScheme = darkColorScheme(
    primary = SmitMint,
    onPrimary = SmitBlack,
    primaryContainer = SmitMintDeep,
    onPrimaryContainer = SmitBlack,
    secondary = SmitGreen,
    onSecondary = SmitBlack,
    background = SmitCharcoal,
    onBackground = SmitCream,
    surface = SmitCharcoal,
    onSurface = SmitCream,
    surfaceVariant = SmitCharcoalSoft,
    onSurfaceVariant = SmitGray,
    error = SmitRed,
    onError = SmitWhite,
    outline = SmitBorderGray,
)

private val SmitFontFamily = FontFamily.SansSerif

val SmitTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = SmitFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = SmitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 29.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = SmitFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = SmitFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = SmitFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = SmitFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = SmitFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = SmitFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
)

val SmitShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SmitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SmitColorScheme,
        typography = SmitTypography,
        shapes = SmitShapes,
        content = content,
    )
}
