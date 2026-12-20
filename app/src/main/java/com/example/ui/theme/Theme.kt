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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class DarkChatColors(
    val sentBubble: Color,
    val receivedBubble: Color,
    val onSentBubble: Color,
    val onReceivedBubble: Color,
    val onlineDot: Color,
    val unreadBadge: Color,
    val onUnreadBadge: Color,
    val warning: Color,
    val verifiedBadge: Color,
    val chatCanvasTop: Color,
    val chatCanvasBottom: Color
)

val LocalDarkChatColors = staticCompositionLocalOf {
    DarkChatColors(
        sentBubble = SentBubbleDark,
        receivedBubble = ReceivedBubbleDark,
        onSentBubble = ObsidianTextPrimary,
        onReceivedBubble = ObsidianTextPrimary,
        onlineDot = SignalEmerald,
        unreadBadge = SignalEmerald,
        onUnreadBadge = Color(0xFF03211B),
        warning = SignalAmber,
        verifiedBadge = SignalEmerald,
        chatCanvasTop = ObsidianBg,
        chatCanvasBottom = Color(0xFF0D141A)
    )
}

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = SignalEmerald,
    onPrimary = Color(0xFF03211B),
    primaryContainer = SignalEmeraldContainer,
    onPrimaryContainer = SignalEmeraldOnContainer,
    secondary = SignalTealSecondary,
    onSecondary = Color(0xFF04242A),
    secondaryContainer = Color(0xFF13333A),
    onSecondaryContainer = Color(0xFFB5F0F7),
    tertiary = SignalAmber,
    onTertiary = Color(0xFF2B1C00),
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = Color(0xFF080C0F),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2B3C4B),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1F2B34),
    error = SignalCoralDanger,
    onError = Color(0xFF33060C),
    errorContainer = SignalCoralContainer,
    onErrorContainer = Color(0xFFFFD6DA)
)

private val AlabasterLightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = ForestEmeraldContainer,
    onPrimaryContainer = ForestEmeraldOnContainer,
    secondary = Color(0xFF0D7C8C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDEFF4),
    onSecondaryContainer = Color(0xFF052E34),
    tertiary = Color(0xFFB4690E),
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = AlabasterTextPrimary,
    surface = AlabasterSurface,
    onSurface = AlabasterTextPrimary,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = AlabasterTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FBFC),
    surfaceContainer = AlabasterSurfaceHigh,
    surfaceContainerHigh = AlabasterSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD2DDE5),
    outline = AlabasterOutline,
    outlineVariant = Color(0xFFE3EAF0),
    error = Color(0xFFC93041),
    onError = Color.White,
    errorContainer = Color(0xFFFFDDE1),
    onErrorContainer = Color(0xFF410009)
)

val DarkChatShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode { DARK, LIGHT, SYSTEM }
enum class AppLanguage(val code: String) { AR("ar"), EN("en") }

@Composable
fun DarkChatTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    language: AppLanguage = AppLanguage.AR,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) ObsidianDarkColorScheme else AlabasterLightColorScheme
    val extras = if (isDark) {
        DarkChatColors(
            sentBubble = SentBubbleDark,
            receivedBubble = ReceivedBubbleDark,
            onSentBubble = ObsidianTextPrimary,
            onReceivedBubble = ObsidianTextPrimary,
            onlineDot = SignalEmerald,
            unreadBadge = SignalEmerald,
            onUnreadBadge = Color(0xFF03211B),
            warning = SignalAmber,
            verifiedBadge = SignalEmerald,
            chatCanvasTop = ObsidianBg,
            chatCanvasBottom = Color(0xFF0D151B)
        )
    } else {
        DarkChatColors(
            sentBubble = SentBubbleLight,
            receivedBubble = ReceivedBubbleLight,
            onSentBubble = AlabasterTextPrimary,
            onReceivedBubble = AlabasterTextPrimary,
            onlineDot = ForestEmerald,
            unreadBadge = ForestEmerald,
            onUnreadBadge = Color.White,
            warning = Color(0xFFB4690E),
            verifiedBadge = ForestEmerald,
            chatCanvasTop = AlabasterBg,
            chatCanvasBottom = Color(0xFFECF1F4)
        )
    }
    val context = LocalContext.current
    val typography = remember(context) { resolveDarkChatTypography(context) }
    val layoutDirection = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalDarkChatColors provides extras,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = DarkChatShapes,
            content = content
        )
    }
}

object DarkChatThemeDefaults {
    val colors: DarkChatColors
        @Composable get() = LocalDarkChatColors.current
}
