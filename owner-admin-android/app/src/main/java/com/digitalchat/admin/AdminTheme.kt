package com.digitalchat.admin

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val AdminBg = Color(0xFF070D0C)
val AdminSurface = Color(0xFF0F1917)
val AdminSurfaceHigh = Color(0xFF152320)
val AdminBorder = Color(0xFF1F3430)
val AdminEmerald = Color(0xFF10B981)
val AdminMint = Color(0xFF34D399)
val AdminTextPrimary = Color(0xFFEAF4F1)
val AdminTextMuted = Color(0xFF8CA69F)
val AdminAmber = Color(0xFFF59E0B)
val AdminDanger = Color(0xFFEF4444)

private val AdminDisplayFont = FontFamily(
    Font(R.font.readex_pro, FontWeight.Normal),
    Font(R.font.readex_pro, FontWeight.SemiBold),
    Font(R.font.readex_pro, FontWeight.Bold)
)
private val AdminBodyFont = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold)
)
val AdminMonoFont = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

private val AdminColors = darkColorScheme(
    primary = AdminEmerald,
    onPrimary = Color(0xFF032319),
    primaryContainer = Color(0xFF064E3B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = AdminMint,
    background = AdminBg,
    onBackground = AdminTextPrimary,
    surface = AdminSurface,
    onSurface = AdminTextPrimary,
    surfaceVariant = AdminSurfaceHigh,
    onSurfaceVariant = AdminTextMuted,
    outline = AdminBorder,
    error = AdminDanger,
    onError = Color.White
)

private val AdminTypography = Typography(
    headlineSmall = TextStyle(fontFamily = AdminDisplayFont, fontWeight = FontWeight.Bold, fontSize = 21.sp),
    titleLarge = TextStyle(fontFamily = AdminDisplayFont, fontWeight = FontWeight.Bold, fontSize = 19.sp),
    titleMedium = TextStyle(fontFamily = AdminDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = AdminBodyFont, fontSize = 15.sp),
    bodyMedium = TextStyle(fontFamily = AdminBodyFont, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = AdminBodyFont, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = AdminDisplayFont, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = AdminBodyFont, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = AdminBodyFont, fontSize = 11.sp)
)

@Composable
fun DigitalChatAdminTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AdminColors,
        typography = AdminTypography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(22.dp)
        ),
        content = content
    )
}
