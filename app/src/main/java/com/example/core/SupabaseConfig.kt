package com.example.core

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Central Supabase client configuration (pre-populated directly inside this file
 * per user preference). Contains only the public publishable client key
 * (never a service_role secret key). All data access is enforced by PostgreSQL RLS.
 */
object SupabaseConfig {
    const val DEFAULT_SUPABASE_URL = "https://ohkhvnygwqsezlljamao.supabase.co"
    const val DEFAULT_SUPABASE_ANON_KEY = "sb_publishable_b7aeKtJYF_veXisHDVlqUQ_CObhZA6V"
    const val ADMIN_OWNER_EMAIL = "darkshinra154@gmail.com"

    @Volatile
    var url: String = DEFAULT_SUPABASE_URL
        private set

    @Volatile
    var anonKey: String = DEFAULT_SUPABASE_ANON_KEY
        private set

    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .pingInterval(25, TimeUnit.SECONDS)
            .build()
    }

    fun applyOverrides(customUrl: String?, customKey: String?) {
        url = customUrl?.trim()?.trimEnd('/')?.takeIf { it.startsWith("https://") }
            ?: DEFAULT_SUPABASE_URL
        anonKey = customKey?.trim()?.takeIf { it.length >= 16 }
            ?: DEFAULT_SUPABASE_ANON_KEY
    }

    fun maskedKey(): String {
        val k = anonKey
        return if (k.length > 18) "${k.take(14)}...${k.takeLast(6)}" else "Configured"
    }

    fun realtimeWebSocketUrl(): String {
        val wsBase = url.replaceFirst("https://", "wss://").replaceFirst("http://", "ws://")
        return "$wsBase/realtime/v1/websocket?apikey=$anonKey&vsn=1.0.0"
    }

    data class HealthReport(
        val authReachable: Boolean,
        val authDetail: String,
        val restReachable: Boolean,
        val schemaReady: Boolean,
        val restDetail: String
    )

    suspend fun checkHealth(accessToken: String? = null): HealthReport = withContext(Dispatchers.IO) {
        val authReq = Request.Builder()
            .url("$url/auth/v1/health")
            .header("apikey", anonKey)
            .get()
            .build()
        val (authOk, authMsg) = try {
            httpClient.newCall(authReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    val ver = try { JSONObject(body).optString("version", "OK") } catch (_: Exception) { "OK" }
                    true to "GoTrue Online ($ver)"
                } else {
                    false to "HTTP ${resp.code}"
                }
            }
        } catch (e: Exception) {
            false to (e.localizedMessage ?: "Network error")
        }

        val bearer = accessToken?.takeIf { it.isNotBlank() } ?: anonKey
        val restReq = Request.Builder()
            .url("$url/rest/v1/profiles?select=user_id&limit=1")
            .header("apikey", anonKey)
            .header("Authorization", "Bearer $bearer")
            .get()
            .build()
        val (restOk, schemaOk, restMsg) = try {
            httpClient.newCall(restReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                when {
                    resp.isSuccessful -> Triple(true, true, "RLS & tables ready")
                    resp.code == 404 || body.contains("PGRST205") || body.contains("42P01") ->
                        Triple(true, false, "Connected — run supabase_schema.sql in SQL Editor")
                    resp.code == 401 || resp.code == 403 ->
                        Triple(true, true, "Connected — RLS active (sign in to read)")
                    else -> Triple(false, false, "HTTP ${resp.code}: ${body.take(80)}")
                }
            }
        } catch (e: Exception) {
            Triple(false, false, e.localizedMessage ?: "Network error")
        }

        HealthReport(authOk, authMsg, restOk, schemaOk, restMsg)
    }
}
