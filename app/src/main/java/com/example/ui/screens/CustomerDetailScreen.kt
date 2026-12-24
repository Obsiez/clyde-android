package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalClydeColors
import com.example.util.*

@Composable
fun CustomerDetailScreen(
    customer: Customer,
    prefs: AppPreferences,
    transactions: List<LedgerTransaction>,
    archivedTransactions: List<LedgerTransaction>,
    paymentStash: PaymentStashProfile?,
    onBack: () -> Unit,
    onTogglePin: () -> Unit,
    onUpdateCustomer: (Map<String, Any>) -> Unit,
    onOpenQuickEntry: () -> Unit,
    onQuickSettle: (Double) -> Unit,
    onEditTx: (LedgerTransaction, String, Double, String, String, String) -> Unit,
    onDeleteTx: (LedgerTransaction) -> Unit,
    onArchiveOld: (List<LedgerTransaction>, Int) -> Unit,
    onNotify: (String) -> Unit
) {
    BackHandler { onBack() }
    val ext = LocalClydeColors.current
    val context = LocalContext.current

    val accountTxs = remember(transactions, customer.id) {
        transactions.filter { it.customerId == customer.id }.sortedByDescending { it.timestampMs }
    }
    val accountArchived = remember(archivedTransactions, customer.id) {
        archivedTransactions.filter { it.customerId == customer.id }
    }
    val tags = remember(accountTxs) {
        listOf("All") + accountTxs.map { it.tag.ifBlank { "General" } }.distinct()
    }
    var selectedTag by remember { mutableStateOf("All") }
    var visibleCount by remember { mutableIntStateOf(5) }
    var showTotalsExpanded by remember { mutableStateOf(false) }
    var showComposer by remember { mutableStateOf(false) }
    var showEditInfo by remember { mutableStateOf(false) }
    var showArchiveModal by remember { mutableStateOf(false) }
    var snapshotTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var auditTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var editTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var deleteTx by remember { mutableStateOf<LedgerTransaction?>(null) }

    val filteredTxs = remember(accountTxs, selectedTag) {
        if (selectedTag == "All") accountTxs else accountTxs.filter { it.tag.equals(selectedTag, true) }
    }

    val cycle = remember(customer.billingDay) { creditCardCycleRange(customer.billingDay.toInt()) }
    val unbilledSpend = remember(accountTxs, cycle) {
        accountTxs.filter { it.isDue && it.date >= cycle.unbilledStart && it.date <= cycle.unbilledEnd }.sumOf { it.amount }
    }
    val lastBilledSpend = remember(accountTxs, cycle) {
        accountTxs.filter { it.isDue && it.date >= cycle.lastBilledStart && it.date <= cycle.lastBilledEnd }.sumOf { it.amount }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClydeCircleButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ClydeCircleButton(Icons.Rounded.Edit, "Edit account", { showEditInfo = true })
                    ClydeCircleButton(
                        Icons.Rounded.PushPin,
                        "Pin",
                        onTogglePin,
                        tint = if (customer.pinned) ext.accent else MaterialTheme.colorScheme.onSurface
                    )
                    ClydeCircleButton(Icons.Rounded.Share, "Share Receipt", {
                        val bmp = ReceiptGenerator.generateReceiptBitmap(
                            customer = customer,
                            transactions = accountTxs,
                            currencyCode = prefs.currencyCode,
                            localeKey = prefs.numberLocale,
                            showWatermark = prefs.showWatermark,
                            darkTheme = prefs.darkMode
                        )
                        ReceiptGenerator.shareBitmap(context, bmp, "clyde_${customer.id.take(8)}")
                    })
                    ClydeCircleButton(Icons.Rounded.Inventory2, "Archive Statements", { showArchiveModal = true })
                }
            }
        }

        // Balance Hero Card
        item {
            ClydeCard(cornerRadius = 30.dp, contentPadding = 22.dp, onClick = { showTotalsExpanded = !showTotalsExpanded }) {
                Text(customer.name, style = MaterialTheme.typography.headlineMedium)
                Text(
                    if (customer.isCreditCard) "Credit Card · Billing Day ${customer.billingDay}" else customer.phone.ifBlank { "No phone number" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                HeroAmountText(
                    amount = customer.outstandingDue,
                    currencyCode = prefs.currencyCode,
                    localeKey = prefs.numberLocale,
                    fontSize = 38.sp,
                    color = if (customer.outstandingDue > 0.01) ext.danger else ext.positive
                )
                Text(
                    text = if (showTotalsExpanded) "Hide lifetime totals ▲" else "Tap for lifetime totals ▼",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.accent
                )
                if (showTotalsExpanded) {
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Total Billed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatMoney(customer.totalBilled, prefs.currencyCode, prefs.numberLocale), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total Paid", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatMoney(customer.totalPaid, prefs.currencyCode, prefs.numberLocale), style = MaterialTheme.typography.titleMedium, color = ext.positive, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClydePillButton("Add Entry", onClick = onOpenQuickEntry, leadingIcon = Icons.Rounded.Add, modifier = Modifier.weight(1f))
                    ClydePillButton("Remind", onClick = { showComposer = !showComposer }, secondary = true, leadingIcon = Icons.Rounded.Sms, modifier = Modifier.weight(1f))
                }
            }
        }

        // Credit Card Billing Cycle Dashboard
        if (customer.isCreditCard) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ClydeCard(modifier = Modifier.weight(1f), cornerRadius = 24.dp, contentPadding = 16.dp) {
                        Text("Current Unbilled", style = MaterialTheme.typography.labelMedium, color = ext.accent)
                        Spacer(Modifier.height(6.dp))
                        Text(formatMoney(unbilledSpend, prefs.currencyCode, prefs.numberLocale), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("${cycle.unbilledStart.takeLast(5)} – ${cycle.unbilledEnd.takeLast(5)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ClydeCard(modifier = Modifier.weight(1f), cornerRadius = 24.dp, contentPadding = 16.dp) {
                        Text("Last Statement", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        Text(formatMoney(lastBilledSpend, prefs.currencyCode, prefs.numberLocale), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("${cycle.lastBilledStart.takeLast(5)} – ${cycle.lastBilledEnd.takeLast(5)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (customer.outstandingDue > 0.01) {
                    Spacer(Modifier.height(10.dp))
                    ClydePillButton(
                        text = "1-Tap Quick Settle (${formatCompactMoney(customer.outstandingDue, prefs.currencyCode)})",
                        onClick = { onQuickSettle(customer.outstandingDue) },
                        containerColor = ext.positive,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Reminder Message Composer
        if (showComposer) {
            item {
                ReminderComposerCard(
                    customer = customer,
                    prefs = prefs,
                    paymentStash = paymentStash,
                    onNotify = onNotify
                )
            }
        }

        // Integrated Tag Filter Strip
        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { tag ->
                    val active = selectedTag == tag
                    Surface(
                        shape = CircleShape,
                        color = if (active) ext.accent else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.clip(CircleShape).clickable { selectedTag = tag }
                    ) {
                        Text(
                            tag,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        item { Text("Ledger (${filteredTxs.size})", style = MaterialTheme.typography.titleLarge) }

        if (filteredTxs.isEmpty()) {
            item { ClydeEmptyState("No entries yet", "Record a due or payment for ${customer.name}.") }
        } else {
            items(filteredTxs.take(visibleCount), key = { it.id }) { tx ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TransactionRowCard(tx = tx, prefs = prefs, onClick = { snapshotTx = tx })
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { snapshotTx = tx }) { Text("Snapshot", fontSize = 12.sp) }
                        if (tx.edited) {
                            TextButton(onClick = { auditTx = tx }) { Text("Audit Log", fontSize = 12.sp, color = ext.warning) }
                        }
                        TextButton(onClick = { editTx = tx }) { Text("Edit", fontSize = 12.sp, color = ext.accent) }
                        TextButton(onClick = { deleteTx = tx }) { Text("Delete", fontSize = 12.sp, color = ext.danger) }
                    }
                }
            }
            if (filteredTxs.size > visibleCount) {
                item {
                    ClydePillButton(
                        text = "Load More (${filteredTxs.size - visibleCount} remaining)",
                        onClick = { visibleCount += 10 },
                        secondary = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (accountArchived.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("Archived Statements (${accountArchived.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    // Point-in-time balance snapshot dialog
    snapshotTx?.let { target ->
        val running = remember(accountTxs, target) {
            accountTxs.filter { it.timestampMs <= target.timestampMs }
                .sumOf { if (it.isDue) it.amount else -it.amount }
        }
        AlertDialog(
            onDismissRequest = { snapshotTx = null },
            title = { Text("Balance Snapshot") },
            text = {
                Text("Right after this ${target.type} of ${formatMoney(target.amount, prefs.currencyCode, prefs.numberLocale)} on ${target.date}, the account running balance was:\n\n${formatMoney(running, prefs.currencyCode, prefs.numberLocale)}")
            },
            confirmButton = { TextButton(onClick = { snapshotTx = null }) { Text("Close") } }
        )
    }

    // Audit History Log Modal
    auditTx?.let { tx ->
        val history = tx.auditHistory.map(::mapToAuditSnapshot).reversed()
        AlertDialog(
            onDismissRequest = { auditTx = null },
            title = { Text("Audit History Log") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current: ${tx.type.uppercase()} ${formatMoney(tx.amount, prefs.currencyCode, prefs.numberLocale)} (${tx.tag})", fontWeight = FontWeight.Bold)
                    history.forEach { snap ->
                        Text(
                            "• ${snap.type.uppercase()} ${formatMoney(snap.amount, prefs.currencyCode, prefs.numberLocale)} · ${snap.tag} · ${formatDateTimeMs(snap.editedAtMs)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { auditTx = null }) { Text("Close") } }
        )
    }

    // Edit Transaction Dialog
    editTx?.let { tx ->
        var amt by remember { mutableStateOf(tx.amount.toString()) }
        var desc by remember { mutableStateOf(tx.description) }
        var tag by remember { mutableStateOf(tx.tag) }
        var type by remember { mutableStateOf(tx.type) }
        var date by remember { mutableStateOf(tx.date) }
        AlertDialog(
            onDismissRequest = { editTx = null },
            title = { Text("Edit Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "due", onClick = { type = "due" }, label = { Text("Due") })
                        FilterChip(selected = type == "payment", onClick = { type = "payment" }, label = { Text("Payment") })
                    }
                    OutlinedTextField(amt, { amt = it }, label = { Text("Amount") }, singleLine = true)
                    OutlinedTextField(tag, { tag = it }, label = { Text("Tag") }, singleLine = true)
                    OutlinedTextField(date, { date = it }, label = { Text("Date") }, singleLine = true)
                    OutlinedTextField(desc, { desc = it }, label = { Text("Note") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = amt.toDoubleOrNull()
                    if (v != null && v > 0) {
                        onEditTx(tx, type, v, desc, tag, date)
                        editTx = null
                    }
                }) { Text("Save", color = ext.accent) }
            },
            dismissButton = { TextButton(onClick = { editTx = null }) { Text("Cancel") } }
        )
    }

    // Delete Transaction Confirm
    deleteTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { deleteTx = null },
            title = { Text("Delete Entry?") },
            text = { Text("Removing ${formatMoney(tx.amount, prefs.currencyCode, prefs.numberLocale)} (${tx.type}) will automatically reverse ${customer.name}'s balance.") },
            confirmButton = {
                TextButton(onClick = { onDeleteTx(tx); deleteTx = null }) { Text("Delete", color = ext.danger) }
            },
            dismissButton = { TextButton(onClick = { deleteTx = null }) { Text("Cancel") } }
        )
    }

    // Edit Account Info Dialog
    if (showEditInfo) {
        var name by remember { mutableStateOf(customer.name) }
        var phone by remember { mutableStateOf(customer.phone) }
        var billingDay by remember { mutableStateOf(customer.billingDay.toString()) }
        var smsSender by remember { mutableStateOf(customer.linkedSmsSender) }
        AlertDialog(
            onDismissRequest = { showEditInfo = false },
            title = { Text("Edit Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true)
                    if (customer.isCreditCard) {
                        OutlinedTextField(billingDay, { billingDay = it.filter { ch -> ch.isDigit() }.take(2) }, label = { Text("Billing Day") }, singleLine = true)
                        OutlinedTextField(smsSender, { smsSender = it }, label = { Text("Linked Bank SMS Sender") }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onUpdateCustomer(
                            mapOf(
                                "name" to name.trim(),
                                "phone" to phone.trim(),
                                "billingDay" to (billingDay.toLongOrNull()?.coerceIn(1L, 31L) ?: customer.billingDay),
                                "linkedSmsSender" to smsSender.trim()
                            )
                        )
                        showEditInfo = false
                    }
                }) { Text("Save", color = ext.accent) }
            },
            dismissButton = { TextButton(onClick = { showEditInfo = false }) { Text("Cancel") } }
        )
    }

    // Archive / Merge Statement Dialog
    if (showArchiveModal) {
        var keepCount by remember { mutableIntStateOf(prefs.statementKeepCount) }
        AlertDialog(
            onDismissRequest = { showArchiveModal = false },
            title = { Text("Archive Statements") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Keep the latest $keepCount entries live and move older entries to your read-only archive.")
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = { keepCount = (keepCount - 5).coerceAtLeast(5) }) { Text("-5") }
                        Text("$keepCount", style = MaterialTheme.typography.titleLarge)
                        TextButton(onClick = { keepCount = (keepCount + 5).coerceAtMost(500) }) { Text("+5") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onArchiveOld(accountTxs, keepCount); showArchiveModal = false }) {
                    Text("Archive Older", color = ext.accent)
                }
            },
            dismissButton = { TextButton(onClick = { showArchiveModal = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ReminderComposerCard(
    customer: Customer,
    prefs: AppPreferences,
    paymentStash: PaymentStashProfile?,
    onNotify: (String) -> Unit
) {
    val ext = LocalClydeColors.current
    val context = LocalContext.current
    var template by remember { mutableIntStateOf(1) }
    var includeMfs by remember { mutableStateOf(true) }
    var includeBank by remember { mutableStateOf(false) }

    val amountStr = formatMoney(customer.outstandingDue, prefs.currencyCode, prefs.numberLocale)
    val baseMsg = when (template) {
        1 -> "Assalamu Alaikum ${customer.name}, a gentle reminder that your pending balance is $amountStr. Thank you!"
        2 -> "Hi ${customer.name}, your current ledger balance stands at $amountStr. Kindly clear it at your convenience."
        else -> "Payment reminder for ${customer.name}: Due $amountStr as of ${todayIsoDate()}."
    }
    val mfsText = if (includeMfs && paymentStash != null && paymentStash.mfsAccounts.isNotEmpty()) {
        "\n\nMFS:\n" + paymentStash.mfsAccounts.map(::mapToMfsAccount)
            .joinToString("\n") { "${it.provider} (${it.accountType}): ${it.number}" }
    } else ""
    val bankText = if (includeBank && paymentStash != null && paymentStash.bankAccounts.isNotEmpty()) {
        "\n\nBank:\n" + paymentStash.bankAccounts.map(::mapToBankAccount)
            .joinToString("\n") { "${it.bankName} · ${it.accountNumber}" }
    } else ""
    val fullMsg = baseMsg + mfsText + bankText

    ClydeCard(cornerRadius = 24.dp, contentPadding = 16.dp) {
        Text("Reminder Composer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 3).forEach { n ->
                FilterChip(selected = template == n, onClick = { template = n }, label = { Text("Template $n") })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = includeMfs, onCheckedChange = { includeMfs = it })
            Text("Append MFS", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(8.dp))
            Checkbox(checked = includeBank, onCheckedChange = { includeBank = it })
            Text("Append Bank", style = MaterialTheme.typography.bodyMedium)
        }
        Surface(shape = RoundedCornerShape(14.dp), color = ext.mutedPill, modifier = Modifier.fillMaxWidth()) {
            Text(fullMsg, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ClydePillButton("SMS", secondary = true, onClick = {
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${customer.phone}")).apply {
                    putExtra("sms_body", fullMsg)
                }
                try { context.startActivity(intent) } catch (_: Exception) { onNotify("No SMS app available") }
            }, modifier = Modifier.weight(1f))
            ClydePillButton("WhatsApp", onClick = {
                val digits = customer.phone.filter { it.isDigit() }
                val phoneParam = if (digits.startsWith("0")) "88$digits" else digits
                val url = "https://wa.me/$phoneParam?text=${Uri.encode(fullMsg)}"
                try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                catch (_: Exception) { onNotify("WhatsApp unavailable") }
            }, containerColor = ext.positive, modifier = Modifier.weight(1f))
        }
    }
}
