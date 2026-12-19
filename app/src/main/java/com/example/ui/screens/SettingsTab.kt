package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BlockedUser
import com.example.data.LinkedDevice
import com.example.data.ModerationReport
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.InitialsAvatar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsTab(
    profileState: UiState<UserProfile?>,
    blockedUsers: List<BlockedUser>,
    devices: List<LinkedDevice>,
    myReports: List<ModerationReport>,
    isAdmin: Boolean,
    themeMode: ThemeMode,
    language: AppLanguage,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onUpdateProfile: (name: String, username: String, bio: String, colorHex: String) -> Unit,
    onUpdatePrivacy: (lastSeen: String, photo: String, about: String, readReceipts: Boolean, groups: String, silenceUnknown: Boolean) -> Unit,
    onUnblockUser: (String) -> Unit,
    onAddDevice: (String) -> Unit,
    onRevokeDevice: (String) -> Unit,
    onOpenAdminCenter: () -> Unit,
    onOpenReportDialog: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalStrings.current
    val profile = (profileState as? UiState.Success)?.data
    var showEditProfile by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showDevicesDialog by remember { mutableStateOf(false) }
    var showReportsDialog by remember { mutableStateOf(false) }
    var showSupabaseInfo by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile Header Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    InitialsAvatar(
                        name = profile?.displayName ?: "Dark Chat",
                        colorHex = profile?.avatarColorHex ?: "#00A884",
                        size = 58.dp,
                        onlineDot = true
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName ?: "Dark Chat User",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "@${profile?.username ?: "user"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (!profile?.bio.isNullOrBlank()) {
                            Text(
                                text = profile!!.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = { showEditProfile = true },
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = strings.edit)
                    }
                }
            }
        }

        // Theme & Language Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.appearanceSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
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
                                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = language == AppLanguage.AR,
                            onClick = { onSetLanguage(AppLanguage.AR) },
                            label = { Text("العربية (RTL)") },
                            modifier = Modifier.testTag("lang_chip_ar")
                        )
                        FilterChip(
                            selected = language == AppLanguage.EN,
                            onClick = { onSetLanguage(AppLanguage.EN) },
                            label = { Text("English (LTR)") },
                            modifier = Modifier.testTag("lang_chip_en")
                        )
                    }
                }
            }
        }

        // Security, Privacy, Devices, Reports
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    SettingsRow(Icons.Outlined.Lock, strings.privacySection) { showPrivacyDialog = true }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(Icons.Outlined.Block, "${strings.blockedUsers} (${blockedUsers.size})") { showBlockedDialog = true }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(Icons.Outlined.Devices, "${strings.linkedDevices} (${devices.size})") { showDevicesDialog = true }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(Icons.Outlined.Flag, "${strings.myReports} (${myReports.size})") { showReportsDialog = true }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRow(Icons.Outlined.CloudDone, strings.supabaseStatus) { showSupabaseInfo = true }
                }
            }
        }

        // Role-Gated Admin Center
        if (isAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAdminCenter() }
                        .testTag("open_admin_center_button")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.adminCenter, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${strings.adminUsersTab} • ${strings.adminReportsTab} • ${strings.adminLogsTab}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showEditProfile && profile != null) {
        var name by remember { mutableStateOf(profile.displayName) }
        var username by remember { mutableStateOf(profile.username) }
        var bio by remember { mutableStateOf(profile.bio) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text(strings.profileSection) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.displayNameLabel) }, singleLine = true)
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text(strings.usernameLabel) }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text(strings.bioLabel) }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(name, username, bio, profile.avatarColorHex)
                    showEditProfile = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text(strings.cancel) } }
        )
    }

    if (showPrivacyDialog && profile != null) {
        var lastSeen by remember { mutableStateOf(profile.privacyLastSeen) }
        var readReceipts by remember { mutableStateOf(profile.privacyReadReceipts) }
        var silenceCalls by remember { mutableStateOf(profile.silenceUnknownCalls) }
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.privacySection) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.privacyLastSeen, style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("everyone" to strings.optEveryone, "contacts" to strings.optContacts, "nobody" to strings.optNobody).forEach { (k, label) ->
                            FilterChip(selected = lastSeen == k, onClick = { lastSeen = k }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.readReceipts, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = readReceipts, onCheckedChange = { readReceipts = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.silenceUnknownCalls, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = silenceCalls, onCheckedChange = { silenceCalls = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdatePrivacy(lastSeen, profile.privacyPhoto, profile.privacyAbout, readReceipts, profile.privacyGroups, silenceCalls)
                    showPrivacyDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text(strings.cancel) } }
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
        var newDeviceName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDevicesDialog = false },
            title = { Text(strings.linkedDevices) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    devices.forEach { d ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(d.deviceName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(d.platform, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onRevokeDevice(d.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = strings.removeDevice, tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    HorizontalDivider()
                    OutlinedTextField(
                        value = newDeviceName,
                        onValueChange = { newDeviceName = it },
                        label = { Text(strings.deviceNameLabel) },
                        singleLine = true
                    )
                    Button(onClick = {
                        if (newDeviceName.isNotBlank()) {
                            onAddDevice(newDeviceName)
                            newDeviceName = ""
                        }
                    }) { Text(strings.addDeviceBtn) }
                }
            },
            confirmButton = { TextButton(onClick = { showDevicesDialog = false }) { Text(strings.close) } }
        )
    }

    if (showReportsDialog) {
        AlertDialog(
            onDismissRequest = { showReportsDialog = false },
            title = { Text(strings.myReports) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (myReports.isEmpty()) Text(strings.noReports)
                    myReports.forEach { r ->
                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                Text("${r.targetLabel} • ${r.reason}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(r.reviewStatus, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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

    if (showSupabaseInfo) {
        AlertDialog(
            onDismissRequest = { showSupabaseInfo = false },
            title = { Text(strings.supabaseStatus) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("• Supabase PostgreSQL (PostgREST): Active", style = MaterialTheme.typography.bodySmall)
                    Text("• Supabase Auth (Email/Password + JWT Refresh): Active", style = MaterialTheme.typography.bodySmall)
                    Text("• Supabase Realtime (Phoenix WebSockets): Active", style = MaterialTheme.typography.bodySmall)
                    Text("• Zero-Trust RLS Policies: Defined in supabase/schema.sql", style = MaterialTheme.typography.bodySmall)
                    Text("• Storage / Edge Functions / Push FCM: Documented in SUPABASE_SETUP.md", style = MaterialTheme.typography.bodySmall)
                    Text("• CodeAssist Java 17 + XML Blueprint: Included in /codeassist-android", style = MaterialTheme.typography.bodySmall)
                    Text("• WebRTC Live Calls: TURN/SFU Server Required", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { showSupabaseInfo = false }) { Text(strings.close) } }
        )
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
