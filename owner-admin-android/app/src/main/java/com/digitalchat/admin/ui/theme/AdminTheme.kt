package com.digitalchat.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val EmeraldPrimary = Color(0xFF00B894)
val EmeraldDeep = Color(0xFF008A6E)
val GoldAccent = Color(0xFFF5B942)
val DangerRed = Color(0xFFEF5350)
val WarningAmber = Color(0xFFFFB74D)
val InfoBlue = Color(0xFF42A5F5)

private val AdminDarkColors = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF031F19),
    primaryContainer = Color(0xFF0C3830),
    onPrimaryContainer = Color(0xFF7CF4D4),
    secondary = GoldAccent,
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = Color(0xFF3E2D07),
    onSecondaryContainer = Color(0xFFFFDF9B),
    tertiary = InfoBlue,
    onTertiary = Color(0xFF061E34),
    background = Color(0xFF081014),
    onBackground = Color(0xFFE9F2F5),
    surface = Color(0xFF0D171C),
    onSurface = Color(0xFFE9F2F5),
    surfaceVariant = Color(0xFF15242B),
    onSurfaceVariant = Color(0xFF9FB4BC),
    surfaceContainerLowest = Color(0xFF060C0F),
    surfaceContainerLow = Color(0xFF0F1B21),
    surfaceContainer = Color(0xFF132229),
    surfaceContainerHigh = Color(0xFF192B34),
    surfaceContainerHighest = Color(0xFF213640),
    outline = Color(0xFF2C424D),
    outlineVariant = Color(0xFF1D2F38),
    error = DangerRed,
    onError = Color(0xFF2E0707),
    errorContainer = Color(0xFF471313),
    onErrorContainer = Color(0xFFFFB4AB),
)

private val AdminLightColors = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD0F5EA),
    onPrimaryContainer = Color(0xFF002119),
    secondary = Color(0xFFB57C00),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEAC0),
    onSecondaryContainer = Color(0xFF2C1B00),
    tertiary = Color(0xFF1976D2),
    onTertiary = Color.White,
    background = Color(0xFFF3F7F6),
    onBackground = Color(0xFF0E1B1E),
    surface = Color.White,
    onSurface = Color(0xFF0E1B1E),
    surfaceVariant = Color(0xFFE3ECEB),
    onSurfaceVariant = Color(0xFF4A6066),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F5F4),
    surfaceContainer = Color(0xFFE7EEED),
    surfaceContainerHigh = Color(0xFFDDE6E5),
    surfaceContainerHighest = Color(0xFFD3DFDE),
    outline = Color(0xFFB5C7C6),
    outlineVariant = Color(0xFFD3E0DF),
    error = Color(0xFFC62828),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private val AdminShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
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
