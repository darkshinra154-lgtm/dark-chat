package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Conversation
import com.example.data.CustomChatList
import java.util.UUID

/**
 * WhatsApp 2025/2026 Custom Chat Lists manager: create custom lists (e.g., Work, Family, VIP),
 * assign conversations to lists, and delete lists. Persisted locally via DataStore.
 */
@Composable
fun CustomListsManagerDialog(
    lists: List<CustomChatList>,
    conversations: List<Conversation>,
    isAr: Boolean,
    onSaveLists: (List<CustomChatList>) -> Unit,
    onDismiss: () -> Unit
) {
    var newListName by remember { mutableStateOf("") }
    var editingListId by remember { mutableStateOf<String?>(null) }

    val editingList = lists.firstOrNull { it.id == editingListId }
    if (editingList != null) {
        var selectedIds by remember(editingList.id) { mutableStateOf(editingList.chatIds) }
        AlertDialog(
            onDismissRequest = { editingListId = null },
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = if (isAr) "محادثات قائمة «${editingList.name}»" else "Chats in \"${editingList.name}\"",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (conversations.isEmpty()) {
                    Text(
                        text = if (isAr) "لا توجد محادثات بعد." else "No conversations yet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(conversations, key = { it.id }) { conv ->
                            val checked = conv.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedIds = if (checked) selectedIds - conv.id else selectedIds + conv.id
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedIds = if (it) selectedIds + conv.id else selectedIds - conv.id
                                    }
                                )
                                Spacer(Modifier.width(8.dp))
                                InitialsAvatar(name = conv.title, colorHex = conv.avatarColorHex, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = conv.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    onClick = {
                        onSaveLists(lists.map { if (it.id == editingList.id) it.copy(chatIds = selectedIds) else it })
                        editingListId = null
                    }
                ) { Text(if (isAr) "حفظ" else "Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingListId = null }) {
                    Text(if (isAr) "إلغاء" else "Cancel")
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.PlaylistAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "القوائم المخصصة" else "Custom Chat Lists", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isAr) "نظّم محادثاتك في فلاتر مخصصة مثل: العمل، العائلة، العملاء."
                    else "Organize chats into custom filter tabs like Work, Family, or Clients.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newListName,
                        onValueChange = { newListName = it.take(24) },
                        placeholder = { Text(if (isAr) "اسم القائمة الجديدة..." else "New list name...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("custom_list_name_input")
                    )
                    Button(
                        onClick = {
                            val clean = newListName.trim()
                            if (clean.isNotEmpty() && lists.none { it.name.equals(clean, ignoreCase = true) }) {
                                val created = CustomChatList(id = UUID.randomUUID().toString(), name = clean)
                                onSaveLists(lists + created)
                                newListName = ""
                            }
                        },
                        enabled = newListName.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(50.dp).testTag("add_custom_list_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = if (isAr) "إضافة" else "Add")
                    }
                }
                if (lists.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(lists, key = { it.id }) { list ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingListId = list.id }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(list.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = if (isAr) "${list.chatIds.size} محادثة • اضغط لتحديد المحادثات"
                                            else "${list.chatIds.size} chats • Tap to assign",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onSaveLists(lists.filterNot { it.id == list.id }) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = if (isAr) "حذف" else "Delete",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(shape = RoundedCornerShape(999.dp), onClick = onDismiss) {
                Text(if (isAr) "تم" else "Done")
            }
        }
    )
}
