package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppPreferences
import com.example.data.CustomTagDef
import com.example.data.Customer
import com.example.data.LedgerTransaction
import com.example.data.ReminderItem
import com.example.data.SavingGoal
import com.example.data.TagConfig
import com.example.data.mapToCustomTag
import androidx.fragment.app.FragmentActivity
import com.example.ui.components.BiometricAuthHelper
import com.example.ui.components.ClydeCard
import com.example.ui.components.ClydeCircleButton
import com.example.ui.components.ClydeFloatingSheet
import com.example.ui.components.ClydePillButton
import com.example.ui.components.NeuSegmentedToggle
import com.example.ui.components.NeuSwitch
import com.example.ui.components.NeuThemeTogglePill
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.THEME_PALETTES
import com.example.ui.theme.neuGlow
import com.example.ui.theme.neuInset
import com.example.ui.theme.neuRaised
import com.example.util.DEFAULT_DUE_TAGS
import com.example.util.DEFAULT_PAYMENT_TAGS
import com.example.util.FeedbackEngine
import com.example.util.ReceiptGenerator
import com.example.util.SUPPORTED_CURRENCIES
import com.example.util.TAG_COLOR_SWATCHES
import com.example.util.TAG_ICON_KEYS
import com.example.util.parseHexColor
import com.example.util.tagIconVector
import java.util.UUID

@Composable
fun SettingsScreen(
    ownerName: String,
    ownerEmail: String,
    ownerPhotoUrl: String,
    isGuestMode: Boolean = false,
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
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 126.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Settings", style = MaterialTheme.typography.headlineLarge)
                NeuThemeTogglePill(
                    isDark = prefs.darkMode,
                    onToggle = { onUpdatePrefs { p -> p.copy(darkMode = !p.darkMode) } }
                )
            }
        }

        // Owner Profile Card
        item {
            ClydeCard(cornerRadius = 32.dp, contentPadding = 22.dp) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .neuInset(offset = 2.5.dp, blur = 5.dp, isCircle = true),
                        contentAlignment = Alignment.Center
                    ) {
                        if (ownerPhotoUrl.isNotBlank()) {
                            AsyncImage(ownerPhotoUrl, ownerName, modifier = Modifier.fillMaxSize().clip(CircleShape))
                        } else {
                            Text(ownerName.take(2).uppercase(), style = MaterialTheme.typography.titleLarge, color = ext.accent, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ownerName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(ownerEmail.ifBlank { "Google Account" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ClydeCircleButton(SolarIcons.Edit, "Edit Name", { showEditName = true })
                }
                Spacer(Modifier.height(18.dp))
                ClydePillButton(
                    text = if (isGuestMode) "Exit Guest Mode" else "Sign Out",
                    onClick = onSignOut,
                    secondary = true,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "sign_out_btn"
                )
            }
        }

        // Appearance & Theme
        item {
            Text("APPEARANCE", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.6.sp, color = ext.accent)
        }
        item {
            ClydeCard(cornerRadius = 30.dp, contentPadding = 0.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)) {
                    Text(
                        "Theme Palette",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    // Flush left/right alignment with siblings while horizontal padding lets shadows breathe inside card bounds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        THEME_PALETTES.forEach { pal ->
                            val active = prefs.paletteKey == pal.key
                            Box(
                                modifier = Modifier
                                    .then(
                                        if (active) Modifier.neuGlow(
                                            glowColor = pal.accent,
                                            offsetY = 2.dp,
                                            blur = 9.dp,
                                            alpha = if (ext.isDark) 0.18f else 0.22f,
                                            isCircle = true
                                        )
                                        else Modifier.neuRaised(
                                            cornerRadius = 20.dp,
                                            offset = 2.5.dp,
                                            blur = 6.dp,
                                            isCircle = true
                                        )
                                    )
                                    .clip(CircleShape)
                                    .background(if (active) pal.accent else ext.neuSurface)
                                    .clickable { onUpdatePrefs { p -> p.copy(paletteKey = pal.key) } }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = pal.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                        Spacer(Modifier.height(6.dp))
                        Text("Accent Intensity (${(prefs.themeIntensity * 100).toInt()}%)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(value = prefs.themeIntensity, onValueChange = { v -> onUpdatePrefs { p -> p.copy(themeIntensity = v) } }, valueRange = 0.45f..1f)

                        Spacer(Modifier.height(10.dp))
                        Text("Display Font", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        NeuSegmentedToggle(
                            options = listOf("studio" to "Bricolage", "classic" to "Outfit"),
                            selectedKey = if (prefs.fontPairing == "classic") "classic" else "studio",
                            onSelect = { onUpdatePrefs { p -> p.copy(fontPairing = it) } }
                        )
                        Spacer(Modifier.height(14.dp))
                        Text("Currency", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SUPPORTED_CURRENCIES.forEach { cur ->
                            FilterChip(
                                selected = prefs.currencyCode == cur.code,
                                onClick = { onUpdatePrefs { p -> p.copy(currencyCode = cur.code) } },
                                label = {
                                    Text(
                                        text = com.example.ui.theme.styledCurrencyAnnotated(
                                            text = "${cur.symbol} ${cur.code}",
                                            baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (prefs.currencyCode == cur.code) ext.accent else MaterialTheme.colorScheme.onSurface
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Interaction & Experience — Minimalist 2-column sculpted tile grid
        item {
            Text("EXPERIENCE", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.6.sp, color = ext.accent)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsToggleTile(
                        label = "Reminders",
                        icon = SolarIcons.Bell,
                        checked = prefs.showUpcomingReminders,
                        onToggle = { onUpdatePrefs { p -> p.copy(showUpcomingReminders = it) } },
                        modifier = Modifier.weight(1f)
                    )
                    SettingsToggleTile(
                        label = "Categories Chart",
                        icon = SolarIcons.ChartBars,
                        checked = prefs.showTagChart,
                        onToggle = { onUpdatePrefs { p -> p.copy(showTagChart = it) } },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsToggleTile(
                        label = "Haptics",
                        icon = SolarIcons.Volume,
                        checked = prefs.hapticsEnabled,
                        onToggle = { onUpdatePrefs { p -> p.copy(hapticsEnabled = it) } },
                        modifier = Modifier.weight(1f)
                    )
                    SettingsToggleTile(
                        label = "Swipe",
                        icon = SolarIcons.ArrowRight,
                        checked = prefs.swipeGestures,
                        onToggle = { onUpdatePrefs { p -> p.copy(swipeGestures = it) } },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsToggleTile(
                        label = "Keypad",
                        icon = SolarIcons.Card,
                        checked = prefs.customKeypad,
                        onToggle = { onUpdatePrefs { p -> p.copy(customKeypad = it) } },
                        modifier = Modifier.weight(1f)
                    )
                    SettingsToggleTile(
                        label = "Biometric Lock",
                        icon = SolarIcons.Fingerprint,
                        checked = prefs.biometricEnabled,
                        onToggle = { enable ->
                            if (enable) {
                                val host = context.findActivity() as? FragmentActivity
                                if (host != null && BiometricAuthHelper.canAuthenticate(host)) {
                                    BiometricAuthHelper.authenticate(
                                        activity = host,
                                        title = "Enable Biometric Lock",
                                        subtitle = "Confirm identity to protect CLYDE",
                                        onSuccess = { onUpdatePrefs { p -> p.copy(biometricEnabled = true) } },
                                        onError = {}
                                    )
                                } else {
                                    onUpdatePrefs { p -> p.copy(biometricEnabled = true) }
                                }
                            } else {
                                onUpdatePrefs { p -> p.copy(biometricEnabled = false) }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                ClydeCard(cornerRadius = 28.dp, contentPadding = 18.dp) {
                    ActionRow("Sound Effects", SolarIcons.Volume, prefs.soundProfile.replaceFirstChar { it.uppercase() }) { showSoundModal = true }
                    ActionRow("Categories", SolarIcons.Tag, "Due & Payment") { showManageTags = true }
                }
            }
        }

        // Maintenance & Backup
        item {
            Text("BACKUP & RECOVERY", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.6.sp, color = ext.accent)
        }
        item {
            ClydeCard(cornerRadius = 30.dp, contentPadding = 20.dp) {
                Text("${customers.count { !it.deleted }} accounts · ${transactions.size} entries · ${archived.size} archived", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                ToggleRow("Auto-Merge Old Statements", prefs.autoMergeStatements) { onUpdatePrefs { p -> p.copy(autoMergeStatements = it) } }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Keep Count", style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onUpdatePrefs { p -> p.copy(statementKeepCount = (p.statementKeepCount - 5).coerceAtLeast(5)) } }) { Text("-5") }
                        Text("${prefs.statementKeepCount}", fontWeight = FontWeight.Bold)
                        TextButton(onClick = { onUpdatePrefs { p -> p.copy(statementKeepCount = (p.statementKeepCount + 5).coerceAtMost(500)) } }) { Text("+5") }
                    }
                }
                Spacer(Modifier.height(10.dp))
                ClydePillButton("Export Backup (.json)", leadingIcon = SolarIcons.Download, onClick = {
                    val json = ReceiptGenerator.buildJsonBackup(customers, transactions, archived, goals, reminders)
                    ReceiptGenerator.shareJsonBackup(context, json)
                }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(16.dp))
                ActionRow("Trash (Deleted Accounts)", SolarIcons.Trash, "${deletedCustomers.size}") { showTrashModal = true }
                Spacer(Modifier.height(12.dp))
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (prefs.soundProfile == prof) ext.accentSoft else Color.Transparent)
                                .clickable {
                                    onUpdatePrefs { p -> p.copy(soundProfile = prof) }
                                    FeedbackEngine.playTone(prof, "confirm")
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        NeuSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SettingsToggleTile(
    label: String,
    icon: ImageVector,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
    val tint by animateColorAsState(
        targetValue = if (checked) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200),
        label = "tile_tint"
    )
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .then(
                if (checked) Modifier.neuRaised(cornerRadius = 24.dp, offset = 4.dp, blur = 10.dp)
                else Modifier.neuInset(cornerRadius = 24.dp, offset = 2.5.dp, blur = 6.dp)
            )
            .clip(shape)
            .clickable { onToggle(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                text = if (checked) "ON" else "OFF",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = tint
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (checked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActionRow(label: String, icon: ImageVector, trailing: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = LocalClydeColors.current.accent, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(SolarIcons.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    var newTagIcon by remember { mutableStateOf(TAG_ICON_KEYS.first()) }

    val defaults = if (tab == "due") DEFAULT_DUE_TAGS else DEFAULT_PAYMENT_TAGS
    val customForTab = customs.filter { it.type == tab }
    val selectedColor = parseHexColor(newTagColor)

    ClydeFloatingSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Categories", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) {
                    Icon(SolarIcons.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            NeuSegmentedToggle(
                options = listOf("due" to "Due", "payment" to "Payment"),
                selectedKey = tab,
                onSelect = { tab = it }
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuInset(cornerRadius = 24.dp, offset = 2.dp, blur = 5.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "New Category",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .neuRaised(offset = 2.dp, blur = 5.dp, isCircle = true),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = tagIconVector(newTagIcon),
                                    contentDescription = null,
                                    tint = selectedColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            OutlinedTextField(
                                value = newTagName,
                                onValueChange = { newTagName = it },
                                label = { Text("Category Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                enabled = newTagName.isNotBlank() && customForTab.size < 50,
                                onClick = {
                                    customs = customs + CustomTagDef(
                                        id = UUID.randomUUID().toString(),
                                        name = newTagName.trim(),
                                        type = tab,
                                        colorHex = newTagColor,
                                        iconKey = newTagIcon,
                                        isDefault = false
                                    )
                                    newTagName = ""
                                }
                            ) {
                                Text("Add", color = if (newTagName.isNotBlank()) ext.accent else ext.inkTertiary, fontWeight = FontWeight.Bold)
                            }
                        }

                        Text("Color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TAG_COLOR_SWATCHES.forEach { hex ->
                                val isSelected = newTagColor.equals(hex, ignoreCase = true)
                                val swatchColor = parseHexColor(hex)
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (isSelected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape).padding(3.dp)
                                            else Modifier
                                        )
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .clickable { newTagColor = hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(SolarIcons.Check, contentDescription = "Selected color", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        Text("Icon", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TAG_ICON_KEYS.forEach { key ->
                                val isSelected = newTagIcon == key
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) selectedColor.copy(alpha = 0.18f) else Color.Transparent)
                                        .then(
                                            if (isSelected) Modifier.border(1.5.dp, selectedColor, CircleShape)
                                            else Modifier.border(1.dp, ext.border.copy(alpha = 0.4f), CircleShape)
                                        )
                                        .clickable { newTagIcon = key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tagIconVector(key),
                                        contentDescription = key,
                                        tint = if (isSelected) selectedColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (customForTab.isNotEmpty()) {
                    item {
                        Text(
                            "CUSTOM",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp,
                            color = ext.accent,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(customForTab, key = { it.id }) { c ->
                        val catColor = parseHexColor(c.colorHex, ext.accent)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .neuRaised(cornerRadius = 20.dp, offset = 2.dp, blur = 6.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .neuInset(offset = 1.5.dp, blur = 4.dp, isCircle = true),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(tagIconVector(c.iconKey), contentDescription = null, tint = catColor, modifier = Modifier.size(18.dp))
                                }
                                Box(Modifier.size(8.dp).clip(CircleShape).background(catColor))
                                Text(c.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { customs = customs.filterNot { it.id == c.id } }) {
                                Icon(SolarIcons.Trash, "Delete category", tint = ext.danger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                item {
                    Text(
                        "DEFAULT",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.4.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(defaults, key = { it.id }) { tag ->
                    val hidden = if (tab == "due") disabledDue.contains(tag.id) else disabledPay.contains(tag.id)
                    val tagColor = parseHexColor(tag.colorHex, ext.accent)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuRaised(cornerRadius = 20.dp, offset = 2.dp, blur = 6.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .neuInset(offset = 1.5.dp, blur = 4.dp, isCircle = true),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(tagIconVector(tag.iconKey), contentDescription = null, tint = tagColor, modifier = Modifier.size(18.dp))
                            }
                            Box(Modifier.size(8.dp).clip(CircleShape).background(tagColor))
                            Text(tag.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        NeuSwitch(checked = !hidden, onCheckedChange = { show ->
                            if (tab == "due") disabledDue = if (show) disabledDue - tag.id else disabledDue + tag.id
                            else disabledPay = if (show) disabledPay - tag.id else disabledPay + tag.id
                        })
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                ClydePillButton("Cancel", secondary = true, onClick = onDismiss, modifier = Modifier.weight(1f))
                ClydePillButton(
                    text = "Save Categories",
                    onClick = { onSave(disabledDue.toList(), disabledPay.toList(), customs) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
