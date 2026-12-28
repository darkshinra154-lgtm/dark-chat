package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.UiNotice
import com.example.ui.AppViewModel
import com.example.ui.components.FloatingEmeraldBottomNav
import com.example.ui.components.NavTabSpec
import com.example.ui.screens.*
import com.example.ui.theme.DigitalChatTheme

class MainActivity : ComponentActivity() {
    private var vmRef: AppViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: AppViewModel = viewModel()
            vmRef = vm
            val st by vm.state.collectAsStateWithLifecycle()

            LaunchedEffect(intent) { handleDeepLink(intent, vm) }

            val dir = if (st.session.language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl
            DigitalChatTheme(
                themeMode = st.session.themeMode,
                themePreset = st.session.themePreset,
                bubbleColor = st.session.bubbleColor,
                chatWallpaper = st.session.chatWallpaper,
                wallpaperOpacity = st.session.wallpaperOpacity
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    AppRoot(vm)
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        vmRef?.lockVault()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        vmRef?.let { handleDeepLink(intent, it) }
    }

    private fun handleDeepLink(intent: Intent?, vm: AppViewModel) {
        val data = intent?.data ?: return
        if (data.scheme == "darkchat" && data.host == "auth") {
            val token = data.getQueryParameter("token").orEmpty()
            val restricted = data.getQueryParameter("restricted").orEmpty()
            if (token.isNotBlank()) vm.handleGoogleOAuthDeepLink(token, restricted)
        }
    }
}

@Composable
private fun AppRoot(vm: AppViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    val rtcState by vm.webRtcState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingCallAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val mediaPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micGranted) {
            pendingCallAction?.invoke()
        } else {
            vm.showNotice("يرجى منح إذن الميكروفون لبدء مكالمة WebRTC.")
        }
        pendingCallAction = null
    }

    fun launchWithCallPermissions(isVideo: Boolean, action: () -> Unit) {
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (isVideo && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                add(Manifest.permission.CAMERA)
            }
        }
        if (needed.isEmpty()) {
            action()
        } else {
            pendingCallAction = action
            mediaPermLauncher.launch(needed.toTypedArray())
        }
    }

    var showWelcome by remember { mutableStateOf(true) }
    var activeTab by remember { mutableStateOf("chats") }
    var subRoute by remember { mutableStateOf<String?>(null) } // "settings", "search", "starred", "info"

    LaunchedEffect(st.notice) {
        val n = st.notice as? UiNotice.Info ?: return@LaunchedEffect
        val res = snackbarHostState.showSnackbar(
            message = n.text,
            actionLabel = n.undoLabel,
            duration = SnackbarDuration.Short
        )
        if (res == SnackbarResult.ActionPerformed) n.onUndo?.invoke()
        vm.dismissNotice()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            when {
                st.initializing -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                st.user == null -> {
                    Crossfade(targetState = showWelcome, label = "authFlow") { welcome ->
                        if (welcome) {
                            WelcomeScreen(
                                onGetStarted = { showWelcome = false },
                                onSelectLanguage = { vm.setLanguage(it) }
                            )
                        } else {
                            AuthScreen(
                                serverUrl = st.session.serverUrl,
                                providers = st.providers,
                                loading = st.loading,
                                error = st.authError,
                                twoFactorPrompt = st.twoFactorPrompt,
                                onLogin = { id, pass, pin -> vm.login(id, pass, pin) },
                                onRegister = { name, email, pass, user, phone -> vm.register(name, email, pass, user, phone) },
                                onSaveServerUrl = { vm.saveServerUrl(it) },
                                onClearError = { vm.clearAuthError() }
                            )
                        }
                    }
                }
                st.restriction != null -> {
                    RestrictedAccountScreen(
                        restriction = st.restriction!!,
                        latestAppeal = st.latestAppeal,
                        onSubmitAppeal = { vm.submitAppeal(it) },
                        onRefreshStatus = { vm.checkRestrictionStatus() },
                        onLogout = { vm.logout() }
                    )
                }
                subRoute == "settings" -> {
                    SettingsScreen(
                        user = st.user,
                        themeMode = st.session.themeMode,
                        sessions = st.sessions,
                        scheduledItems = st.scheduledItems,
                        blockedIds = st.blockedIds,
                        onBack = { subRoute = null },
                        onSetTheme = { vm.setThemeMode(it) },
                        onUpdateProfile = { n, a, p -> vm.updateProfile(n, a, p) },
                        onUpdatePrivacy = { k, v -> vm.updatePrivacy(k, v) },
                        onToggle2fa = { en, pin -> vm.toggle2fa(en, pin) },
                        onRevokeSession = { vm.revokeSession(it) },
                        onCancelScheduled = { vm.cancelScheduled(it) },
                        onUnblockUser = { vm.unblockUser(it) },
                        onSetAppLockPin = { vm.setAppLockPin(it) },
                        onOpenThemes = { subRoute = "themes" },
                        onOpenVault = { subRoute = "vault" },
                        onOpenBusiness = { subRoute = "business" },
                        onLogout = { vm.logout() }
                    )
                }
                subRoute == "themes" -> {
                    ThemeCustomizerScreen(
                        themeMode = st.session.themeMode,
                        themePreset = st.session.themePreset,
                        bubbleColor = st.session.bubbleColor,
                        chatWallpaper = st.session.chatWallpaper,
                        wallpaperOpacity = st.session.wallpaperOpacity,
                        onBack = { subRoute = null },
                        onSetThemeMode = { vm.setThemeMode(it) },
                        onSetThemePreset = { vm.setThemePreset(it) },
                        onSetBubbleColor = { vm.setBubbleColor(it) },
                        onSetChatWallpaper = { vm.setChatWallpaper(it) },
                        onSetWallpaperOpacity = { vm.setWallpaperOpacity(it) }
                    )
                }
                subRoute == "vault" -> {
                    LockedChatsVaultScreen(
                        lockedChats = st.chats.filter { it.locked },
                        vaultPinSet = st.session.vaultPin.isNotBlank(),
                        unlocked = st.vaultUnlocked,
                        onUnlock = { vm.unlockVault(it) },
                        onLockAgain = { vm.lockVault() },
                        onSetPin = { vm.setVaultPin(it) },
                        onOpenChat = { id -> subRoute = null; vm.openChat(id) },
                        onUnlockChat = { id -> vm.updateChatOption(id, "locked", false) },
                        onBack = { subRoute = null }
                    )
                }
                subRoute == "business" -> {
                    LaunchedEffect(Unit) { vm.refreshBusinessData() }
                    BusinessToolsScreen(
                        profile = st.businessProfile,
                        quickReplies = st.quickReplies,
                        catalogItems = st.catalogItems,
                        onBack = { subRoute = null },
                        onSaveProfile = { vm.saveBusinessProfile(it) },
                        onAddQuickReply = { sc, msg -> vm.addQuickReply(sc, msg) },
                        onDeleteQuickReply = { vm.deleteQuickReply(it) },
                        onAddCatalogItem = { t, p, cur, d, cat -> vm.addCatalogItem(t, p, cur, d, cat) },
                        onDeleteCatalogItem = { vm.deleteCatalogItem(it) }
                    )
                }
                subRoute == "search" -> {
                    GlobalSearchScreen(
                        messages = st.searchResults,
                        users = st.searchUsers,
                        channels = st.searchChannels,
                        onSearch = { vm.globalSearch(it) },
                        onOpenChat = { id -> subRoute = null; vm.openChat(id) },
                        onStartDirect = { uid -> subRoute = null; vm.startDirectChat(uid) {} },
                        onBack = { subRoute = null }
                    )
                }
                subRoute == "starred" -> {
                    StarredMessagesScreen(
                        messages = st.starredMessages,
                        onBack = { subRoute = null },
                        onOpenChat = { id -> subRoute = null; vm.openChat(id) }
                    )
                }
                subRoute == "info" && st.activeChatId != null -> {
                    val c = st.chats.find { it.id == st.activeChatId }
                    if (c != null) {
                        ChatInfoScreen(
                            chat = c,
                            myUserId = st.user?.id.orEmpty(),
                            onBack = { subRoute = null },
                            onSetDisappearing = { sec -> vm.updateChatOption(c.id, "disappearingSeconds", sec) },
                            onToggleAdvancedPrivacy = { en -> vm.updateChatOption(c.id, "advancedPrivacy", en) },
                            onToggleLockChat = { locked -> vm.updateChatOption(c.id, "locked", locked) },
                            onUpdateGroupPerms = { send, edit, add, approval -> vm.updateGroupPermissions(c.id, send, edit, add, approval) },
                            onResetInviteCode = { vm.resetInviteCode(c.id) },
                            onRespondJoinRequest = { uid, act -> vm.respondJoinRequest(c.id, uid, act) },
                            onExportChat = {
                                val txt = vm.buildChatExportText(c.id)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, c.title)
                                    putExtra(Intent.EXTRA_TEXT, txt.ifBlank { "لا توجد رسائل لتصديرها." })
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "تصدير المحادثة"))
                            },
                            onBlock = { c.peer?.let { vm.blockUser(it.id) } },
                            onReport = { reason -> vm.report("chat", c.id, reason) }
                        )
                    } else { subRoute = null }
                }
                st.activeChatId != null -> {
                    val chat = st.chats.find { it.id == st.activeChatId }
                    if (chat != null) {
                        LaunchedEffect(chat.id) { vm.refreshBusinessData() }
                        ChatRoomScreen(
                            chat = chat,
                            myUserId = st.user?.id.orEmpty(),
                            messages = st.messagesByChat[chat.id].orEmpty(),
                            typingName = st.typingByChat[chat.id],
                            stickerPacks = st.stickerPacks,
                            absoluteUrl = { vm.absoluteUrl(it) },
                            onBack = { vm.closeChat() },
                            onOpenInfo = { subRoute = "info" },
                            onStartCall = { type ->
                                launchWithCallPermissions(type == "video") {
                                    vm.startCall(chat.memberIds.filter { it != st.user?.id }, type)
                                }
                            },
                            onSend = { text, type, url, rep, vo, sch -> vm.sendMessage(chat.id, text, type, url, "", rep, vo, sch) },
                            onTyping = { vm.sendTyping(chat.id, it) },
                            onReact = { id, e -> vm.reactToMessage(id, e) },
                            onAction = { id, a -> vm.messageAction(id, a) },
                            onEdit = { id, t -> vm.editMessage(id, t) },
                            onDelete = { id, ev -> vm.deleteMessage(chat.id, id, ev) },
                            onCreatePoll = { q, opts, m, a -> vm.createPoll(chat.id, q, opts, m, a) },
                            onVotePoll = { pid, oid -> vm.votePoll(pid, oid) },
                            onCreateEvent = { t, l, d -> vm.createEvent(chat.id, t, l, d) },
                            onRsvp = { eid, s -> vm.rsvpEvent(eid, s) },
                            onCreateCustomSticker = { lbl, bg, done -> vm.createCustomSticker(lbl, bg, done) },
                            quickReplies = st.quickReplies,
                            catalogItems = st.catalogItems,
                            onSendVoiceNote = { fn, b64, dur, rep -> vm.uploadAndSendVoiceNote(chat.id, fn, b64, dur, rep) },
                            onSendCatalogProduct = { item -> vm.sendCatalogProduct(chat.id, item) }
                        )
                    } else { vm.closeChat() }
                }
                else -> {
                    Box(Modifier.fillMaxSize()) {
                        when (activeTab) {
                            "updates" -> UpdatesTabScreen(
                                me = st.user,
                                statuses = st.statuses,
                                channels = st.channels,
                                channelPosts = st.channelPosts,
                                onPostStatus = { t, bg -> vm.postStatus(t, bg) },
                                onLikeStatus = { vm.likeStatus(it) },
                                onViewStatus = { vm.viewStatus(it) },
                                onDeleteStatus = { vm.deleteStatus(it) },
                                onCreateChannel = { n, d -> vm.createChannel(n, d) },
                                onToggleFollow = { vm.toggleFollowChannel(it) },
                                onLoadChannelPosts = { vm.loadChannelPosts(it) },
                                onPostToChannel = { id, t -> vm.postToChannel(id, t) },
                                onReactChannelPost = { cid, pid, e -> vm.reactToChannelPost(cid, pid, e) }
                            )
                            "communities" -> CommunitiesTabScreen(
                                communities = st.communities,
                                onCreateCommunity = { n, d -> vm.createCommunity(n, d) }
                            )
                            "calls" -> CallsTabScreen(
                                calls = st.calls,
                                lastCallLink = st.lastCallLink,
                                directoryUsers = st.directoryUsers,
                                livekitConfigured = st.providers.livekitConfigured,
                                webrtcSignaling = st.providers.webrtcSignaling,
                                onCreateLink = { vm.createCallLink(it) },
                                onStartCall = { ids, t ->
                                    launchWithCallPermissions(t == "video") {
                                        vm.startCall(ids, t)
                                    }
                                }
                            )
                            else -> ChatsTabScreen(
                                connected = st.connected,
                                banner = st.providers.announcementBanner,
                                chats = st.chats,
                                customLists = st.customLists,
                                broadcasts = st.broadcasts,
                                activeFilter = st.activeFilter,
                                directoryUsers = st.directoryUsers,
                                onFilter = { vm.setFilter(it) },
                                onOpenChat = { vm.openChat(it) },
                                onOpenSearch = { subRoute = "search" },
                                onOpenSettings = { subRoute = "settings" },
                                onOpenStarred = { subRoute = "starred" },
                                onStartDirect = { vm.startDirectChat(it) {} },
                                onCreateGroup = { t, d, m -> vm.createGroup(t, d, m) {} },
                                onCreateList = { n, ids -> vm.createCustomList(n, ids) },
                                onCreateBroadcast = { n, ids -> vm.createBroadcast(n, ids) },
                                onSendBroadcast = { id, text -> vm.sendBroadcast(id, text) },
                                onOpenVault = { subRoute = "vault" },
                                onOpenThemes = { subRoute = "themes" },
                                onOpenBusiness = { subRoute = "business" },
                                invitePreview = st.lastInvitePreview,
                                onPreviewInvite = { vm.previewInviteCode(it) },
                                onJoinInvite = { vm.joinGroupByInvite(it) },
                                onDismissInvite = { vm.clearInvitePreview() },
                                onChatOption = { id, k, v -> vm.updateChatOption(id, k, v) }
                            )
                        }

                        val unreadTotal = st.chats.sumOf { it.unreadCount }
                        FloatingEmeraldBottomNav(
                            tabs = listOf(
                                NavTabSpec("chats", "المحادثات", Icons.Rounded.Chat, Icons.Outlined.Chat, badgeCount = unreadTotal),
                                NavTabSpec("updates", "التحديثات", Icons.Rounded.Update, Icons.Outlined.Update, showDot = st.statuses.isNotEmpty()),
                                NavTabSpec("communities", "المجتمعات", Icons.Rounded.Groups, Icons.Outlined.Groups),
                                NavTabSpec("calls", "المكالمات", Icons.Rounded.Call, Icons.Outlined.Call)
                            ),
                            activeTab = activeTab,
                            onSelect = { activeTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }

            // Full-screen Incoming / Active WebRTC Call Overlay
            val incoming = st.incomingCall
            val active = st.activeCall
            if (incoming != null && active == null) {
                ActiveCallOverlay(
                    call = incoming,
                    isIncoming = true,
                    infoText = "",
                    rtcState = rtcState,
                    eglContext = vm.webRtcManager.eglBase.eglBaseContext,
                    onAccept = {
                        launchWithCallPermissions(incoming.type == "video") {
                            vm.signalCall(incoming.id, "accept")
                        }
                    },
                    onDecline = { vm.signalCall(incoming.id, "reject") },
                    onHangup = { vm.signalCall(incoming.id, "end") }
                )
            } else if (active != null) {
                ActiveCallOverlay(
                    call = active,
                    isIncoming = false,
                    infoText = st.livekitInfo,
                    rtcState = rtcState,
                    eglContext = vm.webRtcManager.eglBase.eglBaseContext,
                    suggestLiveKit = st.meshSuggestLiveKit && st.providers.livekitConfigured,
                    onSwitchToLiveKit = { vm.switchCallToLiveKit(active.id) },
                    onAccept = {},
                    onDecline = {},
                    onHangup = { vm.signalCall(active.id, "end") },
                    onToggleMic = { vm.toggleCallMic() },
                    onToggleCamera = { vm.toggleCallCamera() },
                    onSwitchCamera = { vm.switchCallCamera() },
                    onToggleSpeaker = { vm.toggleCallSpeaker() }
                )
            }
        }
    }
}
