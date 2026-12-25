package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppTimestamp
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DarkChatThemeDefaults
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun parseHexColor(hex: String?, fallback: Color = Color(0xFF059669)): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

fun formatTimestamp(ts: AppTimestamp?): String {
    if (ts == null) return ""
    val date = ts.toDate()
    val now = Date()
    val sameDay = SimpleDateFormat("yyyyMMdd", Locale.US).format(date) ==
        SimpleDateFormat("yyyyMMdd", Locale.US).format(now)
    val pattern = if (sameDay) "HH:mm" else "dd/MM"
    return SimpleDateFormat(pattern, Locale.US).format(date)
}

/**
 * Next-gen Digital Chat avatar with soft diagonal gradient depth, subtle inner highlight,
 * optional luminous status ring, crisp presence dot, or '+' badge.
 */
@Composable
fun InitialsAvatar(
    name: String,
    colorHex: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    ringColor: Color? = null,
    onlineDot: Boolean = false,
    isSquircle: Boolean = false,
    showAddBadge: Boolean = false
) {
    val bgColor = parseHexColor(colorHex)
    val highlight = lerp(bgColor, Color.White, 0.24f)
    val deep = lerp(bgColor, Color.Black, 0.22f)
    val shape: Shape = if (isSquircle) RoundedCornerShape(size * 0.31f) else CircleShape
    val initials = name.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { "D" }

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .then(
                    if (ringColor != null) {
                        Modifier
                            .clip(shape)
                            .border(2.dp, ringColor, shape)
                            .padding(3.dp)
                            .clip(shape)
                    } else {
                        Modifier
                            .clip(shape)
                            .border(0.5.dp, Color.White.copy(alpha = 0.12f), shape)
                    }
                )
                .background(Brush.linearGradient(listOf(highlight, bgColor, deep))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = (size.value * 0.35f).sp,
                maxLines = 1
            )
        }
        if (onlineDot && !showAddBadge) {
            Box(
                modifier = Modifier
                    .size((size * 0.26f).coerceIn(10.dp, 13.dp))
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(DarkChatThemeDefaults.colors.onlineDot)
                    .border(1.8.dp, MaterialTheme.colorScheme.background, CircleShape)
            )
        }
        if (showAddBadge) {
            Box(
                modifier = Modifier
                    .size((size * 0.38f).coerceIn(18.dp, 22.dp))
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size((size * 0.23f).coerceIn(11.dp, 14.dp))
                )
            }
        }
    }
}

/**
 * Refined hairline divider aligned with row text.
 */
@Composable
fun WhatsAppHairlineDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent),
        thickness = 0.6.dp,
        color = DarkChatThemeDefaults.colors.divider
    )
}

/**
 * Subtle tonal spacer band separating grouped sections.
 */
@Composable
fun WhatsAppSectionGap(height: Dp = 8.dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(DarkChatThemeDefaults.colors.sectionGap)
    )
}

/**
 * Authentic modern WhatsApp speech bubble shape with crisp rounded corners
 * and smooth bezier tail (fully RTL & LTR aware).
 */
class WhatsAppBubbleShape(
    private val isMine: Boolean,
    private val showTail: Boolean,
    private val cornerRadius: Dp = 15.dp,
    private val tailWidth: Dp = 7.dp,
    private val tailHeight: Dp = 10.dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val r = with(density) { cornerRadius.toPx() }.coerceAtMost(minOf(size.width, size.height) / 2f)
        val innerR = with(density) { 5.dp.toPx() }.coerceAtMost(r)
        val tw = if (showTail) with(density) { tailWidth.toPx() } else 0f
        val th = with(density) { tailHeight.toPx() }.coerceAtMost(size.height * 0.44f)
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val tailOnRight = if (isRtl) !isMine else isMine

        val path = Path()
        if (!showTail) {
            val tl = if (tailOnRight) r else innerR
            val tr = if (tailOnRight) innerR else r
            path.addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, size.width, size.height),
                    topLeft = CornerRadius(tl, tl),
                    topRight = CornerRadius(tr, tr),
                    bottomRight = CornerRadius(r, r),
                    bottomLeft = CornerRadius(r, r)
                )
            )
            return Outline.Generic(path)
        }

        if (tailOnRight) {
            val bodyRight = size.width - tw
            path.moveTo(r, 0f)
            path.lineTo(bodyRight - r * 0.1f, 0f)
            path.lineTo(size.width - tw * 0.14f, 0f)
            path.quadraticTo(size.width + tw * 0.06f, 0f, size.width - tw * 0.2f, th * 0.28f)
            path.quadraticTo(bodyRight + tw * 0.1f, th * 0.65f, bodyRight, th)
            path.lineTo(bodyRight, size.height - r)
            path.quadraticTo(bodyRight, size.height, bodyRight - r, size.height)
            path.lineTo(r, size.height)
            path.quadraticTo(0f, size.height, 0f, size.height - r)
            path.lineTo(0f, r)
            path.quadraticTo(0f, 0f, r, 0f)
            path.close()
        } else {
            val bodyLeft = tw
            path.moveTo(size.width - r, 0f)
            path.lineTo(bodyLeft + r * 0.1f, 0f)
            path.lineTo(tw * 0.14f, 0f)
            path.quadraticTo(-tw * 0.06f, 0f, tw * 0.2f, th * 0.28f)
            path.quadraticTo(bodyLeft - tw * 0.1f, th * 0.65f, bodyLeft, th)
            path.lineTo(bodyLeft, size.height - r)
            path.quadraticTo(bodyLeft, size.height, bodyLeft + r, size.height)
            path.lineTo(size.width - r, size.height)
            path.quadraticTo(size.width, size.height, size.width, size.height - r)
            path.lineTo(size.width, r)
            path.quadraticTo(size.width, 0f, size.width - r, 0f)
            path.close()
        }
        return Outline.Generic(path)
    }
}

@Composable
fun LoadingStatePanel(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(0.8.dp, DarkChatThemeDefaults.colors.glassStroke),
            modifier = Modifier.size(56.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun ErrorRetryPanel(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.testTag("error_retry_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(strings.retry)
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    icon: ImageVector? = null,
    drawableRes: Int? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.8.dp, DarkChatThemeDefaults.colors.glassStroke),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (drawableRes != null) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                ) {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(136.dp)
                            .clip(RoundedCornerShape(28.dp))
                    )
                }
            } else if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        )
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Renders lightweight inline formatting:
 * *bold*, _italic_, ~strikethrough~, `monospace`.
 */
fun formatMessageText(raw: String, monoBg: Color): AnnotatedString {
    val result = buildAnnotatedString {
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '*' || ch == '_' || ch == '~' || ch == '`') {
                val end = raw.indexOf(ch, i + 1)
                if (end > i + 1) {
                    val inner = raw.substring(i + 1, end)
                    val style = when (ch) {
                        '*' -> SpanStyle(fontWeight = FontWeight.Bold)
                        '_' -> SpanStyle(fontStyle = FontStyle.Italic)
                        '~' -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                        else -> SpanStyle(fontFamily = JetBrainsMonoFamily, background = monoBg)
                    }
                    pushStyle(style)
                    append(inner)
                    pop()
                    i = end + 1
                    continue
                }
            }
            append(ch)
            i++
        }
    }
    return result
}
