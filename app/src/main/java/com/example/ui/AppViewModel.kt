package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.IceServerConfig
import com.example.core.WebRtcCallManager
import com.example.core.WebRtcCallUiState
import com.example.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class AppUiState(
    val initializing: Boolean = true,
    val session: LocalSession = LocalSession(),
    val user: UserProfile? = null,
    val restriction: AccountRestriction? = null,
    val latestAppeal: AppealItem? = null,
    val providers: ServerProviders = ServerProviders(),
    val connected: Boolean = false,
    val loading: Boolean = false,
    val authError: String = "",
    val twoFactorPrompt: Boolean = false,
    val twoFactorHint: String = "",
    val notice: UiNotice? = null,

    // Main data
    val chats: List<ChatItem> = emptyList(),
    val customLists: List<CustomList> = emptyList(),
    val activeFilter: String = "all",
    val directoryUsers: List<UserProfile> = emptyList(),
    val activeChatId: String? = null,
    val messagesByChat: Map<String, List<MessageItem>> = emptyMap(),
    val typingByChat: Map<String, String> = emptyMap(),
    val statuses: List<StatusItem> = emptyList(),
    val communities: List<CommunityItem> = emptyList(),
    val channels: List<ChannelItem> = emptyList(),
    val channelPosts: Map<String, List<ChannelPost>> = emptyMap(),
    val calls: List<CallItem> = emptyList(),
    val broadcasts: List<BroadcastListItem> = emptyList(),
    val activeCall: CallItem? = null,
    val incomingCall: CallItem? = null,
    val livekitInfo: String = "",
    val stickerPacks: List<StickerPack> = emptyList(),
    val starredMessages: List<MessageItem> = emptyList(),
    val sessions: List<DeviceSession> = emptyList(),
    val scheduledItems: List<ScheduledItem> = emptyList(),
    val blockedIds: List<String> = emptyList(),
    val lastCallLink: String = "",
    val searchResults: List<MessageItem> = emptyList(),
    val searchChats: List<ChatItem> = emptyList(),
    val searchUsers: List<UserProfile> = emptyList(),
    val searchChannels: List<ChannelItem> = emptyList(),

    // New v3.1 state: Vault, Group Invites, Business Tools, Mesh/LiveKit hint
    val vaultUnlocked: Boolean = false,
    val lastInvitePreview: GroupInvitePreview? = null,
    val businessProfile: BusinessProfile = BusinessProfile(),
    val quickReplies: List<QuickReplyItem> = emptyList(),
    val catalogItems: List<CatalogItem> = emptyList(),
    val meshSuggestLiveKit: Boolean = false
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SessionStore(app.applicationContext)
    val api = ApiClient()

    private var cachedIceServers: List<IceServerConfig> = emptyList()

    val webRtcManager = WebRtcCallManager(app.applicationContext) { callId, action, targetUserId, payload ->
        sendWebRtcSignal(callId, action, targetUserId, payload)
    }
    val webRtcState: StateFlow<WebRtcCallUiState> = webRtcManager.state

    private val _state = MutableStateFlow(AppUiState())
    val state: StateFlow<AppUiState> = _state.asStateFlow()

    override fun onCleared() {
        super.onCleared()
        webRtcManager.release()
    }

    init {
        viewModelScope.launch {
            val saved = store.sessionFlow.first()
            _state.update { it.copy(session = saved) }
            fetchHealthAndProviders(saved.serverUrl)
            if (saved.token.isNotBlank()) {
                bootstrapSession(saved.serverUrl, saved.token)
            } else {
                _state.update { it.copy(initializing = false) }
            }
            store.sessionFlow.collect { s ->
                _state.update { it.copy(session = s) }
            }
        }
    }

    fun absoluteUrl(path: String): String = api.absoluteMediaUrl(_state.value.session.serverUrl, path)

    fun showNotice(text: String, undoLabel: String? = null, onUndo: (() -> Unit)? = null) {
        _state.update { it.copy(notice = UiNotice.Info(text, undoLabel, onUndo)) }
    }

    fun dismissNotice() {
        _state.update { it.copy(notice = null) }
    }

    fun clearAuthError() {
        _state.update { it.copy(authError = "") }
    }

    fun saveServerUrl(url: String) {
        val clean = url.trim().trimEnd('/')
        if (clean.isBlank()) return
        viewModelScope.launch {
            store.saveServerUrl(clean)
            fetchHealthAndProviders(clean)
            showNotice("تم تحديث عنوان الخادم.")
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { store.saveThemeMode(mode) }
    }

    fun setThemePreset(preset: String) {
        viewModelScope.launch { store.saveThemePreset(preset) }
    }

    fun setBubbleColor(colorId: String) {
        viewModelScope.launch { store.saveBubbleColor(colorId) }
    }

    fun setChatWallpaper(wallpaperId: String) {
        viewModelScope.launch { store.saveChatWallpaper(wallpaperId) }
    }

    fun setWallpaperOpacity(opacity: Float) {
        viewModelScope.launch { store.saveWallpaperOpacity(opacity) }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch { store.saveLanguage(lang) }
    }

    fun setAppLockPin(pin: String) {
        viewModelScope.launch {
            store.saveAppLockPin(pin)
            showNotice(if (pin.isEmpty()) "تم إيقاف قفل التطبيق." else "تم تفعيل قفل التطبيق.")
        }
    }

    fun setVaultPin(pin: String) {
        viewModelScope.launch {
            store.saveVaultPin(pin)
            _state.update { it.copy(vaultUnlocked = pin.isEmpty()) }
            showNotice(if (pin.isEmpty()) "تم إزالة رمز خزنة المحادثات." else "تم حفظ رمز خزنة المحادثات.")
        }
    }

    fun unlockVault(pin: String): Boolean {
        val saved = _state.value.session.vaultPin
        return if (saved.isEmpty() || saved == pin.trim()) {
            _state.update { it.copy(vaultUnlocked = true) }
            true
        } else {
            false
        }
    }

    fun lockVault() {
        _state.update { it.copy(vaultUnlocked = false) }
    }

    private suspend fun fetchHealthAndProviders(serverUrl: String) {
        when (val r = api.request(serverUrl, "GET", "/health")) {
            is ApiResult.Ok -> {
                val cfg = r.data.optJSONObject("config")
                _state.update {
                    it.copy(
                        connected = true,
                        providers = ServerProviders(
                            googleEnabled = r.data.optBoolean("googleAuth", false),
                            phoneOptional = cfg?.optBoolean("phoneOptional", true) ?: true,
                            aiConfigured = r.data.optBoolean("aiConfigured", false),
                            livekitConfigured = r.data.optBoolean("livekitConfigured", false),
                            webrtcSignaling = r.data.optBoolean("webrtcSignaling", true),
                            callEngine = r.data.optStr("callEngine", "webrtc_mesh"),
                            meshMaxParticipants = cfg?.optInt("meshMaxParticipants", 4) ?: 4,
                            announcementBanner = cfg?.optStr("announcementBanner").orEmpty()
                        )
                    )
                }
            }
            else -> _state.update { it.copy(connected = false) }
        }
    }

    fun handleGoogleOAuthDeepLink(token: String, restrictedCode: String = "") {
        if (token.isBlank()) {
            _state.update { it.copy(authError = "لم يكتمل تسجيل الدخول بحساب Google، حاول مجددًا.") }
            return
        }
        viewModelScope.launch {
            store.saveToken(token)
            bootstrapSession(_state.value.session.serverUrl, token)
            if (restrictedCode.isNotBlank()) {
                showNotice("تم التحقق من الحساب — الحساب مقيّد حاليًا.")
            }
        }
    }

    private suspend fun bootstrapSession(serverUrl: String, token: String) {
        when (val r = api.request(serverUrl, "GET", "/auth/me", token)) {
            is ApiResult.Ok -> {
                val user = ApiClient.parseUser(r.data.optJSONObject("user"))
                val restricted = r.data.optBoolean("restricted", false)
                val restObj = r.data.optJSONObject("restriction")
                val restriction = if (restricted && restObj != null) {
                    AccountRestriction(
                        code = restObj.optStr("code", "ACCOUNT_BANNED"),
                        status = restObj.optStr("status", "banned"),
                        reason = restObj.optStr("reason", "تم تقييد هذا الحساب."),
                        until = restObj.optLong("until", 0L)
                    )
                } else null
                val appealObj = r.data.optJSONObject("latestAppeal")
                val appeal = appealObj?.let {
                    AppealItem(
                        id = it.optStr("id"),
                        status = it.optStr("status", "pending"),
                        message = it.optStr("message"),
                        adminReply = it.optStr("adminReply"),
                        createdAt = it.optLong("createdAt", 0L)
                    )
                }
                val banner = r.data.optJSONObject("config")?.optStr("announcementBanner").orEmpty()
                _state.update {
                    it.copy(
                        initializing = false,
                        user = user,
                        restriction = restriction,
                        latestAppeal = appeal,
                        connected = true,
                        providers = it.providers.copy(announcementBanner = banner)
                    )
                }
                openRealtime(serverUrl, token)
                if (restriction == null) {
                    refreshAll()
                }
            }
            is ApiResult.Unauthorized -> {
                store.clearToken()
                _state.update { it.copy(initializing = false, user = null, restriction = null) }
            }
            else -> {
                _state.update { it.copy(initializing = false, connected = false) }
            }
        }
    }

    fun register(displayName: String, email: String, password: String, username: String, phoneOptional: String) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, authError = "") }
            val body = JSONObject().apply {
                put("displayName", displayName.trim())
                put("email", email.trim())
                put("password", password)
                put("username", username.trim())
                put("phone", phoneOptional.trim())
                put("deviceName", android.os.Build.MODEL ?: "Android")
                put("platform", "android")
            }
            when (val r = api.request(_state.value.session.serverUrl, "POST", "/auth/register", body = body)) {
                is ApiResult.Ok -> {
                    val token = r.data.optStr("token")
                    store.saveToken(token)
                    _state.update { it.copy(loading = false, user = ApiClient.parseUser(r.data.optJSONObject("user")), restriction = null) }
                    openRealtime(_state.value.session.serverUrl, token)
                    refreshAll()
                }
                is ApiResult.Err -> _state.update { it.copy(loading = false, authError = r.message) }
                else -> _state.update { it.copy(loading = false, authError = "تعذر إنشاء الحساب الآن.") }
            }
        }
    }

    fun login(identifier: String, password: String, twoFactorPin: String = "") {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, authError = "") }
            val body = JSONObject().apply {
                put("identifier", identifier.trim())
                put("password", password)
                if (twoFactorPin.isNotBlank()) put("twoFactorPin", twoFactorPin.trim())
                put("deviceName", android.os.Build.MODEL ?: "Android")
                put("platform", "android")
            }
            when (val r = api.request(_state.value.session.serverUrl, "POST", "/auth/login", body = body)) {
                is ApiResult.Ok -> {
                    val token = r.data.optStr("token")
                    store.saveToken(token)
                    val restricted = r.data.optBoolean("restricted", false)
                    val restObj = r.data.optJSONObject("restriction")
                    val restriction = if (restricted && restObj != null) {
                        AccountRestriction(
                            code = restObj.optStr("code", "ACCOUNT_BANNED"),
                            status = restObj.optStr("status", "banned"),
                            reason = restObj.optStr("reason"),
                            until = restObj.optLong("until", 0L)
                        )
                    } else null
                    _state.update {
                        it.copy(
                            loading = false,
                            twoFactorPrompt = false,
                            user = ApiClient.parseUser(r.data.optJSONObject("user")),
                            restriction = restriction
                        )
                    }
                    openRealtime(_state.value.session.serverUrl, token)
                    if (restriction == null) refreshAll()
                    else bootstrapSession(_state.value.session.serverUrl, token)
                }
                is ApiResult.Err -> {
                    if (r.code == "TWO_FACTOR_REQUIRED") {
                        _state.update { it.copy(loading = false, twoFactorPrompt = true, authError = r.message) }
                    } else {
                        _state.update { it.copy(loading = false, authError = r.message) }
                    }
                }
                else -> _state.update { it.copy(loading = false, authError = "بيانات الدخول غير صحيحة.") }
            }
        }
    }

    fun submitAppeal(message: String) {
        viewModelScope.launch {
            val s = _state.value.session
            when (val r = api.request(s.serverUrl, "POST", "/appeals", s.token, JSONObject().put("message", message))) {
                is ApiResult.Ok -> {
                    val ao = r.data.optJSONObject("appeal")
                    val item = ao?.let {
                        AppealItem(it.optStr("id"), it.optStr("status", "pending"), it.optStr("message"), it.optStr("adminReply"), it.optLong("createdAt"))
                    }
                    _state.update { it.copy(latestAppeal = item) }
                    showNotice("تم إرسال طلب المراجعة بنجاح.")
                }
                is ApiResult.Err -> showNotice(r.message)
                else -> Unit
            }
        }
    }

    fun checkRestrictionStatus() {
        val s = _state.value.session
        if (s.token.isBlank()) return
        viewModelScope.launch { bootstrapSession(s.serverUrl, s.token) }
    }

    fun logout() {
        viewModelScope.launch {
            val s = _state.value.session
            api.closeEventStream()
            webRtcManager.stopSession(sendEnd = false)
            if (s.token.isNotBlank()) {
                api.request(s.serverUrl, "POST", "/auth/logout", s.token)
            }
            store.clearToken()
            _state.update {
                AppUiState(
                    initializing = false,
                    session = s.copy(token = ""),
                    providers = it.providers
                )
            }
        }
    }

    private fun openRealtime(serverUrl: String, token: String) {
        api.openEventStream(
            serverUrl = serverUrl,
            token = token,
            onConnected = { ok -> _state.update { it.copy(connected = ok) } },
            onEvent = { event, data ->
                when (event) {
                    "message", "message_updated" -> {
                        val chatId = data.optStr("chatId")
                        val msgObj = data.optJSONObject("message") ?: return@openEventStream
                        val msg = ApiClient.parseMessage(msgObj)
                        _state.update { st ->
                            val existing = st.messagesByChat[chatId].orEmpty()
                            val updated = if (existing.any { it.id == msg.id }) {
                                existing.map { if (it.id == msg.id) msg else it }
                            } else existing + msg
                            st.copy(messagesByChat = st.messagesByChat + (chatId to updated))
                        }
                        refreshChats()
                    }
                    "typing" -> {
                        val chatId = data.optStr("chatId")
                        val typing = data.optBoolean("typing", false)
                        val name = data.optStr("name")
                        _state.update { st ->
                            val next = if (typing) st.typingByChat + (chatId to name) else st.typingByChat - chatId
                            st.copy(typingByChat = next)
                        }
                    }
                    "read_receipt" -> {
                        val chatId = data.optStr("chatId")
                        val reader = data.optStr("userId")
                        _state.update { st ->
                            val list = st.messagesByChat[chatId].orEmpty().map { m ->
                                if (reader !in m.readBy) m.copy(status = "read", readBy = m.readBy + reader) else m
                            }
                            st.copy(messagesByChat = st.messagesByChat + (chatId to list))
                        }
                    }
                    "incoming_call" -> {
                        val c = data.optJSONObject("call") ?: return@openEventStream
                        parseIceServers(data.optJSONArray("iceServers")).takeIf { it.isNotEmpty() }?.let { cachedIceServers = it }
                        _state.update { it.copy(incomingCall = parseCall(c)) }
                    }
                    "webrtc_signal" -> {
                        val cid = data.optStr("callId")
                        val act = data.optStr("action")
                        val fromId = data.optStr("fromUserId")
                        val fromName = data.optStr("fromName")
                        val payload = data.optJSONObject("payload") ?: JSONObject()
                        webRtcManager.handleSignal(cid, act, fromId, fromName, payload)
                    }
                    "call_peer_joined" -> {
                        val cid = data.optStr("callId")
                        val peerId = data.optStr("peerId")
                        val name = data.optStr("displayName", "مشارك")
                        val myId = _state.value.user?.id.orEmpty()
                        // Deterministic glare-free rule: existing peer initiates offer to newly joined peer
                        if (peerId != myId) {
                            webRtcManager.onPeerJoined(cid, peerId, name, initiateOffer = true)
                        }
                    }
                    "call_peer_left" -> {
                        val cid = data.optStr("callId")
                        val peerId = data.optStr("peerId")
                        val ended = data.optBoolean("callEnded", false)
                        webRtcManager.onPeerLeft(cid, peerId)
                        if (ended && _state.value.activeCall?.id == cid) {
                            webRtcManager.stopSession(sendEnd = false)
                            _state.update { it.copy(activeCall = null, meshSuggestLiveKit = false) }
                            refreshCalls()
                        }
                    }
                    "call_engine_switched" -> {
                        val eng = data.optStr("engine", "webrtc_mesh")
                        val isLk = eng == "livekit"
                        webRtcManager.switchEngineLabel(isLk)
                        _state.update {
                            it.copy(
                                activeCall = it.activeCall?.copy(engine = eng),
                                livekitInfo = if (isLk) "LiveKit SFU • مكالمة جماعية عالية السعة" else "WebRTC Mesh • متصل",
                                meshSuggestLiveKit = false
                            )
                        }
                    }
                    "join_request" -> {
                        val title = data.optStr("title")
                        val requester = data.optStr("requester")
                        refreshChats()
                        showNotice("طلب انضمام جديد من $requester إلى «$title»")
                    }
                    "join_request_resolved" -> {
                        val title = data.optStr("title")
                        val approved = data.optBoolean("approved", false)
                        refreshChats()
                        showNotice(if (approved) "تم قبول انضمامك إلى «$title»" else "تم رفض طلب الانضمام إلى «$title»")
                    }
                    "call_signal" -> {
                        val cid = data.optStr("callId")
                        val status = data.optStr("status")
                        if (status in listOf("ended", "reject", "busy")) {
                            if (_state.value.activeCall?.id == cid || _state.value.incomingCall?.id == cid) {
                                webRtcManager.stopSession(sendEnd = false)
                            }
                            _state.update {
                                it.copy(
                                    activeCall = if (it.activeCall?.id == cid) null else it.activeCall,
                                    incomingCall = if (it.incomingCall?.id == cid) null else it.incomingCall,
                                    meshSuggestLiveKit = false
                                )
                            }
                            refreshCalls()
                        }
                    }
                    "status_added" -> refreshStatuses()
                    "channel_post" -> {
                        val chId = data.optStr("channelId")
                        if (chId.isNotBlank()) loadChannelPosts(chId)
                    }
                    "owner_notice" -> {
                        val msg = data.optStr("message")
                        if (msg.isNotBlank()) {
                            _state.update { it.copy(providers = it.providers.copy(announcementBanner = msg)) }
                            showNotice("تنبيه الإدارة: $msg")
                        }
                    }
                    "force_logout" -> {
                        val reason = data.optStr("reason")
                        if (reason == "ACCOUNT_BANNED" || reason == "ACCOUNT_SUSPENDED") {
                            _state.update {
                                it.copy(
                                    restriction = AccountRestriction(
                                        code = reason,
                                        status = data.optStr("status", "banned"),
                                        reason = data.optStr("reason", "تم تقييد هذا الحساب من الإدارة."),
                                        until = data.optLong("until", 0L)
                                    ),
                                    activeChatId = null
                                )
                            }
                        } else {
                            logout()
                        }
                    }
                    "account_restored" -> {
                        _state.update { it.copy(restriction = null) }
                        showNotice("تمت إعادة تفعيل حسابك بنجاح!")
                        refreshAll()
                    }
                    "config_updated" -> {
                        val banner = data.optStr("announcementBanner")
                        _state.update { it.copy(providers = it.providers.copy(announcementBanner = banner)) }
                    }
                }
            }
        )
    }

    fun refreshAll() {
        refreshChats()
        refreshUsers()
        refreshStatuses()
        refreshCommunities()
        refreshChannels()
        refreshCalls()
        refreshStickers()
        refreshLists()
        refreshStarred()
        refreshSessions()
        refreshScheduled()
        refreshBroadcasts()
        refreshBlocked()
        refreshBusinessData()
    }

    fun refreshChats() = viewModelScope.launch {
        val s = _state.value.session
        when (val r = api.request(s.serverUrl, "GET", "/chats", s.token)) {
            is ApiResult.Ok -> {
                val arr = r.data.optJSONArray("chats") ?: JSONArray()
                val list = mutableListOf<ChatItem>()
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { list.add(ApiClient.parseChat(it)) }
                _state.update { it.copy(chats = list, connected = true) }
            }
            is ApiResult.Restricted -> _state.update { it.copy(restriction = r.restriction) }
            else -> Unit
        }
    }

    fun refreshUsers(query: String = "") = viewModelScope.launch {
        val s = _state.value.session
        val path = if (query.isBlank()) "/users" else "/users?q=${ApiClient.enc(query)}"
        val r = api.request(s.serverUrl, "GET", path, s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("users") ?: JSONArray()
            val list = mutableListOf<UserProfile>()
            for (i in 0 until arr.length()) ApiClient.parseUser(arr.optJSONObject(i))?.let(list::add)
            _state.update { it.copy(directoryUsers = list) }
        }
    }

    fun setFilter(filter: String) {
        _state.update { it.copy(activeFilter = filter) }
    }

    fun openChat(chatId: String) {
        _state.update { it.copy(activeChatId = chatId) }
        loadMessages(chatId)
        viewModelScope.launch {
            val s = _state.value.session
            api.request(s.serverUrl, "POST", "/chats/$chatId/read", s.token)
            refreshChats()
        }
    }

    fun closeChat() {
        _state.update { it.copy(activeChatId = null) }
    }

    fun startDirectChat(peerId: String, onReady: (String) -> Unit) = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "POST", "/chats/direct", s.token, JSONObject().put("peerId", peerId))
        if (r is ApiResult.Ok) {
            val chat = r.data.optJSONObject("chat")?.let(ApiClient::parseChat) ?: return@launch
            refreshChats()
            openChat(chat.id)
            onReady(chat.id)
        } else if (r is ApiResult.Err) showNotice(r.message)
    }

    fun createGroup(title: String, desc: String, memberIds: List<String>, onReady: (String) -> Unit) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().apply {
            put("title", title)
            put("description", desc)
            put("memberIds", JSONArray(memberIds))
        }
        when (val r = api.request(s.serverUrl, "POST", "/chats/group", s.token, body)) {
            is ApiResult.Ok -> {
                val chat = r.data.optJSONObject("chat")?.let(ApiClient::parseChat) ?: return@launch
                refreshChats()
                openChat(chat.id)
                onReady(chat.id)
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun updateChatOption(chatId: String, key: String, value: Any) {
        viewModelScope.launch {
            val s = _state.value.session
            val body = JSONObject().put(key, value)
            when (val r = api.request(s.serverUrl, "PATCH", "/chats/$chatId", s.token, body)) {
                is ApiResult.Ok -> {
                    refreshChats()
                    if (key == "archived" && value == true) {
                        showNotice("تمت أرشفة المحادثة", "تراجع") { updateChatOption(chatId, "archived", false) }
                    }
                }
                is ApiResult.Err -> showNotice(r.message)
                else -> Unit
            }
        }
    }

    fun loadMessages(chatId: String) = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "GET", "/chats/$chatId/messages?limit=120", s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("messages") ?: JSONArray()
            val list = mutableListOf<MessageItem>()
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { list.add(ApiClient.parseMessage(it)) }
            _state.update { it.copy(messagesByChat = it.messagesByChat + (chatId to list)) }
        }
    }

    fun sendMessage(
        chatId: String,
        text: String,
        type: String = "text",
        mediaUrl: String = "",
        caption: String = "",
        replyTo: ReplyPreview? = null,
        viewOnce: Boolean = false,
        sendAt: Long? = null,
        durationSec: Int = 0
    ) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().apply {
            put("type", type)
            put("text", text)
            if (mediaUrl.isNotBlank()) put("mediaUrl", mediaUrl)
            if (caption.isNotBlank()) put("caption", caption)
            if (viewOnce) put("viewOnce", true)
            if (durationSec > 0) put("durationSec", durationSec)
            if (sendAt != null) put("sendAt", sendAt)
            if (replyTo != null) {
                put("replyTo", JSONObject().apply {
                    put("id", replyTo.id)
                    put("senderName", replyTo.senderName)
                    put("text", replyTo.text)
                })
            }
        }
        when (val r = api.request(s.serverUrl, "POST", "/chats/$chatId/messages", s.token, body)) {
            is ApiResult.Ok -> {
                if (sendAt != null) {
                    showNotice("تمت جدولة الرسالة بنجاح!")
                    refreshScheduled()
                } else {
                    r.data.optJSONObject("message")?.let { mo ->
                        val msg = ApiClient.parseMessage(mo)
                        _state.update { st ->
                            val cur = st.messagesByChat[chatId].orEmpty()
                            if (cur.any { it.id == msg.id }) st
                            else st.copy(messagesByChat = st.messagesByChat + (chatId to (cur + msg)))
                        }
                    }
                    refreshChats()
                }
            }
            is ApiResult.Restricted -> _state.update { it.copy(restriction = r.restriction) }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun sendTyping(chatId: String, typing: Boolean) = viewModelScope.launch {
        val s = _state.value.session
        api.request(s.serverUrl, "POST", "/chats/$chatId/typing", s.token, JSONObject().put("typing", typing))
    }

    fun reactToMessage(messageId: String, emoji: String) = viewModelScope.launch {
        val s = _state.value.session
        api.request(s.serverUrl, "POST", "/messages/$messageId/react", s.token, JSONObject().put("emoji", emoji))
    }

    fun messageAction(messageId: String, action: String, durationMs: Long = 0L) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("action", action)
        if (durationMs > 0L) body.put("durationMs", durationMs)
        when (api.request(s.serverUrl, "POST", "/messages/$messageId/action", s.token, body)) {
            is ApiResult.Ok -> {
                if (action == "star") refreshStarred()
                showNotice(
                    when (action) {
                        "pin" -> "تم تحديث تثبيت الرسالة"
                        "star" -> "تم تحديث النجمة"
                        "keep" -> "تم الاحتفاظ بالرسالة"
                        else -> "تم التحديث"
                    }
                )
            }
            else -> Unit
        }
    }

    fun editMessage(messageId: String, newText: String) = viewModelScope.launch {
        val s = _state.value.session
        when (val r = api.request(s.serverUrl, "PATCH", "/messages/$messageId", s.token, JSONObject().put("text", newText))) {
            is ApiResult.Ok -> showNotice("تم تعديل الرسالة")
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun deleteMessage(chatId: String, messageId: String, forEveryone: Boolean) = viewModelScope.launch {
        val s = _state.value.session
        when (val r = api.request(s.serverUrl, "DELETE", "/messages/$messageId?everyone=$forEveryone", s.token)) {
            is ApiResult.Ok -> {
                loadMessages(chatId)
                showNotice(if (forEveryone) "تم الحذف للجميع" else "تم الحذف لديك")
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun createPoll(chatId: String, question: String, options: List<String>, multi: Boolean, anon: Boolean) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().apply {
            put("question", question)
            put("options", JSONArray(options))
            put("allowMultiple", multi)
            put("anonymous", anon)
        }
        if (api.request(s.serverUrl, "POST", "/chats/$chatId/polls", s.token, body) is ApiResult.Ok) {
            showNotice("تم نشر الاستطلاع")
        }
    }

    fun votePoll(pollId: String, optionId: String) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("optionIds", JSONArray(listOf(optionId)))
        api.request(s.serverUrl, "POST", "/polls/$pollId/vote", s.token, body)
    }

    fun createEvent(chatId: String, title: String, location: String, description: String) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().apply {
            put("title", title)
            put("location", location)
            put("description", description)
            put("startsAt", System.currentTimeMillis() + 86400_000L)
        }
        if (api.request(s.serverUrl, "POST", "/chats/$chatId/events", s.token, body) is ApiResult.Ok) {
            showNotice("تم إنشاء الحدث")
        }
    }

    fun rsvpEvent(eventId: String, status: String) = viewModelScope.launch {
        val s = _state.value.session
        api.request(s.serverUrl, "POST", "/events/$eventId/rsvp", s.token, JSONObject().put("status", status))
    }

    fun manageGroupMember(chatId: String, userId: String, action: String, tag: String = "") = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("userId", userId).put("action", action).put("tag", tag)
        when (val r = api.request(s.serverUrl, "POST", "/chats/$chatId/members", s.token, body)) {
            is ApiResult.Ok -> {
                refreshChats()
                loadMessages(chatId)
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun refreshStatuses() = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "GET", "/statuses", s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("statuses") ?: JSONArray()
            val list = mutableListOf<StatusItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    StatusItem(
                        id = o.optStr("id"),
                        userId = o.optStr("userId"),
                        userName = o.optStr("userName"),
                        type = o.optStr("type", "text"),
                        text = o.optStr("text"),
                        bgColor = o.optStr("bgColor", "#065F46"),
                        mediaUrl = o.optStr("mediaUrl"),
                        viewerIds = (0 until (o.optJSONArray("viewerIds")?.length() ?: 0)).map { o.optJSONArray("viewerIds")!!.optString(it) },
                        likedBy = (0 until (o.optJSONArray("likedBy")?.length() ?: 0)).map { o.optJSONArray("likedBy")!!.optString(it) },
                        createdAt = o.optLong("createdAt", 0L)
                    )
                )
            }
            _state.update { it.copy(statuses = list) }
        }
    }

    fun postStatus(text: String, bgColor: String = "#065F46") = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("type", "text").put("text", text).put("bgColor", bgColor)
        if (api.request(s.serverUrl, "POST", "/statuses", s.token, body) is ApiResult.Ok) {
            refreshStatuses()
            showNotice("تم نشر حالتك لمدة 24 ساعة")
        }
    }

    fun likeStatus(id: String) = viewModelScope.launch {
        val s = _state.value.session
        api.request(s.serverUrl, "POST", "/statuses/$id/like", s.token)
        refreshStatuses()
    }

    fun viewStatus(id: String) = viewModelScope.launch {
        val s = _state.value.session
        api.request(s.serverUrl, "POST", "/statuses/$id/view", s.token)
    }

    fun deleteStatus(id: String) = viewModelScope.launch {
        val s = _state.value.session
        if (api.request(s.serverUrl, "DELETE", "/statuses/$id", s.token) is ApiResult.Ok) {
            refreshStatuses()
            showNotice("تم حذف الحالة")
        }
    }

    fun refreshCommunities() = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "GET", "/communities", s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("communities") ?: JSONArray()
            val list = mutableListOf<CommunityItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    CommunityItem(
                        id = o.optStr("id"),
                        name = o.optStr("name"),
                        description = o.optStr("description"),
                        memberIds = (0 until (o.optJSONArray("memberIds")?.length() ?: 0)).map { o.optJSONArray("memberIds")!!.optString(it) },
                        groupIds = (0 until (o.optJSONArray("groupIds")?.length() ?: 0)).map { o.optJSONArray("groupIds")!!.optString(it) },
                        createdAt = o.optLong("createdAt", 0L)
                    )
                )
            }
            _state.update { it.copy(communities = list) }
        }
    }

    fun createCommunity(name: String, desc: String) = viewModelScope.launch {
        val s = _state.value.session
        if (api.request(s.serverUrl, "POST", "/communities", s.token, JSONObject().put("name", name).put("description", desc)) is ApiResult.Ok) {
            refreshCommunities()
            showNotice("تم إنشاء المجتمع بنجاح")
        }
    }

    fun refreshChannels() = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "GET", "/channels", s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("channels") ?: JSONArray()
            val list = mutableListOf<ChannelItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    ChannelItem(
                        id = o.optStr("id"),
                        name = o.optStr("name"),
                        handle = o.optStr("handle"),
                        description = o.optStr("description"),
                        verified = o.optBoolean("verified"),
                        isFollowing = o.optBoolean("isFollowing"),
                        isAdmin = o.optBoolean("isAdmin"),
                        followersCount = o.optInt("followersCount"),
                        viewsTotal = o.optInt("viewsTotal")
                    )
                )
            }
            _state.update { it.copy(channels = list) }
        }
    }

    fun createChannel(name: String, desc: String) = viewModelScope.launch {
        val s = _state.value.session
        if (api.request(s.serverUrl, "POST", "/channels", s.token, JSONObject().put("name", name).put("description", desc)) is ApiResult.Ok) {
            refreshChannels()
            showNotice("تم إنشاء القناة بنجاح")
        }
    }

    fun toggleFollowChannel(id: String) = viewModelScope.launch {
        val s = _state.value.session
        api.request(s.serverUrl, "POST", "/channels/$id/follow", s.token)
        refreshChannels()
    }

    fun loadChannelPosts(id: String) = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "GET", "/channels/$id/posts", s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("posts") ?: JSONArray()
                val list = mutableListOf<ChannelPost>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val reactObj = o.optJSONObject("reactions")
                    val reactions = mutableMapOf<String, List<String>>()
                    if (reactObj != null) {
                        val keys = reactObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val ra = reactObj.optJSONArray(k) ?: JSONArray()
                            reactions[k] = (0 until ra.length()).map { ra.optString(it) }
                        }
                    }
                    list.add(ChannelPost(o.optStr("id"), o.optStr("channelId"), o.optStr("text"), o.optInt("views"), reactions, o.optLong("createdAt")))
                }
                _state.update { it.copy(channelPosts = it.channelPosts + (id to list)) }
            }
        }

        fun reactToChannelPost(channelId: String, postId: String, emoji: String) = viewModelScope.launch {
            val s = _state.value.session
            val body = JSONObject().put("emoji", emoji)
            if (api.request(s.serverUrl, "POST", "/channels/$channelId/posts/$postId/react", s.token, body) is ApiResult.Ok) {
                loadChannelPosts(channelId)
            }
        }

        fun postToChannel(channelId: String, text: String) = viewModelScope.launch {
            val s = _state.value.session
            if (api.request(s.serverUrl, "POST", "/channels/$channelId/posts", s.token, JSONObject().put("text", text)) is ApiResult.Ok) {
                loadChannelPosts(channelId)
            }
        }

        fun refreshBroadcasts() = viewModelScope.launch {
            val s = _state.value.session
            val r = api.request(s.serverUrl, "GET", "/broadcasts", s.token)
            if (r is ApiResult.Ok) {
                val arr = r.data.optJSONArray("broadcasts") ?: JSONArray()
                val list = mutableListOf<BroadcastListItem>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val ra = o.optJSONArray("recipientIds") ?: JSONArray()
                    list.add(BroadcastListItem(o.optStr("id"), o.optStr("name"), (0 until ra.length()).map { ra.optString(it) }, o.optLong("createdAt")))
                }
                _state.update { it.copy(broadcasts = list) }
            }
        }

        fun createBroadcast(name: String, recipientIds: List<String>) = viewModelScope.launch {
            val s = _state.value.session
            val body = JSONObject().put("name", name).put("recipientIds", JSONArray(recipientIds))
            when (val r = api.request(s.serverUrl, "POST", "/broadcasts", s.token, body)) {
                is ApiResult.Ok -> {
                    refreshBroadcasts()
                    showNotice("تم إنشاء قائمة البث «$name»")
                }
                is ApiResult.Err -> showNotice(r.message)
                else -> Unit
            }
        }

        fun sendBroadcast(id: String, text: String) = viewModelScope.launch {
            val s = _state.value.session
            when (val r = api.request(s.serverUrl, "POST", "/broadcasts/$id/send", s.token, JSONObject().put("text", text))) {
                is ApiResult.Ok -> {
                    val count = r.data.optInt("sentCount", 0)
                    refreshChats()
                    showNotice("تم إرسال البث إلى $count محادثة")
                }
                is ApiResult.Err -> showNotice(r.message)
                else -> Unit
            }
        }

        fun refreshCalls() = viewModelScope.launch {
            val s = _state.value.session
            val r = api.request(s.serverUrl, "GET", "/calls", s.token)
            if (r is ApiResult.Ok) {
                val arr = r.data.optJSONArray("calls") ?: JSONArray()
                val list = mutableListOf<CallItem>()
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { list.add(parseCall(it)) }
                parseIceServers(r.data.optJSONArray("iceServers")).takeIf { it.isNotEmpty() }?.let { cachedIceServers = it }
                _state.update {
                    it.copy(
                        calls = list,
                        providers = it.providers.copy(
                            webrtcSignaling = r.data.optBoolean("webrtcSignaling", true),
                            livekitConfigured = r.data.optBoolean("livekitConfigured", it.providers.livekitConfigured)
                        )
                    )
                }
            }
        }

        private fun sendWebRtcSignal(callId: String, action: String, targetUserId: String?, payload: JSONObject) = viewModelScope.launch {
            val s = _state.value.session
            if (s.token.isBlank()) return@launch
            val body = JSONObject().put("action", action).put("payload", payload)
            if (!targetUserId.isNullOrBlank()) body.put("targetUserId", targetUserId)
            api.request(s.serverUrl, "POST", "/calls/$callId/signal", s.token, body)
        }

        fun startCall(calleeIds: List<String>, type: String, preferredEngine: String = "") = viewModelScope.launch {
            val s = _state.value.session
            val cleanIds = calleeIds.filter { it.isNotBlank() && it != _state.value.user?.id }.distinct()
            if (cleanIds.isEmpty()) {
                showNotice("اختر مستلمًا واحدًا على الأقل لبدء المكالمة")
                return@launch
            }
            val meshLimit = _state.value.providers.meshMaxParticipants
            val chosenEngine = when {
                preferredEngine.isNotBlank() -> preferredEngine
                _state.value.providers.livekitConfigured && cleanIds.size + 1 > meshLimit -> "livekit"
                else -> "webrtc_mesh"
            }
            val body = JSONObject()
                .put("type", type)
                .put("engine", chosenEngine)
                .put("calleeIds", JSONArray(cleanIds))
            when (val r = api.request(s.serverUrl, "POST", "/calls/start", s.token, body)) {
                is ApiResult.Ok -> {
                    val c = r.data.optJSONObject("call")?.let(::parseCall)
                    val engine = r.data.optStr("engine", chosenEngine)
                    val suggestLk = r.data.optBoolean("suggestLiveKit", false)
                    val servers = parseIceServers(r.data.optJSONArray("iceServers")).ifEmpty { cachedIceServers }
                    cachedIceServers = servers
                    val initialPeers = cleanIds.map { id ->
                        val name = _state.value.directoryUsers.find { it.id == id }?.displayName ?: "مشارك"
                        id to name
                    }
                    _state.update {
                        it.copy(
                            activeCall = c,
                            meshSuggestLiveKit = suggestLk,
                            livekitInfo = if (engine == "livekit") "LiveKit SFU • جارٍ الاتصال…" else "WebRTC Mesh • جارٍ الاتصال…"
                        )
                    }
                    if (c != null) {
                        webRtcManager.startSession(
                            callId = c.id,
                            isCaller = true,
                            enableVideo = (type == "video"),
                            iceServers = servers,
                            initialPeers = initialPeers,
                            engine = engine
                        )
                    }
                    refreshCalls()
                }
                is ApiResult.Err -> showNotice(r.message)
                else -> Unit
            }
        }

        fun switchCallToLiveKit(callId: String) = viewModelScope.launch {
            val s = _state.value.session
            when (val r = api.request(s.serverUrl, "POST", "/calls/$callId/switch-engine", s.token, JSONObject().put("engine", "livekit"))) {
                is ApiResult.Ok -> {
                    webRtcManager.switchEngineLabel(true)
                    _state.update {
                        it.copy(
                            activeCall = it.activeCall?.copy(engine = "livekit"),
                            livekitInfo = "LiveKit SFU • مكالمة جماعية عالية السعة",
                            meshSuggestLiveKit = false
                        )
                    }
                    showNotice("تم التبديل إلى LiveKit SFU")
                }
                is ApiResult.Err -> showNotice(r.message)
                else -> Unit
            }
        }

        fun signalCall(callId: String, action: String) = viewModelScope.launch {
            val s = _state.value.session
            val targetCall = _state.value.incomingCall?.takeIf { it.id == callId }
                ?: _state.value.activeCall?.takeIf { it.id == callId }
            if (action == "accept" && targetCall != null) {
                val r = api.request(s.serverUrl, "POST", "/calls/$callId/join", s.token, JSONObject())
                val servers = if (r is ApiResult.Ok) {
                    parseIceServers(r.data.optJSONArray("iceServers")).ifEmpty { cachedIceServers }
                } else cachedIceServers
                val engine = if (r is ApiResult.Ok) r.data.optStr("engine", targetCall.engine) else targetCall.engine
                val suggestLk = if (r is ApiResult.Ok) r.data.optBoolean("suggestLiveKit", false) else false
                val peerPairs = mutableListOf<Pair<String, String>>()
                if (r is ApiResult.Ok) {
                    r.data.optJSONArray("peers")?.let { pa ->
                        for (i in 0 until pa.length()) {
                            val po = pa.optJSONObject(i) ?: continue
                            peerPairs.add(po.optStr("id") to po.optStr("displayName", "مشارك"))
                        }
                    }
                }
                cachedIceServers = servers
                _state.update {
                    it.copy(
                        activeCall = targetCall.copy(engine = engine),
                        incomingCall = null,
                        meshSuggestLiveKit = suggestLk,
                        livekitInfo = if (engine == "livekit") "LiveKit SFU • متصل" else "WebRTC Mesh • متصل"
                    )
                }
                webRtcManager.startSession(
                    callId = targetCall.id,
                    isCaller = false,
                    enableVideo = (targetCall.type == "video"),
                    iceServers = servers,
                    initialPeers = peerPairs,
                    engine = engine
                )
            } else {
                api.request(s.serverUrl, "POST", "/calls/$callId/signal", s.token, JSONObject().put("action", action))
                if (action in listOf("end", "reject", "busy")) {
                    webRtcManager.stopSession(sendEnd = false)
                }
                _state.update {
                    it.copy(
                        activeCall = if (it.activeCall?.id == callId) null else it.activeCall,
                        incomingCall = if (it.incomingCall?.id == callId) null else it.incomingCall,
                        meshSuggestLiveKit = false
                    )
                }
            }
            refreshCalls()
        }

        fun toggleCallMic() = webRtcManager.toggleMic()
        fun toggleCallCamera() = webRtcManager.toggleCamera()
        fun switchCallCamera() = webRtcManager.switchCamera()
        fun toggleCallSpeaker() = webRtcManager.toggleSpeaker()

        fun createCallLink(type: String) = viewModelScope.launch {
            val s = _state.value.session
            val r = api.request(s.serverUrl, "POST", "/calls/links", s.token, JSONObject().put("type", type))
            if (r is ApiResult.Ok) {
                val url = r.data.optStr("url")
                _state.update { it.copy(lastCallLink = url) }
                showNotice("تم إنشاء رابط المكالمة بنجاح")
            }
        }

    fun refreshStickers() = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "GET", "/stickers", s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("packs") ?: JSONArray()
            val packs = mutableListOf<StickerPack>()
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                val sa = p.optJSONArray("stickers") ?: JSONArray()
                val items = mutableListOf<StickerItem>()
                for (j in 0 until sa.length()) {
                    val st = sa.optJSONObject(j) ?: continue
                    items.add(StickerItem(st.optStr("id"), st.optStr("label"), st.optStr("imageUrl")))
                }
                packs.add(StickerPack(p.optStr("id"), p.optStr("title"), p.optStr("coverUrl"), items))
            }
            _state.update { it.copy(stickerPacks = packs) }
        }
    }

    fun createCustomSticker(label: String, bgColor: String, onCreated: (StickerItem) -> Unit) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("label", label).put("bgColor", bgColor)
        val r = api.request(s.serverUrl, "POST", "/stickers/custom", s.token, body)
        if (r is ApiResult.Ok) {
            val o = r.data.optJSONObject("sticker") ?: return@launch
            onCreated(StickerItem(o.optStr("id"), o.optStr("label"), o.optStr("imageUrl")))
        }
    }

    fun refreshLists() = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "GET", "/lists", s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("lists") ?: JSONArray()
            val list = mutableListOf<CustomList>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val ids = (0 until (o.optJSONArray("chatIds")?.length() ?: 0)).map { o.optJSONArray("chatIds")!!.optString(it) }
                list.add(CustomList(o.optStr("id"), o.optStr("name"), ids))
            }
            _state.update { it.copy(customLists = list) }
        }
    }

    fun createCustomList(name: String, chatIds: List<String>) = viewModelScope.launch {
        val s = _state.value.session
        if (api.request(s.serverUrl, "POST", "/lists", s.token, JSONObject().put("name", name).put("chatIds", JSONArray(chatIds))) is ApiResult.Ok) {
            refreshLists()
            showNotice("تم إنشاء القائمة «$name»")
        }
    }

    fun refreshStarred() = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "GET", "/starred", s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("messages") ?: JSONArray()
            val list = mutableListOf<MessageItem>()
            for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { list.add(ApiClient.parseMessage(it)) }
            _state.update { it.copy(starredMessages = list) }
        }
    }

    fun refreshSessions() = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "GET", "/auth/sessions", s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("sessions") ?: JSONArray()
            val list = mutableListOf<DeviceSession>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(DeviceSession(o.optStr("id"), o.optStr("deviceName"), o.optStr("platform"), o.optLong("lastActiveAt"), o.optBoolean("current")))
            }
            _state.update { it.copy(sessions = list) }
        }
    }

    fun revokeSession(id: String) = viewModelScope.launch {
        val s = _state.value.session
        api.request(s.serverUrl, "DELETE", "/auth/sessions/$id", s.token)
        refreshSessions()
    }

    fun refreshScheduled() = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "GET", "/scheduled", s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("scheduled") ?: JSONArray()
            val list = mutableListOf<ScheduledItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val p = o.optJSONObject("payload")
                list.add(ScheduledItem(o.optStr("id"), o.optStr("chatId"), p?.optStr("text").orEmpty(), o.optLong("sendAt")))
            }
            _state.update { it.copy(scheduledItems = list) }
        }
    }

    fun cancelScheduled(id: String) = viewModelScope.launch {
        val s = _state.value.session
        if (api.request(s.serverUrl, "DELETE", "/scheduled/$id", s.token) is ApiResult.Ok) {
            refreshScheduled()
            showNotice("تم إلغاء الرسالة المجدولة")
        }
    }

    fun updateProfile(displayName: String, about: String, phone: String) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("displayName", displayName).put("about", about).put("phone", phone)
        when (val r = api.request(s.serverUrl, "PATCH", "/profile", s.token, body)) {
            is ApiResult.Ok -> {
                _state.update { it.copy(user = ApiClient.parseUser(r.data.optJSONObject("user"))) }
                showNotice("تم حفظ الملف الشخصي")
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun updatePrivacy(key: String, value: Any) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("privacy", JSONObject().put(key, value))
        val r = api.request(s.serverUrl, "PATCH", "/profile", s.token, body)
        if (r is ApiResult.Ok) {
            _state.update { it.copy(user = ApiClient.parseUser(r.data.optJSONObject("user"))) }
        }
    }

    fun toggle2fa(enabled: Boolean, pin: String = "", hint: String = "") = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("enabled", enabled).put("pin", pin).put("hint", hint)
        when (val r = api.request(s.serverUrl, "POST", "/auth/2fa", s.token, body)) {
            is ApiResult.Ok -> {
                bootstrapSession(s.serverUrl, s.token)
                showNotice(if (enabled) "تم تفعيل التحقق بخطوتين" else "تم تعطيل التحقق بخطوتين")
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun globalSearch(query: String) = viewModelScope.launch {
        val s = _state.value.session
        if (query.isBlank()) {
            _state.update { it.copy(searchResults = emptyList(), searchChats = emptyList(), searchUsers = emptyList(), searchChannels = emptyList()) }
            return@launch
        }
        val r = api.request(s.serverUrl, "GET", "/search?q=${ApiClient.enc(query)}", s.token)
        if (r is ApiResult.Ok) {
            val msgs = mutableListOf<MessageItem>()
            r.data.optJSONArray("messages")?.let { arr -> for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { msgs.add(ApiClient.parseMessage(it)) } }
            val users = mutableListOf<UserProfile>()
            r.data.optJSONArray("users")?.let { arr -> for (i in 0 until arr.length()) ApiClient.parseUser(arr.optJSONObject(i))?.let(users::add) }
            val chs = mutableListOf<ChannelItem>()
            r.data.optJSONArray("channels")?.let { arr ->
                for (i in 0 until arr.length()) arr.optJSONObject(i)?.let {
                    chs.add(ChannelItem(it.optStr("id"), it.optStr("name"), it.optStr("handle"), it.optStr("description")))
                }
            }
            _state.update { it.copy(searchResults = msgs, searchUsers = users, searchChannels = chs) }
        }
    }

    fun report(targetType: String, targetId: String, reason: String) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("targetType", targetType).put("targetId", targetId).put("reason", reason)
        if (api.request(s.serverUrl, "POST", "/reports", s.token, body) is ApiResult.Ok) {
            showNotice("تم إرسال البلاغ لمراجعته من الإدارة")
        }
    }

    fun refreshBlocked() = viewModelScope.launch {
        val s = _state.value.session
        val r = api.request(s.serverUrl, "GET", "/blocks", s.token)
        if (r is ApiResult.Ok) {
            val arr = r.data.optJSONArray("blockedIds") ?: JSONArray()
            _state.update { it.copy(blockedIds = (0 until arr.length()).map { idx -> arr.optString(idx) }) }
        }
    }

    fun blockUser(targetId: String) = viewModelScope.launch {
        val s = _state.value.session
        api.request(s.serverUrl, "POST", "/blocks/$targetId", s.token)
        refreshBlocked()
        showNotice("تم حظر جهة الاتصال")
    }

    fun unblockUser(targetId: String) = viewModelScope.launch {
        val s = _state.value.session
        api.request(s.serverUrl, "DELETE", "/blocks/$targetId", s.token)
        refreshBlocked()
        showNotice("تم إلغاء حظر جهة الاتصال")
    }

    fun buildChatExportText(chatId: String): String {
        val msgs = _state.value.messagesByChat[chatId].orEmpty()
        return msgs.joinToString("\n") { m ->
            "[${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(m.createdAt))}] ${m.senderName}: ${m.text.ifBlank { m.type }}"
        }
    }

    fun updateGroupPermissions(
        chatId: String,
        sendMessages: String,
        editInfo: String,
        addMembers: String,
        approvalRequired: Boolean
    ) = viewModelScope.launch {
        val s = _state.value.session
        val perms = JSONObject()
            .put("sendMessages", sendMessages)
            .put("editInfo", editInfo)
            .put("addMembers", addMembers)
            .put("approvalRequired", approvalRequired)
        val body = JSONObject().put("permissions", perms)
        when (val r = api.request(s.serverUrl, "PATCH", "/chats/$chatId", s.token, body)) {
            is ApiResult.Ok -> {
                refreshChats()
                showNotice("تم حفظ صلاحيات المجموعة")
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun resetInviteCode(chatId: String) = viewModelScope.launch {
        val s = _state.value.session
        when (val r = api.request(s.serverUrl, "POST", "/chats/$chatId/invite/reset", s.token, JSONObject())) {
            is ApiResult.Ok -> {
                refreshChats()
                showNotice("تم إعادة توليد رابط الدعوة بنجاح")
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun previewInviteCode(code: String) = viewModelScope.launch {
        val clean = code.trim().substringAfterLast("/").uppercase()
        if (clean.isBlank()) return@launch
        val s = _state.value.session
        when (val r = api.request(s.serverUrl, "GET", "/chats/invite/$clean", s.token)) {
            is ApiResult.Ok -> {
                val inv = r.data.optJSONObject("invite") ?: return@launch
                _state.update {
                    it.copy(
                        lastInvitePreview = GroupInvitePreview(
                            chatId = inv.optStr("chatId"),
                            title = inv.optStr("title"),
                            description = inv.optStr("description"),
                            membersCount = inv.optInt("membersCount", 0),
                            approvalRequired = inv.optBoolean("approvalRequired", false),
                            isMember = inv.optBoolean("isMember", false),
                            hasPendingRequest = inv.optBoolean("hasPendingRequest", false),
                            inviteCode = inv.optStr("inviteCode", clean)
                        )
                    )
                }
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun clearInvitePreview() {
        _state.update { it.copy(lastInvitePreview = null) }
    }

    fun joinGroupByInvite(code: String) = viewModelScope.launch {
        val clean = code.trim().substringAfterLast("/").uppercase()
        val s = _state.value.session
        when (val r = api.request(s.serverUrl, "POST", "/chats/invite/$clean/join", s.token, JSONObject())) {
            is ApiResult.Ok -> {
                val st = r.data.optStr("status")
                clearInvitePreview()
                refreshChats()
                if (st == "pending") {
                    showNotice("تم إرسال طلب الانضمام بانتظار موافقة المشرف")
                } else {
                    showNotice("تم الانضمام إلى المجموعة بنجاح!")
                    r.data.optJSONObject("chat")?.optStr("id")?.takeIf { it.isNotBlank() }?.let(::openChat)
                }
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun respondJoinRequest(chatId: String, userId: String, action: String) = viewModelScope.launch {
        val s = _state.value.session
        when (val r = api.request(s.serverUrl, "POST", "/chats/$chatId/join-requests/$userId", s.token, JSONObject().put("action", action))) {
            is ApiResult.Ok -> {
                refreshChats()
                loadMessages(chatId)
                showNotice(if (action == "approve") "تم قبول العضو الجديد" else "تم رفض الطلب")
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun uploadAndSendVoiceNote(
        chatId: String,
        fileName: String,
        base64: String,
        durationSec: Int,
        replyTo: ReplyPreview? = null
    ) = viewModelScope.launch {
        val s = _state.value.session
        val uploadBody = JSONObject()
            .put("fileName", fileName)
            .put("mimeType", "audio/mp4")
            .put("dataBase64", base64)
        when (val ur = api.request(s.serverUrl, "POST", "/uploads", s.token, uploadBody)) {
            is ApiResult.Ok -> {
                val url = ur.data.optStr("url")
                sendMessage(chatId, "ملاحظة صوتية (${durationSec}ث)", "audio", url, "", replyTo, false, null, durationSec)
            }
            is ApiResult.Err -> {
                // Graceful fallback if upload rejected
                sendMessage(chatId, "ملاحظة صوتية (${durationSec}ث)", "audio", "", "", replyTo, false, null, durationSec)
                showNotice("تعذّر رفع الصوت: ${ur.message}")
            }
            else -> Unit
        }
    }

    fun refreshBusinessData() = viewModelScope.launch {
        val s = _state.value.session
        if (s.token.isBlank()) return@launch
        (api.request(s.serverUrl, "GET", "/business/profile", s.token) as? ApiResult.Ok)?.let { r ->
            r.data.optJSONObject("profile")?.let { p ->
                _state.update {
                    it.copy(
                        businessProfile = BusinessProfile(
                            userId = p.optStr("userId"),
                            businessName = p.optStr("businessName"),
                            category = p.optStr("category", "خدمات عامة"),
                            description = p.optStr("description"),
                            address = p.optStr("address"),
                            website = p.optStr("website"),
                            businessHours = p.optStr("businessHours"),
                            greetingEnabled = p.optBoolean("greetingEnabled", false),
                            greetingMessage = p.optStr("greetingMessage"),
                            awayEnabled = p.optBoolean("awayEnabled", false),
                            awayMessage = p.optStr("awayMessage")
                        )
                    )
                }
            }
        }
        (api.request(s.serverUrl, "GET", "/business/quick-replies", s.token) as? ApiResult.Ok)?.let { r ->
            val arr = r.data.optJSONArray("quickReplies") ?: JSONArray()
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                QuickReplyItem(o.optStr("id"), o.optStr("shortcut"), o.optStr("message"), o.optLong("createdAt"))
            }
            _state.update { it.copy(quickReplies = list) }
        }
        (api.request(s.serverUrl, "GET", "/business/catalog", s.token) as? ApiResult.Ok)?.let { r ->
            val arr = r.data.optJSONArray("items") ?: JSONArray()
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                CatalogItem(
                    id = o.optStr("id"),
                    title = o.optStr("title"),
                    price = o.optDouble("price", 0.0),
                    currency = o.optStr("currency", "ر.س"),
                    description = o.optStr("description"),
                    category = o.optStr("category", "عام"),
                    inStock = o.optBoolean("inStock", true),
                    createdAt = o.optLong("createdAt")
                )
            }
            _state.update { it.copy(catalogItems = list) }
        }
    }

    fun saveBusinessProfile(profile: BusinessProfile) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject()
            .put("businessName", profile.businessName)
            .put("category", profile.category)
            .put("description", profile.description)
            .put("address", profile.address)
            .put("website", profile.website)
            .put("businessHours", profile.businessHours)
            .put("greetingEnabled", profile.greetingEnabled)
            .put("greetingMessage", profile.greetingMessage)
            .put("awayEnabled", profile.awayEnabled)
            .put("awayMessage", profile.awayMessage)
        when (val r = api.request(s.serverUrl, "PUT", "/business/profile", s.token, body)) {
            is ApiResult.Ok -> {
                _state.update { it.copy(businessProfile = profile) }
                showNotice("تم حفظ ملف النشاط التجاري")
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun addQuickReply(shortcut: String, message: String) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("shortcut", shortcut).put("message", message)
        when (val r = api.request(s.serverUrl, "POST", "/business/quick-replies", s.token, body)) {
            is ApiResult.Ok -> {
                refreshBusinessData()
                showNotice("تم إضافة الرد السريع /$shortcut")
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun deleteQuickReply(id: String) = viewModelScope.launch {
        val s = _state.value.session
        if (api.request(s.serverUrl, "DELETE", "/business/quick-replies/$id", s.token) is ApiResult.Ok) {
            refreshBusinessData()
        }
    }

    fun addCatalogItem(title: String, price: Double, currency: String, description: String, category: String) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject()
            .put("title", title)
            .put("price", price)
            .put("currency", currency)
            .put("description", description)
            .put("category", category)
        when (val r = api.request(s.serverUrl, "POST", "/business/catalog", s.token, body)) {
            is ApiResult.Ok -> {
                refreshBusinessData()
                showNotice("تم إضافة «$title» إلى الكتالوج")
            }
            is ApiResult.Err -> showNotice(r.message)
            else -> Unit
        }
    }

    fun deleteCatalogItem(id: String) = viewModelScope.launch {
        val s = _state.value.session
        if (api.request(s.serverUrl, "DELETE", "/business/catalog/$id", s.token) is ApiResult.Ok) {
            refreshBusinessData()
        }
    }

    fun sendCatalogProduct(chatId: String, item: CatalogItem) {
        val formatted = "🛍 ${item.title}\nالسعر: ${item.price} ${item.currency}${if (item.description.isNotBlank()) "\n${item.description}" else ""}"
        sendMessage(chatId, formatted, "product")
    }

    private fun parseIceServers(arr: JSONArray?): List<IceServerConfig> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val urls = o.optStr("urls")
            if (urls.isBlank()) null else IceServerConfig(urls, o.optStr("username"), o.optStr("credential"))
        }
    }

    private fun parseCall(o: JSONObject): CallItem = CallItem(
        id = o.optStr("id"),
        roomName = o.optStr("roomName"),
        type = o.optStr("type", "audio"),
        engine = o.optStr("engine", "webrtc_mesh"),
        callerId = o.optStr("callerId"),
        callerName = o.optStr("callerName"),
        participantIds = (0 until (o.optJSONArray("participantIds")?.length() ?: 0)).map { o.optJSONArray("participantIds")!!.optString(it) },
        activeParticipantIds = (0 until (o.optJSONArray("activeParticipantIds")?.length() ?: 0)).map { o.optJSONArray("activeParticipantIds")!!.optString(it) },
        status = o.optStr("status", "ended"),
        createdAt = o.optLong("createdAt", 0L)
    )
}
