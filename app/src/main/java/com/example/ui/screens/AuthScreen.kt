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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.LocalAuthManager
import com.example.core.LocalSession
import com.example.data.local.AppDatabase
import com.example.data.local.LocalDbSummary
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch

private enum class LocalAuthTab { SIGN_IN, SIGN_UP, GUEST }

@Composable
fun AuthScreen(
    authManager: LocalAuthManager,
    database: AppDatabase,
    language: AppLanguage,
    themeMode: ThemeMode,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onContinueAsLocalGuest: (String) -> Unit,
    onAuthSuccess: (LocalSession) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = language == AppLanguage.AR

    val rememberedAccounts by authManager.rememberedAccounts.collectAsStateWithLifecycle()

    var activeTab by remember(rememberedAccounts.size) {
        mutableStateOf(if (rememberedAccounts.isEmpty()) LocalAuthTab.SIGN_UP else LocalAuthTab.SIGN_IN)
    }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var showDbDialog by remember { mutableStateOf(false) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var guestName by remember { mutableStateOf("") }

    var dbSummary by remember { mutableStateOf<LocalDbSummary?>(null) }
    LaunchedEffect(rememberedAccounts.size) {
        dbSummary = runCatching { database.getSummary(context) }.getOrNull()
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
                        onClick = { showDbDialog = true },
                        modifier = Modifier.testTag("auth_db_status_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Storage,
                            contentDescription = if (isAr) "حالة قاعدة SQLite المحلية" else "Local SQLite Database Status",
                            tint = MaterialTheme.colorScheme.primary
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
                    text = if (isAr) "مدعوم بـ Room / SQLite المحلي • سريع وبدون أي أخطاء خارجية" else "Powered by Local Room / SQLite • Fast & Zero Setup Errors",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .clickable { showDbDialog = true }
                        .testTag("auth_db_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        val count = dbSummary?.accountsCount ?: rememberedAccounts.size
                        Text(
                            text = if (isAr) "SQLite جاهز على الجهاز • $count حساب مسجّل"
                            else "SQLite Ready On-Device • $count account(s)",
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
                        LocalAuthPillTab(
                            selected = activeTab == LocalAuthTab.SIGN_IN,
                            label = if (isAr) "دخول" else "Sign In",
                            icon = Icons.Outlined.Email,
                            modifier = Modifier.weight(1f).testTag("auth_tab_signin"),
                            onClick = { activeTab = LocalAuthTab.SIGN_IN; errorMsg = null; infoMsg = null }
                        )
                        LocalAuthPillTab(
                            selected = activeTab == LocalAuthTab.SIGN_UP,
                            label = if (isAr) "حساب جديد" else "Sign Up",
                            icon = Icons.Outlined.PersonAdd,
                            modifier = Modifier.weight(1f).testTag("auth_tab_signup"),
                            onClick = { activeTab = LocalAuthTab.SIGN_UP; errorMsg = null; infoMsg = null }
                        )
                        LocalAuthPillTab(
                            selected = activeTab == LocalAuthTab.GUEST,
                            label = if (isAr) "ضيف" else "Guest",
                            icon = Icons.Outlined.PersonOutline,
                            modifier = Modifier.weight(1f).testTag("auth_tab_guest"),
                            onClick = { activeTab = LocalAuthTab.GUEST; errorMsg = null; infoMsg = null }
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
                        label = "local_auth_tab"
                    ) { tab ->
                        Column(
                            modifier = Modifier.padding(18.dp).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            when (tab) {
                                LocalAuthTab.SIGN_IN -> {
                                    Text(
                                        text = if (isAr) "تسجيل الدخول إلى حسابك المحلي" else "Sign in to Your Local Account",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    if (rememberedAccounts.isNotEmpty()) {
                                        Text(
                                            text = if (isAr) "الحسابات المسجّلة على هذا الجهاز:" else "Accounts on this device:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rememberedAccounts.forEach { acc ->
                                                FilterChip(
                                                    selected = email.equals(acc.email, ignoreCase = true),
                                                    onClick = { email = acc.email; errorMsg = null },
                                                    label = {
                                                        Text(
                                                            acc.displayName,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            if (acc.isAdmin) Icons.Outlined.AdminPanelSettings else Icons.Rounded.Person,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                )
                                            }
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
                                                authManager.signIn(email, password, isAr)
                                                    .onSuccess { session -> isLoading = false; onAuthSuccess(session) }
                                                    .onFailure { e -> isLoading = false; errorMsg = e.localizedMessage }
                                            }
                                        },
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("auth_sign_in_button")
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        } else {
                                            Text(if (isAr) "دخول فوري" else "Sign In")
                                        }
                                    }
                                    if (rememberedAccounts.isEmpty()) {
                                        TextButton(
                                            onClick = { activeTab = LocalAuthTab.SIGN_UP; errorMsg = null },
                                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                        ) {
                                            Text(if (isAr) "لا يوجد حساب بعد؟ أنشئ حسابك الأول" else "No account yet? Create your first account")
                                        }
                                    }
                                }

                                LocalAuthTab.SIGN_UP -> {
                                    Text(
                                        text = if (isAr) "إنشاء حساب جديد (تخزين مشفّر محلي)" else "Create Account (Local Hashed Storage)",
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
                                    if (rememberedAccounts.isEmpty()) {
                                        Text(
                                            text = if (isAr) "أول حساب يُنشأ على هذا الجهاز يحصل تلقائياً على صلاحيات مركز الإدارة."
                                            else "The first account created on this device automatically receives Admin Center access.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            errorMsg = null; infoMsg = null; isLoading = true
                                            scope.launch {
                                                authManager.signUp(email, password, displayName, isAr)
                                                    .onSuccess { session -> isLoading = false; onAuthSuccess(session) }
                                                    .onFailure { e -> isLoading = false; errorMsg = e.localizedMessage }
                                            }
                                        },
                                        enabled = !isLoading,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("auth_sign_up_button")
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        } else {
                                            Text(if (isAr) "إنشاء الحساب والدخول" else "Create Account & Enter")
                                        }
                                    }
                                }

                                LocalAuthTab.GUEST -> {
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
                                        Text(if (isAr) "دخول كضيف الآن (بدون كلمة مرور)" else "Enter as Guest (No Password)")
                                    }
                                    Text(
                                        text = if (isAr) "وضع الضيف يمنحك مساحة ملاحظات واستطلاعات محلية فورية على جهازك."
                                        else "Guest mode opens an instant local notes and polls workspace on your device.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                TextButton(onClick = { showDbDialog = true }) {
                    Icon(Icons.Outlined.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (isAr) "فحص قاعدة البيانات المحلية (Room / SQLite)" else "Inspect Local Database (Room / SQLite)",
                        style = MaterialTheme.typography.labelMedium
                    )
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
                            text = if (isAr) "تشفير كلمات المرور بـ PBKDF2-SHA256 مع تخزين Room/SQLite محلي بالكامل بدون إنترنت أو خوادم خارجية."
                            else "Passwords hashed with salted PBKDF2-SHA256 in local Room/SQLite storage. Zero external backend errors.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showDbDialog) {
        var summary by remember { mutableStateOf(dbSummary) }
        LaunchedEffect(showDbDialog) {
            summary = runCatching { database.getSummary(context) }.getOrNull()
        }
        AlertDialog(
            onDismissRequest = { showDbDialog = false },
            title = { Text(if (isAr) "حالة قاعدة البيانات المحلية" else "Local Database Status") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val s = summary
                    Text("Engine: Room 2.7 / SQLite", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text("File: ${s?.dbName ?: AppDatabase.DB_NAME}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                    Text("Schema: v${s?.schemaVersion ?: 1}", style = MaterialTheme.typography.labelSmall, fontFamily = JetBrainsMonoFamily)
                    HorizontalDivider()
                    if (s != null) {
                        Text(
                            text = if (isAr) {
                                "• الحسابات: ${s.accountsCount}\n• المحادثات: ${s.conversationsCount}\n• الرسائل: ${s.messagesCount}\n• المجتمعات: ${s.communitiesCount}\n• القنوات: ${s.channelsCount}\n• الحجم: ${s.sizeBytes / 1024} KB"
                            } else {
                                "• Accounts: ${s.accountsCount}\n• Chats: ${s.conversationsCount}\n• Messages: ${s.messagesCount}\n• Communities: ${s.communitiesCount}\n• Channels: ${s.channelsCount}\n• Size: ${s.sizeBytes / 1024} KB"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        text = if (isAr) "ملاحظة: البيانات تُحفظ على هذا الجهاز فقط (تعمل بدون إنترنت وبدون الحاجة لـ Firebase أو Supabase)."
                        else "Note: Data is stored strictly on this device (offline-ready, no Firebase or Supabase needed).",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val s = summary
                    val txt = "Engine: Room/SQLite\nDB: ${s?.dbName ?: AppDatabase.DB_NAME}\nAccounts: ${s?.accountsCount ?: 0}\nChats: ${s?.conversationsCount ?: 0}\nMessages: ${s?.messagesCount ?: 0}"
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Local DB Status", txt))
                    Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.copyBtn)
                }
            },
            dismissButton = { TextButton(onClick = { showDbDialog = false }) { Text(strings.close) } }
        )
    }
}

@Composable
private fun LocalAuthPillTab(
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
