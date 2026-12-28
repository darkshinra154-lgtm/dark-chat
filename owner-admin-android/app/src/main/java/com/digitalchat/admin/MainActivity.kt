package com.digitalchat.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DigitalChatAdminTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AdminAppRoot()
                }
            }
        }
    }
}

@Composable
private fun AdminAppRoot(vm: AdminViewModel = viewModel()) {
    val st by vm.state.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    var tab by remember { mutableStateOf("overview") }

    LaunchedEffect(st.toast) {
        if (st.toast.isNotBlank()) {
            snack.showSnackbar(st.toast)
            vm.clearToast()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snack) }, contentWindowInsets = WindowInsets(0, 0, 0, 0)) { _ ->
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            when {
                st.initializing -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                !st.authenticated -> AdminLoginScreen(
                    defaultEmail = st.session.email,
                    serverUrl = st.session.serverUrl,
                    setupRequired = st.ownerSetupRequired,
                    loading = st.loading,
                    error = st.error,
                    onSubmit = { email, pass, setup -> vm.loginOrSetup(email, pass, setup) },
                    onSaveServer = { vm.saveServerUrl(it) }
                )
                else -> Column(Modifier.fillMaxSize()) {
                    // Header
                    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(8.dp))
                                Text("لوحة مالك ديجيتال شات", style = MaterialTheme.typography.titleLarge)
                            }
                            Row {
                                IconButton(onClick = { vm.refreshAll() }) { Icon(Icons.Rounded.Refresh, "تحديث") }
                                IconButton(onClick = { vm.logout() }) { Icon(Icons.Rounded.Logout, "خروج", tint = AdminDanger) }
                            }
                        }
                    }

                    Box(Modifier.weight(1f)) {
                        when (tab) {
                            "users" -> UsersTab(st.users, vm::setUserStatus, vm::revokeUserSessions)
                            "appeals" -> AppealsAndReportsTab(st.appeals, st.reports, vm::reviewAppeal, vm::resolveReport)
                            "system" -> SystemConfigTab(
                                config = st.config,
                                groups = st.groups,
                                channels = st.channels,
                                calls = st.calls,
                                audits = st.audits,
                                onSaveConfig = vm::saveConfig,
                                onBroadcastNotice = vm::sendBroadcastNotice,
                                onDeleteGroup = vm::deleteGroup,
                                onToggleVerify = vm::toggleChannelVerified,
                                onForceEndCall = vm::forceEndCall
                            )
                            else -> OverviewTab(st.stats)
                        }
                    }

                    // Bottom Navigation
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        listOf(
                            Triple("overview", "الرئيسية", Icons.Rounded.Dashboard),
                            Triple("users", "المستخدمون", Icons.Rounded.People),
                            Triple("appeals", "الطلبات", Icons.Rounded.FactCheck),
                            Triple("system", "النظام", Icons.Rounded.Tune)
                        ).forEach { (id, label, icon) ->
                            NavigationBarItem(
                                selected = tab == id,
                                onClick = { tab = id },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminLoginScreen(
    defaultEmail: String,
    serverUrl: String,
    setupRequired: Boolean,
    loading: Boolean,
    error: String,
    onSubmit: (String, String, Boolean) -> Unit,
    onSaveServer: (String) -> Unit
) {
    var email by remember { mutableStateOf(defaultEmail) }
    var password by remember { mutableStateOf("") }
    var isSetup by remember(setupRequired) { mutableStateOf(setupRequired) }
    var showServer by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text("إدارة ديجيتال شات", style = MaterialTheme.typography.headlineSmall)
        Text("دخول آمن عبر Passport.js", color = AdminTextMuted, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(22.dp))

        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("بريد المالك") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().testTag("admin_email_input"))
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text(if (isSetup) "تعيين كلمة مرور المالك (8 أحرف+)" else "كلمة المرور") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().testTag("admin_password_input"))

        if (error.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(error, color = AdminDanger, style = MaterialTheme.typography.bodySmall)
        }

        Spacer(Modifier.height(18.dp))
        Button(onClick = { onSubmit(email, password, isSetup) }, enabled = !loading, modifier = Modifier.fillMaxWidth().height(52.dp).testTag("admin_login_btn"), shape = RoundedCornerShape(16.dp)) {
            if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            else Text(if (isSetup) "تهيئة حساب المالك والدخول" else "دخول المالك")
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = { isSetup = !isSetup }) { Text(if (isSetup) "لديّ حساب مهيّأ" else "تهيئة أول مرة") }
            TextButton(onClick = { showServer = true }) { Text("إعداد الخادم") }
        }
    }

    if (showServer) {
        var url by remember { mutableStateOf(serverUrl) }
        AlertDialog(
            onDismissRequest = { showServer = false },
            title = { Text("رابط الخادم") },
            text = { OutlinedTextField(value = url, onValueChange = { url = it }, singleLine = true) },
            confirmButton = { Button(onClick = { onSaveServer(url); showServer = false }) { Text("حفظ") } },
            dismissButton = { TextButton(onClick = { showServer = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
private fun OverviewTab(stats: AdminStats) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("المستخدمون", "${stats.totalUsers}", Icons.Rounded.People, AdminEmerald, Modifier.weight(1f))
                KpiCard("متصلون الآن", "${stats.onlineNow}", Icons.Rounded.Circle, AdminMint, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("محظورون / مجمّدون", "${stats.bannedUsers + stats.suspendedUsers}", Icons.Rounded.Block, AdminDanger, Modifier.weight(1f))
                KpiCard("طلبات مراجعة", "${stats.pendingAppeals}", Icons.Rounded.Gavel, AdminAmber, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("الرسائل", "${stats.messagesCount}", Icons.Rounded.Forum, AdminEmerald, Modifier.weight(1f))
                KpiCard("مكالمات نشطة / الكل", "${stats.activeCalls} / ${stats.totalCalls}", Icons.Rounded.Call, AdminMint, Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("المجموعات / القنوات", "${stats.groupsCount + stats.channelsCount}", Icons.Rounded.Groups, AdminEmerald, Modifier.weight(1f))
                KpiCard("الحالات / البث", "${stats.statusesCount} / ${stats.broadcastsCount}", Icons.Rounded.Campaign, AdminMint, Modifier.weight(1f))
            }
        }
        item {
            Surface(color = AdminSurfaceHigh, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, AdminBorder), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("حالة التكاملات على الخادم", style = MaterialTheme.typography.titleMedium)
                    StatusBadgeRow("قاعدة بيانات JSON الذرية", true)
                    StatusBadgeRow("مصادقة Passport.js Local + JWT", true)
                    StatusBadgeRow("مكالمات WebRTC P2P المباشرة", stats.webrtcSignaling)
                    StatusBadgeRow("تسجيل Google OAuth2", stats.googleAuth)
                    StatusBadgeRow("الذكاء الاصطناعي @ai (Gemini)", stats.geminiAi)
                    StatusBadgeRow("مكالمات LiveKit SFU (اختياري)", stats.livekit)
                }
            }
        }
    }
}

@Composable
private fun KpiCard(title: String, value: String, icon: ImageVector, tint: Color, modifier: Modifier = Modifier) {
    Surface(color = AdminSurfaceHigh, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, AdminBorder), modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(title, style = MaterialTheme.typography.labelSmall, color = AdminTextMuted)
        }
    }
}

@Composable
private fun StatusBadgeRow(label: String, ok: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(if (ok) "مفعّل" else "اختياري غير مضبوط", color = if (ok) AdminEmerald else AdminAmber, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun UsersTab(
    users: List<AdminUserRow>,
    onSetStatus: (userId: String, status: String, reason: String, hours: Int) -> Unit,
    onRevoke: (userId: String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var targetUser by remember { mutableStateOf<AdminUserRow?>(null) }
    val filtered = users.filter { u ->
        val matchesText = query.isBlank() || u.displayName.contains(query, true) || itEmailMatches(u, query)
        val matchesStatus = when (statusFilter) {
            "online" -> u.isOnline
            "suspended" -> u.status == "suspended" || u.status == "frozen"
            "banned" -> u.status == "banned"
            else -> true
        }
        matchesText && matchesStatus
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(value = query, onValueChange = { query = it }, placeholder = { Text("بحث بالاسم أو البريد…") }, singleLine = true, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("all" to "الكل", "online" to "متصل", "suspended" to "مجمّد", "banned" to "محظور").forEach { (k, label) ->
                FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(label) })
            }
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.id }) { u ->
                val color = when (u.status) {
                    "banned" -> AdminDanger
                    "suspended", "frozen" -> AdminAmber
                    else -> AdminEmerald
                }
                Surface(color = AdminSurfaceHigh, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable { targetUser = u }) {
                    ListItem(
                        headlineContent = { Text("${u.displayName} (${u.role})", fontWeight = FontWeight.Bold) },
                        supportingContent = { Text("${u.email}\n@${u.username}" + if (u.phone.isNotBlank()) " • ${u.phone}" else "", color = AdminTextMuted) },
                        trailingContent = { Text(u.status, color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                    )
                }
            }
        }
    }

    targetUser?.let { u ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { targetUser = null },
            title = { Text("إدارة حساب: ${u.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("سبب الإجراء (يظهر للمستخدم)") })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onClick = { onSetStatus(u.id, "suspended", reason, 24); targetUser = null }, colors = ButtonDefaults.buttonColors(containerColor = AdminAmber), modifier = Modifier.weight(1f)) { Text("تجميد 24س") }
                        Button(onClick = { onSetStatus(u.id, "banned", reason, 0); targetUser = null }, colors = ButtonDefaults.buttonColors(containerColor = AdminDanger), modifier = Modifier.weight(1f)) { Text("حظر") }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onSetStatus(u.id, "active", "", 0); targetUser = null }, modifier = Modifier.weight(1f)) { Text("فك التقييد") }
                        OutlinedButton(onClick = { onRevoke(u.id); targetUser = null }, modifier = Modifier.weight(1f)) { Text("طرد جلساته") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { targetUser = null }) { Text("إغلاق") } }
        )
    }
}

@Composable
private fun AppealsAndReportsTab(
    appeals: List<AdminAppealRow>,
    reports: List<AdminReportRow>,
    onReview: (String, Boolean, String) -> Unit,
    onResolveReport: (String) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("طلبات مراجعة الحظر (${appeals.size})", style = MaterialTheme.typography.titleMedium) }
        if (appeals.isEmpty()) item { Text("لا توجد طلبات مراجعة حاليًا.", color = AdminTextMuted) }
        items(appeals, key = { it.id }) { a ->
            Surface(color = AdminSurfaceHigh, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(a.userName, fontWeight = FontWeight.Bold)
                        Text(a.status, color = if (a.status == "approved") AdminEmerald else if (a.status == "rejected") AdminDanger else AdminAmber, style = MaterialTheme.typography.labelSmall)
                    }
                    Text(a.userEmail, color = AdminTextMuted, style = MaterialTheme.typography.labelSmall)
                    Text(a.message, style = MaterialTheme.typography.bodyMedium)
                    if (a.status == "pending") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onReview(a.id, true, "تمت الموافقة وإعادة التفعيل.") }, modifier = Modifier.weight(1f)) { Text("قبول وفك الحظر") }
                            OutlinedButton(onClick = { onReview(a.id, false, "تم الإبقاء على التقييد بعد المراجعة.") }, modifier = Modifier.weight(1f)) { Text("رفض", color = AdminDanger) }
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Text("البلاغات (${reports.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(reports, key = { it.id }) { r ->
            Surface(color = AdminSurfaceHigh, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("${r.reporterName}: ${r.reason}") },
                    supportingContent = { Text("${r.targetType} • ${r.status}") },
                    trailingContent = {
                        if (r.status == "open") {
                            TextButton(onClick = { onResolveReport(r.id) }) { Text("إغلاق") }
                        }
                    }
                )
            }
        }
    }
}

private fun itEmailMatches(u: AdminUserRow, q: String): Boolean =
    u.email.contains(q, true) || u.username.contains(q, true)

@Composable
private fun SystemConfigTab(
    config: AdminConfigState,
    groups: List<AdminGroupRow>,
    channels: List<AdminChannelRow>,
    calls: List<AdminCallRow>,
    audits: List<AdminAuditRow>,
    onSaveConfig: (AdminConfigState) -> Unit,
    onBroadcastNotice: (String) -> Unit,
    onDeleteGroup: (String) -> Unit,
    onToggleVerify: (String, Boolean) -> Unit,
    onForceEndCall: (String) -> Unit
) {
    var banner by remember(config.announcementBanner) { mutableStateOf(config.announcementBanner) }
    var aiOn by remember(config.aiEnabled) { mutableStateOf(config.aiEnabled) }
    var callsOn by remember(config.callsEnabled) { mutableStateOf(config.callsEnabled) }
    var maint by remember(config.maintenanceMode) { mutableStateOf(config.maintenanceMode) }
    var maxGrp by remember(config.maxGroupMembers) { mutableStateOf(config.maxGroupMembers.toString()) }
    var maxCall by remember(config.maxCallParticipants) { mutableStateOf(config.maxCallParticipants.toString()) }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Surface(color = AdminSurfaceHigh, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الإعدادات الحية والحدود", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = banner, onValueChange = { banner = it }, label = { Text("شريط إعلان عام داخل تطبيق المستخدم") }, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { onBroadcastNotice(banner) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.Campaign, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("بث التنبيه لحظيًا لجميع المتصلين")
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = maxGrp, onValueChange = { maxGrp = it.filter(Char::isDigit) }, label = { Text("حد أعضاء المجموعة") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = maxCall, onValueChange = { maxCall = it.filter(Char::isDigit) }, label = { Text("حد مشاركي المكالمة") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("تفعيل المساعد الذكي @ai")
                        Switch(checked = aiOn, onCheckedChange = { aiOn = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("تفعيل مكالمات WebRTC")
                        Switch(checked = callsOn, onCheckedChange = { callsOn = it })
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("وضع الصيانة")
                        Switch(checked = maint, onCheckedChange = { maint = it })
                    }
                    Button(
                        onClick = {
                            onSaveConfig(
                                config.copy(
                                    announcementBanner = banner.trim(),
                                    maxGroupMembers = maxGrp.toIntOrNull()?.coerceIn(10, 5000) ?: config.maxGroupMembers,
                                    maxCallParticipants = maxCall.toIntOrNull()?.coerceIn(2, 128) ?: config.maxCallParticipants,
                                    aiEnabled = aiOn,
                                    callsEnabled = callsOn,
                                    maintenanceMode = maint
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("حفظ الإعدادات") }
                }
            }
        }
        item { Text("مراقبة مكالمات WebRTC (${calls.size})", style = MaterialTheme.typography.titleMedium) }
        if (calls.isEmpty()) item { Text("لا توجد مكالمات مسجلة.", color = AdminTextMuted) }
        items(calls.take(15), key = { it.id }) { c ->
            Surface(color = AdminSurfaceHigh, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("${c.callerName} • ${if (c.type == "video") "فيديو" else "صوتية"}") },
                    supportingContent = { Text("${c.engine.uppercase()} • ${c.participantsCount} مشارك • ${c.status}") },
                    trailingContent = {
                        if (c.status == "active" || c.status == "ringing") {
                            TextButton(onClick = { onForceEndCall(c.id) }) { Text("إنهاء", color = AdminDanger) }
                        }
                    }
                )
            }
        }
        item { Text("القنوات وتوثيقها (${channels.size})", style = MaterialTheme.typography.titleMedium) }
        items(channels, key = { it.id }) { ch ->
            Surface(color = AdminSurfaceHigh, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text("${ch.name} (@${ch.handle})") },
                    supportingContent = { Text("${ch.followersCount} متابع") },
                    trailingContent = {
                        TextButton(onClick = { onToggleVerify(ch.id, !ch.verified) }) {
                            Text(if (ch.verified) "إلغاء التوثيق" else "توثيق ✓", color = if (ch.verified) AdminAmber else AdminEmerald)
                        }
                    }
                )
            }
        }
        item { Text("المجموعات (${groups.size})", style = MaterialTheme.typography.titleMedium) }
        items(groups, key = { it.id }) { g ->
            Surface(color = AdminSurfaceHigh, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text(g.title) },
                    supportingContent = { Text("${g.membersCount} عضو") },
                    trailingContent = { TextButton(onClick = { onDeleteGroup(g.id) }) { Text("حذف", color = AdminDanger) } }
                )
            }
        }
        item { Text("سجل التدقيق (${audits.size})", style = MaterialTheme.typography.titleMedium) }
        items(audits.take(25), key = { it.id }) { a ->
            Text("• ${a.summary}", style = MaterialTheme.typography.bodySmall, color = AdminTextMuted)
        }
    }
}
