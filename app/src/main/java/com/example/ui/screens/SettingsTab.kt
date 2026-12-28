package com.example.ui.screens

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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BlockedUser
import com.example.data.Conversation
import com.example.data.LinkChallenge
import com.example.data.LinkedDevice
import com.example.data.ModerationReport
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.DefaultDisappearingTimerDialog
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.StorageManagerDialog
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.WhatsAppSectionGap
import com.example.ui.components.formatDisappearingLabel
import com.example.ui.components.parseHexColor
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.ChatFontScale
import com.example.ui.theme.ChatWallpaperStyle
import com.example.ui.theme.DarkChatThemeDefaults
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsTab(
    streamConnected: Boolean,
    profileState: UiState<UserProfile?>,
    blockedUsers: List<BlockedUser>,
    devices: List<LinkedDevice>,
    myReports: List<ModerationReport>,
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
    onToggleKeepChatsArchived: (Boolean) -> Unit = {},
    chatFontScale: ChatFontScale = ChatFontScale.MEDIUM,
    onSetChatFontScale: (ChatFontScale) -> Unit = {},
    chatWallpaperStyle: ChatWallpaperStyle = ChatWallpaperStyle.DEFAULT,
    onSetChatWallpaperStyle: (ChatWallpaperStyle) -> Unit = {},
    enterIsSend: Boolean = false,
    onToggleEnterIsSend: (Boolean) -> Unit = {},
    mediaAutoDownload: String = "wifi",
    onSetMediaAutoDownload: (String) -> Unit = {},
    msgNotifEnabled: Boolean = true,
    groupNotifEnabled: Boolean = true,
    callNotifEnabled: Boolean = true,
    notifVibrate: Boolean = true,
    onSetMsgNotifEnabled: (Boolean) -> Unit = {},
    onSetGroupNotifEnabled: (Boolean) -> Unit = {},
    onSetCallNotifEnabled: (Boolean) -> Unit = {},
    onSetNotifVibrate: (Boolean) -> Unit = {},
    onResetNotifications: () -> Unit = {},
    onOpenBusinessTools: () -> Unit = {},
    onOpenCustomLists: () -> Unit = {},
    onOpenStatusPrivacy: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onOpenContactsDirectory: () -> Unit = {},
    onOpenBroadcastLists: () -> Unit = {},
    onOpenScheduledMessages: () -> Unit = {},
    onOpenStarredHub: () -> Unit = {},
    onOpenContactCard: () -> Unit = {},
    defaultDisappearingHours: Long = 0L,
    onSetDefaultDisappearingHours: (Long) -> Unit = {},
    conversations: List<Conversation> = emptyList(),
    onOpenConversation: (Conversation) -> Unit = {},
    statusPrivacyLabel: String = "",
    customListsCount: Int = 0,
    catalogCount: Int = 0,
    broadcastListsCount: Int = 0,
    scheduledMessagesCount: Int = 0,
    onOpenChatTasks: () -> Unit = {},
    onOpenNotificationCenter: () -> Unit = {},
    onOpenReactionsEditor: () -> Unit = {},
    onOpenAvatarStudio: () -> Unit = {},
    onOpenDataAccessibility: () -> Unit = {},
    onOpenSecurityAuditLog: () -> Unit = {},
    onOpenSavedAccounts: () -> Unit = {},
    activeTasksCount: Int = 0,
    dndActiveNow: Boolean = false,
    avatarEmoji: String = "😎",
    avatarIdentity: com.example.data.AvatarIdentityConfig = com.example.data.AvatarIdentityConfig(),
    focusMood: com.example.data.FocusMoodConfig = com.example.data.FocusMoodConfig(),
    dataSaverEnabled: Boolean = false,
    auditLogCount: Int = 0,
    savedAccountsCount: Int = 0,
    notesCount: Int = 0,
    snippetsCount: Int = 0,
    onOpenPersonalNotes: () -> Unit = {},
    onOpenMessageSnippets: () -> Unit = {},
    onOpenChatInsights: () -> Unit = {},
    onOpenFocusMood: () -> Unit = {}
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    val isRtl = language.isRtl

    var showEditProfile by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showPrivacyCheckup by remember { mutableStateOf(false) }
    var showAppLockDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showDevicesDialog by remember { mutableStateOf(false) }
    var showReportsDialog by remember { mutableStateOf(false) }
    var showInviteEmailDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showChatAppearanceDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showStorageDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showDefaultTimerDialog by remember { mutableStateOf(false) }

    var settingsQuery by remember { mutableStateOf("") }
    val extras = DarkChatThemeDefaults.colors
    val q = settingsQuery.trim().lowercase()
    fun matches(vararg terms: String): Boolean = q.isEmpty() || terms.any { it.lowercase().contains(q) }

    val themeLabel = when (themeMode) {
        ThemeMode.DARK -> strings.themeDark
        ThemeMode.LIGHT -> strings.themeLight
        ThemeMode.SYSTEM -> strings.themeSystem
    }
    val fontLabel = when (chatFontScale) {
        ChatFontScale.SMALL -> if (isRtl) "صغير" else "Small"
        ChatFontScale.MEDIUM -> if (isRtl) "متوسط" else "Medium"
        ChatFontScale.LARGE -> if (isRtl) "كبير" else "Large"
    }
    val autoDlLabel = when (mediaAutoDownload) {
        "always" -> if (isRtl) "دائماً" else "Always"
        "never" -> if (isRtl) "يدوياً" else "Never"
        else -> "Wi-Fi"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        // Authentic WhatsApp flat profile header row
        item(key = "profile_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showEditProfile = true }
                    .padding(horizontal = 18.dp, vertical = 16.dp)
                    .testTag("edit_profile_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clickable { onOpenAvatarStudio() }
                ) {
                    val frameColor = parseHexColor(avatarIdentity.frameHex)
                    val bgColor = parseHexColor(avatarIdentity.bgHex)
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, frameColor, CircleShape)
                            .background(bgColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = avatarIdentity.emoji.ifBlank { avatarEmoji },
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    if (avatarIdentity.badge.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, frameColor),
                            modifier = Modifier.align(Alignment.BottomEnd).size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(avatarIdentity.badge, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    } else if (streamConnected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(extras.onlineDot)
                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape)
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = profile?.displayName ?: strings.appName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = profile?.bio?.ifBlank { "@${profile.username}" } ?: (if (isRtl) "متاح الآن" else "Available"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onOpenFocusMood() }
                                .testTag("settings_focus_mood_pill")
                        ) {
                            Text(
                                text = "${focusMood.activeEmoji()} ${focusMood.activeLabel(isRtl)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (dataSaverEnabled) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = if (isRtl) "توفير البيانات" else "Data Saver",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = onOpenContactCard,
                    modifier = Modifier.testTag("settings_contact_card_shortcut")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCode2,
                        contentDescription = if (isRtl) "بطاقة التواصل" else "My Contact Card",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
            // Instant 1-tap Theme Mode Switcher Pill Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    ThemeMode.DARK to (if (isRtl) "🌙 داكن" else "🌙 Dark"),
                    ThemeMode.LIGHT to (if (isRtl) "☀️ فاتح" else "☀️ Light"),
                    ThemeMode.SYSTEM to (if (isRtl) "⚙️ النظام" else "⚙️ System")
                ).forEach { (mode, lbl) ->
                    val selected = themeMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onSetThemeMode(mode) },
                        label = { Text(lbl, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.weight(1f).testTag("settings_quick_theme_${mode.name.lowercase()}")
                    )
                }
            }
            WhatsAppHairlineDivider()
        }

        // Sleek WhatsApp full-pill search bar
        item(key = "settings_search_bar") {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = extras.searchPill,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(44.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (settingsQuery.isEmpty()) {
                            Text(
                                text = if (isRtl) "بحث في الإعدادات..." else "Search settings...",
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

        // Primary WhatsApp Settings Groups
        item(key = "main_whatsapp_rows") {
            val showAccount = matches("account", "profile", "password", "delete", "حساب", "ملف", "كلمة المرور")
            val showPrivacy = matches(strings.privacySection, "privacy", "security", "pin", "block", "خصوصية", "أمان", "قفل", "حظر")
            val showDevices = matches(strings.linkedDevices, "qr", "device", "أجهزة", "إقران")
            val showChats = matches("chats", "theme", "wallpaper", "font", "دردشات", "مظهر", "خلفية", "خط", "أرشيف")
            val showNotifs = matches("notifications", "sound", "vibrate", "إشعارات", "تنبيهات", "اهتزاز")
            val showStorage = matches("storage", "data", "cache", "download", "تخزين", "بيانات", "مؤقتة")
            val showLang = matches("language", "world", "rtl", "لغة", "لغات", language.nativeName, language.englishName)

            if (showAccount || showPrivacy || showDevices) {
                SettingsSectionLabel(if (isRtl) "الحساب والخصوصية" else "Account & Privacy")
                if (showAccount) {
                    ModernSettingsRow(
                        icon = Icons.Outlined.Key,
                        iconBg = Color(0xFF1D4ED8),
                        title = if (isRtl) "الحساب" else "Account",
                        subtitle = if (isRtl) "تعديل الملف، كلمة المرور، طلب البيانات" else "Profile, password, export data"
                    ) { showEditProfile = true }
                    ModernSettingsRow(
                        icon = Icons.Outlined.Security,
                        iconBg = Color(0xFF0F766E),
                        title = if (isRtl) "كلمة المرور والأمان" else "Password & Security",
                        subtitle = if (isRtl) "تغيير كلمة المرور وفحص الحماية" else "Change password & security checkup"
                    ) { showPasswordDialog = true }
                    ModernSettingsRow(
                        icon = Icons.Outlined.Face,
                        iconBg = Color(0xFF9333EA),
                        title = if (isRtl) "استوديو الأفاتار والهوية" else "Avatar Studio",
                        subtitle = if (isRtl) "تخصيص الرمز التعبيري والإطار والحالة المزاجية" else "Customize avatar emoji, frame & mood",
                        badge = avatarEmoji,
                        testTag = "settings_avatar_studio_row",
                        onClick = onOpenAvatarStudio
                    )
                    ModernSettingsRow(
                        icon = Icons.Outlined.AccountCircle,
                        iconBg = Color(0xFF0284C7),
                        title = if (isRtl) "الحسابات المحفوظة والتبديل" else "Saved Accounts & Switch",
                        subtitle = if (isRtl) "سجل حساباتك السريع للتبديل بينها" else "Manage bookmarked accounts for quick switching",
                        badge = savedAccountsCount.takeIf { it > 0 }?.toString(),
                        testTag = "settings_saved_accounts_row",
                        onClick = onOpenSavedAccounts
                    )
                }
                if (showPrivacy) {
                    ModernSettingsRow(
                        icon = Icons.Outlined.Lock,
                        iconBg = Color(0xFF059669),
                        title = strings.privacySection,
                        subtitle = if (isRtl) "آخر ظهور، الصورة، إيصالات القراءة، الحظر" else "Last seen, photo, read receipts, block list"
                    ) { showPrivacyDialog = true }
                    ModernSettingsRow(
                        icon = Icons.Outlined.Visibility,
                        iconBg = Color(0xFF0D9488),
                        title = if (isRtl) "فحص الخصوصية" else "Privacy Checkup",
                        subtitle = if (isRtl) "مراجعة إعدادات حماية حسابك" else "Review account protection settings"
                    ) { showPrivacyCheckup = true }
                    ModernSettingsRow(
                        icon = Icons.Outlined.Lock,
                        iconBg = Color(0xFF047857),
                        title = if (isRtl) "قفل التطبيق (PIN)" else "App Lock (PIN)",
                        subtitle = if (appLockPinHash.isNotBlank()) (if (isRtl) "مفعّل لحماية محادثاتك" else "Enabled for extra privacy") else (if (isRtl) "غير مفعّل" else "Not configured"),
                        badge = if (appLockPinHash.isNotBlank()) (if (isRtl) "مفعّل" else "ON") else null
                    ) { showAppLockDialog = true }
                    ModernSettingsRow(
                        icon = Icons.Outlined.Timer,
                        iconBg = Color(0xFF0F766E),
                        title = if (isRtl) "مؤقت الرسائل الافتراضي" else "Default message timer",
                        subtitle = if (isRtl) "تطبيق الاختفاء التلقائي على الدردشات الجديدة" else "Auto-set timer on new individual chats",
                        badge = formatDisappearingLabel(defaultDisappearingHours, isRtl),
                        testTag = "settings_default_timer_row",
                        onClick = { showDefaultTimerDialog = true }
                    )
                    ModernSettingsRow(
                        icon = Icons.Outlined.Block,
                        iconBg = Color(0xFFDC2626),
                        title = strings.blockedUsers,
                        subtitle = if (isRtl) "إدارة قائمة المحظورين" else "Manage blocked contacts",
                        badge = blockedUsers.size.takeIf { it > 0 }?.toString()
                    ) { showBlockedDialog = true }
                    ModernSettingsRow(
                        icon = Icons.Outlined.Security,
                        iconBg = Color(0xFF334155),
                        title = if (isRtl) "سجل الأمان والنشاط" else "Security Audit Log",
                        subtitle = if (isRtl) "متابعة آخر تغييرات الخصوصية والحماية محلياً" else "Review recent local privacy & security events",
                        badge = auditLogCount.takeIf { it > 0 }?.toString(),
                        testTag = "settings_security_audit_row",
                        onClick = onOpenSecurityAuditLog
                    )
                }
                if (showDevices) {
                    ModernSettingsRow(
                        icon = Icons.Outlined.Devices,
                        iconBg = Color(0xFF2563EB),
                        title = strings.linkedDevices,
                        subtitle = if (isRtl) "ربط وإدارة أجهزتك عبر رمز QR" else "Pair and manage devices via QR",
                        badge = devices.size.takeIf { it > 0 }?.toString()
                    ) { showDevicesDialog = true }
                }
                WhatsAppSectionGap()
            }

            if (showChats || showNotifs || showStorage || showLang) {
                SettingsSectionLabel(if (isRtl) "التخصيص والتجربة" else "Chats, Alerts & Language")
                if (showChats) {
                    ModernSettingsRow(
                        icon = Icons.Outlined.Palette,
                        iconBg = Color(0xFF10B981),
                        title = if (isRtl) "المظهر" else "Theme",
                        subtitle = themeLabel,
                        onClick = { showThemeDialog = true }
                    )
                    ModernSettingsRow(
                        icon = Icons.Outlined.Wallpaper,
                        iconBg = Color(0xFF14B8A6),
                        title = if (isRtl) "الدردشات والخلفية والخط" else "Chats, Wallpaper & Font",
                        subtitle = if (isRtl) "حجم الخط: $fontLabel • تخصيص الخلفية" else "Font: $fontLabel • Customize wallpaper",
                        onClick = { showChatAppearanceDialog = true }
                    )
                    SettingsToggleRow(
                        icon = Icons.AutoMirrored.Outlined.Chat,
                        iconBg = Color(0xFF0E7490),
                        title = if (isRtl) "إبقاء الدردشات المؤرشفة" else "Keep chats archived",
                        subtitle = if (isRtl) "تظل مؤرشفة عند وصول رسالة جديدة" else "Stay archived when new messages arrive",
                        checked = keepChatsArchived,
                        testTag = "settings_keep_archived_toggle",
                        onCheckedChange = onToggleKeepChatsArchived
                    )
                    SettingsToggleRow(
                        icon = Icons.Outlined.PersonOutline,
                        iconBg = Color(0xFF0284C7),
                        title = if (isRtl) "زر الإدخال للإرسال" else "Enter is send",
                        subtitle = if (isRtl) "إرسال الرسالة مباشرة من لوحة المفاتيح" else "Enter key sends message directly",
                        checked = enterIsSend,
                        testTag = "settings_enter_send_toggle",
                        onCheckedChange = onToggleEnterIsSend
                    )
                    ModernSettingsRow(
                        icon = Icons.Outlined.EmojiEmotions,
                        iconBg = Color(0xFFD97706),
                        title = if (isRtl) "شريط التفاعلات السريعة" else "Quick Reactions Palette",
                        subtitle = if (isRtl) "اختر الرموز المفضلة للضغط المطوّل على الرسائل" else "Customize emojis for message long-press bar",
                        testTag = "settings_reactions_editor_row",
                        onClick = onOpenReactionsEditor
                    )
                }
                if (showNotifs) {
                    ModernSettingsRow(
                        icon = Icons.Outlined.Notifications,
                        iconBg = Color(0xFFEA580C),
                        title = if (isRtl) "الإشعارات" else "Notifications",
                        subtitle = if (isRtl) "الرسائل، المجموعات، المكالمات، الاهتزاز" else "Messages, groups, calls, vibration",
                        onClick = { showNotificationsDialog = true }
                    )
                    ModernSettingsRow(
                        icon = Icons.Outlined.NotificationsActive,
                        iconBg = Color(0xFF7C3AED),
                        title = if (isRtl) "مركز الإشعارات والهدوء (DND)" else "Notification Center & DND",
                        subtitle = if (dndActiveNow) (if (isRtl) "ساعات الهدوء مفعّلة الآن" else "Quiet hours active now")
                        else (if (isRtl) "ساعات عدم الإزعاج وإخفاء محتوى شاشة القفل" else "Quiet hours schedule & lockscreen privacy"),
                        badge = if (dndActiveNow) (if (isRtl) "هادئ" else "DND") else null,
                        testTag = "settings_notification_center_row",
                        onClick = onOpenNotificationCenter
                    )
                }
                if (showStorage) {
                    ModernSettingsRow(
                        icon = Icons.Outlined.DataUsage,
                        iconBg = Color(0xFF16A34A),
                        title = if (isRtl) "التخزين والبيانات" else "Storage and data",
                        subtitle = if (isRtl) "تنظيف المؤقتة • تنزيل الوسائط: $autoDlLabel" else "Clear cache • Auto-download: $autoDlLabel",
                        onClick = { showStorageDialog = true }
                    )
                    ModernSettingsRow(
                        icon = Icons.Outlined.AccessibilityNew,
                        iconBg = Color(0xFF0891B2),
                        title = if (isRtl) "توفير البيانات وإمكانية الوصول" else "Data Saver & Accessibility",
                        subtitle = if (isRtl) "ضغط الوسائط، جودة HD، التباين وتقليل الحركة" else "Data saver, HD uploads, high contrast & motion",
                        testTag = "settings_data_accessibility_row",
                        onClick = onOpenDataAccessibility
                    )
                }
                if (showLang) {
                    ModernSettingsRow(
                        icon = Icons.Outlined.Language,
                        iconBg = Color(0xFF4F46E5),
                        title = strings.languageLabel,
                        subtitle = "${language.flag} ${language.nativeName} (${AppLanguage.entries.size}+)",
                        testTag = "settings_language_row",
                        onClick = { showLanguagePicker = true }
                    )
                }
                WhatsAppSectionGap()
            }
        }

        // WhatsApp Business, Organization & Backup section
        if (matches("business", "catalog", "lists", "backup", "restore", "contacts", "status", "أعمال", "كتالوج", "قوائم", "نسخ", "استعادة", "جهات", "حالة")) {
            item(key = "business_org_rows") {
                SettingsSectionLabel(if (isRtl) "الأعمال والتنظيم والنسخ الاحتياطي" else "Business, Lists & Backup")
                ModernSettingsRow(
                    icon = Icons.Outlined.AutoAwesome,
                    iconBg = Color(0xFF00A884),
                    title = if (isRtl) "أدوات الأعمال والكتالوج" else "Business Tools & Catalog",
                    subtitle = if (isRtl) "ملف العمل، المنتجات، الردود الآلية والتصنيفات" else "Profile, catalog, auto-replies & labels",
                    badge = catalogCount.takeIf { it > 0 }?.toString(),
                    testTag = "settings_business_tools_row",
                    onClick = onOpenBusinessTools
                )
                ModernSettingsRow(
                    icon = Icons.AutoMirrored.Outlined.Chat,
                    iconBg = Color(0xFF0284C7),
                    title = if (isRtl) "القوائم المخصصة" else "Custom Chat Lists",
                    subtitle = if (isRtl) "نظّم محادثاتك في فلاتر مثل العمل والعائلة" else "Organize chats into Work, Family & VIP tabs",
                    badge = customListsCount.takeIf { it > 0 }?.toString(),
                    testTag = "settings_custom_lists_row",
                    onClick = onOpenCustomLists
                )
                ModernSettingsRow(
                    icon = Icons.Outlined.PersonOutline,
                    iconBg = Color(0xFF0D9488),
                    title = if (isRtl) "جهات الاتصال" else "Contacts Directory",
                    subtitle = if (isRtl) "تصفح جهات الاتصال والمفضلة والاتصال السريع" else "Browse contacts, favorites & quick call",
                    testTag = "settings_contacts_row",
                    onClick = onOpenContactsDirectory
                )
                ModernSettingsRow(
                    icon = Icons.Outlined.Visibility,
                    iconBg = Color(0xFF16A34A),
                    title = if (isRtl) "خصوصية الحالة" else "Status Privacy",
                    subtitle = statusPrivacyLabel.ifBlank { if (isRtl) "جهات اتصالي" else "My contacts" },
                    testTag = "settings_status_privacy_row",
                    onClick = onOpenStatusPrivacy
                )
                ModernSettingsRow(
                    icon = Icons.Outlined.Download,
                    iconBg = Color(0xFF2563EB),
                    title = if (isRtl) "النسخ الاحتياطي والاستعادة" else "Backup & Restore",
                    subtitle = if (isRtl) "نسخة محلية آمنة لإعداداتك وقوائمك وكتالوجك" else "Export or restore local workspace snapshot",
                    testTag = "settings_backup_restore_row",
                    onClick = onOpenBackupRestore
                )
                ModernSettingsRow(
                    icon = Icons.Outlined.Share,
                    iconBg = Color(0xFF0F766E),
                    title = if (isRtl) "قوائم البث الجماعي" else "Broadcast Lists",
                    subtitle = if (isRtl) "أرسل رسالة واحدة لعدة مستلمين معاً" else "Send one message to multiple recipients",
                    badge = broadcastListsCount.takeIf { it > 0 }?.toString(),
                    testTag = "settings_broadcast_lists_row",
                    onClick = onOpenBroadcastLists
                )
                ModernSettingsRow(
                    icon = Icons.Outlined.Notifications,
                    iconBg = Color(0xFF4F46E5),
                    title = if (isRtl) "الرسائل المجدولة والتذكيرات" else "Scheduled Messages",
                    subtitle = if (isRtl) "جدولة رسائل لإرسالها في وقت لاحق" else "Queue messages to send later",
                    badge = scheduledMessagesCount.takeIf { it > 0 }?.toString(),
                    testTag = "settings_scheduled_messages_row",
                    onClick = onOpenScheduledMessages
                )
                ModernSettingsRow(
                    icon = Icons.Outlined.StarOutline,
                    iconBg = Color(0xFFD97706),
                    title = if (isRtl) "المثبتة والمميزة بنجمة" else "Pinned & Starred Hub",
                    subtitle = if (isRtl) "الوصول السريع للمحادثات والرسائل المميزة" else "Quick access to pinned chats & starred items",
                    testTag = "settings_starred_hub_row",
                    onClick = onOpenStarredHub
                )
                ModernSettingsRow(
                    icon = Icons.Outlined.CheckCircle,
                    iconBg = Color(0xFF059669),
                    title = if (isRtl) "مهام المحادثات" else "Chat Tasks",
                    subtitle = if (isRtl) "إدارة المهام المحوّلة من الرسائل ومتابعتها" else "Track action items converted from chat messages",
                    badge = activeTasksCount.takeIf { it > 0 }?.toString(),
                    testTag = "settings_chat_tasks_row",
                    onClick = onOpenChatTasks
                )
                ModernSettingsRow(
                    icon = Icons.Outlined.EditNote,
                    iconBg = Color(0xFF0D9488),
                    title = if (isRtl) "ملاحظاتي الشخصية (راسل نفسك)" else "Personal Notes (Message Yourself)",
                    subtitle = if (isRtl) "مساحة خاصة بالأفكار والروابط والتذكيرات" else "Private scratchpad for ideas, todos & links",
                    badge = notesCount.takeIf { it > 0 }?.toString(),
                    testTag = "settings_personal_notes_row",
                    onClick = onOpenPersonalNotes
                )
                ModernSettingsRow(
                    icon = Icons.Outlined.Bolt,
                    iconBg = Color(0xFFEA580C),
                    title = if (isRtl) "القوالب والردود السريعة" else "Message Snippets & Templates",
                    subtitle = if (isRtl) "إدراج ردودك الجاهزة بلمسة واحدة داخل المحرر" else "One-tap reusable message templates",
                    badge = snippetsCount.takeIf { it > 0 }?.toString(),
                    testTag = "settings_message_snippets_row",
                    onClick = onOpenMessageSnippets
                )
                ModernSettingsRow(
                    icon = Icons.Outlined.Analytics,
                    iconBg = Color(0xFF2563EB),
                    title = if (isRtl) "إحصائيات المحادثات والنشاط" else "Chat Activity Insights",
                    subtitle = if (isRtl) "تحليلات لحظية من بياناتك الحقيقية فقط" else "Real-time workspace stats from actual chats",
                    testTag = "settings_chat_insights_row",
                    onClick = onOpenChatInsights
                )
                ModernSettingsRow(
                    icon = Icons.Outlined.Mood,
                    iconBg = Color(0xFF7C3AED),
                    title = if (isRtl) "حالتي ومزاجي السريع" else "Focus & Mood Status",
                    subtitle = "${focusMood.activeEmoji()} ${focusMood.activeLabel(isRtl)}",
                    testTag = "settings_focus_mood_row",
                    onClick = onOpenFocusMood
                )
                WhatsAppSectionGap()
            }
        }

        // Smart Assistant toggle (optional)
        if (matches("ai", "assistant", "smart", "ذكي", "مساعد")) {
            item(key = "ai_row") {
                SettingsSectionLabel(if (isRtl) "المساعد الذكي" else "Smart Assistant")
                SettingsToggleRow(
                    icon = Icons.Outlined.AutoAwesome,
                    iconBg = Color(0xFF7C3AED),
                    title = if (isRtl) "إظهار زر المساعد الذكي" else "Show AI Assistant button",
                    subtitle = if (isRtl) "اختياري • لا يقرأ محادثاتك تلقائياً" else "Optional • Never reads chats automatically",
                    checked = aiEnabled,
                    testTag = "settings_ai_toggle",
                    onCheckedChange = onToggleAiEnabled
                )
                WhatsAppSectionGap()
            }
        }

        // Help, Invites & Data (clean user-facing options — ZERO admin/owner/server items)
        item(key = "help_data_rows") {
            val showInvite = matches("invite", "share", "friend", "email", "دعوة", "مشاركة", "صديق")
            val showHelp = matches("help", "about", "faq", "مساعدة", "حول")
            val showReports = matches(strings.myReports, "report", "بلاغ")
            val showExport = matches("export", "data", "تصدير", "بيانات")
            val showDelete = matches("delete", "account", "حذف", "حساب")
            if (showInvite || showHelp || showReports || showExport || showDelete) {
                SettingsSectionLabel(if (isRtl) "المساعدة والبيانات" else "Help & Account Data")
                if (showInvite) {
                    ModernSettingsRow(
                        icon = Icons.Outlined.Share,
                        iconBg = Color(0xFF00A884),
                        title = if (isRtl) "دعوة صديق" else "Invite a friend",
                        subtitle = if (isRtl) "مشاركة ${strings.appName} عبر تطبيقاتك" else "Share ${strings.appName} with friends",
                        onClick = { shareAppInvite(context, strings.appName, isRtl) }
                    )
                    ModernSettingsRow(
                        icon = Icons.Outlined.Email,
                        iconBg = Color(0xFF0891B2),
                        title = if (isRtl) "دعوة عبر البريد الإلكتروني" else "Invite via Email",
                        subtitle = if (isRtl) "إرسال رابط انضمام لصديقك" else "Send an invite link by email",
                        onClick = { showInviteEmailDialog = true }
                    )
                }
                if (showReports) {
                    ModernSettingsRow(
                        icon = Icons.Outlined.Flag,
                        iconBg = Color(0xFFD97706),
                        title = strings.myReports,
                        subtitle = if (isRtl) "متابعة البلاغات المرسلة" else "Track submitted reports",
                        badge = myReports.size.takeIf { it > 0 }?.toString(),
                        onClick = { showReportsDialog = true }
                    )
                }
                if (showExport) {
                    ModernSettingsRow(
                        icon = Icons.Outlined.Download,
                        iconBg = Color(0xFF475569),
                        title = if (isRtl) "طلب بيانات حسابي" else "Request account info",
                        subtitle = if (isRtl) "نسخة من معلومات حسابك وإعداداتك" else "Download a copy of your account data",
                        onClick = { showExportDialog = true }
                    )
                }
                if (showHelp) {
                    ModernSettingsRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        iconBg = Color(0xFF64748B),
                        title = if (isRtl) "المساعدة وحول التطبيق" else "Help & App Info",
                        subtitle = "${strings.appName} v2.0",
                        onClick = { showHelpDialog = true }
                    )
                }
                if (showDelete) {
                    ModernSettingsRow(
                        icon = Icons.Outlined.DeleteForever,
                        iconBg = Color(0xFFB91C1C),
                        title = if (isRtl) "حذف الحساب نهائياً" else "Delete my account",
                        subtitle = if (isRtl) "حذف دائم يتطلب تأكيد كلمة المرور" else "Permanent removal, password required",
                        tint = MaterialTheme.colorScheme.error,
                        onClick = { showDeleteAccountDialog = true }
                    )
                }
            }
        }

        // Sign Out & Brand Footer
        item(key = "sign_out_row") {
            WhatsAppSectionGap()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showSignOutConfirm = true }
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .testTag("sign_out_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(strings.signOut, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("from", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                Text(strings.appName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
    }

    // ---- Dialogs ----
    if (showLanguagePicker) {
        WorldLanguagePickerDialog(
            selected = language,
            isRtl = isRtl,
            onSelect = {
                onSetLanguage(it)
                showLanguagePicker = false
            },
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showThemeDialog) {
        ThemeSelectorDialog(
            selected = themeMode,
            isRtl = isRtl,
            onSelect = onSetThemeMode,
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showChatAppearanceDialog) {
        ChatAppearanceDialog(
            fontScale = chatFontScale,
            wallpaperStyle = chatWallpaperStyle,
            isRtl = isRtl,
            onSetFontScale = onSetChatFontScale,
            onSetWallpaper = onSetChatWallpaperStyle,
            onDismiss = { showChatAppearanceDialog = false }
        )
    }

    if (showNotificationsDialog) {
        NotificationSettingsDialog(
            msgEnabled = msgNotifEnabled,
            groupEnabled = groupNotifEnabled,
            callEnabled = callNotifEnabled,
            vibrateEnabled = notifVibrate,
            isRtl = isRtl,
            onSetMsg = onSetMsgNotifEnabled,
            onSetGroup = onSetGroupNotifEnabled,
            onSetCall = onSetCallNotifEnabled,
            onSetVibrate = onSetNotifVibrate,
            onReset = {
                onResetNotifications()
                Toast.makeText(context, if (isRtl) "تمت إعادة ضبط الإشعارات" else "Notifications reset", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showStorageDialog) {
        StorageManagerDialog(
            mediaAutoDownload = mediaAutoDownload,
            conversations = conversations,
            isAr = isRtl,
            onSetMediaAutoDownload = onSetMediaAutoDownload,
            onOpenConversation = onOpenConversation,
            onDismiss = { showStorageDialog = false }
        )
    }

    if (showDefaultTimerDialog) {
        DefaultDisappearingTimerDialog(
            selectedHours = defaultDisappearingHours,
            isAr = isRtl,
            onSelect = onSetDefaultDisappearingHours,
            onDismiss = { showDefaultTimerDialog = false }
        )
    }

    if (showHelpDialog) {
        HelpAboutDialog(
            appName = strings.appName,
            isRtl = isRtl,
            onOpenReport = onOpenReportDialog,
            onDismiss = { showHelpDialog = false }
        )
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
                    val quickBios = if (isRtl) {
                        listOf("متاح", "مشغول", "في العمل", "في الاجتماع", "في الدراسة", "متاح للمكالمات")
                    } else {
                        listOf("Available", "Busy", "At work", "In a meeting", "Studying", "Calls only")
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        quickBios.forEach { preset ->
                            FilterChip(
                                selected = bio == preset,
                                onClick = { bio = preset },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    Text(strings.avatarColorLabel, style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AvatarColors.forEach { hex ->
                            val selected = hex.equals(colorHex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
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
            shape = RoundedCornerShape(24.dp),
            title = { Text(strings.privacySection, fontWeight = FontWeight.Bold) },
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
            title = { Text(if (isRtl) "تغيير كلمة المرور" else "Change Password", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentPass,
                        onValueChange = { currentPass = it },
                        label = { Text(if (isRtl) "كلمة المرور الحالية" else "Current Password") },
                        trailingIcon = {
                            IconButton(onClick = { showCurrentPass = !showCurrentPass }) {
                                Icon(if (showCurrentPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null)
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
                        label = { Text(if (isRtl) "كلمة المرور الجديدة (6+)" else "New Password (6+)") },
                        trailingIcon = {
                            IconButton(onClick = { showNewPass = !showNewPass }) {
                                Icon(if (showNewPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, null)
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
            shape = RoundedCornerShape(24.dp),
            title = { Text(strings.blockedUsers, fontWeight = FontWeight.Bold) },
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
            isAr = isRtl,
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
            isAr = isRtl,
            onOpenPrivacySettings = { showPrivacyDialog = true },
            onOpenAppLock = { showAppLockDialog = true },
            onDismiss = { showPrivacyCheckup = false }
        )
    }

    if (showAppLockDialog) {
        AppLockDialog(
            currentPinHash = appLockPinHash,
            isAr = isRtl,
            onSavePinHash = onSaveAppLockPinHash,
            onDismiss = { showAppLockDialog = false }
        )
    }

    if (showExportDialog) {
        ExportDataDialog(
            isAr = isRtl,
            onExportJson = onExportDataJson,
            onDismiss = { showExportDialog = false }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            isAr = isRtl,
            onDeleteAccount = onDeleteAccount,
            onDeleted = onSignOut,
            onDismiss = { showDeleteAccountDialog = false }
        )
    }

    if (showReportsDialog) {
        AlertDialog(
            onDismissRequest = { showReportsDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(strings.myReports, fontWeight = FontWeight.Bold) },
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
                    Button(
                        shape = RoundedCornerShape(999.dp),
                        onClick = {
                            showReportsDialog = false
                            onOpenReportDialog()
                        }
                    ) { Text(strings.reportSubmitTitle) }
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
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (isRtl) "دعوة صديق عبر البريد" else "Invite Friend via Email", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isRtl) "أدخل البريد الإلكتروني لصديقك وسنرسل له رابط الانضمام إلى ${strings.appName}."
                        else "Enter your friend's email address to send an invite link to ${strings.appName}.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = recipientEmail, onValueChange = { recipientEmail = it }, label = { Text(strings.emailLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = inviteCode, onValueChange = { inviteCode = it.uppercase() }, label = { Text(if (isRtl) "كود الدعوة (اختياري)" else "Invite Code (optional)") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                    statusMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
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

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(strings.signOutConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.signOutConfirmBody) },
            confirmButton = {
                Button(shape = RoundedCornerShape(999.dp), onClick = {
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
                FilterChip(selected = selected == k, onClick = { onSelect(k) }, label = { Text(label, style = MaterialTheme.typography.labelSmall) }, shape = RoundedCornerShape(999.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp)
    )
}

@Composable
private fun ModernSettingsRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    tint: Color? = null,
    testTag: String? = null,
    onClick: () -> Unit
) {
    val titleColor = tint ?: MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = iconBg.copy(alpha = 0.12f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = iconBg, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = titleColor)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!badge.isNullOrBlank()) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
    }
    WhatsAppHairlineDivider(startIndent = 72.dp)
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = iconBg.copy(alpha = 0.12f),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = iconBg, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
    WhatsAppHairlineDivider(startIndent = 72.dp)
}
