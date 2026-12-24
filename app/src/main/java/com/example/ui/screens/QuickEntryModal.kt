package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.OutfitFamily
import com.example.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickEntryModal(
    prefs: AppPreferences,
    customers: List<Customer>,
    recentTransactions: List<LedgerTransaction>,
    tagsForType: (String) -> List<CustomTagDef>,
    preselectedCustomerId: String?,
    onDismiss: () -> Unit,
    onCreateCustomerInline: (String, (String) -> Unit) -> Unit,
    onConfirm: (Customer, String, Double, String, String, String, String) -> Unit
) {
    val ext = LocalClydeColors.current
    val context = LocalContext.current
    val activeCustomers = remember(customers) { customers.filterNot { it.deleted } }

    var step by remember { mutableStateOf("input") } // "input" | "review"
    var type by remember { mutableStateOf("due") } // "due" | "payment"
    var amountStr by remember { mutableStateOf("0") }
    var selectedCustomerId by remember {
        mutableStateOf(preselectedCustomerId ?: activeCustomers.firstOrNull()?.id.orEmpty())
    }
    var quickCustName by remember { mutableStateOf("") }
    var showQuickCreate by remember { mutableStateOf(activeCustomers.isEmpty()) }
    var notes by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayIsoDate()) }
    var showDuplicateWarn by remember { mutableStateOf(false) }

    val availableTags = remember(type, tagsForType) { tagsForType(type) }
    var selectedTag by remember(type) { mutableStateOf(availableTags.firstOrNull()?.name ?: if (type == "payment") "Cash" else "Goods") }

    val selectedCustomer = activeCustomers.firstOrNull { it.id == selectedCustomerId }
    val amountVal = amountStr.toDoubleOrNull() ?: 0.0

    fun performSubmit() {
        val cust = selectedCustomer ?: return
        val iconKey = availableTags.firstOrNull { it.name == selectedTag }?.iconKey.orEmpty()
        FeedbackEngine.tap(context, prefs, "confirm")
        onConfirm(cust, type, amountVal, notes, selectedTag, iconKey, date)
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Header (Aave_iOS_51 / 53 style)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step == "review") {
                    ClydeCircleButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", { step = "input" })
                } else {
                    Text(
                        if (type == "payment") "Record Payment" else "Add Due",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (step == "review") {
                    Text("Review", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                ClydeCircleButton(Icons.Rounded.Close, "Close", onDismiss, testTag = "close_quick_entry_btn")
            }

            if (step == "input") {
                // Sliding Due / Payment Switcher
                Row(
                    modifier = Modifier.fillMaxWidth().clip(CircleShape).background(ext.mutedPill).padding(4.dp)
                ) {
                    listOf("due" to "Due Given", "payment" to "Payment In").forEach { (k, label) ->
                        val active = type == k
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable {
                                    type = k
                                    FeedbackEngine.tap(context, prefs, "toggle")
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                color = when {
                                    !active -> MaterialTheme.colorScheme.onSurfaceVariant
                                    k == "payment" -> ext.positive
                                    else -> ext.accent
                                }
                            )
                        }
                    }
                }

                // Giant Bold Aave Display Amount
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${currencySymbol(prefs.currencyCode)}$amountStr",
                        fontFamily = OutfitFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 48.sp,
                        letterSpacing = (-1.5).sp,
                        color = if (type == "payment") ext.positive else MaterialTheme.colorScheme.onSurface
                    )
                }

                // Quick Increment Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    listOf(100, 500, 1000, 5000).forEach { inc ->
                        Surface(
                            shape = CircleShape,
                            color = ext.mutedPill,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .clip(CircleShape)
                                .clickable {
                                    val next = amountVal + inc
                                    amountStr = if (next % 1.0 == 0.0) next.toLong().toString() else next.toString()
                                    FeedbackEngine.tap(context, prefs, "keypad")
                                }
                        ) {
                            Text("+$inc", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }

                // Custom Calculator Keypad (Aave_iOS_51)
                if (prefs.customKeypad) {
                    CustomCalcKeypad(
                        onKey = { key ->
                            FeedbackEngine.tap(context, prefs, "keypad")
                            amountStr = when {
                                key == "." && amountStr.contains(".") -> amountStr
                                amountStr == "0" && key != "." -> key
                                amountStr.length >= 10 -> amountStr
                                else -> amountStr + key
                            }
                        },
                        onBackspace = {
                            FeedbackEngine.tap(context, prefs, "keypad")
                            amountStr = if (amountStr.length <= 1) "0" else amountStr.dropLast(1)
                        }
                    )
                } else {
                    OutlinedTextField(
                        value = if (amountStr == "0") "" else amountStr,
                        onValueChange = { amountStr = it.ifEmpty { "0" } },
                        label = { Text("Amount") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Bottom Dual Pill Buttons (Aave_iOS_51: secondary + primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ClydePillButton(
                        text = if (type == "payment") "Full Due" else "Clear",
                        secondary = true,
                        onClick = {
                            if (type == "payment" && selectedCustomer != null && selectedCustomer.outstandingDue > 0) {
                                amountStr = String.format("%.2f", selectedCustomer.outstandingDue).removeSuffix(".00")
                            } else amountStr = "0"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ClydePillButton(
                        text = "Continue",
                        enabled = amountVal > 0.0,
                        onClick = { step = "review" },
                        modifier = Modifier.weight(1f),
                        testTag = "quick_entry_continue_btn"
                    )
                }
            } else {
                // Step 2: Review & Slide to Confirm (Aave_iOS_53)
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    HeroAmountText(
                        amount = amountVal,
                        currencyCode = prefs.currencyCode,
                        localeKey = prefs.numberLocale,
                        fontSize = 44.sp,
                        color = if (type == "payment") ext.positive else MaterialTheme.colorScheme.onSurface
                    )
                }

                // Account Picker Chips + Inline Quick Create
                Text("Account", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeCustomers.forEach { c ->
                        FilterChip(
                            selected = c.id == selectedCustomerId,
                            onClick = { selectedCustomerId = c.id; showQuickCreate = false },
                            label = { Text(c.name) }
                        )
                    }
                    AssistChip(onClick = { showQuickCreate = !showQuickCreate }, label = { Text("+ New") })
                }
                if (showQuickCreate) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(quickCustName, { quickCustName = it }, label = { Text("New Account Name") }, singleLine = true, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            if (quickCustName.isNotBlank()) {
                                onCreateCustomerInline(quickCustName.trim()) { newId ->
                                    selectedCustomerId = newId
                                    showQuickCreate = false
                                    quickCustName = ""
                                }
                            }
                        }) { Text("Add", color = ext.accent) }
                    }
                }

                // Tag Picker
                Text("Category Tag", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableTags.forEach { t ->
                        FilterChip(
                            selected = selectedTag == t.name,
                            onClick = { selectedTag = t.name },
                            label = { Text(t.name) }
                        )
                    }
                }

                // Date Shortcuts + Notes
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(selected = date == todayIsoDate(), onClick = { date = todayIsoDate() }, label = { Text("Today") })
                    FilterChip(selected = date == yesterdayIsoDate(), onClick = { date = yesterdayIsoDate() }, label = { Text("Yesterday") })
                    OutlinedTextField(notes, { notes = it }, label = { Text("Note") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                }

                Spacer(Modifier.height(4.dp))
                SlideToConfirmBar(
                    label = if (type == "payment") "Slide to Record Payment" else "Slide to Add Due",
                    enabled = selectedCustomer != null && amountVal > 0.0,
                    accentColor = if (type == "payment") ext.positive else ext.accent,
                    onConfirmed = {
                        val cust = selectedCustomer ?: return@SlideToConfirmBar
                        val now = System.currentTimeMillis()
                        val isDup = recentTransactions.any {
                            it.customerId == cust.id &&
                                it.type == type &&
                                it.amount == amountVal &&
                                (now - it.timestampMs) < 120_000L
                        }
                        if (isDup) showDuplicateWarn = true else performSubmit()
                    }
                )
            }
        }
    }

    if (showDuplicateWarn) {
        AlertDialog(
            onDismissRequest = { showDuplicateWarn = false },
            title = { Text("Possible Duplicate Entry") },
            text = { Text("You just recorded ${formatMoney(amountVal, prefs.currencyCode, prefs.numberLocale)} for ${selectedCustomer?.name.orEmpty()}. Save anyway?") },
            confirmButton = {
                TextButton(onClick = { showDuplicateWarn = false; performSubmit() }) {
                    Text("Save Anyway", color = ext.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDuplicateWarn = false }) { Text("Cancel") }
            }
        )
    }
}
