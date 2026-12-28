package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.VoiceNotePlayer
import com.example.data.MessageItem
import com.example.ui.theme.LocalChatPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatClock(ts: Long): String {
    if (ts <= 0L) return ""
    return SimpleDateFormat("hh:mm a", Locale("ar")).format(Date(ts))
}

@Composable
fun EmeraldAvatar(
    name: String,
    imageUrl: String = "",
    size: Dp = 48.dp,
    isOnline: Boolean = false,
    hasStatusRing: Boolean = false,
    isGroup: Boolean = false
) {
    val palette = LocalChatPalette.current
    val initial = name.trim().firstOrNull()?.uppercase() ?: "د"
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        val ringModifier = if (hasStatusRing) {
            Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape).padding(3.dp)
        } else Modifier
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(ringModifier)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            if (imageUrl.isNotBlank()) {
                val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_emerald_icon) else null
                AsyncImage(
                    model = imageUrl,
                    contentDescription = name,
                    placeholder = preview,
                    error = preview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isGroup) {
                Icon(Icons.Rounded.Groups, contentDescription = name, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(size * 0.52f))
            } else {
                Text(
                    text = initial,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.38f).sp
                )
            }
        }
        if (isOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(palette.onlineDot)
            )
        }
    }
}

data class NavTabSpec(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0,
    val showDot: Boolean = false
)

@Composable
fun FloatingEmeraldBottomNav(
    tabs: List<NavTabSpec>,
    activeTab: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalChatPalette.current
    Surface(
        color = palette.pillNavBg,
        tonalElevation = 0.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            HorizontalDivider(color = palette.divider, thickness = 0.7.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val selected = tab.id == activeTab
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                        animationSpec = spring(stiffness = 500f),
                        label = "tabBg"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else palette.mutedText,
                        animationSpec = spring(stiffness = 500f),
                        label = "tabTint"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelect(tab.id) }
                            .testTag("nav_tab_${tab.id}")
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(pillBg)
                                .padding(horizontal = 18.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            if (tab.badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 10.dp, y = (-4).dp)
                                        .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (tab.badgeCount > 99) "99+" else tab.badgeCount.toString(),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else if (tab.showDot) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 5.dp, y = (-2).dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else palette.mutedText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubbleCard(
    msg: MessageItem,
    isMine: Boolean,
    isGroup: Boolean,
    myUserId: String,
    absoluteUrl: (String) -> String,
    onLongPress: () -> Unit,
    onReactTap: (String) -> Unit,
    onVotePoll: (pollId: String, optId: String) -> Unit,
    onRsvp: (eventId: String, status: String) -> Unit,
    onViewOnce: () -> Unit
) {
    val palette = LocalChatPalette.current

    // WhatsApp-style centered system notification pill (NEVER a Digital Chat sender bubble!)
    if (msg.type == "system") {
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
            Surface(
                color = palette.systemBubble.copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, palette.divider)
            ) {
                Text(
                    text = msg.text,
                    color = palette.mutedText,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
        return
    }

    // In Arabic RTL: "End" = Left side (sent by me), "Start" = Right side (received from others)
    val alignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp)
    }
    val bubbleColor = when {
        msg.type == "ai" -> palette.aiBubble
        isMine -> palette.outgoingBubble
        else -> palette.incomingBubble
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        // Real Sticker renders TRANSPARENT without bubble background (just like WhatsApp!)
        if (msg.type == "sticker" && msg.mediaUrl.isNotBlank() && !msg.deletedForEveryone) {
            Box(
                modifier = Modifier
                    .combinedClickable(onClick = {}, onLongClick = onLongPress)
                    .padding(4.dp)
            ) {
                val preview = if (LocalInspectionMode.current) painterResource(R.drawable.img_emerald_icon) else null
                AsyncImage(
                    model = absoluteUrl(msg.mediaUrl),
                    contentDescription = msg.text.ifEmpty { "ملصق" },
                    placeholder = preview,
                    error = preview,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(150.dp)
                )
            }
            Text(
                text = formatClock(msg.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = palette.mutedText,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        } else {
            Surface(
                color = bubbleColor,
                shape = bubbleShape,
                tonalElevation = if (isMine) 1.dp else 2.dp,
                border = if (msg.type == "ai") {
                    androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                } else null,
                modifier = Modifier
                    .widthIn(min = 90.dp, max = 305.dp)
                    .combinedClickable(onClick = { if (msg.viewOnce) onViewOnce() }, onLongClick = onLongPress)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    // Sender label inside group or AI card
                    if ((isGroup && !isMine) || msg.type == "ai") {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 2.dp)) {
                            if (msg.type == "ai") {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = msg.senderName,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Forwarded label
                    if (msg.forwarded) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Shortcut, contentDescription = null, tint = palette.mutedText, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("مُعاد توجيهها", color = palette.mutedText, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // Quote Reply preview
                    msg.replyTo?.let { rep ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 5.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = if (palette.isDark) 0.25f else 0.06f))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(28.dp)
                                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(rep.senderName, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Text(rep.text, color = palette.mutedText, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    // Content by message type
                    when {
                        msg.deletedForEveryone -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Block, contentDescription = null, tint = palette.mutedText, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("حُذفت هذه الرسالة", color = palette.mutedText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        msg.viewOnce -> {
                            val opened = myUserId in msg.viewedBy
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                                Icon(
                                    if (opened) Icons.Outlined.VisibilityOff else Icons.Rounded.LooksOne,
                                    contentDescription = null,
                                    tint = if (opened) palette.mutedText else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (opened) "تمت المشاهدة" else "عرض لمرة واحدة • اضغط للفتح",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (opened) palette.mutedText else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        msg.type == "poll" && msg.poll != null -> {
                            val poll = msg.poll
                            val totalVotes = poll.options.sumOf { it.voterIds.size }.coerceAtLeast(1)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Poll, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(poll.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                poll.options.forEach { opt ->
                                    val voted = myUserId in opt.voterIds
                                    val ratio = opt.voterIds.size.toFloat() / totalVotes.toFloat()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.Black.copy(alpha = if (palette.isDark) 0.2f else 0.05f))
                                            .clickable { onVotePoll(poll.id, opt.id) }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(opt.text, style = MaterialTheme.typography.bodyMedium, fontWeight = if (voted) FontWeight.Bold else FontWeight.Normal)
                                            Text("${opt.voterIds.size}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { ratio },
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = palette.divider
                                        )
                                    }
                                }
                            }
                        }
                        msg.type == "event" && msg.event != null -> {
                            val ev = msg.event
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(ev.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                if (ev.location.isNotBlank()) {
                                    Text("📍 ${ev.location}", color = palette.mutedText, style = MaterialTheme.typography.bodySmall)
                                }
                                if (ev.description.isNotBlank()) {
                                    Text(ev.description, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val myRsvp = ev.rsvp[myUserId]
                                    listOf("going" to "سأحضر", "maybe" to "ربما").forEach { (k, label) ->
                                        AssistChip(
                                            onClick = { onRsvp(ev.id, k) },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = if (myRsvp == k) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else Color.Transparent
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        msg.type == "audio" -> {
                            var speed by remember { mutableStateOf("1×") }
                            var isPlaying by remember { mutableStateOf(false) }
                            val durLabel = if (msg.durationSec > 0) "%d:%02d".format(msg.durationSec / 60, msg.durationSec % 60) else "0:05"
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.widthIn(min = 205.dp).padding(vertical = 3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .clickable {
                                            if (msg.mediaUrl.isNotBlank()) {
                                                isPlaying = VoiceNotePlayer.togglePlay(absoluteUrl(msg.mediaUrl)) {
                                                    isPlaying = false
                                                }
                                            } else {
                                                isPlaying = !isPlaying
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "إيقاف" else "تشغيل",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf(10, 18, 12, 22, 16, 20, 11, 21, 14, 17, 9, 15).forEach { h ->
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .height(h.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(
                                                        if (isPlaying) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                                    )
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(durLabel, style = MaterialTheme.typography.labelSmall, color = palette.mutedText)
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = speed,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.Black.copy(alpha = if (palette.isDark) 0.2f else 0.06f))
                                        .clickable {
                                            speed = when (speed) {
                                                "1×" -> "1.5×"
                                                "1.5×" -> "2×"
                                                else -> "1×"
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                        msg.type == "product" -> {
                            Surface(
                                color = Color.Black.copy(alpha = if (palette.isDark) 0.2f else 0.04f),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("بطاقة منتج", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isMine) palette.outgoingBubbleText else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        msg.type == "video_note" -> {
                            Box(
                                modifier = Modifier
                                    .size(140.dp)
                                    .clip(CircleShape)
                                    .border(3.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Videocam, contentDescription = "فيديو دائري", tint = Color.White, modifier = Modifier.size(38.dp))
                            }
                        }
                        msg.type == "document" -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    msg.mediaName.ifEmpty { msg.text.ifEmpty { "مستند" } },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) palette.outgoingBubbleText else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        else -> {
                            Text(
                                text = msg.text.ifEmpty { msg.caption },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isMine && msg.type != "ai") palette.outgoingBubbleText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Footer metadata row (tags, edited, time, ticks)
                    Spacer(Modifier.height(3.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (msg.pinned) Icon(Icons.Rounded.PushPin, contentDescription = null, tint = palette.mutedText, modifier = Modifier.size(11.dp))
                        if (msg.kept) Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = palette.mutedText, modifier = Modifier.size(11.dp))
                        if (myUserId in msg.starredBy) Icon(Icons.Rounded.Star, contentDescription = null, tint = palette.warning, modifier = Modifier.size(11.dp))
                        if (msg.edited) Text("تم التعديل", color = palette.mutedText, style = MaterialTheme.typography.labelSmall)
                        Text(formatClock(msg.createdAt), color = palette.mutedText, style = MaterialTheme.typography.labelSmall)
                        if (isMine && !msg.deletedForEveryone) {
                            val read = msg.status == "read" || msg.readBy.size > 1
                            val delivered = msg.status == "delivered" || msg.deliveredTo.isNotEmpty()
                            Icon(
                                imageVector = if (read || delivered) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                contentDescription = if (read) "مقروءة" else "مرسلة",
                                tint = if (read) palette.readTick else palette.mutedText,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        // Tappable Reactions Row
        if (msg.reactions.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 2.dp, start = 6.dp, end = 6.dp)
            ) {
                msg.reactions.forEach { (emoji, users) ->
                    if (users.isNotEmpty()) {
                        Surface(
                            color = palette.surfaceElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (myUserId in users) MaterialTheme.colorScheme.primary else palette.divider
                            ),
                            modifier = Modifier.clickable { onReactTap(emoji) }
                        ) {
                            Text(
                                text = "$emoji ${users.size}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectionBanner(visible: Boolean, text: String = "جارٍ الاتصال بالخدمة…") {
    if (!visible) return
    val palette = LocalChatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.warning.copy(alpha = 0.16f))
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.WifiOff, contentDescription = null, tint = palette.warning, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = palette.warning, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}
