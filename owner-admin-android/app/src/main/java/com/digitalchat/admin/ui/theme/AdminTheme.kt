package com.digitalchat.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val EmeraldPrimary = Color(0xFF21C063)
val EmeraldDeep = Color(0xFF1DAA61)
val GoldAccent = Color(0xFFF5C451)
val DangerRed = Color(0xFFEA4335)
val WarningAmber = Color(0xFFF59E0B)
val InfoBlue = Color(0xFF53BDEB)

private val AdminDarkColors = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF04160E),
    primaryContainer = Color(0xFF103529),
    onPrimaryContainer = Color(0xFFD9FDD3),
    secondary = GoldAccent,
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = Color(0xFF3E2D07),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = InfoBlue,
    onTertiary = Color(0xFF031F2D),
    background = Color(0xFF0B141A),
    onBackground = Color(0xFFE9EDEF),
    surface = Color(0xFF0B141A),
    onSurface = Color(0xFFE9EDEF),
    surfaceVariant = Color(0xFF1F2C34),
    onSurfaceVariant = Color(0xFF8696A0),
    surfaceContainerLowest = Color(0xFF070E12),
    surfaceContainerLow = Color(0xFF111B21),
    surfaceContainer = Color(0xFF1F2C34),
    surfaceContainerHigh = Color(0xFF233138),
    surfaceContainerHighest = Color(0xFF2A3942),
    outline = Color(0xFF2A3942),
    outlineVariant = Color(0xFF1E2A31),
    error = DangerRed,
    onError = Color.White,
    errorContainer = Color(0xFF3E1918),
    onErrorContainer = Color(0xFFFFD6D2),
)

private val AdminLightColors = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8FDD2),
    onPrimaryContainer = Color(0xFF0F3B24),
    secondary = Color(0xFFB45309),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF027EB5),
    onTertiary = Color.White,
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111B21),
    surface = Color.White,
    onSurface = Color(0xFF111B21),
    surfaceVariant = Color(0xFFF0F2F5),
    onSurfaceVariant = Color(0xFF667781),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F8FA),
    surfaceContainer = Color(0xFFF0F2F5),
    surfaceContainerHigh = Color(0xFFE7EBEF),
    surfaceContainerHighest = Color(0xFFD9E0E5),
    outline = Color(0xFFD1D7DB),
    outlineVariant = Color(0xFFE9EDEF),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val AdminShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun DigitalChatAdminTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) AdminDarkColors else AdminLightColors,
        shapes = AdminShapes,
        content = content,
    )
}
