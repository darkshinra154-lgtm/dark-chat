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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.EmeraldAvatar
import com.example.ui.components.formatClock
import com.example.ui.theme.LocalChatPalette

@Composable
fun UpdatesTabScreen(
    me: UserProfile?,
    statuses: List<StatusItem>,
    channels: List<ChannelItem>,
    channelPosts: Map<String, List<ChannelPost>>,
    onPostStatus: (text: String, bg: String) -> Unit,
    onLikeStatus: (String) -> Unit,
    onViewStatus: (String) -> Unit,
    onCreateChannel: (name: String, desc: String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onLoadChannelPosts: (String) -> Unit,
    onPostToChannel: (channelId: String, text: String) -> Unit
) {
    val palette = LocalChatPalette.current
    var showStatusComposer by remember { mutableStateOf(false) }
    var viewingStatus by remember { mutableStateOf<StatusItem?>(null) }
    var showCreateChannel by remember { mutableStateOf(false) }
    var openChannel by remember { mutableStateOf<ChannelItem?>(null) }

    if (openChannel != null) {
        val ch = channels.find { it.id == openChannel!!.id } ?: openChannel!!
        LaunchedEffect(ch.id) { onLoadChannelPosts(ch.id) }
        ChannelRoomScreen(
            channel = ch,
            posts = channelPosts[ch.id].orEmpty(),
            onBack = { openChannel = null },
            onToggleFollow = { onToggleFollow(ch.id) },
            onPost = { text -> onPostToChannel(ch.id, text) }
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("التحديثات", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { showStatusComposer = true }) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "إضافة حالة", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Status Section
        item {
            Text("الحالات", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(68.dp).clickable { showStatusComposer = true }) {
                    Box {
                        EmeraldAvatar(me?.displayName ?: "أنا", me?.avatarUrl.orEmpty(), size = 58.dp)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("حالتي", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                statuses.forEach { st ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(68.dp).clickable { viewingStatus = st; onViewStatus(st.id) }
                    ) {
                        EmeraldAvatar(st.userName, size = 58.dp, hasStatusRing = true)
                        Spacer(Modifier.height(4.dp))
                        Text(st.userName, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
        }

        // Channels Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("القنوات", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { showCreateChannel = true }) { Text("+ إنشاء قناة") }
            }
        }

        if (channels.isEmpty()) {
            item {
                Text(
                    "لا توجد قنوات بعد — أنشئ أول قناة لمشاركة التحديثات والأخبار.",
                    color = palette.mutedText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(20.dp)
                )
            }
        } else {
            items(channels, key = { it.id }) { ch ->
                ListItem(
                    headlineContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(ch.name, fontWeight = FontWeight.SemiBold)
                            if (ch.verified) {
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.Verified, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    supportingContent = { Text("@${ch.handle} • ${ch.followersCount} متابع", color = palette.mutedText) },
                    leadingContent = { EmeraldAvatar(ch.name, size = 46.dp, isGroup = true) },
                    trailingContent = {
                        FilledTonalButton(onClick = { onToggleFollow(ch.id) }, shape = RoundedCornerShape(18.dp)) {
                            Text(if (ch.isFollowing) "متابَع" else "متابعة", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    modifier = Modifier.clickable { openChannel = ch }
                )
            }
        }
    }

    if (showStatusComposer) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showStatusComposer = false },
            title = { Text("حالة جديدة (24 ساعة)") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("اكتب حالتك…") }, minLines = 3) },
            confirmButton = {
                Button(onClick = { if (text.isNotBlank()) { onPostStatus(text.trim(), "#065F46"); showStatusComposer = false } }) { Text("نشر") }
            },
            dismissButton = { TextButton(onClick = { showStatusComposer = false }) { Text("إلغاء") } }
        )
    }

    if (showCreateChannel) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateChannel = false },
            title = { Text("إنشاء قناة جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم القناة") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("الوصف") })
                }
            },
            confirmButton = {
                Button(onClick = { if (name.isNotBlank()) { onCreateChannel(name.trim(), desc.trim()); showCreateChannel = false } }) { Text("إنشاء") }
            },
            dismissButton = { TextButton(onClick = { showCreateChannel = false }) { Text("إلغاء") } }
        )
    }

    // Status Viewer Overlay
    viewingStatus?.let { st ->
        BackHandler { viewingStatus = null }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF064E3B), Color(0xFF090F0E))))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter), verticalAlignment = Alignment.CenterVertically) {
                EmeraldAvatar(st.userName, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(st.userName, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(formatClock(st.createdAt), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                }
                IconButton(onClick = { viewingStatus = null }) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
            }
            Text(
                text = st.text,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center)
            )
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("👁 ${st.viewerIds.size} مشاهدة", color = Color.White.copy(alpha = 0.8f))
                FilledTonalIconButton(onClick = { onLikeStatus(st.id) }) {
                    Icon(Icons.Rounded.Favorite, contentDescription = "إعجاب", tint = Color(0xFFFB7185))
                }
            }
        }
    }
}

@Composable
private fun ChannelRoomScreen(
    channel: ChannelItem,
    posts: List<ChannelPost>,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onPost: (String) -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalChatPalette.current
    var draft by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) }
                EmeraldAvatar(channel.name, size = 38.dp, isGroup = true)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(channel.name, style = MaterialTheme.typography.titleMedium)
                    Text("${channel.followersCount} متابع • ${channel.viewsTotal} مشاهدة", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                }
                TextButton(onClick = onToggleFollow) { Text(if (channel.isFollowing) "متابَع" else "متابعة") }
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(posts, key = { it.id }) { p ->
                Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(p.text, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(6.dp))
                        Text("${formatClock(p.createdAt)} • 👁 ${p.views}", color = palette.mutedText, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        if (channel.isAdmin) {
            Row(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = draft, onValueChange = { draft = it }, placeholder = { Text("اكتب منشورًا للقناة…") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(24.dp))
                Spacer(Modifier.width(8.dp))
                FloatingActionButton(onClick = { if (draft.isNotBlank()) { onPost(draft.trim()); draft = "" } }, shape = CircleShape, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "نشر")
                }
            }
        }
    }
}

@Composable
fun CommunitiesTabScreen(
    communities: List<CommunityItem>,
    onCreateCommunity: (name: String, desc: String) -> Unit
) {
    val palette = LocalChatPalette.current
    var showCreate by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("المجتمعات", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { showCreate = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "مجتمع جديد", tint = MaterialTheme.colorScheme.primary)
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).clickable { showCreate = true }
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Groups, null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("إنشاء مجتمع جديد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("اجمع حتى 100 مجموعة و2,000 عضو تحت سقف واحد", style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
                    }
                }
            }
        }

        items(communities, key = { it.id }) { com ->
            Surface(
                color = palette.surfaceElevated,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    EmeraldAvatar(com.name, size = 48.dp, isGroup = true)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(com.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(com.description.ifEmpty { "${com.memberIds.size} عضو • ${com.groupIds.size} مجموعة" }, style = MaterialTheme.typography.bodySmall, color = palette.mutedText)
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("مجتمع جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("اسم المجتمع") })
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("الوصف") })
                }
            },
            confirmButton = { Button(onClick = { if (name.isNotBlank()) { onCreateCommunity(name.trim(), desc.trim()); showCreate = false } }) { Text("إنشاء") } },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("إلغاء") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallsTabScreen(
    calls: List<CallItem>,
    lastCallLink: String,
    directoryUsers: List<UserProfile>,
    livekitConfigured: Boolean,
    onCreateLink: (type: String) -> Unit,
    onStartCall: (userIds: List<String>, type: String) -> Unit
) {
    val palette = LocalChatPalette.current
    var showNewCall by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("المكالمات", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { showNewCall = true }) {
                    Icon(Icons.Rounded.AddIcCall, contentDescription = "مكالمة جديدة", tint = MaterialTheme.colorScheme.primary)
                }
            }

            ListItem(
                headlineContent = { Text("إنشاء رابط مكالمة", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(lastCallLink.ifEmpty { "شارك رابط مكالمة صوتية أو فيديو (حتى 32 مشاركًا)" }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingContent = {
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Link, null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                modifier = Modifier.clickable { onCreateLink("video") }
            )
            if (!livekitConfigured) {
                Surface(color = palette.warning.copy(alpha = 0.14f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(
                        "نظام الرنين والإشارات جاهز. لتفعيل الصوت والفيديو الفعلي أضف مفاتيح LiveKit داخل server/.env.",
                        color = palette.warning,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Text("الأخيرة", style = MaterialTheme.typography.titleSmall, color = palette.mutedText, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }

        if (calls.isEmpty()) {
            item {
                Text("لا توجد مكالمات مسجلة بعد.", color = palette.mutedText, modifier = Modifier.padding(20.dp))
            }
        } else {
            items(calls, key = { it.id }) { c ->
                ListItem(
                    headlineContent = { Text(c.callerName, fontWeight = FontWeight.Medium) },
                    supportingContent = { Text("${if (c.type == "video") "فيديو" else "صوتية"} • ${formatClock(c.createdAt)} • ${c.status}", color = palette.mutedText) },
                    leadingContent = { EmeraldAvatar(c.callerName, size = 46.dp) },
                    trailingContent = {
                        IconButton(onClick = { onStartCall(c.participantIds, c.type) }) {
                            Icon(if (c.type == "video") Icons.Rounded.Videocam else Icons.Rounded.Call, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                )
            }
        }
    }

    if (showNewCall) {
        ModalBottomSheet(onDismissRequest = { showNewCall = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("بدء مكالمة جديدة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(directoryUsers, key = { it.id }) { u ->
                        ListItem(
                            headlineContent = { Text(u.displayName) },
                            leadingContent = { EmeraldAvatar(u.displayName, size = 40.dp) },
                            trailingContent = {
                                Row {
                                    IconButton(onClick = { showNewCall = false; onStartCall(listOf(u.id), "audio") }) { Icon(Icons.Rounded.Call, null, tint = MaterialTheme.colorScheme.primary) }
                                    IconButton(onClick = { showNewCall = false; onStartCall(listOf(u.id), "video") }) { Icon(Icons.Rounded.Videocam, null, tint = MaterialTheme.colorScheme.primary) }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActiveCallOverlay(
    call: CallItem,
    isIncoming: Boolean,
    infoText: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onHangup: () -> Unit
) {
    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF064E3B), Color(0xFF090F0E))))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(28.dp)
    ) {
        Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            EmeraldAvatar(call.callerName, size = 112.dp)
            Spacer(Modifier.height(20.dp))
            Text(call.callerName, color = Color.White, style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isIncoming) (if (call.type == "video") "مكالمة فيديو واردة…" else "مكالمة صوتية واردة…") else infoText.ifEmpty { "جارٍ الاتصال…" },
                color = Color.White.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isIncoming) {
                FloatingActionButton(onClick = onDecline, containerColor = Color(0xFFEF4444), shape = CircleShape) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "رفض", tint = Color.White)
                }
                FloatingActionButton(onClick = onAccept, containerColor = Color(0xFF10B981), shape = CircleShape) {
                    Icon(Icons.Rounded.Call, contentDescription = "قبول", tint = Color.White)
                }
            } else {
                FilledTonalIconButton(onClick = { muted = !muted }, modifier = Modifier.size(56.dp)) {
                    Icon(if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic, null)
                }
                FilledTonalIconButton(onClick = { speaker = !speaker }, modifier = Modifier.size(56.dp)) {
                    Icon(if (speaker) Icons.Rounded.VolumeUp else Icons.Rounded.Hearing, null)
                }
                FloatingActionButton(onClick = onHangup, containerColor = Color(0xFFEF4444), shape = CircleShape) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "إنهاء", tint = Color.White)
                }
            }
        }
    }
}
