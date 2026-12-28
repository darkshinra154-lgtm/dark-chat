package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

sealed class ApiResult<out T> {
    data class Ok<T>(val data: T) : ApiResult<T>()
    data class Restricted(val restriction: AccountRestriction) : ApiResult<Nothing>()
    data class Unauthorized(val message: String) : ApiResult<Nothing>()
    data class Err(val message: String, val code: String = "ERROR") : ApiResult<Nothing>()
}

class ApiClient {
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .build()

    private val sseClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private var activeSseCall: Call? = null

    private fun cleanBase(serverUrl: String): String =
        serverUrl.trim().trimEnd('/').ifEmpty { LocalSession.DEFAULT_SERVER_URL }

    fun absoluteMediaUrl(serverUrl: String, relOrAbs: String): String {
        if (relOrAbs.isBlank()) return ""
        if (relOrAbs.startsWith("http://") || relOrAbs.startsWith("https://")) return relOrAbs
        return "${cleanBase(serverUrl)}${if (relOrAbs.startsWith("/")) "" else "/"}$relOrAbs"
    }

    suspend fun request(
        serverUrl: String,
        method: String,
        path: String,
        token: String = "",
        body: JSONObject? = null
    ): ApiResult<JSONObject> = withContext(Dispatchers.IO) {
        try {
            val url = "${cleanBase(serverUrl)}/api$path"
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .header("ngrok-skip-browser-warning", "true")
            if (token.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer $token")
            }
            val reqBody = body?.toString()?.toRequestBody(jsonType)
            when (method.uppercase()) {
                "GET" -> reqBuilder.get()
                "POST" -> reqBuilder.post(reqBody ?: "{}".toRequestBody(jsonType))
                "PUT" -> reqBuilder.put(reqBody ?: "{}".toRequestBody(jsonType))
                "PATCH" -> reqBuilder.patch(reqBody ?: "{}".toRequestBody(jsonType))
                "DELETE" -> if (reqBody != null) reqBuilder.delete(reqBody) else reqBuilder.delete()
                else -> reqBuilder.get()
            }
            http.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = try {
                    if (raw.startsWith("{")) JSONObject(raw) else JSONObject()
                } catch (_: Exception) {
                    JSONObject()
                }
                val errCode = json.optStr("error")
                val serverMsg = json.optStr("message")

                if (resp.isSuccessful) {
                    return@withContext ApiResult.Ok(json)
                }
                if (resp.code == 403 && (errCode == "ACCOUNT_BANNED" || errCode == "ACCOUNT_SUSPENDED")) {
                    val r = json.optJSONObject("restriction")
                    return@withContext ApiResult.Restricted(
                        AccountRestriction(
                            code = errCode,
                            status = r?.optStr("status", "banned") ?: "banned",
                            reason = r?.optStr("reason", serverMsg.ifEmpty { "تم تقييد هذا الحساب." }) ?: serverMsg,
                            until = r?.optLong("until", 0L) ?: 0L
                        )
                    )
                }
                if (resp.code == 401 && errCode != "INVALID_CREDENTIALS" && errCode != "INVALID_TWO_FACTOR_PIN") {
                    return@withContext ApiResult.Unauthorized(serverMsg.ifEmpty { "انتهت صلاحية الجلسة، سجّل الدخول مجددًا." })
                }
                // WhatsApp-style clean Arabic messages — NEVER leak raw 404/502/504 numbers!
                val friendly = when {
                    serverMsg.isNotBlank() && !serverMsg.contains("404") && !serverMsg.contains("504") -> serverMsg
                    resp.code in 500..599 -> "جارٍ إعادة الاتصال بالخدمة… حاول بعد لحظات."
                    resp.code == 404 -> "الخدمة المطلوبة غير متاحة حاليًا."
                    resp.code == 429 -> "محاولات كثيرة، انتظر قليلًا ثم أعد المحاولة."
                    else -> "تعذر إتمام الطلب الآن، تحقق من اتصالك."
                }
                ApiResult.Err(friendly, errCode.ifEmpty { "REQUEST_FAILED" })
            }
        } catch (_: Exception) {
            ApiResult.Err("لا يوجد اتصال بالخادم حاليًا — تأكد من الإنترنت.", "OFFLINE")
        }
    }

    fun openEventStream(
        serverUrl: String,
        token: String,
        onEvent: (event: String, data: JSONObject) -> Unit,
        onConnected: (Boolean) -> Unit
    ) {
        closeEventStream()
        if (token.isBlank()) return
        val req = Request.Builder()
            .url("${cleanBase(serverUrl)}/api/stream")
            .header("Authorization", "Bearer $token")
            .header("Accept", "text/event-stream")
            .header("ngrok-skip-browser-warning", "true")
            .build()
        val call = sseClient.newCall(req)
        activeSseCall = call
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (!call.isCanceled()) onConnected(false)
            }

            override fun onResponse(call: Call, response: Response) {
                if (!response.isSuccessful) {
                    onConnected(false)
                    response.close()
                    return
                }
                onConnected(true)
                try {
                    val stream = response.body?.byteStream() ?: return
                    val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
                    var eventName = "message"
                    val dataBuf = StringBuilder()
                    while (!call.isCanceled()) {
                        val line = reader.readLine() ?: break
                        when {
                            line.startsWith(":") -> Unit
                            line.startsWith("event:") -> eventName = line.removePrefix("event:").trim()
                            line.startsWith("data:") -> {
                                if (dataBuf.isNotEmpty()) dataBuf.append('\n')
                                dataBuf.append(line.removePrefix("data:").trim())
                            }
                            line.isEmpty() -> {
                                if (dataBuf.isNotEmpty()) {
                                    val obj = try { JSONObject(dataBuf.toString()) } catch (_: Exception) { JSONObject() }
                                    onEvent(eventName, obj)
                                    dataBuf.setLength(0)
                                    eventName = "message"
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                } finally {
                    response.close()
                    if (!call.isCanceled()) onConnected(false)
                }
            }
        })
    }

    fun closeEventStream() {
        activeSseCall?.cancel()
        activeSseCall = null
    }

    companion object {
        fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")

        fun parseUser(obj: JSONObject?): UserProfile? {
            if (obj == null) return null
            val p = obj.optJSONObject("privacy")
            return UserProfile(
                id = obj.optStr("id"),
                displayName = obj.optStr("displayName", "مستخدم"),
                username = obj.optStr("username"),
                email = obj.optStr("email"),
                phone = obj.optStr("phone"),
                avatarUrl = obj.optStr("avatarUrl"),
                about = obj.optStr("about"),
                role = obj.optStr("role", "user"),
                status = obj.optStr("status", "active"),
                isOnline = obj.optBoolean("isOnline", false),
                lastSeen = obj.optLong("lastSeen", 0L),
                hasGoogleLinked = obj.optBoolean("hasGoogleLinked", false),
                twoFactorEnabled = obj.optBoolean("twoFactorEnabled", false),
                banReason = obj.optStr("banReason"),
                banUntil = obj.optLong("banUntil", 0L),
                privacy = if (p != null) PrivacyPrefs(
                    lastSeen = p.optStr("lastSeen", "everyone"),
                    profilePhoto = p.optStr("profilePhoto", "everyone"),
                    about = p.optStr("about", "everyone"),
                    status = p.optStr("status", "everyone"),
                    readReceipts = p.optBoolean("readReceipts", true),
                    groupsAdd = p.optStr("groupsAdd", "everyone"),
                    blockUnknown = p.optBoolean("blockUnknown", false),
                    scamAlert = p.optBoolean("scamAlert", true),
                    linkPreviews = p.optBoolean("linkPreviews", true)
                ) else PrivacyPrefs()
            )
        }

        fun parseChat(obj: JSONObject): ChatItem {
            val lm = obj.optJSONObject("lastMessage")
            val pinnedArr = obj.optJSONArray("pinnedMessages") ?: JSONArray()
            val pins = mutableListOf<PinnedPreview>()
            for (i in 0 until pinnedArr.length()) {
                val p = pinnedArr.optJSONObject(i) ?: continue
                pins.add(PinnedPreview(p.optStr("id"), p.optStr("text"), p.optStr("senderName")))
            }
            val tagsObj = obj.optJSONObject("memberTags")
            val tags = mutableMapOf<String, String>()
            tagsObj?.keys()?.forEach { k -> tags[k] = tagsObj.optStr(k) }

            val perms = obj.optJSONObject("permissions")
            val jrArr = obj.optJSONArray("joinRequests") ?: JSONArray()
            val joinReqs = mutableListOf<JoinRequestItem>()
            for (i in 0 until jrArr.length()) {
                val jr = jrArr.optJSONObject(i) ?: continue
                joinReqs.add(
                    JoinRequestItem(
                        userId = jr.optStr("userId"),
                        displayName = jr.optStr("displayName", "مستخدم"),
                        username = jr.optStr("username"),
                        avatarUrl = jr.optStr("avatarUrl"),
                        requestedAt = jr.optLong("requestedAt", 0L)
                    )
                )
            }

            return ChatItem(
                id = obj.optStr("id"),
                type = obj.optStr("type", "direct"),
                title = obj.optStr("title", "محادثة"),
                description = obj.optStr("description"),
                avatarUrl = obj.optStr("avatarUrl"),
                peer = parseUser(obj.optJSONObject("peer")),
                memberIds = obj.optJSONArray("memberIds").toStringList(),
                adminIds = obj.optJSONArray("adminIds").toStringList(),
                memberTags = tags,
                inviteCode = obj.optStr("inviteCode"),
                disappearingSeconds = obj.optInt("disappearingSeconds", 0),
                advancedPrivacy = obj.optBoolean("advancedPrivacy", false),
                sendMessagesPerm = perms?.optStr("sendMessages", "all") ?: "all",
                editInfoPerm = perms?.optStr("editInfo", "admins") ?: "admins",
                addMembersPerm = perms?.optStr("addMembers", "all") ?: "all",
                approvalRequired = perms?.optBoolean("approvalRequired", false) ?: false,
                joinRequests = joinReqs,
                lastMessage = lm?.let {
                    LastMessagePreview(
                        id = it.optStr("id"),
                        type = it.optStr("type", "text"),
                        text = it.optStr("text"),
                        senderId = it.optStr("senderId"),
                        senderName = it.optStr("senderName"),
                        createdAt = it.optLong("createdAt", 0L)
                    )
                },
                unreadCount = obj.optInt("unreadCount", 0),
                pinned = obj.optBoolean("pinned", false),
                archived = obj.optBoolean("archived", false),
                locked = obj.optBoolean("locked", false),
                mutedUntil = obj.optLong("mutedUntil", 0L),
                favorite = obj.optBoolean("favorite", false),
                draft = obj.optStr("draft"),
                pinnedMessages = pins,
                safetyNumber = obj.optStr("safetyNumber"),
                updatedAt = obj.optLong("updatedAt", 0L)
            )
        }

        fun parseMessage(obj: JSONObject): MessageItem {
            val reactObj = obj.optJSONObject("reactions")
            val reacts = mutableMapOf<String, List<String>>()
            reactObj?.keys()?.forEach { k -> reacts[k] = reactObj.optJSONArray(k).toStringList() }
            val reply = obj.optJSONObject("replyTo")?.let {
                ReplyPreview(it.optStr("id"), it.optStr("senderName"), it.optStr("text"))
            }
            val meta = obj.optJSONObject("meta")
            val pollObj = meta?.optJSONObject("poll")
            val poll = pollObj?.let { po ->
                val optsArr = po.optJSONArray("options") ?: JSONArray()
                val opts = mutableListOf<PollOption>()
                for (i in 0 until optsArr.length()) {
                    val o = optsArr.optJSONObject(i) ?: continue
                    opts.add(PollOption(o.optStr("id"), o.optStr("text"), o.optJSONArray("voterIds").toStringList()))
                }
                PollData(po.optStr("id"), po.optStr("question"), po.optBoolean("allowMultiple"), po.optBoolean("anonymous"), opts)
            }
            val eventObj = meta?.optJSONObject("event")
            val ev = eventObj?.let { eo ->
                val rsvpObj = eo.optJSONObject("rsvp")
                val rsvp = mutableMapOf<String, String>()
                rsvpObj?.keys()?.forEach { k -> rsvp[k] = rsvpObj.optStr(k) }
                EventData(eo.optStr("id"), eo.optStr("title"), eo.optStr("description"), eo.optStr("location"), eo.optLong("startsAt"), rsvp)
            }
            return MessageItem(
                id = obj.optStr("id"),
                chatId = obj.optStr("chatId"),
                senderId = obj.optStr("senderId"),
                senderName = obj.optStr("senderName"),
                type = obj.optStr("type", "text"),
                text = obj.optStr("text"),
                mediaUrl = obj.optStr("mediaUrl"),
                mediaName = obj.optStr("mediaName"),
                durationSec = obj.optInt("durationSec", 0),
                caption = obj.optStr("caption"),
                viewOnce = obj.optBoolean("viewOnce", false),
                viewedBy = obj.optJSONArray("viewedBy").toStringList(),
                replyTo = reply,
                forwarded = obj.optBoolean("forwarded", false),
                status = obj.optStr("status", "sent"),
                deliveredTo = obj.optJSONArray("deliveredTo").toStringList(),
                readBy = obj.optJSONArray("readBy").toStringList(),
                edited = obj.optBoolean("edited", false),
                deletedForEveryone = obj.optBoolean("deletedForEveryone", false),
                starredBy = obj.optJSONArray("starredBy").toStringList(),
                pinned = obj.optBoolean("pinned", false),
                kept = obj.optBoolean("kept", false),
                reactions = reacts,
                poll = poll,
                event = ev,
                createdAt = obj.optLong("createdAt", 0L)
            )
        }

        private fun JSONArray?.toStringList(): List<String> {
            if (this == null) return emptyList()
            val out = mutableListOf<String>()
            for (i in 0 until length()) out.add(optString(i))
            return out
        }
    }
}
