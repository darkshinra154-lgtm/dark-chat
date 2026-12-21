package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ServerApiClient

data class StickerItem(val id: String, val emoji: String, val label: String)
data class StickerPack(val id: String, val name: String, val stickers: List<StickerItem>)

@Composable
fun StickersPickerDialog(
    api: ServerApiClient,
    isAr: Boolean,
    onPickSticker: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var packs by remember { mutableStateOf<List<StickerPack>>(emptyList()) }
    var selectedPackIdx by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        loading = true
        runCatching { api.getJson("/api/stickers/packs") }
            .onSuccess { resp ->
                val arr = resp.optJSONArray("items")
                if (arr != null) {
                    packs = buildList {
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
                            add(StickerPack(p.optString("id"), p.optString("name"), items))
                        }
                    }
                }
            }
        loading = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("stickers_dialog"),
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (isAr) "الملصقات" else "Stickers", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                when {
                    loading -> {
                        Row(modifier = Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                        }
                    }
                    packs.isEmpty() -> {
                        Text(
                            if (isAr) "تعذر تحميل حزم الملصقات من الخادم." else "Could not load sticker packs.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            packs.forEachIndexed { idx, pack ->
                                FilterChip(
                                    selected = idx == selectedPackIdx,
                                    onClick = { selectedPackIdx = idx },
                                    label = { Text(pack.name) },
                                    shape = RoundedCornerShape(999.dp)
                                )
                            }
                        }
                        val activePack = packs.getOrNull(selectedPackIdx) ?: packs.first()
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)
                        ) {
                            items(activePack.stickers, key = { it.id }) { st ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            val payload = if (st.label.isNotBlank()) "${st.emoji} ${st.label}" else st.emoji
                                            onPickSticker(payload)
                                            onDismiss()
                                        }
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
                                    ) {
                                        Text(st.emoji, fontSize = 26.sp)
                                        if (st.label.isNotBlank()) {
                                            Text(
                                                st.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }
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
