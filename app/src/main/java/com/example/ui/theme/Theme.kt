package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class FaruExtraColors(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val cardBorderGlow: Color,
    val assistantBubble: Color,
    val userBubbleStart: Color,
    val userBubbleEnd: Color,
    val textMuted: Color,
    val textDim: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val onlineGreen: Color,
    val navBarBg: Color
)

val LocalFaruColors = staticCompositionLocalOf {
    FaruExtraColors(
        isDark = true,
        backgroundTop = NeonDeepBg,
        backgroundBottom = NeonVoid,
        cardBg = NeonCardDark,
        cardBorder = NeonBorderSubtle,
        cardBorderGlow = NeonPurple,
        assistantBubble = NeonAssistantBubble,
        userBubbleStart = NeonViolet,
        userBubbleEnd = NeonPink,
        textMuted = TextLavenderMuted,
        textDim = TextDim,
        glowPrimary = NeonPurple,
        glowSecondary = NeonPink,
        onlineGreen = NeonOnlineGreen,
        navBarBg = Color(0xFF10061F)
    )
}

private val FaruDarkColorScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3B1366),
    onPrimaryContainer = TextWhite,
    secondary = NeonPink,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4A0E3F),
    onSecondaryContainer = TextWhite,
    tertiary = NeonSkyBlue,
    onTertiary = Color(0xFF061A2E),
    background = NeonVoid,
    onBackground = TextWhite,
    surface = NeonSurface,
    onSurface = TextWhite,
    surfaceVariant = NeonSurfaceElevated,
    onSurfaceVariant = TextLavenderMuted,
    outline = NeonBorderSubtle,
    outlineVariant = Color(0xFF2B124D),
    error = Color(0xFFFF6B8B),
    onError = Color(0xFF2B000E)
)

private val FaruLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceVariant,
    onPrimaryContainer = LightOnSurface,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFCE7F3),
    onSecondaryContainer = Color(0xFF4A0A2A),
    tertiary = LightTertiary,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = LightBorder,
    outlineVariant = Color(0xFFEDE0FC),
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val FaruShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun FARUAITheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FaruDarkColorScheme else FaruLightColorScheme
    val extraColors = if (darkTheme) {
        FaruExtraColors(
            isDark = true,
            backgroundTop = NeonDeepBg,
            backgroundBottom = NeonVoid,
            cardBg = NeonCardDark,
            cardBorder = Color(0xFF5D2A99),
            cardBorderGlow = NeonPurple,
            assistantBubble = NeonAssistantBubble,
            userBubbleStart = Color(0xFF7C3AED),
            userBubbleEnd = Color(0xFFC026D3),
            textMuted = TextLavenderMuted,
            textDim = TextDim,
            glowPrimary = NeonPurple,
            glowSecondary = NeonPink,
            onlineGreen = NeonOnlineGreen,
            navBarBg = Color(0xFF110622)
        )
    } else {
        FaruExtraColors(
            isDark = false,
            backgroundTop = Color(0xFFF7EEFF),
            backgroundBottom = Color(0xFFFCF8FF),
            cardBg = Color.White,
            cardBorder = Color(0xFFD8B4FE),
            cardBorderGlow = Color(0xFFA855F7),
            assistantBubble = Color(0xFFF3E8FF),
            userBubbleStart = Color(0xFF7C3AED),
            userBubbleEnd = Color(0xFFDB2777),
            textMuted = LightOnSurfaceMuted,
            textDim = Color(0xFF7C6699),
            glowPrimary = LightPrimary,
            glowSecondary = LightSecondary,
            onlineGreen = Color(0xFF16A34A),
            navBarBg = Color(0xFFFFFFFF)
        )
    }

    CompositionLocalProvider(LocalFaruColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = FaruShapes,
            content = content
        )
    }
}
