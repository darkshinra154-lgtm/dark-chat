package com.example.core

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.AccountDao
import com.example.data.local.ConversationEntity
import com.example.data.local.JsonCodec
import com.example.data.local.LocalAccountEntity
import com.example.data.local.MessagingDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val Context.localSessionStore: DataStore<Preferences> by preferencesDataStore(name = "dark_chat_local_session")

data class LocalSession(
    val userId: String,
    val email: String,
    val displayName: String,
    val isAdmin: Boolean
)

data class RememberedAccount(
    val userId: String,
    val email: String,
    val displayName: String,
    val avatarColorHex: String,
    val isAdmin: Boolean
)

class LocalAuthManager(
    private val context: Context,
    private val accountDao: AccountDao,
    private val messagingDao: MessagingDao
) {
    private val activeUserIdKey = stringPreferencesKey("active_user_id")

    private val _session = MutableStateFlow<LocalSession?>(null)
    val session: StateFlow<LocalSession?> = _session.asStateFlow()

    private val _restored = MutableStateFlow(false)
    val restored: StateFlow<Boolean> = _restored.asStateFlow()

    private val _rememberedAccounts = MutableStateFlow<List<RememberedAccount>>(emptyList())
    val rememberedAccounts: StateFlow<List<RememberedAccount>> = _rememberedAccounts.asStateFlow()

    fun currentUserId(): String? = _session.value?.userId

    fun requireUserId(): String = _session.value?.userId ?: error("Authentication required")

    fun currentEmail(): String = _session.value?.email.orEmpty()

    fun isVerifiedOwnerAdmin(): Boolean = _session.value?.isAdmin == true

    suspend fun restoreSession() = withContext(Dispatchers.IO) {
        try {
            refreshRememberedAccounts()
            val prefs = context.localSessionStore.data.first()
            val savedId = prefs[activeUserIdKey]
            if (!savedId.isNullOrBlank()) {
                val entity = accountDao.getById(savedId)
                if (entity != null && entity.accountStatus != "banned") {
                    _session.value = entity.toSession()
                } else {
                    context.localSessionStore.edit { it.remove(activeUserIdKey) }
                    _session.value = null
                }
            }
        } finally {
            _restored.value = true
        }
    }

    suspend fun refreshRememberedAccounts() = withContext(Dispatchers.IO) {
        val list = accountDao.getAllOnce().map {
            RememberedAccount(
                userId = it.userId,
                email = it.email,
                displayName = it.displayName,
                avatarColorHex = it.avatarColorHex,
                isAdmin = it.isAdmin
            )
        }
        _rememberedAccounts.value = list
    }

    suspend fun signUp(
        email: String,
        password: String,
        displayName: String,
        isAr: Boolean
    ): Result<LocalSession> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = email.trim().lowercase()
            require(cleanEmail.isNotEmpty() && cleanEmail.contains("@") && cleanEmail.contains(".")) {
                if (isAr) "أدخل بريداً إلكترونياً صحيحاً." else "Please enter a valid email address."
            }
            require(password.length >= 6) {
                if (isAr) "كلمة المرور يجب أن تكون 6 أحرف على الأقل." else "Password must be at least 6 characters."
            }
            val existing = accountDao.getByEmail(cleanEmail)
            require(existing == null) {
                if (isAr) "هذا البريد مسجّل بالفعل على هذا الجهاز — استخدم تبويب الدخول." else "This email is already registered on this device — use Sign In."
            }

            val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }.take(60)
            val username = cleanName.lowercase()
                .replace(Regex("[^a-z0-9_.]"), "")
                .take(20)
                .ifBlank { "user_${UUID.randomUUID().toString().take(5)}" }

            val isFirstAccount = accountDao.count() == 0
            val isAdmin = isFirstAccount || cleanEmail.equals(OWNER_ADMIN_EMAIL, ignoreCase = true)

            val (salt, hash) = PasswordHasher.hash(password)
            val userId = "usr_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val now = System.currentTimeMillis()
            val palette = listOf("#00A884", "#2B7DE9", "#8B5CF6", "#F59E0B", "#EC4899", "#0EA5E9")
            val colorHex = palette[Math.abs(cleanEmail.hashCode()) % palette.size]

            val entity = LocalAccountEntity(
                userId = userId,
                email = cleanEmail,
                displayName = cleanName,
                username = username,
                bio = if (isAr) "متاح على Dark Chat" else "Available on Dark Chat",
                avatarColorHex = colorHex,
                accountStatus = "active",
                isAdmin = isAdmin,
                passwordSalt = salt,
                passwordHash = hash,
                discoverable = true,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            accountDao.upsert(entity)

            // Create a personal Saved Messages workspace conversation for immediate use.
            val selfChatId = "saved_$userId"
            messagingDao.upsertConversation(
                ConversationEntity(
                    id = selfChatId,
                    conversationType = "direct",
                    title = if (isAr) "الرسائل المحفوظة" else "Saved Messages",
                    description = if (isAr) "مساحتك الشخصية السريعة للملاحظات والرسائل" else "Your private local space for notes and messages",
                    memberUidsJson = JsonCodec.encodeList(listOf(userId)),
                    adminUidsJson = JsonCodec.encodeList(listOf(userId)),
                    creatorUid = userId,
                    pinnedFlag = true,
                    avatarColorHex = colorHex,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            )

            val created = entity.toSession()
            saveActiveUser(created)
            refreshRememberedAccounts()
            created
        }
    }

    suspend fun signIn(
        email: String,
        password: String,
        isAr: Boolean
    ): Result<LocalSession> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = email.trim().lowercase()
            require(cleanEmail.isNotEmpty()) {
                if (isAr) "أدخل البريد الإلكتروني." else "Please enter your email address."
            }
            require(password.isNotEmpty()) {
                if (isAr) "أدخل كلمة المرور." else "Please enter your password."
            }
            val account = accountDao.getByEmail(cleanEmail)
                ?: error(
                    if (isAr) "لا يوجد حساب بهذا البريد على هذا الجهاز. أنشئ حساباً جديداً أولاً."
                    else "No account found with this email on this device. Please sign up first."
                )

            require(account.accountStatus != "banned") {
                if (isAr) "تم حظر هذا الحساب من قِبل الإدارة." else "This account has been banned by an administrator."
            }

            val valid = PasswordHasher.verify(password, account.passwordSalt, account.passwordHash)
            require(valid) {
                if (isAr) "كلمة المرور غير صحيحة." else "Incorrect password."
            }

            val active = account.toSession()
            saveActiveUser(active)
            refreshRememberedAccounts()
            active
        }
    }

    suspend fun updatePassword(newPassword: String, isAr: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = requireUserId()
            require(newPassword.length >= 6) {
                if (isAr) "كلمة المرور الجديدة يجب أن تكون 6 أحرف على الأقل." else "New password must be at least 6 characters."
            }
            val (salt, hash) = PasswordHasher.hash(newPassword)
            accountDao.updatePassword(uid, salt, hash, System.currentTimeMillis())
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        context.localSessionStore.edit { it.remove(activeUserIdKey) }
        _session.value = null
        refreshRememberedAccounts()
    }

    private suspend fun saveActiveUser(session: LocalSession) {
        context.localSessionStore.edit { it[activeUserIdKey] = session.userId }
        _session.value = session
    }

    private fun LocalAccountEntity.toSession(): LocalSession = LocalSession(
        userId = userId,
        email = email,
        displayName = displayName,
        isAdmin = isAdmin
    )

    companion object {
        const val OWNER_ADMIN_EMAIL = "darkshinra154@gmail.com"
    }
}

private object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    fun hash(password: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val derived = derive(password, salt)
        return Base64.encodeToString(salt, Base64.NO_WRAP) to Base64.encodeToString(derived, Base64.NO_WRAP)
    }

    fun verify(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        return runCatching {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actual = derive(password, salt)
            MessageDigest.isEqual(actual, expected)
        }.getOrDefault(false)
    }

    private fun derive(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
