package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.LoadingStatePanel
import com.example.ui.components.formatTimestamp
import com.example.ui.components.parseHexColor
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.DarkChatThemeDefaults

@Composable
fun UpdatesTab(
    statusesState: UiState<List<StatusUpdate>>,
    channelsState: UiState<List<Channel>>,
    selectedChannelId: String?,
    channelPostsState: UiState<List<ChannelPost>>,
    currentUserId: String,
    onAddStatus: () -> Unit,
    onViewStatus: (StatusUpdate, Boolean) -> Unit,
    onDeleteStatus: (String) -> Unit,
    onOpenChannel: (String?) -> Unit,
    onToggleFollow: (Channel) -> Unit,
    onPublishPost: (String, String) -> Unit,
    onReactPost: (String, String) -> Unit,
    onReportChannel: (Channel) -> Unit
) {
    val strings = LocalStrings.current
    var viewingStatus by remember { mutableStateOf<StatusUpdate?>(null) }

    val selectedChannel = (channelsState as? UiState.Success)?.data?.firstOrNull { it.id == selectedChannelId }
    if (selectedChannel != null) {
        ChannelDetailView(
            channel = selectedChannel,
            postsState = channelPostsState,
            currentUserId = currentUserId,
            onBack = { onOpenChannel(null) },
            onToggleFollow = { onToggleFollow(selectedChannel) },
            onPublishPost = { body -> onPublishPost(selectedChannel.id, body) },
            onReactPost = { postId -> onReactPost(selectedChannel.id, postId) },
            onReport = { onReportChannel(selectedChannel) }
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        item {
            Text(
                text = strings.statusesTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable { onAddStatus() }
                            .testTag("add_status_tile")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier.size(62.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = strings.addStatus, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(strings.addStatus, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                val statuses = (statusesState as? UiState.Success)?.data ?: emptyList()
                items(statuses, key = { it.id }) { status ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable {
                                viewingStatus = status
                                onViewStatus(status, false)
                            }
                    ) {
                        InitialsAvatar(
                            name = status.authorName,
                            colorHex = status.bgColorHex,
                            size = 62.dp,
                            ringColor = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = status.authorName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Text(
                text = strings.channelsTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        when (channelsState) {
            is UiState.Loading -> item { LoadingStatePanel() }
            is UiState.Error -> item {
                Text(channelsState.message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
            }
            is UiState.Success -> {
                if (channelsState.data.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = strings.channelsTitle,
                            subtitle = strings.noChannels,
                            icon = Icons.Outlined.Campaign
                        )
                    }
                } else {
                    items(channelsState.data, key = { it.id }) { channel ->
                        val isFollowing = currentUserId in channel.followerUids
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clickable { onOpenChannel(channel.id) }
                                .testTag("channel_card_${channel.id}"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InitialsAvatar(name = channel.name, colorHex = channel.avatarColorHex, size = 48.dp)
                                Spacer(Modifier.width(12.dp))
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
                                                tint = DarkChatThemeDefaults.colors.verifiedBadge,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${channel.followerCount} ${strings.followersLabel} • ${channel.category}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (channel.description.isNotBlank()) {
                                        Text(
                                            text = channel.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                if (isFollowing) {
                                    OutlinedButton(onClick = { onToggleFollow(channel) }, shape = RoundedCornerShape(12.dp)) {
                                        Text(strings.following, style = MaterialTheme.typography.labelSmall)
                                    }
                                } else {
                                    Button(onClick = { onToggleFollow(channel) }, shape = RoundedCornerShape(12.dp)) {
                                        Text(strings.follow, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    viewingStatus?.let { status ->
        AlertDialog(
            onDismissRequest = { viewingStatus = null },
            containerColor = parseHexColor(status.bgColorHex, Color(0xFF0B3F36)),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(status.authorName, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(formatTimestamp(status.createdAt), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelSmall)
                }
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = status.caption,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.Visibility, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                            Text(status.viewerUids.size.toString(), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color(0xFFFF6B81), modifier = Modifier.size(16.dp))
                            Text(status.reactionCount.toString(), color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onViewStatus(status, true)
                    viewingStatus = null
                }) {
                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = Color.White)
                }
            },
            dismissButton = {
                Row {
                    if (status.authorUid == currentUserId) {
                        IconButton(onClick = {
                            onDeleteStatus(status.id)
                            viewingStatus = null
                        }) {
                            Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = Color.White)
                        }
                    }
                    TextButton(onClick = { viewingStatus = null }) {
                        Text(strings.close, color = Color.White)
                    }
                }
            }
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
    onReport: () -> Unit
) {
    val strings = LocalStrings.current
    val isChannelAdmin = currentUserId in channel.adminUids
    val isFollowing = currentUserId in channel.followerUids
    var newPostText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.close)
                }
                InitialsAvatar(name = channel.name, colorHex = channel.avatarColorHex, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(channel.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (channel.verifiedFlag) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text("${channel.followerCount} ${strings.followersLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onReport) {
                    Icon(Icons.Outlined.Flag, contentDescription = strings.report)
                }
                TextButton(onClick = onToggleFollow) {
                    Text(if (isFollowing) strings.following else strings.follow)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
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
                        items(postsState.data, key = { it.id }) { post ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(post.body, style = MaterialTheme.typography.bodyLarge)
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(formatTimestamp(post.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onReactPost(post.id) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                                Text(post.reactionCount.toString(), style = MaterialTheme.typography.labelSmall)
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
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newPostText,
                        onValueChange = { newPostText = it },
                        placeholder = { Text(strings.postHint) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        maxLines = 3
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = {
                        if (newPostText.isNotBlank()) {
                            onPublishPost(newPostText.trim())
                            newPostText = ""
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = strings.publishPost, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
