package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPreferences
import com.example.data.Customer
import com.example.data.LedgerTransaction
import com.example.ui.components.CapsuleBarChart
import com.example.ui.components.ClydeCard
import com.example.ui.components.ClydeCircleButton
import com.example.ui.components.DualSplineTrendChart
import com.example.ui.components.HeroAmountText
import com.example.ui.components.MoneyText
import com.example.ui.components.MonthlyChartPoint
import com.example.ui.components.NeuProgressBar
import com.example.ui.components.NeuSegmentedToggle
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuInset
import com.example.ui.theme.styledCurrencyAnnotated
import com.example.util.formatCompactMoney
import com.example.util.formatMoney
import com.example.util.fullMonthLabel
import com.example.util.lastNMonthKeys
import com.example.util.monthKeyFromIso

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
    var chartMode by remember { mutableStateOf("bars") }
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
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 60.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ClydeCircleButton(SolarIcons.ArrowLeft, "Back", onBack)
                Column {
                    Text("Statistics", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "${fullMonthLabel(activeMonth.monthKey)} · ${activeMonth.count} entries",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Spacious 2-card KPI pair (instead of cramming 3 tiny boxes!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                ClydeCard(modifier = Modifier.weight(1f), cornerRadius = 28.dp, contentPadding = 20.dp) {
                    Text("COLLECTED", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    HeroAmountText(
                        amount = activeMonth.payments,
                        currencyCode = prefs.currencyCode,
                        localeKey = prefs.numberLocale,
                        fontSize = 23.sp,
                        color = ext.positive
                    )
                }
                ClydeCard(modifier = Modifier.weight(1f), cornerRadius = 28.dp, contentPadding = 20.dp) {
                    Text("DUES ADDED", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    HeroAmountText(
                        amount = activeMonth.dues,
                        currencyCode = prefs.currencyCode,
                        localeKey = prefs.numberLocale,
                        fontSize = 23.sp,
                        color = ext.accent
                    )
                }
            }
        }

        // 6-Month Glowing Vertical Tubes / Trend Card
        item {
            ClydeCard(cornerRadius = 32.dp, contentPadding = 24.dp) {
                Text("6-Month Flow", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(16.dp))
                NeuSegmentedToggle(
                    options = listOf("bars" to "Tubes", "trend" to "Trend"),
                    selectedKey = chartMode,
                    onSelect = { chartMode = it }
                )
                Spacer(Modifier.height(22.dp))
                if (chartMode == "bars") {
                    CapsuleBarChart(points, prefs.currencyCode, selectedIdx, { selectedIdx = it })
                } else {
                    DualSplineTrendChart(points, prefs.currencyCode, selectedIdx, { selectedIdx = it })
                }
            }
        }

        // Recessed Cash vs Credit Split
        item {
            ClydeCard(cornerRadius = 30.dp, contentPadding = 22.dp) {
                Text("Cash vs. Credit Split", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(16.dp))
                val cashRatio = (totalCashIn / splitTotal).toFloat().coerceIn(0f, 1f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .neuInset(cornerRadius = 8.dp, offset = 2.dp, blur = 4.dp, isCircle = true)
                ) {
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .weight(cashRatio.coerceAtLeast(0.02f))
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(ext.positive.copy(alpha = 0.78f), ext.positive)))
                    )
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .weight((1f - cashRatio).coerceAtLeast(0.02f))
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(ext.accent, ext.accentDeep)))
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = styledCurrencyAnnotated(
                            text = "Received ${(cashRatio * 100).toInt()}% · ${formatCompactMoney(totalCashIn, prefs.currencyCode)}",
                            baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.positive
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = styledCurrencyAnnotated(
                            text = "Credit ${((1f - cashRatio) * 100).toInt()}% · ${formatCompactMoney(totalCreditOut, prefs.currencyCode)}",
                            baseFamily = MaterialTheme.typography.labelMedium.fontFamily!!,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ext.accent
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        item { Text("Top Paying Accounts", style = MaterialTheme.typography.headlineMedium) }
        if (topPaying.isEmpty()) {
            item { Text("No payments recorded yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            val maxPaid = topPaying.maxOf { it.totalPaid }.coerceAtLeast(1.0)
            items(topPaying, key = { "pay_${it.id}" }) { c ->
                ClydeCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(c.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        MoneyText(
                            text = formatMoney(c.totalPaid, prefs.currencyCode, prefs.numberLocale),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ext.positive
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    NeuProgressBar(
                        progress = (c.totalPaid / maxPaid).toFloat(),
                        colorStart = ext.positive.copy(alpha = 0.72f),
                        colorEnd = ext.positive,
                        height = 8.dp
                    )
                }
            }
        }

        item { Text("Top Outstanding", style = MaterialTheme.typography.headlineMedium) }
        if (topOwing.isEmpty()) {
            item { Text("All accounts are settled!", style = MaterialTheme.typography.bodyMedium, color = ext.positive) }
        } else {
            val maxDue = topOwing.maxOf { it.outstandingDue }.coerceAtLeast(1.0)
            items(topOwing, key = { "due_${it.id}" }) { c ->
                ClydeCard(cornerRadius = 26.dp, contentPadding = 18.dp) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(c.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        MoneyText(
                            text = formatMoney(c.outstandingDue, prefs.currencyCode, prefs.numberLocale),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ext.danger
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    NeuProgressBar(
                        progress = (c.outstandingDue / maxDue).toFloat(),
                        colorStart = ext.accent,
                        colorEnd = ext.accentDeep,
                        height = 8.dp
                    )
                }
            }
        }
    }
}
