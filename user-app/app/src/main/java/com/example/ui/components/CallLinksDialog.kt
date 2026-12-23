package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ServerApiClient
import kotlinx.coroutines.launch
import org.json.JSONObject

data class ServerCallLink(
    val id: String,
    val code: String,
    val roomName: String,
    val title: String,
    val callType: String,
    val url: String
)

@Composable
fun CallLinksDialog(
    api: ServerApiClient,
    isAr: Boolean,
    onJoinRoom: (title: String, callType: String, roomName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var callType by remember { mutableStateOf("video") }
    var links by remember { mutableStateOf<List<ServerCallLink>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var creating by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun parseLinks(resp: JSONObject): List<ServerCallLink> {
        val arr = resp.optJSONArray("items") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    ServerCallLink(
                        id = o.optString("id"),
                        code = o.optString("code"),
                        roomName = o.optString("roomName"),
                        title = o.optString("title"),
                        callType = o.optString("callType", "video"),
                        url = o.optString("url")
                    )
                )
            }
        }
    }

    fun reload() {
        scope.launch {
            loading = true
            errorMsg = null
            runCatching { api.getJson("/api/call-links") }
                .onSuccess { links = parseLinks(it) }
                .onFailure { errorMsg = it.localizedMessage }
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "روابط المكالمات" else "Call Links", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text(if (isAr) "عنوان المكالمة (اختياري)" else "Call title (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("call_link_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = callType == "video",
                        onClick = { callType = "video" },
                        leadingIcon = { Icon(Icons.Rounded.Videocam, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isAr) "فيديو" else "Video") },
                        shape = RoundedCornerShape(999.dp)
                    )
                    FilterChip(
                        selected = callType == "voice",
                        onClick = { callType = "voice" },
                        leadingIcon = { Icon(Icons.Rounded.Call, null, modifier = Modifier.size(16.dp)) },
                        label = { Text(if (isAr) "صوت" else "Voice") },
                        shape = RoundedCornerShape(999.dp)
                    )
                }
                Button(
                    onClick = {
                        scope.launch {
                            creating = true
                            errorMsg = null
                            val body = JSONObject()
                                .put("callType", callType)
                                .put("title", title.trim().ifBlank {
                                    if (isAr) (if (callType == "video") "مكالمة فيديو" else "مكالمة صوتية")
                                    else (if (callType == "video") "Video Call" else "Voice Call")
                                })
                            runCatching { api.postJson("/api/call-links", body) }
                                .onSuccess {
                                    title = ""
                                    reload()
                                    Toast.makeText(
                                        context,
                                        if (isAr) "تم إنشاء رابط المكالمة" else "Call link created",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                .onFailure { errorMsg = it.localizedMessage }
                            creating = false
                        }
                    },
                    enabled = !creating,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.fillMaxWidth().testTag("create_server_call_link_btn")
                ) {
                    Text(
                        if (creating) (if (isAr) "جاري الإنشاء..." else "Creating...")
                        else (if (isAr) "إنشاء رابط جديد" else "Create new link")
                    )
                }
                errorMsg?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (loading) {
                    Row(modifier = Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                } else if (links.isEmpty()) {
                    Text(
                        if (isAr) "لا توجد روابط مكالمات نشطة بعد." else "No active call links yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(links, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            if (item.callType == "video") Icons.Rounded.Videocam else Icons.Rounded.Call,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.size(6.dp))
                                        Text(
                                            item.title,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cb.setPrimaryClip(ClipData.newPlainText("Call Link", item.url))
                                                Toast.makeText(context, if (isAr) "تم نسخ الرابط" else "Copied", Toast.LENGTH_SHORT).show()
                                            }
                                        ) { Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(18.dp)) }
                                        IconButton(
                                            onClick = {
                                                val share = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, "${item.title}\n${item.url}")
                                                }
                                                runCatching { context.startActivity(Intent.createChooser(share, item.title)) }
                                            }
                                        ) { Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(18.dp)) }
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    runCatching { api.deleteJson("/api/call-links/${item.code}") }
                                                    reload()
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        item.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    TextButton(
                                        onClick = {
                                            onDismiss()
                                            onJoinRoom(item.title, item.callType, item.roomName)
                                        },
                                        modifier = Modifier.align(Alignment.End)
                                    ) {
                                        Text(if (isAr) "انضم الآن" else "Join now")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isAr) "إغلاق" else "Close") }
        }
    )
}
