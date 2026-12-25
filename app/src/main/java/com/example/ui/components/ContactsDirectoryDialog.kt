package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PublicProfile

@Composable
fun ContactsDirectoryDialog(
    directory: List<PublicProfile>,
    favoriteUids: Set<String>,
    isAr: Boolean,
    onToggleFavorite: (String) -> Unit,
    onStartChat: (PublicProfile) -> Unit,
    onStartVoiceCall: (PublicProfile) -> Unit,
    onStartVideoCall: (PublicProfile) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }

    val filtered by remember(directory, favoriteUids, query, onlyFavorites) {
        derivedStateOf {
            val q = query.trim().lowercase()
            directory
                .filter { p ->
                    val matchFav = !onlyFavorites || p.userId in favoriteUids
                    val matchQ = q.isEmpty() ||
                        p.displayName.lowercase().contains(q) ||
                        p.username.lowercase().contains(q) ||
                        p.bio.lowercase().contains(q)
                    matchFav && matchQ
                }
                .sortedWith(
                    compareByDescending<PublicProfile> { it.userId in favoriteUids }
                        .thenByDescending { it.onlineState.equals("online", ignoreCase = true) }
                        .thenBy { it.displayName.lowercase() }
                )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Contacts, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = if (isAr) "جهات الاتصال (${directory.size})" else "Contacts (${directory.size})",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text(if (isAr) "ابحث بالاسم أو @اسم_المستخدم" else "Search name or @username") },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().testTag("contacts_search_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !onlyFavorites,
                        onClick = { onlyFavorites = false },
                        label = { Text(if (isAr) "الكل (${directory.size})" else "All (${directory.size})") },
                        shape = RoundedCornerShape(999.dp)
                    )
                    FilterChip(
                        selected = onlyFavorites,
                        onClick = { onlyFavorites = true },
                        label = { Text(if (isAr) "المفضلة (${favoriteUids.size})" else "Favorites (${favoriteUids.size})") },
                        shape = RoundedCornerShape(999.dp)
                    )
                }
                if (filtered.isEmpty()) {
                    Text(
                        text = if (isAr) "لا توجد جهات اتصال مطابقة." else "No matching contacts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(filtered, key = { it.userId }) { person ->
                            val isFav = person.userId in favoriteUids
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onStartChat(person)
                                        onDismiss()
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InitialsAvatar(
                                    name = person.displayName,
                                    colorHex = person.avatarColorHex,
                                    size = 44.dp,
                                    onlineDot = person.onlineState.equals("online", ignoreCase = true)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = person.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (person.username.isNotBlank()) "@${person.username}" else person.bio.ifBlank { if (isAr) "متاح" else "Available" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onToggleFavorite(person.userId) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                        contentDescription = if (isAr) "مفضلة" else "Favorite",
                                        tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                IconButton(onClick = {
                                    onStartVoiceCall(person)
                                    onDismiss()
                                }) {
                                    Icon(Icons.Outlined.Call, contentDescription = if (isAr) "اتصال صوتي" else "Voice call", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = {
                                    onStartVideoCall(person)
                                    onDismiss()
                                }) {
                                    Icon(Icons.Outlined.Videocam, contentDescription = if (isAr) "مكالمة فيديو" else "Video call", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = {
                                    onStartChat(person)
                                    onDismiss()
                                }) {
                                    Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = if (isAr) "محادثة" else "Chat", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                                }
                            }
                            WhatsAppHairlineDivider(startIndent = 54.dp)
                        }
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
