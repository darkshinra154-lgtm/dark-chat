package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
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
    val viewedRing: Color,
    val glassStroke: Color,
    val auroraAccent: Color
)

val LocalDarkChatColors = staticCompositionLocalOf {
    DarkChatColors(
        sentBubble = SentBubbleDark,
        receivedBubble = ReceivedBubbleDark,
        onSentBubble = ObsidianTextPrimary,
        onReceivedBubble = ObsidianTextPrimary,
        onlineDot = SignalEmeraldBright,
        unreadBadge = SignalEmerald,
        onUnreadBadge = Color(0xFF04140D),
        warning = SignalAmber,
        verifiedBadge = SignalEmeraldBright,
        readTickBlue = ReadReceiptBlue,
        chatCanvasTop = ChatWallpaperDark,
        chatCanvasBottom = ChatWallpaperBottomDark,
        wallpaperDoodle = ChatWallpaperDoodleDark,
        topBarContainer = ObsidianSurface,
        divider = ObsidianDivider,
        sectionGap = ObsidianSectionGap,
        searchPill = ObsidianSurfaceHigh,
        viewedRing = Color(0xFF4F6472),
        glassStroke = Color.White.copy(alpha = 0.08f),
        auroraAccent = SignalVioletAccent
    )
}

private val DigitalChatDarkColorScheme = darkColorScheme(
    primary = SignalEmerald,
    onPrimary = Color(0xFF04160E),
    primaryContainer = SignalEmeraldContainer,
    onPrimaryContainer = SignalEmeraldOnContainer,
    secondary = SignalTealSecondary,
    onSecondary = Color(0xFF031F2D),
    secondaryContainer = Color(0xFF0D3145),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = SignalVioletAccent,
    onTertiary = Color.White,
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = Color(0xFF040709),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF233540),
    outline = ObsidianOutline,
    outlineVariant = ObsidianDivider,
    error = SignalCoralDanger,
    onError = Color.White,
    errorContainer = SignalCoralContainer,
    onErrorContainer = Color(0xFFFFCFD8)
)

private val DigitalChatLightColorScheme = lightColorScheme(
    primary = ForestEmerald,
    onPrimary = Color.White,
    primaryContainer = ForestEmeraldContainer,
    onPrimaryContainer = ForestEmeraldOnContainer,
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = AlabasterTextPrimary,
    surface = AlabasterSurface,
    onSurface = AlabasterTextPrimary,
    surfaceVariant = AlabasterSurfaceHigh,
    onSurfaceVariant = AlabasterTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF3F7F5),
    surfaceContainer = AlabasterSurfaceHigh,
    surfaceContainerHigh = AlabasterSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD2DFDB),
    outline = AlabasterOutline,
    outlineVariant = AlabasterDivider,
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF4C0519)
)

val DarkChatShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

enum class ThemeMode { DARK, LIGHT, SYSTEM }

enum class ChatFontScale(val factor: Float) {
    SMALL(0.90f),
    MEDIUM(1.0f),
    LARGE(1.14f)
}

enum class ChatWallpaperStyle {
    DEFAULT,
    EMERALD,
    MIDNIGHT,
    OCEAN,
    WARM,
    MINIMAL
}

enum class AppLanguage(
    val code: String,
    val nativeName: String,
    val englishName: String,
    val flag: String,
    val isRtl: Boolean = false
) {
    AR("ar", "العربية", "Arabic", "🇸🇦", true),
    EN("en", "English", "English", "🇺🇸", false),
    FR("fr", "Français", "French", "🇫🇷", false),
    ES("es", "Español", "Spanish", "🇪🇸", false),
    DE("de", "Deutsch", "German", "🇩🇪", false),
    TR("tr", "Türkçe", "Turkish", "🇹🇷", false),
    PT("pt", "Português", "Portuguese", "🇧🇷", false),
    IT("it", "Italiano", "Italian", "🇮🇹", false),
    RU("ru", "Русский", "Russian", "🇷🇺", false),
    ZH_CN("zh-CN", "简体中文", "Chinese (Simplified)", "🇨🇳", false),
    ZH_TW("zh-TW", "繁體中文", "Chinese (Traditional)", "🇹🇼", false),
    JA("ja", "日本語", "Japanese", "🇯🇵", false),
    KO("ko", "한국어", "Korean", "🇰🇷", false),
    HI("hi", "हिन्दी", "Hindi", "🇮🇳", false),
    UR("ur", "اردو", "Urdu", "🇵🇰", true),
    FA("fa", "فارسی", "Persian", "🇮🇷", true),
    HE("he", "עברית", "Hebrew", "🇮🇱", true),
    ID("id", "Bahasa Indonesia", "Indonesian", "🇮🇩", false),
    MS("ms", "Bahasa Melayu", "Malay", "🇲🇾", false),
    BN("bn", "বাংলা", "Bengali", "🇧🇩", false),
    NL("nl", "Nederlands", "Dutch", "🇳🇱", false),
    PL("pl", "Polski", "Polish", "🇵🇱", false),
    UK("uk", "Українська", "Ukrainian", "🇺🇦", false),
    SV("sv", "Svenska", "Swedish", "🇸🇪", false),
    NO("no", "Norsk", "Norwegian", "🇳🇴", false),
    DA("da", "Dansk", "Danish", "🇩🇰", false),
    FI("fi", "Suomi", "Finnish", "🇫🇮", false),
    EL("el", "Ελληνικά", "Greek", "🇬🇷", false),
    TH("th", "ไทย", "Thai", "🇹🇭", false),
    VI("vi", "Tiếng Việt", "Vietnamese", "🇻🇳", false),
    SW("sw", "Kiswahili", "Swahili", "🇰🇪", false),
    TL("tl", "Filipino", "Filipino", "🇵🇭", false),
    CS("cs", "Čeština", "Czech", "🇨🇿", false),
    RO("ro", "Română", "Romanian", "🇷🇴", false),
    HU("hu", "Magyar", "Hungarian", "🇭🇺", false),
    CA("ca", "Català", "Catalan", "🇪🇸", false),
    HR("hr", "Hrvatski", "Croatian", "🇭🇷", false),
    SR("sr", "Српски", "Serbian", "🇷🇸", false),
    SK("sk", "Slovenčina", "Slovak", "🇸🇰", false),
    BG("bg", "Български", "Bulgarian", "🇧🇬", false),
    SQ("sq", "Shqip", "Albanian", "🇦🇱", false),
    KU("ku", "کوردی", "Kurdish (Sorani)", "🇮🇶", true),
    PS("ps", "پښتو", "Pashto", "🇦🇫", true),
    AM("am", "አማርኛ", "Amharic", "🇪🇹", false),
    HA("ha", "Hausa", "Hausa", "🇳🇬", false),
    SO("so", "Soomaali", "Somali", "🇸🇴", false),
    AZ("az", "Azərbaycanca", "Azerbaijani", "🇦🇿", false),
    KA("ka", "ქართული", "Georgian", "🇬🇪", false),
    UZ("uz", "Oʻzbekcha", "Uzbek", "🇺🇿", false),
    KK("kk", "Қазақша", "Kazakh", "🇰🇿", false),
    TA("ta", "தமிழ்", "Tamil", "🇮🇳", false),
    TE("te", "తెలుగు", "Telugu", "🇮🇳", false),
    MR("mr", "मराठी", "Marathi", "🇮🇳", false),
    GU("gu", "ગુજરાતી", "Gujarati", "🇮🇳", false),
    PA("pa", "ਪੰਜਾਬੀ", "Punjabi", "🇮🇳", false),
    MY("my", "မြန်မာ", "Burmese", "🇲🇲", false),
    KM("km", "ខ្មែរ", "Khmer", "🇰🇭", false),
    LO("lo", "ລາວ", "Lao", "🇱🇦", false),
    NE("ne", "नेपाली", "Nepali", "🇳🇵", false),
    SI("si", "සිංහල", "Sinhala", "🇱🇰", false),
    ET("et", "Eesti", "Estonian", "🇪🇪", false),
    LV("lv", "Latviešu", "Latvian", "🇱🇻", false),
    LT("lt", "Lietuvių", "Lithuanian", "🇱🇹", false),
    SL("sl", "Slovenščina", "Slovenian", "🇸🇮", false),
    IS("is", "Íslenska", "Icelandic", "🇮🇸", false),
    AF("af", "Afrikaans", "Afrikaans", "🇿🇦", false),
    GA("ga", "Gaeilge", "Irish", "🇮🇪", false),
    CY("cy", "Cymraeg", "Welsh", "🏴", false),
    MT("mt", "Malti", "Maltese", "🇲🇹", false),
    EU("eu", "Euskara", "Basque", "🇪🇸", false),
    GL("gl", "Galego", "Galician", "🇪🇸", false),
    HY("hy", "Հայերեն", "Armenian", "🇦🇲", false),
    MN("mn", "Монгол", "Mongolian", "🇲🇳", false),
    YO("yo", "Yorùbá", "Yoruba", "🇳🇬", false),
    IG("ig", "Igbo", "Igbo", "🇳🇬", false),
    ZU("zu", "isiZulu", "Zulu", "🇿🇦", false);

    companion object {
        fun fromStored(raw: String?): AppLanguage {
            if (raw.isNullOrBlank()) return AR
            return entries.firstOrNull { it.name.equals(raw, true) || it.code.equals(raw, true) } ?: AR
        }
    }
}

private fun scaleTextUnit(unit: TextUnit, factor: Float): TextUnit =
    if (unit.isSp) unit * factor else unit

private fun TextStyle.scaled(factor: Float): TextStyle =
    if (factor == 1f) this else copy(
        fontSize = scaleTextUnit(fontSize, factor),
        lineHeight = scaleTextUnit(lineHeight, factor)
    )

private fun Typography.scaled(factor: Float): Typography =
    if (factor == 1f) this else copy(
        bodyLarge = bodyLarge.scaled(factor),
        bodyMedium = bodyMedium.scaled(factor),
        bodySmall = bodySmall.scaled(factor),
        titleMedium = titleMedium.scaled(factor),
        labelLarge = labelLarge.scaled(factor)
    )

@Composable
fun DarkChatTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    language: AppLanguage = AppLanguage.AR,
    fontScale: ChatFontScale = ChatFontScale.MEDIUM,
    wallpaperStyle: ChatWallpaperStyle = ChatWallpaperStyle.DEFAULT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) DigitalChatDarkColorScheme else DigitalChatLightColorScheme

    val (canvasTop, canvasBottom, doodle) = when (wallpaperStyle) {
        ChatWallpaperStyle.DEFAULT -> if (isDark) Triple(ChatWallpaperDark, ChatWallpaperBottomDark, ChatWallpaperDoodleDark)
            else Triple(ChatWallpaperLight, ChatWallpaperBottomLight, ChatWallpaperDoodleLight)
        ChatWallpaperStyle.EMERALD -> if (isDark) Triple(Color(0xFF06251F), Color(0xFF041714), Color(0xFF18D67E).copy(alpha = 0.14f))
            else Triple(Color(0xFFD5F2E6), Color(0xFFBEE7D6), Color(0xFF059669).copy(alpha = 0.14f))
        ChatWallpaperStyle.MIDNIGHT -> if (isDark) Triple(Color(0xFF090E1E), Color(0xFF050814), Color(0xFF6366F1).copy(alpha = 0.16f))
            else Triple(Color(0xFFE0E7FF), Color(0xFFCBD5FC), Color(0xFF4F46E5).copy(alpha = 0.12f))
        ChatWallpaperStyle.OCEAN -> if (isDark) Triple(Color(0xFF051C28), Color(0xFF031119), Color(0xFF38BDF8).copy(alpha = 0.15f))
            else Triple(Color(0xFFE0F2FE), Color(0xFFC5E8FA), Color(0xFF0284C7).copy(alpha = 0.13f))
        ChatWallpaperStyle.WARM -> if (isDark) Triple(Color(0xFF1E1410), Color(0xFF140D0A), Color(0xFFF59E0B).copy(alpha = 0.14f))
            else Triple(Color(0xFFFBF3E8), Color(0xFFF1E3D0), Color(0xFFD97706).copy(alpha = 0.13f))
        ChatWallpaperStyle.MINIMAL -> if (isDark) Triple(ObsidianBg, ObsidianBg, Color.Transparent)
            else Triple(AlabasterBg, AlabasterBg, Color.Transparent)
    }

    val extras = if (isDark) {
        DarkChatColors(
            sentBubble = SentBubbleDark,
            receivedBubble = ReceivedBubbleDark,
            onSentBubble = ObsidianTextPrimary,
            onReceivedBubble = ObsidianTextPrimary,
            onlineDot = SignalEmeraldBright,
            unreadBadge = SignalEmerald,
            onUnreadBadge = Color(0xFF04140D),
            warning = SignalAmber,
            verifiedBadge = SignalEmeraldBright,
            readTickBlue = ReadReceiptBlue,
            chatCanvasTop = canvasTop,
            chatCanvasBottom = canvasBottom,
            wallpaperDoodle = doodle,
            topBarContainer = ObsidianBg,
            divider = ObsidianDivider,
            sectionGap = ObsidianSectionGap,
            searchPill = ObsidianSurfaceHigh,
            viewedRing = Color(0xFF4F6472),
            glassStroke = Color.White.copy(alpha = 0.08f),
            auroraAccent = SignalVioletAccent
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
            warning = Color(0xFFD97706),
            verifiedBadge = ForestEmerald,
            readTickBlue = Color(0xFF0284C7),
            chatCanvasTop = canvasTop,
            chatCanvasBottom = canvasBottom,
            wallpaperDoodle = doodle,
            topBarContainer = AlabasterBg,
            divider = AlabasterDivider,
            sectionGap = AlabasterSectionGap,
            searchPill = Color.White,
            viewedRing = Color(0xFF9EB0AC),
            glassStroke = Color(0xFF0D1B1E).copy(alpha = 0.07f),
            auroraAccent = Color(0xFF7C3AED)
        )
    }
    val context = LocalContext.current
    val baseTypography = remember(context) { resolveDarkChatTypography(context) }
    val typography = remember(baseTypography, fontScale) { baseTypography.scaled(fontScale.factor) }
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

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
