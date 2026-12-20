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
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AuthResult
import com.example.core.SupabaseAuthManager
import com.example.core.SupabaseConfig
import com.example.core.SupabaseSession
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

private enum class SupabaseAuthTab { SIGN_IN, SIGN_UP, OTP, GUEST }

@Composable
fun AuthScreen(
    authManager: SupabaseAuthManager,
    language: AppLanguage,
    themeMode: ThemeMode,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onContinueAsLocalGuest: (String) -> Unit,
    onAuthSuccess: (SupabaseSession) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = language == AppLanguage.AR

    var activeTab by remember { mutableStateOf(SupabaseAuthTab.SIGN_IN) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var showHealthDialog by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }

    // Email + Password
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    // OTP (Email or Phone)
    var usePhoneOtp by remember { mutableStateOf(false) }
    var phone by remember { mutableStateOf("+20") }
    var otpEmail by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }

    // Guest
    var guestName by remember { mutableStateOf("") }

    // Live health status dot on header
    var healthBadge by remember { mutableStateOf<SupabaseConfig.HealthReport?>(null) }
    LaunchedEffect(Unit) {
        healthBadge = SupabaseConfig.checkHealth()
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
                        onClick = { showHealthDialog = true },
                        modifier = Modifier.testTag("auth_diagnostics_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = "Supabase Health",
                            tint = when {
                                healthBadge?.authReachable == true -> MaterialTheme.colorScheme.primary
                                healthBadge != null -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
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
                    text = if (isAr) "مدعوم بـ Supabase • تسجيل دخول فوري وآمن" else "Powered by Supabase • Fast & Reliable Auth",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                healthBadge?.let { h ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (h.authReachable) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        modifier = Modifier.clickable { showHealthDialog = true }
                    ) {
                        Text(
                            text = when {
                                h.authReachable && h.schemaReady -> if (isAr) "● Supabase متصل والقاعدة جاهزة" else "● Supabase Connected & Ready"
                                h.authReachable && !h.schemaReady -> if (isAr) "● Supabase متصل — نفّذ supabase_schema.sql" else "● Supabase Connected — run supabase_schema.sql"
                                else -> if (isAr) "● تعذّر الاتصال بـ Supabase — اضغط للفحص" else "● Cannot reach Supabase — tap to inspect"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (h.authReachable) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 4-tab bar
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        AuthPillTab(
                            selected = activeTab == SupabaseAuthTab.SIGN_IN,
                            label = if (isAr) "دخول" else "Sign In",
                            icon = Icons.Outlined.Email,
                            modifier = Modifier.weight(1f).testTag("auth_tab_signin"),
                            onClick = { activeTab = SupabaseAuthTab.SIGN_IN; errorMsg = null; infoMsg = null }
                        )
                        AuthPillTab(
                            selected = activeTab == SupabaseAuthTab.SIGN_UP,
                            label = if (isAr) "جديد" else "Sign Up",
                            icon = Icons.Outlined.PersonAdd,
                            modifier = Modifier.weight(1f).testTag("auth_tab_signup"),
                            onClick = { activeTab = SupabaseAuthTab.SIGN_UP; errorMsg = null; infoMsg = null }
                        )
                        AuthPillTab(
                            selected = activeTab == SupabaseAuthTab.OTP,
                            label = "OTP",
                            icon = Icons.Outlined.Pin,
                            modifier = Modifier.weight(1f).testTag("auth_tab_otp"),
                            onClick = { activeTab = SupabaseAuthTab.OTP; errorMsg = null; infoMsg = null }
                        )
                        AuthPillTab(
                            selected = activeTab == SupabaseAuthTab.GUEST,
                            label = if (isAr) "ضيف" else "Guest",
                            icon = Icons.Outlined.PersonOutline,
                            modifier = Modifier.weight(1f).testTag("auth_tab_guest"),
                            onClick = { activeTab = SupabaseAuthTab.GUEST; errorMsg = null; infoMsg = null }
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
                            Text(msg, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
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
                        label = "supabase_auth_tab"
                    ) { tab ->
                        Column(
                            modifier = Modifier.padding(18.dp).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (tab) {
                                SupabaseAuthTab.SIGN_IN -> {
                                    Text(
                                        text = if (isAr) "تسجيل الدخول بالبريد وكلمة المرور" else "Sign in with Email & Password",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text(strings.emailLabel) },
                                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                                    )
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = { Text(if (isAr) "كلمة المرور" else "Password") },
                                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                        trailingIcon = {
                                            IconButton(onClick = { showPassword = !showPassword }) {
                                                Icon(
                                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                    contentDescription = "Toggle password"
                                                )
                                            }
                                        },
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                                    )
                                    Button(
                                        onClick = {
                                            errorMsg = null; infoMsg = null; isLoading = true
                                            scope.launch {
                                                authManager.signInWithEmailPassword(email, password, isAr)
                                                    .onSuccess { session -> isLoading = false; onAuthSuccess(session) }
                                                    .onFailure { e -> isLoading = false; errorMsg = e.localizedMessage }
                                            }
                                        },
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("auth_sign_in_button")
                                    ) {
                                        if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        else Text(if (isAr) "تسجيل الدخول" else "Sign In")
                                    }
                                    TextButton(
                                        onClick = { showForgotDialog = true },
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    ) {
                                        Text(if (isAr) "نسيت كلمة المرور؟" else "Forgot password?")
                                    }
                                }

                                SupabaseAuthTab.SIGN_UP -> {
                                    Text(
                                        text = if (isAr) "إنشاء حساب جديد" else "Create a New Account",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedTextField(
                                        value = displayName,
                                        onValueChange = { displayName = it.take(40) },
                                        label = { Text(strings.displayNameLabel) },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("auth_name_input")
                                    )
                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text(strings.emailLabel) },
                                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = { Text(if (isAr) "كلمة المرور (6+ أحرف)" else "Password (6+ chars)") },
                                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                        trailingIcon = {
                                            IconButton(onClick = { showPassword = !showPassword }) {
                                                Icon(
                                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                    contentDescription = "Toggle password"
                                                )
                                            }
                                        },
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            errorMsg = null; infoMsg = null; isLoading = true
                                            scope.launch {
                                                authManager.signUpWithEmailPassword(email, password, displayName, isAr)
                                                    .onSuccess { res ->
                                                        isLoading = false
                                                        when (res) {
                                                            is AuthResult.Authenticated -> onAuthSuccess(res.session)
                                                            is AuthResult.MessageSent -> infoMsg = res.message
                                                        }
                                                    }
                                                    .onFailure { e -> isLoading = false; errorMsg = e.localizedMessage }
                                            }
                                        },
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("auth_sign_up_button")
                                    ) {
                                        if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        else Text(if (isAr) "إنشاء الحساب" else "Create Account")
                                    }
                                }

                                SupabaseAuthTab.OTP -> {
                                    Text(
                                        text = if (isAr) "الدخول برمز تحقق سريع (OTP)" else "Passwordless OTP Sign-In",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = !usePhoneOtp,
                                            onClick = { usePhoneOtp = false; otpSent = false; otpCode = ""; errorMsg = null },
                                            label = { Text(if (isAr) "رمز بريد إلكتروني" else "Email OTP") },
                                            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                        FilterChip(
                                            selected = usePhoneOtp,
                                            onClick = { usePhoneOtp = true; otpSent = false; otpCode = ""; errorMsg = null },
                                            label = { Text(if (isAr) "رمز هاتف SMS" else "Phone SMS") },
                                            leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                    }
                                    if (!usePhoneOtp) {
                                        OutlinedTextField(
                                            value = otpEmail,
                                            onValueChange = { otpEmail = it },
                                            label = { Text(strings.emailLabel) },
                                            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        OutlinedTextField(
                                            value = phone,
                                            onValueChange = { phone = it },
                                            label = { Text(strings.phoneNumberLabel) },
                                            placeholder = { Text(strings.phoneHint) },
                                            leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (otpSent) {
                                        OutlinedTextField(
                                            value = otpCode,
                                            onValueChange = { otpCode = it.filter { c -> c.isDigit() }.take(8) },
                                            label = { Text(strings.otpCodeLabel) },
                                            leadingIcon = { Icon(Icons.Outlined.Pin, contentDescription = null) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Button(
                                            onClick = {
                                                errorMsg = null; isLoading = true
                                                scope.launch {
                                                    val res = if (usePhoneOtp) authManager.verifyPhoneOtp(phone, otpCode, isAr)
                                                    else authManager.verifyEmailOtp(otpEmail, otpCode, isAr)
                                                    res.onSuccess { session -> isLoading = false; onAuthSuccess(session) }
                                                        .onFailure { e -> isLoading = false; errorMsg = e.localizedMessage }
                                                }
                                            },
                                            enabled = !isLoading,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth().height(50.dp)
                                        ) {
                                            if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                            else Text(strings.verifyOtpBtn)
                                        }
                                        TextButton(onClick = { otpSent = false; otpCode = "" }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                            Text(strings.resendOtpBtn)
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                errorMsg = null; infoMsg = null; isLoading = true
                                                scope.launch {
                                                    val res = if (usePhoneOtp) authManager.sendPhoneOtp(phone, isAr)
                                                    else authManager.sendEmailOtp(otpEmail, isAr)
                                                    res.onSuccess { msg -> isLoading = false; otpSent = true; infoMsg = msg }
                                                        .onFailure { e -> isLoading = false; errorMsg = e.localizedMessage }
                                                }
                                            },
                                            enabled = !isLoading,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.fillMaxWidth().height(50.dp)
                                        ) {
                                            if (isLoading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                            else Text(if (isAr) "إرسال رمز التحقق" else "Send OTP Code")
                                        }
                                    }
                                }

                                SupabaseAuthTab.GUEST -> {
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
                                        Text(if (isAr) "دخول محلي فوري (مضمون بدون إنترنت)" else "Instant Local Guest Mode (Offline Ready)")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val name = guestName.trim().ifBlank { strings.guestDefaultName }
                                            errorMsg = null; infoMsg = null; isLoading = true
                                            scope.launch {
                                                authManager.signInAnonymouslyCloud(name, isAr)
                                                    .onSuccess { session -> isLoading = false; onAuthSuccess(session) }
                                                    .onFailure { e -> isLoading = false; errorMsg = e.localizedMessage }
                                            }
                                        },
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("guest_cloud_enter_button")
                                    ) {
                                        if (isLoading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                        else Text(if (isAr) "دخول ضيف سحابي (Supabase Anonymous)" else "Cloud Guest (Supabase Anonymous)")
                                    }
                                    Text(
                                        text = if (isAr) "الضيف المحلي يعمل فوراً دون الحاجة لتفعيل أي إعداد، بينما الضيف السحابي يتطلب تفعيل Anonymous Sign-Ins في Supabase."
                                        else "Local Guest works instantly with zero setup. Cloud Guest requires enabling Anonymous Sign-Ins in Supabase.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                TextButton(onClick = { showHealthDialog = true }) {
                    Icon(Icons.Outlined.BugReport, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "فحص اتصال Supabase والقاعدة" else "Test Supabase Connection & Schema", style = MaterialTheme.typography.labelMedium)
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
                            text = if (isAr) "حماية PostgreSQL RLS + جلسات Supabase Auth بدون أخطاء SHA-1."
                            else "Protected by PostgreSQL RLS + Supabase Auth with zero SHA-1 errors.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showForgotDialog) {
        var resetEmail by remember { mutableStateOf(email) }
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text(if (isAr) "استعادة كلمة المرور" else "Reset Password") },
            text = {
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text(strings.emailLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    showForgotDialog = false
                    scope.launch {
                        authManager.sendPasswordReset(resetEmail, isAr)
                            .onSuccess { infoMsg = it }
                            .onFailure { errorMsg = it.localizedMessage }
                    }
                }) { Text(strings.send) }
            },
            dismissButton = { TextButton(onClick = { showForgotDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showHealthDialog) {
        var report by remember { mutableStateOf<SupabaseConfig.HealthReport?>(healthBadge) }
        var checking by remember { mutableStateOf(false) }
        LaunchedEffect(showHealthDialog) {
            checking = true
            val res = SupabaseConfig.checkHealth()
            report = res
            healthBadge = res
            checking = false
        }
        AlertDialog(
            onDismissRequest = { showHealthDialog = false },
            title = { Text(if (isAr) "تشخيص اتصال Supabase" else "Supabase Connection Diagnostics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("URL: ${SupabaseConfig.url}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                    Text("Publishable Key: ${SupabaseConfig.maskedKey()}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                    HorizontalDivider()
                    if (checking) {
                        Text(if (isAr) "جارٍ الاختبار..." else "Testing...", style = MaterialTheme.typography.bodySmall)
                    } else {
                        val h = report
                        Text("Auth (GoTrue): ${if (h?.authReachable == true) "✓" else "✗"} ${h?.authDetail ?: ""}", style = MaterialTheme.typography.bodySmall)
                        Text("Database (RLS): ${if (h?.schemaReady == true) "✓" else "⚠"} ${h?.restDetail ?: ""}", style = MaterialTheme.typography.bodySmall)
                        if (h?.schemaReady == false) {
                            Text(
                                text = if (isAr) "ملاحظة: شغّل ملف supabase_schema.sql مرة واحدة في Supabase Dashboard → SQL Editor لإنشاء الجداول وتفعيل RLS."
                                else "Tip: Run supabase_schema.sql once in Supabase Dashboard → SQL Editor to create tables and RLS policies.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val txt = "Supabase URL: ${SupabaseConfig.url}\nKey: ${SupabaseConfig.maskedKey()}\nAuth: ${report?.authDetail}\nDB: ${report?.restDetail}"
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Supabase Diagnostics", txt))
                    Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.copyBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHealthDialog = false }) { Text(strings.close) }
            }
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
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
