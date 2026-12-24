package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalClydeColors
import com.example.util.formatMoney
import com.example.util.todayIsoDate

@Composable
fun RemindersScreen(
    prefs: AppPreferences,
    customers: List<Customer>,
    goals: List<SavingGoal>,
    reminders: List<ReminderItem>,
    onAddReminder: (String, String, String, String, String, String, String, String, Long, Double) -> Unit,
    onToggle: (ReminderItem) -> Unit,
    onDelete: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val ext = LocalClydeColors.current
    val activeCustomers = remember(customers) { customers.filterNot { it.deleted } }
    val activeGoals = remember(goals) { goals.filter { it.status == "active" } }

    var reminderType by remember { mutableStateOf("customer") }
    var selectedCustomerId by remember { mutableStateOf(activeCustomers.firstOrNull()?.id.orEmpty()) }
    var selectedGoalId by remember { mutableStateOf(activeGoals.firstOrNull()?.id.orEmpty()) }
    var dueDate by remember { mutableStateOf(todayIsoDate()) }
    var alertTime by remember { mutableStateOf("09:00") }
    var emiDay by remember { mutableStateOf("5") }
    var installment by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showTestAlert by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ClydeCircleButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
                    Text("Reminders", style = MaterialTheme.typography.headlineLarge)
                }
                TextButton(onClick = { showTestAlert = true }) {
                    Text("Test Alarm", color = ext.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Add Reminder Form
        item {
            ClydeCard(cornerRadius = 28.dp, contentPadding = 18.dp) {
                Text("Schedule Reminder", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().clip(CircleShape).background(ext.mutedPill).padding(4.dp)
                ) {
                    listOf("customer" to "Customer", "emi" to "EMI Plan").forEach { (k, label) ->
                        val active = reminderType == k
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable { reminderType = k }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (reminderType == "customer") {
                    if (activeCustomers.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeCustomers.take(3).forEach { c ->
                                val picked = c.id == selectedCustomerId
                                FilterChip(
                                    selected = picked,
                                    onClick = { selectedCustomerId = c.id },
                                    label = { Text(c.name.take(10)) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = dueDate,
                            onValueChange = { dueDate = it },
                            label = { Text("Date (YYYY-MM-DD)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = alertTime,
                            onValueChange = { alertTime = it },
                            label = { Text("Time") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.width(110.dp)
                        )
                    }
                } else {
                    if (activeGoals.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeGoals.take(3).forEach { g ->
                                FilterChip(
                                    selected = g.id == selectedGoalId,
                                    onClick = { selectedGoalId = g.id },
                                    label = { Text(g.title.take(10)) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = emiDay,
                            onValueChange = { emiDay = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Day (1-31)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = installment,
                            onValueChange = { installment = it },
                            label = { Text("Amount") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / follow-up message") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(14.dp))
                ClydePillButton(
                    text = "Save Reminder",
                    onClick = {
                        val cust = activeCustomers.firstOrNull { it.id == selectedCustomerId }
                        val goal = activeGoals.firstOrNull { it.id == selectedGoalId }
                        onAddReminder(
                            reminderType,
                            cust?.id.orEmpty(),
                            cust?.name ?: "Customer",
                            goal?.id.orEmpty(),
                            goal?.title ?: "EMI Plan",
                            notes,
                            dueDate,
                            alertTime,
                            emiDay.toLongOrNull() ?: 1L,
                            installment.toDoubleOrNull() ?: 0.0
                        )
                        notes = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item { Text("Scheduled (${reminders.size})", style = MaterialTheme.typography.titleLarge) }
        if (reminders.isEmpty()) {
            item { ClydeEmptyState("No reminders yet", "Schedule follow-ups or monthly EMI reminders above.") }
        } else {
            items(reminders, key = { it.id }) { item ->
                ClydeCard(cornerRadius = 22.dp, contentPadding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(if (item.active) ext.accentSoft else ext.mutedPill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = if (item.active) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (item.reminderType == "emi") "EMI · ${item.goalTitle}" else item.customerName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (item.reminderType == "emi") {
                                    "Day ${item.emiDayOfMonth} · ${formatMoney(item.installmentAmount, prefs.currencyCode, prefs.numberLocale)}"
                                } else "${item.dueDate} at ${item.alertTime}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (item.notes.isNotBlank()) {
                                Text(item.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = item.active, onCheckedChange = { onToggle(item) })
                        IconButton(onClick = { onDelete(item.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete reminder", tint = ext.danger)
                        }
                    }
                }
            }
        }
    }

    if (showTestAlert) {
        AlertDialog(
            onDismissRequest = { showTestAlert = false },
            title = { Text("CLYDE Reminder Preview") },
            text = { Text("This is how an active customer follow-up or monthly EMI alert appears inside the app.") },
            confirmButton = {
                TextButton(onClick = { showTestAlert = false }) { Text("Got it", color = ext.accent) }
            }
        )
    }
}
