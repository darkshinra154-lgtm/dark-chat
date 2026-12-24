package com.digitalchat.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val EmeraldPrimary = Color(0xFF18D67E)
val EmeraldDeep = Color(0xFF059669)
val GoldAccent = Color(0xFFFBBF24)
val DangerRed = Color(0xFFF43F5E)
val WarningAmber = Color(0xFFF59E0B)
val InfoBlue = Color(0xFF38BDF8)

private val AdminDarkColors = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF04160E),
    primaryContainer = Color(0xFF0C3626),
    onPrimaryContainer = Color(0xFF5CF0AE),
    secondary = GoldAccent,
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = Color(0xFF3E2D07),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = InfoBlue,
    onTertiary = Color(0xFF031F2D),
    background = Color(0xFF070B0E),
    onBackground = Color(0xFFF0F6F9),
    surface = Color(0xFF0D1419),
    onSurface = Color(0xFFF0F6F9),
    surfaceVariant = Color(0xFF142028),
    onSurfaceVariant = Color(0xFF8CA0AE),
    surfaceContainerLowest = Color(0xFF040709),
    surfaceContainerLow = Color(0xFF0D1419),
    surfaceContainer = Color(0xFF142028),
    surfaceContainerHigh = Color(0xFF1B2B35),
    surfaceContainerHighest = Color(0xFF233540),
    outline = Color(0xFF283B47),
    outlineVariant = Color(0xFF18242C),
    error = DangerRed,
    onError = Color.White,
    errorContainer = Color(0xFF431320),
    onErrorContainer = Color(0xFFFFCFD8),
)

private val AdminLightColors = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFFB45309),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    background = Color(0xFFF6F8F7),
    onBackground = Color(0xFF0D1B1E),
    surface = Color.White,
    onSurface = Color(0xFF0D1B1E),
    surfaceVariant = Color(0xFFEDF2F0),
    onSurfaceVariant = Color(0xFF52666B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF3F7F5),
    surfaceContainer = Color(0xFFEDF2F0),
    surfaceContainerHigh = Color(0xFFE0E8E5),
    surfaceContainerHighest = Color(0xFFD2DFDB),
    outline = Color(0xFFC7D3CF),
    outlineVariant = Color(0xFFE4ECE9),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF4C0519),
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
