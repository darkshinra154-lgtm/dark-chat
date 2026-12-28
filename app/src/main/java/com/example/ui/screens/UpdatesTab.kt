package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.ChannelStats
import com.example.data.PublicProfile
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.StatusTemplatesDialog
import com.example.ui.components.WhatsAppBubbleShape
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.WhatsAppSectionGap
import com.example.ui.components.formatTimestamp
import com.example.ui.components.parseHexColor
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DarkChatThemeDefaults
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UpdatesTab(
    statusesState: UiState<List<StatusUpdate>>,
    channelsState: UiState<List<Channel>>,
    selectedChannelId: String?,
    channelPostsState: UiState<List<ChannelPost>>,
    currentUserId: String,
    directory: List<PublicProfile> = emptyList(),
    onAddStatus: () -> Unit,
    onCreateChannel: () -> Unit = {},
    onViewStatus: (StatusUpdate, Boolean) -> Unit,
    onDeleteStatus: (String) -> Unit,
    onReplyToStatus: ((StatusUpdate, String) -> Unit)? = null,
    onOpenChannel: (String?) -> Unit,
    onToggleFollow: (Channel) -> Unit,
    onPublishPost: (String, String) -> Unit,
    onReactPost: (String, String) -> Unit,
    onDeletePost: (String, String) -> Unit,
    onReportChannel: (Channel) -> Unit,
    onLoadChannelStats: suspend (String) -> Result<ChannelStats> = { Result.failure(Exception("Unavailable")) },
    onTogglePinPost: (channelId: String, postId: String, pinned: Boolean) -> Unit = { _, _, _ -> },
    onOpenStatusViewer: ((List<StatusUpdate>, Int) -> Unit)? = null,
    statusPrivacyLabel: String = "",
    onOpenStatusPrivacy: () -> Unit = {},
    mutedStatusUids: Set<String> = emptySet(),
    onToggleMuteStatusUid: (String) -> Unit = {}
) {
    val strings = LocalStrings.current
    val extras = DarkChatThemeDefaults.colors
    val isAr = strings.filterAll == "الكل"
    val rawStatuses = (statusesState as? UiState.Success)?.data ?: emptyList()

    // Order unviewed statuses first, separating muted authors cleanly
    val activeStatuses by remember(rawStatuses, currentUserId, mutedStatusUids) {
        derivedStateOf {
            rawStatuses.filter { it.authorUid == currentUserId || it.authorUid !in mutedStatusUids }
                .sortedWith(
                    compareByDescending<StatusUpdate> { it.authorUid != currentUserId && currentUserId !in it.viewerUids }
                        .thenByDescending { it.authorUid == currentUserId }
                )
        }
    }
    val mutedStatuses by remember(rawStatuses, currentUserId, mutedStatusUids) {
        derivedStateOf {
            rawStatuses.filter { it.authorUid != currentUserId && it.authorUid in mutedStatusUids }
        }
    }
    val statuses = activeStatuses
    val myLatestStatus = remember(rawStatuses, currentUserId) {
        rawStatuses.firstOrNull { it.authorUid == currentUserId }
    }

    var viewingStatusIndex by remember { mutableIntStateOf(-1) }
    var channelSearch by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showMutedStatuses by remember { mutableStateOf(false) }

    val selectedChannel = (channelsState as? UiState.Success)?.data?.firstOrNull { it.id == selectedChannelId }
    if (selectedChannel != null) {
        BackHandler { onOpenChannel(null) }
        ChannelDetailView(
            channel = selectedChannel,
            postsState = channelPostsState,
            currentUserId = currentUserId,
            onBack = { onOpenChannel(null) },
            onToggleFollow = { onToggleFollow(selectedChannel) },
            onPublishPost = { body -> onPublishPost(selectedChannel.id, body) },
            onReactPost = { postId -> onReactPost(selectedChannel.id, postId) },
            onDeletePost = { postId -> onDeletePost(selectedChannel.id, postId) },
            onTogglePinPost = { postId, pinned -> onTogglePinPost(selectedChannel.id, postId, pinned) },
            onLoadStats = { onLoadChannelStats(selectedChannel.id) },
            onReport = { onReportChannel(selectedChannel) }
        )
        return
    }

    val allChannels = (channelsState as? UiState.Success)?.data ?: emptyList()
    val categories by remember(allChannels) {
        derivedStateOf {
            listOf("ALL") + allChannels.map { it.category.ifBlank { "General" } }.distinct().sorted()
        }
    }
    val filteredChannels by remember(allChannels, channelSearch, selectedCategory) {
        derivedStateOf {
            val q = channelSearch.trim().lowercase()
            allChannels.filter { ch ->
                val matchesCat = selectedCategory == "ALL" || ch.category.equals(selectedCategory, ignoreCase = true)
                val matchesQ = q.isEmpty() || ch.name.lowercase().contains(q) || ch.description.lowercase().contains(q)
                matchesCat && matchesQ
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp)
    ) {
        item(key = "status_section") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.statusesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { showTemplatesDialog = true }
                            .testTag("updates_status_templates_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                            Text(
                                text = if (isAr) "قوالب" else "Templates",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { onOpenStatusPrivacy() }
                            .testTag("updates_status_privacy_chip")
                    ) {
                        Text(
                            text = statusPrivacyLabel.ifBlank { if (isAr) "الخصوصية" else "Privacy" },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    if (rawStatuses.isNotEmpty()) {
                        val unviewed = rawStatuses.count { it.authorUid != currentUserId && currentUserId !in it.viewerUids }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (unviewed > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = if (unviewed > 0) {
                                    if (isAr) "$unviewed جديدة" else "$unviewed new"
                                } else {
                                    "${rawStatuses.size}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (unviewed > 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // My Status / Add Status Tile
                item(key = "my_status_tile") {
                    val myBg = myLatestStatus?.let { parseHexColor(it.bgColorHex, Color(0xFF0B3F36)) }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = myBg ?: MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            if (myLatestStatus != null) 2.dp else 0.7.dp,
                            if (myLatestStatus != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .width(102.dp)
                            .height(152.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (myLatestStatus != null) {
                                    val idx = statuses.indexOfFirst { it.id == myLatestStatus.id }
                                    if (idx >= 0) {
                                        if (onOpenStatusViewer != null) onOpenStatusViewer(statuses, idx)
                                        else viewingStatusIndex = idx
                                    } else onAddStatus()
                                } else {
                                    onAddStatus()
                                }
                            }
                            .testTag("add_status_tile")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    if (myBg != null) {
                                        Brush.verticalGradient(listOf(myBg.copy(alpha = 0.88f), Color(0xCC070B0E)))
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                                MaterialTheme.colorScheme.surfaceContainer
                                            )
                                        )
                                    }
                                )
                                .padding(10.dp)
                        ) {
                            Box(modifier = Modifier.align(Alignment.TopStart)) {
                                InitialsAvatar(
                                    name = if (isAr) "أنا" else "Me",
                                    colorHex = myLatestStatus?.bgColorHex ?: "#1F2C33",
                                    size = 44.dp,
                                    showAddBadge = myLatestStatus == null
                                )
                            }
                            if (myLatestStatus != null) {
                                Text(
                                    text = myLatestStatus.caption,
                                    color = Color.White.copy(alpha = 0.92f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                            Row(
                                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (myLatestStatus != null) {
                                        if (isAr) "حالتي" else "My status"
                                    } else {
                                        if (isAr) "إضافة حالة" else "Add status"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (myLatestStatus != null) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Other Status Cards
                items(statuses.indices.toList(), key = { statuses[it].id }) { idx ->
                    val status = statuses[idx]
                    if (status.authorUid == currentUserId && status.id == myLatestStatus?.id) return@items
                    val isViewed = status.authorUid == currentUserId || currentUserId in status.viewerUids
                    val bgBase = parseHexColor(status.bgColorHex, Color(0xFF134D37))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = bgBase,
                        modifier = Modifier
                            .width(102.dp)
                            .height(152.dp)
                            .border(
                                width = if (isViewed) 1.dp else 2.dp,
                                brush = if (isViewed) {
                                    Brush.linearGradient(listOf(extras.viewedRing.copy(alpha = 0.5f), extras.viewedRing.copy(alpha = 0.5f)))
                                } else {
                                    Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary))
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = {
                                    if (onOpenStatusViewer != null) onOpenStatusViewer(statuses, idx)
                                    else viewingStatusIndex = idx
                                    onViewStatus(status, false)
                                },
                                onLongClick = {
                                    if (status.authorUid != currentUserId) {
                                        onToggleMuteStatusUid(status.authorUid)
                                    }
                                }
                            )
                            .testTag("status_card_${status.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(bgBase.copy(alpha = 0.88f), Color(0xC0060A0D))
                                    )
                                )
                                .padding(10.dp)
                        ) {
                            InitialsAvatar(
                                name = status.authorName,
                                colorHex = status.bgColorHex,
                                size = 38.dp,
                                ringColor = if (isViewed) extras.viewedRing else Color(0xFF25D366),
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                            Text(
                                text = status.caption,
                                color = Color.White.copy(alpha = 0.94f),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            Text(
                                text = if (status.authorUid == currentUserId) (if (isAr) "حالتي" else "Me") else status.authorName,
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }
                    }
                }
            }

            if (mutedStatuses.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showMutedStatuses = !showMutedStatuses }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.NotificationsOff, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isAr) "التحديثات المكتومة (${mutedStatuses.size})" else "Muted updates (${mutedStatuses.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (showMutedStatuses) (if (isAr) "إخفاء" else "Hide") else (if (isAr) "عرض" else "Show"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (showMutedStatuses) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        mutedStatuses.forEach { ms ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (onOpenStatusViewer != null) onOpenStatusViewer(mutedStatuses, mutedStatuses.indexOf(ms))
                                        onViewStatus(ms, false)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                InitialsAvatar(name = ms.authorName, colorHex = ms.bgColorHex, size = 34.dp)
                                Text(ms.authorName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onToggleMuteStatusUid(ms.authorUid) }) {
                                    Text(if (isAr) "إلغاء الكتم" else "Unmute")
                                }
                            }
                        }
                    }
                }
            }
            if ((statusesState as? UiState.Success)?.data?.isEmpty() == true) {
                Text(
                    text = strings.noStatuses,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            } else {
                Spacer(Modifier.height(14.dp))
            }
            if (showTemplatesDialog) {
                StatusTemplatesDialog(
                    isAr = isAr,
                    onDismiss = { showTemplatesDialog = false }
                )
            }
            WhatsAppSectionGap()
        }

        // Channels Header
        item(key = "channels_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.channelsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Text(
                            text = "${allChannels.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                TextButton(
                    onClick = onCreateChannel,
                    modifier = Modifier.testTag("create_channel_inline_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "إنشاء" else "Create", fontWeight = FontWeight.SemiBold)
                }
            }
            if (allChannels.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extras.searchPill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (channelSearch.isEmpty()) {
                                Text(strings.searchPlaceholder, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            BasicTextField(
                                value = channelSearch,
                                onValueChange = { channelSearch = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth().testTag("channels_search_input")
                            )
                        }
                        if (channelSearch.isNotEmpty()) {
                            IconButton(onClick = { channelSearch = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = strings.close, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(if (cat == "ALL") strings.filterAll else cat) },
                            shape = RoundedCornerShape(999.dp),
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = extras.searchPill,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }
        }

        when (channelsState) {
            is UiState.Loading -> item { LoadingStatePanel() }
            is UiState.Error -> item {
                Text(channelsState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            }
            is UiState.Success -> {
                if (filteredChannels.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = strings.channelsTitle,
                            subtitle = strings.noChannels,
                            icon = Icons.Outlined.Campaign
                        )
                    }
                } else {
                    items(filteredChannels, key = { it.id }) { channel ->
                        val isFollowing = currentUserId in channel.followerUids
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChannel(channel.id) }
                                .padding(horizontal = 16.dp, vertical = 11.dp)
                                .testTag("channel_card_${channel.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InitialsAvatar(name = channel.name, colorHex = channel.avatarColorHex, size = 50.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = channel.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (channel.verifiedFlag) {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = strings.verifiedChannel,
                                            tint = extras.verifiedBadge,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${channel.followerCount} ${strings.followersLabel} • ${channel.category}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (channel.description.isNotBlank()) {
                                    Text(
                                        text = channel.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            if (isFollowing) {
                                OutlinedButton(
                                    onClick = { onToggleFollow(channel) },
                                    shape = RoundedCornerShape(999.dp),
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(strings.following, style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                Button(
                                    onClick = { onToggleFollow(channel) },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                                ) {
                                    Text(strings.follow, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        WhatsAppHairlineDivider(startIndent = 80.dp)
                    }
                }
            }
        }
    }

    if (viewingStatusIndex in statuses.indices) {
        StatusViewerDialog(
            statuses = statuses,
            currentIndex = viewingStatusIndex,
            currentUserId = currentUserId,
            directory = directory,
            onIndexChange = { viewingStatusIndex = it },
            onDismiss = { viewingStatusIndex = -1 },
            onViewStatus = onViewStatus,
            onDeleteStatus = onDeleteStatus,
            onReplyToStatus = onReplyToStatus
        )
    }
}

@Composable
private fun ChannelDetailView(
    channel: Channel,
    postsState: UiState<List<ChannelPost>>,
    currentUserId: String,
    onBack: () -> Unit,
    onToggleFollow: () -> Unit,
    onPublishPost: (String) -> Unit,
    onReactPost: (String) -> Unit,
    onDeletePost: (String) -> Unit,
    onTogglePinPost: (String, Boolean) -> Unit,
    onLoadStats: suspend () -> Result<ChannelStats>,
    onReport: () -> Unit
) {
    val strings = LocalStrings.current
    val extras = DarkChatThemeDefaults.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = strings.filterAll == "الكل"
    val isChannelAdmin = currentUserId in channel.adminUids
    val isFollowing = currentUserId in channel.followerUids
    var newPostText by remember { mutableStateOf("") }
    var showStatsDialog by remember { mutableStateOf(false) }
    var stats by remember { mutableStateOf<ChannelStats?>(null) }
    var statsError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(extras.chatCanvasTop)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                    }
                    InitialsAvatar(name = channel.name, colorHex = channel.avatarColorHex, size = 40.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(channel.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (channel.verifiedFlag) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = extras.verifiedBadge, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text("${channel.followerCount} ${strings.followersLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (isChannelAdmin) {
                        IconButton(onClick = {
                            showStatsDialog = true
                            stats = null
                            statsError = null
                            scope.launch {
                                onLoadStats()
                                    .onSuccess { stats = it }
                                    .onFailure { statsError = com.example.core.friendlyUserErrorMessage(it, isAr) }
                            }
                        }) {
                            Icon(Icons.Outlined.Analytics, contentDescription = if (isAr) "الإحصاءات" else "Stats")
                        }
                    }
                    IconButton(onClick = onReport) {
                        Icon(Icons.Outlined.Flag, contentDescription = strings.report)
                    }
                    TextButton(onClick = onToggleFollow) {
                        Text(if (isFollowing) strings.following else strings.follow)
                    }
                }
                WhatsAppHairlineDivider()
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (postsState) {
                is UiState.Loading -> item { LoadingStatePanel() }
                is UiState.Error -> item { Text(postsState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    if (postsState.data.isEmpty()) {
                        item {
                            EmptyStateCard(title = channel.name, subtitle = channel.description.ifBlank { strings.postHint }, icon = Icons.Outlined.Campaign)
                        }
                    } else {
                        items(postsState.data.sortedByDescending { it.pinnedFlag }, key = { it.id }) { post ->
                            Surface(
                                shape = WhatsAppBubbleShape(isMine = false, showTail = true),
                                color = extras.receivedBubble,
                                shadowElevation = 0.7.dp,
                                border = if (post.pinnedFlag) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)) else null
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                    if (post.pinnedFlag) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Rounded.PushPin, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                            Text(if (isAr) "منشور مثبت" else "Pinned Post", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                    }
                                    Text(post.body, style = MaterialTheme.typography.bodyLarge, color = extras.onReceivedBubble)
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(formatTimestamp(post.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(onClick = {
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, "${channel.name}:\n${post.body}")
                                                }
                                                runCatching { context.startActivity(Intent.createChooser(share, if (isAr) "مشاركة المنشور" else "Share Post")) }
                                            }) {
                                                Icon(
                                                    Icons.Outlined.Share,
                                                    contentDescription = if (isAr) "مشاركة" else "Share",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            if (isChannelAdmin) {
                                                IconButton(onClick = { onTogglePinPost(post.id, !post.pinnedFlag) }) {
                                                    Icon(
                                                        if (post.pinnedFlag) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                                        contentDescription = if (post.pinnedFlag) strings.unpin else strings.pin,
                                                        tint = if (post.pinnedFlag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(onClick = { onDeletePost(post.id) }) {
                                                    Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable { onReactPost(post.id) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                                    Text(post.reactionCount.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isChannelAdmin) {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newPostText,
                        onValueChange = { newPostText = it },
                        placeholder = { Text(strings.postHint) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(999.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = extras.searchPill,
                            focusedContainerColor = extras.searchPill,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        ),
                        maxLines = 3
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(onClick = {
                            if (newPostText.isNotBlank()) {
                                onPublishPost(newPostText.trim())
                                newPostText = ""
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.publishPost, tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showStatsDialog) {
        AlertDialog(
            onDismissRequest = { showStatsDialog = false },
            title = { Text(if (isAr) "إحصاءات القناة" else "Channel Stats", fontWeight = FontWeight.Bold) },
            text = {
                val st = stats
                when {
                    statsError != null -> Text(statsError.orEmpty(), color = MaterialTheme.colorScheme.error)
                    st == null -> Text(if (isAr) "جاري التحميل..." else "Loading...")
                    else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${if (isAr) "المتابعون" else "Followers"}: ${st.followerCount}", style = MaterialTheme.typography.bodyLarge)
                        Text("${if (isAr) "المنشورات" else "Posts"}: ${st.postCount}", style = MaterialTheme.typography.bodyLarge)
                        Text("${if (isAr) "المثبتة" else "Pinned"}: ${st.pinnedPostCount}", style = MaterialTheme.typography.bodyLarge)
                        Text("${if (isAr) "إجمالي التفاعلات" else "Total Reactions"}: ${st.totalReactions}", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStatsDialog = false }) { Text(strings.close) }
            }
        )
    }
}
