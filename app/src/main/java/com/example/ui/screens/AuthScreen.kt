package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.ResendEmailService
import com.example.core.onGoogleSignInClicked
import com.example.core.readFirestoreDatabaseIdOrNull
import com.example.core.readWebClientIdOrNull
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.security.MessageDigest

private enum class AuthTab { GOOGLE, RESEND_EMAIL, GUEST }

@Composable
fun AuthScreen(
    verifiedEmail: String,
    language: AppLanguage,
    themeMode: ThemeMode,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onEmailVerifiedViaResend: (String) -> Unit,
    onContinueAsLocalGuest: (String) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isAr = language == AppLanguage.AR

    var activeTab by remember { mutableStateOf(AuthTab.GOOGLE) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var showDiagnostics by remember { mutableStateOf(false) }

    // Resend email verification state
    var emailInput by remember(verifiedEmail) { mutableStateOf(verifiedEmail) }
    var otpCode by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }

    // Guest state
    var guestName by remember { mutableStateOf("") }

    val resendReady = remember { ResendEmailService.apiKeyConfigured() }
    val webClientPresent = remember(context) { readWebClientIdOrNull(context) != null }
    val dbId = remember(context) { readFirestoreDatabaseIdOrNull(context) ?: "-" }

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
                .height(300.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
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
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "English" else "العربية")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showDiagnostics = true },
                        modifier = Modifier.testTag("auth_diagnostics_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = strings.authDiagnosticsTitle,
                            tint = if (webClientPresent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("auth_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (themeMode == ThemeMode.LIGHT) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = strings.themeLabel
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Column(
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_darkchat_icon_1797699721375),
                    contentDescription = strings.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(78.dp).clip(RoundedCornerShape(22.dp))
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isAr) "Firebase Firestore + تحقق البريد عبر Resend"
                    else "Firebase Firestore + Resend Email Verification",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .clickable { showDiagnostics = true }
                        .testTag("auth_status_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (webClientPresent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isAr) {
                                "Firestore جاهز • Resend: ${if (resendReady) "مُفعّل" else "بانتظار المفتاح"}"
                            } else {
                                "Firestore Ready • Resend: ${if (resendReady) "Active" else "Needs Key"}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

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
                        AuthPillTab(
                            selected = activeTab == AuthTab.GOOGLE,
                            label = "Google",
                            icon = Icons.Rounded.AccountCircle,
                            modifier = Modifier.weight(1f).testTag("auth_tab_google"),
                            onClick = { activeTab = AuthTab.GOOGLE; errorMsg = null; infoMsg = null }
                        )
                        AuthPillTab(
                            selected = activeTab == AuthTab.RESEND_EMAIL,
                            label = "Resend",
                            icon = Icons.Outlined.Email,
                            modifier = Modifier.weight(1f).testTag("auth_tab_email"),
                            onClick = { activeTab = AuthTab.RESEND_EMAIL; errorMsg = null; infoMsg = null }
                        )
                        AuthPillTab(
                            selected = activeTab == AuthTab.GUEST,
                            label = if (isAr) "ضيف" else "Guest",
                            icon = Icons.Outlined.PersonOutline,
                            modifier = Modifier.weight(1f).testTag("auth_tab_guest"),
                            onClick = { activeTab = AuthTab.GUEST; errorMsg = null; infoMsg = null }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                errorMsg?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                msg,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { errorMsg = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }

                infoMsg?.let { msg ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(msg, color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { infoMsg = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "auth_tab_content"
                    ) { tab ->
                        Column(
                            modifier = Modifier.padding(18.dp).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (tab) {
                                AuthTab.GOOGLE -> {
                                    Text(
                                        text = if (isAr) "تسجيل الدخول عبر Google" else "Sign in with Google",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isAr) {
                                            "يمنحك وصولاً مباشراً وآمناً لقاعدة بيانات Cloud Firestore مع المزامنة اللحظية للمحادثات والمجموعات والقنوات."
                                        } else {
                                            "Connects securely to Cloud Firestore with real-time sync for chats, groups, communities, and channels."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (verifiedEmail.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Outlined.MarkEmailRead, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                                Text(
                                                    text = if (isAr) "تم تأكيد بريدك عبر Resend: $verifiedEmail"
                                                    else "Email verified via Resend: $verifiedEmail",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            errorMsg = null
                                            infoMsg = null
                                            isLoading = true
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                isAr = isAr,
                                                onAuthSuccess = {
                                                    isLoading = false
                                                    onAuthSuccess()
                                                },
                                                onAuthError = { msg ->
                                                    isLoading = false
                                                    errorMsg = msg
                                                },
                                                onAuthCancelled = {
                                                    isLoading = false
                                                }
                                            )
                                        },
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("google_sign_in_button")
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        } else {
                                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(strings.signInWithGoogle)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { activeTab = AuthTab.RESEND_EMAIL; errorMsg = null; infoMsg = null },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (isAr) "تأكيد البريد عبر Resend (رمز OTP)" else "Verify Email via Resend (OTP)"
                                        )
                                    }
                                }

                                AuthTab.RESEND_EMAIL -> {
                                    Text(
                                        text = if (isAr) "التحقق من البريد عبر Resend" else "Email Verification via Resend",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isAr) {
                                            "يرسل رمز تحقق حقيقي من 6 أرقام عبر Resend API. بعد التحقق، أكمل ربط الجلسة بـ Google للوصول إلى Firestore."
                                        } else {
                                            "Sends a real 6-digit OTP email through Resend API. After verifying, finish connecting with Google for Firestore access."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    if (!resendReady) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = if (isAr) {
                                                    "لتفعيل إرسال الإيميلات: أضف مفتاح RESEND_API_KEY (يبدأ بـ re_) في لوحة Secrets في AI Studio ثم أعد البناء."
                                                } else {
                                                    "To enable email delivery: add RESEND_API_KEY (starts with re_) in AI Studio Secrets, then rebuild."
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = emailInput,
                                        onValueChange = { emailInput = it },
                                        label = { Text(strings.emailLabel) },
                                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("resend_email_input")
                                    )

                                    if (otpSent) {
                                        OutlinedTextField(
                                            value = otpCode,
                                            onValueChange = { otpCode = it.filter(Char::isDigit).take(6) },
                                            label = { Text(if (isAr) "رمز التحقق (6 أرقام)" else "6-digit Verification Code") },
                                            leadingIcon = { Icon(Icons.Outlined.Pin, contentDescription = null) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("resend_otp_input")
                                        )
                                        Button(
                                            onClick = {
                                                errorMsg = null
                                                infoMsg = null
                                                ResendEmailService.verifyCode(emailInput, otpCode, isAr)
                                                    .onSuccess { confirmedEmail ->
                                                        otpSent = false
                                                        otpCode = ""
                                                        onEmailVerifiedViaResend(confirmedEmail)
                                                        infoMsg = if (isAr) {
                                                            "تم تأكيد البريد $confirmedEmail بنجاح! اضغط Google بالأسفل للدخول إلى Firestore."
                                                        } else {
                                                            "Email $confirmedEmail verified! Tap Continue with Google below to access Firestore."
                                                        }
                                                        activeTab = AuthTab.GOOGLE
                                                    }
                                                    .onFailure { e ->
                                                        errorMsg = e.localizedMessage
                                                    }
                                            },
                                            enabled = !isLoading && otpCode.length == 6,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resend_verify_button")
                                        ) {
                                            Text(strings.verifyOtpBtn)
                                        }
                                        TextButton(
                                            onClick = { otpSent = false; otpCode = "" },
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        ) {
                                            Text(strings.resendOtpBtn)
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                errorMsg = null
                                                infoMsg = null
                                                isLoading = true
                                                scope.launch {
                                                    ResendEmailService.sendVerificationCode(emailInput, isAr)
                                                        .onSuccess { msg ->
                                                            isLoading = false
                                                            otpSent = true
                                                            infoMsg = msg
                                                        }
                                                        .onFailure { e ->
                                                            isLoading = false
                                                            errorMsg = e.localizedMessage
                                                        }
                                                }
                                            },
                                            enabled = !isLoading,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resend_send_button")
                                        ) {
                                            if (isLoading) {
                                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                            } else {
                                                Text(if (isAr) "إرسال رمز التحقق عبر Resend" else "Send OTP via Resend")
                                            }
                                        }
                                    }
                                }

                                AuthTab.GUEST -> {
                                    Text(
                                        text = if (isAr) "الدخول السريع كضيف" else "Quick Guest Access",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedTextField(
                                        value = guestName,
                                        onValueChange = { guestName = it.take(32) },
                                        label = { Text(strings.guestNameLabel) },
                                        placeholder = { Text(strings.guestDefaultName) },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("guest_name_input")
                                    )
                                    Button(
                                        onClick = {
                                            val name = guestName.trim().ifBlank { strings.guestDefaultName }
                                            onContinueAsLocalGuest(name)
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("guest_local_enter_button")
                                    ) {
                                        Text(strings.guestEnterBtn)
                                    }
                                    Text(
                                        text = if (isAr) "وضع الضيف يعمل محلياً فوراً لملاحظاتك واستطلاعاتك بدون الحاجة لتسجيل الدخول."
                                        else "Guest mode works instantly offline for personal notes and polls with no sign-in required.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                TextButton(onClick = { showDiagnostics = true }) {
                    Icon(Icons.Outlined.CloudDone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.authDiagnosticsBtn, style = MaterialTheme.typography.labelMedium)
                }

                Spacer(Modifier.height(6.dp))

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
                                Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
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

    if (showDiagnostics) {
        val sha1 = remember(context) { computeAppSha1(context) }
        val webClientPreview = remember(context) {
            val id = readWebClientIdOrNull(context)
            if (id.isNullOrBlank()) "MISSING" else "OK (${id.take(10)}...${id.takeLast(6)})"
        }
        AlertDialog(
            onDismissRequest = { showDiagnostics = false },
            title = { Text(strings.authDiagnosticsTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Package: ${context.packageName}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                    Text("SHA-1: $sha1", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                    Text("DB ID: $dbId", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                    Text("WebClientId: $webClientPreview", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                    HorizontalDivider()
                    Text("Resend API: ${ResendEmailService.maskedKeyStatus()}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                    Text("Resend From: ${ResendEmailService.fromEmail()}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val txt = "Package: ${context.packageName}\nSHA-1: $sha1\nDB: $dbId\nWebClientId: $webClientPreview\nResend: ${ResendEmailService.maskedKeyStatus()}"
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Dark Chat Diagnostics", txt))
                    Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.copyBtn)
                }
            },
            dismissButton = { TextButton(onClick = { showDiagnostics = false }) { Text(strings.close) } }
        )
    }
}

@Composable
private fun AuthPillTab(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun computeAppSha1(context: Context): String = runCatching {
    val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
    }
    val certBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pkgInfo.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
    } else {
        @Suppress("DEPRECATION")
        pkgInfo.signatures?.firstOrNull()?.toByteArray()
    } ?: return "Unavailable"
    val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
    digest.joinToString(":") { "%02X".format(it) }
}.getOrDefault("Unavailable")
