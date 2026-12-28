package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ChatTaskItem
import com.example.data.WorkspaceCodecs

@Composable
fun ChatTasksHubDialog(
    tasks: List<ChatTaskItem>,
    isAr: Boolean,
    onSaveTasks: (List<ChatTaskItem>) -> Unit,
    onOpenConversationId: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(0) } // 0 = All, 1 = Active, 2 = Done
    var newTitle by remember { mutableStateOf("") }
    var newDue by remember { mutableStateOf("") }

    val filtered = remember(tasks, filter) {
        when (filter) {
            1 -> tasks.filter { !it.completed }
            2 -> tasks.filter { it.completed }
            else -> tasks
        }.sortedWith(compareBy<ChatTaskItem> { it.completed }.thenByDescending { it.createdAtMillis })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(if (isAr) "مهام المحادثات" else "Chat Tasks", fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isAr) "${tasks.count { !it.completed }} نشطة • ${tasks.count { it.completed }} مكتملة"
                        else "${tasks.count { !it.completed }} active • ${tasks.count { it.completed }} done",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = filter == 0,
                        onClick = { filter = 0 },
                        label = { Text(if (isAr) "الكل (${tasks.size})" else "All (${tasks.size})") },
                        shape = RoundedCornerShape(999.dp)
                    )
                    FilterChip(
                        selected = filter == 1,
                        onClick = { filter = 1 },
                        label = { Text(if (isAr) "النشطة" else "Active") },
                        shape = RoundedCornerShape(999.dp)
                    )
                    FilterChip(
                        selected = filter == 2,
                        onClick = { filter = 2 },
                        label = { Text(if (isAr) "المكتملة" else "Done") },
                        shape = RoundedCornerShape(999.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        placeholder = { Text(if (isAr) "أضف مهمة جديدة..." else "Add a task...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("new_task_input")
                    )
                    Button(
                        enabled = newTitle.isNotBlank(),
                        shape = CircleShape,
                        onClick = {
                            val item = ChatTaskItem(
                                id = "task_${System.currentTimeMillis()}",
                                title = newTitle.trim(),
                                dueLabel = newDue.trim(),
                                createdAtMillis = System.currentTimeMillis()
                            )
                            onSaveTasks(listOf(item) + tasks)
                            newTitle = ""
                            newDue = ""
                        },
                        modifier = Modifier.testTag("add_task_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = if (isAr) "إضافة مهمة" else "Add task")
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = if (isAr) listOf("اليوم", "غداً", "هذا الأسبوع", "عاجل")
                    else listOf("Today", "Tomorrow", "This week", "Urgent")
                    presets.forEach { label ->
                        FilterChip(
                            selected = newDue == label,
                            onClick = { newDue = if (newDue == label) "" else label },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(999.dp)
                        )
                    }
                }

                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = if (isAr) "لا توجد مهام هنا. اضغط مطولاً على أي رسالة لتحويلها لمهمة!"
                                else "No tasks here. Long-press any message to convert it to a task!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { task ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 6.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            val updated = tasks.map {
                                                if (it.id == task.id) it.copy(completed = !it.completed) else it
                                            }
                                            onSaveTasks(updated)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (isAr) "تبديل الحالة" else "Toggle complete",
                                            tint = if (task.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(enabled = task.conversationId.isNotBlank()) {
                                                onDismiss()
                                                onOpenConversationId(task.conversationId)
                                            }
                                            .padding(vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = task.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val meta = listOfNotNull(
                                            task.conversationTitle.takeIf { it.isNotBlank() },
                                            task.dueLabel.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { onSaveTasks(tasks.filterNot { it.id == task.id }) }
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = if (isAr) "حذف المهمة" else "Delete task",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (tasks.isNotEmpty()) {
                TextButton(
                    onClick = {
                        val txt = tasks.joinToString("\n") { t ->
                            val mark = if (t.completed) "[✓]" else "[ ]"
                            val due = if (t.dueLabel.isNotBlank()) " (${t.dueLabel})" else ""
                            "$mark ${t.title}$due"
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, txt)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, if (isAr) "مشاركة المهام" else "Share tasks")) }
                    }
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "مشاركة" else "Share")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") }
        }
    )
}

@Composable
fun ReactionPaletteEditorDialog(
    currentPalette: List<String>,
    isAr: Boolean,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember(currentPalette) { mutableStateOf(currentPalette.ifEmpty { WorkspaceCodecs.DEFAULT_REACTIONS }.take(6)) }
    val pool = listOf("👍", "❤️", "😂", "😮", "😢", "🙏", "🔥", "🎉", "👏", "😍", "🤔", "✅", "💯", "✨", "🤝", "🚀", "😎", "🥳", "💔", "⭐", "🫡", "🤍")

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.EmojiEmotions, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "تخصيص التفاعلات السريعة" else "Quick Reactions Palette", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isAr) "اختر حتى 6 إيموجي تظهر عند الضغط المطول على أي رسالة."
                    else "Pick up to 6 emojis shown when long-pressing messages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        selected.forEach { emoji ->
                            Text(emoji, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    pool.chunked(6).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { emoji ->
                                val isPicked = emoji in selected
                                Surface(
                                    shape = CircleShape,
                                    color = if (isPicked) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            selected = if (isPicked && selected.size > 1) {
                                                selected - emoji
                                            } else if (!isPicked && selected.size < 6) {
                                                selected + emoji
                                            } else if (!isPicked) {
                                                selected.drop(1) + emoji
                                            } else selected
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(emoji, style = MaterialTheme.typography.titleMedium)
                                    }
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    shape = RoundedCornerShape(999.dp),
                    onClick = { selected = WorkspaceCodecs.DEFAULT_REACTIONS },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isAr) "إعادة التفاعلات الافتراضية" else "Reset to default")
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") } },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                onClick = {
                    onSave(selected)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_reactions_palette_button")
            ) {
                Text(if (isAr) "حفظ" else "Save")
            }
        }
    )
}
