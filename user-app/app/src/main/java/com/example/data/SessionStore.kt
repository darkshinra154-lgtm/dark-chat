package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dcDataStore by preferencesDataStore(name = "digital_chat_v3_prefs")

data class LocalSession(
    val serverUrl: String = DEFAULT_SERVER_URL,
    val token: String = "",
    val themeMode: String = "dark",
    val language: String = "ar",
    val appLockPin: String = "",
    val fontScale: String = "normal"
) {
    companion object {
        const val DEFAULT_SERVER_URL = "https://composure-hatchet-parasail.ngrok-free.dev"
    }
}

class SessionStore(private val context: Context) {
    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val TOKEN = stringPreferencesKey("jwt_token")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val APP_LOCK_PIN = stringPreferencesKey("app_lock_pin")
        val FONT_SCALE = stringPreferencesKey("font_scale")
    }

    val sessionFlow: Flow<LocalSession> = context.dcDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { p ->
            LocalSession(
                serverUrl = p[Keys.SERVER_URL]?.trim().orEmpty().ifEmpty { LocalSession.DEFAULT_SERVER_URL },
                token = p[Keys.TOKEN].orEmpty(),
                themeMode = p[Keys.THEME_MODE].orEmpty().ifEmpty { "dark" },
                language = p[Keys.LANGUAGE].orEmpty().ifEmpty { "ar" },
                appLockPin = p[Keys.APP_LOCK_PIN].orEmpty(),
                fontScale = p[Keys.FONT_SCALE].orEmpty().ifEmpty { "normal" }
            )
        }

    suspend fun saveServerUrl(url: String) {
        val cleaned = url.trim().trimEnd('/')
        context.dcDataStore.edit { it[Keys.SERVER_URL] = cleaned }
    }

    suspend fun saveToken(token: String) {
        context.dcDataStore.edit { it[Keys.TOKEN] = token }
    }

    suspend fun saveThemeMode(mode: String) {
        context.dcDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun saveLanguage(lang: String) {
        context.dcDataStore.edit { it[Keys.LANGUAGE] = lang }
    }

    suspend fun saveAppLockPin(pin: String) {
        context.dcDataStore.edit { it[Keys.APP_LOCK_PIN] = pin }
    }

    suspend fun clearToken() {
        context.dcDataStore.edit { it.remove(Keys.TOKEN) }
    }
}
