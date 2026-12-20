package com.example.ui.screens

import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ChatEvent
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatEventsSheet(
    conversationId: String,
    currentUserId: String,
    isAdmin: Boolean,
    isAr: Boolean,
    onLoadEvents: suspend () -> Result<List<ChatEvent>>,
    onCreateEvent: suspend (title: String, desc: String, location: String, startsAt: Long, allowGuests: Boolean) -> Result<ChatEvent>,
    onRsvp: suspend (eventId: String, status: String) -> Result<Unit>,
    onDelete: suspend (eventId: String) -> Result<Unit>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var events by remember { mutableStateOf<List<ChatEvent>>(emptyList()) }
    var showCreate by remember { mutableStateOf(false) }

    suspend fun reload() {
        onLoadEvents().onSuccess { events = it }
    }

    LaunchedEffect(conversationId) { reload() }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isAr) "أحداث المحادثة" else "Chat Events", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Button(onClick = { showCreate = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "حدث جديد" else "New Event")
                }
            }

            if (events.isEmpty()) {
                Text(
                    if (isAr) "لا توجد أحداث مجدولة حالياً." else "No scheduled events yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                val fmt = remember { SimpleDateFormat("EEE, dd MMM • HH:mm", Locale.getDefault()) }
                events.forEach { ev ->
                    val myRsvp = ev.rsvps[currentUserId] ?: ""
                    val goingCount = ev.rsvps.values.count { it == "going" }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(fmt.format(Date(ev.startsAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (ev.creatorUid == currentUserId || isAdmin) {
                                    IconButton(onClick = {
                                        scope.launch {
                                            onDelete(ev.id)
                                            reload()
                                        }
                                    }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            if (ev.location.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Outlined.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(ev.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (ev.description.isNotBlank()) {
                                Text(ev.description, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(if (isAr) "سيحضر: $goingCount" else "Going: $goingCount", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "going" to if (isAr) "سأحضر" else "Going",
                                    "maybe" to if (isAr) "ربما" else "Maybe",
                                    "not_going" to if (isAr) "لا" else "Can't"
                                ).forEach { (k, label) ->
                                    FilterChip(
                                        selected = myRsvp == k,
                                        onClick = {
                                            scope.launch {
                                                onRsvp(ev.id, k)
                                                reload()
                                            }
                                        },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val calIntent = Intent(Intent.ACTION_INSERT).apply {
                                        data = CalendarContract.Events.CONTENT_URI
                                        putExtra(CalendarContract.Events.TITLE, ev.title)
                                        putExtra(CalendarContract.Events.DESCRIPTION, ev.description)
                                        putExtra(CalendarContract.Events.EVENT_LOCATION, ev.location)
                                        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, ev.startsAt)
                                    }
                                    runCatching { context.startActivity(calIntent) }
                                        .onFailure { Toast.makeText(context, "Calendar app unavailable", Toast.LENGTH_SHORT).show() }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "إضافة لتقويم الجهاز" else "Add to Calendar")
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var hoursOffset by remember { mutableStateOf("24") }
        var allowGuests by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text(if (isAr) "إنشاء حدث جديد" else "Create Event") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (isAr) "عنوان الحدث" else "Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(if (isAr) "المكان أو الرابط" else "Location or link") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(if (isAr) "التفاصيل" else "Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = hoursOffset, onValueChange = { hoursOffset = it.filter(Char::isDigit) }, label = { Text(if (isAr) "يبدأ بعد (ساعات)" else "Starts in (hours)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (isAr) "السماح بإحضار ضيف إضافي" else "Allow extra guest", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = allowGuests, onCheckedChange = { allowGuests = it })
                    }
                }
            },
            confirmButton = {
                Button(enabled = title.isNotBlank(), onClick = {
                    val hrs = hoursOffset.toLongOrNull()?.coerceAtLeast(1L) ?: 24L
                    val startsAt = System.currentTimeMillis() + hrs * 3_600_000L
                    scope.launch {
                        onCreateEvent(title, desc, location, startsAt, allowGuests)
                            .onSuccess { reload() }
                            .onFailure { Toast.makeText(context, it.localizedMessage, Toast.LENGTH_SHORT).show() }
                        showCreate = false
                    }
                }) { Text(if (isAr) "إنشاء" else "Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(if (isAr) "إلغاء" else "Cancel") } }
        )
    }
}
