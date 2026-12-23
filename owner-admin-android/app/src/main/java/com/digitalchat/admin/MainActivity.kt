package com.digitalchat.admin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.digitalchat.admin.ui.AdminViewModel
import com.digitalchat.admin.ui.components.BroadcastDialog
import com.digitalchat.admin.ui.components.GlobalAdminSearchDialog
import com.digitalchat.admin.ui.screens.ChannelPostsViewerScreen
import com.digitalchat.admin.ui.screens.ChatsMonitorScreen
import com.digitalchat.admin.ui.screens.CommunitiesAdminScreen
import com.digitalchat.admin.ui.screens.LiveChatViewerScreen
import com.digitalchat.admin.ui.screens.OverviewScreen
import com.digitalchat.admin.ui.screens.OwnerLoginScreen
import com.digitalchat.admin.ui.screens.ReportsAndLogsScreen
import com.digitalchat.admin.ui.screens.UsersScreen
import com.digitalchat.admin.ui.theme.DigitalChatAdminTheme

private data class AdminTab(
    val title: String,
    val icon: ImageVector,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        AdminCrashGuard.install(this)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val lastCrash = AdminCrashGuard.consumeLastCrash(this)
        setContent {
            AdminRootApp(lastCrashTrace = lastCrash)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminRootApp(
    lastCrashTrace: String? = null,
    vm: AdminViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showBroadcast by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var crashNotice by remember { mutableStateOf(lastCrashTrace) }

    LaunchedEffect(Unit) {
        vm.toast.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val tabs = remember {
        listOf(
            AdminTab("الرئيسية", Icons.Rounded.Dashboard),
            AdminTab("الدردشات", Icons.Rounded.Forum),
            AdminTab("المستخدمون", Icons.Rounded.People),
            AdminTab("المجتمعات", Icons.Rounded.Group),
            AdminTab("البلاغات", Icons.Rounded.ReportProblem),
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        DigitalChatAdminTheme(darkTheme = state.darkMode) {
            if (!crashNotice.isNullOrBlank()) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { crashNotice = null },
                    title = { Text("تم استعادة التطبيق بأمان") },
                    text = {
                        Text(
                            text = "واجه التطبيق مشكلة سابقة وتم إغلاقه، أعدنا تشغيله بأمان الآن.\n\n${crashNotice.orEmpty().take(320)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = { crashNotice = null }) {
                            Text("حسناً")
                        }
                    },
                )
            }
            val activeChannel = state.activeChannelPostsChannel
            when {
                state.initializing -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.session == null -> {
                    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                        Box(Modifier.padding(padding)) {
                            OwnerLoginScreen(
                                defaultServerUrl = state.serverUrl,
                                loading = state.authLoading,
                                errorText = state.authError,
                                onLogin = vm::login,
                                onRegisterOwner = vm::registerOwner,
                                onSendOtp = vm::sendOwnerOtp,
                                onVerifyOtp = vm::verifyOwnerOtp,
                                onClearError = vm::clearAuthError,
                            )
                        }
                    }
                }
                state.liveChat != null || state.liveChatLoading -> {
                    LiveChatViewerScreen(
                        snapshot = state.liveChat,
                        loading = state.liveChatLoading,
                        ownerUid = state.session?.userId.orEmpty(),
                        onBack = vm::stopLiveChat,
                        onSendMessage = vm::sendMessageInActiveChat,
                        onDeleteMessage = vm::deleteMessageInActiveChat,
                        onToggleGroupLock = { gid, lock ->
                            vm.updateGroupSettings(gid, title = null, description = null, adminOnlyMessages = lock)
                        },
                        onRemoveMember = vm::removeMemberFromGroup,
                        onBanUser = { uid, reason -> vm.updateUserStatus(uid, "banned", reason) },
                    )
                }
                activeChannel != null -> {
                    ChannelPostsViewerScreen(
                        channel = activeChannel,
                        posts = state.channelPosts,
                        loading = state.channelPostsLoading,
                        onBack = vm::closeChannelPosts,
                        onCreatePost = vm::createChannelPost,
                        onDeletePost = vm::deleteChannelPost,
                    )
                }
                else -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp
                        Scaffold(
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            topBar = {
                                TopAppBar(
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    ),
                                    title = {
                                        Text(
                                            text = "إدارة ديجيتال شات • ${tabs[selectedTab].title}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    },
                                    actions = {
                                        IconButton(onClick = { showGlobalSearch = true }) {
                                            Icon(Icons.Rounded.Search, contentDescription = "البحث الشامل")
                                        }
                                        IconButton(onClick = { showBroadcast = true }) {
                                            Icon(Icons.Rounded.Campaign, contentDescription = "إعلان جماعي")
                                        }
                                        IconButton(onClick = vm::refreshAll) {
                                            Icon(Icons.Rounded.Refresh, contentDescription = "تحديث البيانات")
                                        }
                                        IconButton(onClick = vm::toggleDarkMode) {
                                            Icon(
                                                imageVector = if (state.darkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                contentDescription = "تبديل المظهر",
                                            )
                                        }
                                        IconButton(onClick = vm::logout) {
                                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "تسجيل الخروج")
                                        }
                                    },
                                )
                            },
                            bottomBar = {
                                if (!useRail) {
                                    NavigationBar {
                                        tabs.forEachIndexed { idx, tab ->
                                            NavigationBarItem(
                                                selected = selectedTab == idx,
                                                onClick = { selectedTab = idx },
                                                label = { Text(tab.title, maxLines = 1) },
                                                icon = {
                                                    if (idx == 4 && state.overview.openReports > 0) {
                                                        BadgedBox(
                                                            badge = {
                                                                Badge { Text("${state.overview.openReports}") }
                                                            },
                                                        ) {
                                                            Icon(tab.icon, contentDescription = tab.title)
                                                        }
                                                    } else {
                                                        Icon(tab.icon, contentDescription = tab.title)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            },
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            ) {
                                if (useRail) {
                                    NavigationRail {
                                        tabs.forEachIndexed { idx, tab ->
                                            NavigationRailItem(
                                                selected = selectedTab == idx,
                                                onClick = { selectedTab = idx },
                                                label = { Text(tab.title) },
                                                icon = {
                                                    Icon(tab.icon, contentDescription = tab.title)
                                                },
                                            )
                                        }
                                    }
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    when (selectedTab) {
                                        0 -> OverviewScreen(
                                            ownerEmail = state.session?.email.orEmpty(),
                                            overview = state.overview,
                                            recentLogs = state.logs,
                                            onOpenBroadcast = { showBroadcast = true },
                                            onNavigateTab = { selectedTab = it },
                                        )
                                        1 -> ChatsMonitorScreen(
                                            chats = state.chats,
                                            onOpenLiveChat = vm::openLiveChat,
                                            onDeleteChat = vm::deleteChat,
                                        )
                                        2 -> UsersScreen(
                                            users = state.users,
                                            chats = state.chats,
                                            onOpenLiveChat = vm::openLiveChat,
                                            onUpdateStatus = vm::updateUserStatus,
                                            onSendDirectMessage = vm::sendDirectMessageToUser,
                                            onDeleteUser = vm::deleteUser,
                                        )
                                        3 -> CommunitiesAdminScreen(
                                            groups = state.groups,
                                            channels = state.channels,
                                            onOpenGroupLive = vm::openLiveChat,
                                            onEditGroup = { id, title, desc ->
                                                vm.updateGroupSettings(id, title, desc, adminOnlyMessages = null)
                                            },
                                            onDeleteGroup = vm::deleteGroup,
                                            onToggleChannelVerified = vm::toggleChannelVerified,
                                            onOpenChannelPosts = vm::openChannelPosts,
                                            onDeleteChannel = vm::deleteChannel,
                                        )
                                        4 -> ReportsAndLogsScreen(
                                            reports = state.reports,
                                            logs = state.logs,
                                            onResolveReport = vm::resolveReport,
                                            onBanUser = { uid, reason -> vm.updateUserStatus(uid, "banned", reason) },
                                            onRestoreUser = { uid -> vm.updateUserStatus(uid, "active", "قبول طلب المراجعة") },
                                        )
                                    }
                                    if (state.refreshing) {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showBroadcast) {
                        BroadcastDialog(
                            onSend = vm::sendBroadcast,
                            onDismiss = { showBroadcast = false },
                        )
                    }
                    if (showGlobalSearch) {
                        GlobalAdminSearchDialog(
                            users = state.users,
                            chats = state.chats,
                            groups = state.groups,
                            channels = state.channels,
                            reports = state.reports,
                            logs = state.logs,
                            onOpenChat = vm::openLiveChat,
                            onOpenChannelPosts = vm::openChannelPosts,
                            onJumpTab = { selectedTab = it },
                            onDismiss = { showGlobalSearch = false },
                        )
                    }
                }
            }
        }
    }
}
