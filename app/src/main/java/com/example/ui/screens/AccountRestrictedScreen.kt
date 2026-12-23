package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.AccountRestriction
import com.example.core.ServerApiClient
import com.example.core.friendlyUserErrorMessage
import kotlinx.coroutines.launch

@Composable
fun AccountRestrictedScreen(
    restriction: AccountRestriction,
    api: ServerApiClient,
    isAr: Boolean,
    onSignOutAndSwitch: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val isSuspended = restriction.status == "suspended"
    val accent = if (isSuspended) Color(0xFFF59E0B) else MaterialTheme.colorScheme.error

    var showAppealForm by remember { mutableStateOf(false) }
    var appealEmail by remember(restriction.email) { mutableStateOf(restriction.email) }
    var appealReason by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var appealSent by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        accent.copy(alpha = 0.08f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(12.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(116.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.12f))
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(82.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            imageVector = if (isSuspended) Icons.Rounded.PauseCircle else Icons.Rounded.Block,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Text(
                    text = when {
                        isSuspended && isAr -> "تم تجميد هذا الحساب مؤقتاً"
                        isSuspended -> "This account is temporarily suspended"
                        isAr -> "لا يمكن لهذا الحساب استخدام ديجيتال شات"
                        else -> "This account can't use Digital Chat"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = when {
                        isSuspended && isAr ->
                            "تم إيقاف وصولك مؤقتاً لحماية المجتمع والالتزام بإرشادات الاستخدام. يمكنك تقديم طلب مراجعة وسنراجعه في أقرب وقت."
                        isSuspended ->
                            "Your access is temporarily paused to keep the community safe. You can request a review and our team will look into it."
                        isAr ->
                            "لقد اكتشفنا نشاطاً يخالف إرشادات ديجيتال شات. يمكنك تسجيل الخروج لاستخدام حساب آخر أو إرسال طلب مراجعة لفريق الإدارة."
                        else ->
                            "We found activity that doesn't follow Digital Chat guidelines. You can request a review or sign in with another account."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (restriction.reason.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isAr) "السبب الموضح:" else "Reason:",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = restriction.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                if (appealSent) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isAr) "تم إرسال طلب المراجعة" else "Review request submitted",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (isAr) {
                                        "سيتحقق فريق ديجيتال شات من حسابك ويعود إليك بالقرار قريباً."
                                    } else {
                                        "Our team will review your account and update you shortly."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                } else {
                    AnimatedVisibility(visible = showAppealForm) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isAr) "توضيح طلب المراجعة" else "Explain your review request",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (restriction.email.isBlank()) {
                                    OutlinedTextField(
                                        value = appealEmail,
                                        onValueChange = { appealEmail = it },
                                        label = { Text(if (isAr) "البريد الإلكتروني للحساب" else "Account Email") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                OutlinedTextField(
                                    value = appealReason,
                                    onValueChange = { appealReason = it.take(500) },
                                    label = {
                                        Text(if (isAr) "اكتب رسالتك لفريق المراجعة" else "Write a message to our team")
                                    },
                                    placeholder = {
                                        Text(
                                            if (isAr) "أعتقد أن حسابي تم تقييده عن طريق الخطأ..."
                                            else "I believe my account was restricted by mistake..."
                                        )
                                    },
                                    minLines = 3,
                                    maxLines = 5,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("appeal_reason_input")
                                )
                                errorText?.let { err ->
                                    Text(
                                        text = err,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                Button(
                                    onClick = {
                                        errorText = null
                                        submitting = true
                                        scope.launch {
                                            val result = api.submitBanAppeal(appealEmail.trim(), appealReason.trim())
                                            submitting = false
                                            result.onSuccess {
                                                appealSent = true
                                            }.onFailure { err ->
                                                errorText = friendlyUserErrorMessage(err, isAr)
                                            }
                                        }
                                    },
                                    enabled = !submitting && appealEmail.isNotBlank() && appealReason.trim().length >= 5,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("submit_appeal_button")
                                ) {
                                    if (submitting) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (isAr) "إرسال الطلب" else "Submit Request")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!appealSent && !showAppealForm) {
                    Button(
                        onClick = { showAppealForm = true },
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("request_review_button")
                    ) {
                        Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isAr) "طلب مراجعة" else "Request a review",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                OutlinedButton(
                    onClick = onSignOutAndSwitch,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("restricted_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isAr) "استخدام حساب آخر" else "Use another account",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
