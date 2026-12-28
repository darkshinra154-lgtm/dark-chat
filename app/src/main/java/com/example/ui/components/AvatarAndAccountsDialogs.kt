package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarIdentityConfig
import com.example.data.SavedAccountBookmark
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun AvatarStudioDialog(
    current: AvatarIdentityConfig,
    isAr: Boolean,
    onSave: (AvatarIdentityConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var emoji by remember(current) { mutableStateOf(current.emoji) }
    var frameHex by remember(current) { mutableStateOf(current.frameHex) }
    var bgHex by remember(current) { mutableStateOf(current.bgHex) }
    var badge by remember(current) { mutableStateOf(current.badge) }
    var mood by remember(current) { mutableStateOf(current.moodLabel) }

    val emojis = listOf("😎", "😊", "🤖", "🦁", "🐱", "🦉", "⚡", "🌙", "☕", "🎯", "🔥", "💎", "🎧", "🧠", "🚀", "🌟")
    val badges = listOf("", "👑", "✨", "💚", "🎯", "🛡️", "🎵", "⚡")
    val palettes = listOf(
        "#1DAA61" to "#0B3F36",
        "#0EA5E9" to "#0A2540",
        "#8B5CF6" to "#1F1238",
        "#F97316" to "#3B1A08",
        "#EC4899" to "#3B0D24",
        "#64748B" to "#111827"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Face, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "استوديو الأفاتار والهوية" else "Avatar Studio", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Surface(
                        shape = CircleShape,
                        color = parseHexColor(bgHex, Color(0xFF0B3F36)),
                        border = BorderStroke(4.dp, parseHexColor(frameHex, MaterialTheme.colorScheme.primary)),
                        modifier = Modifier.size(96.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(emoji, fontSize = 44.sp)
                        }
                    }
                    if (badge.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(2.dp, parseHexColor(frameHex)),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) { Text(badge, fontSize = 15.sp) }
                        }
                    }
                }
                if (mood.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                        Text(mood, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                    }
                }

                Text(if (isAr) "الشخصية / الإيموجي" else "Character", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.Start))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    emojis.chunked(4).forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            row.forEach { e ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (emoji == e) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).clickable { emoji = e }
                                ) {
                                    Box(contentAlignment = Alignment.Center) { Text(e, fontSize = 22.sp) }
                                }
                            }
                        }
                    }
                }

                Text(if (isAr) "لون الإطار والخلفية" else "Frame & Background", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.Start))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palettes.forEach { (fg, bg) ->
                        val active = fg == frameHex
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(bg))
                                .border(if (active) 3.dp else 1.5.dp, parseHexColor(fg), CircleShape)
                                .clickable {
                                    frameHex = fg
                                    bgHex = bg
                                }
                        )
                    }
                }

                Text(if (isAr) "شارة جانبية" else "Badge", style = MaterialTheme.typography.labelLarge, modifier = Modifier.align(Alignment.Start))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    badges.forEach { b ->
                        FilterChip(
                            selected = badge == b,
                            onClick = { badge = b },
                            label = { Text(b.ifBlank { if (isAr) "بدون" else "None" }) },
                            shape = RoundedCornerShape(999.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = mood,
                    onValueChange = { mood = it.take(28) },
                    label = { Text(if (isAr) "حالة سريعة / مزاج" else "Mood label") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") } },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                onClick = {
                    onSave(AvatarIdentityConfig(emoji, frameHex, bgHex, badge, mood.trim()))
                    onDismiss()
                },
                modifier = Modifier.testTag("save_avatar_studio_button")
            ) {
                Text(if (isAr) "حفظ" else "Save")
            }
        }
    )
}

@Composable
fun SavedAccountsDialog(
    currentEmail: String,
    currentDisplayName: String,
    currentServerUrl: String,
    accounts: List<SavedAccountBookmark>,
    isAr: Boolean,
    onSaveAccounts: (List<SavedAccountBookmark>) -> Unit,
    onSwitchSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    var emailInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "إدارة وتبديل الحسابات" else "Saved Accounts & Switch", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isAr) "سجل الحسابات المحلية لتسهيل التبديل. لا يتم تخزين كلمات المرور أو رموز الجلسة هنا."
                    else "Bookmark local accounts for quick switching. Passwords and tokens are never stored here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (currentEmail.isNotBlank() && accounts.none { it.email.equals(currentEmail, ignoreCase = true) }) {
                    Button(
                        shape = RoundedCornerShape(999.dp),
                        onClick = {
                            val item = SavedAccountBookmark(
                                id = "acc_${System.currentTimeMillis()}",
                                email = currentEmail,
                                displayName = currentDisplayName.ifBlank { currentEmail },
                                serverUrl = currentServerUrl,
                                lastUsedMillis = System.currentTimeMillis()
                            )
                            onSaveAccounts(listOf(item) + accounts)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isAr) "حفظ الحساب الحالي ($currentEmail)" else "Bookmark current ($currentEmail)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(if (isAr) "اسم وصفي (مثلاً: العمل)" else "Label (e.g. Work)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it },
                        label = { Text(if (isAr) "البريد الإلكتروني" else "Email") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        enabled = emailInput.contains("@"),
                        shape = RoundedCornerShape(999.dp),
                        onClick = {
                            val item = SavedAccountBookmark(
                                id = "acc_${System.currentTimeMillis()}",
                                email = emailInput.trim(),
                                displayName = nameInput.trim().ifBlank { emailInput.trim() },
                                serverUrl = currentServerUrl
                            )
                            onSaveAccounts(listOf(item) + accounts)
                            emailInput = ""
                            nameInput = ""
                        }
                    ) {
                        Text(if (isAr) "إضافة" else "Add")
                    }
                }

                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(accounts, key = { it.id }) { acc ->
                        val isCurrent = acc.email.equals(currentEmail, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                InitialsAvatar(name = acc.displayName, colorHex = if (isCurrent) "#1DAA61" else "#475569", size = 36.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(acc.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text(acc.email, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (!isCurrent) {
                                    IconButton(onClick = {
                                        onDismiss()
                                        onSwitchSignOut()
                                    }) {
                                        Icon(Icons.Outlined.SwapHoriz, contentDescription = if (isAr) "تبديل الحساب" else "Switch account", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                IconButton(onClick = { onSaveAccounts(accounts.filterNot { it.id == acc.id }) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = if (isAr) "إزالة" else "Remove", tint = MaterialTheme.colorScheme.error)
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
