package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.ServerApiClient
import com.example.core.ServerHealth
import com.example.data.BlockedUser
import com.example.data.LinkChallenge
import com.example.data.LinkedDevice
import com.example.data.ModerationReport
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.WhatsAppSectionGap
import com.example.ui.components.parseHexColor
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ThemeMode
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.graphics.SolidColor
import com.example.ui.theme.DarkChatThemeDefaults
import kotlinx.coroutines.launch

@Composable
fun SettingsTab(
    serverUrl: String,
    streamConnected: Boolean,
    onCheckServerHealth: suspend (String) -> ServerHealth,
    onChangeServerUrl: (String) -> Unit,
    profileState: UiState<UserProfile?>,
    blockedUsers: List<BlockedUser>,
    devices: List<LinkedDevice>,
    myReports: List<ModerationReport>,
    isAdmin: Boolean,
    openReportsCount: Int,
    themeMode: ThemeMode,
    language: AppLanguage,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onUpdateProfile: (name: String, username: String, bio: String, colorHex: String) -> Unit,
    onUpdatePrivacy: (lastSeen: String, photo: String, about: String, readReceipts: Boolean, groups: String, silenceUnknown: Boolean, discoverable: Boolean) -> Unit,
    onUnblockUser: (String) -> Unit,
    onAddDevice: (String) -> Unit,
    onRevokeDevice: (String) -> Unit,
    onSendEmailInvite: (toEmail: String, inviteCode: String, onResult: (Result<String>) -> Unit) -> Unit,
    onChangePassword: (current: String, next: String, onDone: (Boolean) -> Unit) -> Unit,
    onOpenAdminCenter: () -> Unit,
    onOpenReportDialog: () -> Unit,
    onSignOut: () -> Unit,
    appLockPinHash: String = "",
    onSaveAppLockPinHash: (String) -> Unit = {},
    onCreateLinkChallenge: suspend () -> Result<LinkChallenge> = { Result.failure(Exception("Unavailable")) },
    onApproveLinkCode: suspend (String) -> Result<String> = { Result.failure(Exception("Unavailable")) },
    onExportDataJson: suspend () -> Result<String> = { Result.failure(Exception("Unavailable")) },
    onDeleteAccount: suspend (String) -> Result<String> = { Result.failure(Exception("Unavailable")) },
    aiEnabled: Boolean = true,
    onToggleAiEnabled: (Boolean) -> Unit = {},
    keepChatsArchived: Boolean = true,
    onToggleKeepChatsArchived: (Boolean) -> Unit = {}
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    val isAr = language == AppLanguage.AR
    val uiScope = rememberCoroutineScope()

    var showEditProfile by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showPrivacyCheckup by remember { mutableStateOf(false) }
    var showAppLockDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showDevicesDialog by remember { mutableStateOf(false) }
    var showReportsDialog by remember { mutableStateOf(false) }
    var showServerInfo by remember { mutableStateOf(false) }
    var showInviteEmailDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var settingsQuery by remember { mutableStateOf("") }
    val extras = DarkChatThemeDefaults.colors
    val q = settingsQuery.trim().lowercase()
    fun matches(vararg terms: String): Boolean = q.isEmpty() || terms.any { it.lowercase().contains(q) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        // Official WhatsApp Profile Header Row (64dp avatar + bio + QR shortcut)
        item(key = "profile_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showEditProfile = true }
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .testTag("edit_profile_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InitialsAvatar(
                    name = profile?.displayName ?: "Dark Chat",
                    colorHex = profile?.avatarColorHex ?: "#1DAA61",
                    size = 64.dp,
                    onlineDot = streamConnected
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = profile?.displayName ?: "Dark Chat User",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when (profile?.accountStatus ?: "active") {
                                "active" -> MaterialTheme.colorScheme.primaryContainer
                                "suspended" -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
                                else -> MaterialTheme.colorScheme.errorContainer
                            }
                        ) {
                            Text(
                                text = when (profile?.accountStatus ?: "active") {
                                    "suspended" -> strings.accountSuspended
                                    "banned" -> strings.accountBanned
                                    else -> strings.accountActive
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if ((profile?.accountStatus ?: "active") == "active") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = profile?.bio?.ifBlank { "@${profile.username}" } ?: "@user",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    if (!profile?.email.isNullOrBlank()) {
                        Text(
                            text = profile.email,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }
                }
                IconButton(
                    onClick = { showDevicesDialog = true },
                    modifier = Modifier.testTag("settings_qr_shortcut")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCode2,
                        contentDescription = strings.linkedDevices,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            WhatsAppHairlineDivider()
        }

        // Sleek WhatsApp Search Settings Pill
        item(key = "settings_search_bar") {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = extras.searchPill,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(42.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (settingsQuery.isEmpty()) {
                            Text(
                                text = if (isAr) "بحث في الإعدادات..." else "Search settings...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = settingsQuery,
                            onValueChange = { settingsQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth().testTag("settings_search_input")
                        )
                    }
                    if (settingsQuery.isNotEmpty()) {
                        IconButton(onClick = { settingsQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Appearance & Language (flat WhatsApp row section)
        if (matches(strings.appearanceSection, strings.themeDark, strings.themeLight, "theme", "language", "مظهر", "لغة")) {
        item(key = "appearance_section") {
            SettingsSectionLabel(strings.appearanceSection)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.DARK to strings.themeDark,
                            ThemeMode.LIGHT to strings.themeLight,
                            ThemeMode.SYSTEM to strings.themeSystem
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onSetThemeMode(mode) },
                                label = { Text(label) },
                                shape = RoundedCornerShape(999.dp),
                                border = null,
                                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = language == AppLanguage.AR,
                            onClick = { onSetLanguage(AppLanguage.AR) },
                            label = { Text("العربية") },
                            shape = RoundedCornerShape(999.dp),
                            border = null,
                            modifier = Modifier.testTag("lang_chip_ar")
                        )
                        FilterChip(
                            selected = language == AppLanguage.EN,
                            onClick = { onSetLanguage(AppLanguage.EN) },
                            label = { Text("English") },
                            shape = RoundedCornerShape(999.dp),
                            border = null,
                            modifier = Modifier.testTag("lang_chip_en")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isAr) "الذكاء الاصطناعي الاختياري (عبر الخادم)" else "Optional AI Assistant (Server Proxy)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            if (isAr) "إظهار زر AI العائم — لا يقرأ المحادثات تلقائياً" else "Show floating AI button • Never reads chats automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = aiEnabled,
                        onCheckedChange = onToggleAiEnabled,
                        modifier = Modifier.testTag("settings_ai_toggle")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isAr) "إبقاء الدردشات المؤرشفة" else "Keep chats archived",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            if (isAr) "تظل مؤرشفة عند وصول رسائل جديدة" else "Stay archived when new messages arrive",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = keepChatsArchived,
                        onCheckedChange = onToggleKeepChatsArchived,
                        modifier = Modifier.testTag("settings_keep_archived_toggle")
                    )
                }
                Text(
                    if (isAr) "الإشعارات تعمل عبر SSE ومزامنة WorkManager بدون Firebase/FCM. لتحسين الوصول في الخلفية، استثنِ التطبيق من تحسين البطارية."
                    else "Notifications use SSE + WorkManager without Firebase/FCM. Exempt Dark Chat from battery optimization for faster background alerts.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val intent = android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            context.startActivity(intent)
                        }.onFailure {
                            Toast.makeText(
                                context,
                                if (isAr) "افتح إعدادات البطارية يدوياً من النظام" else "Open system battery settings manually",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag("settings_battery_exemption_btn")
                ) {
                    Text(if (isAr) "إعداد استثناء البطارية للإشعارات" else "Open battery optimization settings")
                }
            }
            Spacer(Modifier.height(6.dp))
            WhatsAppSectionGap()
        }
        }

        // Account & Security flat rows
        item(key = "account_privacy_rows") {
            val showPassword = matches("password", "security", "كلمة المرور", "أمان", "حساب")
            val showPrivacy = matches(strings.privacySection, "privacy", "last seen", "خصوصية", "آخر ظهور")
            val showCheckup = matches("checkup", "security", "فحص", "خصوصية", "أمان")
            val showPin = matches("lock", "pin", "قفل", "تطبيق")
            val showBlocked = matches(strings.blockedUsers, "block", "حظر", "محظور")
            val showDevices = matches(strings.linkedDevices, "qr", "device", "أجهزة", "إقران")
            if (showPassword || showPrivacy || showCheckup || showPin || showBlocked || showDevices) {
                SettingsSectionLabel(if (isAr) "الحساب والخصوصية" else "Account & Privacy")
                if (showPassword) WhatsAppSettingsRow(
                    icon = Icons.Outlined.Key,
                    title = if (isAr) "تغيير كلمة المرور" else "Change Password",
                    subtitle = if (isAr) "تحديث بيانات الأمان" else "Security & password controls"
                ) { showPasswordDialog = true }
                if (showPrivacy) WhatsAppSettingsRow(
                    icon = Icons.Outlined.Lock,
                    title = strings.privacySection,
                    subtitle = if (isAr) "آخر ظهور، الصورة، إيصالات القراءة" else "Last seen, photo, read receipts"
                ) { showPrivacyDialog = true }
                if (showCheckup) WhatsAppSettingsRow(
                    icon = Icons.Outlined.Security,
                    title = if (isAr) "فحص الخصوصية والأمان" else "Privacy & Security Checkup",
                    subtitle = if (isAr) "مراجعة إعدادات حماية حسابك" else "Review your account protection"
                ) { showPrivacyCheckup = true }
                if (showPin) WhatsAppSettingsRow(
                    icon = Icons.Outlined.Lock,
                    title = if (isAr) "قفل التطبيق والمحادثات (PIN)" else "App & Chat Lock (PIN)",
                    subtitle = if (appLockPinHash.isNotBlank()) (if (isAr) "مفعّل حالياً" else "Currently enabled") else (if (isAr) "غير مفعّل" else "Not configured"),
                    badge = if (appLockPinHash.isNotBlank()) (if (isAr) "مفعّل" else "ON") else null
                ) { showAppLockDialog = true }
                if (showBlocked) WhatsAppSettingsRow(
                    icon = Icons.Outlined.Block,
                    title = strings.blockedUsers,
                    subtitle = if (isAr) "إدارة المستخدمين المحظورين" else "Manage blocked contacts",
                    badge = blockedUsers.size.takeIf { it > 0 }?.toString()
                ) { showBlockedDialog = true }
                if (showDevices) WhatsAppSettingsRow(
                    icon = Icons.Outlined.Devices,
                    title = strings.linkedDevices,
                    subtitle = if (isAr) "إقران الأجهزة عبر QR" else "Pair devices via QR code",
                    badge = devices.size.takeIf { it > 0 }?.toString()
                ) { showDevicesDialog = true }
                WhatsAppSectionGap()
            }
        }

        // Data, Server & Tools flat rows
        item(key = "tools_rows") {
            val showServer = matches("server", "node", "termux", "خادم", "مطور", serverUrl)
            val showEmail = matches("brevo", "email", "invite", "بريد", "دعوة")
            val showReports = matches(strings.myReports, "report", "بلاغ", "بلاغات")
            val showExport = matches("export", "json", "data", "تصدير", "بيانات")
            val showDelete = matches("delete", "account", "حذف", "حساب")
            if (showServer || showEmail || showReports || showExport || showDelete) {
                SettingsSectionLabel(if (isAr) "الخادم والبيانات" else "Server & Data")
                if (showServer) WhatsAppSettingsRow(
                    icon = Icons.Outlined.Dns,
                    title = if (isAr) "خادم Node.js وحالة المطور" else "Node.js Server & Dev Status",
                    subtitle = serverUrl,
                    badge = if (streamConnected) "Live" else "Off"
                ) { showServerInfo = true }
                if (showEmail) WhatsAppSettingsRow(
                    icon = Icons.Outlined.Email,
                    title = if (isAr) "إرسال دعوة بريدية (Brevo)" else "Send Email Invite (Brevo)",
                    subtitle = if (isAr) "دعوة صديق عبر الخادم" else "Invite a friend via server"
                ) { showInviteEmailDialog = true }
                if (showReports) WhatsAppSettingsRow(
                    icon = Icons.Outlined.Flag,
                    title = strings.myReports,
                    subtitle = if (isAr) "متابعة البلاغات المرسلة" else "Track submitted reports",
                    badge = myReports.size.takeIf { it > 0 }?.toString()
                ) { showReportsDialog = true }
                if (showExport) WhatsAppSettingsRow(
                    icon = Icons.Outlined.Download,
                    title = if (isAr) "تصدير بيانات حسابي (JSON)" else "Export Account Data (JSON)",
                    subtitle = if (isAr) "تنزيل نسخة من سجلاتك" else "Download a copy of your records"
                ) { showExportDialog = true }
                if (showDelete) WhatsAppSettingsRow(
                    icon = Icons.Outlined.DeleteForever,
                    title = if (isAr) "حذف الحساب نهائياً" else "Delete Account Permanently",
                    subtitle = if (isAr) "إجراء دائم يتطلب كلمة المرور" else "Permanent action, password required",
                    tint = MaterialTheme.colorScheme.error
                ) { showDeleteAccountDialog = true }
            }
        }

        if (isAdmin) {
            item(key = "admin_banner") {
                WhatsAppSectionGap()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                        .clickable { onOpenAdminCenter() }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("open_admin_center_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.adminCenter, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${strings.adminUsersTab} • ${strings.adminReportsTab} • ${strings.adminLogsTab}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (openReportsCount > 0) {
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.error) {
                            Text(
                                text = openReportsCount.toString(),
                                color = MaterialTheme.colorScheme.onError,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "sign_out_row") {
            WhatsAppSectionGap()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showSignOutConfirm = true }
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .testTag("sign_out_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(strings.signOut, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium)
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("from", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                Text(strings.appName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }

    if (showEditProfile && profile != null) {
        var name by remember { mutableStateOf(profile.displayName) }
        var username by remember { mutableStateOf(profile.username) }
        var bio by remember { mutableStateOf(profile.bio) }
        var colorHex by remember { mutableStateOf(profile.avatarColorHex.ifBlank { AvatarColors.first() }) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(strings.profileSection, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.displayNameLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(strings.usernameLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text(strings.bioLabel) }, maxLines = 3, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                    Text(strings.avatarColorLabel, style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarColors.forEach { hex ->
                            val selected = hex.equals(colorHex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(hex))
                                    .border(if (selected) 2.5.dp else 0.dp, if (selected) Color.White else Color.Transparent, CircleShape)
                                    .clickable { colorHex = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    onClick = {
                        onUpdateProfile(name, username, bio, colorHex)
                        showEditProfile = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text(strings.cancel) } }
        )
    }

    if (showPrivacyDialog && profile != null) {
        var lastSeen by remember { mutableStateOf(profile.privacyLastSeen) }
        var photo by remember { mutableStateOf(profile.privacyPhoto) }
        var about by remember { mutableStateOf(profile.privacyAbout) }
        var groups by remember { mutableStateOf(profile.privacyGroups) }
        var readReceipts by remember { mutableStateOf(profile.privacyReadReceipts) }
        var silenceCalls by remember { mutableStateOf(profile.silenceUnknownCalls) }
        var discoverable by remember { mutableStateOf(profile.discoverable) }
        val opts = listOf("everyone" to strings.optEveryone, "contacts" to strings.optContacts, "nobody" to strings.optNobody)
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.privacySection) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrivacyOptionRow(strings.privacyLastSeen, lastSeen, opts) { lastSeen = it }
                    PrivacyOptionRow(strings.privacyPhoto, photo, opts) { photo = it }
                    PrivacyOptionRow(strings.privacyAbout, about, opts) { about = it }
                    PrivacyOptionRow(strings.privacyGroups, groups, opts) { groups = it }
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.discoverableLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = discoverable, onCheckedChange = { discoverable = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.readReceipts, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = readReceipts, onCheckedChange = { readReceipts = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.silenceUnknownCalls, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = silenceCalls, onCheckedChange = { silenceCalls = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    onClick = {
                        onUpdatePrivacy(lastSeen, photo, about, readReceipts, groups, silenceCalls, discoverable)
                        showPrivacyDialog = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showPasswordDialog) {
        var currentPass by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var showCurrentPass by remember { mutableStateOf(false) }
        var showNewPass by remember { mutableStateOf(false) }
        var saving by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (isAr) "تغيير كلمة المرور" else "Change Password", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentPass,
                        onValueChange = { currentPass = it },
                        label = { Text(if (isAr) "كلمة المرور الحالية" else "Current Password") },
                        trailingIcon = {
                            IconButton(onClick = { showCurrentPass = !showCurrentPass }) {
                                Icon(
                                    if (showCurrentPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (isAr) "إظهار/إخفاء كلمة المرور" else "Toggle password visibility"
                                )
                            }
                        },
                        visualTransformation = if (showCurrentPass) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPass,
                        onValueChange = { newPass = it },
                        label = { Text(if (isAr) "كلمة المرور الجديدة (6+)" else "New Password (6+)") },
                        trailingIcon = {
                            IconButton(onClick = { showNewPass = !showNewPass }) {
                                Icon(
                                    if (showNewPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (isAr) "إظهار/إخفاء كلمة المرور" else "Toggle password visibility"
                                )
                            }
                        },
                        visualTransformation = if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    enabled = !saving && newPass.length >= 6,
                    onClick = {
                        saving = true
                        onChangePassword(currentPass, newPass) { ok ->
                            saving = false
                            if (ok) showPasswordDialog = false
                        }
                    }
                ) { Text(if (saving) "..." else strings.save) }
            },
            dismissButton = { TextButton(onClick = { showPasswordDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showBlockedDialog) {
        AlertDialog(
            onDismissRequest = { showBlockedDialog = false },
            title = { Text(strings.blockedUsers) },
            text = {
                if (blockedUsers.isEmpty()) Text(strings.noBlockedUsers)
                else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    blockedUsers.forEach { b ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(b.displayName)
                            TextButton(onClick = { onUnblockUser(b.blockedUid) }) { Text(strings.unblock) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBlockedDialog = false }) { Text(strings.close) } }
        )
    }

    if (showDevicesDialog) {
        LinkedDevicesDialog(
            devices = devices,
            isAr = isAr,
            onCreateChallenge = onCreateLinkChallenge,
            onApproveCode = onApproveLinkCode,
            onAddManualDevice = onAddDevice,
            onRevokeDevice = onRevokeDevice,
            onDismiss = { showDevicesDialog = false }
        )
    }

    if (showPrivacyCheckup) {
        PrivacyCheckupDialog(
            profile = profile,
            hasAppLockPin = appLockPinHash.isNotBlank(),
            isAr = isAr,
            onOpenPrivacySettings = { showPrivacyDialog = true },
            onOpenAppLock = { showAppLockDialog = true },
            onDismiss = { showPrivacyCheckup = false }
        )
    }

    if (showAppLockDialog) {
        AppLockDialog(
            currentPinHash = appLockPinHash,
            isAr = isAr,
            onSavePinHash = onSaveAppLockPinHash,
            onDismiss = { showAppLockDialog = false }
        )
    }

    if (showExportDialog) {
        ExportDataDialog(
            isAr = isAr,
            onExportJson = onExportDataJson,
            onDismiss = { showExportDialog = false }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            isAr = isAr,
            onDeleteAccount = onDeleteAccount,
            onDeleted = onSignOut,
            onDismiss = { showDeleteAccountDialog = false }
        )
    }

    if (showReportsDialog) {
        AlertDialog(
            onDismissRequest = { showReportsDialog = false },
            title = { Text(strings.myReports) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (myReports.isEmpty()) Text(strings.noReports)
                    myReports.forEach { r ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text("${r.targetLabel} • ${r.reason}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(r.reviewStatus.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                if (r.decisionNote.isNotBlank()) {
                                    Text(r.decisionNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Button(onClick = {
                        showReportsDialog = false
                        onOpenReportDialog()
                    }) { Text(strings.reportSubmitTitle) }
                }
            },
            confirmButton = { TextButton(onClick = { showReportsDialog = false }) { Text(strings.close) } }
        )
    }

    if (showInviteEmailDialog) {
        var recipientEmail by remember { mutableStateOf("") }
        var inviteCode by remember { mutableStateOf("") }
        var sending by remember { mutableStateOf(false) }
        var statusMsg by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showInviteEmailDialog = false },
            title = { Text(if (isAr) "دعوة صديق عبر البريد" else "Invite Friend via Email") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isAr) "تُرسل الدعوة من خادم Node.js باستخدام إعدادات Brevo المحفوظة في server/.env."
                        else "Sent from your Node.js server using Brevo settings inside server/.env.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = recipientEmail,
                        onValueChange = { recipientEmail = it },
                        label = { Text(strings.emailLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = inviteCode,
                        onValueChange = { inviteCode = it.uppercase() },
                        label = { Text(if (isAr) "كود الدعوة (اختياري)" else "Invite Code (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    statusMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                }
            },
            confirmButton = {
                Button(
                    enabled = !sending && recipientEmail.isNotBlank(),
                    onClick = {
                        sending = true
                        statusMsg = null
                        onSendEmailInvite(recipientEmail, inviteCode) { res ->
                            sending = false
                            res.onSuccess { msg ->
                                statusMsg = msg
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }.onFailure { err ->
                                statusMsg = "${strings.errorPrefix} ${err.localizedMessage}"
                            }
                        }
                    }
                ) { Text(if (sending) "..." else strings.send) }
            },
            dismissButton = { TextButton(onClick = { showInviteEmailDialog = false }) { Text(strings.close) } }
        )
    }

    if (showServerInfo) {
        var urlDraft by remember(serverUrl) { mutableStateOf(serverUrl) }
        var health by remember { mutableStateOf<ServerHealth?>(null) }
        var checking by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            checking = true
            health = onCheckServerHealth(serverUrl)
            checking = false
        }

        AlertDialog(
            onDismissRequest = { showServerInfo = false },
            title = { Text(if (isAr) "خادم Node.js وإعدادات المطور" else "Node.js Server & Dev Config") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = { Text("Server URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            shape = RoundedCornerShape(999.dp),
                            selected = urlDraft.trimEnd('/') == ServerApiClient.DEFAULT_SERVER_URL,
                            onClick = { urlDraft = ServerApiClient.DEFAULT_SERVER_URL },
                            label = { Text("Domain", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            shape = RoundedCornerShape(999.dp),
                            selected = urlDraft.trimEnd('/') == ServerApiClient.LOCAL_TERMUX_URL,
                            onClick = { urlDraft = ServerApiClient.LOCAL_TERMUX_URL },
                            label = { Text("Termux", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            shape = RoundedCornerShape(999.dp),
                            selected = urlDraft.trimEnd('/') == ServerApiClient.EMULATOR_SERVER_URL,
                            onClick = { urlDraft = ServerApiClient.EMULATOR_SERVER_URL },
                            label = { Text("Emulator", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            uiScope.launch {
                                checking = true
                                health = onCheckServerHealth(urlDraft)
                                checking = false
                            }
                        },
                        enabled = !checking,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (checking) "..." else if (isAr) "فحص الاتصال" else "Test Health")
                    }
                    HorizontalDivider()
                    Text("• Live SSE: ${if (streamConnected) "CONNECTED" else "DISCONNECTED"}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall)
                    Text("• UID: ${profile?.userId ?: "-"}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall)
                    health?.let { st ->
                        Text(
                            text = if (st.ok) {
                                "• API: OK v${st.version} (${st.storage}, ${st.latencyMs}ms)\n" +
                                    "• Brevo: ${if (st.brevoConfigured) "Active (${st.brevoSenderName})" else "Off"}\n" +
                                    "• LiveKit Token: ${if (st.livekitConfigured) "Ready" else "Off"}\n" +
                                    "• Media Uploads: ${if (st.mediaUploadsEnabled) "Enabled (15MB)" else "Off"}\n" +
                                    "• Signal E2EE: ${if (st.e2eeImplemented) "Yes" else "Not Implemented"}\n" +
                                    "• FCM Killed-App Push: ${if (st.fcmPushEnabled) "Yes" else "No (SSE only)"}"
                            } else "• API: Offline (${st.errorMessage})",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (st.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val clean = ServerApiClient.normalizeServerUrl(urlDraft)
                    onChangeServerUrl(clean)
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Dark Chat Server", clean))
                    Toast.makeText(context, strings.savedSuccess, Toast.LENGTH_SHORT).show()
                    showServerInfo = false
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showServerInfo = false }) { Text(strings.close) }
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text(strings.signOutConfirmTitle) },
            text = { Text(strings.signOutConfirmBody) },
            confirmButton = {
                Button(onClick = {
                    showSignOutConfirm = false
                    onSignOut()
                }) { Text(strings.signOut) }
            },
            dismissButton = { TextButton(onClick = { showSignOutConfirm = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun PrivacyOptionRow(
    title: String,
    selected: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (k, label) ->
                FilterChip(selected = selected == k, onClick = { onSelect(k) }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp)
    )
}

@Composable
private fun WhatsAppSettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val iconColor = tint ?: MaterialTheme.colorScheme.onSurfaceVariant
    val titleColor = tint ?: MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        if (!badge.isNullOrBlank()) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
    WhatsAppHairlineDivider(startIndent = 64.dp)
}
