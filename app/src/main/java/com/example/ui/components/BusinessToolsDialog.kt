package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BusinessAutomationConfig
import com.example.data.BusinessProfileData
import com.example.data.CatalogItem
import com.example.data.ChatLabel
import java.util.UUID

private enum class BizTab { PROFILE, CATALOG, AUTOMATION, LABELS }

@Composable
fun BusinessToolsDialog(
    profile: BusinessProfileData,
    catalog: List<CatalogItem>,
    automation: BusinessAutomationConfig,
    labels: List<ChatLabel>,
    isAr: Boolean,
    onSaveProfile: (BusinessProfileData) -> Unit,
    onSaveCatalog: (List<CatalogItem>) -> Unit,
    onSaveAutomation: (BusinessAutomationConfig) -> Unit,
    onSaveLabels: (List<ChatLabel>) -> Unit,
    onShareCatalogItem: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(BizTab.PROFILE) }

    // Profile drafts
    var bizName by remember(profile) { mutableStateOf(profile.businessName) }
    var bizCategory by remember(profile) { mutableStateOf(profile.category) }
    var bizDesc by remember(profile) { mutableStateOf(profile.description) }
    var bizAddress by remember(profile) { mutableStateOf(profile.address) }
    var bizWebsite by remember(profile) { mutableStateOf(profile.website) }
    var bizHours by remember(profile) { mutableStateOf(profile.hours) }

    // Catalog drafts
    var itemName by remember { mutableStateOf("") }
    var itemPrice by remember { mutableStateOf("") }
    var itemCurrency by remember { mutableStateOf("USD") }
    var itemDesc by remember { mutableStateOf("") }

    // Automation drafts
    var greetOn by remember(automation) { mutableStateOf(automation.greetingEnabled) }
    var greetText by remember(automation) { mutableStateOf(automation.greetingMessage) }
    var awayOn by remember(automation) { mutableStateOf(automation.awayEnabled) }
    var awayText by remember(automation) { mutableStateOf(automation.awayMessage) }
    var awayHours by remember(automation) { mutableStateOf(automation.awayHoursNote) }

    // Labels drafts
    var labelName by remember { mutableStateOf("") }
    val labelPalette = remember { listOf("#21C063", "#53BDEB", "#F5C451", "#EA4335", "#8B5CF6", "#EC4899") }
    var labelColor by remember { mutableStateOf(labelPalette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Storefront, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(if (isAr) "أدوات الأعمال" else "Business Tools", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        BizTab.PROFILE to (if (isAr) "الملف" else "Profile"),
                        BizTab.CATALOG to (if (isAr) "الكتالوج (${catalog.size})" else "Catalog (${catalog.size})"),
                        BizTab.AUTOMATION to (if (isAr) "ردود آلية" else "Auto Replies"),
                        BizTab.LABELS to (if (isAr) "التصنيفات" else "Labels")
                    ).forEach { (t, lbl) ->
                        FilterChip(
                            selected = tab == t,
                            onClick = { tab = t },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                            shape = RoundedCornerShape(999.dp)
                        )
                    }
                }

                when (tab) {
                    BizTab.PROFILE -> {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = bizName,
                                onValueChange = { bizName = it },
                                label = { Text(if (isAr) "اسم النشاط التجاري" else "Business name") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("biz_name_input")
                            )
                            OutlinedTextField(
                                value = bizCategory,
                                onValueChange = { bizCategory = it },
                                label = { Text(if (isAr) "الفئة (مثل: متجر، تقنية، خدمات)" else "Category") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bizDesc,
                                onValueChange = { bizDesc = it },
                                label = { Text(if (isAr) "وصف النشاط" else "Description") },
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bizAddress,
                                onValueChange = { bizAddress = it },
                                label = { Text(if (isAr) "العنوان" else "Address") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bizWebsite,
                                onValueChange = { bizWebsite = it },
                                label = { Text(if (isAr) "الموقع الإلكتروني" else "Website") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bizHours,
                                onValueChange = { bizHours = it },
                                label = { Text(if (isAr) "ساعات العمل" else "Business hours") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onSaveProfile(
                                        profile.copy(
                                            businessName = bizName.trim(),
                                            category = bizCategory.trim(),
                                            description = bizDesc.trim(),
                                            address = bizAddress.trim(),
                                            website = bizWebsite.trim(),
                                            hours = bizHours.trim()
                                        )
                                    )
                                    Toast.makeText(context, if (isAr) "تم حفظ ملف العمل" else "Business profile saved", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isAr) "حفظ ملف العمل" else "Save Business Profile")
                            }
                        }
                    }
                    BizTab.CATALOG -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = itemName,
                                onValueChange = { itemName = it },
                                label = { Text(if (isAr) "اسم المنتج أو الخدمة" else "Item or service name") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = itemPrice,
                                    onValueChange = { itemPrice = it },
                                    label = { Text(if (isAr) "السعر" else "Price") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = itemCurrency,
                                    onValueChange = { itemCurrency = it.take(5).uppercase() },
                                    label = { Text(if (isAr) "العملة" else "Currency") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.width(96.dp)
                                )
                            }
                            OutlinedTextField(
                                value = itemDesc,
                                onValueChange = { itemDesc = it },
                                label = { Text(if (isAr) "وصف مختصر" else "Short description") },
                                maxLines = 2,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = {
                                    if (itemName.isNotBlank()) {
                                        val created = CatalogItem(
                                            id = UUID.randomUUID().toString(),
                                            name = itemName.trim(),
                                            price = itemPrice.trim().ifBlank { "0" },
                                            currency = itemCurrency.trim().ifBlank { "USD" },
                                            description = itemDesc.trim()
                                        )
                                        onSaveCatalog(listOf(created) + catalog)
                                        itemName = ""
                                        itemPrice = ""
                                        itemDesc = ""
                                    }
                                },
                                enabled = itemName.isNotBlank(),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "إضافة للكتالوج" else "Add to Catalog")
                            }
                            LazyColumn(modifier = Modifier.heightIn(max = 180.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(catalog, key = { it.id }) { item ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Outlined.Inventory2, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    "${item.price} ${item.currency}${if (item.description.isNotBlank()) " • ${item.description}" else ""}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(onClick = {
                                                val card = buildString {
                                                    append("🛍️ *${item.name}*\n")
                                                    append("💰 ${item.price} ${item.currency}")
                                                    if (item.description.isNotBlank()) append("\n${item.description}")
                                                    if (bizName.isNotBlank()) append("\n— $bizName")
                                                }
                                                onShareCatalogItem(card)
                                            }) {
                                                Icon(Icons.Outlined.Share, contentDescription = if (isAr) "مشاركة" else "Share", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { onSaveCatalog(catalog.filterNot { it.id == item.id }) }) {
                                                Icon(Icons.Outlined.Delete, contentDescription = if (isAr) "حذف" else "Delete", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    BizTab.AUTOMATION -> {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Text(if (isAr) "رسالة الترحيب" else "Greeting message", fontWeight = FontWeight.SemiBold)
                                }
                                Switch(checked = greetOn, onCheckedChange = { greetOn = it })
                            }
                            OutlinedTextField(
                                value = greetText,
                                onValueChange = { greetText = it },
                                label = { Text(if (isAr) "نص رسالة الترحيب" else "Greeting template") },
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (isAr) "رسالة خارج أوقات العمل" else "Away message", fontWeight = FontWeight.SemiBold)
                                Switch(checked = awayOn, onCheckedChange = { awayOn = it })
                            }
                            OutlinedTextField(
                                value = awayText,
                                onValueChange = { awayText = it },
                                label = { Text(if (isAr) "نص رسالة الغياب" else "Away template") },
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = awayHours,
                                onValueChange = { awayHours = it },
                                label = { Text(if (isAr) "جدول التفعيل (مثال: 6م - 9ص)" else "Schedule note (e.g. 6PM - 9AM)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    onSaveAutomation(
                                        BusinessAutomationConfig(
                                            greetingEnabled = greetOn,
                                            greetingMessage = greetText.trim(),
                                            awayEnabled = awayOn,
                                            awayMessage = awayText.trim(),
                                            awayHoursNote = awayHours.trim()
                                        )
                                    )
                                    Toast.makeText(context, if (isAr) "تم حفظ القوالب الآلية" else "Templates saved", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isAr) "حفظ الإعدادات" else "Save Automation")
                            }
                        }
                    }
                    BizTab.LABELS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = labelName,
                                    onValueChange = { labelName = it.take(20) },
                                    label = { Text(if (isAr) "اسم التصنيف" else "Label name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        val clean = labelName.trim()
                                        if (clean.isNotEmpty()) {
                                            onSaveLabels(labels + ChatLabel(UUID.randomUUID().toString(), clean, labelColor))
                                            labelName = ""
                                        }
                                    },
                                    enabled = labelName.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(50.dp)
                                ) { Icon(Icons.Rounded.Add, contentDescription = null) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                labelPalette.forEach { hex ->
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(hex))
                                            .then(
                                                if (labelColor == hex) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                else Modifier
                                            )
                                            .clickable { labelColor = hex }
                                    )
                                }
                            }
                            LazyColumn(modifier = Modifier.heightIn(max = 220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(labels, key = { it.id }) { lbl ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Outlined.Label, contentDescription = null, tint = parseHexColor(lbl.colorHex), modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Text(lbl.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { onSaveLabels(labels.filterNot { it.id == lbl.id }) }) {
                                                Icon(Icons.Outlined.Delete, contentDescription = if (isAr) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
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
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إغلاق" else "Close")
            }
        }
    )
}
