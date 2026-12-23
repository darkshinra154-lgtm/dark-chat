package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

data class ParsedSticker(
    val emoji: String,
    val label: String,
    val bgStart: Color,
    val bgEnd: Color,
    val accent: Color,
    val tiltDegrees: Float
)

private val STICKER_PALETTES = listOf(
    Triple(Color(0xFF00C9A7), Color(0xFF008A6E), Color(0xFF005C49)), // Emerald
    Triple(Color(0xFFFF6B8B), Color(0xFFFF3D67), Color(0xFF9E173B)), // Rose
    Triple(Color(0xFFFFC947), Color(0xFFFF9F1C), Color(0xFFB35F00)), // Gold
    Triple(Color(0xFF4FACFE), Color(0xFF0072FF), Color(0xFF003B8A)), // Sky
    Triple(Color(0xFFA770EF), Color(0xFF7B2FF7), Color(0xFF4A109E)), // Violet
    Triple(Color(0xFFFF8A65), Color(0xFFE64A19), Color(0xFF8E2407))  // Coral
)

fun parseStickerPayload(raw: String): ParsedSticker {
    val clean = raw.trim()
    val firstSpace = clean.indexOf(' ')
    val emojiPart: String
    val labelPart: String
    if (firstSpace > 0) {
        emojiPart = clean.substring(0, firstSpace).trim()
        labelPart = clean.substring(firstSpace + 1).trim()
    } else {
        emojiPart = clean.ifBlank { "✨" }
        labelPart = ""
    }
    val hash = abs(clean.hashCode())
    val palette = STICKER_PALETTES[hash % STICKER_PALETTES.size]
    val tiltOptions = floatArrayOf(-4f, -2f, 0f, 2f, 4f)
    val tilt = tiltOptions[(hash / 7) % tiltOptions.size]
    return ParsedSticker(
        emoji = emojiPart,
        label = labelPart,
        bgStart = palette.first,
        bgEnd = palette.second,
        accent = palette.third,
        tiltDegrees = tilt
    )
}

/**
 * Frameless WhatsApp-style die-cut sticker graphic with vibrant radial aura,
 * crisp sticker border, subtle sparkle marks, and optional bold ribbon caption.
 */
@Composable
fun StickerArtwork(
    payload: String,
    modifier: Modifier = Modifier,
    size: Dp = 148.dp,
    emojiSize: TextUnit = 66.sp,
    animateEntrance: Boolean = false
) {
    val parsed = remember(payload) { parseStickerPayload(payload) }
    var visible by remember(payload) { mutableStateOf(!animateEntrance) }
    LaunchedEffect(payload) {
        if (animateEntrance) visible = true
    }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.72f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "sticker_pop"
    )

    Box(
        modifier = modifier
            .size(width = size, height = size)
            .scale(scale)
            .rotate(parsed.tiltDegrees),
        contentAlignment = Alignment.Center
    ) {
        // Die-cut organic sticker blob background with white rim + soft drop shadow
        Canvas(
            modifier = Modifier
                .size(size * 0.88f)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(36.dp),
                    ambientColor = parsed.accent.copy(alpha = 0.45f),
                    spotColor = parsed.accent.copy(alpha = 0.5f)
                )
        ) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f

            // Soft organic cloud-badge silhouette
            val path = Path().apply {
                moveTo(cx, h * 0.06f)
                cubicTo(w * 0.86f, h * 0.02f, w * 0.98f, h * 0.22f, w * 0.94f, cy)
                cubicTo(w * 0.98f, h * 0.78f, w * 0.82f, h * 0.97f, cx, h * 0.94f)
                cubicTo(w * 0.18f, h * 0.97f, w * 0.02f, h * 0.78f, w * 0.06f, cy)
                cubicTo(w * 0.02f, h * 0.22f, w * 0.14f, h * 0.02f, cx, h * 0.06f)
                close()
            }

            // Die-cut thick white outer stroke
            drawPath(
                path = path,
                color = Color.White,
                style = Stroke(width = w * 0.085f)
            )
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(parsed.bgStart, parsed.bgEnd),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )
            // Subtle glossy highlight arc at top-left
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = w * 0.26f,
                center = Offset(w * 0.3f, h * 0.26f)
            )
            // Crisp playful sparkles
            drawCircle(Color.White.copy(alpha = 0.85f), radius = w * 0.028f, center = Offset(w * 0.82f, h * 0.2f))
            drawCircle(Color.White.copy(alpha = 0.7f), radius = w * 0.02f, center = Offset(w * 0.17f, h * 0.74f))
        }

        // Large central artwork glyph
        Text(
            text = parsed.emoji,
            fontSize = emojiSize,
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(y = if (parsed.label.isNotBlank()) (-8).dp else 0.dp)
        )

        // Optional crisp die-cut caption ribbon like real WhatsApp stickers
        if (parsed.label.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White,
                shadowElevation = 5.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = size * 0.05f)
                    .border(
                        width = 1.5.dp,
                        color = parsed.bgEnd.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(999.dp)
                    )
            ) {
                Text(
                    text = parsed.label,
                    color = parsed.accent,
                    style = if (size >= 110.dp) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        horizontal = if (size >= 110.dp) 14.dp else 8.dp,
                        vertical = if (size >= 110.dp) 4.dp else 2.dp
                    )
                )
            }
        }
    }
}
