package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.ChannelStats
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.WhatsAppSectionGap
import com.example.ui.components.formatTimestamp
import com.example.ui.components.parseHexColor
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DarkChatThemeDefaults
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import com.example.ui.components.WhatsAppBubbleShape
import kotlinx.coroutines.launch
import kotlin.math.max

@Composable
fun UpdatesTab(
    statusesState: UiState<List<StatusUpdate>>,
    channelsState: UiState<List<Channel>>,
    selectedChannelId: String?,
    channelPostsState: UiState<List<ChannelPost>>,
    currentUserId: String,
    onAddStatus: () -> Unit,
    onCreateChannel: () -> Unit = {},
    onViewStatus: (StatusUpdate, Boolean) -> Unit,
    onDeleteStatus: (String) -> Unit,
    onOpenChannel: (String?) -> Unit,
    onToggleFollow: (Channel) -> Unit,
    onPublishPost: (String, String) -> Unit,
    onReactPost: (String, String) -> Unit,
    onDeletePost: (String, String) -> Unit,
    onReportChannel: (Channel) -> Unit,
    onLoadChannelStats: suspend (String) -> Result<ChannelStats> = { Result.failure(Exception("Unavailable")) },
    onTogglePinPost: (channelId: String, postId: String, pinned: Boolean) -> Unit = { _, _, _ -> }
) {
    val strings = LocalStrings.current
    val extras = DarkChatThemeDefaults.colors
    val statuses = (statusesState as? UiState.Success)?.data ?: emptyList()
    var viewingStatusIndex by remember { mutableIntStateOf(-1) }
    var channelSearch by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }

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
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        // Official WhatsApp 2025 vertical Status preview cards
        item(key = "status_section") {
            Text(
                text = strings.statusesTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "my_status_tile") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .width(92.dp)
                            .height(136.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onAddStatus() }
                            .testTag("add_status_tile")
                    ) {
                        Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            Box(modifier = Modifier.align(Alignment.TopStart)) {
                                InitialsAvatar(
                                    name = strings.addStatus,
                                    colorHex = "#1F2C33",
                                    size = 42.dp,
                                    showAddBadge = true
                                )
                            }
                            Text(
                                text = if (strings.filterAll == "الكل") "إضافة حالة" else "Add status",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
                        }
                    }
                }
                items(statuses.indices.toList(), key = { statuses[it].id }) { idx ->
                    val status = statuses[idx]
                    val isViewed = status.authorUid == currentUserId || currentUserId in status.viewerUids
                    val bgBase = parseHexColor(status.bgColorHex, Color(0xFF134D37))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = bgBase,
                        border = BorderStroke(
                            width = if (isViewed) 1.dp else 2.dp,
                            color = if (isViewed) extras.viewedRing.copy(alpha = 0.6f) else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .width(92.dp)
                            .height(136.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                viewingStatusIndex = idx
                                onViewStatus(status, false)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(bgBase.copy(alpha = 0.9f), Color(0xAA0B1014))
                                    )
                                )
                                .padding(8.dp)
                        ) {
                            InitialsAvatar(
                                name = status.authorName,
                                colorHex = status.bgColorHex,
                                size = 34.dp,
                                ringColor = if (isViewed) extras.viewedRing else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.align(Alignment.TopStart)
                            )
                            Text(
                                text = status.caption,
                                color = Color.White.copy(alpha = 0.9f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            Text(
                                text = status.authorName,
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.align(Alignment.BottomStart)
                            )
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
            WhatsAppSectionGap()
        }

        // Official WhatsApp Channels section header + Create button + sleek search pill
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
                    Text(if (strings.filterAll == "الكل") "إنشاء" else "Create", fontWeight = FontWeight.SemiBold)
                }
            }
            if (allChannels.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extras.searchPill,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .height(42.dp)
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
                                .padding(horizontal = 16.dp, vertical = 12.dp)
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
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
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

    // Full-screen immersive official WhatsApp-style Status Viewer Dialog with auto-advance & emoji reactions
    if (viewingStatusIndex in statuses.indices) {
        val status = statuses[viewingStatusIndex]
        val hoursLeft = if (status.expiresAtMillis > 0L) {
            max(1L, ((status.expiresAtMillis - System.currentTimeMillis()) / 3_600_000L))
        } else 24L
        val bgBase = parseHexColor(status.bgColorHex, Color(0xFF134D37))
        var isPaused by remember(viewingStatusIndex) { mutableStateOf(false) }
        val progress = remember(viewingStatusIndex) { Animatable(0f) }

        LaunchedEffect(viewingStatusIndex, isPaused) {
            if (!isPaused) {
                val remaining = ((1f - progress.value) * 5500f).toInt().coerceAtLeast(100)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = remaining, easing = LinearEasing)
                )
                if (viewingStatusIndex < statuses.lastIndex) {
                    viewingStatusIndex += 1
                    onViewStatus(statuses[viewingStatusIndex], false)
                } else {
                    viewingStatusIndex = -1
                }
            }
        }

        Dialog(
            onDismissRequest = { viewingStatusIndex = -1 },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                bgBase.copy(alpha = 0.96f),
                                bgBase,
                                Color(0xFF0B1014)
                            )
                        )
                    )
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // Top animated segmented progress bar strip + author header
                Column(
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        statuses.indices.forEach { i ->
                            val fillFraction = when {
                                i < viewingStatusIndex -> 1f
                                i == viewingStatusIndex -> progress.value
                                else -> 0f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.3f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fillFraction)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewingStatusIndex = -1 }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close, tint = Color.White)
                        }
                        InitialsAvatar(name = status.authorName, colorHex = status.bgColorHex, size = 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(status.authorName, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${formatTimestamp(status.createdAt)} • ${hoursLeft}h ${strings.statusExpiresIn}",
                                color = Color.White.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        IconButton(onClick = { isPaused = !isPaused }) {
                            Icon(
                                imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (isPaused) "Resume" else "Pause",
                                tint = Color.White
                            )
                        }
                        if (status.authorUid == currentUserId) {
                            IconButton(onClick = {
                                onDeleteStatus(status.id)
                                viewingStatusIndex = -1
                            }) {
                                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = Color.White)
                            }
                        }
                    }
                }

                // Centered Status Caption
                Text(
                    text = status.caption,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                )

                // Navigation arrows for multi-status browsing
                if (statuses.size > 1) {
                    IconButton(
                        onClick = {
                            if (viewingStatusIndex > 0) {
                                viewingStatusIndex -= 1
                                onViewStatus(statuses[viewingStatusIndex], false)
                            }
                        },
                        enabled = viewingStatusIndex > 0,
                        modifier = Modifier.align(Alignment.CenterStart)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.NavigateBefore,
                            contentDescription = "Previous",
                            tint = Color.White.copy(alpha = if (viewingStatusIndex > 0) 0.9f else 0.25f),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (viewingStatusIndex < statuses.lastIndex) {
                                viewingStatusIndex += 1
                                onViewStatus(statuses[viewingStatusIndex], false)
                            }
                        },
                        enabled = viewingStatusIndex < statuses.lastIndex,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.NavigateNext,
                            contentDescription = "Next",
                            tint = Color.White.copy(alpha = if (viewingStatusIndex < statuses.lastIndex) 0.9f else 0.25f),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                // Bottom quick emoji reactions + views dock
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("😂", "😮", "😍", "👏", "🔥", "❤️").forEach { emoji ->
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.42f),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { onViewStatus(status, true) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(emoji, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.48f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Outlined.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(status.viewerUids.size.toString(), color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color(0xFFFF6B81), modifier = Modifier.size(18.dp))
                                Text(status.reactionCount.toString(), color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(onClick = { onViewStatus(status, true) }) {
                                Icon(Icons.Outlined.FavoriteBorder, contentDescription = "React", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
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
                                    .onFailure { statsError = it.localizedMessage }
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
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                                    Text(post.reactionCount.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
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
            title = { Text(if (isAr) "إحصاءات القناة (بدون بيانات المتابعين)" else "Channel Stats (Aggregate Only)") },
            text = {
                val st = stats
                when {
                    statsError != null -> Text(statsError.orEmpty(), color = MaterialTheme.colorScheme.error)
                    st == null -> Text(if (isAr) "جاري التحميل..." else "Loading...")
                    else -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
