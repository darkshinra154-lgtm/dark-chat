package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ServerApiClient

data class StickerItem(val id: String, val emoji: String, val label: String)
data class StickerPack(val id: String, val name: String, val stickers: List<StickerItem>)

private fun builtInStickerPacks(isAr: Boolean): List<StickerPack> = if (isAr) {
    listOf(
        StickerPack(
            id = "ar_greetings",
            name = "تحيات وردود",
            stickers = listOf(
                StickerItem("g1", "👋", "هلا والله"),
                StickerItem("g2", "🌹", "صباح الورد"),
                StickerItem("g3", "🌙", "مساء الخير"),
                StickerItem("g4", "👍", "تمام"),
                StickerItem("g5", "🙏", "شكراً لك"),
                StickerItem("g6", "❤️", "حبيبي"),
                StickerItem("g7", "🔥", "أسطوري"),
                StickerItem("g8", "🎉", "مبروك"),
                StickerItem("g9", "🤝", "اتفقنا")
            )
        ),
        StickerPack(
            id = "ar_moods",
            name = "تفاعلات",
            stickers = listOf(
                StickerItem("m1", "😂", "ههههه"),
                StickerItem("m2", "😎", "فخم"),
                StickerItem("m3", "🤩", "واو"),
                StickerItem("m4", "🤔", "ثواني"),
                StickerItem("m5", "😴", "بنام"),
                StickerItem("m6", "🚀", "يلا بينا"),
                StickerItem("m7", "💯", "صح عليك"),
                StickerItem("m8", "👏", "برافو"),
                StickerItem("m9", "☕", "قهوة")
            )
        )
    )
} else {
    listOf(
        StickerPack(
            id = "en_greetings",
            name = "Greetings",
            stickers = listOf(
                StickerItem("g1", "👋", "Hey!"),
                StickerItem("g2", "☀️", "Morning"),
                StickerItem("g3", "🌙", "Good night"),
                StickerItem("g4", "👍", "Got it"),
                StickerItem("g5", "🙏", "Thanks!"),
                StickerItem("g6", "❤️", "Love it"),
                StickerItem("g7", "🔥", "On fire"),
                StickerItem("g8", "🎉", "Congrats"),
                StickerItem("g9", "🤝", "Deal")
            )
        ),
        StickerPack(
            id = "en_moods",
            name = "Reactions",
            stickers = listOf(
                StickerItem("m1", "😂", "HAHA"),
                StickerItem("m2", "😎", "Cool"),
                StickerItem("m3", "🤩", "Awesome"),
                StickerItem("m4", "🤔", "Thinking"),
                StickerItem("m5", "🚀", "Let's go"),
                StickerItem("m6", "💯", "Facts"),
                StickerItem("m7", "👏", "Bravo"),
                StickerItem("m8", "☕", "Coffee"),
                StickerItem("m9", "😴", "Sleepy")
            )
        )
    )
}

@Composable
fun StickersPickerDialog(
    api: ServerApiClient,
    isAr: Boolean,
    onPickSticker: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val fallbackPacks = remember(isAr) { builtInStickerPacks(isAr) }
    var packs by remember { mutableStateOf<List<StickerPack>>(fallbackPacks) }
    var selectedPackIdx by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        loading = true
        runCatching { api.getJson("/api/stickers/packs") }
            .onSuccess { resp ->
                val arr = resp.optJSONArray("items")
                if (arr != null && arr.length() > 0) {
                    val serverPacks = buildList {
                        for (i in 0 until arr.length()) {
                            val p = arr.optJSONObject(i) ?: continue
                            val stArr = p.optJSONArray("stickers")
                            val items = buildList {
                                if (stArr != null) {
                                    for (j in 0 until stArr.length()) {
                                        val s = stArr.optJSONObject(j) ?: continue
                                        add(
                                            StickerItem(
                                                id = s.optString("id"),
                                                emoji = s.optString("emoji"),
                                                label = s.optString("label")
                                            )
                                        )
                                    }
                                }
                            }
                            if (items.isNotEmpty()) {
                                add(StickerPack(p.optString("id"), p.optString("name"), items))
                            }
                        }
                    }
                    packs = fallbackPacks + serverPacks
                }
            }
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("stickers_dialog"),
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                if (isAr) "الملصقات" else "Stickers",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    packs.forEachIndexed { idx, pack ->
                        FilterChip(
                            selected = idx == selectedPackIdx,
                            onClick = { selectedPackIdx = idx },
                            label = { Text(pack.name, fontWeight = FontWeight.SemiBold) },
                            shape = RoundedCornerShape(999.dp)
                        )
                    }
                }
                if (loading && packs.isEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                    }
                } else {
                    val activePack = packs.getOrNull(selectedPackIdx) ?: packs.first()
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp)
                    ) {
                        items(activePack.stickers, key = { "${activePack.id}_${it.id}" }) { st ->
                            val payload = if (st.label.isNotBlank()) "${st.emoji} ${st.label}" else st.emoji
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        onPickSticker(payload)
                                        onDismiss()
                                    }
                                    .padding(4.dp)
                            ) {
                                StickerArtwork(
                                    payload = payload,
                                    size = 86.dp,
                                    emojiSize = 36.sp,
                                    animateEntrance = false
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إغلاق" else "Close")
            }
        }
    )
}
