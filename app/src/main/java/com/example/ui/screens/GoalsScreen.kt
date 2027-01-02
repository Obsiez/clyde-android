package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.ui.components.CustomCalcKeypad
import com.example.ui.components.HeroAmountText
import com.example.ui.components.MoneyText
import com.example.ui.components.NeuOrbitalGauge
import com.example.ui.components.NeuProgressBar
import com.example.ui.components.NeuSegmentedToggle
import com.example.ui.components.SlideToConfirmBar
import com.example.ui.components.splitTakaRuns
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.HindSiliguriFamily
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuInset
import com.example.ui.theme.neuRaised
import com.example.ui.theme.styledCurrencyAnnotated
import com.example.util.FeedbackEngine
import com.example.util.currencySymbol
import com.example.util.formatCompactMoney
import com.example.util.formatMoney
import com.example.util.friendlyDate
import com.example.util.todayIsoDate
import com.example.util.yesterdayIsoDate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.abs
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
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
                    subtitle = if (tab == "active") {
                        "Create a savings goal, piggy bank, or EMI loan tracker."
                    } else {
                        "Completed and cancelled goals will appear here."
                    },
                    actionLabel = if (tab == "active") "Create Goal" else null,
                    onAction = if (tab == "active") ({ showCreate = true }) else null
                )
            }
        } else {
            items(shown, key = { it.id }) { goal ->
                val isHistory = goal.status != "active"
                val isCompleted = goal.status == "completed"
                val isCancelled = goal.status == "cancelled"
                val progress = if (goal.openEnded || goal.targetAmount <= 0.0) {
                    if (goal.savedAmount > 0) 0.65f else 0.0f
                } else (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
                val progressColor = when {
                    isCompleted -> ext.positive
                    isCancelled -> ext.warning
                    else -> ext.accent
                }

                ClydeCard(
                    cornerRadius = 30.dp,
                    contentPadding = 22.dp,
                    onClick = { selectedGoal = goal },
                    modifier = Modifier.graphicsLayer { alpha = if (isHistory) 0.62f else 1f }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    goal.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        goal.goalType.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.accent,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(ext.accentSoft)
                                            .padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                    if (isHistory) {
                                        Text(
                                            text = if (isCompleted) "COMPLETED" else "CANCELLED",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isCompleted) ext.positive else ext.warning,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (isCompleted) ext.positiveSoft else ext.warningSoft)
                                                .padding(horizontal = 9.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            val goalVerb = if (goal.goalType == "emi") "Paid" else "Saved"
                            val goalSub = if (goal.openEnded) {
                                "$goalVerb ${formatMoney(goal.savedAmount, prefs.currencyCode, prefs.numberLocale)} · Open-Ended"
                            } else {
                                "$goalVerb ${formatCompactMoney(goal.savedAmount, prefs.currencyCode)} of ${formatCompactMoney(goal.targetAmount, prefs.currencyCode)}"
                            }
                            Text(
                                text = styledCurrencyAnnotated(
                                    text = goalSub,
                                    baseFamily = MaterialTheme.typography.bodyMedium.fontFamily!!,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                                color = progressColor,
                                trackColor = Color.Transparent,
                                strokeWidth = 5.dp,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    NeuProgressBar(
                        progress = progress,
                        colorStart = if (isHistory) progressColor.copy(alpha = 0.7f) else ext.accent,
                        colorEnd = if (isHistory) progressColor else ext.accentDeep,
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
                                color = if (isHistory) MaterialTheme.colorScheme.onSurfaceVariant else ext.accent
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
            prefs = prefs,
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
            onAddContribution = { amt, date, note ->
                onAddContribution(liveSelected, amt, date, note)
            },
            onDeleteContribution = { id ->
                onDeleteContribution(liveSelected, id)
            },
            onUpdateGoal = { updates, msg ->
                onUpdateGoal(liveSelected.id, updates, msg)
            },
            onDeleteGoal = {
                onDeleteGoal(liveSelected.id)
                selectedGoal = null
            }
        )
    }
}

@Composable
private fun CreateGoalSheet(
    prefs: AppPreferences,
    customers: List<Customer>,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Boolean, String, Double, Double, Double, Long, String, String, String) -> Unit
) {
    val ext = LocalClydeColors.current
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("savings") }
    var openEnded by remember { mutableStateOf(false) }
    var frequency by remember { mutableStateOf("monthly") }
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
    val rateVal = (rate.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val tenureVal = (tenure.toLongOrNull() ?: 0L).coerceAtLeast(0L)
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
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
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
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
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
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = installment,
                    onValueChange = { installment = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Recurring Installment *") },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Frequency",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("weekly" to "Weekly", "monthly" to "Monthly").forEach { (k, label) ->
                            FilterChip(
                                selected = frequency == k,
                                onClick = { frequency = k },
                                label = { Text(label, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = principal,
                    onValueChange = { principal = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Loan Principal *") },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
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
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tenure,
                        onValueChange = { tenure = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Months") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (principalVal > 0 && tenureVal > 0) {
                    val interest = principalVal * (rateVal / 100.0) * (tenureVal / 12.0)
                    val monthly = (principalVal + interest) / tenureVal
                    Text(
                        text = styledCurrencyAnnotated(
                            text = "Est. Monthly EMI: ${formatMoney(monthly, prefs.currencyCode, prefs.numberLocale)}",
                            baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.accent
                        ),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            if (customers.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Link Account (optional)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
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
                        if (type == "deposit") frequency else "monthly",
                        if (type == "deposit") installmentVal else 0.0,
                        principalVal,
                        rateVal,
                        tenureVal,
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
    onAddContribution: (Double, String, String) -> Unit,
    onDeleteContribution: (String) -> Unit,
    onUpdateGoal: (Map<String, Any>, String) -> Unit,
    onDeleteGoal: () -> Unit
) {
    val ext = LocalClydeColors.current
    val density = LocalDensity.current
    var showDetails by remember { mutableStateOf(false) }
    var showEntryModal by remember { mutableStateOf(false) }
    var localToast by remember { mutableStateOf<String?>(null) }
    var headerHeightPx by remember(goal.id, goal.status, showDetails) { mutableIntStateOf(0) }
    var collapsedHeaderHeightPx by remember(goal.id, goal.status) { mutableIntStateOf(0) }

    LaunchedEffect(localToast) {
        if (localToast != null) {
            delay(2200)
            localToast = null
        }
    }

    val isActive = goal.status == "active"
    val isCompleted = goal.status == "completed"
    val isEmi = goal.goalType == "emi"
    val contributions = remember(goal.contributions) { goal.contributions.map(::mapToGoalContribution).reversed() }
    val progress = if (goal.openEnded || goal.targetAmount <= 0.0) {
        if (goal.savedAmount > 0) 0.65f else 0f
    } else (goal.savedAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)

    val estMonthlyEmi = remember(goal.principalAmount, goal.interestRate, goal.tenureMonths, goal.interestAmount, goal.targetAmount) {
        if (isEmi && goal.tenureMonths > 0) {
            val total = if (goal.targetAmount > 0.0) goal.targetAmount else goal.principalAmount + goal.interestAmount
            total / goal.tenureMonths
        } else 0.0
    }
    val quickFillAmount = when {
        isEmi && estMonthlyEmi > 0.0 -> estMonthlyEmi
        goal.goalType == "deposit" && goal.installmentAmount > 0.0 -> goal.installmentAmount
        else -> 0.0
    }
    val quickFillLabel = if (isEmi) "Est. EMI" else "Installment"
    val remainingAmount = if (!goal.openEnded && goal.targetAmount > 0.0) {
        (goal.targetAmount - goal.savedAmount).coerceAtLeast(0.0)
    } else 0.0

    val hasDetails = goal.notes.isNotBlank() ||
        goal.installmentAmount > 0.0 ||
        goal.principalAmount > 0.0 ||
        goal.interestRate > 0.0 ||
        goal.tenureMonths > 0L ||
        goal.linkedCustomerName.isNotBlank()

    var confirmAction by remember { mutableStateOf<String?>(null) }
    var deleteContribId by remember { mutableStateOf<String?>(null) }

    val statusColor = when {
        isCompleted -> ext.positive
        !isActive -> ext.warning
        else -> ext.accent
    }
    val statusBg = when {
        isCompleted -> ext.positiveSoft
        !isActive -> ext.warningSoft
        else -> ext.accentSoft
    }

    val effectiveViewportPx = if (showDetails && headerHeightPx > 0) headerHeightPx else collapsedHeaderHeightPx

    ClydeFloatingSheet(onDismiss = onDismiss) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val safeMaxHeight = (maxHeight * 0.85f).coerceAtLeast(380.dp)
            val topPad = 20.dp
            val bottomBreathingPad = 24.dp
            val listHeightModifier = if (effectiveViewportPx > 0) {
                val targetDp = with(density) { (effectiveViewportPx.toDp() + topPad + bottomBreathingPad) }
                    .coerceAtMost(safeMaxHeight)
                Modifier.height(targetDp)
            } else {
                Modifier.heightIn(max = safeMaxHeight)
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(listHeightModifier),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = topPad, bottom = bottomBreathingPad),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "goal_summary_header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onSizeChanged { sz ->
                                if (sz.height > 0) {
                                    headerHeightPx = sz.height
                                    if (!showDetails) {
                                        collapsedHeaderHeightPx = sz.height
                                    }
                                }
                            },
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = goal.title,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = goal.goalType.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.accent,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(ext.accentSoft)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                                Text(
                                    text = goal.status.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColor,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(statusBg)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            NeuOrbitalGauge(
                                progress = progress,
                                centerLabel = if (goal.openEnded) "Open" else "${(progress * 100).toInt()}%",
                                subtitle = formatCompactMoney(goal.savedAmount, prefs.currencyCode),
                                diameter = 188.dp,
                                accentStart = if (isActive) null else statusColor.copy(alpha = 0.7f),
                                accentEnd = if (isActive) null else statusColor
                            )
                            if (!goal.openEnded && goal.targetAmount > 0.0) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = styledCurrencyAnnotated(
                                        text = "Remaining: ${formatMoney(remainingAmount, prefs.currencyCode, prefs.numberLocale)}",
                                        baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        if (hasDetails) {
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
                                        if (isEmi) {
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

                        if (isActive) {
                            ClydePillButton(
                                text = if (isEmi) "Log Payment" else "Add Entry",
                                leadingIcon = SolarIcons.Plus,
                                onClick = { showEntryModal = true },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "goal_add_entry_btn"
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (isActive) {
                                TextButton(onClick = { confirmAction = "complete" }) {
                                    Text("Complete", color = ext.positive, fontWeight = FontWeight.SemiBold)
                                }
                                TextButton(onClick = { confirmAction = "cancel" }) {
                                    Text("Cancel Goal", color = ext.warning, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                TextButton(onClick = { confirmAction = "reactivate" }) {
                                    Text("Reactivate", color = ext.accent, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            TextButton(onClick = { confirmAction = "delete" }) {
                                Text("Delete", color = ext.danger, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Text(
                            if (isEmi) "Payments (${contributions.size})" else "Contributions (${contributions.size})",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
                        )
                    }
                }

                items(contributions, key = { it.id }) { c ->
                    val signedPrefix = if (c.amount >= 0) "+" else "−"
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
                                text = "$signedPrefix${formatMoney(abs(c.amount), prefs.currencyCode, prefs.numberLocale)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (c.amount >= 0) ext.positive else ext.danger
                            )
                            Text(
                                "${c.date}${if (c.note.isNotBlank()) " · ${c.note}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isActive) {
                            IconButton(onClick = { deleteContribId = c.id }) {
                                Icon(SolarIcons.Trash, "Remove", tint = ext.danger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // In-sheet floating toast overlay so feedback is always visible ABOVE this modal sheet
            androidx.compose.animation.AnimatedVisibility(
                visible = localToast != null,
                enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 2 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp, start = 20.dp, end = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .neuRaised(
                            cornerRadius = 24.dp,
                            offset = 3.dp,
                            blur = 8.dp,
                            surfaceColor = ext.neuSurfaceAlt,
                            isCircle = true
                        )
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = localToast.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showEntryModal) {
        GoalEntryModal(
            goal = goal,
            prefs = prefs,
            quickFillAmount = quickFillAmount,
            quickFillLabel = quickFillLabel,
            onDismiss = { showEntryModal = false },
            onSave = { signedAmt, date, note ->
                onAddContribution(signedAmt, date, note)
                showEntryModal = false
                localToast = when {
                    signedAmt < 0 && isEmi -> "Adjustment recorded"
                    signedAmt < 0 -> "Withdrawal recorded"
                    isEmi -> "EMI payment logged"
                    else -> "Deposit added"
                }
            }
        )
    }

    confirmAction?.let { action ->
        val dialogTitle: String
        val dialogBody: String
        val confirmLabel: String
        val confirmColor: Color
        when (action) {
            "complete" -> {
                dialogTitle = "Mark as Completed?"
                dialogBody = if (!goal.openEnded && goal.targetAmount > 0.0 && remainingAmount > 0.001) {
                    "Records the remaining ${formatMoney(remainingAmount, prefs.currencyCode, prefs.numberLocale)} to bring \"${goal.title}\" to 100% and moves it to Completed history."
                } else {
                    "Moves \"${goal.title}\" to History as Completed. You can reactivate it later."
                }
                confirmLabel = "Complete"
                confirmColor = ext.positive
            }
            "cancel" -> {
                dialogTitle = "Cancel this Goal?"
                dialogBody = "Stops tracking \"${goal.title}\" and moves it to History as Cancelled. You can reactivate it later."
                confirmLabel = "Cancel Goal"
                confirmColor = ext.warning
            }
            "reactivate" -> {
                dialogTitle = "Reactivate this Goal?"
                dialogBody = "Move \"${goal.title}\" back to Active goals so you can continue tracking it?"
                confirmLabel = "Reactivate"
                confirmColor = ext.accent
            }
            else -> {
                dialogTitle = "Delete permanently?"
                dialogBody = "Permanently deletes \"${goal.title}\" and all ${contributions.size} recorded entries with no history record. This cannot be undone."
                confirmLabel = "Delete"
                confirmColor = ext.danger
            }
        }
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text(dialogTitle) },
            text = { Text(dialogBody) },
            confirmButton = {
                TextButton(onClick = {
                    when (action) {
                        "complete" -> {
                            val updates: Map<String, Any> = if (!goal.openEnded && goal.targetAmount > 0.0 && remainingAmount > 0.001) {
                                val completionEntry = mapOf(
                                    "id" to UUID.randomUUID().toString(),
                                    "amount" to remainingAmount,
                                    "date" to todayIsoDate(),
                                    "note" to if (isEmi) "Final settlement (completed)" else "Completed goal balance",
                                    "timestampMs" to System.currentTimeMillis()
                                )
                                mapOf(
                                    "status" to "completed",
                                    "savedAmount" to goal.targetAmount,
                                    "contributions" to (goal.contributions + completionEntry).takeLast(200)
                                )
                            } else {
                                mapOf("status" to "completed")
                            }
                            onUpdateGoal(updates, "Marked completed")
                            onDismiss()
                        }
                        "cancel" -> {
                            onUpdateGoal(mapOf("status" to "cancelled"), "Goal cancelled")
                            onDismiss()
                        }
                        "reactivate" -> {
                            onUpdateGoal(mapOf("status" to "active"), "Goal reactivated")
                            onDismiss()
                        }
                        else -> onDeleteGoal()
                    }
                    confirmAction = null
                }) {
                    Text(confirmLabel, color = confirmColor, fontWeight = FontWeight.SemiBold)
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
            title = { Text(if (isEmi) "Remove Payment?" else "Remove Contribution?") },
            text = { Text("This entry will be removed from \"${goal.title}\" and its balance updated.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteContribution(cid)
                    deleteContribId = null
                    localToast = if (isEmi) "Payment removed" else "Contribution removed"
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalEntryModal(
    goal: SavingGoal,
    prefs: AppPreferences,
    quickFillAmount: Double,
    quickFillLabel: String,
    onDismiss: () -> Unit,
    onSave: (Double, String, String) -> Unit
) {
    val ext = LocalClydeColors.current
    val context = LocalContext.current
    val isEmi = goal.goalType == "emi"

    var step by remember { mutableStateOf("input") }
    var mode by remember { mutableStateOf("deposit") }
    var amountStr by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(todayIsoDate()) }
    var showDatePicker by remember { mutableStateOf(false) }

    val isWithdraw = mode == "withdraw"
    val amountVal = amountStr.toDoubleOrNull() ?: 0.0
    val exceedsBalance = isWithdraw && amountVal > goal.savedAmount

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
                        text = when {
                            isEmi && isWithdraw -> "Adjustment"
                            isEmi -> "Log Payment"
                            isWithdraw -> "Withdraw"
                            else -> "Add Deposit"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                ClydeCircleButton(SolarIcons.Close, "Close", onDismiss)
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState == "review"
                    ((fadeIn(tween(200)) + slideInHorizontally(tween(240)) { if (forward) it / 4 else -it / 4 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { if (forward) -it / 4 else it / 4 }))
                        .using(SizeTransform(clip = false))
                },
                label = "goal_entry_step"
            ) { currentStep ->
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (currentStep == "input") {
                        NeuSegmentedToggle(
                            options = if (isEmi) {
                                listOf("deposit" to "EMI Payment", "withdraw" to "Adjustment")
                            } else {
                                listOf("deposit" to "Deposit", "withdraw" to "Withdraw")
                            },
                            selectedKey = mode,
                            onSelect = {
                                mode = it
                                FeedbackEngine.tap(context, prefs, "toggle")
                            },
                            activeColor = if (isWithdraw) ext.danger else ext.positive
                        )

                        val displayStr = "${currencySymbol(prefs.currencyCode)}$amountStr"
                        val readoutSize = when {
                            displayStr.length >= 12 -> 30.sp
                            displayStr.length >= 9 -> 36.sp
                            else -> 44.sp
                        }
                        val readoutColor = if (isWithdraw) ext.danger else ext.positive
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

                        val showQuickFill = !isWithdraw && quickFillAmount > 0.0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ClydePillButton(
                                text = if (showQuickFill) quickFillLabel else "Clear",
                                secondary = true,
                                onClick = {
                                    if (showQuickFill) {
                                        amountStr = String.format(Locale.US, "%.2f", quickFillAmount)
                                            .trimEnd('0')
                                            .trimEnd('.')
                                        FeedbackEngine.tap(context, prefs, "keypad")
                                    } else {
                                        amountStr = "0"
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                            ClydePillButton(
                                text = "Continue",
                                enabled = amountVal > 0.0,
                                containerColor = if (isWithdraw) ext.danger else ext.positive,
                                onClick = { step = "review" },
                                modifier = Modifier.weight(1f)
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
                                color = if (isWithdraw) ext.danger else ext.positive
                            )
                        }

                        if (exceedsBalance) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(ext.dangerSoft)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = styledCurrencyAnnotated(
                                        text = "Exceeds current balance of ${formatMoney(goal.savedAmount, prefs.currencyCode, prefs.numberLocale)}.",
                                        baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = ext.danger
                                    ),
                                    style = MaterialTheme.typography.labelMedium
                                )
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
                                label = { Text("Note (optional)") },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        SlideToConfirmBar(
                            label = when {
                                isEmi && isWithdraw -> "Slide to Adjust Balance"
                                isEmi -> "Slide to Log Payment"
                                isWithdraw -> "Slide to Withdraw"
                                else -> "Slide to Add Deposit"
                            },
                            enabled = amountVal > 0.0 && !exceedsBalance,
                            accentColor = if (isWithdraw) ext.danger else ext.positive,
                            onConfirmed = {
                                FeedbackEngine.tap(context, prefs, "confirm")
                                onSave(if (isWithdraw) -amountVal else amountVal, date, notes.trim())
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
