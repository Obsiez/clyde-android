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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPreferences
import com.example.data.Customer
import com.example.data.LedgerTransaction
import com.example.ui.components.*
import com.example.ui.theme.LocalClydeColors
import com.example.util.*

@Composable
fun AnalyticsScreen(
    prefs: AppPreferences,
    customers: List<Customer>,
    transactions: List<LedgerTransaction>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val ext = LocalClydeColors.current
    val months = remember { lastNMonthKeys(6) }
    val points = remember(transactions, months) {
        months.map { mk ->
            val txs = transactions.filter { monthKeyFromIso(it.date) == mk }
            MonthlyChartPoint(
                monthKey = mk,
                dues = txs.filter { it.isDue }.sumOf { it.amount },
                payments = txs.filter { it.isPayment }.sumOf { it.amount },
                count = txs.size
            )
        }
    }
    var selectedIdx by remember { mutableIntStateOf(months.lastIndex) }
    var chartMode by remember { mutableStateOf("bars") } // "bars" | "trend"
    val activeMonth = points.getOrNull(selectedIdx) ?: points.last()

    val totalCashIn = remember(transactions) { transactions.filter { it.isPayment }.sumOf { it.amount } }
    val totalCreditOut = remember(transactions) { transactions.filter { it.isDue }.sumOf { it.amount } }
    val splitTotal = (totalCashIn + totalCreditOut).coerceAtLeast(0.01)

    val topPaying = remember(customers) {
        customers.filterNot { it.deleted }.filter { it.totalPaid > 0 }.sortedByDescending { it.totalPaid }.take(5)
    }
    val topOwing = remember(customers) {
        customers.filterNot { it.deleted }.filter { it.outstandingDue > 0 }.sortedByDescending { it.outstandingDue }.take(5)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClydeCircleButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
                Column {
                    Text("Analytics", style = MaterialTheme.typography.headlineLarge)
                    Text(fullMonthLabel(activeMonth.monthKey), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // KPI Summary Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ClydeCard(modifier = Modifier.weight(1f), cornerRadius = 24.dp, contentPadding = 14.dp) {
                    Text("Collected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        formatCompactMoney(activeMonth.payments, prefs.currencyCode),
                        style = MaterialTheme.typography.titleLarge,
                        color = ext.positive,
                        fontWeight = FontWeight.Bold
                    )
                }
                ClydeCard(modifier = Modifier.weight(1f), cornerRadius = 24.dp, contentPadding = 14.dp) {
                    Text("Dues Added", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        formatCompactMoney(activeMonth.dues, prefs.currencyCode),
                        style = MaterialTheme.typography.titleLarge,
                        color = ext.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                ClydeCard(modifier = Modifier.weight(1f), cornerRadius = 24.dp, contentPadding = 14.dp) {
                    Text("Entries", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${activeMonth.count}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 6-Month Chart Card (Aave_iOS_56 capsule bars or smooth spline curves)
        item {
            ClydeCard(cornerRadius = 30.dp, contentPadding = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("6-Month Flow", style = MaterialTheme.typography.titleLarge)
                    Row(
                        modifier = Modifier.clip(CircleShape).background(ext.mutedPill).padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("bars" to Icons.Rounded.BarChart, "trend" to Icons.Rounded.ShowChart).forEach { (key, icon) ->
                            val selected = chartMode == key
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) MaterialTheme.colorScheme.surface else Color.Transparent)
                                    .clickable { chartMode = key }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(icon, key, tint = if (selected) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (chartMode == "bars") {
                    CapsuleBarChart(points, prefs.currencyCode, selectedIdx, { selectedIdx = it })
                } else {
                    DualSplineTrendChart(points, prefs.currencyCode, selectedIdx, { selectedIdx = it })
                }
            }
        }

        // Proportional Cash vs Credit Split
        item {
            ClydeCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
                Text("Cash vs. Credit Split", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                val cashRatio = (totalCashIn / splitTotal).toFloat().coerceIn(0f, 1f)
                Row(modifier = Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(ext.accentSoft)) {
                    Box(Modifier.fillMaxHeight().weight(cashRatio.coerceAtLeast(0.01f)).background(ext.positive))
                    Box(Modifier.fillMaxHeight().weight((1f - cashRatio).coerceAtLeast(0.01f)).background(ext.accent))
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Received ${(cashRatio * 100).toInt()}% · ${formatCompactMoney(totalCashIn, prefs.currencyCode)}", style = MaterialTheme.typography.labelMedium, color = ext.positive)
                    Text("Credit ${((1f - cashRatio) * 100).toInt()}% · ${formatCompactMoney(totalCreditOut, prefs.currencyCode)}", style = MaterialTheme.typography.labelMedium, color = ext.accent)
                }
            }
        }

        // Top Paying Leaderboard
        item {
            Text("Top Paying Accounts", style = MaterialTheme.typography.titleLarge)
        }
        if (topPaying.isEmpty()) {
            item { Text("No payments recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            val maxPaid = topPaying.maxOf { it.totalPaid }.coerceAtLeast(1.0)
            items(topPaying, key = { "pay_${it.id}" }) { c ->
                ClydeCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(c.name, style = MaterialTheme.typography.titleMedium)
                        Text(formatMoney(c.totalPaid, prefs.currencyCode, prefs.numberLocale), style = MaterialTheme.typography.titleMedium, color = ext.positive, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(ext.mutedPill)) {
                        Box(Modifier.fillMaxWidth((c.totalPaid / maxPaid).toFloat()).fillMaxHeight().clip(CircleShape).background(ext.positive))
                    }
                }
            }
        }

        // Top Owing Leaderboard
        item {
            Text("Top Outstanding Balances", style = MaterialTheme.typography.titleLarge)
        }
        if (topOwing.isEmpty()) {
            item { Text("All accounts are settled!", style = MaterialTheme.typography.bodyMedium, color = ext.positive) }
        } else {
            val maxDue = topOwing.maxOf { it.outstandingDue }.coerceAtLeast(1.0)
            items(topOwing, key = { "due_${it.id}" }) { c ->
                ClydeCard(cornerRadius = 20.dp, contentPadding = 14.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(c.name, style = MaterialTheme.typography.titleMedium)
                        Text(formatMoney(c.outstandingDue, prefs.currencyCode, prefs.numberLocale), style = MaterialTheme.typography.titleMedium, color = ext.danger, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(ext.mutedPill)) {
                        Box(Modifier.fillMaxWidth((c.outstandingDue / maxDue).toFloat()).fillMaxHeight().clip(CircleShape).background(ext.accent))
                    }
                }
            }
        }
    }
}
