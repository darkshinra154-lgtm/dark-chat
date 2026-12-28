package com.digitalchat.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class AdminUiState(
    val initializing: Boolean = true,
    val session: AdminSession = AdminSession(),
    val authenticated: Boolean = false,
    val ownerSetupRequired: Boolean = false,
    val loading: Boolean = false,
    val error: String = "",
    val toast: String = "",
    val stats: AdminStats = AdminStats(),
    val users: List<AdminUserRow> = emptyList(),
    val appeals: List<AdminAppealRow> = emptyList(),
    val reports: List<AdminReportRow> = emptyList(),
    val groups: List<AdminGroupRow> = emptyList(),
    val channels: List<AdminChannelRow> = emptyList(),
    val calls: List<AdminCallRow> = emptyList(),
    val audits: List<AdminAuditRow> = emptyList(),
    val analytics: AdminAnalytics = AdminAnalytics(),
    val config: AdminConfigState = AdminConfigState()
)

class AdminViewModel(app: Application) : AndroidViewModel(app) {
    private val store = AdminSessionStore(app.applicationContext)
    private val api = AdminApiClient()
    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = store.flow.first()
            _state.update { it.copy(session = saved) }
            checkProviders(saved.serverUrl)
            if (saved.token.isNotBlank()) {
                val r = api.call(saved.serverUrl, "GET", "/admin/overview", saved.token)
                if (r is AdminRes.Ok) {
                    _state.update { it.copy(initializing = false, authenticated = true) }
                    applyOverview(r.data)
                    refreshAll()
                } else {
                    store.clearAuth()
                    _state.update { it.copy(initializing = false, authenticated = false) }
                }
            } else {
                _state.update { it.copy(initializing = false) }
            }
            store.flow.collect { s -> _state.update { it.copy(session = s) } }
        }
    }

    fun clearToast() = _state.update { it.copy(toast = "") }

    fun saveServerUrl(url: String) = viewModelScope.launch {
        store.saveUrl(url)
        checkProviders(url)
        _state.update { it.copy(toast = "تم حفظ رابط الخادم") }
    }

    private suspend fun checkProviders(url: String) {
        val r = api.call(url, "GET", "/auth/providers")
        if (r is AdminRes.Ok) {
            _state.update { it.copy(ownerSetupRequired = r.data.optBoolean("ownerSetupRequired", false)) }
        }
    }

    fun loginOrSetup(email: String, password: String, isSetup: Boolean) = viewModelScope.launch {
        _state.update { it.copy(loading = true, error = "") }
        val url = _state.value.session.serverUrl
        val path = if (isSetup) "/owner/setup" else "/owner/login"
        val body = JSONObject().put("email", email.trim()).put("password", password).put("displayName", "مالك المنصة")
        when (val r = api.call(url, "POST", path, body = body)) {
            is AdminRes.Ok -> {
                val token = r.data.optString("token")
                store.saveAuth(token, email)
                _state.update { it.copy(loading = false, authenticated = true, ownerSetupRequired = false, error = "") }
                refreshAll()
            }
            is AdminRes.Err -> _state.update { it.copy(loading = false, error = r.message) }
        }
    }

    fun logout() = viewModelScope.launch {
        store.clearAuth()
        _state.update { it.copy(authenticated = false, toast = "تم تسجيل الخروج") }
    }

    fun refreshAll() = viewModelScope.launch {
        val s = _state.value.session
        if (s.token.isBlank()) return@launch
        (api.call(s.serverUrl, "GET", "/admin/overview", s.token) as? AdminRes.Ok)?.let { applyOverview(it.data) }
        (api.call(s.serverUrl, "GET", "/admin/users", s.token) as? AdminRes.Ok)?.let { r ->
            val arr = r.data.optJSONArray("users") ?: JSONArray()
            val list = (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let {
                    AdminUserRow(
                        id = it.optString("id"),
                        displayName = it.optString("displayName"),
                        email = it.optString("email"),
                        username = it.optString("username"),
                        phone = it.optString("phone"),
                        role = it.optString("role", "user"),
                        status = it.optString("status", "active"),
                        banReason = it.optString("banReason"),
                        isOnline = it.optBoolean("isOnline", false)
                    )
                }
            }
            _state.update { it.copy(users = list) }
        }
        (api.call(s.serverUrl, "GET", "/admin/appeals", s.token) as? AdminRes.Ok)?.let { r ->
            val arr = r.data.optJSONArray("appeals") ?: JSONArray()
            val list = (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let {
                    AdminAppealRow(
                        id = it.optString("id"),
                        userName = it.optString("userName"),
                        userEmail = it.optString("userEmail"),
                        message = it.optString("message"),
                        status = it.optString("status"),
                        adminReply = it.optString("adminReply")
                    )
                }
            }
            _state.update { it.copy(appeals = list) }
        }
        (api.call(s.serverUrl, "GET", "/admin/reports", s.token) as? AdminRes.Ok)?.let { r ->
            val arr = r.data.optJSONArray("reports") ?: JSONArray()
            val list = (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let {
                    AdminReportRow(
                        id = it.optString("id"),
                        reporterName = it.optString("reporterName"),
                        targetType = it.optString("targetType"),
                        targetId = it.optString("targetId"),
                        reason = it.optString("reason"),
                        status = it.optString("status")
                    )
                }
            }
            _state.update { it.copy(reports = list) }
        }
        (api.call(s.serverUrl, "GET", "/admin/groups", s.token) as? AdminRes.Ok)?.let { r ->
            val arr = r.data.optJSONArray("groups") ?: JSONArray()
            val list = (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { AdminGroupRow(it.optString("id"), it.optString("title"), it.optInt("membersCount")) }
            }
            val chArr = r.data.optJSONArray("channels") ?: JSONArray()
            val chList = (0 until chArr.length()).mapNotNull { i ->
                chArr.optJSONObject(i)?.let {
                    AdminChannelRow(
                        id = it.optString("id"),
                        name = it.optString("name"),
                        handle = it.optString("handle"),
                        followersCount = it.optJSONArray("followerIds")?.length() ?: it.optInt("followersCount", 0),
                        verified = it.optBoolean("verified", false)
                    )
                }
            }
            _state.update { it.copy(groups = list, channels = chList) }
        }
        (api.call(s.serverUrl, "GET", "/admin/calls", s.token) as? AdminRes.Ok)?.let { r ->
            val arr = r.data.optJSONArray("calls") ?: JSONArray()
            val list = (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let {
                    AdminCallRow(
                        id = it.optString("id"),
                        callerName = it.optString("callerName"),
                        type = it.optString("type", "audio"),
                        engine = it.optString("engine", "webrtc"),
                        status = it.optString("status", "ended"),
                        participantsCount = it.optJSONArray("participantIds")?.length() ?: 1,
                        createdAt = it.optLong("createdAt", 0L)
                    )
                }
            }
            _state.update { it.copy(calls = list) }
        }
        (api.call(s.serverUrl, "GET", "/admin/audit", s.token) as? AdminRes.Ok)?.let { r ->
            val arr = r.data.optJSONArray("logs") ?: JSONArray()
            val list = (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { AdminAuditRow(it.optString("id"), it.optString("action"), it.optString("summary"), it.optLong("createdAt")) }
            }
            _state.update { it.copy(audits = list) }
        }
        (api.call(s.serverUrl, "GET", "/admin/analytics", s.token) as? AdminRes.Ok)?.let { r ->
            val a = r.data.optJSONObject("analytics") ?: return@let
            val dailyArr = a.optJSONArray("dailyMessages") ?: JSONArray()
            val daily = (0 until dailyArr.length()).mapNotNull { i ->
                dailyArr.optJSONObject(i)?.let { DailyMessageBucket(it.optString("label"), it.optInt("count", 0)) }
            }
            val eng = a.optJSONObject("callsByEngine")
            val typ = a.optJSONObject("callsByType")
            val grpArr = a.optJSONArray("topGroups") ?: JSONArray()
            val topGroups = (0 until grpArr.length()).mapNotNull { i ->
                grpArr.optJSONObject(i)?.let {
                    TopGroupMetric(
                        id = it.optString("id"),
                        title = it.optString("title", "مجموعة"),
                        membersCount = it.optInt("membersCount", 0),
                        messagesCount = it.optInt("messagesCount", 0)
                    )
                }
            }
            val catArr = a.optJSONArray("reportCategories") ?: JSONArray()
            val cats = (0 until catArr.length()).mapNotNull { i ->
                catArr.optJSONObject(i)?.let {
                    ReportCategoryMetric(it.optString("category", "أخرى"), it.optInt("count", 0))
                }
            }
            _state.update {
                it.copy(
                    analytics = AdminAnalytics(
                        dailyMessages = daily,
                        callsWebRtcMesh = eng?.optInt("webrtc_mesh", 0) ?: 0,
                        callsLiveKit = eng?.optInt("livekit", 0) ?: 0,
                        callsAudio = typ?.optInt("audio", 0) ?: 0,
                        callsVideo = typ?.optInt("video", 0) ?: 0,
                        topGroups = topGroups,
                        reportCategories = cats,
                        appealResolutionRate = a.optInt("appealResolutionRate", 100),
                        totalChannels = a.optInt("totalChannels", 0),
                        verifiedChannels = a.optInt("verifiedChannels", 0),
                        totalQuickReplies = a.optInt("totalQuickReplies", 0),
                        totalCatalogItems = a.optInt("totalCatalogItems", 0),
                        businessProfilesCount = a.optInt("businessProfilesCount", 0),
                        meshMaxParticipants = a.optInt("meshMaxParticipants", 4)
                    )
                )
            }
        }
    }

    private fun applyOverview(data: JSONObject) {
        val st = data.optJSONObject("stats")
        val ig = data.optJSONObject("integrations")
        val cfg = data.optJSONObject("config")
        _state.update {
            it.copy(
                stats = AdminStats(
                    totalUsers = st?.optInt("totalUsers") ?: 0,
                    activeUsers = st?.optInt("activeUsers") ?: 0,
                    bannedUsers = st?.optInt("bannedUsers") ?: 0,
                    suspendedUsers = st?.optInt("suspendedUsers") ?: 0,
                    onlineNow = st?.optInt("onlineNow") ?: 0,
                    groupsCount = st?.optInt("groupsCount") ?: 0,
                    channelsCount = st?.optInt("channelsCount") ?: 0,
                    messagesCount = st?.optInt("messagesCount") ?: 0,
                    pendingAppeals = st?.optInt("pendingAppeals") ?: 0,
                    openReports = st?.optInt("openReports") ?: 0,
                    activeCalls = st?.optInt("activeCalls") ?: 0,
                    totalCalls = st?.optInt("totalCalls") ?: 0,
                    broadcastsCount = st?.optInt("broadcastsCount") ?: 0,
                    statusesCount = st?.optInt("statusesCount") ?: 0,
                    scheduledCount = st?.optInt("scheduledCount") ?: 0,
                    googleAuth = ig?.optBoolean("passportGoogle") ?: false,
                    geminiAi = ig?.optBoolean("geminiAi") ?: false,
                    livekit = ig?.optBoolean("livekitCalls") ?: false,
                    webrtcSignaling = ig?.optBoolean("webrtcSignaling", true) ?: true
                ),
                config = if (cfg != null) AdminConfigState(
                    maxGroupMembers = cfg.optInt("maxGroupMembers", 1024),
                    maxCallParticipants = cfg.optInt("maxCallParticipants", 32),
                    meshMaxParticipants = cfg.optInt("meshMaxParticipants", 4),
                    aiEnabled = cfg.optBoolean("aiEnabled", true),
                    callsEnabled = cfg.optBoolean("callsEnabled", true),
                    maintenanceMode = cfg.optBoolean("maintenanceMode", false),
                    announcementBanner = cfg.optString("announcementBanner")
                ) else it.config
            )
        }
    }

    fun setUserStatus(userId: String, status: String, reason: String, durationHours: Int = 0) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("status", status).put("reason", reason).put("durationHours", durationHours)
        when (val r = api.call(s.serverUrl, "POST", "/admin/users/$userId/status", s.token, body)) {
            is AdminRes.Ok -> { _state.update { it.copy(toast = "تم تحديث حالة الحساب بنجاح") }; refreshAll() }
            is AdminRes.Err -> _state.update { it.copy(toast = r.message) }
        }
    }

    fun revokeUserSessions(userId: String) = viewModelScope.launch {
        val s = _state.value.session
        api.call(s.serverUrl, "POST", "/admin/users/$userId/revoke-sessions", s.token)
        _state.update { it.copy(toast = "تم إنهاء جميع جلسات المستخدم") }
    }

    fun reviewAppeal(appealId: String, approve: Boolean, reply: String) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject().put("decision", if (approve) "approve" else "reject").put("adminReply", reply)
        when (val r = api.call(s.serverUrl, "POST", "/admin/appeals/$appealId/review", s.token, body)) {
            is AdminRes.Ok -> {
                _state.update { it.copy(toast = if (approve) "تم قبول الطلب وإعادة تفعيل الحساب" else "تم رفض طلب المراجعة") }
                refreshAll()
            }
            is AdminRes.Err -> _state.update { it.copy(toast = r.message) }
        }
    }

    fun resolveReport(id: String) = viewModelScope.launch {
        val s = _state.value.session
        api.call(s.serverUrl, "POST", "/admin/reports/$id/resolve", s.token, JSONObject().put("resolution", "تمت المراجعة"))
        refreshAll()
    }

    fun deleteGroup(id: String) = viewModelScope.launch {
        val s = _state.value.session
        api.call(s.serverUrl, "DELETE", "/admin/chats/$id", s.token)
        refreshAll()
    }

    fun toggleChannelVerified(channelId: String, verified: Boolean) = viewModelScope.launch {
        val s = _state.value.session
        when (val r = api.call(s.serverUrl, "PATCH", "/admin/channels/$channelId/verify", s.token, JSONObject().put("verified", verified))) {
            is AdminRes.Ok -> {
                _state.update { it.copy(toast = if (verified) "تم توثيق القناة" else "تم إلغاء توثيق القناة") }
                refreshAll()
            }
            is AdminRes.Err -> _state.update { it.copy(toast = r.message) }
        }
    }

    fun forceEndCall(callId: String) = viewModelScope.launch {
        val s = _state.value.session
        when (val r = api.call(s.serverUrl, "POST", "/admin/calls/$callId/end", s.token)) {
            is AdminRes.Ok -> {
                _state.update { it.copy(toast = "تم إنهاء المكالمة إداريًا") }
                refreshAll()
            }
            is AdminRes.Err -> _state.update { it.copy(toast = r.message) }
        }
    }

    fun sendBroadcastNotice(message: String) = viewModelScope.launch {
        val s = _state.value.session
        when (val r = api.call(s.serverUrl, "POST", "/admin/broadcast-notice", s.token, JSONObject().put("message", message.trim()))) {
            is AdminRes.Ok -> {
                val delivered = r.data.optInt("deliveredOnline", 0)
                _state.update {
                    it.copy(
                        config = it.config.copy(announcementBanner = message.trim()),
                        toast = "تم بث التنبيه لحظيًا ($delivered متصل)"
                    )
                }
            }
            is AdminRes.Err -> _state.update { it.copy(toast = r.message) }
        }
    }

    fun saveConfig(cfg: AdminConfigState) = viewModelScope.launch {
        val s = _state.value.session
        val body = JSONObject()
            .put("maxGroupMembers", cfg.maxGroupMembers)
            .put("maxCallParticipants", cfg.maxCallParticipants)
            .put("meshMaxParticipants", cfg.meshMaxParticipants)
            .put("aiEnabled", cfg.aiEnabled)
            .put("callsEnabled", cfg.callsEnabled)
            .put("maintenanceMode", cfg.maintenanceMode)
            .put("announcementBanner", cfg.announcementBanner)
        when (val r = api.call(s.serverUrl, "PATCH", "/admin/config", s.token, body)) {
            is AdminRes.Ok -> {
                _state.update { it.copy(config = cfg, toast = "تم حفظ إعدادات وحدود المنصة") }
                refreshAll()
            }
            is AdminRes.Err -> _state.update { it.copy(toast = r.message) }
        }
    }
}
