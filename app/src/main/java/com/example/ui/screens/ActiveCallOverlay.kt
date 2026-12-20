package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import com.example.ui.DarkChatViewModel
import com.example.ui.components.InitialsAvatar
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

@Composable
fun ActiveCallOverlay(
    call: DarkChatViewModel.ActiveCallState,
    isAr: Boolean,
    onEndCall: () -> Unit
) {
    BackHandler { onEndCall() }
    val context = LocalContext.current

    var muted by remember { mutableStateOf(false) }
    var speaker by remember { mutableStateOf(call.callType == "video") }
    var cameraOn by remember { mutableStateOf(call.callType == "video") }
    var showTokenDetails by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }

    LaunchedEffect(call.isLiveKitReady, call.isConnecting) {
        if (!call.isConnecting && call.isLiveKitReady) {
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
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "ring"
    )

    val mins = elapsedSec / 60
    val secs = elapsedSec % 60
    val timerText = "%02d:%02d".format(mins, secs)

    val statusText = when {
        call.isConnecting -> if (isAr) "جارٍ إنشاء غرفة LiveKit..." else "Connecting LiveKit room..."
        call.isLiveKitReady -> if (call.callType == "video") {
            if (isAr) "فيديو LiveKit • $timerText" else "LiveKit Video • $timerText"
        } else {
            if (isAr) "صوت LiveKit • $timerText" else "LiveKit Voice • $timerText"
        }
        else -> if (isAr) "سُجلت المكالمة • LiveKit غير مُفعّل" else "Call logged • LiveKit not configured"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B1014), Color(0xFF0E2B22), Color(0xFF0B1014))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top WhatsApp-style bar (Collapse | Privacy pill | Share Room) + peer name
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = Color(0xFF1F2C34).copy(alpha = 0.72f), modifier = Modifier.size(48.dp)) {
                        IconButton(onClick = onEndCall) {
                            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = if (isAr) "إغلاق" else "Close", tint = Color.White)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF1F2C34).copy(alpha = 0.85f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = Color(0xFF21C063), modifier = Modifier.size(14.dp))
                            Text(
                                text = if (isAr) "إشارة LiveKit الموقّعة" else "Signed LiveKit Signaling",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE9EDEF)
                            )
                        }
                    }
                    Surface(shape = CircleShape, color = Color(0xFF1F2C34).copy(alpha = 0.72f), modifier = Modifier.size(48.dp)) {
                        IconButton(
                            onClick = {
                                val roomText = call.roomName.ifBlank { call.peerName }
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        if (isAr) "انضم لمكالمتي على Dark Chat — غرفة: $roomText" else "Join my Dark Chat call — room: $roomText"
                                    )
                                }
                                runCatching { context.startActivity(Intent.createChooser(share, if (isAr) "مشاركة الغرفة" else "Share room")) }
                            },
                            modifier = Modifier.testTag("active_call_share_button")
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = if (isAr) "مشاركة" else "Share", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = call.peerName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (call.isLiveKitReady) Color(0xFF21C063) else Color(0xFF8D9AA3)
                )
            }

            // Center large pulsing circular avatar + compact expandable room chip
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(196.dp)) {
                    Box(
                        modifier = Modifier
                            .size(172.dp)
                            .scale(if (call.isConnecting || call.isLiveKitReady) ringScale else 1f)
                            .clip(CircleShape)
                            .background(Color(0xFF21C063).copy(alpha = 0.14f))
                            .border(1.5.dp, Color(0xFF21C063).copy(alpha = 0.35f), CircleShape)
                    )
                    InitialsAvatar(
                        name = call.peerName,
                        colorHex = if (call.callType == "video") "#008069" else "#1DAA61",
                        size = 132.dp
                    )
                }

                if (call.isLiveKitReady) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF1F2C34).copy(alpha = 0.9f),
                        modifier = Modifier.clickable { showTokenDetails = !showTokenDetails }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFF21C063), modifier = Modifier.size(16.dp))
                            Text(
                                text = call.roomName,
                                fontFamily = JetBrainsMonoFamily,
                                color = Color(0xFFE9EDEF),
                                style = MaterialTheme.typography.labelMedium
                            )
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = Color(0xFF8D9AA3), modifier = Modifier.size(16.dp))
                        }
                    }

                    AnimatedVisibility(visible = showTokenDetails) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF1F2C34).copy(alpha = 0.95f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = call.liveKitUrl,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = Color(0xFF8D9AA3),
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("LiveKit Room", call.roomName))
                                            Toast.makeText(context, if (isAr) "تم نسخ اسم الغرفة" else "Room copied", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFE9EDEF))
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isAr) "نسخ الغرفة" else "Copy Room", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("LiveKit Token", call.liveKitToken))
                                            Toast.makeText(context, if (isAr) "تم نسخ توكن LiveKit" else "Token copied", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF21C063))
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isAr) "نسخ التوكن" else "Copy Token", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                } else if (!call.isConnecting && call.statusNote.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF2A3942).copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = call.statusNote,
                            color = Color(0xFFF5B749),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Bottom floating WhatsApp 5-button call dock
            Surface(
                shape = RoundedCornerShape(36.dp),
                color = Color(0xFF1F2C34).copy(alpha = 0.94f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CallDockButton(
                        active = showTokenDetails,
                        icon = Icons.Rounded.MoreHoriz,
                        contentDescription = if (isAr) "تفاصيل الغرفة" else "Room details",
                        onClick = { showTokenDetails = !showTokenDetails }
                    )
                    CallDockButton(
                        active = cameraOn,
                        icon = if (cameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        contentDescription = "Camera",
                        onClick = { cameraOn = !cameraOn }
                    )
                    CallDockButton(
                        active = speaker,
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Speaker",
                        onClick = { speaker = !speaker }
                    )
                    CallDockButton(
                        active = muted,
                        icon = if (muted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = "Mute",
                        onClick = { muted = !muted }
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFEA4335),
                        modifier = Modifier.size(56.dp)
                    ) {
                        IconButton(
                            onClick = onEndCall,
                            modifier = Modifier.testTag("active_call_end_button")
                        ) {
                            Icon(Icons.Rounded.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }
    }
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
        modifier = Modifier.size(52.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) Color(0xFF0B1014) else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
