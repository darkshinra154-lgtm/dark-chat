package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AuthProfileRepository(private val db: FirebaseFirestore) {

    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")

    fun isVerifiedOwnerAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(OWNER_ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun checkIsAdmin(): Boolean {
        if (isVerifiedOwnerAdmin()) return true
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return false
        val path = "admins/$uid"
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    suspend fun ensureUserProfileExists(): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Authentication required"))
        val userPath = "users/$uid"
        return try {
            val user = auth.currentUser!!
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val fallbackName = user.displayName.orEmpty()
                .ifBlank { user.email.orEmpty().substringBefore("@") }
                .ifBlank { "Dark Chat User" }
            val username = fallbackName.lowercase()
                .replace(Regex("[^a-z0-9_.]"), "")
                .take(20)
                .ifBlank { "user_${uid.take(6)}" }

            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to fallbackName,
                    "username" to username,
                    "bio" to "Available on Dark Chat",
                    "email" to user.email.orEmpty(),
                    "photoUrl" to (user.photoUrl?.toString() ?: ""),
                    "avatarColorHex" to "#00A884",
                    "accountStatus" to "active",
                    "privacyLastSeen" to "everyone",
                    "privacyPhoto" to "everyone",
                    "privacyAbout" to "everyone",
                    "privacyReadReceipts" to true,
                    "privacyGroups" to "everyone",
                    "silenceUnknownCalls" to false,
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
            }

            val pubRef = db.collection("publicProfiles").document(uid)
            if (!pubRef.get().await().exists()) {
                pubRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to (snap.getString("displayName") ?: fallbackName),
                        "username" to (snap.getString("username") ?: username),
                        "bio" to (snap.getString("bio") ?: "Available on Dark Chat"),
                        "avatarColorHex" to (snap.getString("avatarColorHex") ?: "#00A884"),
                        "onlineState" to "online",
                        "discoverable" to (snap.getBoolean("discoverable") ?: true),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    fun observeMyProfile(): Flow<UserProfile?> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(null); return@flow }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> if (snap.exists()) snap.toUserProfile() else null }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observePublicDirectory(): Flow<List<PublicProfile>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "publicProfiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { qs ->
                    qs.documents.map { it.toPublicProfile() }.sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeBlockedUsers(): Flow<List<BlockedUser>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "users/$uid/blocked"
        emitAll(
            db.collection("users").document(uid).collection("blocked")
                .snapshots()
                .map { qs -> qs.documents.map { it.toBlockedUser() }.sortedByDescending { it.createdAt?.toMillis() ?: 0L } }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeDevices(): Flow<List<LinkedDevice>> = flow {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: run { emit(emptyList()); return@flow }
        val path = "users/$uid/devices"
        emitAll(
            db.collection("users").document(uid).collection("devices")
                .snapshots()
                .map { qs -> qs.documents.map { it.toLinkedDevice() }.sortedByDescending { it.lastActiveAt?.toMillis() ?: 0L } }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarColorHex: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty" }
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(24)
            val cleanBio = bio.trim().take(200)
            val now = FieldValue.serverTimestamp()

            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanUsername,
                    "bio" to cleanBio,
                    "avatarColorHex" to avatarColorHex,
                    "updatedAt" to now
                )
            ).await()

            db.collection("publicProfiles").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "username" to cleanUsername,
                    "bio" to cleanBio,
                    "avatarColorHex" to avatarColorHex,
                    "updatedAt" to now
                ),
                SetOptions.merge()
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrivacy(
        lastSeen: String,
        photo: String,
        about: String,
        readReceipts: Boolean,
        groups: String,
        silenceUnknownCalls: Boolean,
        discoverable: Boolean = true
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val now = FieldValue.serverTimestamp()
            db.collection("users").document(uid).update(
                mapOf(
                    "privacyLastSeen" to lastSeen,
                    "privacyPhoto" to photo,
                    "privacyAbout" to about,
                    "privacyReadReceipts" to readReceipts,
                    "privacyGroups" to groups,
                    "silenceUnknownCalls" to silenceUnknownCalls,
                    "discoverable" to discoverable,
                    "updatedAt" to now
                )
            ).await()
            db.collection("publicProfiles").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "discoverable" to discoverable,
                    "updatedAt" to now
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockUser(targetUid: String, displayName: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            require(targetUid.isNotBlank()) { "Target user ID is required" }
            val ref = db.collection("users").document(uid).collection("blocked").document(targetUid)
            path = ref.path
            ref.set(
                mapOf(
                    "blockedUid" to targetUid,
                    "displayName" to displayName.trim().take(60),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("blocked").document(blockedUid)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun linkNewDeviceSession(deviceName: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val clean = deviceName.trim().take(60)
            require(clean.isNotEmpty()) { "Device name cannot be empty" }
            val ref = db.collection("users").document(uid).collection("devices").document()
            path = ref.path
            ref.set(
                mapOf(
                    "deviceName" to clean,
                    "platform" to "Android",
                    "appVersion" to "2.5",
                    "activeSession" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeDevice(deviceId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("devices").document(deviceId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val OWNER_ADMIN_EMAIL = "darkshinra154@gmail.com"
    }
}
