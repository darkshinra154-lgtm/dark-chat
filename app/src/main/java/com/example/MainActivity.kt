package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddIcCall
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.example.ui.components.WhatsAppHairlineDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AuthSession
import com.example.core.CrashGuard
import com.example.core.ServerApiClient
import com.example.data.AuthProfileRepository
import com.example.data.CommunityChannelRepository
import com.example.data.GroupAndMediaRepository
import com.example.data.MessagingRepository
import com.example.data.ModerationRepository
import com.example.data.PreferencesRepository
import com.example.data.UiState
import com.example.ui.DarkChatViewModel
import com.example.ui.components.CreateChannelDialog
import com.example.ui.components.CreateCommunityDialog
import com.example.ui.components.CreateConversationDialog
import com.example.ui.components.CreateStatusDialog
import com.example.ui.components.JoinByInviteCodeDialog
import com.example.ui.components.QuickCreateSheet
import com.example.ui.components.QuickCreateType
import com.example.ui.components.SubmitReportDialog
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.ActiveCallOverlay
import com.example.ui.screens.AdminCenterScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallsTab
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatsTab
import com.example.ui.screens.CommunitiesTab
import com.example.ui.screens.GlobalSearchDialog
import com.example.ui.screens.GuestWorkspaceScreen
import com.example.ui.screens.LockGateScreen
import com.example.ui.screens.SettingsTab
import com.example.ui.screens.UpdatesTab
import com.example.ui.screens.VerifyPinDialog
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.DarkChatTheme
import com.example.ui.theme.DarkChatThemeDefaults
import com.example.ui.theme.ThemeMode
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        CrashGuard.install(this)
        super.onCreate(savedInstanceState)
        runCatching {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            enableEdgeToEdge()
        }
        val lastCrash = CrashGuard.getLastCrash(this)
        if (lastCrash != null) {
            CrashGuard.showRecoveryView(this, lastCrash) {
                startDarkChatUi()
            }
            return
        }
        startDarkChatUi()
    }

    private fun startDarkChatUi() {
        setContent {
            DarkChatAppRoot()
        }
        findViewById<android.view.View>(android.R.id.content)?.let { root ->
            ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets -> insets }
        }
    }
}

private enum class HomeTab(
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    CHATS(Icons.AutoMirrored.Rounded.Chat, Icons.AutoMirrored.Outlined.Chat),
    UPDATES(Icons.Rounded.DonutLarge, Icons.Outlined.DonutLarge),
    COMMUNITIES(Icons.Rounded.Diversity3, Icons.Outlined.Diversity3),
    CALLS(Icons.Rounded.Call, Icons.Outlined.Call)
}

private data class PendingReport(
    val targetType: String,
    val targetId: String,
    val targetLabel: String,
    val snippet: String? = null
)

@Composable
private fun DarkChatAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { PreferencesRepository(context.applicationContext) }
    val api = remember { ServerApiClient() }
    val authRepo = remember(api) { AuthProfileRepository(api) }

    val themeMode by prefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)
    val language by prefs.language.collectAsStateWithLifecycle(initialValue = AppLanguage.AR)
    val guestModeActive by prefs.guestModeActive.collectAsStateWithLifecycle(initialValue = false)
    val guestDisplayName by prefs.guestDisplayName.collectAsStateWithLifecycle(initialValue = "")
    val guestAvatarColor by prefs.guestAvatarColor.collectAsStateWithLifecycle(initialValue = "#00A884")
    val guestNotesJson by prefs.guestNotesJson.collectAsStateWithLifecycle(initialValue = "[]")
    val serverUrl by api.baseUrl.collectAsStateWithLifecycle()
    val session by api.session.collectAsStateWithLifecycle()
    val streamConnected by api.streamConnected.collectAsStateWithLifecycle()
    val appLockPinHash by prefs.appLockPinHash.collectAsStateWithLifecycle(initialValue = "")
    val lockedChatIds by prefs.lockedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())

    var bootstrapped by remember { mutableStateOf(false) }
    var appUnlocked by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(api) {
        onDispose { api.stopEventStream() }
    }

    LaunchedEffect(Unit) {
        val savedUrl = prefs.serverUrl.first()
        api.updateBaseUrl(savedUrl)
        val savedSession = prefs.savedSession.first()
        if (savedSession.isAuthenticated) {
            api.setSession(savedSession)
        }
        bootstrapped = true
    }

    DarkChatTheme(themeMode = themeMode, language = language) {
        CompositionLocalProvider(LocalStrings provides stringsFor(language)) {
            when {
                !bootstrapped -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                session.isAuthenticated && appLockPinHash.isNotBlank() && !appUnlocked -> {
                    LockGateScreen(
                        expectedPinHash = appLockPinHash,
                        isAr = language == AppLanguage.AR,
                        onUnlocked = { appUnlocked = true }
                    )
                }
                session.isAuthenticated -> {
                    key(session.userId, serverUrl) {
                        AuthenticatedAppShell(
                            currentUserId = session.userId,
                            api = api,
                            authRepo = authRepo,
                            prefs = prefs,
                            appLockPinHash = appLockPinHash,
                            lockedChatIds = lockedChatIds,
                            serverUrl = serverUrl,
                            streamConnected = streamConnected,
                            themeMode = themeMode,
                            language = language,
                            onChangeServerUrl = { newUrl ->
                                val clean = api.updateBaseUrl(newUrl)
                                scope.launch { prefs.setServerUrl(clean) }
                            },
                            onSetThemeMode = { scope.launch { prefs.setThemeMode(it) } },
                            onSetLanguage = { scope.launch { prefs.setLanguage(it) } },
                            onSignedOut = {
                                scope.launch {
                                    authRepo.logout()
                                    prefs.clearSession()
                                    appUnlocked = false
                                }
                            }
                        )
                    }
                }
                guestModeActive -> {
                    GuestWorkspaceScreen(
                        serverUrl = serverUrl,
                        guestName = guestDisplayName,
                        guestAvatarColor = guestAvatarColor,
                        persistedNotesJson = guestNotesJson,
                        themeMode = themeMode,
                        language = language,
                        onSaveNotesJson = { json -> scope.launch { prefs.setGuestNotesJson(json) } },
                        onUpdateGuestProfile = { name, color ->
                            scope.launch { prefs.setGuestProfile(name, color) }
                        },
                        onSetThemeMode = { scope.launch { prefs.setThemeMode(it) } },
                        onSetLanguage = { scope.launch { prefs.setLanguage(it) } },
                        onRequestSignIn = { scope.launch { prefs.setGuestMode(false) } }
                    )
                }
                else -> {
                    AuthScreen(
                        api = api,
                        authRepo = authRepo,
                        serverUrl = serverUrl,
                        language = language,
                        themeMode = themeMode,
                        onChangeServerUrl = { newUrl ->
                            val clean = api.updateBaseUrl(newUrl)
                            scope.launch { prefs.setServerUrl(clean) }
                        },
                        onToggleLanguage = {
                            scope.launch {
                                prefs.setLanguage(if (language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR)
                            }
                        },
                        onToggleTheme = {
                            scope.launch {
                                val next = if (themeMode == ThemeMode.LIGHT) ThemeMode.DARK else ThemeMode.LIGHT
                                prefs.setThemeMode(next)
                            }
                        },
                        onContinueAsLocalGuest = { name ->
                            scope.launch { prefs.setGuestMode(true, name) }
                        },
                        onAuthSuccess = { newSession: AuthSession ->
                            scope.launch {
                                prefs.saveSession(newSession)
                                prefs.setGuestMode(false)
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppShell(
    currentUserId: String,
    api: ServerApiClient,
    authRepo: AuthProfileRepository,
    prefs: PreferencesRepository,
    appLockPinHash: String,
    lockedChatIds: Set<String>,
    serverUrl: String,
    streamConnected: Boolean,
    themeMode: ThemeMode,
    language: AppLanguage,
    onChangeServerUrl: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSignedOut: () -> Unit
) {
    val strings = LocalStrings.current
    val isAr = language == AppLanguage.AR
    val extras = DarkChatThemeDefaults.colors
    val shellScope = rememberCoroutineScope()

    val vm: DarkChatViewModel = viewModel(
        key = "${currentUserId}_$serverUrl",
        factory = viewModelFactory {
            initializer {
                DarkChatViewModel(
                    currentUserId = currentUserId,
                    profileRepo = authRepo,
                    messagingRepo = MessagingRepository(api),
                    communityRepo = CommunityChannelRepository(api),
                    moderationRepo = ModerationRepository(api),
                    groupMediaRepo = GroupAndMediaRepository(api)
                )
            }
        }
    )

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(vm) {
        vm.toastMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val profileState by vm.myProfile.collectAsStateWithLifecycle()
    val publicDirectory by vm.publicDirectory.collectAsStateWithLifecycle()
    val blockedUsers by vm.blockedUsers.collectAsStateWithLifecycle()
    val devices by vm.devices.collectAsStateWithLifecycle()
    val conversationsState by vm.conversations.collectAsStateWithLifecycle()
    val activeConversationId by vm.activeConversationId.collectAsStateWithLifecycle()
    val activeMessagesState by vm.activeMessages.collectAsStateWithLifecycle()
    val communitiesState by vm.communities.collectAsStateWithLifecycle()
    val channelsState by vm.channels.collectAsStateWithLifecycle()
    val activeChannelId by vm.activeChannelId.collectAsStateWithLifecycle()
    val activeChannelPostsState by vm.activeChannelPosts.collectAsStateWithLifecycle()
    val statusesState by vm.statuses.collectAsStateWithLifecycle()
    val callLogsState by vm.callLogs.collectAsStateWithLifecycle()
    val activeCall by vm.activeCall.collectAsStateWithLifecycle()
    val activeIncomingCall by vm.activeIncomingCall.collectAsStateWithLifecycle()
    val typingEntries by vm.typingEntries.collectAsStateWithLifecycle()
    val failedOutbox by vm.failedOutbox.collectAsStateWithLifecycle()
    val myReports by vm.myReports.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val adminUsersState by vm.adminUsers.collectAsStateWithLifecycle()
    val adminReportsState by vm.adminReports.collectAsStateWithLifecycle()
    val adminLogsState by vm.adminLogs.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(HomeTab.CHATS) }
    var showSettings by remember { mutableStateOf(false) }
    var showAdminCenter by remember { mutableStateOf(false) }
    var showQuickCreateSheet by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }
    var showNewCallDialog by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showPinForLocked by remember { mutableStateOf(false) }
    var showLockedFolderDialog by remember { mutableStateOf(false) }
    var activeDialogType by remember { mutableStateOf<QuickCreateType?>(null) }
    var pendingReport by remember { mutableStateOf<PendingReport?>(null) }

    val allConversations = (conversationsState as? UiState.Success)?.data ?: emptyList()
    val activeConversation = allConversations.firstOrNull { it.id == activeConversationId }
    val totalUnreadChats = allConversations.count { it.unreadCount > 0 && !it.archivedFlag && it.id !in lockedChatIds }
    val hasUnseenUpdates = (statusesState as? UiState.Success)?.data
        ?.any { it.authorUid != currentUserId && currentUserId !in it.viewerUids } == true

    // Incoming Call Signaling Prompt
    activeIncomingCall?.let { incoming ->
        AlertDialog(
            onDismissRequest = { vm.respondCallSignal(incoming, "reject") },
            title = {
                Text(
                    if (isAr) {
                        if (incoming.callType == "video") "مكالمة فيديو واردة" else "مكالمة صوتية واردة"
                    } else {
                        if (incoming.callType == "video") "Incoming Video Call" else "Incoming Voice Call"
                    }
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(incoming.callerName.ifBlank { incoming.peerName }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isAr) "غرفة: ${incoming.roomName} (بث الإشارة عبر الخادم، بدون WebRTC مدمج)"
                        else "Room: ${incoming.roomName} (server signaling; native WebRTC not bundled)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { vm.respondCallSignal(incoming, "accept") }) {
                    Text(if (isAr) "قبول" else "Accept")
                }
            },
            dismissButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = { vm.respondCallSignal(incoming, "reject") }
                ) {
                    Text(if (isAr) "رفض" else "Decline")
                }
            }
        )
    }

    // Full-screen LiveKit Active Call Overlay
    activeCall?.let { call ->
        ActiveCallOverlay(
            call = call,
            isAr = isAr,
            onEndCall = { vm.endActiveCall() }
        )
        return
    }

    if (showAdminCenter && isAdmin) {
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            AdminCenterScreen(
                usersState = adminUsersState,
                reportsState = adminReportsState,
                channelsState = channelsState,
                logsState = adminLogsState,
                onBack = { showAdminCenter = false },
                onRetry = { vm.retryAll() },
                onUpdateUserStatus = { uid, status, note -> vm.updateUserStatusAdmin(uid, status, note) },
                onResolveReport = { id, status, note -> vm.resolveReportAdmin(id, status, note) },
                onToggleChannelVerified = { id, verified -> vm.toggleChannelVerifiedAdmin(id, verified) }
            )
        }
        return
    }

    if (showSettings) {
        BackHandler { showSettings = false }
        val openReportsCount = (adminReportsState as? UiState.Success)?.data
            ?.count { it.reviewStatus == "open" || it.reviewStatus == "reviewing" } ?: 0
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    navigationIcon = {
                        IconButton(onClick = { showSettings = false }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                        }
                    },
                    title = { Text(strings.tabSettings, fontWeight = FontWeight.SemiBold) }
                )
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                SettingsTab(
                    serverUrl = serverUrl,
                    streamConnected = streamConnected,
                    onCheckServerHealth = { url -> api.checkHealth(url) },
                    onChangeServerUrl = onChangeServerUrl,
                    profileState = profileState,
                    blockedUsers = blockedUsers,
                    devices = devices,
                    myReports = myReports,
                    isAdmin = isAdmin,
                    openReportsCount = openReportsCount,
                    themeMode = themeMode,
                    language = language,
                    onSetThemeMode = onSetThemeMode,
                    onSetLanguage = onSetLanguage,
                    onUpdateProfile = { name, username, bio, color ->
                        vm.updateProfile(name, username, bio, color, strings.savedSuccess)
                    },
                    onUpdatePrivacy = { ls, ph, ab, rr, gr, su, disc ->
                        vm.updatePrivacy(ls, ph, ab, rr, gr, su, disc, strings.savedSuccess)
                    },
                    onUnblockUser = { vm.unblockUser(it) },
                    onAddDevice = { vm.linkNewDevice(it) },
                    onRevokeDevice = { vm.revokeDevice(it) },
                    onSendEmailInvite = { to, code, cb -> vm.sendEmailInvite(to, code, cb) },
                    onChangePassword = { cur, nxt, cb -> vm.changePassword(cur, nxt, strings.savedSuccess, cb) },
                    onOpenAdminCenter = {
                        showSettings = false
                        showAdminCenter = true
                    },
                    onOpenReportDialog = {
                        pendingReport = PendingReport("user", "general_issue", "Dark Chat User", null)
                    },
                    onSignOut = onSignedOut,
                    appLockPinHash = appLockPinHash,
                    onSaveAppLockPinHash = { hash -> shellScope.launch { prefs.setAppLockPinHash(hash) } },
                    onCreateLinkChallenge = { vm.createLinkChallenge() },
                    onApproveLinkCode = { code -> vm.approveLinkCode(code) },
                    onExportDataJson = { vm.exportMyDataJson() },
                    onDeleteAccount = { pw -> vm.deleteMyAccount(pw) }
                )
            }
        }
        pendingReport?.let { rep ->
            SubmitReportDialog(
                targetType = rep.targetType,
                targetId = rep.targetId,
                targetLabel = rep.targetLabel,
                snippet = rep.snippet,
                onDismiss = { pendingReport = null },
                onSubmit = { reason, details ->
                    vm.submitReport(rep.targetType, rep.targetId, rep.targetLabel, reason, details, rep.snippet, strings.reportSentSuccess)
                }
            )
        }
        return
    }

    if (activeConversation != null) {
        Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            ChatDetailScreen(
                conversation = activeConversation,
                allConversations = allConversations,
                messagesState = activeMessagesState,
                currentUserId = currentUserId,
                isAr = isAr,
                onBack = { vm.openConversation(null) },
                onStartVoiceCall = {
                    val peer = activeConversation.memberUids.firstOrNull { it != currentUserId }.orEmpty()
                    val room = "chat-${activeConversation.id.takeLast(8)}"
                    if (peer.isNotBlank()) vm.startCallSignal(peer, activeConversation.title, "voice", room)
                    vm.startLiveKitCall(activeConversation.title, "voice", room, peer)
                },
                onStartVideoCall = {
                    val peer = activeConversation.memberUids.firstOrNull { it != currentUserId }.orEmpty()
                    val room = "chat-${activeConversation.id.takeLast(8)}"
                    if (peer.isNotBlank()) vm.startCallSignal(peer, activeConversation.title, "video", room)
                    vm.startLiveKitCall(activeConversation.title, "video", room, peer)
                },
                onSendMessage = { body, kind, replyId, replyPreview ->
                    vm.sendMessage(activeConversation, body, kind, replyId, replyPreview)
                },
                onForwardMessage = { targetConv, body ->
                    vm.sendMessage(targetConv, body, "text", forwarded = true)
                },
                onSendPoll = { q, opts ->
                    vm.sendMessage(activeConversation, q, "poll", pollQuestion = q, pollOptions = opts)
                },
                onVotePoll = { msg, idx -> vm.voteOnPoll(activeConversation.id, msg, idx) },
                onEditMessage = { msgId, newBody -> vm.editMessage(activeConversation.id, msgId, newBody) },
                onDeleteMessageForAll = { msgId -> vm.deleteMessageForAll(activeConversation.id, msgId) },
                onTogglePinMessage = { msgId, pinned -> vm.togglePinMessage(activeConversation.id, msgId, pinned) },
                onReact = { msg, emoji -> vm.reactToMessage(activeConversation.id, msg, emoji) },
                onUpdateConversationSettings = { disappearing, onlyAdmins, desc ->
                    vm.updateConversationSettings(activeConversation.id, disappearing, onlyAdmins, desc, strings.savedSuccess)
                },
                onReportMessage = { msg ->
                    pendingReport = PendingReport(
                        targetType = "message",
                        targetId = msg.id,
                        targetLabel = msg.senderName,
                        snippet = msg.body
                    )
                },
                onRetry = { vm.retryAll() },
                directory = publicDirectory,
                typingEntries = typingEntries,
                failedOutbox = failedOutbox,
                onRetryOutbox = { vm.retryOutboxItem(it) },
                onDismissOutbox = { vm.dismissOutboxItem(it) },
                onTypingState = { state -> vm.sendTypingState(activeConversation.id, state) },
                onUploadMedia = { bytes, name, mime, kind, viewOnce, durMs ->
                    vm.uploadAndSendMedia(activeConversation, bytes, name, mime, kind, viewOnce, durMs)
                },
                onDownloadMedia = { mediaId -> vm.downloadMedia(mediaId) },
                onToggleStarMessage = { msgId, starred -> vm.toggleStarMessage(activeConversation.id, msgId, starred) },
                onToggleKeepMessage = { msgId, kept -> vm.toggleKeepMessage(activeConversation.id, msgId, kept) },
                onSendPollEnhanced = { q, opts, allowMulti, anon, expAt ->
                    vm.sendMessage(
                        conversation = activeConversation,
                        body = q,
                        kind = "poll",
                        pollQuestion = q,
                        pollOptions = opts,
                        pollAllowMultiple = allowMulti,
                        pollAnonymous = anon,
                        pollExpiresAt = expAt
                    )
                },
                onEditPollQuestion = { msgId, newQ -> vm.editPollQuestion(activeConversation.id, msgId, newQ) },
                onLoadGroupDetails = { vm.fetchGroupDetails(activeConversation.id) },
                onLoadJoinRequests = { vm.fetchJoinRequests(activeConversation.id) },
                onDecideJoinRequest = { reqId, approve -> vm.decideJoinRequest(activeConversation.id, reqId, approve) },
                onAddGroupMember = { uid -> vm.addGroupMember(activeConversation.id, uid) },
                onRemoveGroupMember = { uid -> vm.removeGroupMember(activeConversation.id, uid) },
                onSetGroupAdmin = { uid, admin -> vm.setMemberAdmin(activeConversation.id, uid, admin) },
                onSetMyMemberTag = { tag -> vm.setMyMemberTag(activeConversation.id, tag) },
                onRotateInvite = { vm.rotateInviteCode(activeConversation.id) },
                onUpdateGroupSettingsFull = { d, oap, oaa, reqApp, allAdmOnly, desc ->
                    vm.updateConversationSettings(
                        conversationId = activeConversation.id,
                        disappearingHours = d,
                        onlyAdminsPost = oap,
                        description = desc,
                        successMsg = strings.savedSuccess,
                        requireApproval = reqApp,
                        onlyAdminsAddMembers = oaa,
                        allowAllMentionAdminsOnly = allAdmOnly
                    )
                },
                onLoadGallery = { vm.fetchConversationGallery(activeConversation.id) },
                onLoadEvents = { vm.fetchEvents(activeConversation.id) },
                onCreateEvent = { title, desc, loc, startsAt, allowGuests ->
                    vm.createEvent(activeConversation.id, title, desc, loc, startsAt, allowGuests)
                },
                onRsvpEvent = { evId, status -> vm.rsvpEvent(activeConversation.id, evId, status) },
                onDeleteEvent = { evId -> vm.deleteEvent(activeConversation.id, evId) }
            )
        }
        pendingReport?.let { rep ->
            SubmitReportDialog(
                targetType = rep.targetType,
                targetId = rep.targetId,
                targetLabel = rep.targetLabel,
                snippet = rep.snippet,
                onDismiss = { pendingReport = null },
                onSubmit = { reason, details ->
                    vm.submitReport(rep.targetType, rep.targetId, rep.targetLabel, reason, details, rep.snippet, strings.reportSentSuccess)
                }
            )
        }
        return
    }

    val tabTitle = when (currentTab) {
        HomeTab.CHATS -> strings.appName
        HomeTab.UPDATES -> strings.tabUpdates
        HomeTab.COMMUNITIES -> strings.tabCommunities
        HomeTab.CALLS -> strings.tabCalls
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        title = {
                            Text(
                                text = tabTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (currentTab == HomeTab.CHATS) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        },
                    actions = {
                        IconButton(onClick = { activeDialogType = QuickCreateType.STATUS }) {
                            Icon(Icons.Outlined.CameraAlt, contentDescription = strings.addStatus)
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.testTag("nav_settings")
                        ) {
                            Icon(Icons.Outlined.Settings, contentDescription = strings.tabSettings)
                        }
                        Box {
                            IconButton(onClick = { showTopMenu = true }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "Menu")
                            }
                            DropdownMenu(
                                expanded = showTopMenu,
                                onDismissRequest = { showTopMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(strings.quickNewGroup) },
                                    leadingIcon = { Icon(Icons.Outlined.Groups, null) },
                                    onClick = {
                                        showTopMenu = false
                                        activeDialogType = QuickCreateType.GROUP
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.quickJoinInvite) },
                                    leadingIcon = { Icon(Icons.Outlined.Key, null) },
                                    onClick = {
                                        showTopMenu = false
                                        activeDialogType = QuickCreateType.JOIN_INVITE
                                    }
                                )
                                if (isAdmin) {
                                    DropdownMenuItem(
                                        text = { Text(strings.adminCenter) },
                                        leadingIcon = { Icon(Icons.Outlined.AdminPanelSettings, null) },
                                        onClick = {
                                            showTopMenu = false
                                            showAdminCenter = true
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "بحث شامل في الخادم" else "Global Server Search") },
                                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showGlobalSearch = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.tabSettings) },
                                    leadingIcon = { Icon(Icons.Outlined.Settings, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showSettings = true
                                    }
                                )
                            }
                        }
                    }
                    )
                    if (currentTab != HomeTab.CHATS) {
                        WhatsAppHairlineDivider()
                    }
                }
            },
            floatingActionButton = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (currentTab == HomeTab.CHATS) {
                        SmallFloatingActionButton(
                            onClick = { showGlobalSearch = true },
                            shape = RoundedCornerShape(14.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 2.dp),
                            modifier = Modifier.testTag("global_search_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = if (isAr) "بحث شامل" else "Global Search"
                            )
                        }
                    }
                    FloatingActionButton(
                        onClick = {
                            when (currentTab) {
                                HomeTab.CHATS -> showQuickCreateSheet = true
                                HomeTab.UPDATES -> activeDialogType = QuickCreateType.STATUS
                                HomeTab.COMMUNITIES -> activeDialogType = QuickCreateType.COMMUNITY
                                HomeTab.CALLS -> showNewCallDialog = true
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("quick_create_fab")
                    ) {
                        Icon(
                            imageVector = when (currentTab) {
                                HomeTab.CHATS -> Icons.Rounded.Add
                                HomeTab.UPDATES -> Icons.Rounded.AddPhotoAlternate
                                HomeTab.COMMUNITIES -> Icons.Rounded.GroupAdd
                                HomeTab.CALLS -> Icons.Rounded.AddIcCall
                            },
                            contentDescription = strings.quickCreateTitle
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        WhatsAppHairlineDivider()
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            HomeTab.entries.forEach { tab ->
                                val label = tabLabel(tab)
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    icon = {
                                        when {
                                            tab == HomeTab.CHATS && totalUnreadChats > 0 -> {
                                                BadgedBox(
                                                    badge = {
                                                        Badge(
                                                            containerColor = extras.unreadBadge,
                                                            contentColor = extras.onUnreadBadge
                                                        ) {
                                                            Text(if (totalUnreadChats > 99) "99+" else totalUnreadChats.toString())
                                                        }
                                                    }
                                                ) {
                                                    Icon(if (selected) tab.activeIcon else tab.inactiveIcon, contentDescription = label)
                                                }
                                            }
                                            tab == HomeTab.UPDATES && hasUnseenUpdates -> {
                                                BadgedBox(
                                                    badge = {
                                                        Badge(containerColor = extras.unreadBadge)
                                                    }
                                                ) {
                                                    Icon(if (selected) tab.activeIcon else tab.inactiveIcon, contentDescription = label)
                                                }
                                            }
                                            else -> {
                                                Icon(if (selected) tab.activeIcon else tab.inactiveIcon, contentDescription = label)
                                            }
                                        }
                                    },
                                    label = {
                                        Text(
                                            label,
                                            maxLines = 1,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        HomeTab.entries.forEach { tab ->
                            val label = tabLabel(tab)
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == tab) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentTab) {
                        HomeTab.CHATS -> ChatsTab(
                            conversationsState = conversationsState,
                            currentUserId = currentUserId,
                            lockedChatIds = lockedChatIds,
                            onOpenConversation = { vm.openConversation(it.id) },
                            onTogglePin = { vm.updateConversationFlags(it.id, pinned = !it.pinnedFlag) },
                            onToggleMute = { vm.updateConversationFlags(it.id, muted = !it.mutedFlag) },
                            onToggleFavorite = { vm.updateConversationFlags(it.id, favorite = !it.favoriteFlag) },
                            onToggleArchive = { vm.updateConversationFlags(it.id, archived = !it.archivedFlag) },
                            onToggleLockChat = { conv ->
                                val next = if (conv.id in lockedChatIds) lockedChatIds - conv.id else lockedChatIds + conv.id
                                shellScope.launch { prefs.setLockedChatIds(next) }
                            },
                            onOpenLockedFolder = {
                                if (appLockPinHash.isNotBlank()) showPinForLocked = true
                                else showLockedFolderDialog = true
                            },
                            onOpenGlobalSearch = { showGlobalSearch = true },
                            onMarkRead = { vm.markConversationRead(it.id) },
                            onDeleteConversation = { vm.deleteConversation(it.id) },
                            onReportConversation = {
                                pendingReport = PendingReport("group", it.id, it.title, it.lastMessageText)
                            },
                            onOpenJoinInvite = { activeDialogType = QuickCreateType.JOIN_INVITE },
                            onRetry = { vm.retryAll() }
                        )
                        HomeTab.UPDATES -> UpdatesTab(
                            statusesState = statusesState,
                            channelsState = channelsState,
                            selectedChannelId = activeChannelId,
                            channelPostsState = activeChannelPostsState,
                            currentUserId = currentUserId,
                            onAddStatus = { activeDialogType = QuickCreateType.STATUS },
                            onViewStatus = { status, react -> vm.markStatusViewed(status, react) },
                            onDeleteStatus = { vm.deleteStatus(it) },
                            onOpenChannel = { vm.openChannel(it) },
                            onToggleFollow = { vm.toggleFollowChannel(it) },
                            onPublishPost = { chId, body -> vm.publishChannelPost(chId, body) },
                            onReactPost = { chId, postId -> vm.reactToChannelPost(chId, postId) },
                            onDeletePost = { chId, postId -> vm.deleteChannelPost(chId, postId) },
                            onReportChannel = {
                                pendingReport = PendingReport("channel", it.id, it.name, it.description)
                            },
                            onLoadChannelStats = { chId -> vm.fetchChannelStats(chId) },
                            onTogglePinPost = { chId, postId, pinned -> vm.togglePinChannelPost(chId, postId, pinned) }
                        )
                        HomeTab.COMMUNITIES -> CommunitiesTab(
                            communitiesState = communitiesState,
                            currentUserId = currentUserId,
                            onCreateCommunity = { activeDialogType = QuickCreateType.COMMUNITY },
                            onOpenJoinInvite = { activeDialogType = QuickCreateType.JOIN_INVITE },
                            onUpdateAnnouncement = { id, ann -> vm.updateCommunityAnnouncement(id, ann, strings.savedSuccess) },
                            onCreateLinkedGroup = { activeDialogType = QuickCreateType.GROUP },
                            onRetry = { vm.retryAll() }
                        )
                        HomeTab.CALLS -> CallsTab(
                            callLogsState = callLogsState,
                            directory = publicDirectory,
                            language = language,
                            onStartLiveCall = { peer, type, room, peerUid ->
                                vm.startLiveKitCall(peer, type, room, peerUid)
                            },
                            onDeleteCall = { vm.deleteCallLog(it) },
                            onRetry = { vm.retryAll() },
                            showNewCallDialog = showNewCallDialog,
                            onDismissNewCallDialog = { showNewCallDialog = false },
                            onOpenNewCallDialog = { showNewCallDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showQuickCreateSheet) {
        QuickCreateSheet(
            onDismiss = { showQuickCreateSheet = false },
            onSelect = { type ->
                showQuickCreateSheet = false
                activeDialogType = type
            }
        )
    }

    when (activeDialogType) {
        QuickCreateType.CHAT, QuickCreateType.GROUP -> CreateConversationDialog(
            isGroup = activeDialogType == QuickCreateType.GROUP,
            directory = publicDirectory,
            onDismiss = { activeDialogType = null },
            onCreate = { title, peerUid, desc, color ->
                val type = if (activeDialogType == QuickCreateType.GROUP) "group" else "direct"
                vm.createConversation(title, type, peerUid, desc, color) { newId ->
                    currentTab = HomeTab.CHATS
                    vm.openConversation(newId)
                }
            }
        )
        QuickCreateType.COMMUNITY -> CreateCommunityDialog(
            onDismiss = { activeDialogType = null },
            onCreate = { name, desc, ann, color ->
                vm.createCommunity(name, desc, ann, color)
                currentTab = HomeTab.COMMUNITIES
            }
        )
        QuickCreateType.CHANNEL -> CreateChannelDialog(
            onDismiss = { activeDialogType = null },
            onCreate = { name, desc, cat, color ->
                vm.createChannel(name, desc, cat, color)
                currentTab = HomeTab.UPDATES
            }
        )
        QuickCreateType.STATUS -> CreateStatusDialog(
            onDismiss = { activeDialogType = null },
            onCreate = { caption, bgHex, privacy ->
                vm.postStatus(caption, bgHex, privacy)
                currentTab = HomeTab.UPDATES
            }
        )
        QuickCreateType.JOIN_INVITE -> JoinByInviteCodeDialog(
            onDismiss = { activeDialogType = null },
            onJoin = { code ->
                vm.joinByInviteCode(code, strings.joinedSuccess) { targetType, targetId ->
                    if (targetType == "community") currentTab = HomeTab.COMMUNITIES
                    else {
                        currentTab = HomeTab.CHATS
                        vm.openConversation(targetId)
                    }
                }
            }
        )
        null -> Unit
    }

    if (showGlobalSearch) {
        GlobalSearchDialog(
            isAr = isAr,
            onSearch = { q -> vm.globalSearch(q) },
            onOpenConversation = { convId ->
                currentTab = HomeTab.CHATS
                vm.openConversation(convId)
            },
            onOpenChannel = { chId ->
                currentTab = HomeTab.UPDATES
                vm.openChannel(chId)
            },
            onDismiss = { showGlobalSearch = false }
        )
    }

    if (showPinForLocked) {
        VerifyPinDialog(
            expectedPinHash = appLockPinHash,
            isAr = isAr,
            onVerified = {
                showPinForLocked = false
                showLockedFolderDialog = true
            },
            onDismiss = { showPinForLocked = false }
        )
    }

    if (showLockedFolderDialog) {
        val lockedList = allConversations.filter { it.id in lockedChatIds }
        AlertDialog(
            onDismissRequest = { showLockedFolderDialog = false },
            title = { Text(if (isAr) "المحادثات المقفلة (${lockedList.size})" else "Locked Chats (${lockedList.size})") },
            text = {
                if (lockedList.isEmpty()) {
                    Text(if (isAr) "لا توجد محادثات مقفلة." else "No locked chats.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        lockedList.forEach { c ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(c.title, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                    Row {
                                        TextButton(onClick = {
                                            showLockedFolderDialog = false
                                            vm.openConversation(c.id)
                                        }) { Text(if (isAr) "فتح" else "Open") }
                                        TextButton(onClick = {
                                            shellScope.launch { prefs.setLockedChatIds(lockedChatIds - c.id) }
                                        }) { Text(if (isAr) "إلغاء" else "Unlock") }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLockedFolderDialog = false }) { Text(strings.close) }
            }
        )
    }

    pendingReport?.let { rep ->
        SubmitReportDialog(
            targetType = rep.targetType,
            targetId = rep.targetId,
            targetLabel = rep.targetLabel,
            snippet = rep.snippet,
            onDismiss = { pendingReport = null },
            onSubmit = { reason, details ->
                vm.submitReport(rep.targetType, rep.targetId, rep.targetLabel, reason, details, rep.snippet, strings.reportSentSuccess)
            }
        )
    }
}

@Composable
private fun tabLabel(tab: HomeTab): String {
    val strings = LocalStrings.current
    return when (tab) {
        HomeTab.CHATS -> strings.tabChats
        HomeTab.UPDATES -> strings.tabUpdates
        HomeTab.COMMUNITIES -> strings.tabCommunities
        HomeTab.CALLS -> strings.tabCalls
    }
}
