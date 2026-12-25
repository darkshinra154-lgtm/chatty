package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val DigitalChatDarkScheme = darkColorScheme(
    primary = TealPrimary,
    onPrimary = Color(0xFF03211E),
    primaryContainer = TealDeepContainer,
    onPrimaryContainer = TealSoftContainer,
    secondary = IndigoSecondary,
    onSecondary = Color.White,
    secondaryContainer = IndigoDarkContainer,
    onSecondaryContainer = IndigoSoftContainer,
    tertiary = AmberTertiary,
    onTertiary = Color(0xFF2B1B03),
    tertiaryContainer = AmberDarkContainer,
    onTertiaryContainer = AmberSoftContainer,
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    error = CoralDanger,
    onError = Color.White,
)

private val DigitalChatLightScheme = lightColorScheme(
    primary = TealPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = TealSoftContainer,
    onPrimaryContainer = Color(0xFF04302C),
    secondary = IndigoSecondary,
    onSecondary = Color.White,
    secondaryContainer = IndigoSoftContainer,
    onSecondaryContainer = Color(0xFF1A1E5A),
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberSoftContainer,
    onTertiaryContainer = Color(0xFF452C05),
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutline,
    error = CoralDanger,
    onError = Color.White,
)

val DigitalChatShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DigitalChatTheme(
    themeMode: String = "DARK",
    languageCode: String = "en",
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode.uppercase()) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }
    val isArabic = languageCode == "ar"
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val colors = if (isDark) DigitalChatDarkScheme else DigitalChatLightScheme
    val typography = buildDigitalChatTypography(isArabic = isArabic, scale = fontScale)

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            shapes = DigitalChatShapes,
            content = content,
        )
    }
}
