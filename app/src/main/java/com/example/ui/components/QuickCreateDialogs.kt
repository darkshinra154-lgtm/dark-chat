package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.PublicProfile
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.StatusBgPresets

enum class QuickCreateType { CHAT, GROUP, COMMUNITY, CHANNEL, STATUS, JOIN_INVITE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCreateSheet(
    onDismiss: () -> Unit,
    onSelect: (QuickCreateType) -> Unit
) {
    val strings = LocalStrings.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 28.dp)) {
            Text(
                text = strings.quickCreateTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ListItem(
                headlineContent = { Text(strings.quickNewChat) },
                leadingContent = { Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null) },
                modifier = Modifier.clickable { onSelect(QuickCreateType.CHAT) }
            )
            ListItem(
                headlineContent = { Text(strings.quickNewGroup) },
                leadingContent = { Icon(Icons.Outlined.Groups, contentDescription = null) },
                modifier = Modifier.clickable { onSelect(QuickCreateType.GROUP) }
            )
            ListItem(
                headlineContent = { Text(strings.quickNewCommunity) },
                leadingContent = { Icon(Icons.Outlined.Diversity3, contentDescription = null) },
                modifier = Modifier.clickable { onSelect(QuickCreateType.COMMUNITY) }
            )
            ListItem(
                headlineContent = { Text(strings.quickNewChannel) },
                leadingContent = { Icon(Icons.Outlined.Campaign, contentDescription = null) },
                modifier = Modifier.clickable { onSelect(QuickCreateType.CHANNEL) }
            )
            ListItem(
                headlineContent = { Text(strings.quickNewStatus) },
                leadingContent = { Icon(Icons.Outlined.AutoStories, contentDescription = null) },
                modifier = Modifier.clickable { onSelect(QuickCreateType.STATUS) }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ListItem(
                headlineContent = { Text(strings.quickJoinInvite) },
                leadingContent = { Icon(Icons.Outlined.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                modifier = Modifier.clickable { onSelect(QuickCreateType.JOIN_INVITE) }
            )
        }
    }
}

@Composable
fun CreateConversationDialog(
    isGroup: Boolean,
    directory: List<PublicProfile>,
    onDismiss: () -> Unit,
    onCreate: (title: String, peerUid: String?, description: String, colorHex: String) -> Unit
) {
    val strings = LocalStrings.current
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var selectedPeer by remember { mutableStateOf<PublicProfile?>(null) }
    var selectedColor by remember { mutableStateOf(AvatarColors.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGroup) strings.quickNewGroup else strings.quickNewChat) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.groupTitleLabel) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(strings.descriptionLabel) },
                    maxLines = 2
                )
                if (!isGroup) {
                    Text(strings.selectContactLabel, style = MaterialTheme.typography.labelMedium)
                    if (directory.isEmpty()) {
                        Text(strings.noContactsFound, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            directory.forEach { user ->
                                FilterChip(
                                    selected = selectedPeer?.userId == user.userId,
                                    onClick = {
                                        selectedPeer = user
                                        if (title.isBlank()) title = user.displayName
                                    },
                                    label = { Text(user.displayName) }
                                )
                            }
                        }
                    }
                }
                ColorPickerRow(AvatarColors, selectedColor) { selectedColor = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onCreate(title.trim(), selectedPeer?.userId, desc.trim(), selectedColor)
                    onDismiss()
                }
            }) { Text(strings.create) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
fun CreateCommunityDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, desc: String, announcement: String, colorHex: String) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var announcement by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(AvatarColors[1]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.quickNewCommunity) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.groupTitleLabel) }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.descriptionLabel) }, maxLines = 2)
                OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text(strings.announcementLabel) }, maxLines = 2)
                ColorPickerRow(AvatarColors, selectedColor) { selectedColor = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    onCreate(name.trim(), desc.trim(), announcement.trim(), selectedColor)
                    onDismiss()
                }
            }) { Text(strings.create) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
fun CreateChannelDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, desc: String, category: String, colorHex: String) -> Unit
) {
    val strings = LocalStrings.current
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Tech") }
    var selectedColor by remember { mutableStateOf(AvatarColors[2]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.quickNewChannel) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.groupTitleLabel) }, singleLine = true)
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.descriptionLabel) }, maxLines = 2)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(strings.categoryLabel) }, singleLine = true)
                ColorPickerRow(AvatarColors, selectedColor) { selectedColor = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    onCreate(name.trim(), desc.trim(), category.trim(), selectedColor)
                    onDismiss()
                }
            }) { Text(strings.create) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
fun CreateStatusDialog(
    onDismiss: () -> Unit,
    onCreate: (caption: String, bgColorHex: String, privacy: String) -> Unit
) {
    val strings = LocalStrings.current
    var caption by remember { mutableStateOf("") }
    var bgHex by remember { mutableStateOf(StatusBgPresets.first()) }
    var privacy by remember { mutableStateOf("everyone") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.quickNewStatus) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    color = parseHexColor(bgHex, Color(0xFF0B3F36)),
                    modifier = Modifier.fillMaxWidth().height(92.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = caption.ifBlank { strings.statusPreviewLabel },
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 3
                        )
                    }
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text(strings.statusCaptionLabel) },
                    maxLines = 4
                )
                ColorPickerRow(StatusBgPresets, bgHex) { bgHex = it }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("everyone" to strings.optEveryone, "contacts" to strings.optContacts).forEach { (k, label) ->
                        FilterChip(selected = privacy == k, onClick = { privacy = k }, label = { Text(label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (caption.isNotBlank()) {
                    onCreate(caption.trim(), bgHex, privacy)
                    onDismiss()
                }
            }) { Text(strings.send) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
fun JoinByInviteCodeDialog(
    onDismiss: () -> Unit,
    onJoin: (code: String) -> Unit
) {
    val strings = LocalStrings.current
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.joinByCodeTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(16) },
                    label = { Text(strings.inviteCodeLabel) },
                    placeholder = { Text(strings.joinByCodeHint) },
                    leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = code.trim().uppercase()
                    if (clean.length >= 4) {
                        onJoin(clean)
                        onDismiss()
                    }
                }
            ) { Text(strings.joinBtn) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
fun SubmitReportDialog(
    targetType: String,
    targetId: String,
    targetLabel: String,
    snippet: String?,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val strings = LocalStrings.current
    var reason by remember { mutableStateOf("spam") }
    var details by remember { mutableStateOf("") }
    val reasons = listOf("spam", "fraud", "impersonation", "abuse", "harassment", "fake")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.reportSubmitTitle}: $targetLabel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.reportReasonLabel, style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reasons.forEach { r ->
                        FilterChip(selected = reason == r, onClick = { reason = r }, label = { Text(r) })
                    }
                }
                if (!snippet.isNullOrBlank()) {
                    Text(
                        text = "\"${snippet.take(120)}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(strings.reportDetailsLabel) },
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSubmit(reason, details.trim())
                onDismiss()
            }) { Text(strings.submitReport) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
private fun ColorPickerRow(
    colors: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Spacer(Modifier.height(2.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        colors.forEach { hex ->
            val selected = hex.equals(selectedHex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(parseHexColor(hex))
                    .border(
                        width = if (selected) 2.5.dp else 0.dp,
                        color = if (selected) Color.White else Color.Transparent,
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) }
            )
        }
    }
}
