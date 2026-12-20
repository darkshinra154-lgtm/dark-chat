package com.example.data

import com.example.core.OperationType
import com.example.core.extractFirestoreRootError
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AuthProfileRepository(private val db: FirebaseFirestore) {

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun isVerifiedOwnerAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email?.equals(OWNER_ADMIN_EMAIL, ignoreCase = true) == true
    }

    suspend fun checkIsAdmin(): Boolean {
        if (isVerifiedOwnerAdmin()) return true
        val uid = auth.currentUser?.uid ?: return false
        val path = "admins/$uid"
        return try {
            db.document(path).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    suspend fun ensureUserProfileExists(): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        val uid = user.uid
        val profileRef = db.collection("users").document(uid)
        val pubRef = db.collection("publicProfiles").document(uid)
        val snap = profileRef.get().await()
        val pubSnap = pubRef.get().await()
        if (snap.exists() && pubSnap.exists()) return@runCatching

        val rawName = user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: user.phoneNumber?.takeIf { it.isNotBlank() }
            ?: "Dark Chat User"
        val baseUsername = rawName.lowercase()
            .replace(Regex("[^a-z0-9_]"), "")
            .take(16)
            .ifBlank { "user" }
        val username = "${baseUsername}_${uid.take(6).lowercase()}".take(30)
        val displayName = rawName.take(60)

        if (!snap.exists()) {
            val profileData = mapOf(
                "userId" to uid,
                "displayName" to displayName,
                "username" to username,
                "bio" to "",
                "email" to (user.email ?: user.phoneNumber ?: "").take(120),
                "photoUrl" to (user.photoUrl?.toString() ?: "").take(500),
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
            profileRef.set(profileData).await()
        }

        if (!pubSnap.exists()) {
            val publicData = mapOf(
                "userId" to uid,
                "displayName" to (snap.getString("displayName") ?: displayName),
                "username" to (snap.getString("username") ?: username),
                "bio" to (snap.getString("bio") ?: ""),
                "avatarColorHex" to (snap.getString("avatarColorHex") ?: "#00A884"),
                "onlineState" to "online",
                "discoverable" to (snap.getBoolean("discoverable") ?: true),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            pubRef.set(publicData).await()
        }
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}")
    }

    fun observeMyProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observePublicDirectory(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        val path = "publicProfiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("discoverable", true)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId != uid }
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeBlockedUsers(): Flow<List<BlockedUser>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/blocked"
        emitAll(
            db.collection("users").document(uid).collection("blocked")
                .snapshots()
                .map { it.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeDevices(): Flow<List<LinkedDevice>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/devices"
        emitAll(
            db.collection("users").document(uid).collection("devices")
                .orderBy("lastActiveAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(LinkedDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        colorHex: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val cleanName = displayName.trim().take(60)
        require(cleanName.isNotEmpty()) { "Display name required" }
        val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
        require(cleanUsername.length >= 3) { "Username must be at least 3 characters" }
        val cleanBio = bio.trim().take(200)
        val cleanColor = colorHex.ifBlank { "#00A884" }

        val updates = mapOf(
            "displayName" to cleanName,
            "username" to cleanUsername,
            "bio" to cleanBio,
            "avatarColorHex" to cleanColor,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).update(updates).await()

        val pubUpdates = mapOf(
            "userId" to uid,
            "displayName" to cleanName,
            "username" to cleanUsername,
            "bio" to cleanBio,
            "avatarColorHex" to cleanColor,
            "discoverable" to true,
            "onlineState" to "online",
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("publicProfiles").document(uid).set(pubUpdates, SetOptions.merge()).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
    }

    suspend fun updatePrivacy(
        lastSeen: String,
        photo: String,
        about: String,
        readReceipts: Boolean,
        groups: String,
        silenceUnknownCalls: Boolean,
        discoverable: Boolean = true
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val updates = mapOf(
            "privacyLastSeen" to lastSeen,
            "privacyPhoto" to photo,
            "privacyAbout" to about,
            "privacyReadReceipts" to readReceipts,
            "privacyGroups" to groups,
            "silenceUnknownCalls" to silenceUnknownCalls,
            "discoverable" to discoverable,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).update(updates).await()
        db.collection("publicProfiles").document(uid).set(
            mapOf(
                "userId" to uid,
                "discoverable" to discoverable,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
    }

    suspend fun blockUser(targetUid: String, displayName: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val data = mapOf(
            "blockedUid" to targetUid,
            "displayName" to displayName.trim().ifBlank { "User" }.take(60),
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).collection("blocked").document(targetUid).set(data).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/blocked/$targetUid")
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("blocked").document(blockedUid).delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/blocked/$blockedUid")
    }

    suspend fun linkNewDeviceSession(deviceName: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        val deviceId = "dev_${UUID.randomUUID().toString().take(12)}"
        val data = mapOf(
            "deviceName" to deviceName.trim().ifBlank { "Android Device" }.take(80),
            "platform" to "Android",
            "appVersion" to "1.1",
            "activeSession" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "lastActiveAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).collection("devices").document(deviceId).set(data).await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/devices")
    }

    suspend fun revokeDevice(deviceId: String): Result<Unit> = runCatching {
        val uid = requireUserId()
        db.collection("users").document(uid).collection("devices").document(deviceId).delete().await()
        Unit
    }.onFailure { e ->
        if (e is CancellationException) throw e
        handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/devices/$deviceId")
    }

    companion object {
        const val OWNER_ADMIN_EMAIL = "darkshinra154@gmail.com"
    }
}
