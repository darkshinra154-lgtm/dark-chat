package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class CustomChatList(
    val id: String,
    val name: String,
    val chatIds: Set<String> = emptySet()
)

data class ChatLabel(
    val id: String,
    val name: String,
    val colorHex: String = "#21C063",
    val chatIds: Set<String> = emptySet()
)

data class BusinessProfileData(
    val businessName: String = "",
    val category: String = "",
    val description: String = "",
    val address: String = "",
    val website: String = "",
    val hours: String = "",
    val email: String = ""
)

data class CatalogItem(
    val id: String,
    val name: String,
    val price: String,
    val currency: String = "USD",
    val description: String = "",
    val sku: String = "",
    val available: Boolean = true
)

data class BusinessAutomationConfig(
    val greetingEnabled: Boolean = false,
    val greetingMessage: String = "",
    val awayEnabled: Boolean = false,
    val awayMessage: String = "",
    val awayHoursNote: String = ""
)

data class StatusPrivacyConfig(
    val mode: String = "contacts", // "contacts", "except", "only"
    val targetUids: Set<String> = emptySet()
)

data class BroadcastList(
    val id: String,
    val name: String,
    val recipientUids: Set<String> = emptySet(),
    val lastSentAt: Long = 0L,
    val lastMessagePreview: String = ""
)

data class ScheduledMessageItem(
    val id: String,
    val conversationId: String,
    val conversationTitle: String,
    val body: String,
    val scheduledForMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ChatThemePreset(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val sentDarkHex: String,
    val sentLightHex: String,
    val accentHex: String,
    val canvasDarkHex: String,
    val canvasLightHex: String
) {
    companion object {
        val ALL = listOf(
            ChatThemePreset("classic", "واتساب الكلاسيكي", "Classic Green", "#005C4B", "#D9FDD3", "#21C063", "#0B141A", "#EFEAE2"),
            ChatThemePreset("ocean", "أزرق محيطي", "Ocean Blue", "#0F4C81", "#D6ECFF", "#38BDF8", "#0A131C", "#E7F0F7"),
            ChatThemePreset("violet", "بنفسجي هادئ", "Twilight Violet", "#4C1D95", "#EDE3FF", "#A78BFA", "#110E1A", "#F0ECF7"),
            ChatThemePreset("sunset", "غروب دافئ", "Warm Sunset", "#7C2D12", "#FFE8D6", "#FB923C", "#17100C", "#F6ECE6"),
            ChatThemePreset("rose", "وردي أنيق", "Rose Clay", "#831843", "#FFE2EC", "#F472B6", "#180D13", "#F6EBF0"),
            ChatThemePreset("slate", "رمادي ليلي", "Midnight Slate", "#2C3E50", "#E3E9EF", "#64748B", "#0D1117", "#ECEFF2")
        )

        fun byKey(key: String?): ChatThemePreset = ALL.firstOrNull { it.key == key } ?: ALL.first()
    }
}

data class ChatNotificationPref(
    val conversationId: String,
    val muteUntilMillis: Long = 0L, // 0L = unmuted, -1L = always, >0L = timestamp
    val highPriority: Boolean = true,
    val vibrate: Boolean = true,
    val showPreview: Boolean = true
) {
    fun isMutedNow(nowMillis: Long = System.currentTimeMillis()): Boolean =
        muteUntilMillis == -1L || (muteUntilMillis > 0L && muteUntilMillis > nowMillis)
}

data class ChatTaskItem(
    val id: String,
    val title: String,
    val conversationId: String = "",
    val conversationTitle: String = "",
    val dueLabel: String = "",
    val completed: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class NotificationCenterConfig(
    val dndEnabled: Boolean = false,
    val dndStartHour: Int = 22,
    val dndEndHour: Int = 7,
    val reactionsEnabled: Boolean = true,
    val mentionsAllEnabled: Boolean = true,
    val channelsEnabled: Boolean = true,
    val statusesEnabled: Boolean = true,
    val hideLockscreenContent: Boolean = false
) {
    fun isInQuietHours(hourOfDay: Int): Boolean {
        if (!dndEnabled) return false
        return if (dndStartHour <= dndEndHour) {
            hourOfDay in dndStartHour until dndEndHour
        } else {
            hourOfDay >= dndStartHour || hourOfDay < dndEndHour
        }
    }
}

data class AvatarIdentityConfig(
    val emoji: String = "😎",
    val frameHex: String = "#1DAA61",
    val bgHex: String = "#0B3F36",
    val badge: String = "",
    val moodLabel: String = ""
)

data class ScheduledCallItem(
    val id: String,
    val title: String,
    val peerUid: String = "",
    val peerName: String = "",
    val callType: String = "voice", // "voice" or "video"
    val scheduledForMillis: Long,
    val notes: String = ""
)

data class DataAndAccessibilityConfig(
    val dataSaverEnabled: Boolean = false,
    val hdMediaUpload: Boolean = true,
    val highContrastEnabled: Boolean = false,
    val reduceMotionEnabled: Boolean = false,
    val compactBubblesEnabled: Boolean = false
)

data class SecurityAuditEntry(
    val id: String,
    val action: String,
    val detail: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

data class SavedAccountBookmark(
    val id: String,
    val email: String,
    val displayName: String,
    val serverUrl: String = "",
    val lastUsedMillis: Long = System.currentTimeMillis()
)

data class PersonalNoteItem(
    val id: String,
    val title: String,
    val body: String,
    val category: String = "idea", // idea, todo, link, quote
    val colorHex: String = "#00A884",
    val pinned: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

data class MessageSnippetItem(
    val id: String,
    val shortcut: String,
    val title: String,
    val body: String,
    val category: String = "general" // general, work, greeting, support
)

data class FocusMoodConfig(
    val emoji: String = "🟢",
    val labelAr: String = "متاح",
    val labelEn: String = "Available",
    val customNote: String = "",
    val expiresAtMillis: Long = 0L // 0 = until turned off
) {
    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        expiresAtMillis > 0L && nowMillis > expiresAtMillis

    fun activeLabel(isAr: Boolean): String {
        if (isExpired()) return if (isAr) "متاح" else "Available"
        return customNote.ifBlank { if (isAr) labelAr else labelEn }
    }

    fun activeEmoji(): String = if (isExpired()) "🟢" else emoji
}

object WorkspaceCodecs {
    fun encodeCustomLists(lists: List<CustomChatList>): String {
        val arr = JSONArray()
        lists.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("name", item.name)
            val ids = JSONArray()
            item.chatIds.forEach { ids.put(it) }
            obj.put("chatIds", ids)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeCustomLists(raw: String): List<CustomChatList> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val idsArr = obj.optJSONArray("chatIds") ?: JSONArray()
                    val ids = buildSet {
                        for (j in 0 until idsArr.length()) {
                            val id = idsArr.optString(j).trim()
                            if (id.isNotEmpty()) add(id)
                        }
                    }
                    val name = obj.optString("name").trim()
                    if (name.isNotEmpty()) {
                        add(CustomChatList(id = obj.optString("id"), name = name, chatIds = ids))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeChatLabels(labels: List<ChatLabel>): String {
        val arr = JSONArray()
        labels.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("name", item.name)
            obj.put("colorHex", item.colorHex)
            val ids = JSONArray()
            item.chatIds.forEach { ids.put(it) }
            obj.put("chatIds", ids)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeChatLabels(raw: String): List<ChatLabel> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val idsArr = obj.optJSONArray("chatIds") ?: JSONArray()
                    val ids = buildSet {
                        for (j in 0 until idsArr.length()) {
                            val id = idsArr.optString(j).trim()
                            if (id.isNotEmpty()) add(id)
                        }
                    }
                    val name = obj.optString("name").trim()
                    if (name.isNotEmpty()) {
                        add(
                            ChatLabel(
                                id = obj.optString("id"),
                                name = name,
                                colorHex = obj.optString("colorHex", "#21C063"),
                                chatIds = ids
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeBusinessProfile(profile: BusinessProfileData): String {
        val obj = JSONObject()
        obj.put("businessName", profile.businessName)
        obj.put("category", profile.category)
        obj.put("description", profile.description)
        obj.put("address", profile.address)
        obj.put("website", profile.website)
        obj.put("hours", profile.hours)
        obj.put("email", profile.email)
        return obj.toString()
    }

    fun decodeBusinessProfile(raw: String): BusinessProfileData {
        if (raw.isBlank()) return BusinessProfileData()
        return runCatching {
            val obj = JSONObject(raw)
            BusinessProfileData(
                businessName = obj.optString("businessName"),
                category = obj.optString("category"),
                description = obj.optString("description"),
                address = obj.optString("address"),
                website = obj.optString("website"),
                hours = obj.optString("hours"),
                email = obj.optString("email")
            )
        }.getOrDefault(BusinessProfileData())
    }

    fun encodeCatalog(items: List<CatalogItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("name", item.name)
            obj.put("price", item.price)
            obj.put("currency", item.currency)
            obj.put("description", item.description)
            obj.put("sku", item.sku)
            obj.put("available", item.available)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeCatalog(raw: String): List<CatalogItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val name = obj.optString("name").trim()
                    if (name.isNotEmpty()) {
                        add(
                            CatalogItem(
                                id = obj.optString("id"),
                                name = name,
                                price = obj.optString("price"),
                                currency = obj.optString("currency", "USD"),
                                description = obj.optString("description"),
                                sku = obj.optString("sku"),
                                available = obj.optBoolean("available", true)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeBusinessAutomation(cfg: BusinessAutomationConfig): String {
        val obj = JSONObject()
        obj.put("greetingEnabled", cfg.greetingEnabled)
        obj.put("greetingMessage", cfg.greetingMessage)
        obj.put("awayEnabled", cfg.awayEnabled)
        obj.put("awayMessage", cfg.awayMessage)
        obj.put("awayHoursNote", cfg.awayHoursNote)
        return obj.toString()
    }

    fun decodeBusinessAutomation(raw: String): BusinessAutomationConfig {
        if (raw.isBlank()) return BusinessAutomationConfig()
        return runCatching {
            val obj = JSONObject(raw)
            BusinessAutomationConfig(
                greetingEnabled = obj.optBoolean("greetingEnabled", false),
                greetingMessage = obj.optString("greetingMessage"),
                awayEnabled = obj.optBoolean("awayEnabled", false),
                awayMessage = obj.optString("awayMessage"),
                awayHoursNote = obj.optString("awayHoursNote")
            )
        }.getOrDefault(BusinessAutomationConfig())
    }

    fun encodeStatusPrivacy(cfg: StatusPrivacyConfig): String {
        val obj = JSONObject()
        obj.put("mode", cfg.mode)
        val arr = JSONArray()
        cfg.targetUids.forEach { arr.put(it) }
        obj.put("targetUids", arr)
        return obj.toString()
    }

    fun decodeStatusPrivacy(raw: String): StatusPrivacyConfig {
        if (raw.isBlank()) return StatusPrivacyConfig()
        return runCatching {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("targetUids") ?: JSONArray()
            val uids = buildSet {
                for (i in 0 until arr.length()) {
                    val u = arr.optString(i).trim()
                    if (u.isNotEmpty()) add(u)
                }
            }
            StatusPrivacyConfig(
                mode = obj.optString("mode", "contacts"),
                targetUids = uids
            )
        }.getOrDefault(StatusPrivacyConfig())
    }

    fun encodeBroadcastLists(lists: List<BroadcastList>): String {
        val arr = JSONArray()
        lists.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("name", item.name)
            obj.put("lastSentAt", item.lastSentAt)
            obj.put("lastMessagePreview", item.lastMessagePreview)
            val uids = JSONArray()
            item.recipientUids.forEach { uids.put(it) }
            obj.put("recipientUids", uids)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeBroadcastLists(raw: String): List<BroadcastList> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val uidsArr = obj.optJSONArray("recipientUids") ?: JSONArray()
                    val uids = buildSet {
                        for (j in 0 until uidsArr.length()) {
                            val u = uidsArr.optString(j).trim()
                            if (u.isNotEmpty()) add(u)
                        }
                    }
                    val name = obj.optString("name").trim()
                    if (name.isNotEmpty()) {
                        add(
                            BroadcastList(
                                id = obj.optString("id"),
                                name = name,
                                recipientUids = uids,
                                lastSentAt = obj.optLong("lastSentAt", 0L),
                                lastMessagePreview = obj.optString("lastMessagePreview")
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeScheduledMessages(items: List<ScheduledMessageItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("conversationId", item.conversationId)
            obj.put("conversationTitle", item.conversationTitle)
            obj.put("body", item.body)
            obj.put("scheduledForMillis", item.scheduledForMillis)
            obj.put("createdAtMillis", item.createdAtMillis)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun decodeScheduledMessages(raw: String): List<ScheduledMessageItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val body = obj.optString("body").trim()
                    val convId = obj.optString("conversationId").trim()
                    if (body.isNotEmpty() && convId.isNotEmpty()) {
                        add(
                            ScheduledMessageItem(
                                id = obj.optString("id"),
                                conversationId = convId,
                                conversationTitle = obj.optString("conversationTitle"),
                                body = body,
                                scheduledForMillis = obj.optLong("scheduledForMillis", 0L),
                                createdAtMillis = obj.optLong("createdAtMillis", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodePerChatThemes(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (k.isNotBlank() && v.isNotBlank()) obj.put(k, v) }
        return obj.toString()
    }

    fun decodePerChatThemes(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k).trim()
                    if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encodePerChatNotifs(map: Map<String, ChatNotificationPref>): String {
        val obj = JSONObject()
        map.forEach { (convId, pref) ->
            if (convId.isBlank()) return@forEach
            val item = JSONObject().apply {
                put("conversationId", pref.conversationId.ifBlank { convId })
                put("muteUntilMillis", pref.muteUntilMillis)
                put("highPriority", pref.highPriority)
                put("vibrate", pref.vibrate)
                put("showPreview", pref.showPreview)
            }
            obj.put(convId, item)
        }
        return obj.toString()
    }

    fun decodePerChatNotifs(raw: String): Map<String, ChatNotificationPref> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val item = obj.optJSONObject(k) ?: continue
                    if (k.isNotBlank()) {
                        put(
                            k,
                            ChatNotificationPref(
                                conversationId = item.optString("conversationId", k),
                                muteUntilMillis = item.optLong("muteUntilMillis", 0L),
                                highPriority = item.optBoolean("highPriority", true),
                                vibrate = item.optBoolean("vibrate", true),
                                showPreview = item.optBoolean("showPreview", true)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encodeChatTasks(items: List<ChatTaskItem>): String {
        val arr = JSONArray()
        items.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("conversationId", t.conversationId)
                put("conversationTitle", t.conversationTitle)
                put("dueLabel", t.dueLabel)
                put("completed", t.completed)
                put("createdAtMillis", t.createdAtMillis)
            })
        }
        return arr.toString()
    }

    fun decodeChatTasks(raw: String): List<ChatTaskItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val title = o.optString("title").trim()
                    if (title.isNotEmpty()) {
                        add(
                            ChatTaskItem(
                                id = o.optString("id"),
                                title = title,
                                conversationId = o.optString("conversationId"),
                                conversationTitle = o.optString("conversationTitle"),
                                dueLabel = o.optString("dueLabel"),
                                completed = o.optBoolean("completed", false),
                                createdAtMillis = o.optLong("createdAtMillis", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeNotificationCenter(cfg: NotificationCenterConfig): String = JSONObject().apply {
        put("dndEnabled", cfg.dndEnabled)
        put("dndStartHour", cfg.dndStartHour)
        put("dndEndHour", cfg.dndEndHour)
        put("reactionsEnabled", cfg.reactionsEnabled)
        put("mentionsAllEnabled", cfg.mentionsAllEnabled)
        put("channelsEnabled", cfg.channelsEnabled)
        put("statusesEnabled", cfg.statusesEnabled)
        put("hideLockscreenContent", cfg.hideLockscreenContent)
    }.toString()

    fun decodeNotificationCenter(raw: String): NotificationCenterConfig {
        if (raw.isBlank()) return NotificationCenterConfig()
        return runCatching {
            val o = JSONObject(raw)
            NotificationCenterConfig(
                dndEnabled = o.optBoolean("dndEnabled", false),
                dndStartHour = o.optInt("dndStartHour", 22).coerceIn(0, 23),
                dndEndHour = o.optInt("dndEndHour", 7).coerceIn(0, 23),
                reactionsEnabled = o.optBoolean("reactionsEnabled", true),
                mentionsAllEnabled = o.optBoolean("mentionsAllEnabled", true),
                channelsEnabled = o.optBoolean("channelsEnabled", true),
                statusesEnabled = o.optBoolean("statusesEnabled", true),
                hideLockscreenContent = o.optBoolean("hideLockscreenContent", false)
            )
        }.getOrDefault(NotificationCenterConfig())
    }

    fun encodeAvatarIdentity(cfg: AvatarIdentityConfig): String = JSONObject().apply {
        put("emoji", cfg.emoji)
        put("frameHex", cfg.frameHex)
        put("bgHex", cfg.bgHex)
        put("badge", cfg.badge)
        put("moodLabel", cfg.moodLabel)
    }.toString()

    fun decodeAvatarIdentity(raw: String): AvatarIdentityConfig {
        if (raw.isBlank()) return AvatarIdentityConfig()
        return runCatching {
            val o = JSONObject(raw)
            AvatarIdentityConfig(
                emoji = o.optString("emoji", "😎").ifBlank { "😎" },
                frameHex = o.optString("frameHex", "#1DAA61").ifBlank { "#1DAA61" },
                bgHex = o.optString("bgHex", "#0B3F36").ifBlank { "#0B3F36" },
                badge = o.optString("badge"),
                moodLabel = o.optString("moodLabel")
            )
        }.getOrDefault(AvatarIdentityConfig())
    }

    fun encodeScheduledCalls(items: List<ScheduledCallItem>): String {
        val arr = JSONArray()
        items.forEach { c ->
            arr.put(JSONObject().apply {
                put("id", c.id)
                put("title", c.title)
                put("peerUid", c.peerUid)
                put("peerName", c.peerName)
                put("callType", c.callType)
                put("scheduledForMillis", c.scheduledForMillis)
                put("notes", c.notes)
            })
        }
        return arr.toString()
    }

    fun decodeScheduledCalls(raw: String): List<ScheduledCallItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val title = o.optString("title").trim()
                    if (title.isNotEmpty()) {
                        add(
                            ScheduledCallItem(
                                id = o.optString("id"),
                                title = title,
                                peerUid = o.optString("peerUid"),
                                peerName = o.optString("peerName"),
                                callType = o.optString("callType", "voice"),
                                scheduledForMillis = o.optLong("scheduledForMillis", 0L),
                                notes = o.optString("notes")
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeDataAccessibility(cfg: DataAndAccessibilityConfig): String = JSONObject().apply {
        put("dataSaverEnabled", cfg.dataSaverEnabled)
        put("hdMediaUpload", cfg.hdMediaUpload)
        put("highContrastEnabled", cfg.highContrastEnabled)
        put("reduceMotionEnabled", cfg.reduceMotionEnabled)
        put("compactBubblesEnabled", cfg.compactBubblesEnabled)
    }.toString()

    fun decodeDataAccessibility(raw: String): DataAndAccessibilityConfig {
        if (raw.isBlank()) return DataAndAccessibilityConfig()
        return runCatching {
            val o = JSONObject(raw)
            DataAndAccessibilityConfig(
                dataSaverEnabled = o.optBoolean("dataSaverEnabled", false),
                hdMediaUpload = o.optBoolean("hdMediaUpload", true),
                highContrastEnabled = o.optBoolean("highContrastEnabled", false),
                reduceMotionEnabled = o.optBoolean("reduceMotionEnabled", false),
                compactBubblesEnabled = o.optBoolean("compactBubblesEnabled", false)
            )
        }.getOrDefault(DataAndAccessibilityConfig())
    }

    fun encodeSecurityAudit(items: List<SecurityAuditEntry>): String {
        val arr = JSONArray()
        items.take(50).forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("action", e.action)
                put("detail", e.detail)
                put("timestampMillis", e.timestampMillis)
            })
        }
        return arr.toString()
    }

    fun decodeSecurityAudit(raw: String): List<SecurityAuditEntry> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val action = o.optString("action").trim()
                    if (action.isNotEmpty()) {
                        add(
                            SecurityAuditEntry(
                                id = o.optString("id"),
                                action = action,
                                detail = o.optString("detail"),
                                timestampMillis = o.optLong("timestampMillis", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeSavedAccounts(items: List<SavedAccountBookmark>): String {
        val arr = JSONArray()
        items.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("email", a.email)
                put("displayName", a.displayName)
                put("serverUrl", a.serverUrl)
                put("lastUsedMillis", a.lastUsedMillis)
            })
        }
        return arr.toString()
    }

    fun decodeSavedAccounts(raw: String): List<SavedAccountBookmark> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val email = o.optString("email").trim()
                    if (email.isNotEmpty()) {
                        add(
                            SavedAccountBookmark(
                                id = o.optString("id"),
                                email = email,
                                displayName = o.optString("displayName", email),
                                serverUrl = o.optString("serverUrl"),
                                lastUsedMillis = o.optLong("lastUsedMillis", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    val DEFAULT_REACTIONS = listOf("👍", "❤️", "😂", "😮", "😢", "🙏")

    fun encodeReactionPalette(items: List<String>): String {
        val arr = JSONArray()
        items.filter { it.isNotBlank() }.take(6).forEach { arr.put(it.trim()) }
        return arr.toString()
    }

    fun decodeReactionPalette(raw: String): List<String> {
        if (raw.isBlank()) return DEFAULT_REACTIONS
        return runCatching {
            val arr = JSONArray(raw)
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
            if (list.isEmpty()) DEFAULT_REACTIONS else list.take(6)
        }.getOrDefault(DEFAULT_REACTIONS)
    }

    fun encodePersonalNotes(items: List<PersonalNoteItem>): String {
        val arr = JSONArray()
        items.forEach { n ->
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("body", n.body)
                put("category", n.category)
                put("colorHex", n.colorHex)
                put("pinned", n.pinned)
                put("updatedAtMillis", n.updatedAtMillis)
            })
        }
        return arr.toString()
    }

    fun decodePersonalNotes(raw: String): List<PersonalNoteItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val title = o.optString("title").trim()
                    val body = o.optString("body").trim()
                    if (title.isNotEmpty() || body.isNotEmpty()) {
                        add(
                            PersonalNoteItem(
                                id = o.optString("id"),
                                title = title.ifBlank { body.take(40) },
                                body = body,
                                category = o.optString("category", "idea"),
                                colorHex = o.optString("colorHex", "#00A884"),
                                pinned = o.optBoolean("pinned", false),
                                updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeMessageSnippets(items: List<MessageSnippetItem>): String {
        val arr = JSONArray()
        items.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("shortcut", s.shortcut)
                put("title", s.title)
                put("body", s.body)
                put("category", s.category)
            })
        }
        return arr.toString()
    }

    fun decodeMessageSnippets(raw: String): List<MessageSnippetItem> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val body = o.optString("body").trim()
                    if (body.isNotEmpty()) {
                        add(
                            MessageSnippetItem(
                                id = o.optString("id"),
                                shortcut = o.optString("shortcut"),
                                title = o.optString("title", body.take(32)),
                                body = body,
                                category = o.optString("category", "general")
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun encodeFocusMood(cfg: FocusMoodConfig): String = JSONObject().apply {
        put("emoji", cfg.emoji)
        put("labelAr", cfg.labelAr)
        put("labelEn", cfg.labelEn)
        put("customNote", cfg.customNote)
        put("expiresAtMillis", cfg.expiresAtMillis)
    }.toString()

    fun decodeFocusMood(raw: String): FocusMoodConfig {
        if (raw.isBlank()) return FocusMoodConfig()
        return runCatching {
            val o = JSONObject(raw)
            FocusMoodConfig(
                emoji = o.optString("emoji", "🟢").ifBlank { "🟢" },
                labelAr = o.optString("labelAr", "متاح").ifBlank { "متاح" },
                labelEn = o.optString("labelEn", "Available").ifBlank { "Available" },
                customNote = o.optString("customNote"),
                expiresAtMillis = o.optLong("expiresAtMillis", 0L)
            )
        }.getOrDefault(FocusMoodConfig())
    }
}
