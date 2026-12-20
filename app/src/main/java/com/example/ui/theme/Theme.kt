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
    val readTickBlue: Color,
    val chatCanvasTop: Color,
    val chatCanvasBottom: Color,
    val wallpaperDoodle: Color,
    val topBarContainer: Color,
    val divider: Color,
    val sectionGap: Color,
    val searchPill: Color,
    val viewedRing: Color
)

val LocalDarkChatColors = staticCompositionLocalOf {
    DarkChatColors(
        sentBubble = SentBubbleDark,
        receivedBubble = ReceivedBubbleDark,
        onSentBubble = ObsidianTextPrimary,
        onReceivedBubble = ObsidianTextPrimary,
        onlineDot = SignalEmeraldBright,
        unreadBadge = SignalEmeraldBright,
        onUnreadBadge = Color(0xFF0B1014),
        warning = SignalAmber,
        verifiedBadge = SignalEmeraldBright,
        readTickBlue = ReadReceiptBlue,
        chatCanvasTop = ChatWallpaperDark,
        chatCanvasBottom = ChatWallpaperDark,
        wallpaperDoodle = ChatWallpaperDoodleDark,
        topBarContainer = ObsidianSurface,
        divider = ObsidianDivider,
        sectionGap = ObsidianSectionGap,
        searchPill = ObsidianSurfaceHigh,
        viewedRing = Color(0xFF667781)
    )
}

private val WhatsAppDarkColorScheme = darkColorScheme(
    primary = SignalEmerald,
    onPrimary = Color(0xFF0B1014),
    primaryContainer = SignalEmeraldContainer,
    onPrimaryContainer = SignalEmeraldOnContainer,
    secondary = SignalTealSecondary,
    onSecondary = Color(0xFF04242A),
    secondaryContainer = Color(0xFF1A3A47),
    onSecondaryContainer = Color(0xFFBDE8FA),
    tertiary = SignalAmber,
    onTertiary = Color(0xFF2B1C00),
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = Color(0xFF070B0E),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2A3942),
    outline = ObsidianOutline,
    outlineVariant = ObsidianDivider,
    error = SignalCoralDanger,
    onError = Color.White,
    errorContainer = SignalCoralContainer,
    onErrorContainer = Color(0xFFFFD6DA)
)

private val WhatsAppLightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = ForestEmeraldContainer,
    onPrimaryContainer = ForestEmeraldOnContainer,
    secondary = Color(0xFF027EB5),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5F0FC),
    onSecondaryContainer = Color(0xFF042E40),
    tertiary = Color(0xFFB4690E),
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = AlabasterTextPrimary,
    surface = AlabasterSurface,
    onSurface = AlabasterTextPrimary,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = AlabasterTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainer = AlabasterSurfaceHigh,
    surfaceContainerHigh = AlabasterSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD9DEE1),
    outline = AlabasterOutline,
    outlineVariant = AlabasterDivider,
    error = Color(0xFFD93025),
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
    val colorScheme = if (isDark) WhatsAppDarkColorScheme else WhatsAppLightColorScheme
    val extras = if (isDark) {
        DarkChatColors(
            sentBubble = SentBubbleDark,
            receivedBubble = ReceivedBubbleDark,
            onSentBubble = ObsidianTextPrimary,
            onReceivedBubble = ObsidianTextPrimary,
            onlineDot = SignalEmeraldBright,
            unreadBadge = SignalEmeraldBright,
            onUnreadBadge = Color(0xFF0B1014),
            warning = SignalAmber,
            verifiedBadge = SignalEmeraldBright,
            readTickBlue = ReadReceiptBlue,
            chatCanvasTop = ChatWallpaperDark,
            chatCanvasBottom = Color(0xFF0E151A),
            wallpaperDoodle = ChatWallpaperDoodleDark,
            topBarContainer = ObsidianSurface,
            divider = ObsidianDivider,
            sectionGap = ObsidianSectionGap,
            searchPill = ObsidianSurfaceHigh,
            viewedRing = Color(0xFF667781)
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
            readTickBlue = ReadReceiptBlue,
            chatCanvasTop = ChatWallpaperLight,
            chatCanvasBottom = ChatWallpaperLight,
            wallpaperDoodle = ChatWallpaperDoodleLight,
            topBarContainer = AlabasterSurface,
            divider = AlabasterDivider,
            sectionGap = AlabasterSectionGap,
            searchPill = AlabasterSurfaceHigh,
            viewedRing = Color(0xFFADB8BF)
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
