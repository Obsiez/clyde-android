package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.AppPreferences
import com.example.data.CustomTagDef
import com.example.data.Customer
import com.example.data.LedgerTransaction
import com.example.data.ReminderItem
import com.example.data.TagConfig
import com.example.data.WeatherState
import com.example.data.mapToCustomTag
import com.example.ui.components.ClydeCard
import com.example.ui.components.ClydeCircleButton
import com.example.ui.components.ClydeEmptyState
import com.example.ui.components.ClydeFloatingSheet
import com.example.ui.components.ClydePillButton
import com.example.ui.components.DonutSlice
import com.example.ui.components.HeroAmountText
import com.example.ui.components.MiniTubePreview
import com.example.ui.components.MoneyText
import com.example.ui.components.NeuOrbitalGauge
import com.example.ui.components.NeuProgressBar
import com.example.ui.components.NeuSegmentedToggle
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.TagDonutChart
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuInset
import com.example.ui.theme.neuRaised
import com.example.util.DEFAULT_DUE_TAGS
import com.example.util.DEFAULT_PAYMENT_TAGS
import com.example.util.formatMoney
import com.example.util.formatTimeMs
import com.example.util.friendlyDate
import com.example.util.lastNMonthKeys
import com.example.util.monthKeyFromIso
import com.example.util.parseHexColor
import com.example.util.shiftIsoDate
import com.example.util.tagIconVector
import com.example.util.todayIsoDate
import java.util.Calendar
import kotlin.math.roundToInt

internal val DEFAULT_DASHBOARD_KEYS = listOf(
    "daily_pulse",
    "insights",
    "tag_intelligence",
    "priority_receivables",
    "today"
)

internal fun dashboardSectionLabel(key: String): String = when (key) {
    "daily_pulse" -> "Daily Pulse"
    "insights" -> "Insights"
    "tag_intelligence" -> "Category Breakdown"
    "priority_receivables" -> "Priority Receivables"
    "today" -> "Today's Entries"
    else -> key
}

internal fun parseDashboardOrder(raw: String): List<String> {
    val parsed = raw.split(",").map { it.trim() }.filter { it in DEFAULT_DASHBOARD_KEYS }.distinct()
    return parsed + DEFAULT_DASHBOARD_KEYS.filterNot { it in parsed }
}

@Composable
fun HomeScreen(
    ownerName: String,
    weather: WeatherState,
    prefs: AppPreferences,
    selectedDate: String,
    onChangeDate: (String) -> Unit,
    customers: List<Customer>,
    transactions: List<LedgerTransaction>,
    reminders: List<ReminderItem>,
    tagConfig: TagConfig? = null,
    onUpdateDashboardOrder: (String) -> Unit = {},
    onLockPreview: () -> Unit = {},
    onOpenQuickEntry: (String?) -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenPaymentStash: () -> Unit,
    onOpenWeatherModal: () -> Unit,
    onOpenCustomerDetail: (Customer) -> Unit
) {
    val ext = LocalClydeColors.current
    val today = remember { todayIsoDate() }
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "GOOD MORNING"
            in 12..16 -> "GOOD AFTERNOON"
            else -> "GOOD EVENING"
        }
    }

    val activeCustomers = remember(customers) { customers.filterNot { it.deleted } }
    val totalOutstanding = remember(activeCustomers) {
        activeCustomers.filter { it.outstandingDue > 0 }.sumOf { it.outstandingDue }
    }
    val dayTxs = remember(transactions, selectedDate) {
        transactions.filter { it.date == selectedDate }
    }
    val collectedDay = remember(dayTxs) { dayTxs.filter { it.isPayment }.sumOf { it.amount } }
    val issuedDay = remember(dayTxs) { dayTxs.filter { it.isDue }.sumOf { it.amount } }
    val dayTotalVolume = (collectedDay + issuedDay).coerceAtLeast(0.01)

    val efficiency = remember(activeCustomers) {
        val billed = activeCustomers.sumOf { it.totalBilled }.coerceAtLeast(0.0)
        val paid = activeCustomers.sumOf { it.totalPaid }.coerceAtLeast(0.0)
        if (billed > 0) (paid / billed).toFloat().coerceIn(0f, 1f) else if (paid > 0) 1f else 0f
    }

    // Real 4-month mini tube fractions for the glowing Analytics spotlight
    val recentTubeFractions = remember(transactions) {
        val keys = lastNMonthKeys(4)
        val totals = keys.map { mk ->
            transactions.filter { monthKeyFromIso(it.date) == mk }.sumOf { it.amount }
        }
        val maxVol = totals.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        totals.mapIndexed { idx, v ->
            val raw = (v / maxVol).toFloat()
            if (raw <= 0.01f) listOf(0.22f, 0.34f, 0.28f, 0.18f)[idx % 4] else raw.coerceIn(0.18f, 1f)
        }
    }

    val priorityReceivables = remember(activeCustomers) {
        activeCustomers.filter { it.outstandingDue > 0.01 }
            .sortedByDescending { it.outstandingDue }
            .take(4)
    }

    val customTags = remember(tagConfig) { tagConfig?.customTags.orEmpty().map(::mapToCustomTag) }
    val activeReminders = remember(reminders) { reminders.filter { it.active }.take(3) }
    var chartType by remember { mutableStateOf("due") }
    val sectionOrder = remember(prefs.dashboardOrder) { parseDashboardOrder(prefs.dashboardOrder) }

    val tagSlices = remember(transactions, chartType) {
        val cutoff = shiftIsoDate(today, -30)
        val grouped = transactions.filter { it.type == chartType && it.date >= cutoff }
            .groupBy { it.tag.ifBlank { "General" } }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }.take(4)
        val colors = listOf(ext.accent, ext.positive, Color(0xFF28B5F4), Color(0xFFF462B8))
        grouped.mapIndexed { idx, e -> DonutSlice(e.key, e.value, colors[idx % colors.size]) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 126.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        // 1. Airy Top Bar — Greeting left + 2 widely spaced circular buttons right
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.6.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = ownerName.ifBlank { "CLYDE" },
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Weather button with subtle temp label inside a clean raised capsule
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .neuRaised(cornerRadius = 24.dp, offset = 4.dp, blur = 10.dp, isCircle = true)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenWeatherModal)
                            .padding(horizontal = 14.dp)
                            .testTag("weather_chip"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    weather.weatherCode >= 61 -> SolarIcons.Rain
                                    weather.weatherCode >= 1 -> SolarIcons.Cloud
                                    else -> SolarIcons.Sun
                                },
                                contentDescription = "Weather",
                                tint = ext.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (weather.tempC != null) "${weather.tempC.roundToInt()}°" else "--°",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    ClydeCircleButton(
                        icon = SolarIcons.Fingerprint,
                        contentDescription = "Test biometric lock",
                        onClick = onLockPreview,
                        visualSize = 48.dp,
                        testTag = "home_bio_test_btn"
                    )

                    ClydeCircleButton(
                        icon = SolarIcons.Bell,
                        contentDescription = "Reminders",
                        onClick = onOpenReminders,
                        badgeDot = activeReminders.isNotEmpty(),
                        visualSize = 48.dp,
                        testTag = "home_reminders_btn"
                    )
                }
            }
        }

        // 2. Sculpted Centerpiece Hero (Frameless on canvas with generous intentional empty space!)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "TOTAL RECEIVABLE",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.6.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                HeroAmountText(
                    amount = totalOutstanding,
                    currencyCode = prefs.currencyCode,
                    localeKey = prefs.numberLocale,
                    fontSize = 44.sp
                )
                Spacer(Modifier.height(28.dp))

                // Signature Orbital Dial Gauge (Fitness + Cybertruck + Sports fusion)
                NeuOrbitalGauge(
                    progress = efficiency,
                    centerLabel = "${(efficiency * 100).roundToInt()}%",
                    subtitle = "Collected",
                    diameter = 238.dp
                )

                Spacer(Modifier.height(30.dp))

                // Only 2 large sculpted buttons with generous 18.dp gap for crisp shadow separation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    ClydePillButton(
                        text = "Add Entry",
                        leadingIcon = SolarIcons.Plus,
                        onClick = { onOpenQuickEntry(null) },
                        modifier = Modifier.weight(1f),
                        testTag = "home_quick_entry_btn"
                    )
                    ClydePillButton(
                        text = "QR Stash",
                        leadingIcon = SolarIcons.QrCode,
                        onClick = onOpenPaymentStash,
                        secondary = true,
                        modifier = Modifier.weight(1f),
                        testTag = "home_qr_stash_btn"
                    )
                }
            }
        }

        // 3. Optional Quiet Reminder Whisper Strip (recessed well)
        if (activeReminders.isNotEmpty()) {
            item {
                val r = activeReminders.first()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuInset(cornerRadius = 24.dp, offset = 2.5.dp, blur = 6.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenReminders)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (r.reminderType == "emi") "EMI · ${r.goalTitle} (Day ${r.emiDayOfMonth})" else r.customerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = r.notes.ifBlank { "${activeReminders.size} active reminder(s)" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = SolarIcons.ChevronRight,
                        contentDescription = "Open reminders",
                        tint = ext.accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Dynamic order for the 5 rearrangeable cards
        sectionOrder.forEach { sectionKey ->
            when (sectionKey) {
                "daily_pulse" -> item(key = "section_daily_pulse") {
                    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daily Pulse",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                modifier = Modifier
                                    .neuInset(cornerRadius = 24.dp, offset = 2.5.dp, blur = 5.dp, isCircle = true)
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable { onChangeDate(shiftIsoDate(selectedDate, -1)) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        SolarIcons.ChevronLeft,
                                        contentDescription = "Previous day",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = friendlyDate(selectedDate),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                val canNext = selectedDate < today
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = canNext) {
                                            val next = shiftIsoDate(selectedDate, 1)
                                            if (next <= today) onChangeDate(next)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        SolarIcons.ChevronRight,
                                        contentDescription = "Next day",
                                        tint = if (canNext) MaterialTheme.colorScheme.onSurface else ext.inkTertiary.copy(alpha = 0.4f),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            ClydeCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 28.dp,
                                contentPadding = 20.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .neuInset(offset = 2.dp, blur = 5.dp, isCircle = true),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        SolarIcons.ArrowDownLeft,
                                        contentDescription = null,
                                        tint = ext.positive,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    "Collected",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                HeroAmountText(
                                    amount = collectedDay,
                                    currencyCode = prefs.currencyCode,
                                    localeKey = prefs.numberLocale,
                                    fontSize = 21.sp,
                                    color = ext.positive
                                )
                                Spacer(Modifier.height(14.dp))
                                NeuProgressBar(
                                    progress = (collectedDay / dayTotalVolume).toFloat(),
                                    colorStart = ext.positive.copy(alpha = 0.72f),
                                    colorEnd = ext.positive,
                                    height = 8.dp
                                )
                            }

                            ClydeCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 28.dp,
                                contentPadding = 20.dp
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .neuInset(offset = 2.dp, blur = 5.dp, isCircle = true),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        SolarIcons.ArrowUpRight,
                                        contentDescription = null,
                                        tint = ext.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    "Dues Issued",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                HeroAmountText(
                                    amount = issuedDay,
                                    currencyCode = prefs.currencyCode,
                                    localeKey = prefs.numberLocale,
                                    fontSize = 21.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(14.dp))
                                NeuProgressBar(
                                    progress = (issuedDay / dayTotalVolume).toFloat(),
                                    colorStart = ext.accent.copy(alpha = 0.7f),
                                    colorEnd = ext.accentDeep,
                                    height = 8.dp
                                )
                            }
                        }
                    }
                }

                "insights" -> item(key = "section_insights") {
                    ClydeCard(
                        cornerRadius = 32.dp,
                        contentPadding = 24.dp,
                        onClick = onOpenAnalytics,
                        modifier = Modifier.testTag("home_analytics_btn")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "INSIGHTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 1.6.sp,
                                    color = ext.accent
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Cash Flow",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "6-month glowing flow & rankings",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Explore",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ext.accent
                                    )
                                    Icon(
                                        SolarIcons.ArrowRight,
                                        contentDescription = null,
                                        tint = ext.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            MiniTubePreview(fractions = recentTubeFractions)
                        }
                    }
                }

                "tag_intelligence" -> item(key = "section_tag_intelligence") {
                    ClydeCard(cornerRadius = 32.dp, contentPadding = 24.dp) {
                        Text(
                            "Category Breakdown",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(16.dp))
                        NeuSegmentedToggle(
                            options = listOf("due" to "Dues", "payment" to "Payments"),
                            selectedKey = chartType,
                            onSelect = { chartType = it },
                            activeColor = if (chartType == "payment") ext.positive else ext.accent
                        )
                        Spacer(Modifier.height(24.dp))
                        TagDonutChart(slices = tagSlices, currencyCode = prefs.currencyCode)
                    }
                }

                "priority_receivables" -> if (priorityReceivables.isNotEmpty()) {
                    item(key = "section_priority_header") {
                        SectionHeaderRow(title = "Priority Receivables")
                    }
                    items(priorityReceivables, key = { "prio_${it.id}" }) { cust ->
                        ClydeCard(
                            cornerRadius = 26.dp,
                            contentPadding = 18.dp,
                            onClick = { onOpenCustomerDetail(cust) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .neuInset(offset = 2.5.dp, blur = 5.dp, isCircle = true),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cust.name.take(2).uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ext.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        cust.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        if (cust.isCreditCard) "Credit Card · Day ${cust.billingDay}"
                                        else cust.phone.ifBlank { "Standard Account" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                MoneyText(
                                    text = formatMoney(cust.outstandingDue, prefs.currencyCode, prefs.numberLocale),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.danger
                                )
                            }
                        }
                    }
                }

                "today" -> {
                    item(key = "section_today_header") {
                        SectionHeaderRow(
                            title = "${friendlyDate(selectedDate)} (${dayTxs.size})",
                            actionText = "Add",
                            onAction = { onOpenQuickEntry(null) }
                        )
                    }
                    if (dayTxs.isEmpty()) {
                        item(key = "section_today_empty") {
                            ClydeEmptyState(
                                title = "Quiet day so far",
                                subtitle = "No entries logged for ${friendlyDate(selectedDate)}.",
                                actionLabel = "Add First Entry",
                                onAction = { onOpenQuickEntry(null) }
                            )
                        }
                    } else {
                        items(dayTxs, key = { it.id }) { tx ->
                            TransactionRowCard(
                                tx = tx,
                                prefs = prefs,
                                customTags = customTags,
                                showAccountName = true,
                                onClick = {
                                    activeCustomers.firstOrNull { it.id == tx.customerId }?.let(onOpenCustomerDetail)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

}

@Composable
fun DashboardOrderSheet(
    initialOrder: List<String>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    val ext = LocalClydeColors.current
    val density = LocalDensity.current
    val rowSwapPx = remember(density) { with(density) { 64.dp.toPx() } }
    var order by remember(initialOrder) { mutableStateOf(initialOrder) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val currentOrder by rememberUpdatedState(order)
    val isDraggingAny = draggingKey != null

    ClydeFloatingSheet(
        onDismiss = onDismiss,
        isDragLocked = isDraggingAny
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Arrange Dashboard", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Drag grip to reorder sections",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { order = DEFAULT_DASHBOARD_KEYS }) {
                    Text("Reset", color = ext.accent)
                }
            }

            val listState = rememberLazyListState()
            val edgeThresholdPx = remember(density) { with(density) { 48.dp.toPx() } }
            val scrollStepPx = remember(density) { with(density) { 9.dp.toPx() } }
            LaunchedEffect(draggingKey) {
                val activeKey = draggingKey ?: return@LaunchedEffect
                while (true) {
                    val activeInfo = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == activeKey }
                    if (activeInfo != null) {
                        val top = activeInfo.offset + dragOffset
                        val bottom = top + activeInfo.size
                        val vpStart = listState.layoutInfo.viewportStartOffset
                        val vpEnd = listState.layoutInfo.viewportEndOffset
                        when {
                            top < vpStart + edgeThresholdPx && listState.canScrollBackward -> {
                                listState.scrollBy(-scrollStepPx)
                            }
                            bottom > vpEnd - edgeThresholdPx && listState.canScrollForward -> {
                                listState.scrollBy(scrollStepPx)
                            }
                        }
                    }
                    kotlinx.coroutines.delay(16L)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(order, key = { _, k -> k }) { index, key ->
                    val isDragging = draggingKey == key
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 10f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffset else 0f
                                scaleX = if (isDragging) 1.02f else 1f
                                scaleY = if (isDragging) 1.02f else 1f
                            }
                            .neuRaised(cornerRadius = 22.dp, offset = 3.dp, blur = 8.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .pointerInput(key) {
                                    try {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                draggingKey = key
                                                dragOffset = 0f
                                            },
                                            onDragEnd = {
                                                draggingKey = null
                                                dragOffset = 0f
                                            },
                                            onDragCancel = {
                                                draggingKey = null
                                                dragOffset = 0f
                                            },
                                            onVerticalDrag = { change, delta ->
                                                change.consume()
                                                dragOffset += delta
                                                val list = currentOrder
                                                val currentIdx = list.indexOf(key)
                                                if (currentIdx != -1) {
                                                    if (dragOffset > rowSwapPx && currentIdx < list.lastIndex) {
                                                        order = list.toMutableList().apply {
                                                            val moved = removeAt(currentIdx)
                                                            add(currentIdx + 1, moved)
                                                        }
                                                        dragOffset -= rowSwapPx
                                                    } else if (dragOffset < -rowSwapPx && currentIdx > 0) {
                                                        order = list.toMutableList().apply {
                                                            val moved = removeAt(currentIdx)
                                                            add(currentIdx - 1, moved)
                                                        }
                                                        dragOffset += rowSwapPx
                                                    }
                                                }
                                            }
                                        )
                                    } finally {
                                        if (draggingKey == key) {
                                            draggingKey = null
                                            dragOffset = 0f
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                SolarIcons.GripVertical,
                                contentDescription = "Drag to reorder",
                                tint = if (isDragging) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = dashboardSectionLabel(key),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            ClydePillButton(
                text = "Save Order",
                onClick = { onSave(order) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun TransactionRowCard(
    tx: LedgerTransaction,
    prefs: AppPreferences,
    customTags: List<CustomTagDef> = emptyList(),
    showAccountName: Boolean = true,
    onClick: () -> Unit,
    contentPadding: Dp = 18.dp,
    trailing: @Composable (() -> Unit)? = null,
    footer: @Composable (() -> Unit)? = null
) {
    val ext = LocalClydeColors.current
    val tagDef = (customTags + DEFAULT_DUE_TAGS + DEFAULT_PAYMENT_TAGS).firstOrNull {
        it.name.equals(tx.tag, ignoreCase = true)
    }
    val iconColor = tagDef?.let { parseHexColor(it.colorHex, if (tx.isPayment) ext.positive else ext.accent) }
        ?: if (tx.isPayment) ext.positive else ext.accent
    val titleText = tx.tag.ifBlank { if (tx.isPayment) "Payment" else "Due" }
    val subtitleText = listOfNotNull(
        tx.customerName.takeIf { showAccountName && it.isNotBlank() },
        tx.description.takeIf { it.isNotBlank() },
        formatTimeMs(tx.timestampMs, prefs.use24Hour).takeIf { it.isNotBlank() }
    ).joinToString(" · ")

    ClydeCard(cornerRadius = 26.dp, contentPadding = contentPadding, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .neuInset(offset = 2.dp, blur = 5.dp, isCircle = true),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tagIconVector(
                        tx.customIcon.ifBlank { tagDef?.iconKey ?: if (tx.isPayment) "payments" else "receipt" }
                    ),
                    contentDescription = titleText,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tx.edited) {
                        Text(
                            "Edited",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.warning,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ext.warningSoft)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitleText.ifBlank { if (tx.isPayment) "Payment received" else "Due recorded" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            MoneyText(
                text = (if (tx.isPayment) "+" else "−") + formatMoney(tx.amount, prefs.currencyCode, prefs.numberLocale),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (tx.isPayment) ext.positive else MaterialTheme.colorScheme.onSurface
            )
            if (trailing != null) trailing()
        }
        if (footer != null) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            )
            Spacer(Modifier.height(6.dp))
            footer()
        }
    }
}
