package com.digitalchat.admin.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.adminDataStore by preferencesDataStore(name = "digital_chat_admin_prefs")

class AdminPreferences(private val context: Context) {

    companion object {
        const val DEFAULT_SERVER_URL = "https://composure-hatchet-parasail.ngrok-free.dev"
        private val KEY_SERVER_URL = stringPreferencesKey("server_url")
        private val KEY_TOKEN = stringPreferencesKey("session_token")
        private val KEY_USER_ID = stringPreferencesKey("owner_uid")
        private val KEY_EMAIL = stringPreferencesKey("owner_email")
        private val KEY_NAME = stringPreferencesKey("owner_name")
        private val KEY_IS_OWNER = booleanPreferencesKey("is_owner")
        private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
    }

    private val safeData = context.adminDataStore.data.catch { err ->
        if (err is IOException) {
            emit(emptyPreferences())
        } else {
            emit(emptyPreferences())
        }
    }

    val serverUrlFlow: Flow<String> = safeData.map { prefs ->
        prefs[KEY_SERVER_URL].orEmpty().ifBlank { DEFAULT_SERVER_URL }
    }

    val darkModeFlow: Flow<Boolean> = safeData.map { prefs ->
        prefs[KEY_DARK_MODE] ?: true
    }

    val sessionFlow: Flow<OwnerSession?> = safeData.map { prefs ->
        val token = prefs[KEY_TOKEN].orEmpty()
        val email = prefs[KEY_EMAIL].orEmpty()
        val server = prefs[KEY_SERVER_URL].orEmpty().ifBlank { DEFAULT_SERVER_URL }
        if (token.isBlank() || email.isBlank()) {
            null
        } else {
            OwnerSession(
                serverUrl = server,
                token = token,
                userId = prefs[KEY_USER_ID].orEmpty(),
                email = email,
                displayName = prefs[KEY_NAME].orEmpty().ifBlank { "مالك التطبيق" },
                isOwner = prefs[KEY_IS_OWNER] ?: false,
            )
        }
    }

    suspend fun saveSession(session: OwnerSession) {
        runCatching {
            context.adminDataStore.edit { prefs ->
                prefs[KEY_SERVER_URL] = session.serverUrl.trimEnd('/')
                prefs[KEY_TOKEN] = session.token
                prefs[KEY_USER_ID] = session.userId
                prefs[KEY_EMAIL] = session.email
                prefs[KEY_NAME] = session.displayName
                prefs[KEY_IS_OWNER] = session.isOwner
            }
        }
    }

    suspend fun saveServerUrl(url: String) {
        runCatching {
            context.adminDataStore.edit { prefs ->
                prefs[KEY_SERVER_URL] = url.trim().trimEnd('/')
            }
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        runCatching {
            context.adminDataStore.edit { prefs ->
                prefs[KEY_DARK_MODE] = enabled
            }
        }
    }

    suspend fun clearSession() {
        runCatching {
            context.adminDataStore.edit { prefs ->
                prefs.remove(KEY_TOKEN)
                prefs.remove(KEY_USER_ID)
                prefs.remove(KEY_EMAIL)
                prefs.remove(KEY_NAME)
                prefs.remove(KEY_IS_OWNER)
            }
        }
    }
}
