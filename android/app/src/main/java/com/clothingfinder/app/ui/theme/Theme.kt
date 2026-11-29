package com.clothingfinder.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Apple-inspired minimalist premium fashion color tokens.
 */
object FashionColors {
    val PureWhite = Color(0xFFFFFFFF)
    val OffWhite = Color(0xFFFAFAFA)
    val WarmStone = Color(0xFFF4F3F0)
    val HairlineBorder = Color(0xFFE6E4DF)
    val ObsidianInk = Color(0xFF111111)
    val CharcoalSecondary = Color(0xFF4A4A4A)
    val MutedSlate = Color(0xFF6E6E73)
    val ForestAccent = Color(0xFF1F4E3D)
    val ForestTint = Color(0xFFEDF4F0)
    val CrimsonError = Color(0xFFB3261E)
    val CrimsonTint = Color(0xFFFDF2F2)
    val AmberWarn = Color(0xFF8A5300)
    val AmberTint = Color(0xFFFCF6EC)
}

private val FashionLightColorScheme = lightColorScheme(
    primary = FashionColors.ObsidianInk,
    onPrimary = FashionColors.PureWhite,
    primaryContainer = FashionColors.WarmStone,
    onPrimaryContainer = FashionColors.ObsidianInk,
    secondary = FashionColors.ForestAccent,
    onSecondary = FashionColors.PureWhite,
    secondaryContainer = FashionColors.ForestTint,
    onSecondaryContainer = FashionColors.ForestAccent,
    background = FashionColors.OffWhite,
    onBackground = FashionColors.ObsidianInk,
    surface = FashionColors.PureWhite,
    onSurface = FashionColors.ObsidianInk,
    surfaceVariant = FashionColors.WarmStone,
    onSurfaceVariant = FashionColors.CharcoalSecondary,
    outline = FashionColors.HairlineBorder,
    outlineVariant = FashionColors.HairlineBorder,
    error = FashionColors.CrimsonError,
    onError = FashionColors.PureWhite,
    errorContainer = FashionColors.CrimsonTint,
    onErrorContainer = FashionColors.CrimsonError,
)

private val FashionTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
    ),
)

private val FashionShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun ClothingFinderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FashionLightColorScheme,
        typography = FashionTypography,
        shapes = FashionShapes,
        content = content,
    )
}
