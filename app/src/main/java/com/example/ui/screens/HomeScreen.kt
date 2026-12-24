package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalClydeColors
import com.example.util.*
import java.util.Calendar
import kotlin.math.roundToInt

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
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val activeCustomers = remember(customers) { customers.filterNot { it.deleted } }
    val totalOutstanding = remember(activeCustomers) { activeCustomers.filter { it.outstandingDue > 0 }.sumOf { it.outstandingDue } }
    val dayTxs = remember(transactions, selectedDate) { transactions.filter { it.date == selectedDate } }
    val collectedDay = remember(dayTxs) { dayTxs.filter { it.isPayment }.sumOf { it.amount } }
    val issuedDay = remember(dayTxs) { dayTxs.filter { it.isDue }.sumOf { it.amount } }
    val dayTotalVolume = (collectedDay + issuedDay).coerceAtLeast(0.01)
    val efficiency = remember(transactions, activeCustomers) {
        val billed = activeCustomers.sumOf { it.totalBilled }.coerceAtLeast(0.0)
        val paid = activeCustomers.sumOf { it.totalPaid }.coerceAtLeast(0.0)
        if (billed > 0) (paid / billed).toFloat().coerceIn(0f, 1f) else if (paid > 0) 1f else 0f
    }

    val priorityReceivables = remember(activeCustomers) {
        activeCustomers.filter { it.outstandingDue > 0.01 }
            .sortedByDescending { it.outstandingDue }
            .take(4)
    }

    val activeReminders = remember(reminders) { reminders.filter { it.active }.take(3) }
    var chartType by remember { mutableStateOf("due") }
    val tagSlices = remember(transactions, chartType) {
        val cutoff = shiftIsoDate(today, -30)
        val grouped = transactions.filter { it.type == chartType && it.date >= cutoff }
            .groupBy { it.tag.ifBlank { "General" } }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries.sortedByDescending { it.value }.take(5)
        val colors = listOf(ext.accent, ext.positive, ext.warning, Color(0xFFEC4899), Color(0xFF06B6D4))
        grouped.mapIndexed { idx, e -> DonutSlice(e.key, e.value, colors[idx % colors.size]) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Greeting & Weather Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = ownerName.ifBlank { "CLYDE" },
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // Clickable Live Weather Chip
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = if (ext.isDark) 0.dp else 4.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenWeatherModal)
                        .testTag("weather_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                weather.weatherCode >= 61 -> Icons.Rounded.Umbrella
                                weather.weatherCode >= 1 -> Icons.Rounded.Cloud
                                else -> Icons.Rounded.WbSunny
                            },
                            contentDescription = "Weather",
                            tint = ext.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (weather.tempC != null) "${weather.tempC.roundToInt()}° · ${weather.city}" else weather.city,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 2. Toggleable Upcoming Reminders Strip
        if (prefs.showUpcomingReminders && activeReminders.isNotEmpty()) {
            item {
                val r = activeReminders.first()
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ext.accentSoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenReminders)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = ext.accent, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (r.reminderType == "emi") "EMI: ${r.goalTitle} (Day ${r.emiDayOfMonth})" else r.customerName,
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
                        Text(
                            text = "View",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 3. Aave-Style Hero Receivable & Radial Collection Efficiency Card
        item {
            ClydeCard(cornerRadius = 32.dp, contentPadding = 22.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(if (totalOutstanding > 0) ext.accent else ext.positive))
                        Text(
                            text = "Total Receivable",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    HeroAmountText(
                        amount = totalOutstanding,
                        currencyCode = prefs.currencyCode,
                        localeKey = prefs.numberLocale,
                        fontSize = 44.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    RadialArcGauge(
                        progress = efficiency,
                        centerLabel = "${(efficiency * 100).roundToInt()}%",
                        subtitle = "Collection Efficiency",
                        size = 196.dp
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ClydePillButton(
                            text = "Add Entry",
                            leadingIcon = Icons.Rounded.Add,
                            onClick = { onOpenQuickEntry(null) },
                            modifier = Modifier.weight(1f),
                            testTag = "home_quick_entry_btn"
                        )
                        ClydePillButton(
                            text = "QR Stash",
                            leadingIcon = Icons.Rounded.QrCode2,
                            onClick = onOpenPaymentStash,
                            secondary = true,
                            modifier = Modifier.weight(1f),
                            testTag = "home_qr_stash_btn"
                        )
                    }
                }
            }
        }

        // 4. Date Switcher & Quick Utility Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onChangeDate(shiftIsoDate(selectedDate, -1)) }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Previous day", modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = friendlyDate(selectedDate),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = {
                                val next = shiftIsoDate(selectedDate, 1)
                                if (next <= today) onChangeDate(next)
                            },
                            enabled = selectedDate < today
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Next day", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ClydeCircleButton(Icons.Rounded.Analytics, "Analytics", onOpenAnalytics, testTag = "home_analytics_btn")
                    ClydeCircleButton(Icons.Rounded.Notifications, "Reminders", onOpenReminders, badgeDot = activeReminders.isNotEmpty(), testTag = "home_reminders_btn")
                }
            }
        }

        // 5. Daily KPI Cards (Collected & Dues Issued)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClydeCard(modifier = Modifier.weight(1f), cornerRadius = 24.dp, contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(ext.positive))
                        Text("Collected", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    HeroAmountText(
                        amount = collectedDay,
                        currencyCode = prefs.currencyCode,
                        localeKey = prefs.numberLocale,
                        fontSize = 22.sp,
                        color = ext.positive
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(ext.mutedPill)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth((collectedDay / dayTotalVolume).toFloat().coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(ext.positive)
                        )
                    }
                }
                ClydeCard(modifier = Modifier.weight(1f), cornerRadius = 24.dp, contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(ext.accent))
                        Text("Dues Issued", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    HeroAmountText(
                        amount = issuedDay,
                        currencyCode = prefs.currencyCode,
                        localeKey = prefs.numberLocale,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(ext.mutedPill)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth((issuedDay / dayTotalVolume).toFloat().coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(ext.accent, ext.accentDeep)))
                        )
                    }
                }
            }
        }

        // 6. Toggleable Tag Intelligence Donut Chart
        if (prefs.showTagChart) {
            item {
                ClydeCard(cornerRadius = 28.dp, contentPadding = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tag Intelligence", style = MaterialTheme.typography.titleLarge)
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ext.mutedPill)
                                .padding(3.dp)
                        ) {
                            listOf("due" to "Due", "payment" to "Paid").forEach { (key, lbl) ->
                                val active = chartType == key
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                        .clickable { chartType = key }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        lbl,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    TagDonutChart(slices = tagSlices, currencyCode = prefs.currencyCode)
                }
            }
        }

        // 7. Priority Receivables
        if (priorityReceivables.isNotEmpty()) {
            item {
                SectionHeaderRow(title = "Priority Receivables")
            }
            items(priorityReceivables, key = { "prio_${it.id}" }) { cust ->
                ClydeCard(
                    cornerRadius = 22.dp,
                    contentPadding = 14.dp,
                    onClick = { onOpenCustomerDetail(cust) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp).clip(CircleShape).background(ext.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cust.name.take(2).uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                color = ext.accentDeep,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cust.name, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            Text(
                                if (cust.isCreditCard) "Credit Card · Day ${cust.billingDay}" else cust.phone.ifBlank { "Standard Account" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = formatMoney(cust.outstandingDue, prefs.currencyCode, prefs.numberLocale),
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.danger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 8. Daily Entries Feed
        item {
            SectionHeaderRow(
                title = "${friendlyDate(selectedDate)} Entries (${dayTxs.size})",
                actionText = "Add",
                onAction = { onOpenQuickEntry(null) }
            )
        }
        if (dayTxs.isEmpty()) {
            item {
                ClydeEmptyState(
                    title = "No entries for ${friendlyDate(selectedDate)}",
                    subtitle = "Tap Add Entry to record a due or payment in seconds.",
                    actionLabel = "Add First Entry",
                    onAction = { onOpenQuickEntry(null) }
                )
            }
        } else {
            items(dayTxs, key = { it.id }) { tx ->
                TransactionRowCard(tx = tx, prefs = prefs, onClick = {
                    activeCustomers.firstOrNull { it.id == tx.customerId }?.let(onOpenCustomerDetail)
                })
            }
        }
    }
}

@Composable
fun TransactionRowCard(
    tx: LedgerTransaction,
    prefs: AppPreferences,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    val ext = LocalClydeColors.current
    val tagDef = (DEFAULT_DUE_TAGS + DEFAULT_PAYMENT_TAGS).firstOrNull { it.name.equals(tx.tag, ignoreCase = true) }
    val iconColor = if (tx.isPayment) ext.positive else parseHexColor(tagDef?.colorHex ?: "#8E84FF", ext.accent)
    ClydeCard(cornerRadius = 22.dp, contentPadding = 14.dp, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(iconColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tagIconVector(tx.customIcon.ifBlank { tagDef?.iconKey ?: if (tx.isPayment) "payments" else "receipt" }),
                    contentDescription = tx.tag,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tx.customerName, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    if (tx.edited) {
                        Text(
                            "Edited",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.warning,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ext.warningSoft)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = listOf(tx.tag, tx.description.takeIf { it.isNotBlank() }, formatTimeMs(tx.timestampMs).takeIf { it.isNotBlank() })
                        .filterNotNull().joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = (if (tx.isPayment) "+" else "-") + formatMoney(tx.amount, prefs.currencyCode, prefs.numberLocale),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (tx.isPayment) ext.positive else MaterialTheme.colorScheme.onSurface
            )
            if (trailing != null) trailing()
        }
    }
}
