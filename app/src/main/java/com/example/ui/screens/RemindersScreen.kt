package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPreferences
import com.example.data.Customer
import com.example.data.ReminderItem
import com.example.data.SavingGoal
import com.example.ui.components.ClydeCard
import com.example.ui.components.ClydeCircleButton
import com.example.ui.components.ClydeEmptyState
import com.example.ui.components.ClydePillButton
import com.example.ui.components.NeuSegmentedToggle
import com.example.ui.components.NeuSwitch
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuInset
import com.example.ui.theme.neuRaised
import com.example.ui.theme.styledCurrencyAnnotated
import com.example.util.NotificationHelper
import com.example.util.formatMoney
import java.util.Calendar

private fun formatDdMmYyyy(day: Int, monthZeroIndexed: Int, year: Int): String =
    String.format("%02d-%02d-%04d", day, monthZeroIndexed + 1, year)

private fun isoToDdMmYyyy(raw: String): String {
    val parts = raw.trim().split("-")
    return if (parts.size == 3 && parts[0].length == 4) {
        "${parts[2]}-${parts[1]}-${parts[0]}"
    } else raw
}

@Composable
fun RemindersScreen(
    prefs: AppPreferences,
    customers: List<Customer>,
    goals: List<SavingGoal>,
    reminders: List<ReminderItem>,
    onAddReminder: (String, String, String, String, String, String, String, String, Long, Double) -> Unit,
    onToggle: (ReminderItem) -> Unit,
    onDelete: (String) -> Unit,
    onUpdatePrefs: ((AppPreferences) -> AppPreferences) -> Unit,
    onNotify: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val ext = LocalClydeColors.current
    val context = LocalContext.current
    val activeCustomers = remember(customers) { customers.filterNot { it.deleted } }
    val activeGoals = remember(goals) { goals.filter { it.status == "active" } }

    var reminderType by remember { mutableStateOf("customer") }
    var selectedCustomerId by remember { mutableStateOf("") }
    var selectedGoalId by remember { mutableStateOf("") }

    val initCal = remember { Calendar.getInstance() }
    var dueDate by remember {
        mutableStateOf(
            formatDdMmYyyy(
                initCal.get(Calendar.DAY_OF_MONTH),
                initCal.get(Calendar.MONTH),
                initCal.get(Calendar.YEAR)
            )
        )
    }
    var pickedHour by remember { mutableIntStateOf(9) }
    var pickedMinute by remember { mutableIntStateOf(0) }
    val alertTime = remember(pickedHour, pickedMinute) { NotificationHelper.formatTime12h(pickedHour, pickedMinute) }

    var emiDay by remember { mutableStateOf("5") }
    var installment by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    var deleteTarget by remember { mutableStateOf<ReminderItem?>(null) }
    var detailTarget by remember { mutableStateOf<ReminderItem?>(null) }
    var pendingPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingPermissionAction?.invoke()
        } else {
            onNotify("Notification permission denied")
        }
        pendingPermissionAction = null
    }

    fun runWithNotifPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            pendingPermissionAction = action
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    fun openDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, day ->
                dueDate = formatDdMmYyyy(day, month, year)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun openTimePicker(initialHour: Int, initialMinute: Int, onPicked: (Int, Int) -> Unit) {
        TimePickerDialog(
            context,
            { _, h, m -> onPicked(h, m) },
            initialHour,
            initialMinute,
            false
        ).show()
    }

    val hasSelection = if (reminderType == "customer") selectedCustomerId.isNotBlank() else selectedGoalId.isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 60.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ClydeCircleButton(SolarIcons.ArrowLeft, "Back", onBack)
                    Text("Reminders", style = MaterialTheme.typography.headlineLarge)
                }
            }
        }

        // Daily Reminder Card + temporary Test Notification trigger
        item {
            ClydeCard(cornerRadius = 30.dp, contentPadding = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Check-in", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (prefs.dailyReminderEnabled) {
                                "Every day at ${NotificationHelper.formatTime12h(prefs.dailyReminderHour, prefs.dailyReminderMinute)}"
                            } else "Daily local notification off",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    NeuSwitch(
                        checked = prefs.dailyReminderEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                runWithNotifPermission {
                                    onUpdatePrefs { p -> p.copy(dailyReminderEnabled = true) }
                                    NotificationHelper.scheduleDailyReminder(context, prefs.dailyReminderHour, prefs.dailyReminderMinute)
                                    onNotify("Daily reminder set for ${NotificationHelper.formatTime12h(prefs.dailyReminderHour, prefs.dailyReminderMinute)}")
                                }
                            } else {
                                onUpdatePrefs { p -> p.copy(dailyReminderEnabled = false) }
                                NotificationHelper.cancelDailyReminder(context)
                            }
                        }
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ClydePillButton(
                        text = NotificationHelper.formatTime12h(prefs.dailyReminderHour, prefs.dailyReminderMinute),
                        leadingIcon = SolarIcons.Clock,
                        secondary = true,
                        onClick = {
                            openTimePicker(prefs.dailyReminderHour, prefs.dailyReminderMinute) { h, m ->
                                onUpdatePrefs { p -> p.copy(dailyReminderHour = h, dailyReminderMinute = m) }
                                if (prefs.dailyReminderEnabled) {
                                    NotificationHelper.scheduleDailyReminder(context, h, m)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    ClydePillButton(
                        text = "Test Alert",
                        leadingIcon = SolarIcons.Bell,
                        onClick = {
                            runWithNotifPermission {
                                val sent = NotificationHelper.showTestNotification(context)
                                onNotify(if (sent) "Test notification sent" else "Could not post notification")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Schedule Reminder Card — fields hidden until a customer/goal is explicitly selected
        item {
            ClydeCard(cornerRadius = 32.dp, contentPadding = 22.dp) {
                Text("Schedule Reminder", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                NeuSegmentedToggle(
                    options = listOf("customer" to "Customer", "emi" to "EMI Plan"),
                    selectedKey = reminderType,
                    onSelect = {
                        reminderType = it
                        selectedCustomerId = ""
                        selectedGoalId = ""
                    }
                )
                Spacer(Modifier.height(16.dp))
                if (reminderType == "customer") {
                    if (activeCustomers.isEmpty()) {
                        Text(
                            "Add an account first to schedule a customer reminder.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "Select an account",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeCustomers.forEach { c ->
                                FilterChip(
                                    selected = c.id == selectedCustomerId,
                                    onClick = {
                                        selectedCustomerId = if (selectedCustomerId == c.id) "" else c.id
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
                        }
                    }
                } else {
                    if (activeGoals.isEmpty()) {
                        Text(
                            "Create a goal or EMI plan first to schedule a reminder.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "Select a goal or EMI plan",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeGoals.forEach { g ->
                                FilterChip(
                                    selected = g.id == selectedGoalId,
                                    onClick = {
                                        selectedGoalId = if (selectedGoalId == g.id) "" else g.id
                                    },
                                    label = {
                                        Text(
                                            text = g.title,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = hasSelection) {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
                        if (reminderType == "customer") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PickerWellButton(
                                    icon = SolarIcons.Calendar,
                                    label = "Date",
                                    value = dueDate,
                                    onClick = { openDatePicker() },
                                    modifier = Modifier.weight(1f)
                                )
                                PickerWellButton(
                                    icon = SolarIcons.Clock,
                                    label = "Time",
                                    value = alertTime,
                                    onClick = {
                                        openTimePicker(pickedHour, pickedMinute) { h, m ->
                                            pickedHour = h
                                            pickedMinute = m
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = emiDay,
                                    onValueChange = { emiDay = it.filter { ch -> ch.isDigit() }.take(2) },
                                    label = { Text("Day (1-31)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = installment,
                                    onValueChange = { installment = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                    label = { Text("Amount") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Follow-up message") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(18.dp))
                        ClydePillButton(
                            text = "Save Reminder",
                            onClick = {
                                val isDup = if (reminderType == "customer") {
                                    reminders.any { it.reminderType == "customer" && it.customerId == selectedCustomerId }
                                } else {
                                    reminders.any { it.reminderType == "emi" && it.goalId == selectedGoalId }
                                }
                                if (isDup) {
                                    onNotify(
                                        if (reminderType == "customer") "A reminder already exists for this account"
                                        else "A reminder already exists for this EMI plan"
                                    )
                                    return@ClydePillButton
                                }
                                val cust = activeCustomers.firstOrNull { it.id == selectedCustomerId }
                                val goal = activeGoals.firstOrNull { it.id == selectedGoalId }
                                onAddReminder(
                                    reminderType,
                                    cust?.id.orEmpty(),
                                    cust?.name ?: "Customer",
                                    goal?.id.orEmpty(),
                                    goal?.title ?: "EMI Plan",
                                    notes.trim(),
                                    dueDate,
                                    alertTime,
                                    emiDay.toLongOrNull()?.coerceIn(1L, 31L) ?: 1L,
                                    installment.toDoubleOrNull() ?: 0.0
                                )
                                // Reset and collapse selection after saving
                                notes = ""
                                installment = ""
                                selectedCustomerId = ""
                                selectedGoalId = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item { Text("Scheduled (${reminders.size})", style = MaterialTheme.typography.headlineMedium) }
        if (reminders.isEmpty()) {
            item { ClydeEmptyState("No reminders yet", "Select an account above to schedule a follow-up or EMI alert.") }
        } else {
            items(reminders, key = { it.id }) { item ->
                ClydeCard(
                    cornerRadius = 26.dp,
                    contentPadding = 18.dp,
                    onClick = { detailTarget = item }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .neuInset(offset = 2.dp, blur = 5.dp, isCircle = true),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                SolarIcons.Bell,
                                contentDescription = null,
                                tint = if (item.active) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (item.reminderType == "emi") "EMI · ${item.goalTitle}" else item.customerName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subText = if (item.reminderType == "emi") {
                                "Day ${item.emiDayOfMonth} · ${formatMoney(item.installmentAmount, prefs.currencyCode, prefs.numberLocale)}"
                            } else "${isoToDdMmYyyy(item.dueDate)} · ${item.alertTime}"
                            Text(
                                text = styledCurrencyAnnotated(
                                    text = subText,
                                    baseFamily = MaterialTheme.typography.labelSmall.fontFamily!!,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.notes.isNotBlank()) {
                                Text(
                                    text = item.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.inkTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        NeuSwitch(checked = item.active, onCheckedChange = { onToggle(item) })
                        IconButton(onClick = { deleteTarget = item }) {
                            Icon(SolarIcons.Trash, "Delete reminder", tint = ext.danger, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete Reminder?") },
            text = {
                val label = if (target.reminderType == "emi") "EMI · ${target.goalTitle}" else target.customerName
                Text("Remove the scheduled reminder for $label?")
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target.id)
                    deleteTarget = null
                }) { Text("Delete", color = ext.danger, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }

    detailTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { detailTarget = null },
            title = {
                Text(if (item.reminderType == "emi") "EMI · ${item.goalTitle}" else item.customerName)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (item.reminderType == "emi") "Type: Monthly EMI Plan" else "Type: Customer Follow-up",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (item.reminderType == "emi") {
                        Text("Due Day: Day ${item.emiDayOfMonth} of each month", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = styledCurrencyAnnotated(
                                text = "Installment: ${formatMoney(item.installmentAmount, prefs.currencyCode, prefs.numberLocale)}",
                                baseFamily = MaterialTheme.typography.bodyMedium.fontFamily!!,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ext.accent
                            )
                        )
                    } else {
                        Text("Date: ${isoToDdMmYyyy(item.dueDate)}", style = MaterialTheme.typography.bodyMedium)
                        Text("Time: ${item.alertTime}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        "Status: ${if (item.active) "Active" else "Paused"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (item.active) ext.positive else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.notes.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Message", style = MaterialTheme.typography.labelMedium, color = ext.accent)
                        Text(item.notes, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { detailTarget = null }) { Text("Close", color = ext.accent) }
            }
        )
    }
}

@Composable
private fun PickerWellButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalClydeColors.current
    Row(
        modifier = modifier
            .neuRaised(cornerRadius = 18.dp, offset = 2.5.dp, blur = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = label, tint = ext.accent, modifier = Modifier.size(18.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
        }
    }
}
