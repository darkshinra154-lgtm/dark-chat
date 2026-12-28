package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Flat Calm Material 3 — Dark Surfaces (Modern WhatsApp-inspired Charcoal/Teal)
val EmeraldDarkBg = Color(0xFF0B141A)
val EmeraldDarkSurface = Color(0xFF111B21)
val EmeraldDarkSurfaceHigh = Color(0xFF1F2C34)
val EmeraldDarkSurfaceHighest = Color(0xFF233138)
val EmeraldDarkBorder = Color(0xFF222E35)

// True AMOLED Pure Black Surfaces
val AmoledBg = Color(0xFF000000)
val AmoledSurface = Color(0xFF0A0F12)
val AmoledSurfaceHigh = Color(0xFF151C21)
val AmoledSurfaceHighest = Color(0xFF1E262C)
val AmoledBorder = Color(0xFF1C252B)

// Flat Calm Material 3 — Light Surfaces (Clean Crisp WhatsApp White/Porcelain)
val EmeraldLightBg = Color(0xFFF0F2F5)
val EmeraldLightSurface = Color(0xFFFFFFFF)
val EmeraldLightSurfaceHigh = Color(0xFFF5F6F6)
val EmeraldLightBorder = Color(0xFFE4E7EA)

// Preset Theme Accents (6 rich, calm WhatsApp-inspired palettes)
data class ThemePresetSpec(
    val id: String,
    val labelAr: String,
    val primaryLight: Color,
    val primaryDark: Color,
    val containerLight: Color,
    val containerDark: Color,
    val bubbleOutLight: Color,
    val bubbleOutDark: Color
)

val ThemePresets = listOf(
    ThemePresetSpec(
        id = "emerald",
        labelAr = "زمردي",
        primaryLight = Color(0xFF008069),
        primaryDark = Color(0xFF00A884),
        containerLight = Color(0xFFD9FDD3),
        containerDark = Color(0xFF005C4B),
        bubbleOutLight = Color(0xFFD9FDD3),
        bubbleOutDark = Color(0xFF005C4B)
    ),
    ThemePresetSpec(
        id = "ocean",
        labelAr = "محيطي",
        primaryLight = Color(0xFF0369A1),
        primaryDark = Color(0xFF38BDF8),
        containerLight = Color(0xFFE0F2FE),
        containerDark = Color(0xFF0C4A6E),
        bubbleOutLight = Color(0xFFDBEAFE),
        bubbleOutDark = Color(0xFF0E4B68)
    ),
    ThemePresetSpec(
        id = "indigo",
        labelAr = "نيلي",
        primaryLight = Color(0xFF4338CA),
        primaryDark = Color(0xFF818CF8),
        containerLight = Color(0xFFE0E7FF),
        containerDark = Color(0xFF312E81),
        bubbleOutLight = Color(0xFFE0E7FF),
        bubbleOutDark = Color(0xFF2D2E6B)
    ),
    ThemePresetSpec(
        id = "sunset",
        labelAr = "غروب",
        primaryLight = Color(0xFFB45309),
        primaryDark = Color(0xFFFBBF24),
        containerLight = Color(0xFFFEF3C7),
        containerDark = Color(0xFF78350F),
        bubbleOutLight = Color(0xFFFEF3C7),
        bubbleOutDark = Color(0xFF5C3A16)
    ),
    ThemePresetSpec(
        id = "rose",
        labelAr = "وردي",
        primaryLight = Color(0xFFBE123C),
        primaryDark = Color(0xFFFB7185),
        containerLight = Color(0xFFFFE4E6),
        containerDark = Color(0xFF881337),
        bubbleOutLight = Color(0xFFFFE4E6),
        bubbleOutDark = Color(0xFF5F2134)
    ),
    ThemePresetSpec(
        id = "graphite",
        labelAr = "جرافيت",
        primaryLight = Color(0xFF334155),
        primaryDark = Color(0xFF94A3B8),
        containerLight = Color(0xFFE2E8F0),
        containerDark = Color(0xFF334155),
        bubbleOutLight = Color(0xFFE2E8F0),
        bubbleOutDark = Color(0xFF2B3540)
    )
)

data class BubbleColorOption(
    val id: String,
    val labelAr: String,
    val dark: Color,
    val light: Color
)

val BubbleColorOptions = listOf(
    BubbleColorOption("default", "افتراضي", Color(0xFF005C4B), Color(0xFFD9FDD3)),
    BubbleColorOption("jade", "يشم", Color(0xFF005C4B), Color(0xFFD9FDD3)),
    BubbleColorOption("ocean", "سماوي", Color(0xFF0B4F6C), Color(0xFFDCEEFF)),
    BubbleColorOption("plum", "أرجواني", Color(0xFF4A2E5C), Color(0xFFF1E4FA)),
    BubbleColorOption("amber", "عنبري", Color(0xFF6B4412), Color(0xFFFFF1D6)),
    BubbleColorOption("rose", "مرجاني", Color(0xFF6B263B), Color(0xFFFFE4EC)),
    BubbleColorOption("graphite", "رمادي", Color(0xFF2B343B), Color(0xFFE7ECEF))
)

data class WallpaperOption(
    val id: String,
    val labelAr: String,
    val tintLight: Color,
    val tintDark: Color,
    val usesPattern: Boolean = false
)

val WallpaperOptions = listOf(
    WallpaperOption("pattern", "نمط هادئ", Color(0xFFEFEAE2), Color(0xFF0B141A), usesPattern = true),
    WallpaperOption("solid_calm", "صافي", Color(0xFFF4F6F8), Color(0xFF0D1418)),
    WallpaperOption("mint_mist", "نعناع", Color(0xFFE8F5EE), Color(0xFF0A1B18)),
    WallpaperOption("sky_breeze", "نسيم", Color(0xFFE7F1FB), Color(0xFF0B1824)),
    WallpaperOption("warm_sand", "رملي", Color(0xFFF5EEE4), Color(0xFF1A1612)),
    WallpaperOption("midnight", "ليلي", Color(0xFFECEFF4), Color(0xFF070B12))
)

// Backwards-compatible semantic defaults
val EmeraldPrimary = Color(0xFF00A884)
val EmeraldPrimaryDeep = Color(0xFF008069)
val EmeraldLightPrimary = Color(0xFF008069)
val EmeraldMintGlow = Color(0xFF25D366)
val EmeraldForest = Color(0xFF064E3B)

val BubbleOutgoingDark = Color(0xFF005C4B)
val BubbleIncomingDark = Color(0xFF202C33)
val BubbleOutgoingLight = Color(0xFFD9FDD3)
val BubbleIncomingLight = Color(0xFFFFFFFF)
val BubbleSystemDark = Color(0xFF182229)
val BubbleSystemLight = Color(0xFFE1F2EA)
val BubbleAiDark = Color(0xFF102A28)
val BubbleAiLight = Color(0xFFE8FAF3)

// Text Colors
val TextDarkPrimary = Color(0xFFE9EDEF)
val TextDarkSecondary = Color(0xFF8696A0)
val TextLightPrimary = Color(0xFF111B21)
val TextLightSecondary = Color(0xFF667781)

// Semantic Status
val ReadTickBlue = Color(0xFF53BDEB)
val WarningAmber = Color(0xFFF59E0B)
val DangerCoral = Color(0xFFEA4335)
val StatusRingFresh = Color(0xFF25D366)
val StatusRingViewed = Color(0xFF667781)
