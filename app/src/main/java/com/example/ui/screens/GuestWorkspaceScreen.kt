package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.SyncDisabled
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.computeAuthDiagnostics
import com.example.ui.components.InitialsAvatar
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ThemeMode
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private enum class GuestTab(val activeIcon: ImageVector, val inactiveIcon: ImageVector) {
    NOTES(Icons.Rounded.StickyNote2, Icons.Outlined.ChatBubbleOutline),
    EXPLORE(Icons.Rounded.Explore, Icons.Outlined.Explore),
    SETTINGS(Icons.Rounded.Settings, Icons.Outlined.Settings)
}

private data class LocalGuestNote(
    val id: String,
    val body: String,
    val createdAt: Long,
    val pinned: Boolean = false,
    val isPoll: Boolean = false,
    val pollOptions: List<String> = emptyList(),
    val selectedOption: Int = -1
)

private fun encodeNotes(notes: List<LocalGuestNote>): String {
    val arr = JSONArray()
    notes.forEach { n ->
        val obj = JSONObject()
        obj.put("id", n.id)
        obj.put("body", n.body)
        obj.put("createdAt", n.createdAt)
        obj.put("pinned", n.pinned)
        obj.put("isPoll", n.isPoll)
        val opts = JSONArray()
        n.pollOptions.forEach { opts.put(it) }
        obj.put("pollOptions", opts)
        obj.put("selectedOption", n.selectedOption)
        arr.put(obj)
    }
    return arr.toString()
}

private fun decodeNotes(raw: String): List<LocalGuestNote> {
    if (raw.isBlank()) return emptyList()
    return try {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val optsArr = obj.optJSONArray("pollOptions")
                val opts = buildList {
                    if (optsArr != null) {
                        for (j in 0 until optsArr.length()) add(optsArr.optString(j))
                    }
                }
                add(
                    LocalGuestNote(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        body = obj.optString("body", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        pinned = obj.optBoolean("pinned", false),
                        isPoll = obj.optBoolean("isPoll", false),
                        pollOptions = opts,
                        selectedOption = obj.optInt("selectedOption", -1)
                    )
                )
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun formatGuestRichText(text: String): AnnotatedString {
    val regex = Regex("(\\*[^*]+\\*|_[^_]+_|`[^`]+`)")
    return buildAnnotatedString {
        var cursor = 0
        regex.findAll(text).forEach { m ->
            if (m.range.first > cursor) append(text.substring(cursor, m.range.first))
            val token = m.value
            when {
                token.startsWith("*") && token.endsWith("*") -> {
                    val start = length
                    append(token.substring(1, token.length - 1))
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
                }
                token.startsWith("_") && token.endsWith("_") -> {
                    val start = length
                    append(token.substring(1, token.length - 1))
                    addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
                }
                token.startsWith("`") && token.endsWith("`") -> {
                    val start = length
                    append(token.substring(1, token.length - 1))
                    addStyle(SpanStyle(fontFamily = JetBrainsMonoFamily), start, length)
                }
                else -> append(token)
            }
            cursor = m.range.last + 1
        }
        if (cursor < text.length) append(text.substring(cursor))
    }
}

private val GuestAvatarPalette = listOf("#0EA5E9", "#10B981", "#8B5CF6", "#F59E0B", "#EF4444", "#EC4899")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestWorkspaceScreen(
    guestName: String,
    guestAvatarColor: String,
    persistedNotesJson: String,
    themeMode: ThemeMode,
    language: AppLanguage,
    onSaveNotesJson: (String) -> Unit,
    onUpdateGuestProfile: (String, String) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onRequestSignIn: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val isArabic = language == AppLanguage.AR

    var currentTab by remember { mutableStateOf(GuestTab.NOTES) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf("") }
    var showPollDialog by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var editingName by remember(guestName) { mutableStateOf(guestName.ifBlank { strings.guestDefaultName }) }
    var selectedColor by remember(guestAvatarColor) { mutableStateOf(guestAvatarColor) }

    val notes = remember { mutableStateListOf<LocalGuestNote>() }
    var initializedFromStore by remember { mutableStateOf(false) }
    LaunchedEffect(persistedNotesJson) {
        if (!initializedFromStore) {
            notes.clear()
            notes.addAll(decodeNotes(persistedNotesJson))
            initializedFromStore = true
        }
    }

    fun persist() {
        onSaveNotesJson(encodeNotes(notes.toList()))
    }

    BackHandler(enabled = currentTab != GuestTab.NOTES) {
        currentTab = GuestTab.NOTES
    }

    val filteredNotes = remember(notes.toList(), searchQuery) {
        val q = searchQuery.trim()
        val list = if (q.isEmpty()) notes.toList()
        else notes.filter { it.body.contains(q, ignoreCase = true) || it.pollOptions.any { o -> o.contains(q, ignoreCase = true) } }
        list.sortedWith(compareByDescending<LocalGuestNote> { it.pinned }.thenBy { it.createdAt })
    }

    val listState = rememberLazyListState()
    LaunchedEffect(filteredNotes.size) {
        if (filteredNotes.isNotEmpty() && searchQuery.isBlank()) {
            listState.animateScrollToItem(filteredNotes.lastIndex)
        }
    }

    val effectiveName = guestName.ifBlank { strings.guestDefaultName }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                    title = {
                        Text(
                            text = when (currentTab) {
                                GuestTab.NOTES -> strings.guestNotesTitle
                                GuestTab.EXPLORE -> strings.guestExploreCloudTitle
                                GuestTab.SETTINGS -> strings.tabSettings
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        if (currentTab == GuestTab.NOTES) {
                            IconButton(
                                onClick = { searchOpen = !searchOpen; if (!searchOpen) searchQuery = "" },
                                modifier = Modifier.testTag("guest_search_toggle")
                            ) {
                                Icon(Icons.Outlined.Search, contentDescription = strings.searchPlaceholder)
                            }
                            if (notes.isNotEmpty()) {
                                IconButton(
                                    onClick = { showClearConfirm = true },
                                    modifier = Modifier.testTag("guest_clear_notes")
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.guestClearNotes)
                                }
                            }
                        }
                    }
                )
                // Honest local-guest banner
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SyncDisabled,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.guestBannerTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = strings.guestBannerBody,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        TextButton(
                            onClick = onRequestSignIn,
                            modifier = Modifier.testTag("guest_banner_sign_in")
                        ) {
                            Text(strings.guestSignInNow, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.navigationBarsPadding(),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                GuestTab.entries.forEach { tab ->
                    val label = when (tab) {
                        GuestTab.NOTES -> strings.guestTabNotes
                        GuestTab.EXPLORE -> strings.guestTabExplore
                        GuestTab.SETTINGS -> strings.tabSettings
                    }
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (currentTab == tab) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = label
                            )
                        },
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("guest_nav_${tab.name.lowercase()}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            when (currentTab) {
                GuestTab.NOTES -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (searchOpen) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text(strings.searchMessagesHint) },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = strings.close)
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }

                        if (filteredNotes.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(72.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.StickyNote2,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = strings.guestNotesEmpty,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                items(filteredNotes, key = { it.id }) { note ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (note.pinned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            if (note.pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                            else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = timeFmt.format(Date(note.createdAt)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = {
                                                            val idx = notes.indexOfFirst { it.id == note.id }
                                                            if (idx >= 0) {
                                                                notes[idx] = notes[idx].copy(pinned = !notes[idx].pinned)
                                                                persist()
                                                            }
                                                        }
                                                    ) {
                                                        Icon(
                                                            imageVector = if (note.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                                            contentDescription = strings.pin,
                                                            tint = if (note.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                            cb.setPrimaryClip(ClipData.newPlainText("Note", note.body))
                                                            Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                                                        }
                                                    ) {
                                                        Icon(Icons.Outlined.ContentCopy, contentDescription = strings.copy, modifier = Modifier.size(18.dp))
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            notes.removeAll { it.id == note.id }
                                                            persist()
                                                        }
                                                    ) {
                                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }

                                            if (note.isPoll) {
                                                Text(
                                                    text = note.body,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                note.pollOptions.forEachIndexed { optIdx, opt ->
                                                    val chosen = note.selectedOption == optIdx
                                                    Surface(
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = if (chosen) MaterialTheme.colorScheme.primaryContainer
                                                        else MaterialTheme.colorScheme.surface,
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (chosen) MaterialTheme.colorScheme.primary
                                                            else MaterialTheme.colorScheme.outlineVariant
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable {
                                                                val idx = notes.indexOfFirst { it.id == note.id }
                                                                if (idx >= 0) {
                                                                    notes[idx] = notes[idx].copy(selectedOption = optIdx)
                                                                    persist()
                                                                }
                                                            }
                                                    ) {
                                                        Column(modifier = Modifier.padding(10.dp)) {
                                                            Text(
                                                                text = opt,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal
                                                            )
                                                            Spacer(Modifier.height(4.dp))
                                                            LinearProgressIndicator(
                                                                progress = { if (chosen) 1f else 0f },
                                                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Text(
                                                    text = formatGuestRichText(note.body),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Composer toolbar
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(onClick = { draft += " *${if (isArabic) "عريض" else "bold"}*" }) {
                                        Icon(Icons.Outlined.FormatBold, contentDescription = "Bold", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { draft += " _${if (isArabic) "مائل" else "italic"}_" }) {
                                        Icon(Icons.Outlined.FormatItalic, contentDescription = "Italic", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { draft += " `${if (isArabic) "كود" else "code"}`" }) {
                                        Icon(Icons.Outlined.Code, contentDescription = "Code", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { showPollDialog = true },
                                        modifier = Modifier.testTag("guest_poll_button")
                                    ) {
                                        Icon(Icons.Outlined.Poll, contentDescription = strings.pollTitle, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = draft,
                                        onValueChange = { draft = it },
                                        placeholder = { Text(strings.typeMessage, maxLines = 1) },
                                        shape = RoundedCornerShape(22.dp),
                                        maxLines = 4,
                                        modifier = Modifier.weight(1f).testTag("guest_note_input")
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                val clean = draft.trim()
                                                if (clean.isNotEmpty()) {
                                                    notes.add(
                                                        LocalGuestNote(
                                                            id = UUID.randomUUID().toString(),
                                                            body = clean,
                                                            createdAt = System.currentTimeMillis()
                                                        )
                                                    )
                                                    draft = ""
                                                    persist()
                                                }
                                            }
                                            .testTag("guest_send_button")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = strings.send,
                                                tint = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                GuestTab.EXPLORE -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(strings.guestExploreCloudTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(strings.guestExploreCloudBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Button(
                                        onClick = onRequestSignIn,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("guest_explore_sign_in")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(strings.guestSignInNow)
                                    }
                                }
                            }
                        }
                        val cloudItems = listOf(
                            Triple(Icons.Outlined.ChatBubbleOutline, strings.tabChats, if (isArabic) "محادثات فورية ومجموعات برموز دعوة آمنة وتصويت حي" else "Real-time 1:1 chats, invite-code groups, and live polls"),
                            Triple(Icons.Outlined.AutoStories, strings.tabUpdates, if (isArabic) "حالات 24 ساعة وقنوات بث عامة موثّقة" else "24-hour statuses and verified public broadcast channels"),
                            Triple(Icons.Outlined.Diversity3, strings.tabCommunities, if (isArabic) "مجتمعات مترابطة وإعلانات مركزية ومجموعات مرتبطة" else "Connected communities with announcements and linked groups"),
                            Triple(Icons.Outlined.Call, strings.tabCalls, if (isArabic) "سجل مكالمات متزامن عبر Firestore" else "Synced call history backed by Firestore")
                        )
                        items(cloudItems) { (icon, title, desc) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                GuestTab.SETTINGS -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        InitialsAvatar(name = effectiveName, colorHex = selectedColor, size = 54.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(effectiveName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(strings.guestBannerTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    OutlinedTextField(
                                        value = editingName,
                                        onValueChange = { editingName = it.take(32) },
                                        label = { Text(strings.guestNameLabel) },
                                        leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(strings.avatarColorLabel, style = MaterialTheme.typography.labelMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        GuestAvatarPalette.forEach { hex ->
                                            val c = remember(hex) { Color(android.graphics.Color.parseColor(hex)) }
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(c)
                                                    .border(
                                                        width = if (selectedColor.equals(hex, ignoreCase = true)) 3.dp else 0.dp,
                                                        color = if (selectedColor.equals(hex, ignoreCase = true)) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                                        shape = CircleShape
                                                    )
                                                    .clickable { selectedColor = hex }
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            onUpdateGuestProfile(editingName.ifBlank { strings.guestDefaultName }, selectedColor)
                                            Toast.makeText(context, strings.savedSuccess, Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(strings.save)
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(strings.appearanceSection, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = language == AppLanguage.AR,
                                            onClick = { onSetLanguage(AppLanguage.AR) },
                                            label = { Text("العربية RTL") },
                                            leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                        FilterChip(
                                            selected = language == AppLanguage.EN,
                                            onClick = { onSetLanguage(AppLanguage.EN) },
                                            label = { Text("English LTR") },
                                            leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = themeMode == ThemeMode.DARK,
                                            onClick = { onSetThemeMode(ThemeMode.DARK) },
                                            label = { Text(strings.themeDark) },
                                            leadingIcon = { Icon(Icons.Rounded.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                        FilterChip(
                                            selected = themeMode == ThemeMode.LIGHT,
                                            onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                                            label = { Text(strings.themeLight) },
                                            leadingIcon = { Icon(Icons.Rounded.LightMode, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                        )
                                        FilterChip(
                                            selected = themeMode == ThemeMode.SYSTEM,
                                            onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                                            label = { Text(strings.themeSystem) }
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { showDiagnostics = true },
                                    modifier = Modifier.fillMaxWidth().height(50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Outlined.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.authDiagnosticsBtn)
                                }
                                Button(
                                    onClick = onRequestSignIn,
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("guest_exit_to_auth"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(strings.guestExitToAuth)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPollDialog) {
        var question by remember { mutableStateOf("") }
        var opt1 by remember { mutableStateOf("") }
        var opt2 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPollDialog = false },
            title = { Text(strings.pollTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text(strings.pollQuestionLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = opt1,
                        onValueChange = { opt1 = it },
                        label = { Text("${strings.pollOptionHint} 1") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = opt2,
                        onValueChange = { opt2 = it },
                        label = { Text("${strings.pollOptionHint} 2") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val opts = listOf(opt1.trim(), opt2.trim()).filter { it.isNotEmpty() }
                    if (question.isNotBlank() && opts.size >= 2) {
                        notes.add(
                            LocalGuestNote(
                                id = UUID.randomUUID().toString(),
                                body = question.trim(),
                                createdAt = System.currentTimeMillis(),
                                isPoll = true,
                                pollOptions = opts
                            )
                        )
                        persist()
                        showPollDialog = false
                    }
                }) { Text(strings.create) }
            },
            dismissButton = {
                TextButton(onClick = { showPollDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(strings.guestClearNotes) },
            text = { Text(if (isArabic) "هل تريد حذف جميع الملاحظات المحلية المحفوظة على هذا الجهاز؟" else "Delete all local notes saved on this device?") },
            confirmButton = {
                Button(onClick = {
                    notes.clear()
                    persist()
                    showClearConfirm = false
                }) { Text(strings.delete) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showDiagnostics) {
        val diag = remember(showDiagnostics) { computeAuthDiagnostics(context) }
        AlertDialog(
            onDismissRequest = { showDiagnostics = false },
            title = { Text(strings.authDiagnosticsTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Package: ${diag.packageName}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                    Text("SHA-1: ${diag.sha1Fingerprint}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                    Text("Project ID: ${diag.projectId}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                    Text("Auth Domain: ${diag.authDomain}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                    Text("DB: ${diag.databaseId}", style = MaterialTheme.typography.bodySmall, fontFamily = JetBrainsMonoFamily)
                    Text("WebClientId: ${if (diag.hasWebClientId) diag.maskedWebClientId else "MISSING"}", style = MaterialTheme.typography.bodySmall)
                    Text("Platform: ${diag.androidVersion}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val report = buildString {
                        appendLine("Package: ${diag.packageName}")
                        appendLine("SHA-1: ${diag.sha1Fingerprint}")
                        appendLine("ProjectId: ${diag.projectId}")
                        appendLine("AuthDomain: ${diag.authDomain}")
                        appendLine("DB: ${diag.databaseId}")
                        appendLine("WebClientId: ${if (diag.hasWebClientId) "OK (${diag.maskedWebClientId})" else "MISSING"}")
                        appendLine("Platform: ${diag.androidVersion}")
                    }
                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cb.setPrimaryClip(ClipData.newPlainText("Dark Chat Diagnostics", report))
                    Toast.makeText(context, strings.copiedMsg, Toast.LENGTH_SHORT).show()
                }) { Text(strings.copyBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showDiagnostics = false }) { Text(strings.close) }
            }
        )
    }
}
