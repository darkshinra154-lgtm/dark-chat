package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.PublicProfile
import com.example.data.StatusUpdate
import com.example.ui.components.InitialsAvatar
import com.example.ui.components.WhatsAppHairlineDivider
import com.example.ui.components.formatTimestamp
import com.example.ui.components.parseHexColor
import com.example.ui.i18n.LocalStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatusViewerDialog(
    statuses: List<StatusUpdate>,
    currentIndex: Int,
    currentUserId: String,
    directory: List<PublicProfile>,
    onIndexChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onViewStatus: (StatusUpdate, Boolean) -> Unit,
    onDeleteStatus: (String) -> Unit,
    onReplyToStatus: ((StatusUpdate, String) -> Unit)? = null
) {
    if (statuses.isEmpty() || currentIndex !in statuses.indices) return

    val strings = LocalStrings.current
    val isAr = strings.filterAll == "الكل"
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val status = statuses[currentIndex]
    val isMine = status.authorUid == currentUserId
    val bgBase = parseHexColor(status.bgColorHex, Color(0xFF0B3F36))
    val hoursLeft = if (status.expiresAtMillis > 0L) {
        max(1L, ((status.expiresAtMillis - System.currentTimeMillis()) / 3_600_000L))
    } else 24L

    val scope = rememberCoroutineScope()
    var manualPause by remember(status.id) { mutableStateOf(false) }
    var holdPause by remember(status.id) { mutableStateOf(false) }
    var showViewersSheet by remember(status.id) { mutableStateOf(false) }
    var replyText by remember(status.id) { mutableStateOf("") }
    var sentToast by remember(status.id) { mutableStateOf<String?>(null) }

    // Floating reaction burst state
    var burstEmoji by remember(status.id) { mutableStateOf<String?>(null) }
    val burstProgress = remember(status.id) { Animatable(0f) }

    val progress = remember(status.id) { Animatable(0f) }
    val isPaused = manualPause || holdPause || showViewersSheet || replyText.isNotEmpty()

    LaunchedEffect(status.id) {
        onViewStatus(status, false)
    }

    LaunchedEffect(status.id, isPaused) {
        if (!isPaused) {
            val remainingMs = ((1f - progress.value) * 6000f).toInt().coerceAtLeast(120)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = remainingMs, easing = LinearEasing)
            )
            if (currentIndex < statuses.lastIndex) {
                onIndexChange(currentIndex + 1)
            } else {
                onDismiss()
            }
        }
    }

    fun triggerBurst(emoji: String) {
        onViewStatus(status, true)
        burstEmoji = emoji
        sentToast = if (isAr) "تم إرسال تفاعلك $emoji" else "Reacted with $emoji"
        scope.launch {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
            burstEmoji = null
            delay(500)
            sentToast = null
        }
    }

    fun goPrev() {
        if (currentIndex > 0) {
            onIndexChange(currentIndex - 1)
        } else {
            scope.launch { progress.snapTo(0f) }
        }
    }

    fun goNext() {
        if (currentIndex < statuses.lastIndex) {
            onIndexChange(currentIndex + 1)
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            bgBase.copy(alpha = 0.92f),
                            bgBase,
                            Color(0xFF060A0D)
                        )
                    )
                )
                .pointerInput(status.id, currentIndex, isRtl) {
                    detectTapGestures(
                        onPress = {
                            holdPause = true
                            tryAwaitRelease()
                            holdPause = false
                        },
                        onTap = { offset ->
                            val tappedLeft = offset.x < size.width * 0.36f
                            val tappedRight = offset.x > size.width * 0.64f
                            when {
                                tappedLeft -> if (isRtl) goNext() else goPrev()
                                tappedRight -> if (isRtl) goPrev() else goNext()
                                else -> manualPause = !manualPause
                            }
                        }
                    )
                }
        ) {
            // Subtle ambient top/bottom legibility scrims
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(160.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
            )

            // Main content caption inside sleek subtle glass card
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = status.caption,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    textAlign = TextAlign.Center
                )
            }

            // Floating animated reaction emoji burst
            burstEmoji?.let { emoji ->
                val p = burstProgress.value
                val scale = if (p < 0.3f) 0.5f + p * 2.5f else 1.25f - (p - 0.3f) * 0.3f
                Text(
                    text = emoji,
                    fontSize = 68.sp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset(0, (-p * 220f).roundToInt()) }
                        .scale(scale)
                        .alpha((1f - p * 0.9f).coerceIn(0f, 1f))
                )
            }

            // Top chrome: progress segments + author row
            AnimatedVisibility(
                visible = !holdPause,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        statuses.indices.forEach { i ->
                            val fillFraction = when {
                                i < currentIndex -> 1f
                                i == currentIndex -> progress.value
                                else -> 0f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.28f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fillFraction.coerceIn(0f, 1f))
                                        .fillMaxHeight()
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
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("status_viewer_close_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.close,
                                tint = Color.White
                            )
                        }
                        InitialsAvatar(
                            name = status.authorName,
                            colorHex = status.bgColorHex,
                            size = 42.dp,
                            ringColor = Color.White.copy(alpha = 0.65f)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMine) (if (isAr) "حالتي" else "My status") else status.authorName,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "${formatTimestamp(status.createdAt)} • ${hoursLeft}h",
                                    color = Color.White.copy(alpha = 0.8f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Icon(
                                    imageVector = if (status.privacy == "everyone") Icons.Outlined.Public else Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { manualPause = !manualPause },
                            modifier = Modifier.testTag("status_viewer_pause_button")
                        ) {
                            Icon(
                                imageVector = if (manualPause) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (manualPause) "Resume" else "Pause",
                                tint = Color.White
                            )
                        }
                        if (isMine) {
                            IconButton(
                                onClick = {
                                    onDeleteStatus(status.id)
                                    if (statuses.size <= 1) onDismiss()
                                    else onIndexChange(currentIndex.coerceAtMost(statuses.lastIndex - 1).coerceAtLeast(0))
                                },
                                modifier = Modifier.testTag("status_viewer_delete_button")
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = Color.White)
                            }
                        }
                    }
                }
            }

            // Bottom chrome: feedback pill, reactions, direct reply OR viewers pill
            AnimatedVisibility(
                visible = !holdPause,
                enter = fadeIn(tween(150)) + slideInVertically(spring()) { it / 2 },
                exit = fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .imePadding()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    sentToast?.let { toastText ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF00A884).copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = toastText,
                                color = Color.White,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Quick emoji reactions (48dp touch targets)
                    if (!isMine) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("😂", "😮", "😍", "👏", "🔥", "❤️").forEach { emoji ->
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.42f))
                                        .clickable { triggerBurst(emoji) }
                                ) {
                                    Text(emoji, fontSize = 22.sp)
                                }
                            }
                        }
                    }

                    if (isMine) {
                        // Author views & reactions capsule
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.52f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showViewersSheet = true }
                                .testTag("status_viewers_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Outlined.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "${status.viewerUids.size} ${if (isAr) "مشاهدة" else "views"}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Favorite, contentDescription = null, tint = Color(0xFFFF6B81), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = status.reactionCount.toString(),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    } else if (onReplyToStatus != null) {
                        // Direct Reply capsule
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.48f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 13.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (replyText.isEmpty()) {
                                        Text(
                                            text = if (isAr) "رد على الحالة..." else "Reply to status...",
                                            color = Color.White.copy(alpha = 0.72f),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    BasicTextField(
                                        value = replyText,
                                        onValueChange = { replyText = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                        cursorBrush = SolidColor(Color(0xFF25D366)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("status_reply_input")
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (replyText.isNotBlank()) Color(0xFF00A884) else Color.Black.copy(alpha = 0.48f),
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val clean = replyText.trim()
                                        if (clean.isNotEmpty()) {
                                            onReplyToStatus(status, clean)
                                            replyText = ""
                                            sentToast = if (isAr) "تم إرسال ردك ✓" else "Reply sent ✓"
                                            scope.launch {
                                                delay(1400)
                                                sentToast = null
                                            }
                                        }
                                    },
                                    enabled = replyText.isNotBlank(),
                                    modifier = Modifier.testTag("status_reply_send_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = strings.send,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showViewersSheet) {
        val viewerProfiles = status.viewerUids.filter { it != currentUserId }.map { uid ->
            directory.firstOrNull { it.userId == uid }?.displayName ?: uid.take(10)
        }
        ModalBottomSheet(onDismissRequest = { showViewersSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isAr) "شاهدها ${status.viewerUids.size}" else "Viewed by ${status.viewerUids.size}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { showViewersSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }
                WhatsAppHairlineDivider()
                if (viewerProfiles.isEmpty()) {
                    Text(
                        text = if (isAr) "لا توجد مشاهدات من مستخدمين آخرين بعد." else "No views from others yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height((viewerProfiles.size * 64).coerceAtMost(280).dp)) {
                        items(viewerProfiles) { name ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                InitialsAvatar(name = name, colorHex = "#1F2C33", size = 40.dp)
                                Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}
