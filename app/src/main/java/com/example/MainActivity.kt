package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.AddIcCall
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Diversity3
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.StickersPickerDialog
import com.example.ui.screens.LinkedDevicesDialog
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
import com.example.core.AppNotificationHelper
import com.example.core.AuthSession
import com.example.core.BackgroundSyncWorker
import com.example.core.CrashGuard
import com.example.core.ServerApiClient
import com.example.data.AuthProfileRepository
import com.example.data.CommunityChannelRepository
import com.example.data.GeminiAiRepository
import com.example.data.GroupAndMediaRepository
import com.example.data.MessagingRepository
import com.example.data.ModerationRepository
import com.example.data.PreferencesRepository
import com.example.data.UiState
import com.example.ui.DarkChatViewModel
import com.example.ui.IncomingNotif
import com.example.ui.components.BackupRestoreDialog
import com.example.ui.components.BroadcastListsDialog
import com.example.ui.components.BusinessToolsDialog
import com.example.ui.components.ContactsDirectoryDialog
import com.example.ui.components.CreateChannelDialog
import com.example.ui.components.CreateCommunityDialog
import com.example.ui.components.CreateConversationDialog
import com.example.ui.components.CreateStatusDialog
import com.example.ui.components.CustomListsManagerDialog
import com.example.ui.components.JoinByInviteCodeDialog
import com.example.ui.components.MyContactCardDialog
import com.example.ui.components.PinnedAndStarredHubDialog
import com.example.ui.components.QuickCreateSheet
import com.example.ui.components.QuickCreateType
import com.example.ui.components.ScheduledMessagesDialog
import com.example.ui.components.StatusPrivacyDialog
import com.example.ui.components.SubmitReportDialog
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.AccountRestrictedScreen
import com.example.ui.screens.ActiveCallOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallsTab
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatsTab
import com.example.ui.screens.CommunitiesTab
import com.example.ui.screens.GeminiAiScreen
import com.example.ui.screens.GlobalSearchDialog
import com.example.ui.screens.GuestWorkspaceScreen
import com.example.ui.screens.LockGateScreen
import com.example.ui.screens.SettingsTab
import com.example.ui.screens.StatusViewerDialog
import com.example.ui.screens.UpdatesTab
import com.example.ui.screens.VerifyPinDialog
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.ChatFontScale
import com.example.ui.theme.ChatWallpaperStyle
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
    private val pendingConversationId = androidx.compose.runtime.mutableStateOf<String?>(null)
    private val pendingInviteInput = androidx.compose.runtime.mutableStateOf<String?>(null)
    private val pendingCallRoom = androidx.compose.runtime.mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        CrashGuard.install(this)
        super.onCreate(savedInstanceState)
        runCatching {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            enableEdgeToEdge()
        }
        // Always check CrashGuard first so a failing initializer can never hide the recovery screen
        val lastCrash = CrashGuard.getLastCrash(this)
        if (lastCrash != null) {
            CrashGuard.showRecoveryView(this, lastCrash) {
                runCatching { AppNotificationHelper.ensureChannels(this) }
                runCatching { consumeIntent(intent) }
                startDarkChatUi()
            }
            return
        }
        runCatching { AppNotificationHelper.ensureChannels(this) }
        runCatching { consumeIntent(intent) }
        startDarkChatUi()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        runCatching { consumeIntent(intent) }
    }

    private fun consumeIntent(intent: Intent?) {
        if (intent == null) return
        val convId = intent.getStringExtra(AppNotificationHelper.EXTRA_OPEN_CONVERSATION_ID)
        if (!convId.isNullOrBlank()) {
            pendingConversationId.value = convId
        }
        val dataStr = intent.dataString
        if (!dataStr.isNullOrBlank()) {
            when {
                dataStr.contains("/invite/") || dataStr.contains("/join/") || dataStr.startsWith("darkchat://invite") -> {
                    pendingInviteInput.value = dataStr
                }
                dataStr.contains("/call/") || dataStr.startsWith("darkchat://call/") -> {
                    val code = dataStr.substringAfter("/call/").substringBefore("?").trim()
                    if (code.isNotBlank()) {
                        pendingCallRoom.value = "dc-link-${code.lowercase()}"
                    }
                }
            }
        }
    }

    private fun startDarkChatUi() {
        setContent {
            DarkChatAppRoot(
                pendingConversationId = pendingConversationId.value,
                onConsumedConversationId = { pendingConversationId.value = null },
                pendingInviteInput = pendingInviteInput.value,
                onConsumedInviteInput = { pendingInviteInput.value = null },
                pendingCallRoom = pendingCallRoom.value,
                onConsumedCallRoom = { pendingCallRoom.value = null }
            )
        }
        runCatching {
            findViewById<android.view.View>(android.R.id.content)?.let { root ->
                ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets -> insets }
            }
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
private fun DarkChatAppRoot(
    pendingConversationId: String? = null,
    onConsumedConversationId: () -> Unit = {},
    pendingInviteInput: String? = null,
    onConsumedInviteInput: () -> Unit = {},
    pendingCallRoom: String? = null,
    onConsumedCallRoom: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { PreferencesRepository(context.applicationContext) }
    val api = remember { ServerApiClient() }
    val authRepo = remember(api) { AuthProfileRepository(api) }

    val themeMode by prefs.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.DARK)
    val language by prefs.language.collectAsStateWithLifecycle(initialValue = AppLanguage.AR)
    val chatFontScale by prefs.chatFontScale.collectAsStateWithLifecycle(initialValue = ChatFontScale.MEDIUM)
    val chatWallpaperStyle by prefs.chatWallpaperStyle.collectAsStateWithLifecycle(initialValue = ChatWallpaperStyle.DEFAULT)
    val guestModeActive by prefs.guestModeActive.collectAsStateWithLifecycle(initialValue = false)
    val guestDisplayName by prefs.guestDisplayName.collectAsStateWithLifecycle(initialValue = "")
    val guestAvatarColor by prefs.guestAvatarColor.collectAsStateWithLifecycle(initialValue = "#00A884")
    val guestNotesJson by prefs.guestNotesJson.collectAsStateWithLifecycle(initialValue = "[]")
    val serverUrl by api.baseUrl.collectAsStateWithLifecycle()
    val session by api.session.collectAsStateWithLifecycle()
    val streamConnected by api.streamConnected.collectAsStateWithLifecycle()
    val restriction by api.restriction.collectAsStateWithLifecycle()
    val appLockPinHash by prefs.appLockPinHash.collectAsStateWithLifecycle(initialValue = "")
    val lockedChatIds by prefs.lockedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())

    var bootstrapped by remember { mutableStateOf(false) }
    var appUnlocked by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(restriction) {
        if (restriction != null) {
            prefs.clearSession()
            appUnlocked = false
        }
    }

    DisposableEffect(api) {
        onDispose { api.stopEventStream() }
    }

    LaunchedEffect(Unit) {
        try {
            val savedUrl = prefs.serverUrl.first()
            api.updateBaseUrl(savedUrl)
            val savedSession = prefs.savedSession.first()
            if (savedSession.isAuthenticated) {
                api.setSession(savedSession)
            }
        } catch (_: Throwable) {
            // Keep defaults so DataStore issues never crash startup
        } finally {
            bootstrapped = true
        }
    }

    DarkChatTheme(
        themeMode = themeMode,
        language = language,
        fontScale = chatFontScale,
        wallpaperStyle = chatWallpaperStyle
    ) {
        CompositionLocalProvider(LocalStrings provides stringsFor(language)) {
            when {
                !bootstrapped -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                restriction != null -> {
                    val activeRestriction = restriction
                    if (activeRestriction != null) {
                        AccountRestrictedScreen(
                            restriction = activeRestriction,
                            api = api,
                            isAr = language.isRtl,
                            onSignOutAndSwitch = {
                                scope.launch {
                                    api.clearSession()
                                    prefs.clearSession()
                                    api.clearRestriction()
                                    appUnlocked = false
                                }
                            }
                        )
                    }
                }
                session.isAuthenticated && appLockPinHash.isNotBlank() && !appUnlocked -> {
                    LockGateScreen(
                        expectedPinHash = appLockPinHash,
                        isAr = language.isRtl,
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
                            pendingConversationId = pendingConversationId,
                            onConsumedConversationId = onConsumedConversationId,
                            pendingInviteInput = pendingInviteInput,
                            onConsumedInviteInput = onConsumedInviteInput,
                            pendingCallRoom = pendingCallRoom,
                            onConsumedCallRoom = onConsumedCallRoom,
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
                        onSetLanguage = { lang ->
                            scope.launch { prefs.setLanguage(lang) }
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
    pendingConversationId: String? = null,
    onConsumedConversationId: () -> Unit = {},
    pendingInviteInput: String? = null,
    onConsumedInviteInput: () -> Unit = {},
    pendingCallRoom: String? = null,
    onConsumedCallRoom: () -> Unit = {},
    onChangeServerUrl: (String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    val isAr = language.isRtl
    val extras = DarkChatThemeDefaults.colors
    val shellScope = rememberCoroutineScope()
    val geminiRepo = remember(api) { GeminiAiRepository(api) }
    val aiEnabled by prefs.aiEnabled.collectAsStateWithLifecycle(initialValue = true)
    val keepChatsArchived by prefs.keepChatsArchived.collectAsStateWithLifecycle(initialValue = true)
    val chatFontScale by prefs.chatFontScale.collectAsStateWithLifecycle(initialValue = ChatFontScale.MEDIUM)
    val chatWallpaperStyle by prefs.chatWallpaperStyle.collectAsStateWithLifecycle(initialValue = ChatWallpaperStyle.DEFAULT)
    val enterIsSend by prefs.enterIsSend.collectAsStateWithLifecycle(initialValue = false)
    val mediaAutoDownload by prefs.mediaAutoDownload.collectAsStateWithLifecycle(initialValue = "wifi")
    val msgNotifEnabled by prefs.msgNotifEnabled.collectAsStateWithLifecycle(initialValue = true)
    val groupNotifEnabled by prefs.groupNotifEnabled.collectAsStateWithLifecycle(initialValue = true)
    val callNotifEnabled by prefs.callNotifEnabled.collectAsStateWithLifecycle(initialValue = true)
    val notifVibrate by prefs.notifVibrate.collectAsStateWithLifecycle(initialValue = true)
    val customLists by prefs.customLists.collectAsStateWithLifecycle(initialValue = emptyList())
    val chatLabels by prefs.chatLabels.collectAsStateWithLifecycle(initialValue = emptyList())
    val businessProfile by prefs.businessProfile.collectAsStateWithLifecycle(initialValue = com.example.data.BusinessProfileData())
    val businessCatalog by prefs.businessCatalog.collectAsStateWithLifecycle(initialValue = emptyList())
    val businessAutomation by prefs.businessAutomation.collectAsStateWithLifecycle(initialValue = com.example.data.BusinessAutomationConfig())
    val statusPrivacy by prefs.statusPrivacy.collectAsStateWithLifecycle(initialValue = com.example.data.StatusPrivacyConfig())
    val callFavoriteUids by prefs.callFavoriteUids.collectAsStateWithLifecycle(initialValue = emptySet())
    val broadcastLists by prefs.broadcastLists.collectAsStateWithLifecycle(initialValue = emptyList())
    val scheduledMessages by prefs.scheduledMessages.collectAsStateWithLifecycle(initialValue = emptyList())
    val perChatThemes by prefs.perChatThemes.collectAsStateWithLifecycle(initialValue = emptyMap())
    val perChatNotifs by prefs.perChatNotifs.collectAsStateWithLifecycle(initialValue = emptyMap())
    val defaultDisappearingHours by prefs.defaultDisappearingHours.collectAsStateWithLifecycle(initialValue = 0L)
    val manualUnreadChatIds by prefs.manualUnreadChatIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val statusPrivacyLabel = when (statusPrivacy.mode) {
        "except" -> if (isAr) "باستثناء (${statusPrivacy.targetUids.size})" else "Except (${statusPrivacy.targetUids.size})"
        "only" -> if (isAr) "محددون (${statusPrivacy.targetUids.size})" else "Only (${statusPrivacy.targetUids.size})"
        else -> if (isAr) "جهات اتصالي" else "My contacts"
    }

    // Request POST_NOTIFICATIONS gracefully on Android 13+
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            BackgroundSyncWorker.schedule(context)
        }
    }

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
    LaunchedEffect(vm, msgNotifEnabled, groupNotifEnabled, callNotifEnabled, notifVibrate, perChatNotifs) {
        vm.incomingNotifications.collect { notif ->
            when (notif) {
                is IncomingNotif.NewMessage -> {
                    val chatPref = perChatNotifs[notif.conversationId]
                    if (chatPref?.isMutedNow() == true) return@collect
                    val isGroup = notif.title.contains("•")
                    val allowed = if (isGroup) groupNotifEnabled else msgNotifEnabled
                    if (allowed) {
                        val displayBody = if (chatPref?.showPreview == false) {
                            if (isAr) "رسالة جديدة" else "New message"
                        } else {
                            notif.preview
                        }
                        AppNotificationHelper.showMessageNotification(
                            context = context,
                            conversationId = notif.conversationId,
                            title = notif.title,
                            body = displayBody,
                            isGroup = isGroup,
                            vibrate = notifVibrate && (chatPref?.vibrate ?: true)
                        )
                    }
                }
                is IncomingNotif.IncomingCall -> {
                    if (callNotifEnabled) {
                        AppNotificationHelper.showIncomingCallNotification(
                            context = context,
                            callId = notif.signalId,
                            peerName = notif.callerName,
                            callType = notif.callType,
                            vibrate = notifVibrate
                        )
                    }
                }
            }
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

    var currentTab by remember { mutableStateOf(HomeTab.CHATS) }
    var showSettings by remember { mutableStateOf(false) }
    var showAiScreen by remember { mutableStateOf(false) }
    var showQuickCreateSheet by remember { mutableStateOf(false) }
    var showTopMenu by remember { mutableStateOf(false) }
    var showNewCallDialog by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showPinForLocked by remember { mutableStateOf(false) }
    var showLockedFolderDialog by remember { mutableStateOf(false) }
    var showLinkedDevicesDialog by remember { mutableStateOf(false) }
    var activeDialogType by remember { mutableStateOf<QuickCreateType?>(null) }
    var pendingReport by remember { mutableStateOf<PendingReport?>(null) }
    var showStickersDialog by remember { mutableStateOf(false) }
    var showCustomListsDialog by remember { mutableStateOf(false) }
    var showBusinessToolsDialog by remember { mutableStateOf(false) }
    var showBackupRestoreDialog by remember { mutableStateOf(false) }
    var showContactsDirectoryDialog by remember { mutableStateOf(false) }
    var showStatusPrivacyDialog by remember { mutableStateOf(false) }
    var showBroadcastListsDialog by remember { mutableStateOf(false) }
    var showScheduledMessagesDialog by remember { mutableStateOf(false) }
    var showStarredHubDialog by remember { mutableStateOf(false) }
    var showContactCardDialog by remember { mutableStateOf(false) }
    var showStarredHubDialog by remember { mutableStateOf(false) }
    var showContactCardDialog by remember { mutableStateOf(false) }
    var viewerStatuses by remember { mutableStateOf<List<com.example.data.StatusUpdate>>(emptyList()) }
    var viewerStatusIndex by remember { mutableStateOf(-1) }

    val allConversations = (conversationsState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(scheduledMessages, allConversations) {
        if (scheduledMessages.isEmpty() || allConversations.isEmpty()) return@LaunchedEffect
        val now = System.currentTimeMillis()
        val due = scheduledMessages.filter { it.scheduledForMillis <= now }
        if (due.isNotEmpty()) {
            val remaining = scheduledMessages.toMutableList()
            due.forEach { item ->
                val targetConv = allConversations.firstOrNull { it.id == item.conversationId }
                if (targetConv != null) {
                    vm.sendMessage(targetConv, item.body, "text")
                    remaining.removeAll { it.id == item.id }
                }
            }
            if (remaining.size != scheduledMessages.size) {
                prefs.saveScheduledMessages(remaining)
            }
        }
    }
    val activeConversation = allConversations.firstOrNull { it.id == activeConversationId }
    val totalUnreadChats = allConversations.count { (it.unreadCount > 0 || it.id in manualUnreadChatIds) && !it.archivedFlag && it.id !in lockedChatIds }
    val hasUnseenUpdates = (statusesState as? UiState.Success)?.data
        ?.any { it.authorUid != currentUserId && currentUserId !in it.viewerUids } == true

    LaunchedEffect(pendingConversationId) {
        if (!pendingConversationId.isNullOrBlank()) {
            currentTab = HomeTab.CHATS
            vm.openConversation(pendingConversationId)
            onConsumedConversationId()
        }
    }
    LaunchedEffect(pendingInviteInput) {
        if (!pendingInviteInput.isNullOrBlank()) {
            vm.joinByInviteCode(pendingInviteInput, strings.joinedSuccess) { targetType, targetId ->
                if (targetType == "community") currentTab = HomeTab.COMMUNITIES
                else {
                    currentTab = HomeTab.CHATS
                    vm.openConversation(targetId)
                }
            }
            onConsumedInviteInput()
        }
    }
    LaunchedEffect(pendingCallRoom) {
        if (!pendingCallRoom.isNullOrBlank()) {
            currentTab = HomeTab.CALLS
            vm.startLiveKitCall(
                peerName = if (isAr) "رابط مكالمة جماعية" else "Call Link Room",
                callType = "video",
                roomName = pendingCallRoom,
                peerUid = ""
            )
            onConsumedCallRoom()
        }
    }

    // Full-screen immersive WhatsApp-style Incoming Call Screen
    activeIncomingCall?.let { incoming ->
        val incomingName = incoming.callerName.ifBlank { incoming.peerName }
        val isVideo = incoming.callType == "video"
        val pulse = rememberInfiniteTransition(label = "incoming_pulse")
        val ringScale by pulse.animateFloat(
            initialValue = 1f,
            targetValue = 1.28f,
            animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
            label = "incoming_ring"
        )
        Dialog(
            onDismissRequest = { vm.respondCallSignal(incoming, "reject") },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF0B1014), Color(0xFF103329), Color(0xFF0B1014))
                        )
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 32.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF1F2C34).copy(alpha = 0.85f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                    contentDescription = null,
                                    tint = Color(0xFF21C063),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isAr) {
                                        if (isVideo) "مكالمة فيديو واردة" else "مكالمة صوتية واردة"
                                    } else {
                                        if (isVideo) "Incoming Video Call" else "Incoming Voice Call"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFE9EDEF)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = incomingName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (isAr) "مكالمة مشفرة ومباشرة" else "Protected live call",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF8D9AA3)
                        )
                    }

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(210.dp)) {
                        Box(
                            modifier = Modifier
                                .size(176.dp)
                                .scale(ringScale)
                                .clip(CircleShape)
                                .background(Color(0xFF21C063).copy(alpha = 0.14f))
                                .border(1.5.dp, Color(0xFF21C063).copy(alpha = 0.38f), CircleShape)
                        )
                        InitialsAvatar(
                            name = incomingName,
                            colorHex = if (isVideo) "#008069" else "#1DAA61",
                            size = 136.dp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFEA4335),
                                modifier = Modifier.size(68.dp)
                            ) {
                                IconButton(
                                    onClick = { vm.respondCallSignal(incoming, "reject") },
                                    modifier = Modifier.testTag("incoming_call_decline_button")
                                ) {
                                    Icon(Icons.Rounded.CallEnd, contentDescription = if (isAr) "رفض" else "Decline", tint = Color.White, modifier = Modifier.size(30.dp))
                                }
                            }
                            Text(if (isAr) "رفض" else "Decline", color = Color(0xFFE9EDEF), style = MaterialTheme.typography.labelLarge)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF21C063),
                                modifier = Modifier.size(68.dp)
                            ) {
                                IconButton(
                                    onClick = { vm.respondCallSignal(incoming, "accept") },
                                    modifier = Modifier.testTag("incoming_call_accept_button")
                                ) {
                                    Icon(
                                        imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.Call,
                                        contentDescription = if (isAr) "قبول" else "Accept",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Text(if (isAr) "قبول" else "Accept", color = Color(0xFFE9EDEF), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    // Full-screen Active Call Overlay
    activeCall?.let { call ->
        ActiveCallOverlay(
            call = call,
            isAr = isAr,
            onEndCall = { vm.endActiveCall() }
        )
        return
    }

    // True edge-to-edge full-screen Status Viewer Overlay (above Scaffold, bars, and FABs)
    if (viewerStatusIndex in viewerStatuses.indices) {
        StatusViewerDialog(
            statuses = viewerStatuses,
            currentIndex = viewerStatusIndex,
            currentUserId = currentUserId,
            directory = publicDirectory,
            onIndexChange = { viewerStatusIndex = it },
            onDismiss = {
                viewerStatusIndex = -1
                viewerStatuses = emptyList()
            },
            onViewStatus = { status, react -> vm.markStatusViewed(status, react) },
            onDeleteStatus = { id ->
                vm.deleteStatus(id)
                val updated = viewerStatuses.filterNot { it.id == id }
                viewerStatuses = updated
                if (updated.isEmpty()) viewerStatusIndex = -1
                else viewerStatusIndex = viewerStatusIndex.coerceAtMost(updated.lastIndex)
            },
            onReplyToStatus = { status, replyBody ->
                val existingDm = allConversations.firstOrNull {
                    it.conversationType == "direct" && status.authorUid in it.memberUids
                }
                val preview = "📌 ${status.caption.take(50)}"
                if (existingDm != null) {
                    vm.sendMessage(existingDm, replyBody, "text", replyToPreview = preview)
                } else {
                    vm.createConversation(
                        title = status.authorName,
                        type = "direct",
                        peerUid = status.authorUid,
                        description = "",
                        colorHex = status.bgColorHex
                    ) { newId ->
                        val created = allConversations.firstOrNull { it.id == newId }
                            ?: com.example.data.Conversation(
                                id = newId,
                                title = status.authorName,
                                conversationType = "direct",
                                memberUids = listOf(currentUserId, status.authorUid),
                                avatarColorHex = status.bgColorHex
                            )
                        vm.sendMessage(created, replyBody, "text", replyToPreview = preview)
                        vm.openConversation(newId)
                    }
                }
            }
        )
        return
    }

    if (showAiScreen) {
        BackHandler { showAiScreen = false }
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    navigationIcon = {
                        IconButton(onClick = { showAiScreen = false }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                        }
                    },
                    title = {
                        Column {
                            Text(if (isAr) "مساعد ديجيتال شات الذكي" else "Digital Chat AI", fontWeight = FontWeight.Bold)
                            Text(
                                if (isAr) "محادثة، صور، ترجمة ومكالمة صوتية" else "Chat, images, rewrite & voice",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                GeminiAiScreen(
                    geminiRepo = geminiRepo,
                    conversations = allConversations,
                    onSendTextToChat = { conv, text ->
                        vm.sendMessage(conv, "✨ Gemini AI:\n$text", "text")
                        showAiScreen = false
                        currentTab = HomeTab.CHATS
                        vm.openConversation(conv.id)
                    },
                    onSendImageToChat = { conv, bmp, caption ->
                        val bytes = geminiRepo.bitmapToJpegBytes(bmp)
                        vm.uploadAndSendMedia(
                            conversation = conv,
                            bytes = bytes,
                            fileName = "gemini_${System.currentTimeMillis()}.jpg",
                            mimeType = "image/jpeg",
                            kind = "image",
                            caption = caption
                        )
                        showAiScreen = false
                        currentTab = HomeTab.CHATS
                        vm.openConversation(conv.id)
                    }
                )
            }
        }
        return
    }

    if (showSettings) {
        BackHandler { showSettings = false }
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
                    streamConnected = streamConnected,
                    profileState = profileState,
                    blockedUsers = blockedUsers,
                    devices = devices,
                    myReports = myReports,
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
                    onOpenReportDialog = {
                        pendingReport = PendingReport("user", "general_issue", strings.appName, null)
                    },
                    onSignOut = onSignedOut,
                    appLockPinHash = appLockPinHash,
                    onSaveAppLockPinHash = { hash -> shellScope.launch { prefs.setAppLockPinHash(hash) } },
                    onCreateLinkChallenge = { vm.createLinkChallenge() },
                    onApproveLinkCode = { code -> vm.approveLinkCode(code) },
                    onExportDataJson = { vm.exportMyDataJson() },
                    onDeleteAccount = { pw -> vm.deleteMyAccount(pw) },
                    aiEnabled = aiEnabled,
                    onToggleAiEnabled = { enabled -> shellScope.launch { prefs.setAiEnabled(enabled) } },
                    keepChatsArchived = keepChatsArchived,
                    onToggleKeepChatsArchived = { keep -> shellScope.launch { prefs.setKeepChatsArchived(keep) } },
                    chatFontScale = chatFontScale,
                    onSetChatFontScale = { scale -> shellScope.launch { prefs.setChatFontScale(scale) } },
                    chatWallpaperStyle = chatWallpaperStyle,
                    onSetChatWallpaperStyle = { style -> shellScope.launch { prefs.setChatWallpaperStyle(style) } },
                    enterIsSend = enterIsSend,
                    onToggleEnterIsSend = { enabled -> shellScope.launch { prefs.setEnterIsSend(enabled) } },
                    mediaAutoDownload = mediaAutoDownload,
                    onSetMediaAutoDownload = { mode -> shellScope.launch { prefs.setMediaAutoDownload(mode) } },
                    msgNotifEnabled = msgNotifEnabled,
                    groupNotifEnabled = groupNotifEnabled,
                    callNotifEnabled = callNotifEnabled,
                    notifVibrate = notifVibrate,
                    onSetMsgNotifEnabled = { v -> shellScope.launch { prefs.setMsgNotifEnabled(v) } },
                    onSetGroupNotifEnabled = { v -> shellScope.launch { prefs.setGroupNotifEnabled(v) } },
                    onSetCallNotifEnabled = { v -> shellScope.launch { prefs.setCallNotifEnabled(v) } },
                    onSetNotifVibrate = { v -> shellScope.launch { prefs.setNotifVibrate(v) } },
                    onResetNotifications = { shellScope.launch { prefs.resetNotificationSettings() } },
                    onOpenBusinessTools = { showBusinessToolsDialog = true },
                    onOpenCustomLists = { showCustomListsDialog = true },
                    onOpenStatusPrivacy = { showStatusPrivacyDialog = true },
                    onOpenBackupRestore = { showBackupRestoreDialog = true },
                    onOpenContactsDirectory = { showContactsDirectoryDialog = true },
                    onOpenBroadcastLists = { showBroadcastListsDialog = true },
                    onOpenScheduledMessages = { showScheduledMessagesDialog = true },
                    onOpenStarredHub = { showStarredHubDialog = true },
                    onOpenContactCard = { showContactCardDialog = true },
                    defaultDisappearingHours = defaultDisappearingHours,
                    onSetDefaultDisappearingHours = { hrs -> shellScope.launch { prefs.setDefaultDisappearingHours(hrs) } },
                    conversations = allConversations,
                    onOpenConversation = { conv ->
                        showSettings = false
                        vm.openConversation(conv.id)
                    },
                    statusPrivacyLabel = statusPrivacyLabel,
                    customListsCount = customLists.size,
                    catalogCount = businessCatalog.size,
                    broadcastListsCount = broadcastLists.size,
                    scheduledMessagesCount = scheduledMessages.size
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
                enterIsSend = enterIsSend,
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
                onDeleteEvent = { evId -> vm.deleteEvent(activeConversation.id, evId) },
                onFetchVoiceChat = { vm.fetchVoiceChat(activeConversation.id) },
                onVoiceChatAction = { action -> vm.voiceChatAction(activeConversation.id, action) },
                onJoinVoiceChatRoom = { roomName ->
                    vm.startLiveKitCall(activeConversation.title, "voice", roomName, "")
                },
                onSummarizeChat = {
                    val msgs = (activeMessagesState as? UiState.Success)?.data.orEmpty()
                    geminiRepo.summarizeConversation(msgs, isAr)
                },
                onOpenStickers = { showStickersDialog = true },
                chatThemeKey = perChatThemes[activeConversation.id] ?: "classic",
                onChangeChatTheme = { key ->
                    shellScope.launch { prefs.setChatTheme(activeConversation.id, key) }
                },
                chatNotificationPref = perChatNotifs[activeConversation.id]
                    ?: com.example.data.ChatNotificationPref(activeConversation.id),
                onSaveChatNotificationPref = { pref ->
                    shellScope.launch { prefs.setChatNotificationPref(pref) }
                }
            )
        }
        if (showStickersDialog) {
            StickersPickerDialog(
                api = api,
                isAr = isAr,
                onPickSticker = { payload ->
                    vm.sendMessage(activeConversation, payload, "sticker")
                },
                onDismiss = { showStickersDialog = false }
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
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tabTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (currentTab == HomeTab.CHATS) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onBackground
                                )
                                if (currentTab == HomeTab.CHATS && !streamConnected) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = if (isAr) "جارٍ الاتصال..." else "Connecting...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        },
                    actions = {
                        when (currentTab) {
                            HomeTab.CHATS -> {
                                IconButton(
                                    onClick = { showLinkedDevicesDialog = true },
                                    modifier = Modifier.testTag("home_qr_button")
                                ) {
                                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = strings.linkedDevices)
                                }
                                IconButton(
                                    onClick = { activeDialogType = QuickCreateType.STATUS },
                                    modifier = Modifier.testTag("home_camera_button")
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = strings.addStatus)
                                }
                            }
                            HomeTab.UPDATES -> {
                                IconButton(
                                    onClick = { showGlobalSearch = true },
                                    modifier = Modifier.testTag("updates_search_button")
                                ) {
                                    Icon(Icons.Outlined.Search, contentDescription = if (isAr) "بحث" else "Search")
                                }
                            }
                            HomeTab.COMMUNITIES -> {
                                IconButton(
                                    onClick = { activeDialogType = QuickCreateType.STATUS },
                                    modifier = Modifier.testTag("communities_camera_button")
                                ) {
                                    Icon(Icons.Outlined.CameraAlt, contentDescription = strings.addStatus)
                                }
                            }
                            HomeTab.CALLS -> {
                                IconButton(
                                    onClick = { showGlobalSearch = true },
                                    modifier = Modifier.testTag("calls_search_button")
                                ) {
                                    Icon(Icons.Outlined.Search, contentDescription = if (isAr) "بحث" else "Search")
                                }
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { showTopMenu = true },
                                modifier = Modifier.testTag("top_more_menu_button")
                            ) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "Menu")
                            }
                            DropdownMenu(
                                expanded = showTopMenu,
                                onDismissRequest = { showTopMenu = false }
                            ) {
                                when (currentTab) {
                                    HomeTab.CHATS -> {
                                        DropdownMenuItem(
                                            text = { Text(strings.quickNewGroup) },
                                            leadingIcon = { Icon(Icons.Outlined.Groups, null) },
                                            onClick = {
                                                showTopMenu = false
                                                activeDialogType = QuickCreateType.GROUP
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.quickNewCommunity) },
                                            leadingIcon = { Icon(Icons.Outlined.Diversity3, null) },
                                            onClick = {
                                                showTopMenu = false
                                                activeDialogType = QuickCreateType.COMMUNITY
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.quickNewChannel) },
                                            leadingIcon = { Icon(Icons.Outlined.Campaign, null) },
                                            onClick = {
                                                showTopMenu = false
                                                activeDialogType = QuickCreateType.CHANNEL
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
                                        DropdownMenuItem(
                                            text = { Text(if (isAr) "بحث شامل" else "Global Search") },
                                            leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                            onClick = {
                                                showTopMenu = false
                                                showGlobalSearch = true
                                            }
                                        )
                                    }
                                    HomeTab.UPDATES -> {
                                        DropdownMenuItem(
                                            text = { Text(strings.quickNewChannel) },
                                            leadingIcon = { Icon(Icons.Outlined.Campaign, null) },
                                            onClick = {
                                                showTopMenu = false
                                                activeDialogType = QuickCreateType.CHANNEL
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(strings.addStatus) },
                                            leadingIcon = { Icon(Icons.Outlined.CameraAlt, null) },
                                            onClick = {
                                                showTopMenu = false
                                                activeDialogType = QuickCreateType.STATUS
                                            }
                                        )
                                    }
                                    HomeTab.COMMUNITIES -> {
                                        DropdownMenuItem(
                                            text = { Text(strings.quickNewCommunity) },
                                            leadingIcon = { Icon(Icons.Outlined.Diversity3, null) },
                                            onClick = {
                                                showTopMenu = false
                                                activeDialogType = QuickCreateType.COMMUNITY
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
                                    }
                                    HomeTab.CALLS -> {
                                        DropdownMenuItem(
                                            text = { Text(if (isAr) "مكالمة جديدة" else "New Call") },
                                            leadingIcon = { Icon(Icons.Outlined.Call, null) },
                                            onClick = {
                                                showTopMenu = false
                                                showNewCallDialog = true
                                            }
                                        )
                                    }
                                }
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "جهات الاتصال" else "Contacts") },
                                    leadingIcon = { Icon(Icons.Outlined.Groups, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showContactsDirectoryDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "أدوات الأعمال والكتالوج" else "Business Tools") },
                                    leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showBusinessToolsDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "القوائم المخصصة" else "Custom Lists") },
                                    leadingIcon = { Icon(Icons.Outlined.Campaign, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showCustomListsDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "قوائم البث الجماعي" else "Broadcast Lists") },
                                    leadingIcon = { Icon(Icons.Outlined.Campaign, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showBroadcastListsDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "الرسائل المجدولة" else "Scheduled Messages") },
                                    leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showScheduledMessagesDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "المثبتة والمميزة بنجمة" else "Pinned & Starred") },
                                    leadingIcon = { Icon(Icons.Outlined.StarOutline, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showStarredHubDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "بطاقة التواصل الخاصة بي" else "My Contact Card") },
                                    leadingIcon = { Icon(Icons.Outlined.QrCodeScanner, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showContactCardDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "المثبتة والمميزة بنجمة" else "Pinned & Starred") },
                                    leadingIcon = { Icon(Icons.Outlined.StarOutline, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showStarredHubDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isAr) "بطاقة التواصل الخاصة بي" else "My Contact Card") },
                                    leadingIcon = { Icon(Icons.Outlined.QrCodeScanner, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showContactCardDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.linkedDevices) },
                                    leadingIcon = { Icon(Icons.Outlined.QrCodeScanner, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showLinkedDevicesDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(strings.tabSettings) },
                                    leadingIcon = { Icon(Icons.Outlined.Settings, null) },
                                    onClick = {
                                        showTopMenu = false
                                        showSettings = true
                                    },
                                    modifier = Modifier.testTag("nav_settings")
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
                    if (currentTab == HomeTab.CHATS && aiEnabled) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 4.dp,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showAiScreen = true }
                                .testTag("gemini_ai_shortcut_fab")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = 3.dp,
                                            brush = Brush.linearGradient(
                                                listOf(Color(0xFF00D4AA), Color(0xFF3B82F6), Color(0xFF8B5CF6))
                                            ),
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    } else if (currentTab == HomeTab.UPDATES) {
                        SmallFloatingActionButton(
                            onClick = { activeDialogType = QuickCreateType.STATUS },
                            shape = RoundedCornerShape(14.dp),
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                            modifier = Modifier.testTag("updates_text_status_fab")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = if (isAr) "حالة نصية" else "Text Status"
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
                                HomeTab.CHATS -> Icons.Rounded.AddComment
                                HomeTab.UPDATES -> Icons.Rounded.PhotoCamera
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
                    // Authentic Modern WhatsApp 2025/2026 Flat Docked Navigation Bar
                    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
                        WhatsAppHairlineDivider()
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            HomeTab.entries.forEach { tab ->
                                val label = tabLabel(tab)
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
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
                                                    Icon(
                                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                        contentDescription = label
                                                    )
                                                }
                                            }
                                            tab == HomeTab.UPDATES && hasUnseenUpdates -> {
                                                BadgedBox(badge = { Badge(containerColor = extras.unreadBadge) }) {
                                                    Icon(
                                                        imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                        contentDescription = label
                                                    )
                                                }
                                            }
                                            else -> {
                                                Icon(
                                                    imageVector = if (selected) tab.activeIcon else tab.inactiveIcon,
                                                    contentDescription = label
                                                )
                                            }
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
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
                        HomeTab.CHATS -> {
                            val activeStatusAuthors = (statusesState as? UiState.Success)?.data
                                ?.filter { it.authorUid != currentUserId && currentUserId !in it.viewerUids }
                                ?.map { it.authorUid }
                                ?.toSet()
                                .orEmpty()
                            ChatsTab(
                            conversationsState = conversationsState,
                            currentUserId = currentUserId,
                            directory = publicDirectory,
                            lockedChatIds = lockedChatIds,
                            manualUnreadIds = manualUnreadChatIds,
                            customLists = customLists,
                            chatLabels = chatLabels,
                            activeStatusAuthorUids = activeStatusAuthors,
                            aiEnabled = aiEnabled,
                            onOpenAiAssistant = { showAiScreen = true },
                            onOpenCustomListsManager = { showCustomListsDialog = true },
                            onToggleChatLabel = { chatId, labelId ->
                                val next = chatLabels.map { lbl ->
                                    if (lbl.id != labelId) lbl
                                    else lbl.copy(chatIds = if (chatId in lbl.chatIds) lbl.chatIds - chatId else lbl.chatIds + chatId)
                                }
                                shellScope.launch { prefs.saveChatLabels(next) }
                            },
                            onToggleManualUnread = { conv ->
                                val next = if (conv.id in manualUnreadChatIds) manualUnreadChatIds - conv.id else manualUnreadChatIds + conv.id
                                shellScope.launch { prefs.setManualUnreadChatIds(next) }
                            },
                            onOpenConversation = { conv ->
                                if (conv.id in manualUnreadChatIds) {
                                    shellScope.launch { prefs.setManualUnreadChatIds(manualUnreadChatIds - conv.id) }
                                }
                                vm.openConversation(conv.id)
                            },
                            onStartVoiceCall = { conv ->
                                val peer = conv.memberUids.firstOrNull { it != currentUserId }.orEmpty()
                                val room = "chat-${conv.id.takeLast(8)}"
                                if (peer.isNotBlank()) vm.startCallSignal(peer, conv.title, "voice", room)
                                vm.startLiveKitCall(conv.title, "voice", room, peer)
                            },
                            onStartVideoCall = { conv ->
                                val peer = conv.memberUids.firstOrNull { it != currentUserId }.orEmpty()
                                val room = "chat-${conv.id.takeLast(8)}"
                                if (peer.isNotBlank()) vm.startCallSignal(peer, conv.title, "video", room)
                                vm.startLiveKitCall(conv.title, "video", room, peer)
                            },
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
                            onMarkRead = { conv ->
                                if (conv.id in manualUnreadChatIds) {
                                    shellScope.launch { prefs.setManualUnreadChatIds(manualUnreadChatIds - conv.id) }
                                }
                                vm.markConversationRead(conv.id)
                            },
                            onDeleteConversation = { vm.deleteConversation(it.id) },
                            onReportConversation = {
                                pendingReport = PendingReport("group", it.id, it.title, it.lastMessageText)
                            },
                            onOpenJoinInvite = { activeDialogType = QuickCreateType.JOIN_INVITE },
                            onRetry = { vm.retryAll() }
                        )
                        }
                        HomeTab.UPDATES -> UpdatesTab(
                            statusesState = statusesState,
                            channelsState = channelsState,
                            selectedChannelId = activeChannelId,
                            channelPostsState = activeChannelPostsState,
                            currentUserId = currentUserId,
                            directory = publicDirectory,
                            onAddStatus = { activeDialogType = QuickCreateType.STATUS },
                            onCreateChannel = { activeDialogType = QuickCreateType.CHANNEL },
                            onViewStatus = { status, react -> vm.markStatusViewed(status, react) },
                            onDeleteStatus = { vm.deleteStatus(it) },
                            onReplyToStatus = { status, replyBody ->
                                val existingDm = allConversations.firstOrNull {
                                    it.conversationType == "direct" && status.authorUid in it.memberUids
                                }
                                val preview = "📌 ${status.caption.take(50)}"
                                if (existingDm != null) {
                                    vm.sendMessage(existingDm, replyBody, "text", replyToPreview = preview)
                                } else {
                                    vm.createConversation(
                                        title = status.authorName,
                                        type = "direct",
                                        peerUid = status.authorUid,
                                        description = "",
                                        colorHex = status.bgColorHex
                                    ) { newId ->
                                        val created = allConversations.firstOrNull { it.id == newId }
                                            ?: com.example.data.Conversation(
                                                id = newId,
                                                title = status.authorName,
                                                conversationType = "direct",
                                                memberUids = listOf(currentUserId, status.authorUid),
                                                avatarColorHex = status.bgColorHex
                                            )
                                        vm.sendMessage(created, replyBody, "text", replyToPreview = preview)
                                        vm.openConversation(newId)
                                    }
                                }
                            },
                            onOpenChannel = { vm.openChannel(it) },
                            onToggleFollow = { vm.toggleFollowChannel(it) },
                            onPublishPost = { chId, body -> vm.publishChannelPost(chId, body) },
                            onReactPost = { chId, postId -> vm.reactToChannelPost(chId, postId) },
                            onDeletePost = { chId, postId -> vm.deleteChannelPost(chId, postId) },
                            onReportChannel = {
                                pendingReport = PendingReport("channel", it.id, it.name, it.description)
                            },
                            onLoadChannelStats = { chId -> vm.fetchChannelStats(chId) },
                            onTogglePinPost = { chId, postId, pinned -> vm.togglePinChannelPost(chId, postId, pinned) },
                            onOpenStatusViewer = { list, idx ->
                                viewerStatuses = list
                                viewerStatusIndex = idx
                            },
                            statusPrivacyLabel = statusPrivacyLabel,
                            onOpenStatusPrivacy = { showStatusPrivacyDialog = true }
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
                            onOpenNewCallDialog = { showNewCallDialog = true },
                            serverApi = api,
                            favoriteUids = callFavoriteUids,
                            onToggleFavoriteUid = { uid ->
                                val next = if (uid in callFavoriteUids) callFavoriteUids - uid else callFavoriteUids + uid
                                shellScope.launch { prefs.setCallFavoriteUids(next) }
                            }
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
            onGenerateAiCaption = { mood ->
                geminiRepo.generateStatusCaption(mood, isAr).map { it.text to it.colorHex }
            },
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

    if (showLinkedDevicesDialog) {
        LinkedDevicesDialog(
            devices = devices,
            isAr = isAr,
            onCreateChallenge = { vm.createLinkChallenge() },
            onApproveCode = { code -> vm.approveLinkCode(code) },
            onAddManualDevice = { vm.linkNewDevice(it) },
            onRevokeDevice = { vm.revokeDevice(it) },
            onDismiss = { showLinkedDevicesDialog = false }
        )
    }

    if (showLockedFolderDialog) {
        val lockedList = allConversations.filter { it.id in lockedChatIds }
        AlertDialog(
            onDismissRequest = { showLockedFolderDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (isAr) "المحادثات المقفلة (${lockedList.size})" else "Locked Chats (${lockedList.size})", fontWeight = FontWeight.Bold) },
            text = {
                if (lockedList.isEmpty()) {
                    Text(if (isAr) "لا توجد محادثات مقفلة." else "No locked chats.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Column {
                        lockedList.forEachIndexed { idx, c ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                InitialsAvatar(name = c.title, colorHex = c.avatarColorHex, size = 40.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(c.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    if (c.lastMessageText.isNotBlank()) {
                                        Text(c.lastMessageText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                                TextButton(onClick = {
                                    showLockedFolderDialog = false
                                    vm.openConversation(c.id)
                                }) { Text(if (isAr) "فتح" else "Open") }
                                TextButton(onClick = {
                                    shellScope.launch { prefs.setLockedChatIds(lockedChatIds - c.id) }
                                }) { Text(if (isAr) "فك" else "Unlock", color = MaterialTheme.colorScheme.error) }
                            }
                            if (idx < lockedList.lastIndex) WhatsAppHairlineDivider(startIndent = 50.dp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    onClick = { showLockedFolderDialog = false }
                ) { Text(strings.close) }
            }
        )
    }

    if (showCustomListsDialog) {
        CustomListsManagerDialog(
            lists = customLists,
            conversations = allConversations,
            isAr = isAr,
            onSaveLists = { next -> shellScope.launch { prefs.saveCustomLists(next) } },
            onDismiss = { showCustomListsDialog = false }
        )
    }

    if (showBusinessToolsDialog) {
        BusinessToolsDialog(
            profile = businessProfile,
            catalog = businessCatalog,
            automation = businessAutomation,
            labels = chatLabels,
            isAr = isAr,
            onSaveProfile = { next -> shellScope.launch { prefs.saveBusinessProfile(next) } },
            onSaveCatalog = { next -> shellScope.launch { prefs.saveBusinessCatalog(next) } },
            onSaveAutomation = { next -> shellScope.launch { prefs.saveBusinessAutomation(next) } },
            onSaveLabels = { next -> shellScope.launch { prefs.saveChatLabels(next) } },
            onShareCatalogItem = { cardText ->
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, cardText)
                }
                runCatching { context.startActivity(Intent.createChooser(share, if (isAr) "مشاركة المنتج" else "Share product")) }
            },
            onDismiss = { showBusinessToolsDialog = false }
        )
    }

    if (showBackupRestoreDialog) {
        BackupRestoreDialog(
            isAr = isAr,
            onExportJson = { prefs.exportLocalBackupJson() },
            onRestoreJson = { raw -> prefs.restoreLocalBackupJson(raw) },
            onDismiss = { showBackupRestoreDialog = false }
        )
    }

    if (showContactsDirectoryDialog) {
        ContactsDirectoryDialog(
            directory = publicDirectory,
            favoriteUids = callFavoriteUids,
            isAr = isAr,
            onToggleFavorite = { uid ->
                val next = if (uid in callFavoriteUids) callFavoriteUids - uid else callFavoriteUids + uid
                shellScope.launch { prefs.setCallFavoriteUids(next) }
            },
            onStartChat = { person ->
                val existing = allConversations.firstOrNull {
                    it.conversationType == "direct" && person.userId in it.memberUids
                }
                if (existing != null) {
                    currentTab = HomeTab.CHATS
                    vm.openConversation(existing.id)
                } else {
                    vm.createConversation(
                        title = person.displayName,
                        type = "direct",
                        peerUid = person.userId,
                        description = person.bio,
                        colorHex = person.avatarColorHex
                    ) { newId ->
                        currentTab = HomeTab.CHATS
                        vm.openConversation(newId)
                    }
                }
            },
            onStartVoiceCall = { person ->
                vm.startLiveKitCall(person.displayName, "voice", "", person.userId)
            },
            onStartVideoCall = { person ->
                vm.startLiveKitCall(person.displayName, "video", "", person.userId)
            },
            onDismiss = { showContactsDirectoryDialog = false }
        )
    }

    if (showStatusPrivacyDialog) {
        StatusPrivacyDialog(
            current = statusPrivacy,
            directory = publicDirectory,
            isAr = isAr,
            onSave = { next -> shellScope.launch { prefs.saveStatusPrivacy(next) } },
            onDismiss = { showStatusPrivacyDialog = false }
        )
    }

    if (showBroadcastListsDialog) {
        BroadcastListsDialog(
            lists = broadcastLists,
            directory = publicDirectory,
            isAr = isAr,
            onSaveLists = { next -> shellScope.launch { prefs.saveBroadcastLists(next) } },
            onSendBroadcast = { list, body ->
                var sentCount = 0
                list.recipientUids.forEach { uid ->
                    val existing = allConversations.firstOrNull {
                        it.conversationType == "direct" && uid in it.memberUids
                    }
                    if (existing != null) {
                        vm.sendMessage(existing, body, "text")
                        sentCount++
                    } else {
                        val person = publicDirectory.firstOrNull { it.userId == uid }
                        if (person != null) {
                            vm.createConversation(
                                title = person.displayName,
                                type = "direct",
                                peerUid = person.userId,
                                description = person.bio,
                                colorHex = person.avatarColorHex
                            ) { newId ->
                                val created = (vm.conversations.value as? UiState.Success)?.data?.firstOrNull { it.id == newId }
                                if (created != null) {
                                    vm.sendMessage(created, body, "text")
                                }
                            }
                            sentCount++
                        }
                    }
                }
                Toast.makeText(
                    context,
                    if (isAr) "تم إرسال البث إلى $sentCount مستلم" else "Broadcast sent to $sentCount recipients",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = { showBroadcastListsDialog = false }
        )
    }

    if (showScheduledMessagesDialog) {
        ScheduledMessagesDialog(
            items = scheduledMessages,
            conversations = allConversations,
            isAr = isAr,
            onSaveItems = { next -> shellScope.launch { prefs.saveScheduledMessages(next) } },
            onSendNow = { item ->
                val target = allConversations.firstOrNull { it.id == item.conversationId }
                if (target != null) {
                    vm.sendMessage(target, item.body, "text")
                    shellScope.launch {
                        prefs.saveScheduledMessages(scheduledMessages.filterNot { it.id == item.id })
                    }
                    Toast.makeText(context, if (isAr) "تم إرسال الرسالة المجدولة" else "Scheduled message sent", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showScheduledMessagesDialog = false }
        )
    }

    if (showStarredHubDialog) {
        PinnedAndStarredHubDialog(
            conversations = allConversations,
            activeChatMessages = (activeMessagesState as? UiState.Success)?.data.orEmpty(),
            currentUserId = currentUserId,
            isAr = isAr,
            onOpenConversation = { conv ->
                showSettings = false
                vm.openConversation(conv.id)
            },
            onDismiss = { showStarredHubDialog = false }
        )
    }

    if (showContactCardDialog) {
        MyContactCardDialog(
            appName = strings.appName,
            profile = (profileState as? UiState.Success)?.data,
            isAr = isAr,
            onDismiss = { showContactCardDialog = false }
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
