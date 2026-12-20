package com.example.data

import com.example.core.SupabaseRestClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.time.Instant

class AuthProfileRepository(private val client: SupabaseRestClient) {

    fun isVerifiedOwnerAdmin(): Boolean = client.authManager.session.value?.isAdminOwner() == true

    suspend fun checkIsAdmin(): Boolean {
        if (isVerifiedOwnerAdmin()) return true
        val uid = client.currentUserId() ?: return false
        return try {
            val arr = client.getArray("admins", "user_id=eq.$uid&select=user_id")
            arr.length() > 0
        } catch (_: Exception) {
            false
        }
    }

    suspend fun ensureUserProfileExists(): Result<Unit> = runCatching {
        val session = client.authManager.session.value ?: error("Authentication required")
        val existing = client.getArray("profiles", "user_id=eq.${session.userId}&limit=1")
        if (existing.length() == 0) {
            val fallbackName = session.displayName
                .ifBlank { session.email.substringBefore("@") }
                .ifBlank { session.phone }
                .ifBlank { "Dark Chat User" }
            val username = fallbackName.lowercase()
                .replace(Regex("[^a-z0-9_]"), "")
                .take(18)
                .ifBlank { "user_${session.userId.take(6)}" }
            val row = JSONObject()
                .put("user_id", session.userId)
                .put("display_name", fallbackName)
                .put("username", username)
                .put("bio", "Available on Dark Chat")
                .put("email", session.email.ifBlank { session.phone })
                .put("avatar_color_hex", "#00A884")
                .put("account_status", "active")
                .put("discoverable", true)
            client.insertRow("profiles", row, upsert = true)
        }
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    fun observeMyProfile(): Flow<UserProfile?> = client.observeTable("profiles") {
        val uid = client.currentUserId() ?: return@observeTable null
        val arr = client.getArray("profiles", "user_id=eq.$uid&limit=1")
        if (arr.length() > 0) arr.getJSONObject(0).toUserProfile() else null
    }

    fun observePublicDirectory(): Flow<List<PublicProfile>> = client.observeTable("profiles", pollIntervalMs = 8000L) {
        val arr = client.getArray("profiles", "discoverable=eq.true&order=display_name.asc&limit=100")
        arr.mapObjects { it.toPublicProfile() }
    }

    fun observeBlockedUsers(): Flow<List<BlockedUser>> = client.observeTable("blocked_users", pollIntervalMs = 10000L) {
        val uid = client.currentUserId() ?: return@observeTable emptyList()
        val arr = client.getArray("blocked_users", "owner_id=eq.$uid&order=created_at.desc")
        arr.mapObjects { it.toBlockedUser() }
    }

    fun observeDevices(): Flow<List<LinkedDevice>> = client.observeTable("linked_devices", pollIntervalMs = 12000L) {
        val uid = client.currentUserId() ?: return@observeTable emptyList()
        val arr = client.getArray("linked_devices", "user_id=eq.$uid&order=last_active_at.desc")
        arr.mapObjects { it.toLinkedDevice() }
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarColorHex: String
    ): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val cleanName = displayName.trim().take(60)
        require(cleanName.isNotEmpty()) { "Display name cannot be empty" }
        val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(24)
        val payload = JSONObject()
            .put("display_name", cleanName)
            .put("username", cleanUsername)
            .put("bio", bio.trim().take(200))
            .put("avatar_color_hex", avatarColorHex)
            .put("updated_at", Instant.now().toString())
        client.patchRows("profiles", "user_id=eq.$uid", payload)
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun updatePrivacy(
        lastSeen: String,
        photo: String,
        about: String,
        readReceipts: Boolean,
        groups: String,
        silenceUnknownCalls: Boolean,
        discoverable: Boolean = true
    ): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val payload = JSONObject()
            .put("privacy_last_seen", lastSeen)
            .put("privacy_photo", photo)
            .put("privacy_about", about)
            .put("privacy_read_receipts", readReceipts)
            .put("privacy_groups", groups)
            .put("silence_unknown_calls", silenceUnknownCalls)
            .put("discoverable", discoverable)
            .put("updated_at", Instant.now().toString())
        client.patchRows("profiles", "user_id=eq.$uid", payload)
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun blockUser(targetUid: String, displayName: String): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val payload = JSONObject()
            .put("owner_id", uid)
            .put("blocked_uid", targetUid)
            .put("display_name", displayName.trim().take(60))
        client.insertRow("blocked_users", payload, upsert = true)
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun unblockUser(blockedUid: String): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        client.deleteRows("blocked_users", "owner_id=eq.$uid&blocked_uid=eq.${client.encode(blockedUid)}")
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun linkNewDeviceSession(deviceName: String): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        val clean = deviceName.trim().take(60)
        require(clean.isNotEmpty()) { "Device name cannot be empty" }
        val payload = JSONObject()
            .put("user_id", uid)
            .put("device_name", clean)
            .put("platform", "Android")
            .put("app_version", "2.0")
            .put("active_session", true)
            .put("last_active_at", Instant.now().toString())
        client.insertRow("linked_devices", payload)
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun revokeDevice(deviceId: String): Result<Unit> = runCatching {
        val uid = client.requireUserId()
        client.deleteRows("linked_devices", "id=eq.$deviceId&user_id=eq.$uid")
        Unit
    }.onFailure { if (it is CancellationException) throw it }
}
