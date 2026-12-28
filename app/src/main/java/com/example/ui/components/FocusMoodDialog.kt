package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FocusMoodConfig

/**
 * WhatsApp 2025 inspired "About / Focus Mood" presets with optional expiry timer.
 */
@Composable
fun FocusMoodDialog(
    current: FocusMoodConfig,
    isAr: Boolean,
    onSave: (FocusMoodConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = listOf(
        Triple("🟢", "متاح", "Available"),
        Triple("🎯", "في وضع التركيز", "Deep focus"),
        Triple("💼", "في العمل", "At work"),
        Triple("📅", "في اجتماع", "In a meeting"),
        Triple("🚗", "أقود السيارة", "Driving"),
        Triple("✈️", "مسافر", "Traveling"),
        Triple("🌙", "غير متفرغ الآن", "Do not disturb"),
        Triple("☕", "استراحة سريعة", "Quick break")
    )
    val durations = listOf(
        0L to (if (isAr) "حتى الإيقاف" else "Until changed"),
        3_600_000L to (if (isAr) "ساعة" else "1 hour"),
        14_400_000L to (if (isAr) "4 ساعات" else "4 hours"),
        86_400_000L to (if (isAr) "24 ساعة" else "Today")
    )

    var selectedPreset by remember(current) {
        mutableStateOf(Triple(current.emoji, current.labelAr, current.labelEn))
    }
    var customNote by remember(current) { mutableStateOf(current.customNote) }
    var durationMs by remember { mutableLongStateOf(0L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Mood, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(if (isAr) "حالتي ومزاجي السريع" else "Focus & Mood Status", fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isAr) "تظهر شارتها بجانب ملفك الشخصي وفي الشريط العلوي" else "Shown as a live badge on your profile header",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                presets.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { preset ->
                            val isSelected = selectedPreset.first == preset.first && selectedPreset.third == preset.third
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    if (isSelected) 1.5.dp else 0.7.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { selectedPreset = preset }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(preset.first, fontSize = 18.sp)
                                    Text(
                                        text = if (isAr) preset.second else preset.third,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = customNote,
                    onValueChange = { customNote = it.take(60) },
                    label = { Text(if (isAr) "نص مخصص (اختياري)" else "Custom note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("focus_mood_note_input")
                )

                Text(
                    if (isAr) "مدة الحالة" else "Auto-clear after",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    durations.forEach { (ms, lbl) ->
                        FilterChip(
                            selected = durationMs == ms,
                            onClick = { durationMs = ms },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إلغاء" else "Cancel")
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(999.dp),
                onClick = {
                    val expiresAt = if (durationMs > 0L) System.currentTimeMillis() + durationMs else 0L
                    onSave(
                        FocusMoodConfig(
                            emoji = selectedPreset.first,
                            labelAr = selectedPreset.second,
                            labelEn = selectedPreset.third,
                            customNote = customNote.trim(),
                            expiresAtMillis = expiresAt
                        )
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("focus_mood_save_button")
            ) {
                Text(if (isAr) "تعيين الحالة" else "Set status")
            }
        }
    )
}
