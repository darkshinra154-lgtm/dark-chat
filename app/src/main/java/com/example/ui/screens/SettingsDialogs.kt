package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.ChatFontScale
import com.example.ui.theme.ChatWallpaperStyle
import com.example.ui.theme.DarkChatThemeDefaults
import com.example.ui.theme.ThemeMode
import java.io.File

@Composable
fun WorldLanguagePickerDialog(
    selected: AppLanguage,
    isRtl: Boolean,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val filtered = remember(q) {
        if (q.isEmpty()) AppLanguage.entries
        else AppLanguage.entries.filter {
            it.nativeName.lowercase().contains(q) ||
                it.englishName.lowercase().contains(q) ||
                it.code.lowercase().contains(q)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    if (isRtl) "لغة التطبيق (${AppLanguage.entries.size} لغة)" else "App Language (${AppLanguage.entries.size})",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isRtl) "اختر لغتك المفضلة — يتم ضبط الاتجاه تلقائياً" else "Pick your language • RTL/LTR adjusts automatically",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    if (isRtl) "ابحث باسم اللغة..." else "Search language...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth().testTag("world_lang_search_input")
                            )
                        }
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(filtered, key = { it.name }) { lang ->
                        val active = lang == selected
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(lang) }
                                .testTag("lang_item_${lang.code}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(lang.flag, fontSize = 22.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lang.nativeName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${lang.englishName} • ${lang.code.uppercase()}" + if (lang.isRtl) " • RTL" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                if (active) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isRtl) "إغلاق" else "Close")
            }
        }
    )
}

@Composable
fun ThemeSelectorDialog(
    selected: ThemeMode,
    isRtl: Boolean,
    onSelect: (ThemeMode) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(
        Triple(ThemeMode.SYSTEM, Icons.Outlined.SettingsBrightness, if (isRtl) "افتراضي النظام" else "System default"),
        Triple(ThemeMode.LIGHT, Icons.Outlined.LightMode, if (isRtl) "الوضع الفاتح" else "Light"),
        Triple(ThemeMode.DARK, Icons.Outlined.DarkMode, if (isRtl) "الوضع الداكن" else "Dark")
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (isRtl) "اختيار المظهر" else "Choose theme", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { (mode, icon, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelect(mode)
                                onDismiss()
                            }
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                            .testTag("theme_option_${mode.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == mode, onClick = {
                            onSelect(mode)
                            onDismiss()
                        })
                        Spacer(Modifier.width(6.dp))
                        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isRtl) "إلغاء" else "Cancel") }
        }
    )
}

@Composable
fun ChatAppearanceDialog(
    fontScale: ChatFontScale,
    wallpaperStyle: ChatWallpaperStyle,
    isRtl: Boolean,
    onSetFontScale: (ChatFontScale) -> Unit,
    onSetWallpaper: (ChatWallpaperStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val extras = DarkChatThemeDefaults.colors
    val swatches = listOf(
        Triple(ChatWallpaperStyle.DEFAULT, if (isRtl) "افتراضي" else "Default", listOf(Color(0xFF0B141A), Color(0xFF16242C))),
        Triple(ChatWallpaperStyle.EMERALD, if (isRtl) "زمردي" else "Emerald", listOf(Color(0xFF082722), Color(0xFF0F4C41))),
        Triple(ChatWallpaperStyle.MIDNIGHT, if (isRtl) "منتصف الليل" else "Midnight", listOf(Color(0xFF0B1020), Color(0xFF1E2B57))),
        Triple(ChatWallpaperStyle.OCEAN, if (isRtl) "محيطي" else "Ocean", listOf(Color(0xFF071E2A), Color(0xFF0E4A62))),
        Triple(ChatWallpaperStyle.WARM, if (isRtl) "دافئ" else "Warm", listOf(Color(0xFF211712), Color(0xFF4F3424))),
        Triple(ChatWallpaperStyle.MINIMAL, if (isRtl) "بسيط" else "Minimal", listOf(Color(0xFF12181C), Color(0xFF1B242A)))
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (isRtl) "خلفية الدردشة وحجم الخط" else "Wallpaper & Font Size", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Live preview bubble
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extras.chatCanvasTop,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(14.dp), color = extras.receivedBubble) {
                            Text(
                                text = if (isRtl) "مرحباً! كيف حالك اليوم؟" else "Hey! How is your day going?",
                                color = extras.onReceivedBubble,
                                fontSize = (14f * fontScale.factor).sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            Surface(shape = RoundedCornerShape(14.dp), color = extras.sentBubble) {
                                Text(
                                    text = if (isRtl) "ممتاز، التصميم رائع جداً!" else "Awesome, looks super clean!",
                                    color = extras.onSentBubble,
                                    fontSize = (14f * fontScale.factor).sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                Text(if (isRtl) "حجم الخط" else "Font size", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ChatFontScale.SMALL to if (isRtl) "صغير" else "Small",
                        ChatFontScale.MEDIUM to if (isRtl) "متوسط" else "Medium",
                        ChatFontScale.LARGE to if (isRtl) "كبير" else "Large"
                    ).forEach { (scale, label) ->
                        FilterChip(
                            selected = fontScale == scale,
                            onClick = { onSetFontScale(scale) },
                            label = { Text(label) },
                            shape = RoundedCornerShape(999.dp)
                        )
                    }
                }

                Text(if (isRtl) "خلفية المحادثات" else "Chat wallpaper", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    swatches.chunked(3).forEach { rowItems ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowItems.forEach { (style, label, colors) ->
                                val active = wallpaperStyle == style
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSetWallpaper(style) }
                                        .padding(2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Brush.linearGradient(colors))
                                            .border(
                                                width = if (active) 2.5.dp else 1.dp,
                                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(12.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (active) {
                                            Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(999.dp)) {
                Text(if (isRtl) "تم" else "Done")
            }
        }
    )
}

@Composable
fun NotificationSettingsDialog(
    msgEnabled: Boolean,
    groupEnabled: Boolean,
    callEnabled: Boolean,
    vibrateEnabled: Boolean,
    isRtl: Boolean,
    onSetMsg: (Boolean) -> Unit,
    onSetGroup: (Boolean) -> Unit,
    onSetCall: (Boolean) -> Unit,
    onSetVibrate: (Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (isRtl) "إعدادات الإشعارات" else "Notification settings", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NotifSwitchRow(
                    title = if (isRtl) "إشعارات الرسائل المباشرة" else "Message notifications",
                    subtitle = if (isRtl) "تنبيه فوري عند وصول رسالة جديدة" else "Instant alerts for direct chats",
                    checked = msgEnabled,
                    onChange = onSetMsg
                )
                NotifSwitchRow(
                    title = if (isRtl) "إشعارات المجموعات" else "Group notifications",
                    subtitle = if (isRtl) "رسائل المجموعات والإشارات" else "Group messages and mentions",
                    checked = groupEnabled,
                    onChange = onSetGroup
                )
                NotifSwitchRow(
                    title = if (isRtl) "تنبيهات المكالمات الواردة" else "Incoming call alerts",
                    subtitle = if (isRtl) "إظهار تنبيه للمكالمات الصوتية والمرئية" else "Ring alerts for voice and video calls",
                    checked = callEnabled,
                    onChange = onSetCall
                )
                NotifSwitchRow(
                    title = if (isRtl) "الاهتزاز" else "Vibrate",
                    subtitle = if (isRtl) "تفعيل الاهتزاز مع الإشعارات" else "Vibrate on incoming notifications",
                    checked = vibrateEnabled,
                    onChange = onSetVibrate
                )
                HorizontalDivider()
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }.onFailure {
                            Toast.makeText(
                                context,
                                if (isRtl) "افتح إعدادات البطارية من النظام" else "Open system battery settings",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isRtl) "ضمان وصول الإشعارات (البطارية)" else "Battery optimization settings")
                }
                TextButton(
                    onClick = onReset,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(
                        if (isRtl) "إعادة ضبط إعدادات الإشعارات" else "Reset notification settings",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, shape = RoundedCornerShape(999.dp)) {
                Text(if (isRtl) "حفظ" else "Done")
            }
        }
    )
}

@Composable
private fun NotifSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun folderSizeBytes(dir: File?): Long {
    if (dir == null || !dir.exists()) return 0L
    var total = 0L
    dir.listFiles()?.forEach { file ->
        total += if (file.isDirectory) folderSizeBytes(file) else file.length()
    }
    return total
}

private fun clearFolderContents(dir: File?) {
    if (dir == null || !dir.exists()) return
    dir.listFiles()?.forEach { file ->
        if (file.isDirectory) clearFolderContents(file)
        runCatching { file.delete() }
    }
}

fun formatStorageSize(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format("%.1f MB", bytes / 1_048_576f)
    bytes >= 1_024L -> String.format("%.1f KB", bytes / 1_024f)
    else -> "$bytes B"
}

@Composable
fun StorageDataDialog(
    mediaAutoDownload: String,
    isRtl: Boolean,
    onSetMediaAutoDownload: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var cacheBytes by remember { mutableLongStateOf(folderSizeBytes(context.cacheDir)) }
    val options = listOf(
        "always" to if (isRtl) "دائماً" else "Always",
        "wifi" to if (isRtl) "عبر Wi-Fi فقط" else "Wi-Fi only",
        "never" to if (isRtl) "أبداً (يدوياً)" else "Never (manual)"
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (isRtl) "التخزين والبيانات" else "Storage and data", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(if (isRtl) "الذاكرة المؤقتة" else "App cache", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(formatStorageSize(cacheBytes), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                clearFolderContents(context.cacheDir)
                                cacheBytes = folderSizeBytes(context.cacheDir)
                                Toast.makeText(
                                    context,
                                    if (isRtl) "تم تنظيف الذاكرة المؤقتة" else "Cache cleared",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Outlined.CleaningServices, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRtl) "تنظيف" else "Clear")
                        }
                    }
                }

                Text(if (isRtl) "التنزيل التلقائي للوسائط" else "Media auto-download", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    options.forEach { (key, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSetMediaAutoDownload(key) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = mediaAutoDownload == key, onClick = { onSetMediaAutoDownload(key) })
                            Spacer(Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isRtl) "إغلاق" else "Close") }
        }
    )
}

@Composable
fun HelpAboutDialog(
    appName: String,
    isRtl: Boolean,
    onOpenReport: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (isRtl) "المساعدة وحول $appName" else "Help & About $appName", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(appName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(if (isRtl) "الإصدار 2.0 • جاهز للتواصل السريع والآمن" else "Version 2.0 • Fast & private messaging", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text(
                    text = if (isRtl)
                        "• يمكنك تخصيص المظهر، خلفية المحادثات، حجم الخط، واللغة من الإعدادات.\n• لحماية حسابك، فعّل قفل التطبيق برمز PIN وراجع الأجهزة المرتبطة بانتظام.\n• لمشاركة التطبيق مع أصدقائك، اضغط زر المشاركة بالأسفل."
                    else
                        "• Customize theme, chat wallpaper, font size, and world languages in Settings.\n• Protect your account by enabling App Lock PIN and checking Linked Devices.\n• Use the Share button below to invite friends.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
                OutlinedButton(
                    onClick = { shareAppInvite(context, appName, isRtl) },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Share, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isRtl) "دعوة صديق إلى $appName" else "Share $appName")
                }
                TextButton(
                    onClick = {
                        onDismiss()
                        onOpenReport()
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(if (isRtl) "الإبلاغ عن مشكلة أو إرسال ملاحظة" else "Report an issue or feedback")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isRtl) "حسناً" else "OK") }
        }
    )
}

fun shareAppInvite(context: Context, appName: String, isRtl: Boolean) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            if (isRtl) "تواصل معي على تطبيق $appName! رسائل فورية ومكالمات ومجموعات بسرعة وأمان."
            else "Chat with me on $appName! Fast, private messaging, calls, and groups."
        )
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, if (isRtl) "مشاركة $appName" else "Share $appName"))
    }
}
