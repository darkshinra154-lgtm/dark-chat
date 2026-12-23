package com.digitalchat.admin.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class AdminApiException(val statusCode: Int, override val message: String) : Exception(message)

class AdminApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    private fun normalizeBaseUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed
        else "https://$trimmed"
    }

    private suspend fun execute(
        baseUrl: String,
        path: String,
        method: String = "GET",
        token: String? = null,
        body: JSONObject? = null,
    ): JSONObject = withContext(Dispatchers.IO) {
        val url = "${normalizeBaseUrl(baseUrl)}$path"
        val reqBuilder = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("ngrok-skip-browser-warning", "true")

        if (!token.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $token")
        }

        val reqBody = body?.toString()?.toRequestBody(jsonMedia)
        when (method.uppercase()) {
            "GET" -> reqBuilder.get()
            "POST" -> reqBuilder.post(reqBody ?: "{}".toRequestBody(jsonMedia))
            "PATCH" -> reqBuilder.patch(reqBody ?: "{}".toRequestBody(jsonMedia))
            "PUT" -> reqBuilder.put(reqBody ?: "{}".toRequestBody(jsonMedia))
            "DELETE" -> if (reqBody != null) reqBuilder.delete(reqBody) else reqBuilder.delete()
        }

        try {
            client.newCall(reqBuilder.build()).execute().use { res ->
                val rawText = res.body?.string().orEmpty()
                val json = runCatching {
                    if (rawText.isBlank()) JSONObject() else JSONObject(rawText)
                }.getOrElse {
                    throw AdminApiException(res.code, "تعذر قراءة رد الخادم، تحقق من رابط الخادم وحاول مجدداً.")
                }
                if (!res.isSuccessful) {
                    val errMsg = json.optString("error").ifBlank {
                        when (res.code) {
                            401 -> "انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً."
                            403 -> "ليس لديك صلاحية تنفيذ هذا الإجراء."
                            404 -> "الخادم لا يستجيب على هذا المسار، تحقق من تحديث الخادم."
                            in 500..599 -> "الخادم مشغول حالياً، حاول بعد لحظات."
                            else -> "تعذر إتمام الطلب الآن."
                        }
                    }
                    throw AdminApiException(res.code, errMsg)
                }
                json
            }
        } catch (e: AdminApiException) {
            throw e
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: IllegalArgumentException) {
            throw AdminApiException(0, "رابط الخادم غير صالح، تأكد من كتابته بشكل صحيح.")
        } catch (_: Exception) {
            throw AdminApiException(0, "تعذر الاتصال بالخادم، تحقق من اتصالك بالإنترنت.")
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun parseOwnerSession(cleanUrl: String, fallbackEmail: String, res: JSONObject): OwnerSession {
        val token = res.optString("token")
        val user = res.optJSONObject("user") ?: JSONObject()
        val isOwner = user.optBoolean("isOwner", false) || user.optBoolean("isAdmin", false)
        if (!isOwner) {
            throw AdminApiException(403, "هذا الحساب لا يملك صلاحية مالك التطبيق. تأكد من الدخول ببريد المالك المعتمد على الخادم.")
        }
        return OwnerSession(
            serverUrl = cleanUrl,
            token = token,
            userId = user.optString("userId").ifBlank { user.optString("id") },
            email = user.optString("email", fallbackEmail),
            displayName = user.optString("displayName", "مالك التطبيق"),
            isOwner = user.optBoolean("isOwner", false),
        )
    }

    suspend fun loginOwner(serverUrl: String, email: String, password: String): OwnerSession {
        val cleanUrl = normalizeBaseUrl(serverUrl)
        val cleanEmail = email.trim().lowercase()
        val payload = JSONObject()
            .put("email", cleanEmail)
            .put("password", password)
        val res = execute(cleanUrl, "/api/auth/login", "POST", body = payload)
        return parseOwnerSession(cleanUrl, cleanEmail, res)
    }

    suspend fun registerOwner(serverUrl: String, displayName: String, email: String, password: String): OwnerSession {
        val cleanUrl = normalizeBaseUrl(serverUrl)
        val cleanEmail = email.trim().lowercase()
        val payload = JSONObject()
            .put("displayName", displayName.trim().ifBlank { "مالك التطبيق" })
            .put("email", cleanEmail)
            .put("password", password)
        val res = execute(cleanUrl, "/api/auth/register", "POST", body = payload)
        return parseOwnerSession(cleanUrl, cleanEmail, res)
    }

    suspend fun sendOwnerOtp(serverUrl: String, email: String): String {
        val cleanUrl = normalizeBaseUrl(serverUrl)
        val payload = JSONObject()
            .put("email", email.trim().lowercase())
            .put("purpose", "login")
        val res = execute(cleanUrl, "/api/auth/otp/send", "POST", body = payload)
        return res.optString("message", "تم إرسال رمز التحقق إلى بريدك الإلكتروني.")
    }

    suspend fun verifyOwnerOtp(serverUrl: String, email: String, code: String): OwnerSession {
        val cleanUrl = normalizeBaseUrl(serverUrl)
        val cleanEmail = email.trim().lowercase()
        val payload = JSONObject()
            .put("email", cleanEmail)
            .put("code", code.trim())
            .put("login", true)
        val res = execute(cleanUrl, "/api/auth/otp/verify", "POST", body = payload)
        return parseOwnerSession(cleanUrl, cleanEmail, res)
    }

    suspend fun logout(session: OwnerSession) {
        runCatching { execute(session.serverUrl, "/api/auth/logout", "POST", session.token) }
    }

    suspend fun fetchOverview(session: OwnerSession): AdminOverview {
        val res = execute(session.serverUrl, "/api/admin/overview", "GET", session.token)
        val c = res.optJSONObject("counts") ?: JSONObject()
        val s = res.optJSONObject("services") ?: JSONObject()
        return AdminOverview(
            uptimeSec = res.optLong("uptimeSec", 0L),
            totalUsers = c.optInt("users"),
            activeUsers = c.optInt("activeUsers"),
            suspendedUsers = c.optInt("suspendedUsers"),
            bannedUsers = c.optInt("bannedUsers"),
            groups = c.optInt("groups"),
            directChats = c.optInt("directChats"),
            channels = c.optInt("channels"),
            communities = c.optInt("communities"),
            messages = c.optInt("messages"),
            openReports = c.optInt("openReports"),
            aiReady = s.optBoolean("ai"),
            emailReady = s.optBoolean("email"),
            callsReady = s.optBoolean("calls"),
        )
    }

    suspend fun fetchUsers(session: OwnerSession): List<AdminUser> {
        val res = execute(session.serverUrl, "/api/admin/users", "GET", session.token)
        val arr = res.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val u = arr.optJSONObject(i) ?: continue
                add(
                    AdminUser(
                        userId = u.optString("userId").ifBlank { u.optString("id") },
                        email = u.optString("email"),
                        displayName = u.optString("displayName").ifBlank { u.optString("email") },
                        bio = u.optString("bio"),
                        accountStatus = u.optString("accountStatus", "active"),
                        isOwner = u.optBoolean("isOwner", false),
                        isAdmin = u.optBoolean("isAdmin", false),
                        updatedAt = u.optLong("updatedAt", 0L),
                    )
                )
            }
        }
    }

    suspend fun updateUserStatus(session: OwnerSession, targetUid: String, status: String, reason: String) {
        val body = JSONObject()
            .put("accountStatus", status)
            .put("reasonNote", reason.trim())
        execute(session.serverUrl, "/api/admin/users/${enc(targetUid)}/status", "PATCH", session.token, body)
    }

    suspend fun sendDirectMessageToUser(session: OwnerSession, targetUid: String, text: String) {
        val body = JSONObject().put("body", text.trim())
        execute(session.serverUrl, "/api/admin/users/${enc(targetUid)}/message", "POST", session.token, body)
    }

    suspend fun deleteUser(session: OwnerSession, targetUid: String) {
        execute(session.serverUrl, "/api/admin/users/${enc(targetUid)}", "DELETE", session.token)
    }

    private fun parseMembers(arr: JSONArray?): List<ChatMember> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                add(
                    ChatMember(
                        userId = m.optString("userId"),
                        displayName = m.optString("displayName").ifBlank { m.optString("email") },
                        email = m.optString("email"),
                        accountStatus = m.optString("accountStatus", "active"),
                        isAdmin = m.optBoolean("isAdmin", false),
                    )
                )
            }
        }
    }

    suspend fun fetchChats(session: OwnerSession): List<AdminChat> {
        val res = execute(session.serverUrl, "/api/admin/chats", "GET", session.token)
        val arr = res.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                add(
                    AdminChat(
                        id = c.optString("id"),
                        conversationType = c.optString("conversationType", "direct"),
                        title = c.optString("title", "محادثة"),
                        description = c.optString("description"),
                        memberCount = c.optInt("memberCount"),
                        members = parseMembers(c.optJSONArray("members")),
                        messageCount = c.optInt("messageCount"),
                        lastMessageText = c.optString("lastMessageText"),
                        adminOnlyMessages = c.optBoolean("adminOnlyMessages", false),
                        updatedAt = c.optLong("updatedAt", 0L),
                    )
                )
            }
        }
    }

    suspend fun fetchLiveChat(session: OwnerSession, chatId: String): LiveChatSnapshot {
        val res = execute(session.serverUrl, "/api/admin/chats/${enc(chatId)}/messages", "GET", session.token)
        val conv = res.optJSONObject("conversation") ?: JSONObject()
        val arr = res.optJSONArray("items") ?: JSONArray()
        val msgs = buildList {
            for (i in 0 until arr.length()) {
                val m = arr.optJSONObject(i) ?: continue
                add(
                    AdminMessage(
                        id = m.optString("id"),
                        conversationId = m.optString("conversationId", chatId),
                        senderUid = m.optString("senderUid"),
                        senderName = m.optString("senderName", "مستخدم"),
                        senderEmail = m.optString("senderEmail"),
                        senderStatus = m.optString("senderStatus", "active"),
                        body = m.optString("body"),
                        kind = m.optString("kind", "text"),
                        createdAt = m.optLong("createdAt", 0L),
                    )
                )
            }
        }
        return LiveChatSnapshot(
            conversationId = conv.optString("id", chatId),
            conversationType = conv.optString("conversationType", "direct"),
            title = conv.optString("title", "محادثة"),
            description = conv.optString("description"),
            adminOnlyMessages = conv.optBoolean("adminOnlyMessages", false),
            members = parseMembers(conv.optJSONArray("members")),
            messages = msgs,
        )
    }

    suspend fun sendMessageInChat(session: OwnerSession, chatId: String, text: String, asSystem: Boolean) {
        val body = JSONObject()
            .put("body", text.trim())
            .put("asSystem", asSystem)
        execute(session.serverUrl, "/api/admin/chats/${enc(chatId)}/messages", "POST", session.token, body)
    }

    suspend fun deleteMessageInChat(session: OwnerSession, chatId: String, msgId: String) {
        execute(session.serverUrl, "/api/admin/chats/${enc(chatId)}/messages/${enc(msgId)}", "DELETE", session.token)
    }

    suspend fun deleteChat(session: OwnerSession, chatId: String) {
        execute(session.serverUrl, "/api/admin/chats/${enc(chatId)}", "DELETE", session.token)
    }

    suspend fun fetchGroups(session: OwnerSession): List<AdminGroup> {
        val res = execute(session.serverUrl, "/api/admin/groups", "GET", session.token)
        val arr = res.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val g = arr.optJSONObject(i) ?: continue
                add(
                    AdminGroup(
                        id = g.optString("id"),
                        title = g.optString("title", "مجموعة"),
                        description = g.optString("description"),
                        memberCount = g.optInt("memberCount"),
                        adminCount = g.optInt("adminCount"),
                        inviteCode = g.optString("inviteCode"),
                        lastMessageText = g.optString("lastMessageText"),
                        updatedAt = g.optLong("updatedAt", 0L),
                    )
                )
            }
        }
    }

    suspend fun updateGroup(
        session: OwnerSession,
        groupId: String,
        title: String? = null,
        description: String? = null,
        adminOnlyMessages: Boolean? = null,
    ) {
        val body = JSONObject()
        if (title != null) body.put("title", title.trim())
        if (description != null) body.put("description", description.trim())
        if (adminOnlyMessages != null) body.put("adminOnlyMessages", adminOnlyMessages)
        execute(session.serverUrl, "/api/admin/groups/${enc(groupId)}", "PATCH", session.token, body)
    }

    suspend fun removeGroupMember(session: OwnerSession, groupId: String, memberUid: String, banUser: Boolean) {
        val body = JSONObject().put("banUser", banUser)
        execute(
            session.serverUrl,
            "/api/admin/groups/${enc(groupId)}/members/${enc(memberUid)}/remove",
            "POST",
            session.token,
            body,
        )
    }

    suspend fun deleteGroup(session: OwnerSession, groupId: String) {
        execute(session.serverUrl, "/api/admin/groups/${enc(groupId)}", "DELETE", session.token)
    }

    suspend fun fetchChannels(session: OwnerSession): List<AdminChannel> {
        val res = execute(session.serverUrl, "/api/admin/channels", "GET", session.token)
        val arr = res.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                add(
                    AdminChannel(
                        id = c.optString("id"),
                        name = c.optString("name"),
                        description = c.optString("description"),
                        category = c.optString("category", "General"),
                        followerCount = c.optInt("followerCount"),
                        verifiedFlag = c.optBoolean("verifiedFlag", false),
                        updatedAt = c.optLong("updatedAt", 0L),
                    )
                )
            }
        }
    }

    suspend fun setChannelVerified(session: OwnerSession, channelId: String, verified: Boolean) {
        val body = JSONObject().put("verifiedFlag", verified)
        execute(session.serverUrl, "/api/admin/channels/${enc(channelId)}/verify", "PATCH", session.token, body)
    }

    suspend fun deleteChannel(session: OwnerSession, channelId: String) {
        execute(session.serverUrl, "/api/admin/channels/${enc(channelId)}", "DELETE", session.token)
    }

    suspend fun fetchChannelPosts(session: OwnerSession, channelId: String): List<AdminChannelPost> {
        val res = execute(session.serverUrl, "/api/admin/channels/${enc(channelId)}/posts", "GET", session.token)
        val arr = res.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                add(
                    AdminChannelPost(
                        id = p.optString("id"),
                        channelId = p.optString("channelId", channelId),
                        authorName = p.optString("authorName", "إدارة ديجيتال شات"),
                        body = p.optString("body"),
                        pinnedFlag = p.optBoolean("pinnedFlag", false),
                        reactionCount = p.optInt("reactionCount"),
                        createdAt = p.optLong("createdAt", 0L),
                    )
                )
            }
        }
    }

    suspend fun createChannelPost(session: OwnerSession, channelId: String, text: String, asOfficial: Boolean) {
        val body = JSONObject()
            .put("body", text.trim())
            .put("asOfficial", asOfficial)
        execute(session.serverUrl, "/api/admin/channels/${enc(channelId)}/posts", "POST", session.token, body)
    }

    suspend fun deleteChannelPost(session: OwnerSession, channelId: String, postId: String) {
        execute(session.serverUrl, "/api/admin/channels/${enc(channelId)}/posts/${enc(postId)}", "DELETE", session.token)
    }

    suspend fun sendBroadcast(session: OwnerSession, target: String, text: String): Pair<Int, Int> {
        val body = JSONObject()
            .put("target", target)
            .put("body", text.trim())
        val res = execute(session.serverUrl, "/api/admin/broadcast", "POST", session.token, body)
        return res.optInt("deliveredUsers") to res.optInt("deliveredChannels")
    }

    suspend fun fetchReports(session: OwnerSession): List<AdminReport> {
        val res = execute(session.serverUrl, "/api/admin/reports", "GET", session.token)
        val arr = res.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val r = arr.optJSONObject(i) ?: continue
                add(
                    AdminReport(
                        id = r.optString("id"),
                        reporterUid = r.optString("reporterUid"),
                        reporterName = r.optString("reporterName", "مستخدم"),
                        targetType = r.optString("targetType", "user"),
                        targetId = r.optString("targetId"),
                        targetLabel = r.optString("targetLabel"),
                        reason = r.optString("reason"),
                        details = r.optString("details"),
                        attachedSnippet = r.optString("attachedSnippet"),
                        reviewStatus = r.optString("reviewStatus", "open"),
                        decisionNote = r.optString("decisionNote"),
                        createdAt = r.optLong("createdAt", 0L),
                    )
                )
            }
        }
    }

    suspend fun updateReport(session: OwnerSession, reportId: String, status: String, decisionNote: String) {
        val body = JSONObject()
            .put("reviewStatus", status)
            .put("decisionNote", decisionNote.trim())
        execute(session.serverUrl, "/api/admin/reports/${enc(reportId)}", "PATCH", session.token, body)
    }

    suspend fun fetchLogs(session: OwnerSession): List<AdminLogItem> {
        val res = execute(session.serverUrl, "/api/admin/logs", "GET", session.token)
        val arr = res.optJSONArray("items") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val l = arr.optJSONObject(i) ?: continue
                add(
                    AdminLogItem(
                        id = l.optString("id"),
                        actorEmail = l.optString("actorEmail"),
                        action = l.optString("action"),
                        targetType = l.optString("targetType"),
                        targetId = l.optString("targetId"),
                        note = l.optString("note"),
                        createdAt = l.optLong("createdAt", 0L),
                    )
                )
            }
        }
    }
}
