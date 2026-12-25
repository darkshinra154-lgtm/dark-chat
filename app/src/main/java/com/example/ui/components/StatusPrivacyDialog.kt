package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PublicProfile
import com.example.data.StatusPrivacyConfig

@Composable
fun StatusPrivacyDialog(
    current: StatusPrivacyConfig,
    directory: List<PublicProfile>,
    isAr: Boolean,
    onSave: (StatusPrivacyConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember(current) { mutableStateOf(current.mode) }
    var selectedUids by remember(current) { mutableStateOf(current.targetUids) }

    val options = listOf(
        "contacts" to (if (isAr) "جهات اتصالي" else "My contacts") to
            (if (isAr) "مشاركة الحالة مع جميع جهات الاتصال" else "Share with all your contacts"),
        "except" to (if (isAr) "جهات اتصالي باستثناء..." else "My contacts except...") to
            (if (isAr) "إخفاء الحالة عن أشخاص محددين" else "Hide status from specific people"),
        "only" to (if (isAr) "المشاركة فقط مع..." else "Only share with...") to
            (if (isAr) "عرض الحالة لأشخاص تختارهم فقط" else "Share only with selected people")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Visibility, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "خصوصية الحالة" else "Status Privacy", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (isAr) "من يمكنه رؤية تحديثات حالتك اليومية؟" else "Who can see my status updates?",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                options.forEach { (pair, desc) ->
                    val (key, title) = pair
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { mode = key }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = mode == key, onClick = { mode = key })
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (mode != "contacts" && directory.isNotEmpty()) {
                    Text(
                        text = if (mode == "except") {
                            if (isAr) "اختر المستثنين (${selectedUids.size}):" else "Select excluded contacts (${selectedUids.size}):"
                        } else {
                            if (isAr) "اختر الأشخاص المسموح لهم (${selectedUids.size}):" else "Select allowed contacts (${selectedUids.size}):"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(directory, key = { it.userId }) { p ->
                            val checked = p.userId in selectedUids
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedUids = if (checked) selectedUids - p.userId else selectedUids + p.userId
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selectedUids = if (it) selectedUids + p.userId else selectedUids - p.userId
                                    }
                                )
                                Spacer(Modifier.width(6.dp))
                                InitialsAvatar(name = p.displayName, colorHex = p.avatarColorHex, size = 32.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(p.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                onClick = {
                    onSave(StatusPrivacyConfig(mode = mode, targetUids = if (mode == "contacts") emptySet() else selectedUids))
                    onDismiss()
                }
            ) {
                Text(if (isAr) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
        }
    )
}
