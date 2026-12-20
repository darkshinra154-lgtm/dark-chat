package com.example.data

import com.example.core.LocalAuthManager
import com.example.data.local.AccountDao
import com.example.data.local.BlockedUserEntity
import com.example.data.local.LinkedDeviceEntity
import com.example.data.local.ProfileExtrasDao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.util.UUID

class AuthProfileRepository(
    private val authManager: LocalAuthManager,
    private val accountDao: AccountDao,
    private val extrasDao: ProfileExtrasDao
) {

    fun isVerifiedOwnerAdmin(): Boolean = authManager.isVerifiedOwnerAdmin()

    suspend fun checkIsAdmin(): Boolean {
        if (isVerifiedOwnerAdmin()) return true
        val uid = authManager.currentUserId() ?: return false
        return accountDao.getById(uid)?.isAdmin == true
    }

    suspend fun ensureUserProfileExists(): Result<Unit> = runCatching {
        val uid = authManager.currentUserId() ?: error("Authentication required")
        check(accountDao.getById(uid) != null) { "Local account record not found" }
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    fun observeMyProfile(): Flow<UserProfile?> {
        val uid = authManager.currentUserId() ?: return flowOf(null)
        return accountDao.observeById(uid).map { it?.toUserProfile() }
    }

    fun observePublicDirectory(): Flow<List<PublicProfile>> =
        accountDao.observeDiscoverable().map { list -> list.map { it.toPublicProfile() } }

    fun observeBlockedUsers(): Flow<List<BlockedUser>> {
        val uid = authManager.currentUserId() ?: return flowOf(emptyList())
        return extrasDao.observeBlocked(uid).map { list -> list.map { it.toModel() } }
    }

    fun observeDevices(): Flow<List<LinkedDevice>> {
        val uid = authManager.currentUserId() ?: return flowOf(emptyList())
        return extrasDao.observeDevices(uid).map { list -> list.map { it.toModel() } }
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarColorHex: String
    ): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val cleanName = displayName.trim().take(60)
        require(cleanName.isNotEmpty()) { "Display name cannot be empty" }
        val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(24)
        accountDao.updateProfile(
            userId = uid,
            displayName = cleanName,
            username = cleanUsername,
            bio = bio.trim().take(200),
            avatarColorHex = avatarColorHex,
            updatedAtMillis = System.currentTimeMillis()
        )
        authManager.refreshRememberedAccounts()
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
        val uid = authManager.requireUserId()
        accountDao.updatePrivacy(
            userId = uid,
            lastSeen = lastSeen,
            photo = photo,
            about = about,
            readReceipts = readReceipts,
            groups = groups,
            silenceUnknownCalls = silenceUnknownCalls,
            discoverable = discoverable,
            updatedAtMillis = System.currentTimeMillis()
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun blockUser(targetUid: String, displayName: String): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        extrasDao.upsertBlocked(
            BlockedUserEntity(
                id = "${uid}_$targetUid",
                ownerId = uid,
                blockedUid = targetUid,
                displayName = displayName.trim().take(60),
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun unblockUser(blockedUid: String): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        extrasDao.deleteBlocked(uid, blockedUid)
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun linkNewDeviceSession(deviceName: String): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        val clean = deviceName.trim().take(60)
        require(clean.isNotEmpty()) { "Device name cannot be empty" }
        val now = System.currentTimeMillis()
        extrasDao.upsertDevice(
            LinkedDeviceEntity(
                id = "dev_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                userId = uid,
                deviceName = clean,
                platform = "Android",
                appVersion = "2.5",
                activeSession = true,
                createdAtMillis = now,
                lastActiveAtMillis = now
            )
        )
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun revokeDevice(deviceId: String): Result<Unit> = runCatching {
        val uid = authManager.requireUserId()
        extrasDao.deleteDevice(deviceId, uid)
    }.onFailure { if (it is CancellationException) throw it }
}
