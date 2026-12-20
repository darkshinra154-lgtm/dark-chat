package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class AuthDiagnosticInfo(
    val packageName: String,
    val sha1Fingerprint: String,
    val projectId: String,
    val authDomain: String,
    val databaseId: String,
    val hasWebClientId: Boolean,
    val maskedWebClientId: String,
    val currentUid: String?,
    val currentEmail: String?,
    val androidVersion: String
)

enum class AuthStepStatus {
    IDLE,
    OPENING_PICKER,
    VERIFYING_FIREBASE,
    CLEARING_STATE,
    SENDING_CODE,
    VERIFYING_CODE
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun resolveFirebaseProjectId(context: Context): String {
    return try {
        Firebase.auth.app.options.projectId?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    } ?: try {
        context.getString(R.string.project_id).takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    } ?: "Unavailable"
}

fun resolveFirebaseAuthDomain(context: Context): String {
    val pid = resolveFirebaseProjectId(context)
    return if (pid != "Unavailable" && pid.isNotBlank()) "$pid.firebaseapp.com" else "Unavailable"
}

fun computeAuthDiagnostics(context: Context): AuthDiagnosticInfo {
    val pkg = context.packageName
    val sha1 = try {
        val pm = context.packageManager
        val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            if (signingInfo != null) {
                if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners.firstOrNull()?.toByteArray()
                else signingInfo.signingCertificateHistory.firstOrNull()?.toByteArray()
            } else null
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures?.firstOrNull()?.toByteArray()
        }
        if (sigBytes != null) {
            MessageDigest.getInstance("SHA-1").digest(sigBytes)
                .joinToString(":") { "%02X".format(it) }
        } else "Unavailable"
    } catch (e: Exception) {
        "Error: ${e.message}"
    }

    val projectId = resolveFirebaseProjectId(context)
    val authDomain = resolveFirebaseAuthDomain(context)

    val dbId = try {
        context.getString(R.string.firestore_database_id)
    } catch (_: Exception) {
        "Missing"
    }

    val rawClientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        ""
    }
    val maskedClient = if (rawClientId.length > 16) {
        "${rawClientId.take(10)}...${rawClientId.takeLast(6)}"
    } else if (rawClientId.isNotBlank()) "Present" else "Missing"

    val user = Firebase.auth.currentUser
    return AuthDiagnosticInfo(
        packageName = pkg,
        sha1Fingerprint = sha1,
        projectId = projectId,
        authDomain = authDomain,
        databaseId = dbId,
        hasWebClientId = rawClientId.isNotBlank(),
        maskedWebClientId = maskedClient,
        currentUid = user?.uid,
        currentEmail = user?.email ?: user?.phoneNumber,
        androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    )
}

fun formatAuthError(error: Throwable, isArabic: Boolean, authDomainHint: String? = null): String {
    return when (error) {
        is NoCredentialException -> if (isArabic) {
            "لم يتم العثور على حساب Google متاح عبر Credential Manager. أضف حساب Google للجهاز أو جرّب «اختيار حساب سريع» أو تحقق من بصمة SHA-1 في Firebase."
        } else {
            "No Google account available via Credential Manager. Add a Google account to the device, try Quick Account Picker, or verify SHA-1 in Firebase Console."
        }
        is GoogleIdTokenParsingException -> if (isArabic) {
            "تعذّر قراءة رمز دخول Google (ID Token). يرجى المحاولة مرة أخرى."
        } else {
            "Failed to parse Google ID token. Please try again."
        }
        is GetCredentialUnsupportedException -> if (isArabic) {
            "خدمات Credential Manager غير مدعومة على هذا الجهاز أو إصدار Google Play Services قديم."
        } else {
            "Credential Manager is unsupported or Google Play Services needs an update on this device."
        }
        is GetCredentialProviderConfigurationException -> if (isArabic) {
            "إعداد مزود تسجيل الدخول غير مكتمل في الجهاز. تأكد من تحديث Google Play Services."
        } else {
            "Credential provider is misconfigured. Please update Google Play Services."
        }
        is FirebaseNetworkException -> if (isArabic) {
            "تعذّر الاتصال بخوادم Firebase. تحقق من اتصال الإنترنت وحاول مجدداً."
        } else {
            "Network error reaching Firebase. Check your internet connection and retry."
        }
        is FirebaseAuthException -> {
            val code = error.errorCode
            when (code) {
                "ERROR_OPERATION_NOT_ALLOWED" -> if (isArabic) {
                    "طريقة الدخول هذه غير مفعّلة بعد في Firebase Console (Authentication → Sign-in method)."
                } else {
                    "This sign-in method is not enabled yet in Firebase Console (Authentication → Sign-in method)."
                }
                "ERROR_UNAUTHORIZED_DOMAIN" -> {
                    val domainText = authDomainHint?.takeIf { it.isNotBlank() && it != "Unavailable" }
                        ?: "<project-id>.firebaseapp.com"
                    if (isArabic) {
                        "النطاق ($domainText) غير مضاف إلى القائمة المسموح بها. أضفه في Firebase Console → Authentication → Settings → Authorized domains."
                    } else {
                        "Domain ($domainText) is not allowlisted. Add it in Firebase Console → Authentication → Settings → Authorized domains."
                    }
                }
                "ERROR_INVALID_ACTION_CODE" -> if (isArabic) {
                    "رابط الدخول غير صالح أو منتهي الصلاحية أو استُخدم مسبقاً. أرسل رابطاً جديداً."
                } else {
                    "This sign-in link is invalid, expired, or already used. Request a new link."
                }
                "ERROR_INVALID_CREDENTIAL" -> if (isArabic) {
                    "رمز التحقق غير صالح أو منتهي الصلاحية ($code). تأكد من تطابق بصمة SHA-1 وWeb Client ID في Firebase."
                } else {
                    "Invalid or expired credential ($code). Verify SHA-1 fingerprint and Web Client ID in Firebase Console."
                }
                "ERROR_USER_DISABLED" -> if (isArabic) {
                    "تم تعطيل هذا الحساب. تواصل مع إدارة التطبيق."
                } else {
                    "This account has been disabled. Please contact support."
                }
                "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" -> if (isArabic) {
                    "يوجد حساب مسجّل بنفس البريد بطريقة دخول أخرى."
                } else {
                    "An account already exists with this email using a different sign-in provider."
                }
                "ERROR_INVALID_PHONE_NUMBER" -> if (isArabic) {
                    "رقم الهاتف غير صحيح. أدخله بالصيغة الدولية مثل +201001234567."
                } else {
                    "Invalid phone number format. Include country code, e.g. +201001234567."
                }
                "ERROR_INVALID_VERIFICATION_CODE" -> if (isArabic) {
                    "رمز التحقق (OTP) غير صحيح."
                } else {
                    "Invalid verification (OTP) code."
                }
                "ERROR_TOO_MANY_REQUESTS" -> if (isArabic) {
                    "محاولات كثيرة متتالية. انتظر قليلاً ثم أعد المحاولة."
                } else {
                    "Too many attempts. Please wait a moment and try again."
                }
                else -> "${error.localizedMessage ?: "Authentication error"} [$code]"
            }
        }
        is GetCredentialException -> {
            val detail = error.errorMessage?.toString() ?: error.localizedMessage ?: error.type
            if (isArabic) "فشل اختيار الحساب (${error.type}): $detail"
            else "Account selection failed (${error.type}): $detail"
        }
        else -> error.localizedMessage ?: if (isArabic) "فشل تسجيل الدخول" else "Sign in failed"
    }
}

private suspend fun exchangeGoogleIdToken(
    token: String,
    isArabic: Boolean,
    onStepChange: (AuthStepStatus) -> Unit,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit
) {
    onStepChange(AuthStepStatus.VERIFYING_FIREBASE)
    val result = withTimeoutOrNull(30_000L) {
        Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
    }
    if (result == null) {
        Log.e("Auth", "Firebase signInWithCredential timed out after 30s")
        onAuthError(
            if (isArabic) "انتهت مهلة التحقق من الحساب مع Firebase. تأكد من الإنترنت وأعد المحاولة."
            else "Timed out verifying Google account with Firebase. Check internet and retry."
        )
        return
    }
    val user = result.user ?: Firebase.auth.currentUser
    if (user != null) {
        Log.i("Auth", "Google Sign-In succeeded for uid=${user.uid}")
        onAuthSuccess(user)
    } else {
        Log.e("Auth", "Firebase returned null user after signInWithCredential")
        onAuthError(
            if (isArabic) "تم اختيار الحساب لكن Firebase لم يُرجع جلسة مستخدم صالحة. تحقق من تفعيل Google في Firebase Console."
            else "Account selected, but Firebase returned no user session. Verify Google provider is enabled in Firebase Console."
        )
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onUnauthenticated: () -> Unit
): Job? {
    Firebase.auth.currentUser?.let {
        onAuthSuccess(it)
        return null
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return null
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return null
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    return scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val result = withTimeoutOrNull(20_000L) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
                val user = result?.user ?: Firebase.auth.currentUser
                if (user != null) onAuthSuccess(user) else onUnauthenticated()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d("Auth", "Silent auto sign-in skipped: ${e.javaClass.simpleName}: ${e.message}")
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    isArabic: Boolean,
    clearCachedStateFirst: Boolean = false,
    useOneTapAllAccounts: Boolean = false,
    onStepChange: (AuthStepStatus) -> Unit = {},
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: (String?) -> Unit
): Job? {
    val activity = context.findActivity() ?: run {
        onAuthError(
            if (isArabic) "تعذّر فتح نافذة تسجيل الدخول بدون سياق Activity."
            else "Unable to launch Google Sign-In without an Activity context"
        )
        return null
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError(
            if (isArabic) "إعداد Google Sign-In مفقود: default_web_client_id غير موجود في google-services.json."
            else "Google Sign-In configuration missing: default_web_client_id not found"
        )
        return null
    }

    return scope.launch {
        try {
            if (clearCachedStateFirst) {
                onStepChange(AuthStepStatus.CLEARING_STATE)
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("Auth", "Clearing credential state failed (continuing): ${e.message}")
                }
            }

            onStepChange(AuthStepStatus.OPENING_PICKER)
            val request = if (useOneTapAllAccounts) {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(false)
                    .build()
                GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
            } else {
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
            }

            val cred = try {
                credentialManager.getCredential(activity, request).credential
            } catch (primaryErr: Exception) {
                val errDetail = (primaryErr as? GetCredentialCancellationException)?.errorMessage?.toString().orEmpty()
                val isReauthFailure = primaryErr is GetCredentialCancellationException &&
                    (errDetail.contains("reauth", ignoreCase = true) || errDetail.contains("[16]"))
                val shouldFallback = !useOneTapAllAccounts && (primaryErr is NoCredentialException || isReauthFailure)
                if (shouldFallback) {
                    Log.w("Auth", "Primary Google Sign-In failed (${primaryErr.javaClass.simpleName}: $errDetail); clearing cache and trying GetGoogleIdOption fallback")
                    if (isReauthFailure) {
                        onStepChange(AuthStepStatus.CLEARING_STATE)
                        try {
                            credentialManager.clearCredentialState(ClearCredentialStateRequest())
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Exception) { }
                        onStepChange(AuthStepStatus.OPENING_PICKER)
                    }
                    val fallbackOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(clientId)
                        .setAutoSelectEnabled(false)
                        .build()
                    val fallbackRequest = GetCredentialRequest.Builder()
                        .addCredentialOption(fallbackOption)
                        .build()
                    credentialManager.getCredential(activity, fallbackRequest).credential
                } else {
                    throw primaryErr
                }
            }

            Log.i("Auth", "Credential received: class=${cred.javaClass.simpleName}, type=${cred.type}")
            val token = if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenCredential.createFrom(cred.data).idToken
            } else if (cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenCredential.createFrom(cred.data).idToken
            } else {
                onAuthError(
                    if (isArabic) "نوع بيانات الاعتماد غير متوقع (${cred.type})."
                    else "Unexpected credential type (${cred.type})"
                )
                return@launch
            }

            exchangeGoogleIdToken(
                token = token,
                isArabic = isArabic,
                onStepChange = onStepChange,
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError
            )
        } catch (e: GetCredentialCancellationException) {
            val detail = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message} / detail=$detail", e)
            val isReauth = detail != null && (detail.contains("reauth", ignoreCase = true) || detail.contains("[16]"))
            val userHint = when {
                isReauth -> {
                    val diag = computeAuthDiagnostics(context)
                    if (isArabic) {
                        "رفضت Google المصادقة برسالة ($detail). تأكد أن الحزمة الفعلية (${diag.packageName}) مع البصمة (${diag.sha1Fingerprint.take(20)}...) مضافة في مشروع Firebase (${diag.projectId}) وأن جلسة حساب Google على الجهاز محدّثة، أو ادخل الآن «كضيف محلي»."
                    } else {
                        "Google rejected auth ($detail). Verify that package (${diag.packageName}) + SHA-1 (${diag.sha1Fingerprint.take(20)}...) are registered in Firebase project (${diag.projectId}) and your device Google session is active — or use Local Guest Mode."
                    }
                }
                detail != null && !detail.contains("cancel", ignoreCase = true) -> {
                    if (isArabic) "أُغلق اختيار الحساب مع رسالة من Google: $detail — تأكد من تطابق بصمة SHA-1 في Firebase Console."
                    else "Google picker closed with: $detail — verify SHA-1 in Firebase Console."
                }
                else -> null
            }
            onAuthCancelled(userHint)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed: ${e.javaClass.simpleName}", e)
            onAuthError(formatAuthError(e, isArabic, resolveFirebaseAuthDomain(context)))
        }
    }
}

fun startPhoneVerification(
    context: Context,
    phoneNumber: String,
    isArabic: Boolean,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: (FirebaseUser) -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onError(
            if (isArabic) "تعذّر بدء التحقق برقم الهاتف بدون Activity."
            else "Unable to start phone verification without an Activity context."
        )
        return
    }
    val cleaned = phoneNumber.trim().replace(" ", "").replace("-", "")
    if (!cleaned.startsWith("+") || cleaned.length < 9) {
        onError(
            if (isArabic) "أدخل الرقم بالصيغة الدولية مع رمز الدولة، مثل +201001234567."
            else "Enter phone in international format with country code, e.g. +201001234567."
        )
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            Firebase.auth.signInWithCredential(credential)
                .addOnSuccessListener { res ->
                    val user = res.user ?: Firebase.auth.currentUser
                    if (user != null) onAutoVerified(user)
                    else onError(if (isArabic) "تعذّر إتمام الجلسة." else "Failed to establish session.")
                }
                .addOnFailureListener { e ->
                    onError(formatAuthError(e, isArabic))
                }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.e("Auth", "Phone verification failed", e)
            onError(formatAuthError(e, isArabic))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(cleaned)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)
    if (resendToken != null) {
        builder.setForceResendingToken(resendToken)
    }
    PhoneAuthProvider.verifyPhoneNumber(builder.build())
}

fun verifyPhoneOtpCode(
    verificationId: String,
    smsCode: String,
    scope: CoroutineScope,
    isArabic: Boolean,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit
) {
    val cleanCode = smsCode.trim()
    if (cleanCode.length < 4) {
        onAuthError(if (isArabic) "أدخل رمز التحقق كاملاً." else "Enter the full verification code.")
        return
    }
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            val result = withTimeoutOrNull(25_000L) {
                Firebase.auth.signInWithCredential(credential).await()
            }
            val user = result?.user ?: Firebase.auth.currentUser
            if (user != null) onAuthSuccess(user)
            else onAuthError(if (isArabic) "تعذّر إنشاء الجلسة." else "Failed to create session.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "OTP verification failed", e)
            onAuthError(formatAuthError(e, isArabic))
        }
    }
}

fun sendPasswordlessEmailLink(
    context: Context,
    email: String,
    scope: CoroutineScope,
    isArabic: Boolean,
    onSent: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanEmail = email.trim()
    if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
        onError(if (isArabic) "أدخل بريداً إلكترونياً صحيحاً." else "Enter a valid email address.")
        return
    }
    val authDomain = resolveFirebaseAuthDomain(context)
    if (authDomain == "Unavailable") {
        onError(
            if (isArabic) "تعذّر تحديد نطاق Firebase لهذا المشروع من google-services.json."
            else "Could not determine Firebase auth domain from google-services.json."
        )
        return
    }
    val actionCodeSettings = ActionCodeSettings.newBuilder()
        .setUrl("https://$authDomain/__/auth/action")
        .setHandleCodeInApp(true)
        .setAndroidPackageName(context.packageName, true, "1")
        .build()

    scope.launch {
        try {
            val done = withTimeoutOrNull(25_000L) {
                Firebase.auth.sendSignInLinkToEmail(cleanEmail, actionCodeSettings).await()
                true
            }
            if (done == true) onSent()
            else onError(if (isArabic) "انتهت مهلة إرسال الرابط." else "Timed out sending sign-in link.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Email link failed for domain=$authDomain", e)
            onError(formatAuthError(e, isArabic, authDomain))
        }
    }
}

fun completeEmailLinkSignIn(
    context: Context,
    email: String,
    emailLink: String,
    scope: CoroutineScope,
    isArabic: Boolean,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit
) {
    val cleanEmail = email.trim()
    val cleanLink = emailLink.trim()
    if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
        onAuthError(if (isArabic) "أدخل البريد الإلكتروني الذي أرسلت إليه الرابط أولاً." else "Enter the email address used to request the link first.")
        return
    }
    if (!Firebase.auth.isSignInWithEmailLink(cleanLink)) {
        onAuthError(if (isArabic) "الرابط غير صالح كرابط دخول من Firebase." else "This URL is not a valid Firebase sign-in link.")
        return
    }
    scope.launch {
        try {
            val result = withTimeoutOrNull(25_000L) {
                Firebase.auth.signInWithEmailLink(cleanEmail, cleanLink).await()
            }
            val user = result?.user ?: Firebase.auth.currentUser
            if (user != null) onAuthSuccess(user)
            else onAuthError(if (isArabic) "تعذّر إنشاء جلسة المستخدم." else "Failed to create user session.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Complete email link sign-in failed", e)
            onAuthError(formatAuthError(e, isArabic, resolveFirebaseAuthDomain(context)))
        }
    }
}

fun signOutFromFirebase(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
