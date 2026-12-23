package com.example.data

import com.example.core.AuthSession
import com.example.core.ServerApiClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import org.json.JSONObject

class AuthProfileRepository(private val api: ServerApiClient) {

    fun isVerifiedOwnerAdmin(): Boolean = api.session.value.isOwner

    suspend fun checkIsAdmin(): Boolean = try {
        val resp = api.getJson("/api/me")
        val user = resp.optJSONObject("user")
        val owner = user?.optBoolean("isOwner", false) ?: false
        val admin = user?.optBoolean("isAdmin", false) ?: false
        val current = api.session.value
        if (current.isAuthenticated && (current.isAdmin != admin || current.isOwner != owner)) {
            api.setSession(current.copy(isAdmin = admin, isOwner = owner))
        }
        owner
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        api.session.value.isOwner
    }

    suspend fun ensureUserProfileExists(): Result<Unit> = try {
        api.getJson("/api/me")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeMyProfile(): Flow<UserProfile?> = flow {
        val triggers = merge(
            api.events.filter { it.topic == "profile" || it.topic == "account_status" || it.topic == "refresh_all" }
        ).onStart { emit(com.example.core.ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) {
                emit(null)
            } else {
                val resp = api.getJson("/api/me")
                val userObj = resp.optJSONObject("user")
                emit(userObj?.toUserProfile())
            }
        }
    }

    fun observePublicDirectory(): Flow<List<PublicProfile>> = flow {
        val triggers = api.events
            .filter { it.topic == "directory" || it.topic == "refresh_all" }
            .onStart { emit(com.example.core.ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) {
                emit(emptyList())
            } else {
                val resp = api.getJson("/api/directory")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toPublicProfile() }.orEmpty())
            }
        }
    }

    fun observeBlockedUsers(): Flow<List<BlockedUser>> = flow {
        val triggers = api.events
            .filter { it.topic == "blocked" || it.topic == "refresh_all" }
            .onStart { emit(com.example.core.ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) {
                emit(emptyList())
            } else {
                val resp = api.getJson("/api/blocked")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toBlockedUser() }.orEmpty())
            }
        }
    }

    fun observeDevices(): Flow<List<LinkedDevice>> = flow {
        val triggers = api.events
            .filter { it.topic == "devices" || it.topic == "refresh_all" }
            .onStart { emit(com.example.core.ServerEvent("initial")) }

        triggers.collect {
            if (!api.session.value.isAuthenticated) {
                emit(emptyList())
            } else {
                val resp = api.getJson("/api/devices")
                emit(resp.optJSONArray("items")?.mapObjects()?.map { it.toLinkedDevice() }.orEmpty())
            }
        }
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        colorHex: String
    ): Result<Unit> = runCatching {
        api.patchJson(
            "/api/profile",
            JSONObject()
                .put("displayName", displayName.trim())
                .put("username", username.trim())
                .put("bio", bio.trim())
                .put("avatarColorHex", colorHex)
        )
    }.map { }

    suspend fun updatePrivacy(
        lastSeen: String,
        photo: String,
        about: String,
        readReceipts: Boolean,
        groups: String,
        silenceUnknownCalls: Boolean,
        discoverable: Boolean
    ): Result<Unit> = runCatching {
        api.patchJson(
            "/api/privacy",
            JSONObject()
                .put("privacyLastSeen", lastSeen)
                .put("privacyPhoto", photo)
                .put("privacyAbout", about)
                .put("privacyReadReceipts", readReceipts)
                .put("privacyGroups", groups)
                .put("silenceUnknownCalls", silenceUnknownCalls)
                .put("discoverable", discoverable)
        )
    }.map { }

    suspend fun blockUser(targetUid: String, displayName: String): Result<Unit> = runCatching {
        api.postJson(
            "/api/blocked",
            JSONObject()
                .put("blockedUid", targetUid)
                .put("displayName", displayName)
        )
    }.map { }

    suspend fun unblockUser(blockedUid: String): Result<Unit> = runCatching {
        api.deleteJson("/api/blocked/${ServerApiClient.encodeSegment(blockedUid)}")
    }.map { }

    suspend fun linkNewDeviceSession(deviceName: String): Result<Unit> = runCatching {
        api.postJson(
            "/api/devices",
            JSONObject()
                .put("deviceName", deviceName.trim())
                .put("platform", "Android")
                .put("appVersion", "2.0")
        )
    }.map { }

    suspend fun revokeDevice(deviceId: String): Result<Unit> = runCatching {
        api.deleteJson("/api/devices/${ServerApiClient.encodeSegment(deviceId)}")
    }.map { }

    suspend fun sendEmailInvite(toEmail: String, inviteCode: String): Result<String> = runCatching {
        val resp = api.postJson(
            "/api/invites/email",
            JSONObject()
                .put("toEmail", toEmail.trim())
                .put("inviteCode", inviteCode.trim().uppercase())
        )
        resp.optString("message", "Invite sent")
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> = runCatching {
        api.postJson(
            "/api/auth/password",
            JSONObject()
                .put("currentPassword", currentPassword)
                .put("newPassword", newPassword)
        )
    }.map { }

    suspend fun loginWithEmail(email: String, password: String): Result<AuthSession> = runCatching {
        val resp = api.postJson(
            "/api/auth/login",
            JSONObject().put("email", email.trim()).put("password", password),
            requireAuth = false
        )
        parseAuthSession(resp)
    }

    suspend fun registerWithEmail(email: String, password: String, displayName: String, otpCode: String = ""): Result<AuthSession> = runCatching {
        val body = JSONObject()
            .put("email", email.trim())
            .put("password", password)
            .put("displayName", displayName.trim())
        if (otpCode.isNotBlank()) body.put("otpCode", otpCode.trim())
        val resp = api.postJson("/api/auth/register", body, requireAuth = false)
        parseAuthSession(resp)
    }

    suspend fun sendOtp(email: String, purpose: String = "login"): Result<String> = runCatching {
        val resp = api.postJson(
            "/api/auth/otp/send",
            JSONObject().put("email", email.trim()).put("purpose", purpose),
            requireAuth = false
        )
        resp.optString("message", "Code sent")
    }

    suspend fun verifyOtpAndLogin(email: String, code: String, displayName: String = ""): Result<AuthSession> = runCatching {
        val resp = api.postJson(
            "/api/auth/otp/verify",
            JSONObject()
                .put("email", email.trim())
                .put("code", code.trim())
                .put("displayName", displayName.trim())
                .put("login", true),
            requireAuth = false
        )
        parseAuthSession(resp)
    }

    suspend fun resetPasswordWithOtp(email: String, code: String, newPassword: String): Result<String> = runCatching {
        val resp = api.postJson(
            "/api/auth/password/reset",
            JSONObject()
                .put("email", email.trim())
                .put("code", code.trim())
                .put("newPassword", newPassword),
            requireAuth = false
        )
        resp.optString("message", "Password updated")
    }

    suspend fun bootstrapAdmin(email: String, password: String, displayName: String): Result<AuthSession> = runCatching {
        val resp = api.postJson(
            "/api/auth/bootstrap-admin",
            JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .put("displayName", displayName.trim()),
            requireAuth = false
        )
        parseAuthSession(resp)
    }

    suspend fun logout() {
        runCatching { api.postJson("/api/auth/logout", JSONObject(), requireAuth = true) }
        api.clearSession()
    }

    private fun parseAuthSession(resp: JSONObject): AuthSession {
        val token = resp.optString("token")
        val user = resp.optJSONObject("user") ?: JSONObject()
        val session = AuthSession(
            token = token,
            userId = user.optString("userId", user.optString("id")),
            email = user.optString("email"),
            isAdmin = user.optBoolean("isAdmin", false),
            isOwner = user.optBoolean("isOwner", false)
        )
        if (!session.isAuthenticated) throw IllegalStateException("Invalid server auth response")
        api.setSession(session)
        return session
    }
}
