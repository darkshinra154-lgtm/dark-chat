package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AiChatMessage
import com.example.data.Conversation
import com.example.data.GeminiAiRepository
import com.example.ui.i18n.LocalStrings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

private val AiAccentGradient = Brush.linearGradient(
    colors = listOf(Color(0xFF00D4AA), Color(0xFF4F8CFF), Color(0xFF9B5CFF))
)

@Composable
fun GeminiAiScreen(
    geminiRepo: GeminiAiRepository,
    conversations: List<Conversation>,
    onSendTextToChat: (Conversation, String) -> Unit,
    onSendImageToChat: (Conversation, Bitmap, String) -> Unit
) {
    val strings = LocalStrings.current
    val isAr = strings.filterAll == "الكل"
    var mode by remember { mutableIntStateOf(0) } // 0 Chat, 1 Image, 2 Voice Call, 3 Video Studio
    var shareTargetText by remember { mutableStateOf<String?>(null) }
    var shareTargetBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var aiStatus by remember { mutableStateOf<com.example.data.AiServerStatus?>(null) }
    var aiStatusChecked by remember { mutableStateOf(false) }
    val statusScope = rememberCoroutineScope()

    LaunchedEffect(geminiRepo) {
        geminiRepo.checkStatus()
            .onSuccess { aiStatus = it }
        aiStatusChecked = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (aiStatusChecked) {
            val configured = aiStatus?.configured == true
            val modelLabel = aiStatus?.textModel ?: "gemini-3.5-flash-lite"
            val apiTag = if (aiStatus?.apiMode?.contains("interactions") == true) "Interactions" else "Generate"
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (configured) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        statusScope.launch {
                            aiStatusChecked = false
                            geminiRepo.checkStatus().onSuccess { aiStatus = it }
                            aiStatusChecked = true
                        }
                    }
                    .testTag("ai_status_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (configured) Color(0xFF00D4AA) else MaterialTheme.colorScheme.error)
                    )
                    Text(
                        text = if (configured) {
                            if (isAr) "$apiTag • $modelLabel" else "$apiTag API • $modelLabel"
                        } else {
                            if (isAr) "أضف GEMINI_API_KEY في server/.env ثم اضغط للتحديث" else "Add GEMINI_API_KEY in server/.env • Tap to retry"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (configured) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = if (isAr) "تحديث الحالة" else "Refresh status",
                        tint = if (configured) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        // Modern pill mode switcher (5 tools including Rewrite & Translate)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AiModeChip(
                selected = mode == 0,
                icon = Icons.Rounded.AutoAwesome,
                label = if (isAr) "محادثة" else "Chat",
                tag = "ai_tab_chat",
                onClick = { mode = 0 }
            )
            AiModeChip(
                selected = mode == 4,
                icon = Icons.Outlined.Translate,
                label = if (isAr) "تحرير وترجمة" else "Rewrite",
                tag = "ai_tab_rewrite",
                onClick = { mode = 4 }
            )
            AiModeChip(
                selected = mode == 1,
                icon = Icons.Outlined.Image,
                label = if (isAr) "الصور" else "Images",
                tag = "ai_tab_images",
                onClick = { mode = 1 }
            )
            AiModeChip(
                selected = mode == 2,
                icon = Icons.Outlined.RecordVoiceOver,
                label = if (isAr) "مكالمة AI" else "Voice Call",
                tag = "ai_tab_voice",
                onClick = { mode = 2 }
            )
            AiModeChip(
                selected = mode == 3,
                icon = Icons.Outlined.MovieCreation,
                label = if (isAr) "فيديو ستوديو" else "Video Studio",
                tag = "ai_tab_video",
                onClick = { mode = 3 }
            )
        }

        when (mode) {
            0 -> GeminiChatPane(
                geminiRepo = geminiRepo,
                isAr = isAr,
                onSendToChat = { text -> shareTargetText = text }
            )
            1 -> GeminiImageStudioPane(
                geminiRepo = geminiRepo,
                isAr = isAr,
                onSendImageToChat = { bmp -> shareTargetBitmap = bmp }
            )
            2 -> GeminiVoiceCallPane(
                geminiRepo = geminiRepo,
                isAr = isAr
            )
            4 -> GeminiRewritePane(
                geminiRepo = geminiRepo,
                isAr = isAr,
                onSendToChat = { text -> shareTargetText = text }
            )
            else -> GeminiVideoStudioPane(
                geminiRepo = geminiRepo,
                isAr = isAr,
                onSendScriptToChat = { script -> shareTargetText = script }
            )
        }
    }

    if (shareTargetText != null || shareTargetBitmap != null) {
        AlertDialog(
            onDismissRequest = {
                shareTargetText = null
                shareTargetBitmap = null
            },
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    if (isAr) "إرسال إلى محادثة أو مجموعة" else "Send to chat or group",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (conversations.isEmpty()) {
                    Text(if (isAr) "لا توجد محادثات بعد." else "No conversations yet.")
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        conversations.take(20).forEach { conv ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        shareTargetText?.let { onSendTextToChat(conv, it) }
                                        shareTargetBitmap?.let { onSendImageToChat(conv, it, if (isAr) "✨ صورة مولّدة بواسطة Gemini AI" else "✨ Generated by Gemini AI") }
                                        shareTargetText = null
                                        shareTargetBitmap = null
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF4F8CFF), modifier = Modifier.size(18.dp))
                                    Text(conv.title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    shareTargetText = null
                    shareTargetBitmap = null
                }) { Text(strings.close) }
            }
        )
    }
}

@Composable
private fun AiModeChip(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .testTag(tag)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color(0xFF4F8CFF) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GeminiChatPane(
    geminiRepo: GeminiAiRepository,
    isAr: Boolean,
    onSendToChat: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val messages = remember {
        mutableStateListOf(
            AiChatMessage(
                id = "welcome",
                isUser = false,
                text = if (isAr) {
                    "أهلاً بك! أنا Gemini AI داخل Dark Chat ✨\nاسألني أي شيء، أرفق صورة لتحليلها، أو جرّب قسم الصور والمكالمة الصوتية وفيديو ستوديو بالأعلى."
                } else {
                    "Hi! I'm Gemini AI inside Dark Chat ✨\nAsk me anything, attach a photo to analyze it, or switch to Images, Voice Call, and Video Studio above."
                }
            )
        )
    }
    var prompt by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isStreaming by remember { mutableStateOf(false) }
    var lastInteractionId by remember { mutableStateOf("") }
    var thinkingLevel by remember { mutableStateOf("minimal") }

    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { initStatus ->
            if (initStatus == TextToSpeech.SUCCESS) {
                engine?.language = if (isAr) Locale("ar") else Locale.US
            }
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = decodeScaledBitmap(context, uri, 1024)
                pickedBitmap = bmp
            }
        }
    }

    fun sendPrompt(textToSend: String) {
        val clean = textToSend.trim()
        if (clean.isEmpty() && pickedBitmap == null) return
        if (isStreaming) return
        val imageToSend = pickedBitmap
        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = clean.ifBlank { if (isAr) "حلّل هذه الصورة" else "Analyze this photo" },
            bitmap = imageToSend
        )
        val aiMsgId = UUID.randomUUID().toString()
        messages.add(userMsg)
        messages.add(AiChatMessage(id = aiMsgId, isUser = false, text = ""))
        prompt = ""
        pickedBitmap = null
        isStreaming = true

        scope.launch {
            try {
                geminiRepo.generateChat(
                    prompt = userMsg.text,
                    image = imageToSend,
                    previousInteractionId = lastInteractionId,
                    thinkingLevel = thinkingLevel
                ).fold(
                    onSuccess = { res ->
                        if (res.interactionId.isNotBlank()) lastInteractionId = res.interactionId
                        val idx = messages.indexOfFirst { it.id == aiMsgId }
                        if (idx >= 0) {
                            messages[idx] = messages[idx].copy(text = res.text)
                        }
                    },
                    onFailure = { e ->
                        val idx = messages.indexOfFirst { it.id == aiMsgId }
                        if (idx >= 0) {
                            val raw = e.localizedMessage.orEmpty()
                            val friendly = when {
                                raw.contains("GEMINI_API_KEY", ignoreCase = true) || raw.contains("503") ->
                                    if (isAr) "مفتاح GEMINI_API_KEY غير مضاف في الخادم (server/.env). أضفه وأعد تشغيل الخادم."
                                    else "GEMINI_API_KEY is not configured in server/.env yet. Add it and restart the server."
                                raw.contains("429") ->
                                    if (isAr) "تم تجاوز حد الطلبات المؤقت. انتظر دقيقة وحاول مجدداً."
                                    else "Rate limit reached. Please wait a minute and retry."
                                else -> raw.ifBlank {
                                    if (isAr) "حدث خطأ أثناء الاتصال بوكيل Gemini على الخادم." else "Failed to contact Gemini server proxy."
                                }
                            }
                            messages[idx] = messages[idx].copy(text = friendly, isError = true)
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } finally {
                isStreaming = false
                if (messages.isNotEmpty()) {
                    listState.animateScrollToItem(messages.lastIndex)
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Thinking Level + New Chat controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "minimal" to (if (isAr) "سريع" else "Fast"),
                "low" to (if (isAr) "متوازن" else "Balanced"),
                "medium" to (if (isAr) "تفكير عميق" else "Deep")
            ).forEach { (lvl, label) ->
                FilterChip(
                    selected = thinkingLevel == lvl,
                    onClick = { thinkingLevel = lvl },
                    shape = RoundedCornerShape(999.dp),
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("ai_thinking_$lvl")
                )
            }
            if (messages.size > 1) {
                FilterChip(
                    selected = false,
                    onClick = {
                        lastInteractionId = ""
                        while (messages.size > 1) messages.removeAt(messages.lastIndex)
                        Toast.makeText(context, if (isAr) "بدأت محادثة جديدة" else "Started new chat", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(999.dp),
                    leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text(if (isAr) "جديد" else "New", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("ai_new_chat_button")
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.size <= 1) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val suggestions = if (isAr) listOf(
                            "لخّص فكرة مشروع تخرج",
                            "اكتب رسالة ترحيب لمجموعة",
                            "خطة مذاكرة سريعة"
                        ) else listOf(
                            "Write a group welcome message",
                            "Give me a 3-day study plan",
                            "Brainstorm app ideas"
                        )
                        suggestions.forEach { s ->
                            FilterChip(
                                selected = false,
                                onClick = { sendPrompt(s) },
                                shape = RoundedCornerShape(999.dp),
                                label = { Text(s, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 20.dp,
                            topEnd = 20.dp,
                            bottomStart = if (msg.isUser) 20.dp else 6.dp,
                            bottomEnd = if (msg.isUser) 6.dp else 20.dp
                        ),
                        color = when {
                            msg.isError -> MaterialTheme.colorScheme.errorContainer
                            msg.isUser -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!msg.isUser) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(AiAccentGradient),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    }
                                    Text(
                                        text = "Gemini AI",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4F8CFF)
                                    )
                                }
                            }
                            msg.bitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Attached photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                            }
                            if (msg.text.isEmpty() && isStreaming) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text(if (isAr) "جارٍ التفكير..." else "Thinking...", style = MaterialTheme.typography.bodySmall)
                                }
                            } else {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (!msg.isUser && msg.text.isNotBlank() && !msg.isError && msg.id != "welcome") {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("Gemini AI", msg.text))
                                            Toast.makeText(context, if (isAr) "تم النسخ" else "Copied", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            tts?.language = if (isAr) Locale("ar") else Locale.US
                                            tts?.speak(msg.text.replace("*", ""), TextToSpeech.QUEUE_FLUSH, null, "ai_read_${msg.id}")
                                        }
                                    ) {
                                        Icon(Icons.Outlined.VolumeUp, contentDescription = "Speak", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onSendToChat(msg.text) }) {
                                        Icon(Icons.Outlined.Share, contentDescription = "Send to chat", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        pickedBitmap?.let { bmp ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Selected photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                )
                Text(
                    text = if (isAr) "صورة مرفقة للتحليل" else "Photo attached for analysis",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { pickedBitmap = null }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove photo")
                }
            }
        }

        // Composer bar with clear bottom space for floating pill nav
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 92.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("ai_attach_photo_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach photo", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        placeholder = { Text(if (isAr) "اسأل Gemini AI..." else "Ask Gemini AI...") },
                        maxLines = 3,
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f).testTag("ai_chat_input")
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(AiAccentGradient)
                    .clickable(enabled = !isStreaming && (prompt.isNotBlank() || pickedBitmap != null)) {
                        sendPrompt(prompt)
                    }
                    .testTag("ai_send_button"),
                contentAlignment = Alignment.Center
            ) {
                if (isStreaming) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun GeminiImageStudioPane(
    geminiRepo: GeminiAiRepository,
    isAr: Boolean,
    onSendImageToChat: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var sourceImage by remember { mutableStateOf<Bitmap?>(null) }
    var resultImage by remember { mutableStateOf<Bitmap?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch { sourceImage = decodeScaledBitmap(context, uri, 1024) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isAr) "توليد وتعديل الصور بـ Gemini" else "Generate & Edit Images with Gemini",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isAr) "اكتب وصف الصورة أو أرفق صورة من جهازك لتعديلها." else "Describe an image to create, or attach a photo to edit it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text(if (isAr) "وصف الصورة (Prompt)" else "Image prompt") },
            placeholder = {
                Text(if (isAr) "مثال: مدينة مستقبلية بإضاءة نيون زمردية ليلاً" else "e.g. Futuristic emerald neon skyline at night")
            },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_image_prompt_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (sourceImage != null) (if (isAr) "تغيير الصورة" else "Change photo") else (if (isAr) "أرفق للتعديل" else "Attach to edit"))
            }
            if (sourceImage != null) {
                IconButton(onClick = { sourceImage = null }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear source")
                }
            }
        }

        sourceImage?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Source photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
        }

        Button(
            onClick = {
                val clean = prompt.trim()
                if (clean.isEmpty()) return@Button
                loading = true
                errorMsg = null
                scope.launch {
                    geminiRepo.generateOrEditImage(clean, sourceImage)
                        .onSuccess { resultImage = it }
                        .onFailure { errorMsg = it.localizedMessage ?: "Generation failed" }
                    loading = false
                }
            },
            enabled = !loading && prompt.isNotBlank(),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ai_generate_image_button")
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "جارٍ التوليد..." else "Generating...")
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (sourceImage != null) (if (isAr) "تعديل الصورة" else "Edit Image") else (if (isAr) "توليد صورة" else "Generate Image"))
            }
        }

        errorMsg?.let { err ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }

        resultImage?.let { bmp ->
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Generated image",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Button(
                        onClick = { onSendImageToChat(bmp) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isAr) "إرسال الصورة إلى محادثة" else "Send image to chat")
                    }
                }
            }
        }
    }
}

@Composable
private fun GeminiVoiceCallPane(
    geminiRepo: GeminiAiRepository,
    isAr: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var inCall by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf(if (isAr) "اضغط لبدء مكالمة صوتية مباشرة مع Gemini" else "Tap to start a live voice call with Gemini") }
    var lastTranscript by remember { mutableStateOf("") }
    var lastReply by remember { mutableStateOf("") }
    var lastInteractionId by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }

    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context) { initStatus ->
            if (initStatus == TextToSpeech.SUCCESS) {
                engine?.language = if (isAr) Locale("ar") else Locale.US
            }
        }
        engine
    }

    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { speechRecognizer?.destroy() }
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
        }
    }

    fun startListeningOnce() {
        if (speechRecognizer == null) {
            statusText = if (isAr) "التعرف على الصوت غير متاح على هذا الجهاز." else "Speech recognition unavailable on this device."
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isAr) "ar-EG" else "en-US")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                isListening = true
                statusText = if (isAr) "أستمع إليك الآن..." else "Listening..."
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                if (inCall) {
                    statusText = if (isAr) "اضغط على الميكروفون للتحدث مرة أخرى" else "Tap mic to speak again"
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) lastTranscript = partial
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (spoken.isBlank()) return
                lastTranscript = spoken
                isThinking = true
                statusText = if (isAr) "Gemini يفكر..." else "Gemini is thinking..."
                scope.launch {
                    geminiRepo.generateVoiceReply(spoken, previousInteractionId = lastInteractionId)
                        .onSuccess { res ->
                            if (res.interactionId.isNotBlank()) lastInteractionId = res.interactionId
                            lastReply = res.text
                            statusText = if (isAr) "Gemini يتحدث..." else "Gemini is speaking..."
                            tts?.language = if (isAr) Locale("ar") else Locale.US
                            tts?.speak(res.text, TextToSpeech.QUEUE_FLUSH, null, "gemini_voice_${System.currentTimeMillis()}")
                        }
                        .onFailure {
                            lastReply = it.localizedMessage ?: "Voice reply failed"
                            statusText = if (isAr) "حدث خطأ" else "Error"
                        }
                    isThinking = false
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        runCatching { speechRecognizer.startListening(intent) }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            inCall = true
            startListeningOnce()
        } else {
            Toast.makeText(context, if (isAr) "مطلوب إذن الميكروفون للمكالمة الصوتية" else "Microphone permission required", Toast.LENGTH_SHORT).show()
        }
    }

    val infinite = rememberInfiniteTransition(label = "ai_orb")
    val pulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(164.dp)
                .scale(if (inCall && (isListening || isThinking)) pulse else 1f)
                .clip(CircleShape)
                .background(AiAccentGradient)
                .border(3.dp, Color.White.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isThinking) Icons.Rounded.AutoAwesome else Icons.Outlined.RecordVoiceOver,
                contentDescription = "Gemini Voice Orb",
                tint = Color.White,
                modifier = Modifier.size(64.dp)
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = "Gemini Live Voice",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (lastTranscript.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = lastTranscript,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
        if (lastReply.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = lastReply,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(12.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!inCall) {
                Button(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            inCall = true
                            startListeningOnce()
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.height(52.dp).testTag("ai_voice_start_button")
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isAr) "ابدأ المكالمة" else "Start Call")
                }
            } else {
                Button(
                    onClick = {
                        if (isListening) speechRecognizer?.stopListening() else startListeningOnce()
                    },
                    shape = CircleShape,
                    modifier = Modifier.size(60.dp)
                ) {
                    Icon(if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = "Talk")
                }
                Button(
                    onClick = {
                        inCall = false
                        isListening = false
                        runCatching { speechRecognizer?.stopListening() }
                        runCatching { tts?.stop() }
                        statusText = if (isAr) "تم إنهاء المكالمة" else "Call ended"
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.size(60.dp).testTag("ai_voice_end_button")
                ) {
                    Icon(Icons.Rounded.CallEnd, contentDescription = "End Call")
                }
            }
        }
    }
}

@Composable
private fun GeminiVideoStudioPane(
    geminiRepo: GeminiAiRepository,
    isAr: Boolean,
    onSendScriptToChat: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var concept by remember { mutableStateOf("") }
    var style by remember { mutableStateOf(if (isAr) "سينمائي واقعي" else "Cinematic Realistic") }
    var duration by remember { mutableIntStateOf(15) }
    var storyboard by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    text = if (isAr) {
                        "استوديو الفيديو يصنع سيناريو ومشاهد وبرومبتات Veo جاهزة للنسخ عبر Gemini AI. توليد ملف MP4 مباشر يتطلب ربط نقطة نهاية Veo/Vertex على الخادم لاحقاً."
                    } else {
                        "Video Studio builds scene-by-scene scripts and Veo-ready shot prompts via Gemini AI. Direct MP4 rendering requires a server-side Veo/Vertex endpoint."
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        OutlinedTextField(
            value = concept,
            onValueChange = { concept = it },
            label = { Text(if (isAr) "فكرة الفيديو" else "Video concept") },
            placeholder = { Text(if (isAr) "مثال: إعلان سريع لتطبيق Dark Chat بأسلوب ليلي" else "e.g. Fast teaser promo for Dark Chat") },
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_video_prompt_input")
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(10, 15, 30, 60).forEach { sec ->
                FilterChip(
                    selected = duration == sec,
                    onClick = { duration = sec },
                    shape = RoundedCornerShape(999.dp),
                    label = { Text("${sec}s") }
                )
            }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val styles = if (isAr) listOf("سينمائي واقعي", "أنمي", "موشن جرافيك", "3D Pixar") else listOf("Cinematic", "Anime", "Motion Graphics", "3D Render")
            styles.forEach { st ->
                FilterChip(
                    selected = style == st,
                    onClick = { style = st },
                    shape = RoundedCornerShape(999.dp),
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer),
                    label = { Text(st) }
                )
            }
        }

        Button(
            onClick = {
                loading = true
                errorMsg = null
                scope.launch {
                    geminiRepo.generateVideoStoryboard(concept.trim(), duration, style, isAr)
                        .onSuccess { storyboard = it }
                        .onFailure { errorMsg = it.localizedMessage ?: "Failed" }
                    loading = false
                }
            },
            enabled = !loading && concept.isNotBlank(),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ai_generate_storyboard_button")
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "جارٍ إنشاء السيناريو..." else "Generating storyboard...")
            } else {
                Icon(Icons.Outlined.MovieCreation, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "إنشاء Storyboard وبرومبتات الفيديو" else "Create Video Storyboard")
            }
        }

        errorMsg?.let { err ->
            Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        if (storyboard.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(storyboard, style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Video Storyboard", storyboard))
                                Toast.makeText(context, if (isAr) "تم نسخ السيناريو" else "Storyboard copied", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "نسخ" else "Copy")
                        }
                        Button(
                            onClick = { onSendScriptToChat(storyboard) },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "إرسال لمحادثة" else "Send to chat")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GeminiRewritePane(
    geminiRepo: GeminiAiRepository,
    isAr: Boolean,
    onSendToChat: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sourceText by remember { mutableStateOf("") }
    var tone by remember { mutableStateOf("friendly") }
    var outputText by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val tones = if (isAr) {
        listOf(
            "friendly" to "ودّي",
            "formal" to "رسمي",
            "short" to "مختصر",
            "fix_grammar" to "تصحيح إملائي",
            "translate_en" to "ترجمة EN",
            "translate_ar" to "ترجمة AR"
        )
    } else {
        listOf(
            "friendly" to "Friendly",
            "formal" to "Formal",
            "short" to "Short",
            "fix_grammar" to "Fix Grammar",
            "translate_en" to "To English",
            "translate_ar" to "To Arabic"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isAr) "إعادة الصياغة والترجمة الذكية" else "Smart Rewrite & Translate",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isAr) "حوّل رسالتك لنبرة احترافية أو ودّية أو ترجمها فوراً بـ Gemini 3.5 Flash-Lite." else "Polish tone, shorten, fix grammar, or translate instantly with Gemini 3.5 Flash-Lite.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = sourceText,
            onValueChange = { sourceText = it },
            label = { Text(if (isAr) "اكتب أو الصق النص" else "Enter or paste text") },
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_rewrite_input")
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tones.forEach { (key, label) ->
                FilterChip(
                    selected = tone == key,
                    onClick = { tone = key },
                    shape = RoundedCornerShape(999.dp),
                    label = { Text(label) },
                    modifier = Modifier.testTag("ai_rewrite_tone_$key")
                )
            }
        }
        Button(
            onClick = {
                val clean = sourceText.trim()
                if (clean.isEmpty()) return@Button
                loading = true
                errorMsg = null
                scope.launch {
                    geminiRepo.rewriteText(clean, tone, isAr)
                        .onSuccess { outputText = it }
                        .onFailure { errorMsg = it.localizedMessage ?: "Rewrite failed" }
                    loading = false
                }
            },
            enabled = !loading && sourceText.isNotBlank(),
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ai_rewrite_run_button")
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "جارٍ المعالجة..." else "Processing...")
            } else {
                Icon(Icons.Outlined.Translate, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isAr) "تنفيذ التحسين الآن" else "Transform Text")
            }
        }
        errorMsg?.let { err ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
            }
        }
        if (outputText.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(outputText, style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cb.setPrimaryClip(ClipData.newPlainText("Gemini Rewrite", outputText))
                                Toast.makeText(context, if (isAr) "تم النسخ" else "Copied", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "نسخ" else "Copy")
                        }
                        Button(
                            onClick = { onSendToChat(outputText) },
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "إرسال لمحادثة" else "Send to chat")
                        }
                    }
                }
            }
        }
    }
}

private suspend fun decodeScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val original = BitmapFactory.decodeStream(stream) ?: return@use null
            val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
            if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }
        }
    }.getOrNull()
}
