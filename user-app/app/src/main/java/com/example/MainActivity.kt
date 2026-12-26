package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
            DigitalChatTheme(themeMode = st.session.themeMode) {
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    AppRoot(vm)
                }
            }
        }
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
    val snackbarHostState = remember { SnackbarHostState() }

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
                        onBack = { subRoute = null },
                        onSetTheme = { vm.setThemeMode(it) },
                        onUpdateProfile = { n, a, p -> vm.updateProfile(n, a, p) },
                        onUpdatePrivacy = { k, v -> vm.updatePrivacy(k, v) },
                        onToggle2fa = { en, pin -> vm.toggle2fa(en, pin) },
                        onRevokeSession = { vm.revokeSession(it) },
                        onSetAppLockPin = { vm.setAppLockPin(it) },
                        onLogout = { vm.logout() }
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
                            onBack = { subRoute = null },
                            onSetDisappearing = { sec -> vm.updateChatOption(c.id, "disappearingSeconds", sec) },
                            onToggleAdvancedPrivacy = { en -> vm.updateChatOption(c.id, "advancedPrivacy", en) },
                            onBlock = { c.peer?.let { vm.blockUser(it.id) } },
                            onReport = { reason -> vm.report("chat", c.id, reason) }
                        )
                    } else { subRoute = null }
                }
                st.activeChatId != null -> {
                    val chat = st.chats.find { it.id == st.activeChatId }
                    if (chat != null) {
                        ChatRoomScreen(
                            chat = chat,
                            myUserId = st.user?.id.orEmpty(),
                            messages = st.messagesByChat[chat.id].orEmpty(),
                            typingName = st.typingByChat[chat.id],
                            stickerPacks = st.stickerPacks,
                            absoluteUrl = { vm.absoluteUrl(it) },
                            onBack = { vm.closeChat() },
                            onOpenInfo = { subRoute = "info" },
                            onStartCall = { type -> vm.startCall(chat.memberIds.filter { it != st.user?.id }, type) },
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
                            onCreateCustomSticker = { lbl, bg, done -> vm.createCustomSticker(lbl, bg, done) }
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
                                onCreateChannel = { n, d -> vm.createChannel(n, d) },
                                onToggleFollow = { vm.toggleFollowChannel(it) },
                                onLoadChannelPosts = { vm.loadChannelPosts(it) },
                                onPostToChannel = { id, t -> vm.postToChannel(id, t) }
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
                                onCreateLink = { vm.createCallLink(it) },
                                onStartCall = { ids, t -> vm.startCall(ids, t) }
                            )
                            else -> ChatsTabScreen(
                                connected = st.connected,
                                banner = st.providers.announcementBanner,
                                chats = st.chats,
                                customLists = st.customLists,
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

            // Full-screen Incoming / Active Call Overlay
            val incoming = st.incomingCall
            val active = st.activeCall
            if (incoming != null && active == null) {
                ActiveCallOverlay(
                    call = incoming,
                    isIncoming = true,
                    infoText = "",
                    onAccept = { vm.signalCall(incoming.id, "accept") },
                    onDecline = { vm.signalCall(incoming.id, "reject") },
                    onHangup = { vm.signalCall(incoming.id, "end") }
                )
            } else if (active != null) {
                ActiveCallOverlay(
                    call = active,
                    isIncoming = false,
                    infoText = st.livekitInfo,
                    onAccept = {},
                    onDecline = {},
                    onHangup = { vm.signalCall(active.id, "end") }
                )
            }
        }
    }
}
