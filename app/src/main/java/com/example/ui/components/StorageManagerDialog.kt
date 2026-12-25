package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Conversation
import com.example.ui.screens.formatStorageSize
import java.io.File

private fun dirBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var sum = 0L
    dir.listFiles()?.forEach { child ->
        sum += if (child.isDirectory) dirBytes(child) else child.length()
    }
    return sum
}

private fun deleteDirChildren(dir: File?) {
    if (dir == null || !dir.exists()) return
    dir.listFiles()?.forEach { child ->
        if (child.isDirectory) deleteDirChildren(child)
        runCatching { child.delete() }
    }
}

@Composable
fun StorageManagerDialog(
    mediaAutoDownload: String,
    conversations: List<Conversation>,
    isAr: Boolean,
    onSetMediaAutoDownload: (String) -> Unit,
    onOpenConversation: ((Conversation) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var internalCacheBytes by remember { mutableLongStateOf(dirBytes(context.cacheDir)) }
    var externalCacheBytes by remember { mutableLongStateOf(dirBytes(context.externalCacheDir)) }
    val appFilesBytes = remember { dirBytes(context.filesDir) }

    val cacheTotal = internalCacheBytes + externalCacheBytes
    val grandTotal = (cacheTotal + appFilesBytes).coerceAtLeast(1L)
    val cacheFraction = (cacheTotal.toFloat() / grandTotal.toFloat()).coerceIn(0f, 1f)
    val filesFraction = (appFilesBytes.toFloat() / grandTotal.toFloat()).coerceIn(0f, 1f)

    val sortedChats = remember(conversations) {
        conversations.sortedByDescending { conv ->
            val mediaWeight = if (conv.lastMessageKind in listOf("image", "video", "audio", "document")) 100L else 0L
            conv.unreadCount * 5L + mediaWeight + (if (conv.pinnedFlag) 10L else 0L)
        }.take(6)
    }

    val options = listOf(
        "always" to if (isAr) "دائماً" else "Always",
        "wifi" to if (isAr) "عبر Wi-Fi فقط" else "Wi-Fi only",
        "never" to if (isAr) "أبداً (يدوياً)" else "Never (manual)"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.DataUsage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "التخزين وإدارة البيانات" else "Storage & Data Manager", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 430.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "storage_bar") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = if (isAr) "المساحة المستخدمة على الجهاز" else "Used on device",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formatStorageSize(cacheTotal + appFilesBytes),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Button(
                                    enabled = cacheTotal > 0L,
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.testTag("clear_storage_cache_button"),
                                    onClick = {
                                        val freed = cacheTotal
                                        deleteDirChildren(context.cacheDir)
                                        deleteDirChildren(context.externalCacheDir)
                                        internalCacheBytes = dirBytes(context.cacheDir)
                                        externalCacheBytes = dirBytes(context.externalCacheDir)
                                        Toast.makeText(
                                            context,
                                            if (isAr) "تم تحرير ${formatStorageSize(freed)} من المؤقتة"
                                            else "Freed ${formatStorageSize(freed)} of cache",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                ) {
                                    Icon(Icons.Outlined.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isAr) "تنظيف المؤقتة" else "Clear cache")
                                }
                            }

                            // Proportional bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            ) {
                                if (cacheFraction > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(cacheFraction)
                                            .height(10.dp)
                                            .background(MaterialTheme.colorScheme.tertiary)
                                    )
                                }
                                if (filesFraction > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(filesFraction)
                                            .height(10.dp)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                StorageLegendChip(
                                    color = MaterialTheme.colorScheme.tertiary,
                                    label = if (isAr) "المؤقتة" else "Cache",
                                    value = formatStorageSize(cacheTotal)
                                )
                                StorageLegendChip(
                                    color = MaterialTheme.colorScheme.primary,
                                    label = if (isAr) "ملفات التطبيق" else "App files",
                                    value = formatStorageSize(appFilesBytes)
                                )
                            }
                        }
                    }
                }

                item(key = "auto_download") {
                    Text(
                        text = if (isAr) "التنزيل التلقائي للوسائط" else "Media auto-download",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        options.forEach { (key, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSetMediaAutoDownload(key) }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = mediaAutoDownload == key, onClick = { onSetMediaAutoDownload(key) })
                                Spacer(Modifier.width(6.dp))
                                Text(label, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                if (sortedChats.isNotEmpty()) {
                    item(key = "chats_header") {
                        HorizontalDivider()
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (isAr) "المحادثات النشطة (${conversations.size})" else "Active chats (${conversations.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    items(sortedChats, key = { it.id }) { conv ->
                        val kindTag = when (conv.lastMessageKind) {
                            "image" -> if (isAr) "صورة" else "Photo"
                            "video" -> if (isAr) "فيديو" else "Video"
                            "audio" -> if (isAr) "صوتية" else "Voice"
                            "document" -> if (isAr) "مستند" else "Doc"
                            else -> if (isAr) "نص" else "Text"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = onOpenConversation != null) {
                                    onDismiss()
                                    onOpenConversation?.invoke(conv)
                                }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InitialsAvatar(
                                name = conv.title,
                                colorHex = conv.avatarColorHex,
                                size = 36.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = conv.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$kindTag" + if (conv.unreadCount > 0L) " • ${conv.unreadCount} ${if (isAr) "غير مقروء" else "unread"}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
private fun StorageLegendChip(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}
