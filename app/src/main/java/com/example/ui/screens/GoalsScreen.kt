package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalClydeColors
import com.example.util.formatCompactMoney
import com.example.util.formatMoney
import com.example.util.todayIsoDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    prefs: AppPreferences,
    goals: List<SavingGoal>,
    customers: List<Customer>,
    onCreateGoal: (String, String, Double, Boolean, String, Double, Double, Double, Long, String, String, String) -> Unit,
    onAddContribution: (SavingGoal, Double, String, String) -> Unit,
    onDeleteContribution: (SavingGoal, String) -> Unit,
    onUpdateGoal: (String, Map<String, Any>, String) -> Unit,
    onDeleteGoal: (String) -> Unit
) {
    val ext = LocalClydeColors.current
    var tab by remember { mutableStateOf("active") }
    var showCreate by remember { mutableStateOf(false) }
    var selectedGoal by remember { mutableStateOf<SavingGoal?>(null) }

    val activeGoals = remember(goals) { goals.filter { it.status == "active" } }
    val historyGoals = remember(goals) { goals.filter { it.status != "active" } }
    val shown = if (tab == "active") activeGoals else historyGoals
    val totalSaved = remember(activeGoals) { activeGoals.sumOf { it.savedAmount } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Goals & EMI", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "${activeGoals.size} active reserves",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ClydeCircleButton(
                    Icons.Rounded.Add,
                    "Create Goal",
                    { showCreate = true },
                    tint = Color.White,
                    containerColor = ext.accent,
                    testTag = "create_goal_btn"
                )
            }
        }

        // Total Reserves Hero Card
        item {
            ClydeCard(cornerRadius = 30.dp, contentPadding = 20.dp) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Total Reserved", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    HeroAmountText(
                        amount = totalSaved,
                        currencyCode = prefs.currencyCode,
                        localeKey = prefs.numberLocale,
                        fontSize = 38.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(ext.mutedPill).padding(4.dp)) {
                        listOf("active" to "Active (${activeGoals.size})", "history" to "History (${historyGoals.size})").forEach { (k, label) ->
                            val selected = tab == k
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                                    .clickable { tab = k }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        if (shown.isEmpty()) {
            item {
                ClydeEmptyState(
                    title = if (tab == "active") "No active goals" else "No archived goals",
                    subtitle = "Create a savings goal, open-ended piggy bank, or EMI loan tracker.",
                    actionLabel = "Create Goal",
                    onAction = { showCreate = true }
                )
            }
        } else {
            items(shown, key = { it.id }) { goal ->
                val progress = if (goal.openEnded || goal.targetAmount <= 0.0) {
                    if (goal.savedAmount > 0) 0.65f else 0.0f
                } else (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
                ClydeCard(cornerRadius = 26.dp, contentPadding = 18.dp, onClick = { selectedGoal = goal }) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(goal.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    goal.goalType.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.accentDeep,
                                    modifier = Modifier.clip(CircleShape).background(ext.accentSoft).padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (goal.openEnded) {
                                    "Saved ${formatMoney(goal.savedAmount, prefs.currencyCode, prefs.numberLocale)} · Open-Ended"
                                } else {
                                    "${formatCompactMoney(goal.savedAmount, prefs.currencyCode)} of ${formatCompactMoney(goal.targetAmount, prefs.currencyCode)}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        CircularProgressIndicator(
                            progress = { progress },
                            color = if (goal.status == "completed") ext.positive else ext.accent,
                            trackColor = ext.mutedPill,
                            strokeWidth = 6.dp,
                            modifier = Modifier.size(50.dp)
                        )
                    }
                    if (goal.goalType == "emi" && goal.tenureMonths > 0) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Principal ${formatCompactMoney(goal.principalAmount, prefs.currencyCode)} · ${goal.interestRate}% APR · ${goal.tenureMonths} mo",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.accent
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        CreateGoalSheet(
            customers = customers.filterNot { it.deleted },
            onDismiss = { showCreate = false },
            onSave = { title, type, target, openEnded, freq, inst, principal, rate, tenure, cid, cname, notes ->
                onCreateGoal(title, type, target, openEnded, freq, inst, principal, rate, tenure, cid, cname, notes)
                showCreate = false
            }
        )
    }

    // Refresh selectedGoal from live list
    val liveSelected = selectedGoal?.let { sg -> goals.firstOrNull { it.id == sg.id } }
    if (liveSelected != null) {
        GoalDetailSheet(
            goal = liveSelected,
            prefs = prefs,
            onDismiss = { selectedGoal = null },
            onAddContribution = { amt, note -> onAddContribution(liveSelected, amt, todayIsoDate(), note) },
            onDeleteContribution = { id -> onDeleteContribution(liveSelected, id) },
            onUpdateGoal = { updates, msg -> onUpdateGoal(liveSelected.id, updates, msg) },
            onDeleteGoal = { onDeleteGoal(liveSelected.id); selectedGoal = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateGoalSheet(
    customers: List<Customer>,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Boolean, String, Double, Double, Double, Long, String, String, String) -> Unit
) {
    val ext = LocalClydeColors.current
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("savings") }
    var openEnded by remember { mutableStateOf(false) }
    var target by remember { mutableStateOf("") }
    var installment by remember { mutableStateOf("") }
    var principal by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("9") }
    var tenure by remember { mutableStateOf("12") }
    var notes by remember { mutableStateOf("") }
    var linkedCustId by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Create Goal / EMI Plan", style = MaterialTheme.typography.headlineMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("savings" to "Savings", "deposit" to "Deposit", "emi" to "EMI Loan").forEach { (k, label) ->
                    FilterChip(selected = type == k, onClick = { type = k }, label = { Text(label) })
                }
            }
            OutlinedTextField(title, { title = it }, label = { Text("Goal Title") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            if (type != "emi") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(openEnded, { openEnded = it })
                    Text("Open-ended Piggy Bank (no fixed target)", style = MaterialTheme.typography.bodyMedium)
                }
                if (!openEnded) {
                    OutlinedTextField(target, { target = it }, label = { Text("Target Amount") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(installment, { installment = it }, label = { Text("Recurring Installment (optional)") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            } else {
                OutlinedTextField(principal, { principal = it }, label = { Text("Loan Principal") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(rate, { rate = it }, label = { Text("Interest %") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(tenure, { tenure = it.filter { ch -> ch.isDigit() } }, label = { Text("Months") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                }
                val pVal = principal.toDoubleOrNull() ?: 0.0
                val rVal = rate.toDoubleOrNull() ?: 0.0
                val mVal = (tenure.toLongOrNull() ?: 12L).coerceAtLeast(1L)
                if (pVal > 0) {
                    val interest = pVal * (rVal / 100.0) * (mVal / 12.0)
                    val monthly = (pVal + interest) / mVal
                    Text("Est. Monthly EMI: ${String.format("%.2f", monthly)} (Total Interest: ${String.format("%.2f", interest)})", style = MaterialTheme.typography.labelMedium, color = ext.accent)
                }
            }
            if (customers.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    customers.take(3).forEach { c ->
                        FilterChip(
                            selected = linkedCustId == c.id,
                            onClick = { linkedCustId = if (linkedCustId == c.id) "" else c.id },
                            label = { Text(c.name.take(10)) }
                        )
                    }
                }
            }
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes") }, singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            ClydePillButton(
                text = "Create Reserve",
                enabled = title.isNotBlank(),
                onClick = {
                    val cust = customers.firstOrNull { it.id == linkedCustId }
                    onSave(
                        title, type, target.toDoubleOrNull() ?: 0.0, openEnded, "monthly",
                        installment.toDoubleOrNull() ?: 0.0, principal.toDoubleOrNull() ?: 0.0,
                        rate.toDoubleOrNull() ?: 0.0, tenure.toLongOrNull() ?: 0L,
                        cust?.id.orEmpty(), cust?.name.orEmpty(), notes
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalDetailSheet(
    goal: SavingGoal,
    prefs: AppPreferences,
    onDismiss: () -> Unit,
    onAddContribution: (Double, String) -> Unit,
    onDeleteContribution: (String) -> Unit,
    onUpdateGoal: (Map<String, Any>, String) -> Unit,
    onDeleteGoal: () -> Unit
) {
    val ext = LocalClydeColors.current
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var isWithdraw by remember { mutableStateOf(false) }
    val contributions = remember(goal.contributions) { goal.contributions.map(::mapToGoalContribution).reversed() }
    val progress = if (goal.openEnded || goal.targetAmount <= 0.0) 0.65f else (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)

    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(goal.title, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(6.dp))
                    RadialArcGauge(
                        progress = progress,
                        centerLabel = if (goal.openEnded) "Open" else "${(progress * 100).toInt()}%",
                        subtitle = formatMoney(goal.savedAmount, prefs.currencyCode, prefs.numberLocale),
                        size = 180.dp
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !isWithdraw, onClick = { isWithdraw = false }, label = { Text("+ Deposit") })
                    FilterChip(selected = isWithdraw, onClick = { isWithdraw = true }, label = { Text("− Withdraw") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(amount, { amount = it }, label = { Text("Amount") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(note, { note = it }, label = { Text("Note") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                ClydePillButton(
                    text = if (isWithdraw) "Log Withdrawal" else "Add Deposit",
                    containerColor = if (isWithdraw) ext.danger else ext.positive,
                    onClick = {
                        val v = amount.toDoubleOrNull()
                        if (v != null && v > 0) {
                            onAddContribution(if (isWithdraw) -v else v, note)
                            amount = ""; note = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (goal.status == "active") {
                        TextButton(onClick = { onUpdateGoal(mapOf("status" to "completed"), "Marked completed") }) {
                            Text("Complete", color = ext.positive)
                        }
                        TextButton(onClick = { onUpdateGoal(mapOf("status" to "cancelled"), "Goal cancelled") }) {
                            Text("Cancel Goal", color = ext.warning)
                        }
                    } else {
                        TextButton(onClick = { onUpdateGoal(mapOf("status" to "active"), "Reactivated") }) {
                            Text("Reactivate", color = ext.accent)
                        }
                    }
                    TextButton(onClick = onDeleteGoal) { Text("Delete", color = ext.danger) }
                }
            }
            item { Text("Contributions (${contributions.size})", style = MaterialTheme.typography.titleMedium) }
            items(contributions, key = { it.id }) { c ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ext.mutedPill).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(formatMoney(c.amount, prefs.currencyCode, prefs.numberLocale), color = if (c.amount >= 0) ext.positive else ext.danger, fontWeight = FontWeight.Bold)
                        Text("${c.date}${if (c.note.isNotBlank()) " · ${c.note}" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onDeleteContribution(c.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, "Remove", tint = ext.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}
