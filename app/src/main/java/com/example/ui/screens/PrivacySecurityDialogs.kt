package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.SecurityUtils
import com.example.data.UserProfile
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

/**
 * Full-screen local PIN lock gate shown on launch when the user has configured an App Lock PIN.
 * Stores and compares only the SHA-256 hash — never plaintext.
 */
@Composable
fun LockGateScreen(
    expectedPinHash: String,
    isAr: Boolean,
    onUnlocked: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(68.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Text(
                    text = if (isAr) "Dark Chat مقفل" else "Dark Chat is Locked",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isAr) "أدخل رمز PIN لفتح التطبيق ومحادثاتك المحمية."
                    else "Enter your PIN to unlock the app and locked chats.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = {
                        pinInput = it.filter { ch -> ch.isDigit() }.take(8)
                        errorMsg = null
                    },
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lock_gate_pin_input")
                )
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        if (SecurityUtils.sha256Hex(pinInput) == expectedPinHash) {
                            onUnlocked()
                        } else {
                            errorMsg = if (isAr) "رمز PIN غير صحيح." else "Incorrect PIN."
                            pinInput = ""
                        }
                    },
                    enabled = pinInput.length >= 4,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("lock_gate_unlock_button")
                ) {
                    Text(if (isAr) "فتح القفل" else "Unlock", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

/**
 * Dialog to set, change, or remove the local SHA-256 App Lock PIN (also guards Locked Chats).
 */
@Composable
fun AppLockDialog(
    currentPinHash: String,
    isAr: Boolean,
    onSavePinHash: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val hasPin = currentPinHash.isNotBlank()
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "قفل التطبيق والمحادثات" else "App & Chat Lock")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isAr) "يُحفظ رمز PIN محلياً بتشفير SHA-256 فقط (لا يُخزن كنص صريح). يُستخدم لحماية التطبيق ومجلد المحادثات المقفلة."
                    else "Your PIN is stored locally as a SHA-256 hash only (never plaintext). Protects the app and your Locked Chats folder.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (hasPin) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = {
                            currentPin = it.filter { ch -> ch.isDigit() }.take(8)
                            errorMsg = null
                        },
                        label = { Text(if (isAr) "الرمز الحالي" else "Current PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = newPin,
                    onValueChange = {
                        newPin = it.filter { ch -> ch.isDigit() }.take(8)
                        errorMsg = null
                    },
                    label = { Text(if (isAr) "رمز جديد (4-8 أرقام)" else "New PIN (4-8 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = {
                        confirmPin = it.filter { ch -> ch.isDigit() }.take(8)
                        errorMsg = null
                    },
                    label = { Text(if (isAr) "تأكيد الرمز" else "Confirm PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (hasPin) {
                    OutlinedButton(
                        onClick = {
                            if (SecurityUtils.sha256Hex(currentPin) != currentPinHash) {
                                errorMsg = if (isAr) "أدخل الرمز الحالي الصحيح لإزالته." else "Enter current PIN to disable."
                            } else {
                                onSavePinHash("")
                                onDismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isAr) "إيقاف القفل" else "Disable Lock", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (hasPin && SecurityUtils.sha256Hex(currentPin) != currentPinHash) {
                    errorMsg = if (isAr) "الرمز الحالي غير صحيح." else "Current PIN is incorrect."
                    return@Button
                }
                if (newPin.length < 4) {
                    errorMsg = if (isAr) "يجب أن يكون الرمز 4 أرقام على الأقل." else "PIN must be at least 4 digits."
                    return@Button
                }
                if (newPin != confirmPin) {
                    errorMsg = if (isAr) "الرمزان غير متطابقين." else "PINs do not match."
                    return@Button
                }
                onSavePinHash(SecurityUtils.sha256Hex(newPin))
                onDismiss()
            }) {
                Text(if (isAr) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
        }
    )
}

/**
 * Dialog to verify PIN once before opening the Locked Chats folder.
 */
@Composable
fun VerifyPinDialog(
    expectedPinHash: String,
    isAr: Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "أدخل رمز PIN للمحادثات المقفلة" else "Unlock Locked Chats") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        pin = it.filter { ch -> ch.isDigit() }.take(8)
                        err = null
                    },
                    label = { Text("PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                enabled = pin.length >= 4,
                onClick = {
                    if (SecurityUtils.sha256Hex(pin) == expectedPinHash) {
                        onVerified()
                    } else {
                        err = if (isAr) "رمز PIN غير صحيح." else "Incorrect PIN."
                    }
                }
            ) { Text(if (isAr) "فتح" else "Open") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") } }
    )
}

/**
 * Honest Privacy & Security Checkup dialog reviewing real privacy toggles and transparently
 * disclosing what is NOT implemented (true Signal E2EE, FCM killed-app push, native LiveKit WebRTC).
 */
@Composable
fun PrivacyCheckupDialog(
    profile: UserProfile?,
    hasAppLockPin: Boolean,
    isAr: Boolean,
    onOpenPrivacySettings: () -> Unit,
    onOpenAppLock: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "فحص الخصوصية والأمان" else "Privacy & Security Checkup")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CheckupItem(
                    ok = hasAppLockPin,
                    title = if (isAr) "قفل التطبيق والمحادثات (PIN)" else "App & Chat Lock (PIN)",
                    detail = if (hasAppLockPin) (if (isAr) "مفعّل بتجزئة SHA-256 محلية" else "Enabled (SHA-256 local hash)")
                    else (if (isAr) "غير مفعّل — اضغط لإعداد رمز PIN" else "Disabled — tap below to set a PIN")
                )
                CheckupItem(
                    ok = profile?.privacyLastSeen != "everyone",
                    title = if (isAr) "آخر ظهور: ${profile?.privacyLastSeen ?: "everyone"}" else "Last Seen: ${profile?.privacyLastSeen ?: "everyone"}",
                    detail = if (isAr) "يُتحكم به عبر الخادم في إعدادات الخصوصية" else "Enforced via server privacy settings"
                )
                CheckupItem(
                    ok = profile?.privacyGroups != "everyone",
                    title = if (isAr) "إضافة المجموعات: ${profile?.privacyGroups ?: "everyone"}" else "Group Adds: ${profile?.privacyGroups ?: "everyone"}",
                    detail = if (isAr) "حدد من يستطيع إضافتك إلى المجموعات" else "Control who can add you to groups"
                )
                CheckupItem(
                    ok = profile?.silenceUnknownCalls == true,
                    title = if (isAr) "كتم المكالمات غير المعروفة" else "Silence Unknown Calls",
                    detail = if (profile?.silenceUnknownCalls == true) (if (isAr) "مفعّل" else "Enabled") else (if (isAr) "معطّل" else "Disabled")
                )
                CheckupItem(
                    ok = profile?.privacyReadReceipts == true,
                    title = if (isAr) "مؤشرات القراءة (readBy)" else "Read Receipts (readBy)",
                    detail = if (profile?.privacyReadReceipts == true) (if (isAr) "مفعّلة" else "Enabled") else (if (isAr) "مخفية" else "Hidden")
                )
                HorizontalDivider()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isAr) "الشفافية الأمنية (الحالة الحقيقية)" else "Security Transparency (Honest Status)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isAr) {
                                "• التشفير من طرف إلى طرف (Signal E2EE): غير مطبّق — الرسائل محفوظة في JSON على خادمك وتُحمي بنقل HTTPS وجلسات Bearer.\n" +
                                    "• إشعارات الخلفية عند إغلاق التطبيق (FCM): غير مفعّلة — التنبيهات الفورية تعمل أثناء الجلسة عبر SSE فقط.\n" +
                                    "• بث الصوت والفيديو داخل التطبيق (LiveKit WebRTC): الخادم يوقّع رموز LiveKit ويبث إشارات الرنين، لكن مكتبة WebRTC الأصلية (.so) ليست مضمنة."
                            } else {
                                "• Signal Protocol E2EE: NOT implemented — messages are stored in JSON on your server and rely on HTTPS + Bearer sessions.\n" +
                                    "• Killed-app FCM push: NOT enabled — real-time alerts work in-session via SSE only.\n" +
                                    "• In-app native WebRTC video/audio: Server signs LiveKit tokens and call signaling, but native WebRTC (.so) binaries are not bundled."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { onDismiss(); onOpenAppLock() }) {
                    Text(if (isAr) "قفل PIN" else "App Lock")
                }
                Button(onClick = { onDismiss(); onOpenPrivacySettings() }) {
                    Text(if (isAr) "تعديل" else "Edit")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") }
        }
    )
}

@Composable
private fun CheckupItem(ok: Boolean, title: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(18.dp).padding(top = 2.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Dialog to export all account data as JSON from GET /api/me/export.
 */
@Composable
fun ExportDataDialog(
    isAr: Boolean,
    onExportJson: suspend () -> Result<String>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var jsonText by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "تصدير بيانات حسابي (JSON)" else "Export My Account Data (JSON)")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "يقوم الخادم بتجميع ملفك الشخصي ومحادثاتك ورسائلك وبلاغاتك وإعداداتك في ملف JSON واحد."
                    else "The server compiles your profile, chats, messages, reports, and settings into one JSON export.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                if (jsonText == null) {
                    Button(
                        enabled = !loading,
                        onClick = {
                            scope.launch {
                                loading = true
                                errorMsg = null
                                onExportJson()
                                    .onSuccess { jsonText = it }
                                    .onFailure { errorMsg = it.localizedMessage }
                                loading = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (loading) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        else Text(if (isAr) "توليد ملف التصدير" else "Generate Export")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = jsonText.orEmpty().take(1200) + if ((jsonText?.length ?: 0) > 1200) "\n..." else "",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            shape = RoundedCornerShape(999.dp),
                            onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Dark Chat Export", jsonText.orEmpty()))
                                Toast.makeText(context, if (isAr) "تم نسخ JSON" else "JSON copied", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "نسخ" else "Copy")
                        }
                        Button(
                            shape = RoundedCornerShape(999.dp),
                            onClick = {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_TEXT, jsonText.orEmpty())
                                }
                                runCatching { context.startActivity(Intent.createChooser(share, "Export JSON")) }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Share, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "مشاركة" else "Share")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") }
        }
    )
}

/**
 * Password-verified account deletion calling DELETE /api/me.
 */
@Composable
fun DeleteAccountDialog(
    isAr: Boolean,
    onDeleteAccount: suspend (password: String) -> Result<String>,
    onDeleted: () -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Text(if (isAr) "حذف الحساب نهائياً" else "Delete Account Permanently")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isAr) "سيؤدي هذا إلى إلغاء جميع جلساتك وإخفاء حسابك وحذف بياناتك الشخصية نهائياً. أدخل كلمة المرور للتأكيد."
                    else "This revokes all sessions and permanently removes your account data. Enter your password to confirm.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMsg = null
                    },
                    label = { Text(if (isAr) "كلمة المرور الحالية" else "Current Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                enabled = !deleting && password.isNotBlank(),
                onClick = {
                    scope.launch {
                        deleting = true
                        onDeleteAccount(password)
                            .onSuccess {
                                onDismiss()
                                onDeleted()
                            }
                            .onFailure {
                                errorMsg = it.localizedMessage
                            }
                        deleting = false
                    }
                },
                modifier = Modifier.testTag("confirm_delete_account_button")
            ) {
                if (deleting) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onError)
                else Text(if (isAr) "حذف نهائي" else "Delete Forever")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
        }
    )
}
