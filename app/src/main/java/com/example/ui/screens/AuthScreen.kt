package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwitchAccount
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.AuthStepStatus
import com.example.core.attemptAutoSignIn
import com.example.core.completeEmailLinkSignIn
import com.example.core.computeAuthDiagnostics
import com.example.core.findActivity
import com.example.core.onGoogleSignInClicked
import com.example.core.sendPasswordlessEmailLink
import com.example.core.startPhoneVerification
import com.example.core.verifyPhoneOtpCode
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.Job
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Link

private enum class AuthMethod { GOOGLE, PHONE, EMAIL }

@Composable
fun AuthScreen(
    language: AppLanguage,
    themeMode: ThemeMode,
    initialPendingEmail: String = "",
    incomingEmailLink: String? = null,
    onSavePendingEmail: (String) -> Unit = {},
    onConsumeIncomingEmailLink: () -> Unit = {},
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onContinueAsGuest: (String) -> Unit = {},
    onAuthSuccess: (FirebaseUser) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val isArabic = language == AppLanguage.AR
    val scope = rememberCoroutineScope()
    val hostActivity = remember(context) { context.findActivity() }
    val credentialManager = remember(hostActivity) {
        CredentialManager.create(hostActivity ?: context)
    }

    var selectedMethod by remember { mutableStateOf(AuthMethod.GOOGLE) }
    var isLoading by remember { mutableStateOf(false) }
    var authStep by remember { mutableStateOf(AuthStepStatus.IDLE) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lastDiagnosticError by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var autoSignInJob by remember { mutableStateOf<Job?>(null) }
    var activeAuthJob by remember { mutableStateOf<Job?>(null) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showGuestDialog by remember { mutableStateOf(false) }
    var guestNameInput by remember { mutableStateOf("") }

    // Phone OTP state
    var phoneNumber by remember { mutableStateOf("+20") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }

    // Email link state
    var emailInput by remember(initialPendingEmail) { mutableStateOf(initialPendingEmail) }
    var emailLinkSent by remember { mutableStateOf(false) }
    var showEmailLinkPaste by remember { mutableStateOf(false) }
    var emailLinkInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        autoSignInJob = attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { user -> onAuthSuccess(user) },
            onUnauthenticated = { }
        )
    }

    LaunchedEffect(incomingEmailLink) {
        if (!incomingEmailLink.isNullOrBlank()) {
            selectedMethod = AuthMethod.EMAIL
            showEmailLinkPaste = true
            emailLinkInput = incomingEmailLink
            if (emailInput.contains("@") && emailInput.contains(".")) {
                isLoading = true
                authStep = AuthStepStatus.VERIFYING_FIREBASE
                completeEmailLinkSignIn(
                    context = context,
                    email = emailInput,
                    emailLink = incomingEmailLink,
                    scope = scope,
                    isArabic = isArabic,
                    onAuthSuccess = { user ->
                        isLoading = false
                        authStep = AuthStepStatus.IDLE
                        onSavePendingEmail("")
                        onConsumeIncomingEmailLink()
                        onAuthSuccess(user)
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        authStep = AuthStepStatus.IDLE
                        errorMessage = msg
                        lastDiagnosticError = msg
                        onConsumeIncomingEmailLink()
                    }
                )
            } else {
                infoMessage = if (isArabic) "أدخل بريدك الإلكتروني ثم اضغط «إكمال الدخول بالرابط»."
                else "Enter your email address, then tap Complete Sign-In with Link."
                onConsumeIncomingEmailLink()
            }
        }
    }

    fun launchGoogleFlow(clearCache: Boolean, oneTapAll: Boolean) {
        autoSignInJob?.cancel()
        activeAuthJob?.cancel()
        errorMessage = null
        infoMessage = null
        isLoading = true
        authStep = if (clearCache) AuthStepStatus.CLEARING_STATE else AuthStepStatus.OPENING_PICKER
        activeAuthJob = onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            isArabic = isArabic,
            clearCachedStateFirst = clearCache,
            useOneTapAllAccounts = oneTapAll,
            onStepChange = { authStep = it },
            onAuthSuccess = { user ->
                isLoading = false
                authStep = AuthStepStatus.IDLE
                onAuthSuccess(user)
            },
            onAuthError = { msg ->
                isLoading = false
                authStep = AuthStepStatus.IDLE
                errorMessage = msg
                lastDiagnosticError = msg
            },
            onAuthCancelled = { hint ->
                isLoading = false
                authStep = AuthStepStatus.IDLE
                if (!hint.isNullOrBlank()) {
                    infoMessage = hint
                    lastDiagnosticError = hint
                }
            }
        )
    }

    val stepLabel = when (authStep) {
        AuthStepStatus.OPENING_PICKER -> strings.authStepOpening
        AuthStepStatus.VERIFYING_FIREBASE -> strings.authStepVerifying
        AuthStepStatus.CLEARING_STATE -> strings.authStepClearing
        AuthStepStatus.SENDING_CODE -> strings.authStepSendingCode
        AuthStepStatus.VERIFYING_CODE -> strings.authStepVerifying
        AuthStepStatus.IDLE -> strings.signingIn
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_auth_hero_1797699722237),
            contentDescription = strings.appName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(330.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.25f),
                            MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onToggleLanguage,
                    modifier = Modifier.testTag("auth_language_toggle")
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = strings.languageLabel, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(if (language == AppLanguage.AR) "English" else "العربية")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showDiagnostics = true },
                        modifier = Modifier.testTag("auth_diagnostics_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BugReport,
                            contentDescription = strings.authDiagnosticsTitle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("auth_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (themeMode == ThemeMode.LIGHT) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = strings.themeLabel,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            Column(
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_darkchat_icon_1797699721375),
                    contentDescription = strings.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.authSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(20.dp))

                // Method selector pill bar
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AuthMethodTab(
                            selected = selectedMethod == AuthMethod.GOOGLE,
                            label = strings.authTabGoogle,
                            icon = Icons.Rounded.AccountCircle,
                            modifier = Modifier.weight(1f).testTag("auth_tab_google"),
                            onClick = {
                                selectedMethod = AuthMethod.GOOGLE
                                errorMessage = null
                                infoMessage = null
                            }
                        )
                        AuthMethodTab(
                            selected = selectedMethod == AuthMethod.PHONE,
                            label = strings.authTabPhone,
                            icon = Icons.Outlined.PhoneAndroid,
                            modifier = Modifier.weight(1f).testTag("auth_tab_phone"),
                            onClick = {
                                selectedMethod = AuthMethod.PHONE
                                errorMessage = null
                                infoMessage = null
                            }
                        )
                        AuthMethodTab(
                            selected = selectedMethod == AuthMethod.EMAIL,
                            label = strings.authTabEmail,
                            icon = Icons.Outlined.Email,
                            modifier = Modifier.weight(1f).testTag("auth_tab_email"),
                            onClick = {
                                selectedMethod = AuthMethod.EMAIL
                                errorMessage = null
                                infoMessage = null
                            }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Error / Info feedback banners
                errorMessage?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = msg,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { errorMessage = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }

                infoMessage?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = msg,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { infoMessage = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }

                // Active Method Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = selectedMethod,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "auth_method_switch"
                    ) { method ->
                        Column(
                            modifier = Modifier.padding(18.dp).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (method) {
                                AuthMethod.GOOGLE -> {
                                    Button(
                                        onClick = { launchGoogleFlow(clearCache = false, oneTapAll = false) },
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("google_sign_in_button")
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(stepLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                        } else {
                                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(22.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Text(strings.signInWithGoogle, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { launchGoogleFlow(clearCache = false, oneTapAll = true) },
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("google_onetap_button")
                                    ) {
                                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(strings.signInGoogleOneTap, style = MaterialTheme.typography.labelMedium)
                                    }

                                    TextButton(
                                        onClick = { launchGoogleFlow(clearCache = true, oneTapAll = false) },
                                        enabled = !isLoading,
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .testTag("google_switch_account_button")
                                    ) {
                                        Icon(Icons.Outlined.SwitchAccount, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.signInSwitchAccount, style = MaterialTheme.typography.labelMedium)
                                    }
                                }

                                AuthMethod.PHONE -> {
                                    Text(
                                        text = strings.signInWithPhone,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedTextField(
                                        value = phoneNumber,
                                        onValueChange = { phoneNumber = it },
                                        label = { Text(strings.phoneNumberLabel) },
                                        placeholder = { Text(strings.phoneHint) },
                                        leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("auth_phone_input")
                                    )

                                    if (verificationId == null) {
                                        Button(
                                            onClick = {
                                                autoSignInJob?.cancel()
                                                errorMessage = null
                                                infoMessage = null
                                                isLoading = true
                                                authStep = AuthStepStatus.SENDING_CODE
                                                startPhoneVerification(
                                                    context = context,
                                                    phoneNumber = phoneNumber,
                                                    isArabic = isArabic,
                                                    resendToken = resendToken,
                                                    onCodeSent = { vId, token ->
                                                        verificationId = vId
                                                        resendToken = token
                                                        isLoading = false
                                                        authStep = AuthStepStatus.IDLE
                                                        infoMessage = if (isArabic) "تم إرسال رمز التحقق SMS." else "Verification SMS sent."
                                                    },
                                                    onAutoVerified = { user ->
                                                        isLoading = false
                                                        authStep = AuthStepStatus.IDLE
                                                        onAuthSuccess(user)
                                                    },
                                                    onError = { msg ->
                                                        isLoading = false
                                                        authStep = AuthStepStatus.IDLE
                                                        errorMessage = msg
                                                        lastDiagnosticError = msg
                                                    }
                                                )
                                            },
                                            enabled = !isLoading,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("send_otp_button")
                                        ) {
                                            if (isLoading) {
                                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                            } else {
                                                Text(strings.sendOtpBtn)
                                            }
                                        }
                                    } else {
                                        OutlinedTextField(
                                            value = otpCode,
                                            onValueChange = { otpCode = it.filter { ch -> ch.isDigit() }.take(8) },
                                            label = { Text(strings.otpCodeLabel) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("auth_otp_input")
                                        )
                                        Button(
                                            onClick = {
                                                val vId = verificationId ?: return@Button
                                                errorMessage = null
                                                isLoading = true
                                                authStep = AuthStepStatus.VERIFYING_CODE
                                                verifyPhoneOtpCode(
                                                    verificationId = vId,
                                                    smsCode = otpCode,
                                                    scope = scope,
                                                    isArabic = isArabic,
                                                    onAuthSuccess = { user ->
                                                        isLoading = false
                                                        authStep = AuthStepStatus.IDLE
                                                        onAuthSuccess(user)
                                                    },
                                                    onAuthError = { msg ->
                                                        isLoading = false
                                                        authStep = AuthStepStatus.IDLE
                                                        errorMessage = msg
                                                        lastDiagnosticError = msg
                                                    }
                                                )
                                            },
                                            enabled = !isLoading,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("verify_otp_button")
                                        ) {
                                            Text(strings.verifyOtpBtn)
                                        }
                                        TextButton(
                                            onClick = { verificationId = null; otpCode = "" },
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        ) {
                                            Text(strings.resendOtpBtn)
                                        }
                                    }
                                    Text(
                                        text = strings.authConsoleNotePhone,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                AuthMethod.EMAIL -> {
                                    Text(
                                        text = strings.signInWithEmailLink,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedTextField(
                                        value = emailInput,
                                        onValueChange = { emailInput = it; emailLinkSent = false },
                                        label = { Text(strings.emailLabel) },
                                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                                    )
                                    if (emailLinkSent) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                                Text(strings.emailLinkSentMsg, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            autoSignInJob?.cancel()
                                            errorMessage = null
                                            infoMessage = null
                                            isLoading = true
                                            authStep = AuthStepStatus.SENDING_CODE
                                            sendPasswordlessEmailLink(
                                                context = context,
                                                email = emailInput,
                                                scope = scope,
                                                isArabic = isArabic,
                                                    onSent = {
                                                        isLoading = false
                                                        authStep = AuthStepStatus.IDLE
                                                        emailLinkSent = true
                                                        showEmailLinkPaste = true
                                                        onSavePendingEmail(emailInput)
                                                    },
                                                    onError = { msg ->
                                                        isLoading = false
                                                        authStep = AuthStepStatus.IDLE
                                                        errorMessage = msg
                                                        lastDiagnosticError = msg
                                                    }
                                                )
                                            },
                                            enabled = !isLoading,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("send_email_link_button")
                                        ) {
                                            if (isLoading) {
                                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                                            } else {
                                                Text(strings.sendEmailLinkBtn)
                                            }
                                        }
                                        TextButton(
                                            onClick = { showEmailLinkPaste = !showEmailLinkPaste },
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        ) {
                                            Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.emailLinkTogglePaste, style = MaterialTheme.typography.labelMedium)
                                        }
                                        if (showEmailLinkPaste) {
                                            OutlinedTextField(
                                                value = emailLinkInput,
                                                onValueChange = { emailLinkInput = it },
                                                label = { Text(strings.emailLinkPasteLabel) },
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth().testTag("auth_email_link_input")
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    errorMessage = null
                                                    isLoading = true
                                                    authStep = AuthStepStatus.VERIFYING_FIREBASE
                                                    completeEmailLinkSignIn(
                                                        context = context,
                                                        email = emailInput,
                                                        emailLink = emailLinkInput,
                                                        scope = scope,
                                                        isArabic = isArabic,
                                                        onAuthSuccess = { user ->
                                                            isLoading = false
                                                            authStep = AuthStepStatus.IDLE
                                                            onSavePendingEmail("")
                                                            onAuthSuccess(user)
                                                        },
                                                        onAuthError = { msg ->
                                                            isLoading = false
                                                            authStep = AuthStepStatus.IDLE
                                                            errorMessage = msg
                                                            lastDiagnosticError = msg
                                                        }
                                                    )
                                                },
                                                enabled = !isLoading && emailLinkInput.isNotBlank(),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("complete_email_link_button")
                                            ) {
                                                Text(strings.emailLinkCompleteBtn)
                                            }
                                        }
                                        Text(
                                            text = strings.authConsoleNoteEmail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                Spacer(Modifier.height(12.dp))

                // Local Guest Mode Entry Card (zero anonymous Firebase auth)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            guestNameInput = strings.guestDefaultName
                            showGuestDialog = true
                        }
                        .testTag("auth_guest_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PersonOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.continueAsGuest,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.guestSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Diagnostics link button
                TextButton(
                    onClick = { showDiagnostics = true },
                    modifier = Modifier.testTag("auth_diagnostics_link")
                ) {
                    Icon(Icons.Outlined.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.authDiagnosticsBtn, style = MaterialTheme.typography.labelMedium)
                }

                Spacer(Modifier.height(8.dp))

                // Security Note
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = strings.authSecurityNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showGuestDialog) {
        AlertDialog(
            onDismissRequest = { showGuestDialog = false },
            title = { Text(strings.guestDialogTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.guestDialogBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = guestNameInput,
                        onValueChange = { guestNameInput = it.take(32) },
                        label = { Text(strings.guestNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("guest_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalName = guestNameInput.trim().ifBlank { strings.guestDefaultName }
                        showGuestDialog = false
                        onContinueAsGuest(finalName)
                    },
                    modifier = Modifier.testTag("guest_confirm_button")
                ) { Text(strings.guestEnterBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showGuestDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showDiagnostics) {
        val diag = remember(showDiagnostics) { computeAuthDiagnostics(context) }
        AlertDialog(
            onDismissRequest = { showDiagnostics = false },
            title = { Text(strings.authDiagnosticsTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DiagRow("Package", diag.packageName)
                    DiagRow("SHA-1", diag.sha1Fingerprint, mono = true)
                    DiagRow("Project ID", diag.projectId, mono = true)
                    DiagRow("Auth Domain", diag.authDomain, mono = true)
                    DiagRow("Database ID", diag.databaseId, mono = true)
                    DiagRow("Web Client ID", if (diag.hasWebClientId) diag.maskedWebClientId else "MISSING")
                    DiagRow("Platform", diag.androidVersion)
                    DiagRow("Auth Session", diag.currentEmail ?: diag.currentUid ?: "Signed out")
                    if (!lastDiagnosticError.isNullOrBlank()) {
                        HorizontalDivider()
                        Text(
                            text = "Last Error:\n$lastDiagnosticError",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val report = buildString {
                        appendLine("Package: ${diag.packageName}")
                        appendLine("SHA-1: ${diag.sha1Fingerprint}")
                        appendLine("ProjectId: ${diag.projectId}")
                        appendLine("AuthDomain: ${diag.authDomain}")
                        appendLine("DB: ${diag.databaseId}")
                        appendLine("WebClientId: ${if (diag.hasWebClientId) "OK (${diag.maskedWebClientId})" else "MISSING"}")
                        appendLine("Platform: ${diag.androidVersion}")
                        if (!lastDiagnosticError.isNullOrBlank()) appendLine("LastError: $lastDiagnosticError")
                    }
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Dark Chat Diagnostics", report))
                    Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.copyBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiagnostics = false }) { Text(strings.close) }
            }
        )
    }
}

@Composable
private fun AuthMethodTab(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String, mono: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (mono) JetBrainsMonoFamily else null,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
