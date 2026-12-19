package com.example.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun currentIsoTimestamp(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date())
}

/**
 * Direct Supabase client configuration (public URL + publishable client key).
 * Never place a service_role / sb_secret_ key in the Android app.
 * All data access is enforced server-side via PostgreSQL Row Level Security (supabase/schema.sql).
 */
object SupabaseConfig {
    const val SUPABASE_URL: String = "https://ohkhvnygwqsezlljamao.supabase.co"
    const val SUPABASE_ANON_KEY: String = "sb_publishable_b7aeKtJYF_veXisHDVlqUQ_CObhZA6V"

    val url: String
        get() = SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = SUPABASE_ANON_KEY.trim()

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
