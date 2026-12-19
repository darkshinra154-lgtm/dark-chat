package com.example.data

import com.example.core.SupabaseClient
import com.example.core.currentIsoTimestamp
import com.example.core.urlEncode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.UUID

class AuthProfileRepository(private val client: SupabaseClient) {

    fun isVerifiedOwnerAdmin(): Boolean = client.isVerifiedOwnerAdmin()

    private fun currentUid(): String? = client.currentUserId

    private fun nowIso(): String = currentIsoTimestamp()

    suspend fun ensureUserProfileExists(): Result<Unit> = runCatching {
        val uid = currentUid() ?: return@runCatching
        val email = client.currentEmail.orEmpty()
        val existing = client.getSingleOrNull("profiles?id=eq.${urlEncode(uid)}&select=id,display_name,username")
        if (existing != null) return@runCatching

        val rawName = client.currentDisplayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").ifBlank { "Dark Chat User" }
        val baseUsername = rawName.lowercase()
            .replace(Regex("[^a-z0-9_]"), "")
            .take(16)
            .ifBlank { "user" }
        val uniqueSuffix = uid.replace("-", "").take(6).lowercase()
        val username = "${baseUsername}_$uniqueSuffix".take(30)
        val displayName = rawName.take(60)

        val profileBody = JSONObject().apply {
            put("id", uid)
            put("display_name", displayName)
            put("username", username)
            put("bio", "")
            put("email", email.take(120))
            put("photo_url", "")
            put("avatar_color_hex", "#00A884")
            put("account_status", "active")
            put("privacy_last_seen", "everyone")
            put("privacy_photo", "everyone")
            put("privacy_about", "everyone")
            put("privacy_read_receipts", true)
            put("privacy_groups", "everyone")
            put("silence_unknown_calls", false)
            put("online_state", "online")
            put("discoverable", true)
        }
        client.upsert("profiles", "id", profileBody)

        val publicBody = JSONObject().apply {
            put("id", uid)
            put("display_name", displayName)
            put("username", username)
            put("bio", "")
            put("avatar_color_hex", "#00A884")
            put("online_state", "online")
            put("discoverable", true)
        }
        client.upsert("public_profiles", "id", publicBody)
        client.realtime.notifyLocalChange("profiles")
        client.realtime.notifyLocalChange("public_profiles")
    }

    suspend fun checkIsAdmin(): Boolean {
        if (client.isVerifiedOwnerAdmin()) return true
        val uid = currentUid() ?: return false
        return runCatching {
            val row = client.getSingleOrNull("admins?user_id=eq.${urlEncode(uid)}&select=user_id")
            row != null
        }.getOrDefault(false)
    }

    fun observeMyProfile(): Flow<UserProfile?> =
        client.realtime.observeTable("profiles", fallbackPollMs = 30_000L).map {
            val uid = currentUid() ?: return@map null
            val obj = client.getSingleOrNull("profiles?id=eq.${urlEncode(uid)}&select=*")
            obj?.let { UserProfile.fromJson(it) }
        }

    fun observePublicDirectory(): Flow<List<PublicProfile>> =
        client.realtime.observeTable("public_profiles", fallbackPollMs = 30_000L).map {
            val uid = currentUid() ?: return@map emptyList()
            val arr = client.getArray("public_profiles?discoverable=eq.true&order=display_name.asc&limit=100")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val p = PublicProfile.fromJson(arr.getJSONObject(i))
                    if (p.userId != uid) add(p)
                }
            }
        }

    fun observeBlockedUsers(): Flow<List<BlockedUser>> =
        client.realtime.observeTable("blocked_users", fallbackPollMs = 30_000L).map {
            val uid = currentUid() ?: return@map emptyList()
            val arr = client.getArray("blocked_users?owner_id=eq.${urlEncode(uid)}&order=created_at.desc")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(BlockedUser.fromJson(arr.getJSONObject(i)))
            }
        }

    fun observeDevices(): Flow<List<LinkedDevice>> =
        client.realtime.observeTable("linked_devices", fallbackPollMs = 30_000L).map {
            val uid = currentUid() ?: return@map emptyList()
            val arr = client.getArray("linked_devices?owner_id=eq.${urlEncode(uid)}&order=last_active_at.desc")
            buildList(arr.length()) {
                for (i in 0 until arr.length()) add(LinkedDevice.fromJson(arr.getJSONObject(i)))
            }
        }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        colorHex: String
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val cleanName = displayName.trim().take(60)
        require(cleanName.isNotEmpty()) { "Display name required" }
        val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
        require(cleanUsername.length >= 3) { "Username must be at least 3 characters" }
        val cleanBio = bio.trim().take(200)
        val cleanColor = colorHex.ifBlank { "#00A884" }

        val body = JSONObject().apply {
            put("display_name", cleanName)
            put("username", cleanUsername)
            put("bio", cleanBio)
            put("avatar_color_hex", cleanColor)
            put("updated_at", nowIso())
        }
        client.patch("profiles?id=eq.${urlEncode(uid)}", body)

        val pubBody = JSONObject().apply {
            put("id", uid)
            put("display_name", cleanName)
            put("username", cleanUsername)
            put("bio", cleanBio)
            put("avatar_color_hex", cleanColor)
            put("updated_at", nowIso())
        }
        client.upsert("public_profiles", "id", pubBody)
        client.realtime.notifyLocalChange("profiles")
        client.realtime.notifyLocalChange("public_profiles")
    }

    suspend fun updatePrivacy(
        lastSeen: String,
        photo: String,
        about: String,
        readReceipts: Boolean,
        groups: String,
        silenceUnknownCalls: Boolean
    ): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val body = JSONObject().apply {
            put("privacy_last_seen", lastSeen)
            put("privacy_photo", photo)
            put("privacy_about", about)
            put("privacy_read_receipts", readReceipts)
            put("privacy_groups", groups)
            put("silence_unknown_calls", silenceUnknownCalls)
            put("updated_at", nowIso())
        }
        client.patch("profiles?id=eq.${urlEncode(uid)}", body)
        client.realtime.notifyLocalChange("profiles")
    }

    suspend fun blockUser(targetUid: String, displayName: String): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val body = JSONObject().apply {
            put("owner_id", uid)
            put("blocked_uid", targetUid)
            put("display_name", displayName.trim().ifBlank { "User" }.take(60))
        }
        client.upsert("blocked_users", "owner_id,blocked_uid", body)
        client.realtime.notifyLocalChange("blocked_users")
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        client.delete("blocked_users?owner_id=eq.${urlEncode(uid)}&blocked_uid=eq.${urlEncode(blockedUid)}")
        client.realtime.notifyLocalChange("blocked_users")
    }

    suspend fun linkNewDeviceSession(deviceName: String): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        val body = JSONObject().apply {
            put("id", "dev_${UUID.randomUUID().toString().take(12)}")
            put("owner_id", uid)
            put("device_name", deviceName.trim().ifBlank { "Android Device" }.take(80))
            put("platform", "Android")
            put("app_version", "1.0")
            put("active_session", true)
            put("last_active_at", nowIso())
        }
        client.postReturnArray("linked_devices", body, prefer = "return=minimal")
        client.realtime.notifyLocalChange("linked_devices")
    }

    suspend fun revokeDevice(deviceId: String): Result<Unit> = runCatching {
        val uid = currentUid() ?: error("Not authenticated")
        client.delete("linked_devices?id=eq.${urlEncode(deviceId)}&owner_id=eq.${urlEncode(uid)}")
        client.realtime.notifyLocalChange("linked_devices")
    }
}
