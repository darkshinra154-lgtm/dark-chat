package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.EmeraldAvatar
import com.example.ui.components.formatClock
import com.example.ui.theme.BubbleColorOptions
import com.example.ui.theme.LocalChatPalette
import com.example.ui.theme.ThemePresets
import com.example.ui.theme.WallpaperOptions

@Composable
fun ThemeCustomizerScreen(
    themeMode: String,
    themePreset: String,
    bubbleColor: String,
    chatWallpaper: String,
    wallpaperOpacity: Float,
    onBack: () -> Unit,
    onSetThemeMode: (String) -> Unit,
    onSetThemePreset: (String) -> Unit,
    onSetBubbleColor: (String) -> Unit,
    onSetChatWallpaper: (String) -> Unit,
    onSetWallpaperOpacity: (Float) -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalChatPalette.current
    val wpSpec = WallpaperOptions.find { it.id == chatWallpaper } ?: WallpaperOptions.first()
    val previewBg = (if (palette.isDark) wpSpec.tintDark else wpSpec.tintLight)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع") }
                    Text("الثيمات والمظهر والفقاعات", style = MaterialTheme.typography.titleLarge)
                }
                HorizontalDivider(color = palette.divider, thickness = 0.7.dp)
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Preview Card
            item {
                Text("معاينة فورية للمحادثة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = previewBg,
                    shape = RoundedCornerShape(18.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = palette.incomingBubble,
                            shape = RoundedCornerShape(14.dp, 14.dp, 14.dp, 4.dp),
                            modifier = Modifier.align(Alignment.Start)
                        ) {
                            Text(
                                "أهلاً! ما رأيك في المظهر الجديد؟",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        Surface(
                            color = palette.outgoingBubble,
                            shape = RoundedCornerShape(14.dp, 14.dp, 4.dp, 14.dp),
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "هادئ وأنيق جداً ✨",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.outgoingBubbleText
                                )
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = palette.readTick, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            }

            // Brightness Mode
            item {
                Text("وضع الإضاءة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("light" to "فاتح", "dark" to "داكن", "amoled" to "AMOLED", "system" to "تلقائي").forEach { (k, label) ->
                        FilterChip(
                            selected = themeMode == k,
                            onClick = { onSetThemeMode(k) },
                            label = { Text(label) },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("theme_mode_$k")
                        )
                    }
                }
            }

            // 6 Preset Palettes
            item {
                Text("ألوان الثيم الجاهزة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ThemePresets.forEach { preset ->
                        val selected = themePreset == preset.id
                        val dotColor = if (palette.isDark) preset.primaryDark else preset.primaryLight
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSetThemePreset(preset.id) }
                                .padding(6.dp)
                                .testTag("theme_preset_${preset.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(preset.labelAr, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }

            // Outgoing Bubble Colors
            item {
                Text("لون فقاعة الرسائل الصادرة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BubbleColorOptions.forEach { opt ->
                        val selected = bubbleColor == opt.id
                        val sw = if (palette.isDark) opt.dark else opt.light
                        FilterChip(
                            selected = selected,
                            onClick = { onSetBubbleColor(opt.id) },
                            leadingIcon = {
                                Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(sw).border(0.8.dp, palette.divider, CircleShape))
                            },
                            label = { Text(opt.labelAr) },
                            shape = RoundedCornerShape(20.dp)
                        )
                    }
                }
            }

            // Wallpaper Selection & Opacity
            item {
                Text("خلفية الدردشة", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WallpaperOptions.forEach { wp ->
                        val selected = chatWallpaper == wp.id
                        val c = if (palette.isDark) wp.tintDark else wp.tintLight
                        Surface(
                            color = c,
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                if (selected) 2.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else palette.divider
                            ),
                            modifier = Modifier
                                .size(width = 76.dp, height = 88.dp)
                                .clickable { onSetChatWallpaper(wp.id) }
                        ) {
                            Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.padding(6.dp)) {
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.align(Alignment.TopEnd).size(18.dp))
                                }
                                Text(wp.labelAr, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("شدة ظهور النمط/الخلفية", style = MaterialTheme.typography.bodyMedium)
                    Text("${(wallpaperOpacity * 100).toInt()}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                Slider(
                    value = wallpaperOpacity,
                    onValueChange = onSetWallpaperOpacity,
                    valueRange = 0.05f..1f
                )
            }
        }
    }
}

@Composable
fun LockedChatsVaultScreen(
    lockedChats: List<ChatItem>,
    vaultPinSet: Boolean,
    unlocked: Boolean,
    onUnlock: (String) -> Boolean,
    onLockAgain: () -> Unit,
    onSetPin: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onUnlockChat: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalChatPalette.current
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }
    var showPinSetup by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع") }
                    Text("خزنة المحادثات المقفلة", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    if (vaultPinSet && unlocked) {
                        IconButton(onClick = onLockAgain) {
                            Icon(Icons.Rounded.Lock, contentDescription = "إعادة القفل", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = { showPinSetup = true }) {
                        Icon(Icons.Rounded.Key, contentDescription = "تغيير الرمز السري")
                    }
                }
                HorizontalDivider(color = palette.divider, thickness = 0.7.dp)
            }
        }

        if (vaultPinSet && !unlocked) {
            Column(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(72.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text("أدخل رمز خزنة المحادثات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("المحادثات المقفلة مخفية من القائمة الرئيسية والبحث.", color = palette.mutedText, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) { pinInput = it; pinError = "" } },
                    label = { Text("الرمز السري (4–6 أرقام)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    isError = pinError.isNotBlank(),
                    supportingText = if (pinError.isNotBlank()) ({ Text(pinError) }) else null,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 300.dp)
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (onUnlock(pinInput)) {
                            pinInput = ""
                        } else {
                            pinError = "الرمز السري غير صحيح"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().widthIn(max = 300.dp)
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("فتح الخزنة")
                }
            }
        } else {
            if (!vaultPinSet) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text("أنشئ رمز PIN لحماية المحادثات المقفلة.", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { showPinSetup = true }) { Text("إعداد رمز") }
                    }
                }
            }

            if (lockedChats.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = palette.mutedText, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("لا توجد محادثات مقفلة", style = MaterialTheme.typography.titleMedium)
                        Text("اضغط مطولاً على أي محادثة واختر «قفل المحادثة».", color = palette.mutedText, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(vertical = 6.dp)) {
                    items(lockedChats, key = { it.id }) { c ->
                        ListItem(
                            headlineContent = { Text(c.title, fontWeight = FontWeight.SemiBold) },
                            supportingContent = { Text(c.lastMessage?.text.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis, color = palette.mutedText) },
                            leadingContent = { EmeraldAvatar(c.title, c.avatarUrl, size = 46.dp, isGroup = c.type == "group") },
                            trailingContent = {
                                TextButton(onClick = { onUnlockChat(c.id) }) { Text("فك القفل") }
                            },
                            modifier = Modifier.clickable { onOpenChat(c.id) }
                        )
                        HorizontalDivider(color = palette.divider, modifier = Modifier.padding(start = 76.dp))
                    }
                }
            }
        }
    }

    if (showPinSetup) {
        var newPin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinSetup = false },
            title = { Text("تعيين رمز الخزنة") },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("أدخل 4 إلى 6 أرقام (أو فارغ للإلغاء)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newPin.isEmpty() || newPin.length in 4..6) {
                        onSetPin(newPin)
                        showPinSetup = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showPinSetup = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun BusinessToolsScreen(
    profile: BusinessProfile,
    quickReplies: List<QuickReplyItem>,
    catalogItems: List<CatalogItem>,
    onBack: () -> Unit,
    onSaveProfile: (BusinessProfile) -> Unit,
    onAddQuickReply: (shortcut: String, message: String) -> Unit,
    onDeleteQuickReply: (String) -> Unit,
    onAddCatalogItem: (title: String, price: Double, currency: String, desc: String, cat: String) -> Unit,
    onDeleteCatalogItem: (String) -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalChatPalette.current
    var tab by remember { mutableStateOf(0) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showCatDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع") }
                    Text("أدوات الأعمال والكتالوج", style = MaterialTheme.typography.titleLarge)
                }
                TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.surface) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("النشاط") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("الردود (${quickReplies.size})") })
                    Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("الكتالوج (${catalogItems.size})") })
                }
            }
        }

        when (tab) {
            0 -> {
                var bName by remember(profile) { mutableStateOf(profile.businessName) }
                var cat by remember(profile) { mutableStateOf(profile.category) }
                var desc by remember(profile) { mutableStateOf(profile.description) }
                var hours by remember(profile) { mutableStateOf(profile.businessHours) }
                var greetEn by remember(profile) { mutableStateOf(profile.greetingEnabled) }
                var greetMsg by remember(profile) { mutableStateOf(profile.greetingMessage) }
                var awayEn by remember(profile) { mutableStateOf(profile.awayEnabled) }
                var awayMsg by remember(profile) { mutableStateOf(profile.awayMessage) }

                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { OutlinedTextField(value = bName, onValueChange = { bName = it }, label = { Text("اسم النشاط التجاري") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
                    item { OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("الفئة") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
                    item { OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("الوصف المختصر") }, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("ساعات العمل") }, modifier = Modifier.fillMaxWidth()) }
                    item {
                        ListItem(
                            headlineContent = { Text("رسالة الترحيب التلقائية") },
                            trailingContent = { Switch(checked = greetEn, onCheckedChange = { greetEn = it }) }
                        )
                        if (greetEn) OutlinedTextField(value = greetMsg, onValueChange = { greetMsg = it }, label = { Text("نص رسالة الترحيب") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        ListItem(
                            headlineContent = { Text("رسالة عدم التواجد") },
                            trailingContent = { Switch(checked = awayEn, onCheckedChange = { awayEn = it }) }
                        )
                        if (awayEn) OutlinedTextField(value = awayMsg, onValueChange = { awayMsg = it }, label = { Text("نص رسالة عدم التواجد") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Button(
                            onClick = {
                                onSaveProfile(
                                    profile.copy(
                                        businessName = bName,
                                        category = cat,
                                        description = desc,
                                        businessHours = hours,
                                        greetingEnabled = greetEn,
                                        greetingMessage = greetMsg,
                                        awayEnabled = awayEn,
                                        awayMessage = awayMsg
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("حفظ ملف الأعمال") }
                    }
                }
            }
            1 -> {
                Box(Modifier.fillMaxSize()) {
                    if (quickReplies.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("أضف ردوداً سريعة تستخدمها بكتابة /اختصار في المحادثات.", color = palette.mutedText)
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(bottom = 84.dp)) {
                            items(quickReplies, key = { it.id }) { qr ->
                                ListItem(
                                    headlineContent = { Text("/${qr.shortcut}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                                    supportingContent = { Text(qr.message) },
                                    trailingContent = {
                                        IconButton(onClick = { onDeleteQuickReply(qr.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = palette.danger)
                                        }
                                    }
                                )
                                HorizontalDivider(color = palette.divider)
                            }
                        }
                    }
                    FloatingActionButton(
                        onClick = { showQrDialog = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.align(Alignment.BottomStart).padding(20.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "إضافة رد سريع")
                    }
                }
            }
            2 -> {
                Box(Modifier.fillMaxSize()) {
                    if (catalogItems.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("الكتالوج فارغ — أضف أول منتج أو خدمة.", color = palette.mutedText)
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 84.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(catalogItems, key = { it.id }) { item ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.divider),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Storefront, null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text("${item.price} ${item.currency} • ${item.category}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                            if (item.description.isNotBlank()) Text(item.description, color = palette.mutedText, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                        }
                                        IconButton(onClick = { onDeleteCatalogItem(item.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "حذف", tint = palette.danger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    FloatingActionButton(
                        onClick = { showCatDialog = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.align(Alignment.BottomStart).padding(20.dp)
                    ) {
                        Icon(Icons.Rounded.AddBusiness, contentDescription = "إضافة منتج")
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        var shortcut by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text("رد سريع جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = shortcut, onValueChange = { shortcut = it }, label = { Text("الاختصار (مثال: سعر)") }, singleLine = true)
                    OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("نص الرد") }, minLines = 2)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (shortcut.isNotBlank() && msg.isNotBlank()) {
                        onAddQuickReply(shortcut.trim(), msg.trim())
                        showQrDialog = false
                    }
                }) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showQrDialog = false }) { Text("إلغاء") } }
        )
    }

    if (showCatDialog) {
        var title by remember { mutableStateOf("") }
        var priceText by remember { mutableStateOf("") }
        var currency by remember { mutableStateOf("ر.س") }
        var desc by remember { mutableStateOf("") }
        var cat by remember { mutableStateOf("منتجات") }
        AlertDialog(
            onDismissRequest = { showCatDialog = false },
            title = { Text("إضافة عنصر للكتالوج") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("الاسم") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it },
                            label = { Text("السعر") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("العملة") }, modifier = Modifier.width(84.dp), singleLine = true)
                    }
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("الفئة") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("الوصف (اختياري)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddCatalogItem(title.trim(), priceText.toDoubleOrNull() ?: 0.0, currency.trim().ifEmpty { "ر.س" }, desc.trim(), cat.trim().ifEmpty { "عام" })
                        showCatDialog = false
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showCatDialog = false }) { Text("إلغاء") } }
        )
    }
}
