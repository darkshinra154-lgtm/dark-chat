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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

@Immutable
data class ChatPalette(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val themePreset: String,
    val outgoingBubble: Color,
    val outgoingBubbleText: Color,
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
    val surfaceElevated: Color,
    val chatWallpaper: String,
    val wallpaperOpacity: Float
)

val LocalChatPalette = staticCompositionLocalOf {
    ChatPalette(
        isDark = true,
        isAmoled = false,
        themePreset = "emerald",
        outgoingBubble = BubbleOutgoingDark,
        outgoingBubbleText = TextDarkPrimary,
        incomingBubble = BubbleIncomingDark,
        systemBubble = BubbleSystemDark,
        aiBubble = BubbleAiDark,
        divider = EmeraldDarkBorder,
        pillNavBg = EmeraldDarkSurface,
        readTick = ReadTickBlue,
        warning = WarningAmber,
        danger = DangerCoral,
        onlineDot = EmeraldMintGlow,
        mutedText = TextDarkSecondary,
        surfaceElevated = EmeraldDarkSurfaceHigh,
        chatWallpaper = "pattern",
        wallpaperOpacity = 0.35f
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun DigitalChatTheme(
    themeMode: String = "dark",
    themePreset: String = "emerald",
    bubbleColor: String = "default",
    chatWallpaper: String = "pattern",
    wallpaperOpacity: Float = 0.35f,
    content: @Composable () -> Unit
) {
    val isAmoled = themeMode == "amoled"
    val useDark = when (themeMode) {
        "light" -> false
        "system" -> isSystemInDarkTheme()
        else -> true
    }

    val preset = ThemePresets.find { it.id == themePreset } ?: ThemePresets.first()
    val customBubble = BubbleColorOptions.find { it.id == bubbleColor }

    val resolvedOutgoing = when {
        bubbleColor == "default" || customBubble == null -> if (useDark) preset.bubbleOutDark else preset.bubbleOutLight
        useDark -> customBubble.dark
        else -> customBubble.light
    }
    val resolvedOutText = if (resolvedOutgoing.luminance() > 0.48f) TextLightPrimary else TextDarkPrimary

    val bg = when {
        isAmoled -> AmoledBg
        useDark -> EmeraldDarkBg
        else -> EmeraldLightBg
    }
    val surface = when {
        isAmoled -> AmoledSurface
        useDark -> EmeraldDarkSurface
        else -> EmeraldLightSurface
    }
    val surfaceHigh = when {
        isAmoled -> AmoledSurfaceHigh
        useDark -> EmeraldDarkSurfaceHigh
        else -> EmeraldLightSurfaceHigh
    }
    val surfaceHighest = when {
        isAmoled -> AmoledSurfaceHighest
        useDark -> EmeraldDarkSurfaceHighest
        else -> Color(0xFFE9EDEF)
    }
    val border = when {
        isAmoled -> AmoledBorder
        useDark -> EmeraldDarkBorder
        else -> EmeraldLightBorder
    }

    val colors = if (useDark) {
        darkColorScheme(
            primary = preset.primaryDark,
            onPrimary = if (preset.primaryDark.luminance() > 0.45f) Color(0xFF0A1412) else Color.White,
            primaryContainer = preset.containerDark,
            onPrimaryContainer = Color(0xFFF1F5F9),
            secondary = preset.primaryDark,
            onSecondary = Color(0xFF0A1412),
            secondaryContainer = surfaceHighest,
            onSecondaryContainer = TextDarkPrimary,
            background = bg,
            onBackground = TextDarkPrimary,
            surface = surface,
            onSurface = TextDarkPrimary,
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = TextDarkSecondary,
            outline = border,
            error = DangerCoral,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = preset.primaryLight,
            onPrimary = Color.White,
            primaryContainer = preset.containerLight,
            onPrimaryContainer = TextLightPrimary,
            secondary = preset.primaryLight,
            onSecondary = Color.White,
            secondaryContainer = surfaceHigh,
            onSecondaryContainer = TextLightPrimary,
            background = bg,
            onBackground = TextLightPrimary,
            surface = surface,
            onSurface = TextLightPrimary,
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = TextLightSecondary,
            outline = border,
            error = DangerCoral,
            onError = Color.White
        )
    }

    val palette = ChatPalette(
        isDark = useDark,
        isAmoled = isAmoled,
        themePreset = preset.id,
        outgoingBubble = resolvedOutgoing,
        outgoingBubbleText = resolvedOutText,
        incomingBubble = if (useDark) (if (isAmoled) AmoledSurfaceHigh else BubbleIncomingDark) else BubbleIncomingLight,
        systemBubble = if (useDark) (if (isAmoled) AmoledSurfaceHigh else BubbleSystemDark) else BubbleSystemLight,
        aiBubble = if (useDark) preset.containerDark.copy(alpha = 0.55f) else preset.containerLight.copy(alpha = 0.7f),
        divider = border,
        pillNavBg = surface,
        readTick = ReadTickBlue,
        warning = WarningAmber,
        danger = DangerCoral,
        onlineDot = preset.primaryDark,
        mutedText = if (useDark) TextDarkSecondary else TextLightSecondary,
        surfaceElevated = surfaceHigh,
        chatWallpaper = chatWallpaper,
        wallpaperOpacity = wallpaperOpacity.coerceIn(0.05f, 1f)
    )

    CompositionLocalProvider(LocalChatPalette provides palette) {
        MaterialTheme(
            colorScheme = colors,
            typography = DigitalChatTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
