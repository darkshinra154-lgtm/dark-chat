package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.AuthSession
import com.example.core.ServerApiClient
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.ChatFontScale
import com.example.ui.theme.ChatWallpaperStyle
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.darkChatDataStore: DataStore<Preferences> by preferencesDataStore(name = "dark_chat_prefs")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val GUEST_MODE_ACTIVE = booleanPreferencesKey("guest_mode_active")
        val GUEST_DISPLAY_NAME = stringPreferencesKey("guest_display_name")
        val GUEST_AVATAR_COLOR = stringPreferencesKey("guest_avatar_color")
        val GUEST_NOTES_JSON = stringPreferencesKey("guest_notes_json")
        val SERVER_URL = stringPreferencesKey("server_url")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val AUTH_USER_ID = stringPreferencesKey("auth_user_id")
        val AUTH_EMAIL = stringPreferencesKey("auth_email")
        val AUTH_IS_ADMIN = booleanPreferencesKey("auth_is_admin")
        val AUTH_IS_OWNER = booleanPreferencesKey("auth_is_owner")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val LOCKED_CHAT_IDS = stringPreferencesKey("locked_chat_ids")
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val KEEP_CHATS_ARCHIVED = booleanPreferencesKey("keep_chats_archived")
        val LAST_SYNC_TS = stringPreferencesKey("last_sync_ts")
        val CHAT_FONT_SCALE = stringPreferencesKey("chat_font_scale")
        val CHAT_WALLPAPER_STYLE = stringPreferencesKey("chat_wallpaper_style")
        val ENTER_IS_SEND = booleanPreferencesKey("enter_is_send")
        val MEDIA_AUTO_DOWNLOAD = stringPreferencesKey("media_auto_download")
        val MSG_NOTIF_ENABLED = booleanPreferencesKey("msg_notif_enabled")
        val GROUP_NOTIF_ENABLED = booleanPreferencesKey("group_notif_enabled")
        val CALL_NOTIF_ENABLED = booleanPreferencesKey("call_notif_enabled")
        val NOTIF_VIBRATE = booleanPreferencesKey("notif_vibrate")
        val QUICK_REPLIES_JSON = stringPreferencesKey("quick_replies_json")
        val CUSTOM_LISTS_JSON = stringPreferencesKey("custom_lists_json")
        val CHAT_LABELS_JSON = stringPreferencesKey("chat_labels_json")
        val BUSINESS_PROFILE_JSON = stringPreferencesKey("business_profile_json")
        val BUSINESS_CATALOG_JSON = stringPreferencesKey("business_catalog_json")
        val BUSINESS_AUTOMATION_JSON = stringPreferencesKey("business_automation_json")
        val STATUS_PRIVACY_JSON = stringPreferencesKey("status_privacy_json")
        val CALL_FAVORITE_UIDS = stringPreferencesKey("call_favorite_uids")
        val MANUAL_UNREAD_CHAT_IDS = stringPreferencesKey("manual_unread_chat_ids")
        val BROADCAST_LISTS_JSON = stringPreferencesKey("broadcast_lists_json")
        val SCHEDULED_MESSAGES_JSON = stringPreferencesKey("scheduled_messages_json")
        val PER_CHAT_THEMES_JSON = stringPreferencesKey("per_chat_themes_json")
        val PER_CHAT_NOTIFS_JSON = stringPreferencesKey("per_chat_notifs_json")
        val DEFAULT_DISAPPEARING_HOURS = stringPreferencesKey("default_disappearing_hours")
        val CHAT_TASKS_JSON = stringPreferencesKey("chat_tasks_json")
        val NOTIFICATION_CENTER_JSON = stringPreferencesKey("notification_center_json")
        val AVATAR_IDENTITY_JSON = stringPreferencesKey("avatar_identity_json")
        val SCHEDULED_CALLS_JSON = stringPreferencesKey("scheduled_calls_json")
        val DATA_ACCESSIBILITY_JSON = stringPreferencesKey("data_accessibility_json")
        val SECURITY_AUDIT_JSON = stringPreferencesKey("security_audit_json")
        val SAVED_ACCOUNTS_JSON = stringPreferencesKey("saved_accounts_json")
        val REACTION_PALETTE_JSON = stringPreferencesKey("reaction_palette_json")
        val RESTRICTED_CHAT_IDS = stringPreferencesKey("restricted_chat_ids")
        val TRUSTED_CHAT_IDS = stringPreferencesKey("trusted_chat_ids")
        val MUTED_STATUS_UIDS = stringPreferencesKey("muted_status_uids")
        val PERSONAL_NOTES_JSON = stringPreferencesKey("personal_notes_json")
        val MESSAGE_SNIPPETS_JSON = stringPreferencesKey("message_snippets_json")
        val FOCUS_MOOD_JSON = stringPreferencesKey("focus_mood_json")
    }

    val themeMode: Flow<ThemeMode> = context.darkChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    val language: Flow<AppLanguage> = context.darkChatDataStore.data.map { prefs ->
        AppLanguage.fromStored(prefs[Keys.LANGUAGE])
    }

    val chatFontScale: Flow<ChatFontScale> = context.darkChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.CHAT_FONT_SCALE] ?: ChatFontScale.MEDIUM.name
        ChatFontScale.entries.firstOrNull { it.name == raw } ?: ChatFontScale.MEDIUM
    }

    val chatWallpaperStyle: Flow<ChatWallpaperStyle> = context.darkChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.CHAT_WALLPAPER_STYLE] ?: ChatWallpaperStyle.DEFAULT.name
        ChatWallpaperStyle.entries.firstOrNull { it.name == raw } ?: ChatWallpaperStyle.DEFAULT
    }

    val enterIsSend: Flow<Boolean> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.ENTER_IS_SEND] ?: false
    }

    val mediaAutoDownload: Flow<String> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.MEDIA_AUTO_DOWNLOAD] ?: "wifi"
    }

    val msgNotifEnabled: Flow<Boolean> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.MSG_NOTIF_ENABLED] ?: true
    }

    val groupNotifEnabled: Flow<Boolean> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.GROUP_NOTIF_ENABLED] ?: true
    }

    val callNotifEnabled: Flow<Boolean> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.CALL_NOTIF_ENABLED] ?: true
    }

    val notifVibrate: Flow<Boolean> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.NOTIF_VIBRATE] ?: true
    }

    val guestModeActive: Flow<Boolean> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.GUEST_MODE_ACTIVE] ?: false
    }

    val guestDisplayName: Flow<String> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.GUEST_DISPLAY_NAME] ?: ""
    }

    val guestAvatarColor: Flow<String> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.GUEST_AVATAR_COLOR] ?: "#0EA5E9"
    }

    val guestNotesJson: Flow<String> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.GUEST_NOTES_JSON] ?: "[]"
    }

    val serverUrl: Flow<String> = context.darkChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.SERVER_URL].orEmpty()
        ServerApiClient.normalizeServerUrl(raw.ifBlank { ServerApiClient.DEFAULT_SERVER_URL })
    }

    val savedSession: Flow<AuthSession> = context.darkChatDataStore.data.map { prefs ->
        AuthSession(
            token = prefs[Keys.AUTH_TOKEN].orEmpty(),
            userId = prefs[Keys.AUTH_USER_ID].orEmpty(),
            email = prefs[Keys.AUTH_EMAIL].orEmpty(),
            isAdmin = prefs[Keys.AUTH_IS_ADMIN] ?: false,
            isOwner = prefs[Keys.AUTH_IS_OWNER] ?: false
        )
    }

    val appLockPinHash: Flow<String> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.APP_LOCK_PIN_HASH].orEmpty()
    }

    val lockedChatIds: Flow<Set<String>> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.LOCKED_CHAT_IDS].orEmpty().split(",").filter { it.isNotBlank() }.toSet()
    }

    val aiEnabled: Flow<Boolean> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.AI_ENABLED] ?: true
    }

    val keepChatsArchived: Flow<Boolean> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.KEEP_CHATS_ARCHIVED] ?: true
    }

    val lastSyncTs: Flow<Long> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.LAST_SYNC_TS]?.toLongOrNull() ?: System.currentTimeMillis()
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.darkChatDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.darkChatDataStore.edit { it[Keys.LANGUAGE] = lang.name }
    }

    suspend fun setChatFontScale(scale: ChatFontScale) {
        context.darkChatDataStore.edit { it[Keys.CHAT_FONT_SCALE] = scale.name }
    }

    suspend fun setChatWallpaperStyle(style: ChatWallpaperStyle) {
        context.darkChatDataStore.edit { it[Keys.CHAT_WALLPAPER_STYLE] = style.name }
    }

    suspend fun setEnterIsSend(enabled: Boolean) {
        context.darkChatDataStore.edit { it[Keys.ENTER_IS_SEND] = enabled }
    }

    suspend fun setMediaAutoDownload(mode: String) {
        context.darkChatDataStore.edit { it[Keys.MEDIA_AUTO_DOWNLOAD] = mode }
    }

    suspend fun setMsgNotifEnabled(enabled: Boolean) {
        context.darkChatDataStore.edit { it[Keys.MSG_NOTIF_ENABLED] = enabled }
    }

    suspend fun setGroupNotifEnabled(enabled: Boolean) {
        context.darkChatDataStore.edit { it[Keys.GROUP_NOTIF_ENABLED] = enabled }
    }

    suspend fun setCallNotifEnabled(enabled: Boolean) {
        context.darkChatDataStore.edit { it[Keys.CALL_NOTIF_ENABLED] = enabled }
    }

    suspend fun setNotifVibrate(enabled: Boolean) {
        context.darkChatDataStore.edit { it[Keys.NOTIF_VIBRATE] = enabled }
    }

    suspend fun resetNotificationSettings() {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.MSG_NOTIF_ENABLED] = true
            prefs[Keys.GROUP_NOTIF_ENABLED] = true
            prefs[Keys.CALL_NOTIF_ENABLED] = true
            prefs[Keys.NOTIF_VIBRATE] = true
        }
    }

    suspend fun setGuestMode(active: Boolean, displayName: String? = null) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.GUEST_MODE_ACTIVE] = active
            if (!displayName.isNullOrBlank()) {
                prefs[Keys.GUEST_DISPLAY_NAME] = displayName.trim().take(32)
            }
        }
    }

    suspend fun setGuestProfile(displayName: String, avatarColorHex: String) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.GUEST_DISPLAY_NAME] = displayName.trim().take(32)
            prefs[Keys.GUEST_AVATAR_COLOR] = avatarColorHex
        }
    }

    suspend fun setGuestNotesJson(json: String) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.GUEST_NOTES_JSON] = json
        }
    }

    suspend fun setServerUrl(url: String) {
        val clean = ServerApiClient.normalizeServerUrl(url)
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = clean
        }
    }

    suspend fun saveSession(session: AuthSession) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.AUTH_TOKEN] = session.token
            prefs[Keys.AUTH_USER_ID] = session.userId
            prefs[Keys.AUTH_EMAIL] = session.email
            prefs[Keys.AUTH_IS_ADMIN] = session.isAdmin
            prefs[Keys.AUTH_IS_OWNER] = session.isOwner
        }
    }

    suspend fun clearSession() {
        context.darkChatDataStore.edit { prefs ->
            prefs.remove(Keys.AUTH_TOKEN)
            prefs.remove(Keys.AUTH_USER_ID)
            prefs.remove(Keys.AUTH_EMAIL)
            prefs.remove(Keys.AUTH_IS_ADMIN)
            prefs.remove(Keys.AUTH_IS_OWNER)
        }
    }

    suspend fun setAppLockPinHash(hash: String) {
        context.darkChatDataStore.edit { prefs ->
            if (hash.isBlank()) prefs.remove(Keys.APP_LOCK_PIN_HASH)
            else prefs[Keys.APP_LOCK_PIN_HASH] = hash
        }
    }

    suspend fun setLockedChatIds(ids: Set<String>) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.LOCKED_CHAT_IDS] = ids.joinToString(",")
        }
    }

    suspend fun setAiEnabled(enabled: Boolean) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.AI_ENABLED] = enabled
        }
    }

    suspend fun setKeepChatsArchived(keep: Boolean) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.KEEP_CHATS_ARCHIVED] = keep
        }
    }

    suspend fun setLastSyncTs(ts: Long) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_TS] = ts.toString()
        }
    }

    val quickReplies: Flow<List<String>> = context.darkChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.QUICK_REPLIES_JSON].orEmpty()
        if (raw.isBlank()) {
            emptyList()
        } else {
            runCatching {
                val arr = org.json.JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }.getOrDefault(emptyList())
        }
    }

    suspend fun saveQuickReplies(items: List<String>) {
        val arr = org.json.JSONArray()
        items.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(20).forEach { arr.put(it) }
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.QUICK_REPLIES_JSON] = arr.toString()
        }
    }

    val customLists: Flow<List<CustomChatList>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeCustomLists(prefs[Keys.CUSTOM_LISTS_JSON].orEmpty())
    }

    suspend fun saveCustomLists(lists: List<CustomChatList>) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_LISTS_JSON] = WorkspaceCodecs.encodeCustomLists(lists)
        }
    }

    val chatLabels: Flow<List<ChatLabel>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeChatLabels(prefs[Keys.CHAT_LABELS_JSON].orEmpty())
    }

    suspend fun saveChatLabels(labels: List<ChatLabel>) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.CHAT_LABELS_JSON] = WorkspaceCodecs.encodeChatLabels(labels)
        }
    }

    val businessProfile: Flow<BusinessProfileData> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeBusinessProfile(prefs[Keys.BUSINESS_PROFILE_JSON].orEmpty())
    }

    suspend fun saveBusinessProfile(profile: BusinessProfileData) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.BUSINESS_PROFILE_JSON] = WorkspaceCodecs.encodeBusinessProfile(profile)
        }
    }

    val businessCatalog: Flow<List<CatalogItem>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeCatalog(prefs[Keys.BUSINESS_CATALOG_JSON].orEmpty())
    }

    suspend fun saveBusinessCatalog(items: List<CatalogItem>) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.BUSINESS_CATALOG_JSON] = WorkspaceCodecs.encodeCatalog(items)
        }
    }

    val businessAutomation: Flow<BusinessAutomationConfig> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeBusinessAutomation(prefs[Keys.BUSINESS_AUTOMATION_JSON].orEmpty())
    }

    suspend fun saveBusinessAutomation(cfg: BusinessAutomationConfig) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.BUSINESS_AUTOMATION_JSON] = WorkspaceCodecs.encodeBusinessAutomation(cfg)
        }
    }

    val statusPrivacy: Flow<StatusPrivacyConfig> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeStatusPrivacy(prefs[Keys.STATUS_PRIVACY_JSON].orEmpty())
    }

    suspend fun saveStatusPrivacy(cfg: StatusPrivacyConfig) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.STATUS_PRIVACY_JSON] = WorkspaceCodecs.encodeStatusPrivacy(cfg)
        }
    }

    val callFavoriteUids: Flow<Set<String>> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.CALL_FAVORITE_UIDS].orEmpty().split(",").filter { it.isNotBlank() }.toSet()
    }

    suspend fun setCallFavoriteUids(uids: Set<String>) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.CALL_FAVORITE_UIDS] = uids.joinToString(",")
        }
    }

    val manualUnreadChatIds: Flow<Set<String>> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.MANUAL_UNREAD_CHAT_IDS].orEmpty().split(",").filter { it.isNotBlank() }.toSet()
    }

    suspend fun setManualUnreadChatIds(ids: Set<String>) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.MANUAL_UNREAD_CHAT_IDS] = ids.joinToString(",")
        }
    }

    val broadcastLists: Flow<List<BroadcastList>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeBroadcastLists(prefs[Keys.BROADCAST_LISTS_JSON].orEmpty())
    }

    suspend fun saveBroadcastLists(lists: List<BroadcastList>) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.BROADCAST_LISTS_JSON] = WorkspaceCodecs.encodeBroadcastLists(lists)
        }
    }

    val scheduledMessages: Flow<List<ScheduledMessageItem>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeScheduledMessages(prefs[Keys.SCHEDULED_MESSAGES_JSON].orEmpty())
    }

    suspend fun saveScheduledMessages(items: List<ScheduledMessageItem>) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.SCHEDULED_MESSAGES_JSON] = WorkspaceCodecs.encodeScheduledMessages(items)
        }
    }

    val perChatThemes: Flow<Map<String, String>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodePerChatThemes(prefs[Keys.PER_CHAT_THEMES_JSON].orEmpty())
    }

    suspend fun setChatTheme(conversationId: String, themeKey: String) {
        context.darkChatDataStore.edit { prefs ->
            val current = WorkspaceCodecs.decodePerChatThemes(prefs[Keys.PER_CHAT_THEMES_JSON].orEmpty()).toMutableMap()
            if (themeKey.isBlank() || themeKey == "classic") current.remove(conversationId)
            else current[conversationId] = themeKey
            prefs[Keys.PER_CHAT_THEMES_JSON] = WorkspaceCodecs.encodePerChatThemes(current)
        }
    }

    val perChatNotifs: Flow<Map<String, ChatNotificationPref>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodePerChatNotifs(prefs[Keys.PER_CHAT_NOTIFS_JSON].orEmpty())
    }

    suspend fun setChatNotificationPref(pref: ChatNotificationPref) {
        context.darkChatDataStore.edit { prefs ->
            val current = WorkspaceCodecs.decodePerChatNotifs(prefs[Keys.PER_CHAT_NOTIFS_JSON].orEmpty()).toMutableMap()
            val isDefault = pref.muteUntilMillis == 0L && pref.highPriority && pref.vibrate && pref.showPreview
            if (isDefault) current.remove(pref.conversationId)
            else current[pref.conversationId] = pref
            prefs[Keys.PER_CHAT_NOTIFS_JSON] = WorkspaceCodecs.encodePerChatNotifs(current)
        }
    }

    val defaultDisappearingHours: Flow<Long> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_DISAPPEARING_HOURS]?.toLongOrNull() ?: 0L
    }

    suspend fun setDefaultDisappearingHours(hours: Long) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_DISAPPEARING_HOURS] = hours.coerceAtLeast(0L).toString()
        }
    }

    val chatTasks: Flow<List<ChatTaskItem>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeChatTasks(prefs[Keys.CHAT_TASKS_JSON].orEmpty())
    }

    suspend fun saveChatTasks(items: List<ChatTaskItem>) {
        context.darkChatDataStore.edit { it[Keys.CHAT_TASKS_JSON] = WorkspaceCodecs.encodeChatTasks(items) }
    }

    val notificationCenter: Flow<NotificationCenterConfig> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeNotificationCenter(prefs[Keys.NOTIFICATION_CENTER_JSON].orEmpty())
    }

    suspend fun saveNotificationCenter(cfg: NotificationCenterConfig) {
        context.darkChatDataStore.edit { it[Keys.NOTIFICATION_CENTER_JSON] = WorkspaceCodecs.encodeNotificationCenter(cfg) }
    }

    val avatarIdentity: Flow<AvatarIdentityConfig> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeAvatarIdentity(prefs[Keys.AVATAR_IDENTITY_JSON].orEmpty())
    }

    suspend fun saveAvatarIdentity(cfg: AvatarIdentityConfig) {
        context.darkChatDataStore.edit { it[Keys.AVATAR_IDENTITY_JSON] = WorkspaceCodecs.encodeAvatarIdentity(cfg) }
    }

    val scheduledCalls: Flow<List<ScheduledCallItem>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeScheduledCalls(prefs[Keys.SCHEDULED_CALLS_JSON].orEmpty())
    }

    suspend fun saveScheduledCalls(items: List<ScheduledCallItem>) {
        context.darkChatDataStore.edit { it[Keys.SCHEDULED_CALLS_JSON] = WorkspaceCodecs.encodeScheduledCalls(items) }
    }

    val dataAccessibility: Flow<DataAndAccessibilityConfig> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeDataAccessibility(prefs[Keys.DATA_ACCESSIBILITY_JSON].orEmpty())
    }

    suspend fun saveDataAccessibility(cfg: DataAndAccessibilityConfig) {
        context.darkChatDataStore.edit { it[Keys.DATA_ACCESSIBILITY_JSON] = WorkspaceCodecs.encodeDataAccessibility(cfg) }
    }

    val securityAudit: Flow<List<SecurityAuditEntry>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeSecurityAudit(prefs[Keys.SECURITY_AUDIT_JSON].orEmpty())
    }

    suspend fun appendSecurityAudit(action: String, detail: String = "") {
        context.darkChatDataStore.edit { prefs ->
            val current = WorkspaceCodecs.decodeSecurityAudit(prefs[Keys.SECURITY_AUDIT_JSON].orEmpty())
            val next = listOf(
                SecurityAuditEntry(
                    id = "sec_${System.currentTimeMillis()}_${action.hashCode()}",
                    action = action,
                    detail = detail,
                    timestampMillis = System.currentTimeMillis()
                )
            ) + current
            prefs[Keys.SECURITY_AUDIT_JSON] = WorkspaceCodecs.encodeSecurityAudit(next.take(50))
        }
    }

    suspend fun clearSecurityAudit() {
        context.darkChatDataStore.edit { it.remove(Keys.SECURITY_AUDIT_JSON) }
    }

    val savedAccounts: Flow<List<SavedAccountBookmark>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeSavedAccounts(prefs[Keys.SAVED_ACCOUNTS_JSON].orEmpty())
    }

    suspend fun saveAccountsRegistry(items: List<SavedAccountBookmark>) {
        context.darkChatDataStore.edit { it[Keys.SAVED_ACCOUNTS_JSON] = WorkspaceCodecs.encodeSavedAccounts(items) }
    }

    val reactionPalette: Flow<List<String>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeReactionPalette(prefs[Keys.REACTION_PALETTE_JSON].orEmpty())
    }

    suspend fun saveReactionPalette(items: List<String>) {
        context.darkChatDataStore.edit { it[Keys.REACTION_PALETTE_JSON] = WorkspaceCodecs.encodeReactionPalette(items) }
    }

    val restrictedChatIds: Flow<Set<String>> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.RESTRICTED_CHAT_IDS].orEmpty().split(",").filter { it.isNotBlank() }.toSet()
    }

    suspend fun setRestrictedChatIds(ids: Set<String>) {
        context.darkChatDataStore.edit { it[Keys.RESTRICTED_CHAT_IDS] = ids.joinToString(",") }
    }

    val trustedChatIds: Flow<Set<String>> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.TRUSTED_CHAT_IDS].orEmpty().split(",").filter { it.isNotBlank() }.toSet()
    }

    suspend fun setTrustedChatIds(ids: Set<String>) {
        context.darkChatDataStore.edit { it[Keys.TRUSTED_CHAT_IDS] = ids.joinToString(",") }
    }

    val mutedStatusUids: Flow<Set<String>> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.MUTED_STATUS_UIDS].orEmpty().split(",").filter { it.isNotBlank() }.toSet()
    }

    suspend fun setMutedStatusUids(uids: Set<String>) {
        context.darkChatDataStore.edit { it[Keys.MUTED_STATUS_UIDS] = uids.joinToString(",") }
    }

    val personalNotes: Flow<List<PersonalNoteItem>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodePersonalNotes(prefs[Keys.PERSONAL_NOTES_JSON].orEmpty())
    }

    suspend fun savePersonalNotes(items: List<PersonalNoteItem>) {
        context.darkChatDataStore.edit { it[Keys.PERSONAL_NOTES_JSON] = WorkspaceCodecs.encodePersonalNotes(items) }
    }

    val messageSnippets: Flow<List<MessageSnippetItem>> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeMessageSnippets(prefs[Keys.MESSAGE_SNIPPETS_JSON].orEmpty())
    }

    suspend fun saveMessageSnippets(items: List<MessageSnippetItem>) {
        context.darkChatDataStore.edit { it[Keys.MESSAGE_SNIPPETS_JSON] = WorkspaceCodecs.encodeMessageSnippets(items) }
    }

    val focusMood: Flow<FocusMoodConfig> = context.darkChatDataStore.data.map { prefs ->
        WorkspaceCodecs.decodeFocusMood(prefs[Keys.FOCUS_MOOD_JSON].orEmpty())
    }

    suspend fun saveFocusMood(cfg: FocusMoodConfig) {
        context.darkChatDataStore.edit { it[Keys.FOCUS_MOOD_JSON] = WorkspaceCodecs.encodeFocusMood(cfg) }
    }

    /**
     * Exports a portable local workspace backup (v5).
     * Never exports auth tokens or PIN hashes.
     */
    suspend fun exportLocalBackupJson(): String {
        var snapshot = org.json.JSONObject()
        context.darkChatDataStore.edit { prefs ->
            snapshot = org.json.JSONObject().apply {
                put("schemaVersion", 5)
                put("exportedAt", System.currentTimeMillis())
                put("themeMode", prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
                put("language", prefs[Keys.LANGUAGE] ?: AppLanguage.AR.name)
                put("chatFontScale", prefs[Keys.CHAT_FONT_SCALE] ?: ChatFontScale.MEDIUM.name)
                put("chatWallpaperStyle", prefs[Keys.CHAT_WALLPAPER_STYLE] ?: ChatWallpaperStyle.DEFAULT.name)
                put("keepChatsArchived", prefs[Keys.KEEP_CHATS_ARCHIVED] ?: true)
                put("enterIsSend", prefs[Keys.ENTER_IS_SEND] ?: false)
                put("mediaAutoDownload", prefs[Keys.MEDIA_AUTO_DOWNLOAD] ?: "wifi")
                put("quickRepliesJson", prefs[Keys.QUICK_REPLIES_JSON].orEmpty())
                put("customListsJson", prefs[Keys.CUSTOM_LISTS_JSON].orEmpty())
                put("chatLabelsJson", prefs[Keys.CHAT_LABELS_JSON].orEmpty())
                put("businessProfileJson", prefs[Keys.BUSINESS_PROFILE_JSON].orEmpty())
                put("businessCatalogJson", prefs[Keys.BUSINESS_CATALOG_JSON].orEmpty())
                put("businessAutomationJson", prefs[Keys.BUSINESS_AUTOMATION_JSON].orEmpty())
                put("statusPrivacyJson", prefs[Keys.STATUS_PRIVACY_JSON].orEmpty())
                put("callFavoriteUids", prefs[Keys.CALL_FAVORITE_UIDS].orEmpty())
                put("broadcastListsJson", prefs[Keys.BROADCAST_LISTS_JSON].orEmpty())
                put("scheduledMessagesJson", prefs[Keys.SCHEDULED_MESSAGES_JSON].orEmpty())
                put("perChatThemesJson", prefs[Keys.PER_CHAT_THEMES_JSON].orEmpty())
                put("perChatNotifsJson", prefs[Keys.PER_CHAT_NOTIFS_JSON].orEmpty())
                put("defaultDisappearingHours", prefs[Keys.DEFAULT_DISAPPEARING_HOURS]?.toLongOrNull() ?: 0L)
                put("chatTasksJson", prefs[Keys.CHAT_TASKS_JSON].orEmpty())
                put("notificationCenterJson", prefs[Keys.NOTIFICATION_CENTER_JSON].orEmpty())
                put("avatarIdentityJson", prefs[Keys.AVATAR_IDENTITY_JSON].orEmpty())
                put("scheduledCallsJson", prefs[Keys.SCHEDULED_CALLS_JSON].orEmpty())
                put("dataAccessibilityJson", prefs[Keys.DATA_ACCESSIBILITY_JSON].orEmpty())
                put("reactionPaletteJson", prefs[Keys.REACTION_PALETTE_JSON].orEmpty())
                put("restrictedChatIds", prefs[Keys.RESTRICTED_CHAT_IDS].orEmpty())
                put("trustedChatIds", prefs[Keys.TRUSTED_CHAT_IDS].orEmpty())
                put("mutedStatusUids", prefs[Keys.MUTED_STATUS_UIDS].orEmpty())
                put("personalNotesJson", prefs[Keys.PERSONAL_NOTES_JSON].orEmpty())
                put("messageSnippetsJson", prefs[Keys.MESSAGE_SNIPPETS_JSON].orEmpty())
                put("focusMoodJson", prefs[Keys.FOCUS_MOOD_JSON].orEmpty())
            }
        }
        return snapshot.toString(2)
    }

    suspend fun restoreLocalBackupJson(raw: String): Result<Int> = runCatching {
        val obj = org.json.JSONObject(raw.trim())
        val version = obj.optInt("schemaVersion", -1)
        require(version >= 1) { "Invalid backup format" }
        var restoredKeys = 0
        context.darkChatDataStore.edit { prefs ->
            obj.optString("themeMode").takeIf { it.isNotBlank() }?.let { prefs[Keys.THEME_MODE] = it; restoredKeys++ }
            obj.optString("language").takeIf { it.isNotBlank() }?.let { prefs[Keys.LANGUAGE] = it; restoredKeys++ }
            obj.optString("chatFontScale").takeIf { it.isNotBlank() }?.let { prefs[Keys.CHAT_FONT_SCALE] = it; restoredKeys++ }
            obj.optString("chatWallpaperStyle").takeIf { it.isNotBlank() }?.let { prefs[Keys.CHAT_WALLPAPER_STYLE] = it; restoredKeys++ }
            if (obj.has("keepChatsArchived")) { prefs[Keys.KEEP_CHATS_ARCHIVED] = obj.optBoolean("keepChatsArchived", true); restoredKeys++ }
            if (obj.has("enterIsSend")) { prefs[Keys.ENTER_IS_SEND] = obj.optBoolean("enterIsSend", false); restoredKeys++ }
            obj.optString("mediaAutoDownload").takeIf { it.isNotBlank() }?.let { prefs[Keys.MEDIA_AUTO_DOWNLOAD] = it; restoredKeys++ }
            obj.optString("quickRepliesJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.QUICK_REPLIES_JSON] = it; restoredKeys++ }
            obj.optString("customListsJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.CUSTOM_LISTS_JSON] = it; restoredKeys++ }
            obj.optString("chatLabelsJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.CHAT_LABELS_JSON] = it; restoredKeys++ }
            obj.optString("businessProfileJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.BUSINESS_PROFILE_JSON] = it; restoredKeys++ }
            obj.optString("businessCatalogJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.BUSINESS_CATALOG_JSON] = it; restoredKeys++ }
            obj.optString("businessAutomationJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.BUSINESS_AUTOMATION_JSON] = it; restoredKeys++ }
            obj.optString("statusPrivacyJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.STATUS_PRIVACY_JSON] = it; restoredKeys++ }
            if (obj.has("callFavoriteUids")) { prefs[Keys.CALL_FAVORITE_UIDS] = obj.optString("callFavoriteUids"); restoredKeys++ }
            obj.optString("broadcastListsJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.BROADCAST_LISTS_JSON] = it; restoredKeys++ }
            obj.optString("scheduledMessagesJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.SCHEDULED_MESSAGES_JSON] = it; restoredKeys++ }
            obj.optString("perChatThemesJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.PER_CHAT_THEMES_JSON] = it; restoredKeys++ }
            obj.optString("perChatNotifsJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.PER_CHAT_NOTIFS_JSON] = it; restoredKeys++ }
            if (obj.has("defaultDisappearingHours")) { prefs[Keys.DEFAULT_DISAPPEARING_HOURS] = obj.optLong("defaultDisappearingHours", 0L).toString(); restoredKeys++ }
            obj.optString("chatTasksJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.CHAT_TASKS_JSON] = it; restoredKeys++ }
            obj.optString("notificationCenterJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.NOTIFICATION_CENTER_JSON] = it; restoredKeys++ }
            obj.optString("avatarIdentityJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.AVATAR_IDENTITY_JSON] = it; restoredKeys++ }
            obj.optString("scheduledCallsJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.SCHEDULED_CALLS_JSON] = it; restoredKeys++ }
            obj.optString("dataAccessibilityJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.DATA_ACCESSIBILITY_JSON] = it; restoredKeys++ }
            obj.optString("reactionPaletteJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.REACTION_PALETTE_JSON] = it; restoredKeys++ }
            if (obj.has("restrictedChatIds")) { prefs[Keys.RESTRICTED_CHAT_IDS] = obj.optString("restrictedChatIds"); restoredKeys++ }
            if (obj.has("trustedChatIds")) { prefs[Keys.TRUSTED_CHAT_IDS] = obj.optString("trustedChatIds"); restoredKeys++ }
            if (obj.has("mutedStatusUids")) { prefs[Keys.MUTED_STATUS_UIDS] = obj.optString("mutedStatusUids"); restoredKeys++ }
            obj.optString("personalNotesJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.PERSONAL_NOTES_JSON] = it; restoredKeys++ }
            obj.optString("messageSnippetsJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.MESSAGE_SNIPPETS_JSON] = it; restoredKeys++ }
            obj.optString("focusMoodJson").takeIf { it.isNotBlank() }?.let { prefs[Keys.FOCUS_MOOD_JSON] = it; restoredKeys++ }
        }
        restoredKeys
    }
}
