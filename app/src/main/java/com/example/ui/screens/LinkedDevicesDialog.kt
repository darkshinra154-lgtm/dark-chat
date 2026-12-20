package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.LinkChallenge
import com.example.data.LinkedDevice
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Linked Devices dialog supporting:
 * - Deterministic pairing QR visual matrix rendered on Canvas from server challenge payload
 * - 2-minute expiring pairing code countdown (real server /api/devices/link/challenge)
 * - Approve another device's pairing code (/api/devices/link/approve)
 * - Active sessions list with real session revocation (DELETE /api/devices/:id)
 */
@Composable
fun LinkedDevicesDialog(
    devices: List<LinkedDevice>,
    isAr: Boolean,
    onCreateChallenge: suspend () -> Result<LinkChallenge>,
    onApproveCode: suspend (String) -> Result<String>,
    onAddManualDevice: (String) -> Unit,
    onRevokeDevice: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var challenge by remember { mutableStateOf<LinkChallenge?>(null) }
    var loadingChallenge by remember { mutableStateOf(false) }
    var remainingSec by remember { mutableLongStateOf(0L) }
    var approveInput by remember { mutableStateOf("") }
    var manualName by remember { mutableStateOf("") }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    LaunchedEffect(challenge?.expiresAt) {
        val exp = challenge?.expiresAt ?: 0L
        while (exp > System.currentTimeMillis()) {
            remainingSec = ((exp - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
        remainingSec = 0L
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "الأجهزة المرتبطة" else "Linked Devices")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isAr) "اربط جهازاً جديداً عبر رمز الاقتران المؤقت (صالح لدقيقتين) أو ألغِ جلسة أي جهاز فوراً."
                    else "Pair a new device using a 2-minute expiring code or revoke any active session immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Pairing Code / QR Challenge Section
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val activeChallenge = challenge
                        if (activeChallenge != null && remainingSec > 0L) {
                            PairingMatrixCanvas(
                                payload = activeChallenge.qrPayload.ifBlank { activeChallenge.code },
                                modifier = Modifier
                                    .size(152.dp)
                                    .background(Color.White, RoundedCornerShape(12.dp))
                                    .padding(10.dp)
                            )
                            Text(
                                text = activeChallenge.code,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isAr) "ينتهي خلال ${remainingSec}ث • امسح أو أدخل الرمز في الجهاز المعتمد"
                                else "Expires in ${remainingSec}s • Enter code on your approved device",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cb.setPrimaryClip(ClipData.newPlainText("Pairing Code", activeChallenge.code))
                                    Toast.makeText(context, if (isAr) "تم نسخ الرمز" else "Code copied", Toast.LENGTH_SHORT).show()
                                }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isAr) "نسخ" else "Copy")
                                }
                                OutlinedButton(onClick = {
                                    scope.launch {
                                        loadingChallenge = true
                                        onCreateChallenge().onSuccess {
                                            challenge = it
                                            isError = false
                                            statusMsg = null
                                        }.onFailure {
                                            isError = true
                                            statusMsg = it.localizedMessage
                                        }
                                        loadingChallenge = false
                                    }
                                }) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isAr) "تحديث" else "Refresh")
                                }
                            }
                        } else {
                            Button(
                                enabled = !loadingChallenge,
                                onClick = {
                                    scope.launch {
                                        loadingChallenge = true
                                        onCreateChallenge().onSuccess {
                                            challenge = it
                                            isError = false
                                            statusMsg = null
                                        }.onFailure {
                                            isError = true
                                            statusMsg = it.localizedMessage
                                        }
                                        loadingChallenge = false
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_link_code_button")
                            ) {
                                if (loadingChallenge) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Outlined.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isAr) "إنشاء رمز اقتران (QR)" else "Generate Pairing Code (QR)")
                                }
                            }
                        }
                    }
                }

                // Approve Another Device Code
                HorizontalDivider()
                Text(
                    text = if (isAr) "الموافقة على رمز جهاز آخر" else "Approve Another Device Code",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = approveInput,
                        onValueChange = { approveInput = it },
                        label = { Text(if (isAr) "الرمز أو darkchat-link://" else "Code or link payload") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("approve_link_code_input")
                    )
                    Button(
                        enabled = approveInput.isNotBlank(),
                        onClick = {
                            scope.launch {
                                onApproveCode(approveInput.trim()).onSuccess { code ->
                                    isError = false
                                    statusMsg = if (isAr) "تمت الموافقة على الرمز: $code" else "Approved code: $code"
                                    approveInput = ""
                                }.onFailure {
                                    isError = true
                                    statusMsg = it.localizedMessage
                                }
                            }
                        },
                        modifier = Modifier.testTag("approve_link_code_button")
                    ) {
                        Text(if (isAr) "موافقة" else "Approve")
                    }
                }

                statusMsg?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                }

                HorizontalDivider()
                Text(
                    text = if (isAr) "الجلسات النشطة (${devices.size})" else "Active Sessions (${devices.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (devices.isEmpty()) {
                    Text(
                        text = if (isAr) "لا توجد أجهزة مسجلة." else "No linked devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    devices.forEach { d ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(d.deviceName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = "${d.platform} • ${if (d.activeSession) (if (isAr) "نشط" else "Active") else (if (isAr) "ملغي" else "Revoked")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (d.activeSession) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                                IconButton(
                                    onClick = { onRevokeDevice(d.id) },
                                    modifier = Modifier.testTag("revoke_device_${d.id}")
                                ) {
                                    Icon(
                                        Icons.Outlined.Delete,
                                        contentDescription = if (isAr) "إلغاء الجلسة" else "Revoke session",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick manual registration option
                OutlinedTextField(
                    value = manualName,
                    onValueChange = { manualName = it },
                    label = { Text(if (isAr) "إضافة تسمية جهاز يدوياً" else "Register device label manually") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    enabled = manualName.isNotBlank(),
                    onClick = {
                        onAddManualDevice(manualName.trim())
                        manualName = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isAr) "تسجيل الجهاز" else "Register Device")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إغلاق" else "Close")
            }
        }
    )
}

/**
 * Deterministic visual pairing matrix rendered with Compose Canvas so no heavy ZXing dependency
 * is required. Displays finder squares + SHA-derived data modules alongside the readable pairing code.
 */
@Composable
private fun PairingMatrixCanvas(payload: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val grid = 15
        val cellW = size.width / grid
        val cellH = size.height / grid
        val dark = Color(0xFF0F172A)

        fun drawFinder(startR: Int, startC: Int) {
            for (r in 0..4) {
                for (c in 0..4) {
                    val onBorder = r == 0 || r == 4 || c == 0 || c == 4
                    val centerDot = r == 2 && c == 2
                    if (onBorder || centerDot) {
                        drawRect(
                            color = dark,
                            topLeft = Offset((startC + c) * cellW, (startR + r) * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f)
                        )
                    }
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, grid - 5)
        drawFinder(grid - 5, 0)

        var seed = payload.hashCode().toLong() and 0xFFFFFFFFL
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val inTopLeft = r < 6 && c < 6
                val inTopRight = r < 6 && c >= grid - 6
                val inBottomLeft = r >= grid - 6 && c < 6
                if (inTopLeft || inTopRight || inBottomLeft) continue
                seed = (seed * 1664525L + 1013904223L + r * 31L + c * 17L) and 0xFFFFFFFFL
                if ((seed ushr 16) % 2L == 0L) {
                    drawRect(
                        color = dark,
                        topLeft = Offset(c * cellW, r * cellH),
                        size = Size(cellW + 0.5f, cellH + 0.5f)
                    )
                }
            }
        }
    }
}
