package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun MyContactCardDialog(
    appName: String,
    profile: UserProfile?,
    isAr: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val displayName = profile?.displayName?.ifBlank { appName } ?: appName
    val handle = profile?.username?.trim()?.removePrefix("@").orEmpty()
    val handleLabel = if (handle.isNotBlank()) "@$handle" else displayName
    val bio = profile?.bio?.ifBlank { if (isAr) "متاح الآن على $appName" else "Available on $appName" }
        ?: if (isAr) "متاح الآن على $appName" else "Available on $appName"
    val shareText = if (isAr) {
        "تواصل معي على $appName\nالاسم: $displayName\nالمعرّف: $handleLabel"
    } else {
        "Connect with me on $appName\nName: $displayName\nHandle: $handleLabel"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = if (isAr) "بطاقة التواصل الخاصة بي" else "My Contact Card",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InitialsAvatar(
                            name = displayName,
                            colorHex = profile?.avatarColorHex ?: "#1DAA61",
                            size = 64.dp
                        )
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = handleLabel,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier.padding(top = 6.dp).size(144.dp)
                        ) {
                            IdentityBadgeMatrix(
                                seedText = "$handleLabel|$displayName",
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Text(
                            text = if (isAr) "شارة هوية بصرية — استخدم النسخ أو المشاركة لإضافة جهة الاتصال"
                            else "Visual identity badge — copy or share handle to connect",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        shape = RoundedCornerShape(999.dp),
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText(appName, handleLabel))
                            Toast.makeText(
                                context,
                                if (isAr) "تم نسخ المعرّف $handleLabel" else "Copied $handleLabel",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.weight(1f).testTag("copy_handle_button")
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "نسخ" else "Copy")
                    }
                    Button(
                        shape = RoundedCornerShape(999.dp),
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            runCatching {
                                context.startActivity(
                                    Intent.createChooser(intent, if (isAr) "مشاركة بطاقتي" else "Share contact card")
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("share_contact_card_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isAr) "مشاركة" else "Share")
                    }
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

@Composable
private fun IdentityBadgeMatrix(seedText: String, accentColor: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val grid = 13
        val cellW = size.width / grid
        val cellH = size.height / grid
        val dark = Color(0xFF0F172A)

        fun drawCorner(sr: Int, sc: Int) {
            for (r in 0..3) {
                for (c in 0..3) {
                    val edge = r == 0 || r == 3 || c == 0 || c == 3
                    val dot = r == 1 && c == 1 || r == 1 && c == 2 || r == 2 && c == 1 || r == 2 && c == 2
                    if (edge) {
                        drawRect(dark, Offset((sc + c) * cellW, (sr + r) * cellH), Size(cellW + 0.4f, cellH + 0.4f))
                    } else if (dot) {
                        drawRect(accentColor, Offset((sc + c) * cellW, (sr + r) * cellH), Size(cellW + 0.4f, cellH + 0.4f))
                    }
                }
            }
        }

        drawCorner(0, 0)
        drawCorner(0, grid - 4)
        drawCorner(grid - 4, 0)

        var seed = seedText.hashCode().toLong() and 0xFFFFFFFFL
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val tl = r < 5 && c < 5
                val tr = r < 5 && c >= grid - 5
                val bl = r >= grid - 5 && c < 5
                if (tl || tr || bl) continue
                seed = (seed * 1664525L + 1013904223L + r * 29L + c * 13L) and 0xFFFFFFFFL
                if ((seed ushr 16) % 2L == 0L) {
                    drawRect(dark, Offset(c * cellW, r * cellH), Size(cellW + 0.4f, cellH + 0.4f))
                }
            }
        }
    }
}

fun formatDisappearingLabel(hours: Long, isAr: Boolean): String = when (hours) {
    24L -> if (isAr) "24 ساعة" else "24 hours"
    168L -> if (isAr) "7 أيام" else "7 days"
    2160L -> if (isAr) "90 يوماً" else "90 days"
    else -> if (isAr) "إيقاف" else "Off"
}

@Composable
fun DefaultDisappearingTimerDialog(
    selectedHours: Long,
    isAr: Boolean,
    onSelect: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        0L to (if (isAr) "إيقاف (لا تختفي الرسائل)" else "Off"),
        24L to (if (isAr) "24 ساعة" else "24 hours"),
        168L to (if (isAr) "7 أيام" else "7 days"),
        2160L to (if (isAr) "90 يوماً" else "90 days")
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "مؤقت الرسائل الافتراضي" else "Default message timer", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isAr) "بدء المحادثات الفردية الجديدة برسائل ذاتية الاختفاء تلقائياً عند تفعيله."
                    else "Start new individual chats with disappearing messages set to your chosen duration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                options.forEach { (hrs, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelect(hrs)
                                onDismiss()
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                            .testTag("default_timer_${hrs}h"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedHours == hrs,
                            onClick = {
                                onSelect(hrs)
                                onDismiss()
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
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
