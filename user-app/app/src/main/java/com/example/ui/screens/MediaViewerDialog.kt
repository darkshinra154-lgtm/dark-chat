package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.SecurityUtils
import com.example.data.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full-screen authenticated media viewer supporting images, documents, and
 * View Once enforcement (FLAG_SECURE on Android + server-side 410 Gone lock).
 */
@Composable
fun MediaViewerDialog(
    message: ChatMessage,
    isAr: Boolean,
    onDownloadMedia: suspend (String) -> Result<Pair<ByteArray, String>>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    // Enable FLAG_SECURE when viewing View Once media
    DisposableEffect(message.viewOnce) {
        if (message.viewOnce && activity != null) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (message.viewOnce && activity != null) {
                activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var imageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var mimeType by remember { mutableStateOf(message.mediaMime) }

    LaunchedEffect(message.mediaId) {
        if (message.mediaId.isBlank()) {
            loading = false
            errorMsg = if (isAr) "لا يوجد ملف مرفق بهذه الرسالة." else "No media attached."
            return@LaunchedEffect
        }
        val res = onDownloadMedia(message.mediaId)
        res.onSuccess { (bytes, ct) ->
            imageBytes = bytes
            if (ct.isNotBlank()) mimeType = ct
            loading = false
        }.onFailure { err ->
            errorMsg = err.localizedMessage ?: if (isAr) "تعذر فتح الملف." else "Could not open media."
            loading = false
        }
    }

    val decodedBitmap = remember(imageBytes, mimeType) {
        val bytes = imageBytes
        if (bytes != null && mimeType.startsWith("image/")) {
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        } else null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B1014))
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 16.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(
                        text = message.mediaName.ifBlank { message.senderName },
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1
                    )
                    if (message.viewOnce) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = Color(0xFF21C063), modifier = Modifier.size(13.dp))
                            Text(
                                text = if (isAr) "عرض لمرة واحدة • حظر اللقطات مفعّل" else "View Once • Screenshots blocked",
                                color = Color(0xFF21C063),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                if (!message.viewOnce && imageBytes != null) {
                    IconButton(onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, message.mediaName.ifBlank { message.body })
                        }
                        runCatching { context.startActivity(Intent.createChooser(share, "Share")) }
                            .onFailure { Toast.makeText(context, "Share unavailable", Toast.LENGTH_SHORT).show() }
                    }) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share", tint = Color.White)
                    }
                }
            }

            // Center content
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    loading -> CircularProgressIndicator(color = Color(0xFF21C063))
                    errorMsg != null -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF12181C),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(36.dp))
                                Text(errorMsg.orEmpty(), color = Color.White, textAlign = TextAlign.Center)
                                Button(shape = RoundedCornerShape(999.dp), onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") }
                            }
                        }
                    }
                    decodedBitmap != null -> {
                        Image(
                            bitmap = decodedBitmap.asImageBitmap(),
                            contentDescription = message.mediaName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 72.dp)
                        )
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF12181C),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, tint = Color(0xFF21C063), modifier = Modifier.size(48.dp))
                                Text(message.mediaName.ifBlank { "Document" }, color = Color.White, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "$mimeType • ${SecurityUtils.formatBytes(message.mediaSize.takeIf { it > 0 } ?: (imageBytes?.size?.toLong() ?: 0L))}",
                                    color = Color.LightGray,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = if (isAr) "تم التحقق من الملف وتنزيله بنجاح." else "File verified and downloaded successfully.",
                                    color = Color(0xFF21C063),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            if (message.viewOnce && !loading && errorMsg == null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 26.dp, start = 20.dp, end = 20.dp)
                ) {
                    Text(
                        text = if (isAr) "لن تتمكن من إعادة فتح هذه الوسائط بعد الإغلاق (لا يمنع التصوير بكاميرا خارجية)."
                        else "Cannot reopen after closing (cannot block external cameras).",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
