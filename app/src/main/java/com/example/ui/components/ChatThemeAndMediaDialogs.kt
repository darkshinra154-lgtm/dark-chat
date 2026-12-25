package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.SecurityUtils
import com.example.data.ChatMessage
import com.example.data.ChatThemePreset

@Composable
fun ChatThemePickerDialog(
    selectedKey: String,
    isAr: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.45f
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "سمة هذه المحادثة" else "Chat Theme", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isAr) "اختر لون الفقاعات والخلفية لهذه المحادثة فقط."
                    else "Choose a bubble & wallpaper palette for this chat only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ChatThemePreset.ALL.forEach { preset ->
                    val active = preset.key == selectedKey || (selectedKey.isBlank() && preset.key == "classic")
                    val bubbleCol = parseHexColor(if (isDark) preset.sentDarkHex else preset.sentLightHex)
                    val canvasCol = parseHexColor(if (isDark) preset.canvasDarkHex else preset.canvasLightHex)
                    val accentCol = parseHexColor(preset.accentHex)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = canvasCol,
                        border = BorderStroke(
                            width = if (active) 2.dp else 0.8.dp,
                            color = if (active) accentCol else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                onSelect(preset.key)
                                onDismiss()
                            }
                            .testTag("chat_theme_preset_${preset.key}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(bubbleCol)
                                        .border(1.5.dp, accentCol, CircleShape)
                                )
                                Text(
                                    text = if (isAr) preset.labelAr else preset.labelEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isDark) Color(0xFFE9EDEF) else Color(0xFF111B21)
                                )
                            }
                            if (active) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = accentCol, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") }
        }
    )
}

@Composable
fun SharedMediaGalleryDialog(
    messages: List<ChatMessage>,
    isAr: Boolean,
    onOpenMediaMessage: (ChatMessage) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Media, 1=Links, 2=Docs
    val urlRegex = remember { Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE) }

    val mediaItems = remember(messages) {
        messages.filter { !it.deletedForAll && it.kind in setOf("image", "video", "voice", "audio") && it.mediaId.isNotBlank() }
            .reversed()
    }
    val linkItems = remember(messages) {
        buildList {
            messages.filter { !it.deletedForAll && it.body.isNotBlank() }.reversed().forEach { msg ->
                urlRegex.findAll(msg.body).forEach { match ->
                    val url = match.value.trimEnd('.', ',', ';', ')')
                    val safety = SecurityUtils.analyzeMessageSafety(msg.body)
                    add(Triple(url, msg, safety.isSuspicious))
                }
            }
        }
    }
    val docItems = remember(messages) {
        messages.filter { !it.deletedForAll && (it.kind == "file" || it.kind == "document") && it.mediaId.isNotBlank() }
            .reversed()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                if (isAr) "الوسائط والروابط والمستندات" else "Media, Links & Docs",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("${if (isAr) "وسائط" else "Media"} (${mediaItems.size})") }
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("${if (isAr) "روابط" else "Links"} (${linkItems.size})") }
                    )
                    FilterChip(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        label = { Text("${if (isAr) "ملفات" else "Docs"} (${docItems.size})") }
                    )
                }

                when (selectedTab) {
                    0 -> {
                        if (mediaItems.isEmpty()) {
                            EmptyGalleryHint(if (isAr) "لا توجد صور أو مقاطع أو صوتيات في هذه المحادثة." else "No media shared in this chat yet.")
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(mediaItems, key = { it.id }) { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onOpenMediaMessage(msg)
                                                onDismiss()
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (msg.kind == "voice" || msg.kind == "audio") Icons.Outlined.Mic else Icons.Outlined.Image,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(msg.body.ifBlank { msg.kind.uppercase() }, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${msg.senderName} • ${formatTimestamp(msg.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (linkItems.isEmpty()) {
                            EmptyGalleryHint(if (isAr) "لا توجد روابط مشتركة في هذه المحادثة." else "No links shared in this chat yet.")
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(linkItems, key = { "${it.second.id}_${it.first}" }) { (url, msg, suspicious) ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (suspicious) Icons.Outlined.WarningAmber else Icons.Outlined.Link,
                                                contentDescription = null,
                                                tint = if (suspicious) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    text = buildString {
                                                        append(msg.senderName)
                                                        if (suspicious) append(if (isAr) " • رابط يتطلب الحذر" else " • Review carefully")
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (suspicious) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (docItems.isEmpty()) {
                            EmptyGalleryHint(if (isAr) "لا توجد مستندات في هذه المحادثة." else "No documents shared in this chat yet.")
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(docItems, key = { it.id }) { msg ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onOpenMediaMessage(msg)
                                                onDismiss()
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(msg.body.ifBlank { msg.mediaMime.ifBlank { "Document" } }, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    text = "${SecurityUtils.formatBytes(msg.mediaSize)} • ${msg.senderName}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") }
        }
    )
}

@Composable
private fun EmptyGalleryHint(text: String) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
