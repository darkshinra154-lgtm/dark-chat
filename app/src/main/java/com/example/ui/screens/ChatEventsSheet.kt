package com.example.ui.screens

import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import com.example.ui.components.WhatsAppHairlineDivider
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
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
                Column {
                    Text(
                        text = if (isAr) "أحداث المحادثة" else "Chat Events",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isAr) "${events.size} فعالية مجدولة" else "${events.size} scheduled events",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreate = true },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "جديد" else "New")
                }
            }

            if (events.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (isAr) "لا توجد أحداث مجدولة حالياً." else "No scheduled events yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val monthFmt = remember { SimpleDateFormat("MMM", Locale.getDefault()) }
                val dayFmt = remember { SimpleDateFormat("dd", Locale.getDefault()) }
                val timeFmt = remember { SimpleDateFormat("EEE • HH:mm", Locale.getDefault()) }

                events.forEach { ev ->
                    val myRsvp = ev.rsvps[currentUserId] ?: ""
                    val goingCount = ev.rsvps.values.count { it == "going" }
                    val maybeCount = ev.rsvps.values.count { it == "maybe" }
                    val eventDate = Date(ev.startsAt)

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Calendar Date Badge
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(54.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = monthFmt.format(eventDate).uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = dayFmt.format(eventDate),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ev.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = timeFmt.format(eventDate),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                IconButton(onClick = {
                                    val shareTxt = buildString {
                                        append(ev.title)
                                        append("\n")
                                        append(SimpleDateFormat("EEE, dd MMM yyyy • HH:mm", Locale.getDefault()).format(eventDate))
                                        if (ev.location.isNotBlank()) append("\n📍 ${ev.location}")
                                        if (ev.description.isNotBlank()) append("\n${ev.description}")
                                    }
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareTxt)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, if (isAr) "مشاركة الفعالية" else "Share Event"))
                                    }
                                }) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Share event", tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.LocationOn,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(ev.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (ev.description.isNotBlank()) {
                                Text(ev.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }

                            WhatsAppHairlineDivider()

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    Triple("going", if (isAr) "سأحضر" else "Going", goingCount),
                                    Triple("maybe", if (isAr) "ربما" else "Maybe", maybeCount),
                                    Triple("not_going", if (isAr) "لا" else "Can't", ev.rsvps.values.count { it == "not_going" })
                                ).forEach { (k, label, count) ->
                                    FilterChip(
                                        selected = myRsvp == k,
                                        onClick = {
                                            scope.launch {
                                                onRsvp(ev.id, k)
                                                reload()
                                            }
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        border = null,
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        ),
                                        label = {
                                            Text(
                                                text = if (count > 0) "$label ($count)" else label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (myRsvp == k) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        }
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
                                shape = RoundedCornerShape(999.dp),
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
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isAr) "عنوان الحدث" else "Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text(if (isAr) "المكان أو الرابط" else "Location or link") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(if (isAr) "التفاصيل" else "Description") },
                        maxLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = hoursOffset,
                        onValueChange = { hoursOffset = it.filter(Char::isDigit) },
                        label = { Text(if (isAr) "يبدأ بعد (ساعات)" else "Starts in (hours)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isAr) "السماح بإحضار ضيف إضافي" else "Allow extra guest", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = allowGuests, onCheckedChange = { allowGuests = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(999.dp),
                    onClick = {
                        val hrs = hoursOffset.toLongOrNull()?.coerceAtLeast(1L) ?: 24L
                        val startsAt = System.currentTimeMillis() + hrs * 3_600_000L
                        scope.launch {
                            onCreateEvent(title, desc, location, startsAt, allowGuests)
                                .onSuccess { reload() }
                                .onFailure { Toast.makeText(context, it.localizedMessage, Toast.LENGTH_SHORT).show() }
                            showCreate = false
                        }
                    }
                ) { Text(if (isAr) "إنشاء" else "Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text(if (isAr) "إلغاء" else "Cancel") } }
        )
    }
}
