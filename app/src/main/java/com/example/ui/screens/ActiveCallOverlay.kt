package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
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
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "ring"
    )

    val mins = elapsedSec / 60
    val secs = elapsedSec % 60
    val timerText = "%02d:%02d".format(mins, secs)

    val statusText = when {
        call.isConnecting -> if (isAr) "جارٍ إنشاء غرفة LiveKit..." else "Connecting LiveKit room..."
        call.isLiveKitReady -> if (call.callType == "video") {
            if (isAr) "LiveKit فيديو جاهز • $timerText" else "LiveKit Video Ready • $timerText"
        } else {
            if (isAr) "LiveKit صوت جاهز • $timerText" else "LiveKit Voice Ready • $timerText"
        }
        else -> if (isAr) "سُجلت المكالمة • LiveKit غير مُفعّل" else "Call logged • LiveKit not configured"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B141A), Color(0xFF0E2925), Color(0xFF0B141A))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top encrypted / LiveKit header
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF1F2C34).copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = Color(0xFF25D366), modifier = Modifier.size(14.dp))
                        Text(
                            text = if (isAr) "مكالمة محمية عبر LiveKit" else "Protected via LiveKit",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE9EDEF)
                        )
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
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (call.isLiveKitReady) Color(0xFF25D366) else Color(0xFF8696A0)
                )
            }

            // Center pulsing avatar + room details
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(168.dp)) {
                    Box(
                        modifier = Modifier
                            .size(146.dp)
                            .scale(if (call.isConnecting || call.isLiveKitReady) ringScale else 1f)
                            .clip(CircleShape)
                            .background(Color(0xFF00A884).copy(alpha = 0.16f))
                            .border(1.5.dp, Color(0xFF25D366).copy(alpha = 0.45f), CircleShape)
                    )
                    InitialsAvatar(
                        name = call.peerName,
                        colorHex = if (call.callType == "video") "#008069" else "#00A884",
                        size = 112.dp
                    )
                }

                if (call.isLiveKitReady) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1F2C34).copy(alpha = 0.9f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color(0xFF25D366), modifier = Modifier.size(16.dp))
                                Text(
                                    text = call.roomName,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = Color(0xFF25D366),
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Text(
                                text = call.liveKitUrl,
                                fontFamily = JetBrainsMonoFamily,
                                color = Color(0xFF8696A0),
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (isAr) {
                                    "تم توقيع توكن LiveKit JWT بنجاح من خادمك. انسخ اسم الغرفة أو التوكن للانضمام من أي عميل LiveKit."
                                } else {
                                    "Signed LiveKit JWT issued by your server. Copy the room ID or token to join from any LiveKit client."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFAEBAC1),
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cb.setPrimaryClip(ClipData.newPlainText("LiveKit Room", call.roomName))
                                        Toast.makeText(context, if (isAr) "تم نسخ اسم الغرفة" else "Room copied", Toast.LENGTH_SHORT).show()
                                    },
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
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF25D366))
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isAr) "نسخ التوكن" else "Copy Token", style = MaterialTheme.typography.labelSmall)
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

            // Bottom WhatsApp-style call dock
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = Color(0xFF1F2C34).copy(alpha = 0.95f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CallDockButton(
                        active = speaker,
                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Speaker",
                        onClick = { speaker = !speaker }
                    )
                    CallDockButton(
                        active = cameraOn,
                        icon = if (cameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        contentDescription = "Camera",
                        onClick = { cameraOn = !cameraOn }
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
                        modifier = Modifier.size(58.dp)
                    ) {
                        IconButton(
                            onClick = onEndCall,
                            modifier = Modifier.testTag("active_call_end_button")
                        ) {
                            Icon(Icons.Rounded.CallEnd, contentDescription = "End Call", tint = Color.White, modifier = Modifier.size(28.dp))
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
                tint = if (active) Color(0xFF0B141A) else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
