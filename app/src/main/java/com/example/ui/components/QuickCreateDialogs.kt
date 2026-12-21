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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import kotlinx.coroutines.launch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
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
    val isAr = strings.filterAll == "الكل"
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 28.dp)) {
            Text(
                text = strings.quickCreateTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            WhatsAppHairlineDivider()
            QuickActionRow(
                Icons.Outlined.ChatBubbleOutline, Color(0xFF1DAA61), strings.quickNewChat,
                if (isAr) "ابدأ محادثة مباشرة فورية" else "Start a direct conversation"
            ) { onSelect(QuickCreateType.CHAT) }
            QuickActionRow(
                Icons.Outlined.Groups, Color(0xFF008069), strings.quickNewGroup,
                if (isAr) "مجموعة مع استطلاعات وفعاليات" else "Group with polls & events"
            ) { onSelect(QuickCreateType.GROUP) }
            QuickActionRow(
                Icons.Outlined.Diversity3, Color(0xFF0284C7), strings.quickNewCommunity,
                if (isAr) "اجمع مجموعاتك في مكان واحد" else "Organize topic-based groups"
            ) { onSelect(QuickCreateType.COMMUNITY) }
            QuickActionRow(
                Icons.Outlined.Campaign, Color(0xFF8B5CF6), strings.quickNewChannel,
                if (isAr) "بث التحديثات للمتابعين" else "Broadcast updates to followers"
            ) { onSelect(QuickCreateType.CHANNEL) }
            QuickActionRow(
                Icons.Outlined.AutoStories, Color(0xFFF59E0B), strings.quickNewStatus,
                if (isAr) "شارك حالة تختفي خلال 24 ساعة" else "Share a 24h status update"
            ) { onSelect(QuickCreateType.STATUS) }
            WhatsAppHairlineDivider(startIndent = 72.dp)
            QuickActionRow(
                Icons.Outlined.Key, MaterialTheme.colorScheme.primary, strings.quickJoinInvite,
                if (isAr) "ادخل باستخدام كود الدعوة" else "Join with an invite code"
            ) { onSelect(QuickCreateType.JOIN_INVITE) }
        }
    }
}

@Composable
private fun QuickActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = tint.copy(alpha = 0.14f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (isGroup) strings.quickNewGroup else strings.quickNewChat, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.groupTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text(strings.descriptionLabel) },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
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
                                    shape = RoundedCornerShape(999.dp),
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
            Button(
                shape = RoundedCornerShape(999.dp),
                onClick = {
                    if (title.isNotBlank()) {
                        onCreate(title.trim(), selectedPeer?.userId, desc.trim(), selectedColor)
                        onDismiss()
                    }
                }
            ) { Text(strings.create) }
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
        shape = RoundedCornerShape(24.dp),
        title = { Text(strings.quickNewCommunity, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.groupTitleLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.descriptionLabel) }, maxLines = 2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text(strings.announcementLabel) }, maxLines = 2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                ColorPickerRow(AvatarColors, selectedColor) { selectedColor = it }
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name.trim(), desc.trim(), announcement.trim(), selectedColor)
                        onDismiss()
                    }
                }
            ) { Text(strings.create) }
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
        shape = RoundedCornerShape(24.dp),
        title = { Text(strings.quickNewChannel, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.groupTitleLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(strings.descriptionLabel) }, maxLines = 2, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text(strings.categoryLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                ColorPickerRow(AvatarColors, selectedColor) { selectedColor = it }
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                onClick = {
                    if (name.isNotBlank()) {
                        onCreate(name.trim(), desc.trim(), category.trim(), selectedColor)
                        onDismiss()
                    }
                }
            ) { Text(strings.create) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

@Composable
fun CreateStatusDialog(
    onDismiss: () -> Unit,
    onGenerateAiCaption: (suspend (mood: String) -> Result<Pair<String, String>>)? = null,
    onCreate: (caption: String, bgColorHex: String, privacy: String) -> Unit
) {
    val strings = LocalStrings.current
    val isAr = strings.filterAll == "الكل"
    var caption by remember { mutableStateOf("") }
    var bgHex by remember { mutableStateOf(StatusBgPresets.first()) }
    var privacy by remember { mutableStateOf("everyone") }
    var aiLoading by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val previewColor = parseHexColor(bgHex, Color(0xFF0B3F36))

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = { Text(strings.quickNewStatus, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = previewColor,
                    modifier = Modifier.fillMaxWidth().height(112.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(previewColor.copy(alpha = 0.9f), Color(0xAA070B0E))
                                )
                            )
                            .padding(14.dp)
                    ) {
                        Text(
                            text = caption.ifBlank { strings.statusPreviewLabel },
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 3
                        )
                    }
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text(strings.statusCaptionLabel) },
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("status_caption_input")
                )
                if (onGenerateAiCaption != null) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = {
                            if (aiLoading) return@OutlinedButton
                            aiLoading = true
                            scope.launch {
                                onGenerateAiCaption(caption.trim())
                                    .onSuccess { (text, suggestedHex) ->
                                        caption = text
                                        if (suggestedHex.startsWith("#")) bgHex = suggestedHex
                                    }
                                aiLoading = false
                            }
                        },
                        enabled = !aiLoading,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth().testTag("status_ai_caption_button")
                    ) {
                        Text(
                            if (aiLoading) {
                                if (isAr) "جارٍ اقتراح حالة..." else "Generating..."
                            } else {
                                if (isAr) "✨ اقتراح حالة ذكية بـ Gemini" else "✨ Suggest caption with Gemini"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                ColorPickerRow(StatusBgPresets, bgHex) { bgHex = it }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("everyone" to strings.optEveryone, "contacts" to strings.optContacts).forEach { (k, label) ->
                        FilterChip(
                            selected = privacy == k,
                            onClick = { privacy = k },
                            shape = RoundedCornerShape(999.dp),
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                enabled = caption.isNotBlank(),
                onClick = {
                    if (caption.isNotBlank()) {
                        onCreate(caption.trim(), bgHex, privacy)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("status_publish_button")
            ) { Text(strings.send) }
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
    val isAr = strings.filterAll == "الكل"

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(strings.joinByCodeTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(260) },
                    label = { Text(if (isAr) "رابط الدعوة أو الرمز" else "Invite link or code") },
                    placeholder = { Text("https://.../invite/group/DC-XXXX") },
                    leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("join_invite_input")
                )
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                onClick = {
                    val clean = code.trim()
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
