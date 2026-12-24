package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.THEME_PALETTES
import com.example.util.*
import java.util.UUID

@Composable
fun SettingsScreen(
    ownerName: String,
    ownerEmail: String,
    ownerPhotoUrl: String,
    prefs: AppPreferences,
    customers: List<Customer>,
    transactions: List<LedgerTransaction>,
    archived: List<LedgerTransaction>,
    goals: List<SavingGoal>,
    reminders: List<ReminderItem>,
    tagConfig: TagConfig?,
    onUpdatePrefs: ((AppPreferences) -> AppPreferences) -> Unit,
    onUpdateDisplayName: (String) -> Unit,
    onSaveTags: (List<String>, List<String>, List<CustomTagDef>) -> Unit,
    onRestoreCustomer: (Customer) -> Unit,
    onDeleteCustomerPermanently: (String) -> Unit,
    onEmptyTrash: (List<Customer>) -> Unit,
    onFactoryReset: () -> Unit,
    onSignOut: () -> Unit
) {
    val ext = LocalClydeColors.current
    val context = LocalContext.current
    val deletedCustomers = remember(customers) { customers.filter { it.deleted } }

    var showEditName by remember { mutableStateOf(false) }
    var showSoundModal by remember { mutableStateOf(false) }
    var showManageTags by remember { mutableStateOf(false) }
    var showTrashModal by remember { mutableStateOf(false) }
    var showFactoryReset by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text("Settings", style = MaterialTheme.typography.headlineLarge) }

        // Owner Profile Card
        item {
            ClydeCard(cornerRadius = 28.dp, contentPadding = 18.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(modifier = Modifier.size(56.dp).clip(CircleShape).background(ext.accentSoft), contentAlignment = Alignment.Center) {
                        if (ownerPhotoUrl.isNotBlank()) {
                            AsyncImage(ownerPhotoUrl, ownerName, modifier = Modifier.fillMaxSize())
                        } else {
                            Text(ownerName.take(2).uppercase(), style = MaterialTheme.typography.titleLarge, color = ext.accentDeep, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ownerName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(ownerEmail.ifBlank { "Google Account" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ClydeCircleButton(Icons.Rounded.Edit, "Edit Name", { showEditName = true })
                }
                Spacer(Modifier.height(12.dp))
                ClydePillButton("Sign Out", onClick = onSignOut, secondary = true, modifier = Modifier.fillMaxWidth(), testTag = "sign_out_btn")
            }
        }

        // Section 1: Appearance & Theme
        item { Text("Appearance & Theme", style = MaterialTheme.typography.titleMedium, color = ext.accent) }
        item {
            ClydeCard(cornerRadius = 26.dp, contentPadding = 16.dp) {
                ToggleRow("Dark Mode", prefs.darkMode) { onUpdatePrefs { p -> p.copy(darkMode = it) } }
                Spacer(Modifier.height(10.dp))
                Text("Theme Palette", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    THEME_PALETTES.forEach { pal ->
                        val active = prefs.paletteKey == pal.key
                        Surface(
                            shape = CircleShape,
                            color = if (active) pal.accent else ext.mutedPill,
                            modifier = Modifier.clip(CircleShape).clickable { onUpdatePrefs { p -> p.copy(paletteKey = pal.key) } }
                        ) {
                            Text(pal.label, style = MaterialTheme.typography.labelMedium, color = if (active) Color.White else MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Accent Intensity (${(prefs.themeIntensity * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(value = prefs.themeIntensity, onValueChange = { v -> onUpdatePrefs { p -> p.copy(themeIntensity = v) } }, valueRange = 0.4f..1f)

                Spacer(Modifier.height(6.dp))
                Text("Font Pairing", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = prefs.fontPairing == "studio", onClick = { onUpdatePrefs { p -> p.copy(fontPairing = "studio") } }, label = { Text("Studio (Outfit)") })
                    FilterChip(selected = prefs.fontPairing == "classic", onClick = { onUpdatePrefs { p -> p.copy(fontPairing = "classic") } }, label = { Text("Classic (Jakarta)") })
                }
                ToggleRow("Monospace Numerals", prefs.monoNumbers) { onUpdatePrefs { p -> p.copy(monoNumbers = it) } }

                Spacer(Modifier.height(6.dp))
                Text("Currency", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SUPPORTED_CURRENCIES.forEach { cur ->
                        FilterChip(selected = prefs.currencyCode == cur.code, onClick = { onUpdatePrefs { p -> p.copy(currencyCode = cur.code) } }, label = { Text("${cur.symbol} ${cur.code}") })
                    }
                }
                ToggleRow("CLYDE Receipt Watermark", prefs.showWatermark) { onUpdatePrefs { p -> p.copy(showWatermark = it) } }
            }
        }

        // Section 2: Interaction & Security
        item { Text("Interaction & Experience", style = MaterialTheme.typography.titleMedium, color = ext.accent) }
        item {
            ClydeCard(cornerRadius = 26.dp, contentPadding = 16.dp) {
                ActionRow("Sound Effects & Acoustics", Icons.Rounded.GraphicEq, prefs.soundProfile.replaceFirstChar { it.uppercase() }) { showSoundModal = true }
                ActionRow("Manage Tags", Icons.Rounded.Style, "Due & Payment") { showManageTags = true }
                ToggleRow("Upcoming Reminders on Home", prefs.showUpcomingReminders) { onUpdatePrefs { p -> p.copy(showUpcomingReminders = it) } }
                ToggleRow("Tag Intelligence Donut Chart", prefs.showTagChart) { onUpdatePrefs { p -> p.copy(showTagChart = it) } }
                ToggleRow("Haptic Feedback", prefs.hapticsEnabled) { onUpdatePrefs { p -> p.copy(hapticsEnabled = it) } }
                ToggleRow("Swipe Gestures on Accounts", prefs.swipeGestures) { onUpdatePrefs { p -> p.copy(swipeGestures = it) } }
                ToggleRow("Custom Calculator Keypad", prefs.customKeypad) { onUpdatePrefs { p -> p.copy(customKeypad = it) } }
                ToggleRow("Phonetic Bangla Search", prefs.phoneticSearch) { onUpdatePrefs { p -> p.copy(phoneticSearch = it) } }
            }
        }

        // Section 3: Maintenance & Backup
        item { Text("Maintenance & Backup", style = MaterialTheme.typography.titleMedium, color = ext.accent) }
        item {
            ClydeCard(cornerRadius = 26.dp, contentPadding = 16.dp) {
                Text("${customers.count { !it.deleted }} accounts · ${transactions.size} entries · ${archived.size} archived", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                ToggleRow("Auto-Merge Old Statements", prefs.autoMergeStatements) { onUpdatePrefs { p -> p.copy(autoMergeStatements = it) } }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Keep Count", style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onUpdatePrefs { p -> p.copy(statementKeepCount = (p.statementKeepCount - 5).coerceAtLeast(5)) } }) { Text("-5") }
                        Text("${prefs.statementKeepCount}", fontWeight = FontWeight.Bold)
                        TextButton(onClick = { onUpdatePrefs { p -> p.copy(statementKeepCount = (p.statementKeepCount + 5).coerceAtMost(500)) } }) { Text("+5") }
                    }
                }
                Spacer(Modifier.height(6.dp))
                ClydePillButton("Export Full Backup (.json)", leadingIcon = Icons.Rounded.Download, onClick = {
                    val json = ReceiptGenerator.buildJsonBackup(customers, transactions, archived, goals, reminders)
                    ReceiptGenerator.shareJsonBackup(context, json)
                }, modifier = Modifier.fillMaxWidth())
            }
        }

        // Section 4: App & Recovery
        item { Text("Recovery", style = MaterialTheme.typography.titleMedium, color = ext.danger) }
        item {
            ClydeCard(cornerRadius = 26.dp, contentPadding = 16.dp) {
                ActionRow("Trash (Deleted Accounts)", Icons.Rounded.DeleteOutline, "${deletedCustomers.size} items") { showTrashModal = true }
                Spacer(Modifier.height(8.dp))
                ClydePillButton("Factory Reset Data", onClick = { showFactoryReset = true }, containerColor = ext.danger, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (showEditName) {
        var name by remember { mutableStateOf(ownerName) }
        AlertDialog(
            onDismissRequest = { showEditName = false },
            title = { Text("Edit Display Name") },
            text = { OutlinedTextField(name, { name = it }, label = { Text("Owner Name") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = { onUpdateDisplayName(name); showEditName = false }) { Text("Save", color = ext.accent) }
            },
            dismissButton = { TextButton(onClick = { showEditName = false }) { Text("Cancel") } }
        )
    }

    if (showSoundModal) {
        AlertDialog(
            onDismissRequest = { showSoundModal = false },
            title = { Text("Sound & Acoustics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleRow("Sound Effects", prefs.soundEnabled) { onUpdatePrefs { p -> p.copy(soundEnabled = it) } }
                    listOf("studio", "soft", "mechanical", "glass").forEach { prof ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (prefs.soundProfile == prof) ext.accentSoft else Color.Transparent).clickable {
                                onUpdatePrefs { p -> p.copy(soundProfile = prof) }
                                FeedbackEngine.playTone(prof, "confirm")
                            }.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(prof.replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.SemiBold)
                            Text("Preview", color = ext.accent, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSoundModal = false }) { Text("Done") } }
        )
    }

    if (showManageTags) {
        ManageTagsDialog(
            tagConfig = tagConfig,
            onDismiss = { showManageTags = false },
            onSave = { disDue, disPay, customs ->
                onSaveTags(disDue, disPay, customs)
                showManageTags = false
            }
        )
    }

    if (showTrashModal) {
        AlertDialog(
            onDismissRequest = { showTrashModal = false },
            title = { Text("Trash (${deletedCustomers.size})") },
            text = {
                if (deletedCustomers.isEmpty()) {
                    Text("Trash is empty.")
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(deletedCustomers, key = { it.id }) { c ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(c.name, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onRestoreCustomer(c) }) { Text("Restore", color = ext.positive) }
                                TextButton(onClick = { onDeleteCustomerPermanently(c.id) }) { Text("Purge", color = ext.danger) }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (deletedCustomers.isNotEmpty()) {
                    TextButton(onClick = { onEmptyTrash(deletedCustomers); showTrashModal = false }) {
                        Text("Empty Trash", color = ext.danger)
                    }
                }
            },
            dismissButton = { TextButton(onClick = { showTrashModal = false }) { Text("Close") } }
        )
    }

    if (showFactoryReset) {
        var confirmText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFactoryReset = false },
            title = { Text("Factory Reset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Type RESET to permanently wipe all accounts, transactions, goals, and reminders.")
                    OutlinedTextField(confirmText, { confirmText = it }, label = { Text("Type RESET") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(enabled = confirmText == "RESET", onClick = {
                    onFactoryReset()
                    showFactoryReset = false
                }) { Text("Wipe Everything", color = if (confirmText == "RESET") ext.danger else MaterialTheme.colorScheme.onSurfaceVariant) }
            },
            dismissButton = { TextButton(onClick = { showFactoryReset = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ActionRow(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, trailing: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = LocalClydeColors.current.accent, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ManageTagsDialog(
    tagConfig: TagConfig?,
    onDismiss: () -> Unit,
    onSave: (List<String>, List<String>, List<CustomTagDef>) -> Unit
) {
    val ext = LocalClydeColors.current
    var tab by remember { mutableStateOf("due") }
    var disabledDue by remember { mutableStateOf(tagConfig?.disabledDueTags.orEmpty().toSet()) }
    var disabledPay by remember { mutableStateOf(tagConfig?.disabledPaymentTags.orEmpty().toSet()) }
    var customs by remember { mutableStateOf(tagConfig?.customTags.orEmpty().map(::mapToCustomTag)) }
    var newTagName by remember { mutableStateOf("") }
    var newTagColor by remember { mutableStateOf(TAG_COLOR_SWATCHES.first()) }
    var newTagIcon by remember { mutableStateOf("receipt") }

    val defaults = if (tab == "due") DEFAULT_DUE_TAGS else DEFAULT_PAYMENT_TAGS

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Tags") },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = tab == "due", onClick = { tab = "due" }, label = { Text("Due") })
                        FilterChip(selected = tab == "payment", onClick = { tab = "payment" }, label = { Text("Payment") })
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(newTagName, { newTagName = it }, label = { Text("New Tag Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            if (newTagName.isNotBlank() && customs.count { it.type == tab } < 50) {
                                customs = customs + CustomTagDef(UUID.randomUUID().toString(), newTagName.trim(), tab, newTagColor, newTagIcon, false)
                                newTagName = ""
                            }
                        }) { Text("Add", color = ext.accent) }
                    }
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TAG_COLOR_SWATCHES.forEach { hex ->
                            Box(
                                modifier = Modifier.size(24.dp).clip(CircleShape).background(parseHexColor(hex)).clickable { newTagColor = hex }
                            )
                        }
                    }
                }
                items(defaults, key = { it.id }) { tag ->
                    val hidden = if (tab == "due") disabledDue.contains(tag.id) else disabledPay.contains(tag.id)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tag.name)
                        Switch(checked = !hidden, onCheckedChange = { show ->
                            if (tab == "due") disabledDue = if (show) disabledDue - tag.id else disabledDue + tag.id
                            else disabledPay = if (show) disabledPay - tag.id else disabledPay + tag.id
                        })
                    }
                }
                items(customs.filter { it.type == tab }, key = { it.id }) { c ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(parseHexColor(c.colorHex)))
                            Text(c.name)
                        }
                        IconButton(onClick = { customs = customs.filterNot { it.id == c.id } }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete tag", tint = ext.danger, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(disabledDue.toList(), disabledPay.toList(), customs) }) {
                Text("Save", color = ext.accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
