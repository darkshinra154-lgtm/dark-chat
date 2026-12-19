package com.example.data

import android.os.Build
import com.example.core.OperationType
import com.example.core.extractFirestoreRootError
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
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
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    fun isVerifiedOwnerAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals("darkshinra154@gmail.com", ignoreCase = true)
    }

    suspend fun checkIsAdmin(): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        if (isVerifiedOwnerAdmin()) return true
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    fun observeMyProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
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
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.userId != uid }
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
        val path = "users/$uid/blockedUsers"
        emitAll(
            db.collection("users").document(uid).collection("blockedUsers")
                .snapshots()
                .map { snap -> snap.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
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
                .snapshots()
                .map { snap -> snap.toObjects(LinkedDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val root = extractFirestoreRootError(error) ?: throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(root, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfileExists(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val user = auth.currentUser
            val defaultName = (user?.displayName?.takeIf { it.isNotBlank() } ?: "Dark Chat User").take(60)
            val cleanHandle = (user?.email?.substringBefore("@")
                ?.replace(Regex("[^a-zA-Z0-9_]"), "_")
                ?.take(20)
                ?.takeIf { it.length >= 3 } ?: "user_${uid.take(6)}").lowercase()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to defaultName,
                    "username" to cleanHandle,
                    "bio" to "",
                    "email" to (user?.email ?: "").take(120),
                    "photoUrl" to (user?.photoUrl?.toString() ?: "").take(500),
                    "avatarColorHex" to "#00A884",
                    "accountStatus" to "active",
                    "privacyLastSeen" to "everyone",
                    "privacyPhoto" to "everyone",
                    "privacyAbout" to "everyone",
                    "privacyReadReceipts" to true,
                    "privacyGroups" to "everyone",
                    "silenceUnknownCalls" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(payload).await()
            }
            val pubRef = db.collection("publicProfiles").document(uid)
            val pubSnap = pubRef.get().await()
            if (!pubSnap.exists()) {
                val pubPayload = mapOf(
                    "userId" to uid,
                    "displayName" to defaultName,
                    "username" to cleanHandle,
                    "bio" to "",
                    "avatarColorHex" to "#00A884",
                    "onlineState" to "online",
                    "discoverable" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                pubRef.set(pubPayload).await()
            }
            registerCurrentDevice()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        avatarColorHex: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanName = displayName.trim().take(60)
        val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_.]"), "").take(30)
        val cleanBio = bio.trim().take(200)
        if (cleanName.isBlank() || cleanUsername.length < 3) {
            return Result.failure(IllegalArgumentException("Invalid name or username (min 3 chars)."))
        }
        return try {
            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            val pubRef = db.collection("publicProfiles").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanUsername,
                    "bio" to cleanBio,
                    "avatarColorHex" to avatarColorHex.take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                pubRef,
                mapOf(
                    "displayName" to cleanName,
                    "username" to cleanUsername,
                    "bio" to cleanBio,
                    "avatarColorHex" to avatarColorHex.take(16),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updatePrivacy(
        lastSeen: String,
        photo: String,
        about: String,
        readReceipts: Boolean,
        groups: String,
        silenceUnknownCalls: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "privacyLastSeen" to lastSeen,
                    "privacyPhoto" to photo,
                    "privacyAbout" to about,
                    "privacyReadReceipts" to readReceipts,
                    "privacyGroups" to groups,
                    "silenceUnknownCalls" to silenceUnknownCalls,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun blockUser(targetUid: String, displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val safeId = targetUid.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
            db.collection("users").document(uid).collection("blockedUsers").document(safeId).set(
                mapOf(
                    "blockedUid" to safeId,
                    "displayName" to displayName.take(60).ifBlank { "User" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/blockedUsers/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("blockedUsers").document(blockedUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/blockedUsers/$blockedUid")
            Result.failure(e)
        }
    }

    suspend fun registerCurrentDevice(): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val deviceId = "dev_${Build.MODEL.replace(Regex("[^a-zA-Z0-9_]"), "_").take(24)}_${Build.VERSION.SDK_INT}"
        return try {
            val ref = db.collection("users").document(uid).collection("devices").document(deviceId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "activeSession" to true,
                        "lastActiveAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "deviceName" to "${Build.MANUFACTURER} ${Build.MODEL}".take(80),
                        "platform" to "Android ${Build.VERSION.RELEASE}".take(40),
                        "appVersion" to "1.0",
                        "activeSession" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "lastActiveAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/devices/$deviceId")
            Result.failure(e)
        }
    }

    suspend fun linkNewDeviceSession(deviceName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val deviceId = "link_${UUID.randomUUID().toString().take(12)}"
        return try {
            db.collection("users").document(uid).collection("devices").document(deviceId).set(
                mapOf(
                    "deviceName" to deviceName.trim().take(80).ifBlank { "Linked Device" },
                    "platform" to "Companion",
                    "appVersion" to "1.0",
                    "activeSession" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "lastActiveAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/devices/$deviceId")
            Result.failure(e)
        }
    }

    suspend fun revokeDevice(deviceId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).collection("devices").document(deviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/devices/$deviceId")
            Result.failure(e)
        }
    }
}
