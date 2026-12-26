package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ChatPalette(
    val isDark: Boolean,
    val outgoingBubble: Color,
    val incomingBubble: Color,
    val systemBubble: Color,
    val aiBubble: Color,
    val divider: Color,
    val pillNavBg: Color,
    val readTick: Color,
    val warning: Color,
    val danger: Color,
    val onlineDot: Color,
    val mutedText: Color,
    val surfaceElevated: Color
)

private val DarkChatPalette = ChatPalette(
    isDark = true,
    outgoingBubble = BubbleOutgoingDark,
    incomingBubble = BubbleIncomingDark,
    systemBubble = BubbleSystemDark,
    aiBubble = BubbleAiDark,
    divider = EmeraldDarkBorder,
    pillNavBg = EmeraldDarkSurfaceHigh,
    readTick = ReadTickBlue,
    warning = WarningAmber,
    danger = DangerCoral,
    onlineDot = EmeraldMintGlow,
    mutedText = TextDarkSecondary,
    surfaceElevated = EmeraldDarkSurfaceHigh
)

private val LightChatPalette = ChatPalette(
    isDark = false,
    outgoingBubble = BubbleOutgoingLight,
    incomingBubble = BubbleIncomingLight,
    systemBubble = BubbleSystemLight,
    aiBubble = BubbleAiLight,
    divider = EmeraldLightBorder,
    pillNavBg = EmeraldLightSurface,
    readTick = ReadTickBlue,
    warning = WarningAmber,
    danger = DangerCoral,
    onlineDot = EmeraldPrimary,
    mutedText = TextLightSecondary,
    surfaceElevated = EmeraldLightSurfaceHigh
)

val LocalChatPalette = staticCompositionLocalOf { DarkChatPalette }

private val DarkScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF04261B),
    primaryContainer = EmeraldForest,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = EmeraldMintGlow,
    onSecondary = Color(0xFF052E20),
    secondaryContainer = EmeraldDarkSurfaceHighest,
    onSecondaryContainer = TextDarkPrimary,
    background = EmeraldDarkBg,
    onBackground = TextDarkPrimary,
    surface = EmeraldDarkSurface,
    onSurface = TextDarkPrimary,
    surfaceVariant = EmeraldDarkSurfaceHigh,
    onSurfaceVariant = TextDarkSecondary,
    outline = EmeraldDarkBorder,
    error = DangerCoral,
    onError = Color.White
)

private val LightScheme = lightColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF043927),
    secondary = EmeraldPrimary,
    onSecondary = Color.White,
    secondaryContainer = EmeraldLightSurfaceHigh,
    onSecondaryContainer = TextLightPrimary,
    background = EmeraldLightBg,
    onBackground = TextLightPrimary,
    surface = EmeraldLightSurface,
    onSurface = TextLightPrimary,
    surfaceVariant = EmeraldLightSurfaceHigh,
    onSurfaceVariant = TextLightSecondary,
    outline = EmeraldLightBorder,
    error = DangerCoral,
    onError = Color.White
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun DigitalChatTheme(
    themeMode: String = "dark",
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        "light" -> false
        "system" -> isSystemInDarkTheme()
        else -> true
    }
    val colors = if (useDark) DarkScheme else LightScheme
    val palette = if (useDark) DarkChatPalette else LightChatPalette

    CompositionLocalProvider(LocalChatPalette provides palette) {
        MaterialTheme(
            colorScheme = colors,
            typography = DigitalChatTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
