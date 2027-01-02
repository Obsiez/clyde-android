package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPreferences
import com.example.data.CustomTagDef
import com.example.data.Customer
import com.example.data.LedgerTransaction
import com.example.ui.components.ClydeCircleButton
import com.example.ui.components.ClydeFloatingSheet
import com.example.ui.components.ClydePillButton
import com.example.ui.components.CustomCalcKeypad
import com.example.ui.components.HeroAmountText
import com.example.ui.components.NeuSegmentedToggle
import com.example.ui.components.SlideToConfirmBar
import com.example.ui.components.splitTakaRuns
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuInset
import com.example.util.FeedbackEngine
import com.example.util.currencySymbol
import com.example.util.formatMoney
import com.example.util.friendlyDate
import com.example.util.parseHexColor
import com.example.util.tagIconVector
import com.example.util.todayIsoDate
import com.example.util.yesterdayIsoDate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickEntryModal(
    prefs: AppPreferences,
    customers: List<Customer>,
    recentTransactions: List<LedgerTransaction>,
    dueTags: List<CustomTagDef>,
    paymentTags: List<CustomTagDef>,
    preselectedCustomerId: String?,
    onDismiss: () -> Unit,
    onCreateCustomerInline: (String, (String) -> Unit) -> Unit,
    onConfirm: (Customer, String, Double, String, String, String, String) -> Unit
) {
    val ext = LocalClydeColors.current
    val context = LocalContext.current
    val activeCustomers = remember(customers, preselectedCustomerId) {
        val list = customers.filterNot { it.deleted }
        if (!preselectedCustomerId.isNullOrBlank()) {
            val target = list.firstOrNull { it.id == preselectedCustomerId }
            if (target != null) listOf(target) + list.filterNot { it.id == preselectedCustomerId } else list
        } else list
    }

    var step by remember { mutableStateOf("input") }
    var type by remember { mutableStateOf("due") }
    var amountStr by remember { mutableStateOf("0") }
    var selectedCustomerId by remember {
        mutableStateOf(preselectedCustomerId?.takeIf { it.isNotBlank() }.orEmpty())
    }
    var quickCustName by remember { mutableStateOf("") }
    var showQuickCreate by remember { mutableStateOf(activeCustomers.isEmpty()) }
    var notes by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayIsoDate()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDuplicateWarn by remember { mutableStateOf(false) }

    val availableTags = remember(type, dueTags, paymentTags) {
        if (type == "payment") paymentTags else dueTags
    }
    var selectedTag by remember(type, availableTags) {
        mutableStateOf(availableTags.firstOrNull()?.name ?: if (type == "payment") "Cash" else "Goods")
    }

    val selectedCustomer = activeCustomers.firstOrNull { it.id == selectedCustomerId }
    val amountVal = amountStr.toDoubleOrNull() ?: 0.0

    fun performSubmit() {
        val cust = selectedCustomer ?: return
        val iconKey = availableTags.firstOrNull { it.name == selectedTag }?.iconKey.orEmpty()
        FeedbackEngine.tap(context, prefs, "confirm")
        onConfirm(cust, type, amountVal, notes, selectedTag, iconKey, date)
        onDismiss()
    }

    ClydeFloatingSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step == "review") {
                    ClydeCircleButton(SolarIcons.ArrowLeft, "Back", { step = "input" })
                    Text("Review", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        if (type == "payment") "Record Payment" else "Add Due",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                ClydeCircleButton(SolarIcons.Close, "Close", onDismiss, testTag = "close_quick_entry_btn")
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState == "review"
                    ((fadeIn(tween(200)) + slideInHorizontally(tween(240)) { if (forward) it / 4 else -it / 4 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { if (forward) -it / 4 else it / 4 }))
                        .using(SizeTransform(clip = false))
                },
                label = "quick_entry_step"
            ) { currentStep ->
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (currentStep == "input") {
                        NeuSegmentedToggle(
                            options = listOf("due" to "Due Given", "payment" to "Payment In"),
                            selectedKey = type,
                            onSelect = {
                                type = it
                                FeedbackEngine.tap(context, prefs, "toggle")
                            },
                            activeColor = if (type == "payment") ext.positive else ext.accent
                        )

                        // Single-line display readout with sibling Text runs so '৳' never wraps digits
                        val displayStr = "${currencySymbol(prefs.currencyCode)}$amountStr"
                        val readoutSize = when {
                            displayStr.length >= 12 -> 30.sp
                            displayStr.length >= 9 -> 36.sp
                            else -> 44.sp
                        }
                        val readoutColor = if (type == "payment") ext.positive else MaterialTheme.colorScheme.onSurface
                        val readoutRuns = remember(displayStr) { splitTakaRuns(displayStr) }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .neuInset(cornerRadius = 26.dp, offset = 3.dp, blur = 7.dp)
                                .padding(horizontal = 16.dp, vertical = 22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                readoutRuns.forEach { (segment, isTaka) ->
                                    Text(
                                        text = segment,
                                        fontFamily = if (isTaka) HindSiliguriFamily else ext.displayFont,
                                        fontSize = readoutSize,
                                        fontWeight = if (isTaka) FontWeight.Medium else FontWeight.Bold,
                                        color = readoutColor,
                                        letterSpacing = if (isTaka) 0.sp else (-1.0).sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        }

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

                        val showFullDue = type == "payment" && !preselectedCustomerId.isNullOrBlank()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ClydePillButton(
                                text = if (showFullDue) "Full Due" else "Clear",
                                secondary = true,
                                onClick = {
                                    if (showFullDue && selectedCustomer != null && selectedCustomer.outstandingDue > 0) {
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
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            HeroAmountText(
                                amount = amountVal,
                                currencyCode = prefs.currencyCode,
                                localeKey = prefs.numberLocale,
                                fontSize = 44.sp,
                                color = if (type == "payment") ext.positive else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Account", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                activeCustomers.forEach { c ->
                                    FilterChip(
                                        selected = c.id == selectedCustomerId,
                                        onClick = {
                                            selectedCustomerId = c.id
                                            showQuickCreate = false
                                        },
                                        label = {
                                            Text(
                                                text = c.name,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                                FilterChip(
                                    selected = showQuickCreate,
                                    onClick = { showQuickCreate = !showQuickCreate },
                                    label = { Text("+ New", maxLines = 1, softWrap = false) }
                                )
                            }
                            if (showQuickCreate) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        quickCustName,
                                        { quickCustName = it },
                                        label = { Text("New Account Name") },
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                        singleLine = true,
                                        shape = RoundedCornerShape(18.dp),
                                        modifier = Modifier.weight(1f)
                                    )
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
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                availableTags.forEach { t ->
                                    val tColor = parseHexColor(t.colorHex, ext.accent)
                                    FilterChip(
                                        selected = selectedTag == t.name,
                                        onClick = { selectedTag = t.name },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = tagIconVector(t.iconKey),
                                                contentDescription = null,
                                                tint = tColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = t.name,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            val today = remember { todayIsoDate() }
                            val yesterday = remember { yesterdayIsoDate() }
                            val isCustomDate = date != today && date != yesterday
                            Text("Date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = date == today,
                                    onClick = { date = today },
                                    label = { Text("Today", maxLines = 1, softWrap = false) }
                                )
                                FilterChip(
                                    selected = date == yesterday,
                                    onClick = { date = yesterday },
                                    label = { Text("Yesterday", maxLines = 1, softWrap = false) }
                                )
                                FilterChip(
                                    selected = isCustomDate,
                                    onClick = { showDatePicker = true },
                                    label = {
                                        Text(
                                            text = if (isCustomDate) friendlyDate(date) else "Custom Date",
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                )
                            }
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Notes (optional)") },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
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
        }
    }

    if (showDatePicker) {
        val todayUtc = remember {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            sdf.parse(todayIsoDate())?.time ?: System.currentTimeMillis()
        }
        val initialUtc = remember(date) {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            (sdf.parse(date)?.time ?: todayUtc).coerceAtMost(todayUtc)
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialUtc,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayUtc + 86_399_000L
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = datePickerState.selectedDateMillis
                    if (picked != null && picked <= todayUtc + 86_399_000L) {
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                        val iso = sdf.format(Date(picked))
                        date = if (iso > todayIsoDate()) todayIsoDate() else iso
                    }
                    showDatePicker = false
                }) {
                    Text("Select", color = ext.accent, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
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
