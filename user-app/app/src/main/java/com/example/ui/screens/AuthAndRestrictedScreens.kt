package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AccountRestriction
import com.example.data.AppealItem
import com.example.data.ServerProviders
import com.example.ui.theme.LocalChatPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onSelectLanguage: (String) -> Unit
) {
    val palette = LocalChatPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.surface)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            AssistChip(
                onClick = { onSelectLanguage("ar") },
                label = { Text("العربية") },
                leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_emerald_welcome) else null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.dp, palette.divider, RoundedCornerShape(28.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_emerald_welcome,
                    contentDescription = "ديجيتال شات",
                    placeholder = preview,
                    error = preview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                text = "مرحبًا بك في ديجيتال شات",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "تجربة مراسلة عربية عصرية وسريعة، بمجموعات ومجتمعات وقنوات وحالات ومكالمات، بهوية زمردية مريحة وتخزين ذاتي آمن.",
                style = MaterialTheme.typography.bodyLarge,
                color = palette.mutedText,
                textAlign = TextAlign.Center
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onGetStarted,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("welcome_continue_btn"),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text("الموافقة والمتابعة", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "تسجيل مرن عبر البريد وكلمة المرور أو Google — رقم الهاتف اختياري",
                style = MaterialTheme.typography.labelMedium,
                color = palette.mutedText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AuthScreen(
    serverUrl: String,
    providers: ServerProviders,
    loading: Boolean,
    error: String,
    twoFactorPrompt: Boolean,
    onLogin: (identifier: String, password: String, pin: String) -> Unit,
    onRegister: (name: String, email: String, password: String, username: String, phone: String) -> Unit,
    onSaveServerUrl: (String) -> Unit,
    onClearError: () -> Unit
) {
    val ctx = LocalContext.current
    val palette = LocalChatPalette.current
    var isRegister by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var identifier by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var twoFactorPin by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("ديجيتال شات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("مصادقة Passport.js الآمنة", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                }
            }
            IconButton(onClick = { showServerDialog = true }, modifier = Modifier.testTag("server_settings_btn")) {
                Icon(Icons.Rounded.Dns, contentDescription = "إعداد الخادم", tint = palette.mutedText)
            }
        }

        Spacer(Modifier.height(22.dp))

        // Mode switcher pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceElevated)
                .padding(4.dp)
        ) {
            listOf(false to "تسجيل الدخول", true to "حساب جديد").forEach { (reg, label) ->
                val selected = isRegister == reg
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable {
                            isRegister = reg
                            onClearError()
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else palette.mutedText
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        if (isRegister) {
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("الاسم الكامل") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("register_name_input")
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("اسم المستخدم (@ اختياري)") },
                leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }

        OutlinedTextField(
            value = identifier,
            onValueChange = { identifier = it },
            label = { Text(if (isRegister) "البريد الإلكتروني" else "البريد أو اسم المستخدم أو الهاتف") },
            leadingIcon = { Icon(Icons.Rounded.Mail, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
        )
        Spacer(Modifier.height(12.dp))

        if (isRegister) {
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("رقم الهاتف (اختياري — بدون SMS)") },
                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("كلمة المرور") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { showPass = !showPass }) {
                    Icon(if (showPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "إظهار")
                }
            },
            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
        )

        if (twoFactorPrompt && !isRegister) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = twoFactorPin,
                onValueChange = { if (it.length <= 6) twoFactorPin = it },
                label = { Text("رمز التحقق بخطوتين (6 أرقام)") },
                leadingIcon = { Icon(Icons.Rounded.Pin, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (error.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Surface(
                color = palette.danger.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(error, color = palette.danger, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                if (isRegister) onRegister(displayName, identifier, password, username, phone)
                else onLogin(identifier, password, twoFactorPin)
            },
            enabled = !loading,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("auth_submit_btn")
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            } else {
                Text(if (isRegister) "إنشاء الحساب والمتابعة" else "تسجيل الدخول", style = MaterialTheme.typography.titleMedium)
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(Modifier.weight(1f), color = palette.divider)
            Text("  أو  ", color = palette.mutedText, style = MaterialTheme.typography.labelMedium)
            HorizontalDivider(Modifier.weight(1f), color = palette.divider)
        }
        Spacer(Modifier.height(14.dp))

        OutlinedButton(
            onClick = {
                val cleanBase = serverUrl.trim().trimEnd('/')
                val url = "$cleanBase/api/auth/google?redirect_uri=darkchat://auth/callback"
                runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("google_auth_btn")
        ) {
            Icon(Icons.Rounded.AccountCircle, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                if (providers.googleEnabled) "المتابعة بحساب Google"
                else "تسجيل الدخول بـ Google (يتطلب ضبط الخادم)",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }

    if (showServerDialog) {
        var urlInput by remember { mutableStateOf(serverUrl) }
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            title = { Text("عنوان خادم ديجيتال شات") },
            text = {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("رابط الخادم (HTTPS أو محلي)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = { onSaveServerUrl(urlInput); showServerDialog = false }) { Text("حفظ") }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

/**
 * WhatsApp-style Restricted / Banned Account Screen with Appeal submission.
 * Replaces raw 403/504 errors cleanly!
 */
@Composable
fun RestrictedAccountScreen(
    restriction: AccountRestriction,
    latestAppeal: AppealItem?,
    onSubmitAppeal: (String) -> Unit,
    onRefreshStatus: () -> Unit,
    onLogout: () -> Unit
) {
    val palette = LocalChatPalette.current
    var appealText by remember { mutableStateOf("") }
    val isPermanent = restriction.code == "ACCOUNT_BANNED" && restriction.until <= 0L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(palette.danger.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.GppBad, contentDescription = null, tint = palette.danger, modifier = Modifier.size(44.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(
            text = if (isPermanent) "هذا الحساب محظور" else "تم تجميد هذا الحساب مؤقتًا",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = restriction.reason,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.mutedText,
            textAlign = TextAlign.Center
        )
        if (restriction.until > 0L) {
            Spacer(Modifier.height(6.dp))
            val formatted = SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale("ar")).format(Date(restriction.until))
            Text("ينتهي التقييد في: $formatted", style = MaterialTheme.typography.labelMedium, color = palette.warning)
        }

        Spacer(Modifier.height(22.dp))

        if (latestAppeal != null) {
            Surface(
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val statusLabel = when (latestAppeal.status) {
                        "approved" -> "تم قبول الطلب"
                        "rejected" -> "تم رفض الطلب"
                        else -> "قيد المراجعة"
                    }
                    val statusColor = when (latestAppeal.status) {
                        "approved" -> MaterialTheme.colorScheme.primary
                        "rejected" -> palette.danger
                        else -> palette.warning
                    }
                    Text("حالة طلب المراجعة: $statusLabel", color = statusColor, fontWeight = FontWeight.Bold)
                    Text(latestAppeal.message, style = MaterialTheme.typography.bodyMedium, color = palette.mutedText)
                    if (latestAppeal.adminReply.isNotBlank()) {
                        HorizontalDivider(color = palette.divider)
                        Text("رد الإدارة: ${latestAppeal.adminReply}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        if (latestAppeal?.status != "pending") {
            OutlinedTextField(
                value = appealText,
                onValueChange = { appealText = it },
                label = { Text("اكتب سبب طلب المراجعة لإرساله إلى المالك") },
                minLines = 3,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("appeal_message_input")
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { if (appealText.trim().length >= 5) { onSubmitAppeal(appealText.trim()); appealText = "" } },
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_appeal_btn"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("طلب مراجعة الحساب")
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onRefreshStatus, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Rounded.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("التحقق من حالة الحساب")
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onLogout) {
            Text("تسجيل الخروج واستخدام حساب آخر", color = palette.danger)
        }
    }
}
