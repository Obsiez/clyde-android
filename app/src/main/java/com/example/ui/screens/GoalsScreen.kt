package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPreferences
import com.example.data.Customer
import com.example.data.SavingGoal
import com.example.data.mapToGoalContribution
import com.example.ui.components.ClydeCard
import com.example.ui.components.ClydeCircleButton
import com.example.ui.components.ClydeEmptyState
import com.example.ui.components.ClydeFloatingSheet
import com.example.ui.components.ClydePillButton
import com.example.ui.components.HeroAmountText
import com.example.ui.components.MoneyText
import com.example.ui.components.NeuOrbitalGauge
import com.example.ui.components.NeuProgressBar
import com.example.ui.components.NeuSegmentedToggle
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuInset
import com.example.ui.theme.styledCurrencyAnnotated
import com.example.util.formatCompactMoney
import com.example.util.formatMoney
import com.example.util.todayIsoDate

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
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 126.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Goals & EMI", style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${activeGoals.size} active reserves",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ClydeCircleButton(
                    icon = SolarIcons.Plus,
                    contentDescription = "Create Goal",
                    onClick = { showCreate = true },
                    tint = Color.White,
                    activeGlow = true,
                    testTag = "create_goal_btn"
                )
            }
        }

        // Spacious Total Reserves Hero Card
        item {
            ClydeCard(cornerRadius = 34.dp, contentPadding = 24.dp) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "TOTAL RESERVED",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.6.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    HeroAmountText(
                        amount = totalSaved,
                        currencyCode = prefs.currencyCode,
                        localeKey = prefs.numberLocale,
                        fontSize = 40.sp
                    )
                    Spacer(Modifier.height(22.dp))
                    NeuSegmentedToggle(
                        options = listOf("active" to "Active (${activeGoals.size})", "history" to "History (${historyGoals.size})"),
                        selectedKey = tab,
                        onSelect = { tab = it }
                    )
                }
            }
        }

        if (shown.isEmpty()) {
            item {
                ClydeEmptyState(
                    title = if (tab == "active") "No active goals" else "No archived goals",
                    subtitle = "Create a savings goal, piggy bank, or EMI loan tracker.",
                    actionLabel = "Create Goal",
                    onAction = { showCreate = true }
                )
            }
        } else {
            items(shown, key = { it.id }) { goal ->
                val progress = if (goal.openEnded || goal.targetAmount <= 0.0) {
                    if (goal.savedAmount > 0) 0.65f else 0.0f
                } else (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
                ClydeCard(cornerRadius = 30.dp, contentPadding = 22.dp, onClick = { selectedGoal = goal }) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(goal.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    goal.goalType.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.accent,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(ext.accentSoft)
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            val goalSub = if (goal.openEnded) {
                                "Saved ${formatMoney(goal.savedAmount, prefs.currencyCode, prefs.numberLocale)} · Open-Ended"
                            } else {
                                "${formatCompactMoney(goal.savedAmount, prefs.currencyCode)} of ${formatCompactMoney(goal.targetAmount, prefs.currencyCode)}"
                            }
                            Text(
                                text = styledCurrencyAnnotated(
                                    text = goalSub,
                                    baseFamily = MaterialTheme.typography.bodyMedium.fontFamily!!,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .neuInset(offset = 2.5.dp, blur = 5.dp, isCircle = true),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = { progress },
                                color = if (goal.status == "completed") ext.positive else ext.accent,
                                trackColor = Color.Transparent,
                                strokeWidth = 5.dp,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    NeuProgressBar(
                        progress = progress,
                        colorStart = if (goal.status == "completed") ext.positive.copy(alpha = 0.7f) else ext.accent,
                        colorEnd = if (goal.status == "completed") ext.positive else ext.accentDeep,
                        height = 8.dp
                    )
                    if (goal.goalType == "emi" && goal.tenureMonths > 0) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = styledCurrencyAnnotated(
                                text = "Principal ${formatCompactMoney(goal.principalAmount, prefs.currencyCode)} · ${goal.interestRate}% APR · ${goal.tenureMonths} mo",
                                baseFamily = MaterialTheme.typography.labelSmall.fontFamily!!,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = ext.accent
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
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
    var rate by remember { mutableStateOf("") }
    var tenure by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var linkedCustId by remember { mutableStateOf("") }

    val targetVal = target.toDoubleOrNull() ?: 0.0
    val installmentVal = installment.toDoubleOrNull() ?: 0.0
    val principalVal = principal.toDoubleOrNull() ?: 0.0
    val isFormValid = when {
        title.isBlank() -> false
        type == "emi" -> principalVal > 0.0
        type == "deposit" -> targetVal > 0.0 && installmentVal > 0.0
        openEnded -> true
        else -> targetVal > 0.0
    }

    ClydeFloatingSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Create Goal", style = MaterialTheme.typography.headlineMedium)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("savings" to "Savings", "deposit" to "Deposit", "emi" to "EMI Plan").forEach { (k, label) ->
                    FilterChip(
                        selected = type == k,
                        onClick = {
                            type = k
                            if (k == "deposit") openEnded = false
                        },
                        label = { Text(label, maxLines = 1, softWrap = false) }
                    )
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Goal Title *") },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (type == "savings") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(openEnded, { openEnded = it })
                    Text("Require no target amount", style = MaterialTheme.typography.bodyMedium)
                }
                if (!openEnded) {
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Target Amount *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else if (type == "deposit") {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Target Amount *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = installment,
                    onValueChange = { installment = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Recurring Installment *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = principal,
                    onValueChange = { principal = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Loan Principal *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = rate,
                        onValueChange = { rate = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Interest %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tenure,
                        onValueChange = { tenure = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Months") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                val rVal = rate.toDoubleOrNull() ?: 0.0
                val mVal = (tenure.toLongOrNull() ?: 0L)
                if (principalVal > 0 && mVal > 0) {
                    val interest = principalVal * (rVal / 100.0) * (mVal / 12.0)
                    val monthly = (principalVal + interest) / mVal
                    Text("Est. Monthly EMI: ${String.format("%.2f", monthly)}", style = MaterialTheme.typography.labelMedium, color = ext.accent)
                }
            }
            if (customers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Link Account (optional)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        customers.forEach { c ->
                            FilterChip(
                                selected = linkedCustId == c.id,
                                onClick = { linkedCustId = if (linkedCustId == c.id) "" else c.id },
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
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (!isFormValid) {
                Text(
                    text = when {
                        type == "emi" -> "Title and Loan Principal are required."
                        type == "deposit" -> "Title, Target Amount, and Recurring Installment are required."
                        !openEnded -> "Title and Target Amount are required."
                        else -> "Goal Title is required."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            ClydePillButton(
                text = "Create Goal",
                enabled = isFormValid,
                onClick = {
                    val cust = customers.firstOrNull { it.id == linkedCustId }
                    onSave(
                        title.trim(),
                        type,
                        targetVal,
                        if (type == "savings") openEnded else false,
                        "monthly",
                        if (type == "deposit") installmentVal else 0.0,
                        principalVal,
                        rate.toDoubleOrNull() ?: 0.0,
                        tenure.toLongOrNull() ?: 0L,
                        cust?.id.orEmpty(),
                        cust?.name.orEmpty(),
                        notes.trim()
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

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
    var mode by remember { mutableStateOf("deposit") }
    var showEntryForm by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    val isWithdraw = mode == "withdraw"
    val contributions = remember(goal.contributions) { goal.contributions.map(::mapToGoalContribution).reversed() }
    val progress = if (goal.openEnded || goal.targetAmount <= 0.0) 0.65f else (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)

    val estMonthlyEmi = remember(goal.principalAmount, goal.interestRate, goal.tenureMonths, goal.interestAmount) {
        if (goal.goalType == "emi" && goal.tenureMonths > 0) {
            val total = if (goal.targetAmount > 0.0) goal.targetAmount else goal.principalAmount + goal.interestAmount
            total / goal.tenureMonths
        } else 0.0
    }
    val quickFillAmount = when {
        goal.goalType == "emi" && estMonthlyEmi > 0.0 -> estMonthlyEmi
        goal.goalType == "deposit" && goal.installmentAmount > 0.0 -> goal.installmentAmount
        else -> 0.0
    }
    val quickFillLabel = when {
        goal.goalType == "emi" -> "Est. EMI"
        else -> "Installment"
    }
    val hasDetails = goal.notes.isNotBlank() ||
        goal.installmentAmount > 0.0 ||
        goal.principalAmount > 0.0 ||
        goal.interestRate > 0.0 ||
        goal.tenureMonths > 0L ||
        goal.linkedCustomerName.isNotBlank()

    var confirmAction by remember { mutableStateOf<String?>(null) }
    var deleteContribId by remember { mutableStateOf<String?>(null) }

    ClydeFloatingSheet(onDismiss = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(goal.title, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(16.dp))
                    NeuOrbitalGauge(
                        progress = progress,
                        centerLabel = if (goal.openEnded) "Open" else "${(progress * 100).toInt()}%",
                        subtitle = formatCompactMoney(goal.savedAmount, prefs.currencyCode),
                        diameter = 188.dp
                    )
                }
            }
            if (hasDetails) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuInset(cornerRadius = 20.dp, offset = 2.dp, blur = 5.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { showDetails = !showDetails }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Details",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (showDetails) "Hide" else "Show",
                                style = MaterialTheme.typography.labelMedium,
                                color = ext.accent,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        AnimatedVisibility(visible = showDetails) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (goal.linkedCustomerName.isNotBlank()) {
                                    GoalDetailRow("Linked Account", goal.linkedCustomerName)
                                }
                                if (goal.goalType == "deposit" && goal.installmentAmount > 0.0) {
                                    GoalDetailRow(
                                        "Installment (${goal.frequency.replaceFirstChar { it.uppercase() }})",
                                        formatMoney(goal.installmentAmount, prefs.currencyCode, prefs.numberLocale)
                                    )
                                }
                                if (goal.goalType == "emi") {
                                    if (goal.principalAmount > 0.0) {
                                        GoalDetailRow("Principal", formatMoney(goal.principalAmount, prefs.currencyCode, prefs.numberLocale))
                                    }
                                    if (goal.interestRate > 0.0) {
                                        GoalDetailRow("Interest Rate", "${goal.interestRate}% APR")
                                    }
                                    if (goal.tenureMonths > 0L) {
                                        GoalDetailRow("Tenure", "${goal.tenureMonths} months")
                                    }
                                    if (goal.interestAmount > 0.0) {
                                        GoalDetailRow("Total Interest", formatMoney(goal.interestAmount, prefs.currencyCode, prefs.numberLocale))
                                    }
                                    if (estMonthlyEmi > 0.0) {
                                        GoalDetailRow("Est. Monthly EMI", formatMoney(estMonthlyEmi, prefs.currencyCode, prefs.numberLocale))
                                    }
                                }
                                if (goal.notes.isNotBlank()) {
                                    GoalDetailRow("Notes", goal.notes)
                                }
                            }
                        }
                    }
                }
            }
            item {
                NeuSegmentedToggle(
                    options = listOf("deposit" to "Deposit", "withdraw" to "Withdraw"),
                    selectedKey = mode,
                    onSelect = {
                        mode = it
                        amount = ""
                        note = ""
                    },
                    activeColor = if (isWithdraw) ext.danger else ext.positive
                )
                AnimatedVisibility(visible = showEntryForm) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!isWithdraw && quickFillAmount > 0.0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(ext.accentSoft)
                                        .clickable {
                                            amount = String.format("%.2f", quickFillAmount).trimEnd('0').trimEnd('.')
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = styledCurrencyAnnotated(
                                            text = "Use $quickFillLabel: ${formatMoney(quickFillAmount, prefs.currencyCode, prefs.numberLocale)}",
                                            baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ext.accent
                                        ),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                amount,
                                { amount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text("Amount") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                note,
                                { note = it },
                                label = { Text("Note") },
                                singleLine = true,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                ClydePillButton(
                    text = if (!showEntryForm) {
                        if (isWithdraw) "Log Withdrawal" else "Add Deposit"
                    } else {
                        if (isWithdraw) "Save Withdrawal" else "Save Deposit"
                    },
                    containerColor = if (isWithdraw) ext.danger else ext.positive,
                    onClick = {
                        if (!showEntryForm) {
                            showEntryForm = true
                        } else {
                            val v = amount.toDoubleOrNull()
                            if (v != null && v > 0) {
                                onAddContribution(if (isWithdraw) -v else v, note)
                                amount = ""
                                note = ""
                                showEntryForm = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (showEntryForm) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        TextButton(onClick = { amount = ""; note = ""; showEntryForm = false }) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (goal.status == "active") {
                        TextButton(onClick = { confirmAction = "complete" }) {
                            Text("Complete", color = ext.positive)
                        }
                        TextButton(onClick = { confirmAction = "cancel" }) {
                            Text("Cancel Goal", color = ext.warning)
                        }
                    } else {
                        TextButton(onClick = { onUpdateGoal(mapOf("status" to "active"), "Reactivated") }) {
                            Text("Reactivate", color = ext.accent)
                        }
                    }
                    TextButton(onClick = { confirmAction = "delete" }) { Text("Delete", color = ext.danger) }
                }
            }
            item { Text("Contributions (${contributions.size})", style = MaterialTheme.typography.titleMedium) }
            items(contributions, key = { it.id }) { c ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuInset(cornerRadius = 18.dp, offset = 2.dp, blur = 5.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        MoneyText(
                            text = formatMoney(c.amount, prefs.currencyCode, prefs.numberLocale),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (c.amount >= 0) ext.positive else ext.danger
                        )
                        Text("${c.date}${if (c.note.isNotBlank()) " · ${c.note}" else ""}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { deleteContribId = c.id }) {
                        Icon(SolarIcons.Trash, "Remove", tint = ext.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    confirmAction?.let { action ->
        val (dialogTitle, dialogBody, confirmLabel, confirmColor) = when (action) {
            "complete" -> listOf(
                "Mark as Completed?",
                "Move \"${goal.title}\" to your completed history?",
                "Complete",
                ext.positive
            )
            "cancel" -> listOf(
                "Cancel this Goal?",
                "Stop tracking \"${goal.title}\" and move it to history? You can reactivate it later.",
                "Cancel Goal",
                ext.warning
            )
            else -> listOf(
                "Delete permanently?",
                "Delete \"${goal.title}\" and all ${contributions.size} contribution(s)? This cannot be undone.",
                "Delete",
                ext.danger
            )
        }
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text(dialogTitle as String) },
            text = { Text(dialogBody as String) },
            confirmButton = {
                TextButton(onClick = {
                    when (action) {
                        "complete" -> onUpdateGoal(mapOf("status" to "completed"), "Marked completed")
                        "cancel" -> onUpdateGoal(mapOf("status" to "cancelled"), "Goal cancelled")
                        else -> onDeleteGoal()
                    }
                    confirmAction = null
                }) {
                    Text(confirmLabel as String, color = confirmColor as Color, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) { Text("Keep") }
            }
        )
    }

    deleteContribId?.let { cid ->
        AlertDialog(
            onDismissRequest = { deleteContribId = null },
            title = { Text("Remove Contribution?") },
            text = { Text("This entry will be removed from \"${goal.title}\" and its balance updated.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteContribution(cid)
                    deleteContribId = null
                }) {
                    Text("Remove", color = ext.danger, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteContribId = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun GoalDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = styledCurrencyAnnotated(
                text = value,
                baseFamily = MaterialTheme.typography.bodyMedium.fontFamily!!,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            ),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
