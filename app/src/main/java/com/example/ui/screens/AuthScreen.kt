package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AuthSession
import com.example.core.ServerApiClient
import com.example.core.ServerHealth
import com.example.data.AuthProfileRepository
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

private enum class AuthTab { PASSWORD, OTP, GUEST }

@Composable
fun AuthScreen(
    api: ServerApiClient,
    authRepo: AuthProfileRepository,
    serverUrl: String,
    language: AppLanguage,
    themeMode: ThemeMode,
    onChangeServerUrl: (String) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onContinueAsLocalGuest: (String) -> Unit,
    onAuthSuccess: (AuthSession) -> Unit
) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val isAr = language == AppLanguage.AR

    var activeTab by remember { mutableStateOf(AuthTab.PASSWORD) }
    var isRegisterMode by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var otpSent by remember { mutableStateOf(false) }
    var guestName by remember { mutableStateOf("") }

    var health by remember { mutableStateOf<ServerHealth?>(null) }
    var checkingHealth by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var showAdminClaimDialog by remember { mutableStateOf(false) }

    fun refreshHealth(targetUrl: String = serverUrl) {
        scope.launch {
            checkingHealth = true
            health = api.checkHealth(targetUrl)
            checkingHealth = false
        }
    }

    LaunchedEffect(serverUrl) {
        refreshHealth(serverUrl)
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
                .height(290.dp)
                .align(Alignment.TopCenter)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(310.dp)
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
                        onClick = { showServerDialog = true },
                        modifier = Modifier.testTag("auth_server_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Dns,
                            contentDescription = if (isAr) "إعدادات الخادم" else "Server settings",
                            tint = if (health?.ok == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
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

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_darkchat_icon_1797699721375),
                    contentDescription = strings.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(76.dp).clip(RoundedCornerShape(22.dp))
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isAr) "خادم Node.js خاص • قاعدة بيانات JSON • تحديثات لحظية"
                    else "Self-hosted Node.js • JSON DB • Live SSE Sync",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))

                // Live server status pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (health?.ok == true) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                    },
                    modifier = Modifier
                        .clickable { showServerDialog = true }
                        .testTag("auth_server_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (checkingHealth) {
                            CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = if (health?.ok == true) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = if (health?.ok == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        val h = health
                        Text(
                            text = when {
                                checkingHealth -> if (isAr) "جارٍ فحص الخادم..." else "Checking server..."
                                h != null && h.ok -> if (isAr) {
                                    "متصل (${h.latencyMs}ms) • $serverUrl"
                                } else {
                                    "Online (${h.latencyMs}ms) • $serverUrl"
                                }
                                else -> if (isAr) {
                                    "غير متصل • اضغط لضبط رابط الخادم"
                                } else {
                                    "Offline • Tap to configure server"
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // One-time admin claim shortcut if server is online & no admin claimed yet
                if (health?.ok == true && health?.hasAdmin == false) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { showAdminClaimDialog = true },
                        modifier = Modifier.testTag("claim_admin_button")
                    ) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isAr) "إعداد حساب المشرف لأول مرة" else "First-run: Claim Admin Account",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AuthPillTab(
                            selected = activeTab == AuthTab.PASSWORD,
                            label = if (isAr) "حساب" else "Account",
                            icon = Icons.Outlined.Lock,
                            modifier = Modifier.weight(1f).testTag("auth_tab_password"),
                            onClick = { activeTab = AuthTab.PASSWORD; errorMsg = null; infoMsg = null }
                        )
                        AuthPillTab(
                            selected = activeTab == AuthTab.OTP,
                            label = if (isAr) "رمز بريد" else "OTP",
                            icon = Icons.Outlined.Email,
                            modifier = Modifier.weight(1f).testTag("auth_tab_otp"),
                            onClick = { activeTab = AuthTab.OTP; errorMsg = null; infoMsg = null }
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
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                                AuthTab.PASSWORD -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            shape = RoundedCornerShape(999.dp),
                                            selected = !isRegisterMode,
                                            onClick = { isRegisterMode = false; errorMsg = null },
                                            label = { Text(if (isAr) "تسجيل الدخول" else "Sign In") }
                                        )
                                        FilterChip(
                                            shape = RoundedCornerShape(999.dp),
                                            selected = isRegisterMode,
                                            onClick = { isRegisterMode = true; errorMsg = null },
                                            label = { Text(if (isAr) "إنشاء حساب" else "Create Account") }
                                        )
                                    }

                                    if (isRegisterMode) {
                                        OutlinedTextField(
                                            value = displayName,
                                            onValueChange = { displayName = it.take(40) },
                                            label = { Text(strings.displayNameLabel) },
                                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("auth_name_input")
                                        )
                                    }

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

                                    var showPassword by remember { mutableStateOf(false) }
                                    OutlinedTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        label = { Text(if (isAr) "كلمة المرور" else "Password") },
                                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                        trailingIcon = {
                                            IconButton(onClick = { showPassword = !showPassword }) {
                                                Icon(
                                                    if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                    contentDescription = if (isAr) "إظهار/إخفاء كلمة المرور" else "Toggle password visibility"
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
                                            errorMsg = null
                                            infoMsg = null
                                            isLoading = true
                                            scope.launch {
                                                val result = if (isRegisterMode) {
                                                    authRepo.registerWithEmail(email, password, displayName)
                                                } else {
                                                    authRepo.loginWithEmail(email, password)
                                                }
                                                isLoading = false
                                                result.onSuccess { session -> onAuthSuccess(session) }
                                                    .onFailure { err -> errorMsg = err.localizedMessage }
                                            }
                                        },
                                        enabled = !isLoading && email.isNotBlank() && password.length >= 6,
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("auth_submit_button")
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        } else {
                                            Text(
                                                if (isRegisterMode) {
                                                    if (isAr) "إنشاء حساب والدخول" else "Create Account"
                                                } else {
                                                    if (isAr) "دخول إلى الخادم" else "Sign In"
                                                }
                                            )
                                        }
                                    }
                                }

                                AuthTab.OTP -> {
                                    var isResetMode by remember { mutableStateOf(false) }
                                    var newPassReset by remember { mutableStateOf("") }

                                    Text(
                                        text = if (isResetMode) {
                                            if (isAr) "استعادة كلمة المرور عبر Brevo" else "Reset Password via Brevo"
                                        } else {
                                            if (isAr) "الدخول برمز تحقق عبر Brevo" else "Email OTP via Server-side Brevo"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isAr) {
                                            "مفاتيح Brevo محفوظة بأمان داخل server/.env على الخادم فقط ولا تُضمَّن داخل التطبيق."
                                        } else {
                                            "Brevo API keys stay safely inside server/.env and are never packaged in the APK."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            shape = RoundedCornerShape(999.dp),
                                            selected = !isResetMode,
                                            onClick = { isResetMode = false; otpSent = false; errorMsg = null },
                                            label = { Text(if (isAr) "دخول بالرمز" else "OTP Login") }
                                        )
                                        FilterChip(
                                            shape = RoundedCornerShape(999.dp),
                                            selected = isResetMode,
                                            onClick = { isResetMode = true; otpSent = false; errorMsg = null },
                                            label = { Text(if (isAr) "نسيت كلمة المرور" else "Reset Password") }
                                        )
                                    }

                                    if (health?.ok == true && health?.brevoConfigured == false) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = if (isAr) {
                                                    "لتفعيل OTP: أضف BREVO_API_KEY و BREVO_SENDER_EMAIL في server/.env ثم أعد تشغيل الخادم."
                                                } else {
                                                    "To enable OTP: set BREVO_API_KEY & BREVO_SENDER_EMAIL in server/.env and restart."
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(10.dp)
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = email,
                                        onValueChange = { email = it },
                                        label = { Text(strings.emailLabel) },
                                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("otp_email_input")
                                    )

                                    if (otpSent) {
                                        if (isResetMode) {
                                            var showResetPass by remember { mutableStateOf(false) }
                                            OutlinedTextField(
                                                value = newPassReset,
                                                onValueChange = { newPassReset = it },
                                                label = { Text(if (isAr) "كلمة المرور الجديدة" else "New Password") },
                                                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                                trailingIcon = {
                                                    IconButton(onClick = { showResetPass = !showResetPass }) {
                                                        Icon(
                                                            if (showResetPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                            contentDescription = if (isAr) "إظهار/إخفاء كلمة المرور" else "Toggle password visibility"
                                                        )
                                                    }
                                                },
                                                visualTransformation = if (showResetPass) VisualTransformation.None else PasswordVisualTransformation(),
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        } else {
                                            OutlinedTextField(
                                                value = displayName,
                                                onValueChange = { displayName = it.take(40) },
                                                label = { Text(if (isAr) "الاسم (للمستخدمين الجدد)" else "Display Name (new users)") },
                                                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                                singleLine = true,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        OutlinedTextField(
                                            value = otpCode,
                                            onValueChange = { otpCode = it.filter(Char::isDigit).take(6) },
                                            label = { Text(if (isAr) "رمز التحقق (6 أرقام)" else "6-digit Code") },
                                            leadingIcon = { Icon(Icons.Outlined.Pin, contentDescription = null) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("otp_code_input")
                                        )
                                        Button(
                                            onClick = {
                                                errorMsg = null
                                                infoMsg = null
                                                isLoading = true
                                                scope.launch {
                                                    if (isResetMode) {
                                                        authRepo.resetPasswordWithOtp(email, otpCode, newPassReset)
                                                            .onSuccess { msg ->
                                                                isLoading = false
                                                                otpSent = false
                                                                otpCode = ""
                                                                newPassReset = ""
                                                                infoMsg = msg
                                                            }
                                                            .onFailure { err ->
                                                                isLoading = false
                                                                errorMsg = err.localizedMessage
                                                            }
                                                    } else {
                                                        authRepo.verifyOtpAndLogin(email, otpCode, displayName)
                                                            .onSuccess { session ->
                                                                isLoading = false
                                                                onAuthSuccess(session)
                                                            }
                                                            .onFailure { err ->
                                                                isLoading = false
                                                                errorMsg = err.localizedMessage
                                                            }
                                                    }
                                                }
                                            },
                                            enabled = !isLoading && otpCode.length == 6 && (!isResetMode || newPassReset.length >= 6),
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("otp_verify_button")
                                        ) {
                                            Text(if (isResetMode) (if (isAr) "تحديث كلمة المرور" else "Update Password") else strings.verifyOtpBtn)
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
                                                    authRepo.sendOtp(email, if (isResetMode) "reset" else "login")
                                                        .onSuccess { msg ->
                                                            isLoading = false
                                                            otpSent = true
                                                            infoMsg = msg
                                                        }
                                                        .onFailure { err ->
                                                            isLoading = false
                                                            errorMsg = err.localizedMessage
                                                        }
                                                }
                                            },
                                            enabled = !isLoading && email.isNotBlank(),
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("otp_send_button")
                                        ) {
                                            if (isLoading) {
                                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                            } else {
                                                Text(if (isAr) "إرسال رمز التحقق عبر Brevo" else "Send Code via Brevo")
                                            }
                                        }
                                    }
                                }

                                AuthTab.GUEST -> {
                                    Text(
                                        text = if (isAr) "الدخول السريع كضيف (بدون خادم)" else "Quick Offline Guest Mode",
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
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("guest_local_enter_button")
                                    ) {
                                        Text(strings.guestEnterBtn)
                                    }
                                    Text(
                                        text = if (isAr) "يعمل محلياً فوراً لملاحظاتك واستطلاعاتك حتى لو كان خادم Termux مغلقاً."
                                        else "Works instantly offline for local notes & polls even while your Termux server is stopped.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = { showServerDialog = true },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Outlined.Dns, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isAr) "إعداد رابط خادم Node.js (Termux / سحابة)" else "Configure Node.js Server URL")
                }

                Spacer(Modifier.height(10.dp))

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
                            text = if (isAr) "كلمات المرور مشفّرة بـ scrypt على الخادم ولا توجد أي مفاتيح سرية داخل التطبيق."
                            else "Passwords are scrypt-hashed on your server; no private API keys live in the APK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showServerDialog) {
        var urlDraft by remember(serverUrl) { mutableStateOf(serverUrl) }
        var testStatus by remember { mutableStateOf<ServerHealth?>(health) }
        var testing by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (isAr) "رابط خادم Dark Chat" else "Dark Chat Server URL", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        label = { Text("Server URL") },
                        placeholder = { Text(ServerApiClient.DEFAULT_SERVER_URL) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("server_url_input")
                    )
                    Text(
                        text = if (isAr) "اختصارات سريعة:" else "Quick presets:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            shape = RoundedCornerShape(999.dp),
                            selected = urlDraft.trimEnd('/') == ServerApiClient.DEFAULT_SERVER_URL,
                            onClick = { urlDraft = ServerApiClient.DEFAULT_SERVER_URL },
                            label = { Text("Domain", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            shape = RoundedCornerShape(999.dp),
                            selected = urlDraft.trimEnd('/') == ServerApiClient.LOCAL_TERMUX_URL,
                            onClick = { urlDraft = ServerApiClient.LOCAL_TERMUX_URL },
                            label = { Text("Termux", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            shape = RoundedCornerShape(999.dp),
                            selected = urlDraft.trimEnd('/') == ServerApiClient.EMULATOR_SERVER_URL,
                            onClick = { urlDraft = ServerApiClient.EMULATOR_SERVER_URL },
                            label = { Text("Emulator", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    OutlinedButton(
                        shape = RoundedCornerShape(999.dp),
                        onClick = {
                            testing = true
                            scope.launch {
                                val res = api.checkHealth(urlDraft)
                                testStatus = res
                                testing = false
                            }
                        },
                        enabled = !testing,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (testing) "..." else if (isAr) "اختبار الاتصال" else "Test Connection")
                    }
                    testStatus?.let { st ->
                        HorizontalDivider()
                        if (st.ok) {
                            Text(
                                text = "OK • v${st.version} • ${st.storage} • ${st.latencyMs}ms\nBrevo: ${if (st.brevoConfigured) "Active (${st.brevoSenderName})" else "Off"}\nLiveKit: ${if (st.livekitConfigured) "Ready" else "Off"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Text(
                                text = "Offline: ${st.errorMessage}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    onClick = {
                        val normalized = ServerApiClient.normalizeServerUrl(urlDraft)
                        onChangeServerUrl(normalized)
                        refreshHealth(normalized)
                        showServerDialog = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) { Text(strings.close) }
            }
        )
    }

    if (showAdminClaimDialog) {
        var adminEmail by remember { mutableStateOf("") }
        var adminPass by remember { mutableStateOf("") }
        var showAdminPass by remember { mutableStateOf(false) }
        var adminName by remember { mutableStateOf("Admin") }
        var claimErr by remember { mutableStateOf<String?>(null) }
        var claiming by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAdminClaimDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(if (isAr) "إعداد حساب المشرف لأول مرة" else "Claim First-Run Admin Account", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isAr) "هذا الإعداد يعمل مرة واحدة فقط عند أول تشغيل للخادم قبل إضافة حساب مشرف."
                        else "This one-time setup locks automatically once the first admin account is created.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = adminName, onValueChange = { adminName = it }, label = { Text(strings.displayNameLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = adminEmail, onValueChange = { adminEmail = it }, label = { Text(strings.emailLabel) }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = adminPass,
                        onValueChange = { adminPass = it },
                        label = { Text(if (isAr) "كلمة المرور (8 أحرف+)" else "Password (8+ chars)") },
                        trailingIcon = {
                            IconButton(onClick = { showAdminPass = !showAdminPass }) {
                                Icon(
                                    if (showAdminPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (isAr) "إظهار/إخفاء كلمة المرور" else "Toggle password visibility"
                                )
                            }
                        },
                        visualTransformation = if (showAdminPass) VisualTransformation.None else PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    claimErr?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(999.dp),
                    enabled = !claiming && adminEmail.isNotBlank() && adminPass.length >= 8,
                    onClick = {
                        claiming = true
                        claimErr = null
                        scope.launch {
                            authRepo.bootstrapAdmin(adminEmail, adminPass, adminName)
                                .onSuccess { session ->
                                    claiming = false
                                    showAdminClaimDialog = false
                                    onAuthSuccess(session)
                                }
                                .onFailure { err ->
                                    claiming = false
                                    claimErr = err.localizedMessage
                                }
                        }
                    }
                ) { Text(if (claiming) "..." else strings.create) }
            },
            dismissButton = { TextButton(onClick = { showAdminClaimDialog = false }) { Text(strings.cancel) } }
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
        shape = RoundedCornerShape(999.dp),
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
