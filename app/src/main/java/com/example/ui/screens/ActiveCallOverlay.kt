package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.core.LiveKitCallManager
import com.example.core.LiveKitConnectionState
import com.example.core.RemoteCallParticipant
import com.example.ui.DarkChatViewModel
import com.example.ui.components.InitialsAvatar
import com.example.ui.theme.JetBrainsMonoFamily
import io.livekit.android.renderer.TextureViewRenderer
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.delay

@Composable
fun ActiveCallOverlay(
    call: DarkChatViewModel.ActiveCallState,
    isAr: Boolean,
    onEndCall: () -> Unit
) {
    val context = LocalContext.current
    val callManager = remember(context) { LiveKitCallManager(context) }
    val lkState by callManager.state.collectAsState()

    var showTokenDetails by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var permissionsChecked by remember { mutableStateOf(false) }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val endAndCleanup: () -> Unit = {
        callManager.release()
        onEndCall()
    }

    BackHandler { endAndCleanup() }

    DisposableEffect(callManager) {
        onDispose {
            callManager.release()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasAudioPermission = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        hasCameraPermission = results[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        permissionsChecked = true
    }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (!hasAudioPermission) add(Manifest.permission.RECORD_AUDIO)
            if (call.callType == "video" && !hasCameraPermission) add(Manifest.permission.CAMERA)
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        } else {
            permissionsChecked = true
        }
    }

    // Automatically connect to real LiveKit room once server returns URL + JWT token and permissions resolved
    LaunchedEffect(call.isLiveKitReady, call.liveKitUrl, call.liveKitToken, permissionsChecked) {
        if (call.isLiveKitReady && call.liveKitUrl.isNotBlank() && call.liveKitToken.isNotBlank() && permissionsChecked) {
            callManager.connect(
                url = call.liveKitUrl,
                token = call.liveKitToken,
                enableAudio = hasAudioPermission,
                enableVideo = call.callType == "video" && hasCameraPermission
            )
        }
    }

    LaunchedEffect(lkState.connectionState) {
        if (lkState.connectionState == LiveKitConnectionState.CONNECTED) {
            while (true) {
                delay(1000L)
                elapsedSec += 1
            }
        }
    }

    val pulse = rememberInfiniteTransition(label = "call_pulse")
    val ringScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "ring"
    )

    val mins = elapsedSec / 60
    val secs = elapsedSec % 60
    val timerText = "%02d:%02d".format(mins, secs)

    val remoteVideoParticipants = lkState.remoteParticipants.filter { it.videoTrack != null }
    val hasRemoteVideo = remoteVideoParticipants.isNotEmpty()

    val statusText = when {
        call.isConnecting -> if (isAr) "جارٍ إنشاء غرفة LiveKit..." else "Preparing LiveKit room..."
        lkState.connectionState == LiveKitConnectionState.CONNECTING -> if (isAr) "جارٍ الاتصال الصوتي والمرئي..." else "Connecting media..."
        lkState.connectionState == LiveKitConnectionState.RECONNECTING -> if (isAr) "جارٍ إعادة الاتصال..." else "Reconnecting..."
        lkState.connectionState == LiveKitConnectionState.CONNECTED -> {
            val count = lkState.remoteParticipants.size + 1
            if (call.callType == "video") {
                if (isAr) "فيديو مباشر ($count) • $timerText" else "Live Video ($count) • $timerText"
            } else {
                if (isAr) "صوت مباشر ($count) • $timerText" else "Live Voice ($count) • $timerText"
            }
        }
        lkState.connectionState == LiveKitConnectionState.FAILED ->
            if (isAr) "فشل الاتصال بـ LiveKit" else "LiveKit connection failed"
        !call.isLiveKitReady -> if (isAr) "سُجلت المكالمة • LiveKit غير مُفعّل" else "Call logged • LiveKit not configured"
        else -> if (isAr) "جاهز للاتصال • $timerText" else "Ready • $timerText"
    }

    val statusColor = when (lkState.connectionState) {
        LiveKitConnectionState.CONNECTED -> Color(0xFF21C063)
        LiveKitConnectionState.RECONNECTING -> Color(0xFFF5B749)
        LiveKitConnectionState.FAILED -> Color(0xFFEA4335)
        else -> Color(0xFF9EB0BA)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF070C10), Color(0xFF0D2820), Color(0xFF080D11))
                )
            )
    ) {
        // Full-screen Remote Video Layer (single peer or adaptive grid for group calls!)
        if (hasRemoteVideo) {
            if (remoteVideoParticipants.size == 1) {
                val track = remoteVideoParticipants.first().videoTrack
                if (track != null) {
                    LiveKitVideoSurface(
                        videoTrack = track,
                        mirror = false,
                        callManager = callManager,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 86.dp, bottom = 112.dp, start = 8.dp, end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(remoteVideoParticipants, key = { it.identity }) { participant ->
                        RemoteParticipantTile(
                            participant = participant,
                            callManager = callManager
                        )
                    }
                }
            }
            // Subtle dark scrim so top/bottom controls remain crystal clear over video
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.56f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.62f)
                            )
                        )
                    )
            )
        }

        // Foreground controls
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Collapse | Privacy/Live pill | Share Room
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1A252C).copy(alpha = 0.78f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(onClick = endAndCleanup) {
                            Icon(
                                Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (isAr) "إغلاق" else "Close",
                                tint = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF1A252C).copy(alpha = 0.85f),
                        modifier = Modifier.clickable { showTokenDetails = !showTokenDetails }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (lkState.connectionState == LiveKitConnectionState.CONNECTED) {
                                    if (isAr) "LiveKit مباشر" else "LiveKit Live"
                                } else {
                                    if (isAr) "مشفر • LiveKit" else "Encrypted • LiveKit"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE9EDEF)
                            )
                            if (lkState.remoteParticipants.isNotEmpty()) {
                                Icon(
                                    Icons.Rounded.People,
                                    contentDescription = null,
                                    tint = Color(0xFF21C063),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${lkState.remoteParticipants.size + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1A252C).copy(alpha = 0.78f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val roomText = call.roomName.ifBlank { call.peerName }
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        if (isAr) "انضم لمكالمتي على Dark Chat — غرفة LiveKit: $roomText"
                                        else "Join my Dark Chat LiveKit call — room: $roomText"
                                    )
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(share, if (isAr) "مشاركة الغرفة" else "Share room"))
                                }
                            },
                            modifier = Modifier.testTag("active_call_share_button")
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = if (isAr) "مشاركة" else "Share",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = call.peerName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = statusColor,
                    fontWeight = FontWeight.Medium
                )
            }

            // Center voice avatar view (shown when remote video is not active)
            if (!hasRemoteVideo) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    val activeSpeaking = lkState.localIsSpeaking || lkState.remoteParticipants.any { it.isSpeaking }
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(204.dp)) {
                        Box(
                            modifier = Modifier
                                .size(176.dp)
                                .scale(
                                    if (activeSpeaking || call.isConnecting || lkState.connectionState == LiveKitConnectionState.CONNECTING) ringScale
                                    else 1.04f
                                )
                                .clip(CircleShape)
                                .background(
                                    if (activeSpeaking) Color(0xFF21C063).copy(alpha = 0.24f)
                                    else Color(0xFF21C063).copy(alpha = 0.12f)
                                )
                                .border(
                                    width = if (activeSpeaking) 2.5.dp else 1.5.dp,
                                    color = if (activeSpeaking) Color(0xFF21C063) else Color(0xFF21C063).copy(alpha = 0.35f),
                                    shape = CircleShape
                                )
                        )
                        InitialsAvatar(
                            name = call.peerName,
                            colorHex = if (call.callType == "video") "#008069" else "#1DAA61",
                            size = 134.dp
                        )
                    }

                    // Show waiting/participants pill
                    if (lkState.connectionState == LiveKitConnectionState.CONNECTED) {
                        val waitingText = if (lkState.remoteParticipants.isEmpty()) {
                            if (isAr) "في انتظار انضمام الطرف الآخر للغرفة..." else "Waiting for others to join..."
                        } else {
                            lkState.remoteParticipants.joinToString(" • ") { it.displayName }
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF1A252C).copy(alpha = 0.85f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = Color(0xFF21C063),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = waitingText,
                                    color = Color(0xFFE9EDEF),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Connection error + Retry button
                    val errText = lkState.errorMessage ?: if (!call.isLiveKitReady && !call.isConnecting) call.statusNote else ""
                    if (errText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF26343C).copy(alpha = 0.9f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = errText,
                                    color = Color(0xFFF5B749),
                                    style = MaterialTheme.typography.bodySmall,
                                    textAlign = TextAlign.Center
                                )
                                if (call.isLiveKitReady) {
                                    OutlinedButton(
                                        onClick = {
                                            callManager.connect(
                                                url = call.liveKitUrl,
                                                token = call.liveKitToken,
                                                enableAudio = hasAudioPermission,
                                                enableVideo = lkState.cameraEnabled && hasCameraPermission
                                            )
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF21C063))
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isAr) "إعادة الاتصال" else "Reconnect", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(1.dp))
            }

            // Bottom area: expandable room info + floating 5/6-button WhatsApp call dock
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AnimatedVisibility(visible = showTokenDetails && call.isLiveKitReady) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFF1A252C).copy(alpha = 0.94f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = null, tint = Color(0xFF21C063), modifier = Modifier.size(16.dp))
                                Text(
                                    text = call.roomName,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            Text(
                                text = call.liveKitUrl,
                                fontFamily = JetBrainsMonoFamily,
                                color = Color(0xFF9EB0BA),
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText("LiveKit Room", call.roomName))
                                        Toast.makeText(context, if (isAr) "تم نسخ اسم الغرفة" else "Room copied", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE9EDEF))
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isAr) "نسخ الغرفة" else "Copy Room", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText("LiveKit Token", call.liveKitToken))
                                        Toast.makeText(context, if (isAr) "تم نسخ التوكن" else "Token copied", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF21C063))
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isAr) "نسخ التوكن" else "Copy Token", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(36.dp),
                    color = Color(0xFF1A252C).copy(alpha = 0.94f),
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (lkState.cameraEnabled) {
                            CallDockButton(
                                active = false,
                                icon = Icons.Rounded.Cameraswitch,
                                contentDescription = if (isAr) "تبديل الكاميرا" else "Flip Camera",
                                onClick = { callManager.switchCamera() }
                            )
                        } else {
                            CallDockButton(
                                active = showTokenDetails,
                                icon = Icons.Rounded.MoreHoriz,
                                contentDescription = if (isAr) "تفاصيل الغرفة" else "Room details",
                                onClick = { showTokenDetails = !showTokenDetails }
                            )
                        }
                        CallDockButton(
                            active = lkState.cameraEnabled,
                            icon = if (lkState.cameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            contentDescription = if (isAr) "الكاميرا" else "Camera",
                            onClick = {
                                if (!hasCameraPermission) {
                                    permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
                                } else {
                                    callManager.toggleCamera()
                                }
                            }
                        )
                        CallDockButton(
                            active = lkState.speakerEnabled,
                            icon = if (lkState.speakerEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.VolumeDown,
                            contentDescription = if (isAr) "مكبر الصوت" else "Speaker",
                            onClick = { callManager.toggleSpeakerphone() }
                        )
                        CallDockButton(
                            active = !lkState.micEnabled,
                            icon = if (lkState.micEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                            contentDescription = if (isAr) "كتم الميكروفون" else "Mute",
                            onClick = {
                                if (!hasAudioPermission) {
                                    permissionLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                                } else {
                                    callManager.toggleMicrophone()
                                }
                            }
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFEA4335),
                            modifier = Modifier.size(56.dp)
                        ) {
                            IconButton(
                                onClick = endAndCleanup,
                                modifier = Modifier.testTag("active_call_end_button")
                            ) {
                                Icon(
                                    Icons.Rounded.CallEnd,
                                    contentDescription = if (isAr) "إنهاء المكالمة" else "End Call",
                                    tint = Color.White,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Local Camera PiP preview tile (top-end corner, WhatsApp style)
        val localTrack = lkState.localVideoTrack
        if (localTrack != null && lkState.cameraEnabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(end = 18.dp, bottom = 112.dp)
                    .width(108.dp)
                    .height(152.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .clickable { callManager.switchCamera() }
            ) {
                LiveKitVideoSurface(
                    videoTrack = localTrack,
                    mirror = true,
                    callManager = callManager,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun RemoteParticipantTile(
    participant: RemoteCallParticipant,
    callManager: LiveKitCallManager
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF1A252C))
            .border(
                width = if (participant.isSpeaking) 2.5.dp else 1.dp,
                color = if (participant.isSpeaking) Color(0xFF21C063) else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        val vTrack = participant.videoTrack
        if (vTrack != null) {
            LiveKitVideoSurface(
                videoTrack = vTrack,
                mirror = false,
                callManager = callManager,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                InitialsAvatar(name = participant.displayName, colorHex = "#008069", size = 64.dp)
            }
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.Black.copy(alpha = 0.58f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text(
                text = participant.displayName,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun LiveKitVideoSurface(
    videoTrack: VideoTrack,
    mirror: Boolean,
    callManager: LiveKitCallManager,
    modifier: Modifier = Modifier
) {
    var rendererRef by remember { mutableStateOf<TextureViewRenderer?>(null) }

    DisposableEffect(videoTrack, rendererRef) {
        val r = rendererRef
        if (r != null) {
            runCatching { videoTrack.addRenderer(r) }
        }
        onDispose {
            if (r != null) {
                runCatching { videoTrack.removeRenderer(r) }
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureViewRenderer(ctx).apply {
                setMirror(mirror)
                callManager.initRenderer(this)
                rendererRef = this
            }
        },
        update = { view ->
            view.setMirror(mirror)
            if (rendererRef !== view) {
                rendererRef = view
            }
        }
    )
}

@Composable
private fun CallDockButton(
    active: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (active) Color.White else Color(0xFF2A3942),
        modifier = Modifier.size(50.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) Color(0xFF0B1014) else Color.White,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}
