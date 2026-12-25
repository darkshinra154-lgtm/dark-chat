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
}
