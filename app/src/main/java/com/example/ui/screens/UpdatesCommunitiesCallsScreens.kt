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
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.WebRtcCallUiState
import com.example.core.WebRtcConnState
import com.example.data.*
import com.example.ui.components.EmeraldAvatar
import com.example.ui.components.formatClock
import com.example.ui.theme.LocalChatPalette
import livekit.org.webrtc.EglBase
import livekit.org.webrtc.RendererCommon
import livekit.org.webrtc.SurfaceViewRenderer
import livekit.org.webrtc.VideoTrack

@Composable
fun UpdatesTabScreen(
    me: UserProfile?,
    statuses: List<StatusItem>,
    channels: List<ChannelItem>,
    channelPosts: Map<String, List<ChannelPost>>,
    onPostStatus: (text: String, bg: String) -> Unit,
    onLikeStatus: (String) -> Unit,
    onViewStatus: (String) -> Unit,
    onDeleteStatus: (String) -> Unit = {},
    onCreateChannel: (name: String, desc: String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onLoadChannelPosts: (String) -> Unit,
    onPostToChannel: (channelId: String, text: String) -> Unit,
    onReactChannelPost: (channelId: String, postId: String, emoji: String) -> Unit = { _, _, _ -> }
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
            myUserId = me?.id.orEmpty(),
            onBack = { openChannel = null },
            onToggleFollow = { onToggleFollow(ch.id) },
            onPost = { text -> onPostToChannel(ch.id, text) },
            onReact = { pid, emoji -> onReactChannelPost(ch.id, pid, emoji) }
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
                Text("👁 ${st.viewerIds.size} مشاهدة • ❤️ ${st.likedBy.size}", color = Color.White.copy(alpha = 0.85f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (st.userId == me?.id) {
                        FilledTonalIconButton(onClick = { onDeleteStatus(st.id); viewingStatus = null }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف الحالة", tint = Color(0xFFEF4444))
                        }
                    }
                    FilledTonalIconButton(onClick = { onLikeStatus(st.id) }) {
                        Icon(Icons.Rounded.Favorite, contentDescription = "إعجاب", tint = Color(0xFFFB7185))
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelRoomScreen(
    channel: ChannelItem,
    posts: List<ChannelPost>,
    myUserId: String,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onPost: (String) -> Unit,
    onReact: (postId: String, emoji: String) -> Unit
) {
    BackHandler { onBack() }
    val palette = LocalChatPalette.current
    var draft by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
            Column {
                Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().height(60.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع") }
                    EmeraldAvatar(channel.name, size = 38.dp, isGroup = true)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(channel.name, style = MaterialTheme.typography.titleMedium)
                            if (channel.verified) {
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Rounded.Verified, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text("${channel.followersCount} متابع • ${channel.viewsTotal} مشاهدة", style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                    }
                    TextButton(onClick = onToggleFollow) { Text(if (channel.isFollowing) "متابَع" else "متابعة") }
                }
                HorizontalDivider(color = palette.divider, thickness = 0.7.dp)
            }
        }
        LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(posts, key = { it.id }) { p ->
                Surface(color = palette.surfaceElevated, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(p.text, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("❤️", "👍", "🔥").forEach { emoji ->
                                    val count = p.reactions[emoji]?.size ?: 0
                                    val selected = p.reactions[emoji]?.contains(myUserId) == true
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onReact(p.id, emoji) },
                                        label = { Text(if (count > 0) "$emoji $count" else emoji, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Text("${formatClock(p.createdAt)} • 👁 ${p.views}", color = palette.mutedText, style = MaterialTheme.typography.labelSmall)
                        }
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
    webrtcSignaling: Boolean = true,
    onCreateLink: (type: String) -> Unit,
    onStartCall: (userIds: List<String>, type: String) -> Unit
) {
    val palette = LocalChatPalette.current
    val clipboard = LocalClipboardManager.current
    var showNewCall by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("all") }

    val filtered = remember(calls, filter) {
        when (filter) {
            "video" -> calls.filter { it.type == "video" }
            "audio" -> calls.filter { it.type == "audio" }
            "missed" -> calls.filter { it.status in listOf("reject", "busy") }
            else -> calls
        }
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
                Text("المكالمات", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { showNewCall = true }) {
                    Icon(Icons.Rounded.AddIcCall, contentDescription = "مكالمة جديدة", tint = MaterialTheme.colorScheme.primary)
                }
            }

            ListItem(
                headlineContent = { Text("إنشاء رابط مكالمة", fontWeight = FontWeight.SemiBold) },
                supportingContent = { Text(lastCallLink.ifEmpty { "شارك رابط مكالمة WebRTC صوتية أو فيديو" }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingContent = {
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                trailingContent = {
                    if (lastCallLink.isNotBlank()) {
                        IconButton(onClick = { clipboard.setText(AnnotatedString(lastCallLink)) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "نسخ الرابط", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                modifier = Modifier.clickable { onCreateLink("video") }
            )

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WifiCalling3, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            livekitConfigured -> "محرك WebRTC P2P + LiveKit SFU جاهز للمكالمات الصوتية والفيديو"
                            webrtcSignaling -> "مكالمات WebRTC المباشرة مفعّلة بالكامل للصوت والفيديو"
                            else -> "جارٍ تهيئة اتصال المكالمات…"
                        },
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("all" to "الكل", "video" to "فيديو", "audio" to "صوتية", "missed" to "فائتة").forEach { (k, label) ->
                    FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(label) })
                }
            }
            Text("الأخيرة (${filtered.size})", style = MaterialTheme.typography.titleSmall, color = palette.mutedText, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }

        if (filtered.isEmpty()) {
            item {
                Text("لا توجد مكالمات مطابقة بعد.", color = palette.mutedText, modifier = Modifier.padding(20.dp))
            }
        } else {
            items(filtered, key = { it.id }) { c ->
                val isMissed = c.status in listOf("reject", "busy")
                ListItem(
                    headlineContent = { Text(c.callerName, fontWeight = FontWeight.Medium, color = if (isMissed) palette.danger else MaterialTheme.colorScheme.onSurface) },
                    supportingContent = {
                        Text("${if (c.type == "video") "فيديو" else "صوتية"} • ${c.engine.uppercase()} • ${formatClock(c.createdAt)}", color = palette.mutedText)
                    },
                    leadingContent = { EmeraldAvatar(c.callerName, size = 46.dp) },
                    trailingContent = {
                        IconButton(onClick = { onStartCall(c.participantIds, c.type) }) {
                            Icon(if (c.type == "video") Icons.Rounded.Videocam else Icons.Rounded.Call, contentDescription = "إعادة الاتصال", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                )
            }
        }
    }

    if (showNewCall) {
        ModalBottomSheet(onDismissRequest = { showNewCall = false }) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text("بدء مكالمة WebRTC جديدة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(directoryUsers, key = { it.id }) { u ->
                        ListItem(
                            headlineContent = { Text(u.displayName) },
                            leadingContent = { EmeraldAvatar(u.displayName, size = 40.dp) },
                            trailingContent = {
                                Row {
                                    IconButton(onClick = { showNewCall = false; onStartCall(listOf(u.id), "audio") }) {
                                        Icon(Icons.Rounded.Call, contentDescription = "مكالمة صوتية", tint = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(onClick = { showNewCall = false; onStartCall(listOf(u.id), "video") }) {
                                        Icon(Icons.Rounded.Videocam, contentDescription = "مكالمة فيديو", tint = MaterialTheme.colorScheme.primary)
                                    }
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
private fun WebRtcVideoSurface(
    track: VideoTrack,
    eglContext: EglBase.Context,
    mirror: Boolean,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { ctx ->
            SurfaceViewRenderer(ctx).apply {
                init(eglContext, null)
                setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                setMirror(mirror)
                setEnableHardwareScaler(true)
                track.addSink(this)
            }
        },
        update = { view ->
            view.setMirror(mirror)
        },
        onRelease = { view ->
            runCatching { track.removeSink(view) }
            runCatching { view.release() }
        },
        modifier = modifier
    )
}

@Composable
fun ActiveCallOverlay(
    call: CallItem,
    isIncoming: Boolean,
    infoText: String,
    rtcState: WebRtcCallUiState = WebRtcCallUiState(),
    eglContext: EglBase.Context? = null,
    suggestLiveKit: Boolean = false,
    onSwitchToLiveKit: () -> Unit = {},
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onHangup: () -> Unit,
    onToggleMic: () -> Unit = {},
    onToggleCamera: () -> Unit = {},
    onSwitchCamera: () -> Unit = {},
    onToggleSpeaker: () -> Unit = {}
) {
    val pulse = rememberInfiniteTransition(label = "callPulse")
    val ringScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "ringScale"
    )
    val durationText = remember(rtcState.callDurationSec) {
        val m = rtcState.callDurationSec / 60
        val s = rtcState.callDurationSec % 60
        "%02d:%02d".format(m, s)
    }
    val participantCount = (rtcState.remotePeers.size + 1).coerceAtLeast(1)
    val videoPeers = remember(rtcState.remotePeers) {
        rtcState.remotePeers.values.filter { it.videoTrack != null }
    }
    val engineBadge = if (rtcState.isLiveKitActive || call.engine == "livekit") "LiveKit SFU" else "WebRTC Mesh"
    val statusText = when {
        isIncoming -> if (call.type == "video") "مكالمة فيديو واردة…" else "مكالمة صوتية واردة…"
        rtcState.connectionState == WebRtcConnState.CONNECTED -> "متصل • $durationText"
        rtcState.connectionState == WebRtcConnState.RECONNECTING -> "جارٍ إعادة الاتصال…"
        rtcState.connectionState == WebRtcConnState.RINGING -> "جارٍ الرنين…"
        rtcState.connectionState == WebRtcConnState.FAILED -> rtcState.errorMessage ?: "تعذّر الاتصال"
        else -> infoText.ifEmpty { "$engineBadge • جارٍ الاتصال…" }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B141A))
    ) {
        when {
            !isIncoming && videoPeers.size > 1 && eglContext != null -> {
                // Multi-peer WebRTC Mesh 2-column grid
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 68.dp, bottom = 112.dp, start = 8.dp, end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val rows = videoPeers.chunked(2)
                    rows.forEach { rowPeers ->
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPeers.forEach { peer ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(0xFF1F2C34))
                                ) {
                                    peer.videoTrack?.let { vt ->
                                        WebRtcVideoSurface(
                                            track = vt,
                                            eglContext = eglContext,
                                            mirror = false,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                                    ) {
                                        Text(
                                            peer.displayName,
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (rowPeers.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            !isIncoming && (videoPeers.size == 1 || rtcState.remoteVideoTrack != null) && eglContext != null -> {
                val track = videoPeers.firstOrNull()?.videoTrack ?: rtcState.remoteVideoTrack!!
                WebRtcVideoSurface(
                    track = track,
                    eglContext = eglContext,
                    mirror = false,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent, Color.Black.copy(alpha = 0.55f))))
                )
            }
            else -> {
                // Audio / Ringing calm view
                Column(modifier = Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(134.dp)
                                .scale(if (rtcState.connectionState == WebRtcConnState.CONNECTED) 1f else ringScale)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                        )
                        EmeraldAvatar(call.callerName, size = 108.dp)
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(call.callerName, color = Color.White, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(statusText, color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center)
                    if (!isIncoming && rtcState.remotePeers.size > 1) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            rtcState.remotePeers.values.take(4).forEach { p ->
                                Surface(color = Color(0xFF1F2C34), shape = RoundedCornerShape(14.dp)) {
                                    Text(
                                        p.displayName,
                                        color = Color.White.copy(alpha = 0.9f),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top engine badge + status pill
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(color = Color(0xFF1F2C34).copy(alpha = 0.88f), shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (rtcState.connectionState == WebRtcConnState.CONNECTED) Color(0xFF21C063) else Color(0xFFFBBF24))
                    )
                    Text(
                        "$engineBadge • $participantCount مشارك",
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!isIncoming) {
                        Text(durationText, color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (!isIncoming && suggestLiveKit && !rtcState.isLiveKitActive) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.clickable { onSwitchToLiveKit() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Hub, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        Text(
                            "ترقية المكالمة إلى LiveKit SFU",
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Local Camera PiP preview
        if (!isIncoming && rtcState.cameraEnabled && rtcState.localVideoTrack != null && eglContext != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 68.dp, end = 14.dp)
                    .size(width = 104.dp, height = 146.dp)
                    .border(1.5.dp, Color(0xFF21C063), RoundedCornerShape(16.dp))
            ) {
                WebRtcVideoSurface(
                    track = rtcState.localVideoTrack,
                    eglContext = eglContext,
                    mirror = rtcState.isFrontCamera,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Controls
        Surface(
            color = if (isIncoming) Color.Transparent else Color(0xFF1F2C34).copy(alpha = 0.92f),
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(if (isIncoming) 56.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isIncoming) {
                    FloatingActionButton(onClick = onDecline, containerColor = Color(0xFFEF4444), shape = CircleShape) {
                        Icon(Icons.Rounded.CallEnd, contentDescription = "رفض", tint = Color.White)
                    }
                    FloatingActionButton(onClick = onAccept, containerColor = Color(0xFF21C063), shape = CircleShape) {
                        Icon(if (call.type == "video") Icons.Rounded.Videocam else Icons.Rounded.Call, contentDescription = "قبول", tint = Color.White)
                    }
                } else {
                    FilledTonalIconButton(onClick = onToggleMic, modifier = Modifier.size(48.dp)) {
                        Icon(if (rtcState.micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff, contentDescription = "الميكروفون")
                    }
                    FilledTonalIconButton(onClick = onToggleCamera, modifier = Modifier.size(48.dp)) {
                        Icon(if (rtcState.cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff, contentDescription = "الكاميرا")
                    }
                    if (rtcState.cameraEnabled) {
                        FilledTonalIconButton(onClick = onSwitchCamera, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Rounded.Cameraswitch, contentDescription = "تبديل الكاميرا")
                        }
                    }
                    FilledTonalIconButton(onClick = onToggleSpeaker, modifier = Modifier.size(48.dp)) {
                        Icon(if (rtcState.speakerEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.Hearing, contentDescription = "مكبر الصوت")
                    }
                    FloatingActionButton(onClick = onHangup, containerColor = Color(0xFFEF4444), shape = CircleShape, modifier = Modifier.size(50.dp)) {
                        Icon(Icons.Rounded.CallEnd, contentDescription = "إنهاء المكالمة", tint = Color.White)
                    }
                }
            }
        }
    }
}
