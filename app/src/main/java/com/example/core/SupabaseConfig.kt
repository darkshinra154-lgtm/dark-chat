package com.example.core

import com.example.BuildConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun currentIsoTimestamp(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date())
}

object SupabaseConfig {
    val url: String
        get() = runCatching { BuildConfig.SUPABASE_URL.trim().trimEnd('/') }.getOrDefault("")

    val anonKey: String
        get() = runCatching { BuildConfig.SUPABASE_ANON_KEY.trim() }.getOrDefault("")

    val isConfigured: Boolean
        get() = url.startsWith("http") &&
            anonKey.length > 20 &&
            !url.contains("YOUR_SUPABASE_URL", ignoreCase = true) &&
            !anonKey.contains("YOUR_SUPABASE_ANON_KEY", ignoreCase = true)

    val authUrl: String get() = "$url/auth/v1"
    val restUrl: String get() = "$url/rest/v1"

    val realtimeWsUrl: String
        get() {
            val wsBase = when {
                url.startsWith("https://") -> "wss://" + url.removePrefix("https://")
                url.startsWith("http://") -> "ws://" + url.removePrefix("http://")
                else -> url
            }
            return "$wsBase/realtime/v1/websocket?apikey=$anonKey&vsn=1.0.0"
        }
}
