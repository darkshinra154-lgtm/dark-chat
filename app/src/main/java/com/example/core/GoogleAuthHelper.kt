package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Recursively unwraps ContextWrapper (e.g., Compose dialogs/bottom sheets) to host Activity.
 */
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun readWebClientIdOrNull(context: Context): String? = try {
    context.getString(R.string.default_web_client_id).takeIf { it.isNotBlank() }
} catch (_: Exception) {
    null
}

fun readFirestoreDatabaseIdOrNull(context: Context): String? = try {
    context.getString(R.string.firestore_database_id).takeIf { it.isNotBlank() }
} catch (_: Exception) {
    null
}

/**
 * Silent Google auto-sign-in for app startup. Uses a single GetGoogleIdOption per request.
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = readWebClientIdOrNull(context) ?: run {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

/**
 * Interactive Google Sign-In using GetSignInWithGoogleOption (exactly one option per request).
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    isAr: Boolean,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError(
            if (isAr) "تعذّر فتح نافذة Google بدون نشاط نشط (Activity)."
            else "Unable to launch Google Sign-In without an Activity context."
        )
        return
    }
    val clientId = readWebClientIdOrNull(context) ?: run {
        onAuthError(
            if (isAr) "إعداد default_web_client_id غير موجود — تأكد من ملف google-services.json."
            else "Google Sign-In configuration missing: default_web_client_id not found."
        )
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError(
                    if (isAr) "نوع بيانات الاعتماد المستلم غير متوقع."
                    else "Unexpected credential type returned by Google."
                )
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            val detail = e.message?.takeIf { it.isNotBlank() }
            if (detail != null && detail.contains("reauth", ignoreCase = true)) {
                onAuthError(
                    if (isAr) "أُغلق اختيار الحساب ($detail). تأكد من تطابق بصمة SHA-1 في Firebase Console أو جرّب التحقق عبر البريد (Resend) أو وضع الضيف."
                    else "Account chooser returned: $detail. Verify SHA-1 in Firebase Console, or try Resend email verification / Guest mode."
                )
            } else {
                onAuthCancelled()
            }
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google account available on device: ${e.message}", e)
            onAuthError(
                if (isAr) "لا يوجد حساب Google مضاف على هذا الجهاز/المحاكي. أضف حساباً في الإعدادات أو استخدم وضع الضيف."
                else "No Google account found on this device/emulator. Add one in Settings or use Guest mode."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: if (isAr) "فشل تسجيل الدخول بـ Google." else "Google Sign-In failed.")
        }
    }
}

/**
 * Clears Credential Manager state and signs out from Firebase Auth inside NonCancellable.
 */
fun signOutFromFirebase(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                try {
                    Firebase.auth.signOut()
                } catch (e: Exception) {
                    Log.w("Auth", "Firebase signOut error: ${e.message}")
                }
                onComplete()
            }
        }
    }
}
