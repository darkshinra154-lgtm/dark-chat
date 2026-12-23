package com.digitalchat.admin.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.digitalchat.admin.data.AdminApiClient
import com.digitalchat.admin.data.AdminApiException
import com.digitalchat.admin.data.AdminChannel
import com.digitalchat.admin.data.AdminChannelPost
import com.digitalchat.admin.data.AdminChat
import com.digitalchat.admin.data.AdminGroup
import com.digitalchat.admin.data.AdminLogItem
import com.digitalchat.admin.data.AdminOverview
import com.digitalchat.admin.data.AdminPreferences
import com.digitalchat.admin.data.AdminReport
import com.digitalchat.admin.data.AdminUser
import com.digitalchat.admin.data.LiveChatSnapshot
import com.digitalchat.admin.data.OwnerSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

data class AdminUiState(
    val initializing: Boolean = true,
    val serverUrl: String = AdminPreferences.DEFAULT_SERVER_URL,
    val darkMode: Boolean = true,
    val session: OwnerSession? = null,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val refreshing: Boolean = false,
    val overview: AdminOverview = AdminOverview(),
    val users: List<AdminUser> = emptyList(),
    val chats: List<AdminChat> = emptyList(),
    val groups: List<AdminGroup> = emptyList(),
    val channels: List<AdminChannel> = emptyList(),
    val reports: List<AdminReport> = emptyList(),
    val logs: List<AdminLogItem> = emptyList(),
    val liveChat: LiveChatSnapshot? = null,
    val liveChatLoading: Boolean = false,
    val activeChannelPostsChannel: AdminChannel? = null,
    val channelPosts: List<AdminChannelPost> = emptyList(),
    val channelPostsLoading: Boolean = false,
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AdminPreferences(application.applicationContext)
    private val api = AdminApiClient()

    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    private var liveChatPollJob: Job? = null

    private val safeHandler = CoroutineExceptionHandler { _, throwable ->
        if (throwable !is CancellationException) {
            _state.update { it.copy(refreshing = false, authLoading = false, initializing = false) }
            _toast.tryEmit("حدث خطأ غير متوقع، حاول مجدداً.")
        }
    }

    init {
        viewModelScope.launch(safeHandler) {
            prefs.darkModeFlow.collect { dark ->
                _state.update { it.copy(darkMode = dark) }
            }
        }
        viewModelScope.launch(safeHandler) {
            prefs.serverUrlFlow.collect { url ->
                _state.update { it.copy(serverUrl = url) }
            }
        }
        viewModelScope.launch(safeHandler) {
            prefs.sessionFlow.collect { sess ->
                val prevToken = _state.value.session?.token
                _state.update { it.copy(initializing = false, session = sess) }
                if (sess != null && sess.token != prevToken) {
                    refreshAll()
                }
            }
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            prefs.setDarkMode(!_state.value.darkMode)
        }
    }

    fun login(serverUrl: String, email: String, password: String) {
        if (serverUrl.isBlank() || email.isBlank() || password.isBlank()) {
            _state.update { it.copy(authError = "يرجى إدخال رابط الخادم والبريد وكلمة المرور.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(authLoading = true, authError = null) }
            try {
                val session = api.loginOwner(serverUrl, email, password)
                prefs.saveSession(session)
                _state.update { it.copy(authLoading = false, authError = null, session = session) }
                _toast.tryEmit("مرحباً بك، ${session.displayName}")
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        authLoading = false,
                        authError = e.message ?: "تعذر تسجيل الدخول.",
                    )
                }
            }
        }
    }

    fun clearAuthError() {
        _state.update { it.copy(authError = null) }
    }

    fun registerOwner(serverUrl: String, displayName: String, email: String, password: String) {
        if (serverUrl.isBlank() || email.isBlank() || password.length < 6) {
            _state.update { it.copy(authError = "أدخل رابط الخادم والبريد وكلمة مرور (6 أحرف على الأقل).") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(authLoading = true, authError = null) }
            try {
                val session = api.registerOwner(serverUrl, displayName, email, password)
                prefs.saveSession(session)
                _state.update { it.copy(authLoading = false, authError = null, session = session) }
                _toast.tryEmit("تم إنشاء وتفعيل حساب المالك بنجاح!")
            } catch (e: Exception) {
                _state.update {
                    it.copy(authLoading = false, authError = e.message ?: "تعذر إنشاء حساب المالك.")
                }
            }
        }
    }

    fun sendOwnerOtp(serverUrl: String, email: String, onSent: () -> Unit) {
        if (serverUrl.isBlank() || email.isBlank()) {
            _state.update { it.copy(authError = "يرجى إدخال رابط الخادم والبريد الإلكتروني أولاً.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(authLoading = true, authError = null) }
            try {
                val msg = api.sendOwnerOtp(serverUrl, email)
                _state.update { it.copy(authLoading = false, authError = null) }
                _toast.tryEmit(msg)
                onSent()
            } catch (e: Exception) {
                _state.update {
                    it.copy(authLoading = false, authError = e.message ?: "تعذر إرسال رمز التحقق.")
                }
            }
        }
    }

    fun verifyOwnerOtp(serverUrl: String, email: String, code: String) {
        if (serverUrl.isBlank() || email.isBlank() || code.isBlank()) {
            _state.update { it.copy(authError = "يرجى إدخال البريد ورمز التحقق المكون من 6 أرقام.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(authLoading = true, authError = null) }
            try {
                val session = api.verifyOwnerOtp(serverUrl, email, code)
                prefs.saveSession(session)
                _state.update { it.copy(authLoading = false, authError = null, session = session) }
                _toast.tryEmit("مرحباً بك، ${session.displayName}")
            } catch (e: Exception) {
                _state.update {
                    it.copy(authLoading = false, authError = e.message ?: "رمز التحقق غير صحيح.")
                }
            }
        }
    }

    fun logout() {
        stopLiveChat()
        closeChannelPosts()
        viewModelScope.launch {
            val current = _state.value.session
            if (current != null) api.logout(current)
            prefs.clearSession()
            _state.update {
                AdminUiState(
                    initializing = false,
                    serverUrl = it.serverUrl,
                    darkMode = it.darkMode,
                )
            }
        }
    }

    fun refreshAll() {
        val sess = _state.value.session ?: return
        viewModelScope.launch(safeHandler) {
            _state.update { it.copy(refreshing = true) }
            try {
                val results = supervisorScope {
                    val overviewD = async { runCatching { api.fetchOverview(sess) } }
                    val usersD = async { runCatching { api.fetchUsers(sess) } }
                    val chatsD = async { runCatching { api.fetchChats(sess) } }
                    val groupsD = async { runCatching { api.fetchGroups(sess) } }
                    val channelsD = async { runCatching { api.fetchChannels(sess) } }
                    val reportsD = async { runCatching { api.fetchReports(sess) } }
                    val logsD = async { runCatching { api.fetchLogs(sess) } }
                    listOf(
                        overviewD.await(),
                        usersD.await(),
                        chatsD.await(),
                        groupsD.await(),
                        channelsD.await(),
                        reportsD.await(),
                        logsD.await(),
                    )
                }

                val firstError = results.firstNotNullOfOrNull { it.exceptionOrNull() }
                if (firstError is AdminApiException && firstError.statusCode == 401) {
                    _state.update { it.copy(refreshing = false) }
                    handleError(firstError)
                    return@launch
                }

                @Suppress("UNCHECKED_CAST")
                _state.update { prev ->
                    prev.copy(
                        refreshing = false,
                        overview = (results[0].getOrNull() as? AdminOverview) ?: prev.overview,
                        users = (results[1].getOrNull() as? List<AdminUser>) ?: prev.users,
                        chats = (results[2].getOrNull() as? List<AdminChat>) ?: prev.chats,
                        groups = (results[3].getOrNull() as? List<AdminGroup>) ?: prev.groups,
                        channels = (results[4].getOrNull() as? List<AdminChannel>) ?: prev.channels,
                        reports = (results[5].getOrNull() as? List<AdminReport>) ?: prev.reports,
                        logs = (results[6].getOrNull() as? List<AdminLogItem>) ?: prev.logs,
                    )
                }
                if (firstError != null && results.all { it.isFailure }) {
                    _toast.tryEmit(
                        (firstError as? Exception)?.message
                            ?: "تعذر التحديث الآن، تحقق من الاتصال."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(refreshing = false) }
                handleError(e)
            }
        }
    }

    private fun handleError(e: Exception) {
        if (e is AdminApiException && e.statusCode == 401) {
            _toast.tryEmit("انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً.")
            logout()
        } else {
            _toast.tryEmit(e.message ?: "حدث خطأ غير متوقع.")
        }
    }

    // ---- Users ----
    fun updateUserStatus(userId: String, status: String, reason: String) {
        val sess = _state.value.session ?: return
        viewModelScope.launch {
            try {
                api.updateUserStatus(sess, userId, status, reason)
                val label = when (status) {
                    "banned" -> "تم حظر المستخدم وإخراج جلساته فوراً."
                    "suspended" -> "تم تجميد حساب المستخدم."
                    else -> "تم تفعيل حساب المستخدم."
                }
                _toast.tryEmit(label)
                refreshAll()
                _state.value.liveChat?.conversationId?.let { refreshLiveChatOnce(it) }
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun sendDirectMessageToUser(userId: String, text: String) {
        val sess = _state.value.session ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            try {
                api.sendDirectMessageToUser(sess, userId, text)
                _toast.tryEmit("تم إرسال الرسالة المباشرة للمستخدم.")
                refreshAll()
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun deleteUser(userId: String) {
        val sess = _state.value.session ?: return
        viewModelScope.launch {
            try {
                api.deleteUser(sess, userId)
                _toast.tryEmit("تم حذف حساب المستخدم.")
                refreshAll()
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    // ---- Live Chat Viewer ----
    fun openLiveChat(chatId: String) {
        val sess = _state.value.session ?: return
        liveChatPollJob?.cancel()
        _state.update { it.copy(liveChatLoading = true, liveChat = null) }
        liveChatPollJob = viewModelScope.launch {
            try {
                val initial = api.fetchLiveChat(sess, chatId)
                _state.update { it.copy(liveChatLoading = false, liveChat = initial) }
            } catch (e: Exception) {
                _state.update { it.copy(liveChatLoading = false) }
                handleError(e)
                return@launch
            }
            while (isActive) {
                delay(2500L)
                val currentSess = _state.value.session ?: break
                runCatching { api.fetchLiveChat(currentSess, chatId) }
                    .onSuccess { snap ->
                        _state.update { it.copy(liveChat = snap) }
                    }
            }
        }
    }

    fun stopLiveChat() {
        liveChatPollJob?.cancel()
        liveChatPollJob = null
        _state.update { it.copy(liveChat = null, liveChatLoading = false) }
    }

    private fun refreshLiveChatOnce(chatId: String) {
        val sess = _state.value.session ?: return
        viewModelScope.launch {
            runCatching { api.fetchLiveChat(sess, chatId) }
                .onSuccess { snap -> _state.update { it.copy(liveChat = snap) } }
        }
    }

    fun sendMessageInActiveChat(text: String, asSystem: Boolean) {
        val sess = _state.value.session ?: return
        val chatId = _state.value.liveChat?.conversationId ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            try {
                api.sendMessageInChat(sess, chatId, text, asSystem)
                refreshLiveChatOnce(chatId)
                refreshAll()
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun deleteMessageInActiveChat(msgId: String) {
        val sess = _state.value.session ?: return
        val chatId = _state.value.liveChat?.conversationId ?: return
        viewModelScope.launch {
            try {
                api.deleteMessageInChat(sess, chatId, msgId)
                _toast.tryEmit("تم حذف الرسالة.")
                refreshLiveChatOnce(chatId)
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun deleteChat(chatId: String) {
        val sess = _state.value.session ?: return
        viewModelScope.launch {
            try {
                api.deleteChat(sess, chatId)
                if (_state.value.liveChat?.conversationId == chatId) {
                    stopLiveChat()
                }
                _toast.tryEmit("تم حذف المحادثة وجميع رسائلها.")
                refreshAll()
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    // ---- Groups ----
    fun updateGroupSettings(groupId: String, title: String?, description: String?, adminOnlyMessages: Boolean?) {
        val sess = _state.value.session ?: return
        viewModelScope.launch {
            try {
                api.updateGroup(sess, groupId, title, description, adminOnlyMessages)
                _toast.tryEmit("تم تحديث إعدادات المجموعة.")
                refreshAll()
                if (_state.value.liveChat?.conversationId == groupId) {
                    refreshLiveChatOnce(groupId)
                }
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun removeMemberFromGroup(groupId: String, memberUid: String, banUser: Boolean) {
        val sess = _state.value.session ?: return
        viewModelScope.launch {
            try {
                api.removeGroupMember(sess, groupId, memberUid, banUser)
                _toast.tryEmit(if (banUser) "تم طرد العضو وحظر حسابه." else "تمت إزالة العضو من المجموعة.")
                refreshAll()
                if (_state.value.liveChat?.conversationId == groupId) {
                    refreshLiveChatOnce(groupId)
                }
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun deleteGroup(groupId: String) {
        val sess = _state.value.session ?: return
        viewModelScope.launch {
            try {
                api.deleteGroup(sess, groupId)
                if (_state.value.liveChat?.conversationId == groupId) {
                    stopLiveChat()
                }
                _toast.tryEmit("تم حذف المجموعة.")
                refreshAll()
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    // ---- Channels ----
    fun toggleChannelVerified(channel: AdminChannel) {
        val sess = _state.value.session ?: return
        viewModelScope.launch {
            try {
                api.setChannelVerified(sess, channel.id, !channel.verifiedFlag)
                _toast.tryEmit(if (!channel.verifiedFlag) "تم توثيق القناة." else "تم إلغاء توثيق القناة.")
                refreshAll()
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun deleteChannel(channelId: String) {
        val sess = _state.value.session ?: return
        viewModelScope.launch {
            try {
                api.deleteChannel(sess, channelId)
                if (_state.value.activeChannelPostsChannel?.id == channelId) {
                    closeChannelPosts()
                }
                _toast.tryEmit("تم حذف القناة.")
                refreshAll()
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun openChannelPosts(channel: AdminChannel) {
        val sess = _state.value.session ?: return
        viewModelScope.launch {
            _state.update {
                it.copy(activeChannelPostsChannel = channel, channelPostsLoading = true, channelPosts = emptyList())
            }
            try {
                val posts = api.fetchChannelPosts(sess, channel.id)
                _state.update { it.copy(channelPostsLoading = false, channelPosts = posts) }
            } catch (e: Exception) {
                _state.update { it.copy(channelPostsLoading = false) }
                handleError(e)
            }
        }
    }

    fun closeChannelPosts() {
        _state.update { it.copy(activeChannelPostsChannel = null, channelPosts = emptyList(), channelPostsLoading = false) }
    }

    fun createChannelPost(text: String, asOfficial: Boolean) {
        val sess = _state.value.session ?: return
        val ch = _state.value.activeChannelPostsChannel ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            try {
                api.createChannelPost(sess, ch.id, text, asOfficial)
                _toast.tryEmit("تم نشر المنشور في القناة.")
                val posts = api.fetchChannelPosts(sess, ch.id)
                _state.update { it.copy(channelPosts = posts) }
                refreshAll()
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun deleteChannelPost(postId: String) {
        val sess = _state.value.session ?: return
        val ch = _state.value.activeChannelPostsChannel ?: return
        viewModelScope.launch {
            try {
                api.deleteChannelPost(sess, ch.id, postId)
                _toast.tryEmit("تم حذف المنشور.")
                val posts = api.fetchChannelPosts(sess, ch.id)
                _state.update { it.copy(channelPosts = posts) }
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    // ---- Broadcast & Reports ----
    fun sendBroadcast(target: String, text: String) {
        val sess = _state.value.session ?: return
        if (text.isBlank()) return
        viewModelScope.launch {
            try {
                val (u, c) = api.sendBroadcast(sess, target, text)
                _toast.tryEmit("تم الإرسال الجماعي ($u مستخدم، $c قناة).")
                refreshAll()
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    fun resolveReport(reportId: String, status: String, decisionNote: String) {
        val sess = _state.value.session ?: return
        viewModelScope.launch {
            try {
                api.updateReport(sess, reportId, status, decisionNote)
                _toast.tryEmit("تم تحديث حالة البلاغ.")
                refreshAll()
            } catch (e: Exception) {
                handleError(e)
            }
        }
    }

    override fun onCleared() {
        liveChatPollJob?.cancel()
        super.onCleared()
    }
}
