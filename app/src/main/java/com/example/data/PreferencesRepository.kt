package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppLanguage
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
        val PENDING_EMAIL_LINK = stringPreferencesKey("pending_email_link")
        val GUEST_NOTES_JSON = stringPreferencesKey("guest_notes_json")
        val CUSTOM_SUPABASE_URL = stringPreferencesKey("custom_supabase_url")
        val CUSTOM_SUPABASE_KEY = stringPreferencesKey("custom_supabase_key")
    }

    val themeMode: Flow<ThemeMode> = context.darkChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    val language: Flow<AppLanguage> = context.darkChatDataStore.data.map { prefs ->
        val raw = prefs[Keys.LANGUAGE] ?: AppLanguage.AR.name
        AppLanguage.entries.firstOrNull { it.name == raw } ?: AppLanguage.AR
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

    val pendingEmailLink: Flow<String> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.PENDING_EMAIL_LINK] ?: ""
    }

    val guestNotesJson: Flow<String> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.GUEST_NOTES_JSON] ?: "[]"
    }

    val customSupabaseUrl: Flow<String> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_SUPABASE_URL] ?: ""
    }

    val customSupabaseKey: Flow<String> = context.darkChatDataStore.data.map { prefs ->
        prefs[Keys.CUSTOM_SUPABASE_KEY] ?: ""
    }

    suspend fun setCustomSupabase(url: String, key: String) {
        context.darkChatDataStore.edit { prefs ->
            if (url.isBlank()) prefs.remove(Keys.CUSTOM_SUPABASE_URL)
            else prefs[Keys.CUSTOM_SUPABASE_URL] = url.trim().trimEnd('/')
            if (key.isBlank()) prefs.remove(Keys.CUSTOM_SUPABASE_KEY)
            else prefs[Keys.CUSTOM_SUPABASE_KEY] = key.trim()
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.darkChatDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.darkChatDataStore.edit { it[Keys.LANGUAGE] = lang.name }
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

    suspend fun setPendingEmailLink(email: String) {
        context.darkChatDataStore.edit { prefs ->
            if (email.isBlank()) prefs.remove(Keys.PENDING_EMAIL_LINK)
            else prefs[Keys.PENDING_EMAIL_LINK] = email.trim()
        }
    }

    suspend fun setGuestNotesJson(json: String) {
        context.darkChatDataStore.edit { prefs ->
            prefs[Keys.GUEST_NOTES_JSON] = json
        }
    }
}
