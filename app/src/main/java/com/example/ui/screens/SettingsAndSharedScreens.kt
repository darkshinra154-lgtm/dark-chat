package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.EmeraldAvatar
import com.example.ui.components.formatClock
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalChatPalette

@Composable
fun SettingsScreen(
    user: UserProfile?,
    themeMode: String,
    sessions: List<DeviceSession>,
    scheduledItems: List<ScheduledItem>,
    blockedIds: List<String> = emptyList(),
    onBack: () -> Unit,
    onSetTheme: (String) -> Unit,
    onUpdateProfile: (name: String, about: String, phone: String) -> Unit,
    onUpdatePrivacy: (key: String, value: Any) -> Unit,
    onToggle2fa: (enabled: Boolean, pin: String) -> Unit,
    onRevokeSession: (String) -> Unit,
    onCancelScheduled: (String) -> Unit = {},
    onUnblockUser: (String) -> Unit = {},
    onSetAppLockPin: (String) -> Unit,
    onOpenThemes: () -> Unit = {},
    onOpenVault: () -> Unit = {},
    onOpenBusiness: () -> Unit = {},
    onLogout: () -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalChatPalette.current
    var showProfileDialog by remember { mutableStateOf(false) }
    var show2faDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
                Text("الإعدادات", style = MaterialTheme.typography.titleLarge)
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                ListItem(
                    headlineContent = { Text(user?.displayName.orEmpty(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
                    supportingContent = { Text("${user?.about.orEmpty()}\n${user?.email.orEmpty()}", color = palette.mutedText) },
                    leadingContent = { EmeraldAvatar(user?.displayName ?: "أ", user?.avatarUrl.orEmpty(), size = 56.dp) },
                    trailingContent = { Icon(Icons.Rounded.Edit, null) },
                    modifier = Modifier.clickable { showProfileDialog = true }.padding(vertical = 6.dp)
                )
                HorizontalDivider(color = palette.divider)
            }

            item {
                Text("المظهر والتخصيص", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(16.dp, 14.dp, 16.dp, 4.dp))
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("light" to "فاتح", "dark" to "داكن", "amoled" to "AMOLED", "system" to "النظام").forEach { (k, label) ->
                        FilterChip(selected = themeMode == k, onClick = { onSetTheme(k) }, label = { Text(label) })
                    }
                }
                ListItem(
                    headlineContent = { Text("استوديو الثيمات والفقاعات والخلفيات") },
                    supportingContent = { Text("6 ثيمات جاهزة + ألوان فقاعات وخلفيات مخصصة") },
                    leadingContent = { Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable { onOpenThemes() }
                )
                ListItem(
                    headlineContent = { Text("خزنة المحادثات المقفلة") },
                    supportingContent = { Text("إخفاء وحماية المحادثات برمز PIN مستقل") },
                    leadingContent = { Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable { onOpenVault() }
                )
                ListItem(
                    headlineContent = { Text("أدوات الأعمال والردود السريعة والكتالوج") },
                    supportingContent = { Text("ساعات العمل، الردود التلقائية، ومنتجاتك") },
                    leadingContent = { Icon(Icons.Rounded.Storefront, null, tint = MaterialTheme.colorScheme.primary) },
                    modifier = Modifier.clickable { onOpenBusiness() }
                )
            }

            item {
                Text("الحساب والأمان", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 4.dp))
                ListItem(
                    headlineContent = { Text("التحقق بخطوتين (2FA PIN)") },
                    supportingContent = { Text(if (user?.twoFactorEnabled == true) "مفعّل" else "غير مفعّل") },
                    leadingContent = { Icon(Icons.Rounded.Security, null) },
                    modifier = Modifier.clickable { show2faDialog = true }
                )
                ListItem(
                    headlineContent = { Text("قفل التطبيق برمز سري") },
                    leadingContent = { Icon(Icons.Rounded.Fingerprint, null) },
                    modifier = Modifier.clickable { showPinDialog = true }
                )
                ListItem(
                    headlineContent = { Text("إيصالات القراءة") },
                    leadingContent = { Icon(Icons.Rounded.DoneAll, null) },
                    trailingContent = {
                        Switch(
                            checked = user?.privacy?.readReceipts ?: true,
                            onCheckedChange = { onUpdatePrivacy("readReceipts", it) }
                        )
                    }
                )
                ListItem(
                    headlineContent = { Text("تنبيهات الاحتيال (Scam Alert)") },
                    leadingContent = { Icon(Icons.Rounded.Shield, null) },
                    trailingContent = {
                        Switch(
                            checked = user?.privacy?.scamAlert ?: true,
                            onCheckedChange = { onUpdatePrivacy("scamAlert", it) }
                        )
                    }
                )
            }

            item {
                Text("الأجهزة المرتبطة (${sessions.size}/4)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 4.dp))
            }
            items(sessions, key = { it.id }) { s ->
                ListItem(
                    headlineContent = { Text(s.deviceName + if (s.current) " (هذا الجهاز)" else "") },
                    supportingContent = { Text("${s.platform} • ${formatClock(s.lastActiveAt)}") },
                    leadingContent = { Icon(Icons.Rounded.Devices, null) },
                    trailingContent = {
                        if (!s.current) {
                            TextButton(onClick = { onRevokeSession(s.id) }) { Text("إنهاء", color = palette.danger) }
                        }
                    }
                )
            }

            if (scheduledItems.isNotEmpty()) {
                item {
                    Text("الرسائل المجدولة (${scheduledItems.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 4.dp))
                }
                items(scheduledItems, key = { it.id }) { it ->
                    ListItem(
                        headlineContent = { Text(it.text, maxLines = 1) },
                        supportingContent = { Text("تُرسل: ${formatClock(it.sendAt)}") },
                        leadingContent = { Icon(Icons.Rounded.ScheduleSend, null) },
                        trailingContent = {
                            TextButton(onClick = { onCancelScheduled(it.id) }) {
                                Text("إلغاء", color = palette.danger)
                            }
                        }
                    )
                }
            }

            if (blockedIds.isNotEmpty()) {
                item {
                    Text("جهات الاتصال المحظورة (${blockedIds.size})", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(16.dp, 16.dp, 16.dp, 4.dp))
                }
                items(blockedIds, key = { it }) { bid ->
                    ListItem(
                        headlineContent = { Text(bid) },
                        leadingContent = { Icon(Icons.Rounded.Block, null, tint = palette.danger) },
                        trailingContent = {
                            TextButton(onClick = { onUnblockUser(bid) }) { Text("إلغاء الحظر") }
                        }
                    )
                }
            }

            item {
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 12.dp))
                ListItem(
                    headlineContent = { Text("تسجيل الخروج", color = palette.danger, fontWeight = FontWeight.Bold) },
                    leadingContent = { Icon(Icons.Rounded.Logout, null, tint = palette.danger) },
                    modifier = Modifier.clickable { onLogout() }
                )
            }
        }
    }

    if (showProfileDialog) {
        var name by remember { mutableStateOf(user?.displayName.orEmpty()) }
        var about by remember { mutableStateOf(user?.about.orEmpty()) }
        var phone by remember { mutableStateOf(user?.phone.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("تعديل الملف الشخصي") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("الاسم") })
                    OutlinedTextField(value = about, onValueChange = { about = it }, label = { Text("حول") })
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("رقم الهاتف (اختياري)") })
                }
            },
            confirmButton = { Button(onClick = { onUpdateProfile(name, about, phone); showProfileDialog = false }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("إلغاء") } }
        )
    }

    if (show2faDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { show2faDialog = false },
            title = { Text("التحقق بخطوتين") },
            text = { OutlinedTextField(value = pin, onValueChange = { if (it.length <= 6) pin = it }, label = { Text("أدخل PIN من 6 أرقام") }) },
            confirmButton = { Button(onClick = { if (pin.length == 6) { onToggle2fa(true, pin); show2faDialog = false } }) { Text("تفعيل") } },
            dismissButton = { TextButton(onClick = { onToggle2fa(false, ""); show2faDialog = false }) { Text("تعطيل") } }
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("قفل التطبيق") },
            text = { OutlinedTextField(value = pin, onValueChange = { if (it.length <= 4) pin = it }, label = { Text("رمز من 4 أرقام (أو فارغ للإلغاء)") }) },
            confirmButton = { Button(onClick = { onSetAppLockPin(pin); showPinDialog = false }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun GlobalSearchScreen(
    messages: List<MessageItem>,
    users: List<UserProfile>,
    channels: List<ChannelItem>,
    onSearch: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onStartDirect: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalChatPalette.current
    var q by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
            OutlinedTextField(
                value = q,
                onValueChange = { q = it; onSearch(it) },
                placeholder = { Text("ابحث في الرسائل، المستخدمين، القنوات…") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
            )
        }
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (users.isNotEmpty()) {
                item { Text("جهات الاتصال", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(16.dp, 8.dp)) }
                items(users, key = { it.id }) { u ->
                    ListItem(
                        headlineContent = { Text(u.displayName) },
                        supportingContent = { Text("@${u.username}") },
                        leadingContent = { EmeraldAvatar(u.displayName, size = 40.dp) },
                        modifier = Modifier.clickable { onStartDirect(u.id) }
                    )
                }
            }
            if (channels.isNotEmpty()) {
                item { Text("القنوات", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(16.dp, 8.dp)) }
                items(channels, key = { it.id }) { ch ->
                    ListItem(headlineContent = { Text(ch.name) }, supportingContent = { Text("@${ch.handle}") }, leadingContent = { Icon(Icons.Rounded.Campaign, null) })
                }
            }
            if (messages.isNotEmpty()) {
                item { Text("الرسائل", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(16.dp, 8.dp)) }
                items(messages, key = { it.id }) { m ->
                    ListItem(
                        headlineContent = { Text(m.senderName) },
                        supportingContent = { Text(m.text, maxLines = 2, color = palette.mutedText) },
                        modifier = Modifier.clickable { onOpenChat(m.chatId) }
                    )
                }
            }
        }
    }
}

@Composable
fun ChatInfoScreen(
    chat: ChatItem,
    myUserId: String = "",
    onBack: () -> Unit,
    onSetDisappearing: (Int) -> Unit,
    onToggleAdvancedPrivacy: (Boolean) -> Unit,
    onToggleLockChat: (Boolean) -> Unit = {},
    onUpdateGroupPerms: (send: String, edit: String, add: String, approval: Boolean) -> Unit = { _, _, _, _ -> },
    onResetInviteCode: () -> Unit = {},
    onRespondJoinRequest: (userId: String, action: String) -> Unit = { _, _ -> },
    onExportChat: () -> Unit = {},
    onBlock: () -> Unit,
    onReport: (String) -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalChatPalette.current
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
                Text("معلومات المحادثة", style = MaterialTheme.typography.titleLarge)
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    EmeraldAvatar(chat.title, chat.avatarUrl, size = 90.dp, isGroup = chat.type == "group")
                    Spacer(Modifier.height(10.dp))
                    Text(chat.title, style = MaterialTheme.typography.headlineSmall)
                    if (chat.description.isNotBlank()) Text(chat.description, color = palette.mutedText)
                }
            }
            item {
                Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("الرسائل المختفية", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0 to "إيقاف", 86400 to "24 ساعة", 604800 to "7 أيام").forEach { (sec, label) ->
                                FilterChip(selected = chat.disappearingSeconds == sec, onClick = { onSetDisappearing(sec) }, label = { Text(label) })
                            }
                        }
                    }
                }
            }
            item {
                ListItem(
                    headlineContent = { Text("الخصوصية المتقدمة (منع التصدير)") },
                    trailingContent = { Switch(checked = chat.advancedPrivacy, onCheckedChange = onToggleAdvancedPrivacy) }
                )
                ListItem(
                    headlineContent = { Text("قفل المحادثة في الخزنة") },
                    supportingContent = { Text("إخفاء المحادثة خلف رمز PIN") },
                    leadingContent = { Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingContent = { Switch(checked = chat.locked, onCheckedChange = onToggleLockChat) }
                )
            }
            if (chat.type == "group") {
                val isAdmin = myUserId.isEmpty() || myUserId in chat.adminIds
                if (chat.inviteCode.isNotBlank()) {
                    item {
                        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                        Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("رابط وكود الدعوة", fontWeight = FontWeight.Bold)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(chat.inviteCode, fontFamily = JetBrainsMonoFamily, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Row {
                                        TextButton(onClick = { clipboard.setText(androidx.compose.ui.text.AnnotatedString(chat.inviteCode)) }) { Text("نسخ") }
                                        if (isAdmin) TextButton(onClick = onResetInviteCode) { Text("تجديد") }
                                    }
                                }
                            }
                        }
                    }
                }
                if (isAdmin) {
                    item {
                        Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("صلاحيات المجموعة", fontWeight = FontWeight.Bold)
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("الإرسال للمشرفين فقط")
                                    Switch(
                                        checked = chat.sendMessagesPerm == "admins",
                                        onCheckedChange = { onUpdateGroupPerms(if (it) "admins" else "all", chat.editInfoPerm, chat.addMembersPerm, chat.approvalRequired) }
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("تعديل المعلومات للمشرفين فقط")
                                    Switch(
                                        checked = chat.editInfoPerm == "admins",
                                        onCheckedChange = { onUpdateGroupPerms(chat.sendMessagesPerm, if (it) "admins" else "all", chat.addMembersPerm, chat.approvalRequired) }
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("الموافقة على الأعضاء الجدد")
                                    Switch(
                                        checked = chat.approvalRequired,
                                        onCheckedChange = { onUpdateGroupPerms(chat.sendMessagesPerm, chat.editInfoPerm, chat.addMembersPerm, it) }
                                    )
                                }
                            }
                        }
                    }
                    if (chat.joinRequests.isNotEmpty()) {
                        item {
                            Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("طلبات الانضمام (${chat.joinRequests.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    chat.joinRequests.forEach { jr ->
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Text(jr.displayName, modifier = Modifier.weight(1f))
                                            TextButton(onClick = { onRespondJoinRequest(jr.userId, "approve") }) { Text("قبول") }
                                            TextButton(onClick = { onRespondJoinRequest(jr.userId, "reject") }) { Text("رفض", color = palette.danger) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (chat.safetyNumber.isNotBlank()) {
                item {
                    Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text("رقم الأمان", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(chat.safetyNumber, fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            item {
                if (!chat.advancedPrivacy) {
                    OutlinedButton(
                        onClick = onExportChat,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("تصدير ومشاركة المحادثة (.txt)")
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Button(
                    onClick = { onReport("إساءة استخدام") },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.warning.copy(alpha = 0.2f), contentColor = palette.warning),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("إبلاغ عن المحادثة") }
                Spacer(Modifier.height(6.dp))
                if (chat.peer != null) {
                    Button(
                        onClick = onBlock,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.danger.copy(alpha = 0.16f), contentColor = palette.danger),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حظر جهة الاتصال") }
                }
            }
        }
    }
}

@Composable
fun StarredMessagesScreen(
    messages: List<MessageItem>,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit
) {
    BackHandler { onBack() }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
                Text("الرسائل المميزة", style = MaterialTheme.typography.titleLarge)
            }
        }
        if (messages.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("لا توجد رسائل مميزة بنجمة.") }
        } else {
            LazyColumn {
                items(messages, key = { it.id }) { m ->
                    ListItem(
                        headlineContent = { Text(m.senderName) },
                        supportingContent = { Text(m.text) },
                        trailingContent = { Text(formatClock(m.createdAt)) },
                        modifier = Modifier.clickable { onOpenChat(m.chatId) }
                    )
                }
            }
        }
    }
}
