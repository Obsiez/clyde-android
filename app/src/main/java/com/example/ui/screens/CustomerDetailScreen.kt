package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.layout.size
import coil.compose.AsyncImage
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPreferences
import com.example.data.CustomTagDef
import com.example.data.Customer
import com.example.data.LedgerTransaction
import com.example.data.PaymentStashProfile
import com.example.data.mapToAuditSnapshot
import com.example.data.mapToBankAccount
import com.example.data.mapToMfsAccount
import com.example.ui.components.ClydeCard
import com.example.ui.components.ClydeCircleButton
import com.example.ui.components.ClydeEmptyState
import com.example.ui.components.ClydePillButton
import com.example.ui.components.HeroAmountText
import com.example.ui.components.MoneyText
import com.example.ui.components.NeuSegmentedToggle
import com.example.ui.components.PhotoCropDialog
import com.example.ui.components.SmsSenderPickerDialog
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuInset
import com.example.ui.theme.neuRaised
import com.example.util.ContactPickerHelper
import com.example.util.PendingSmsTx
import com.example.util.ReceiptGenerator
import com.example.util.StatementPdfGenerator
import com.example.util.creditCardCycleRange
import com.example.util.formatCycleRangeReadable
import com.example.util.formatDateDisplay
import com.example.util.formatDateTimeMs
import com.example.util.formatMoney
import com.example.util.formatStatementMonthTitle
import com.example.util.todayIsoDate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    customer: Customer,
    prefs: AppPreferences,
    transactions: List<LedgerTransaction>,
    archivedTransactions: List<LedgerTransaction>,
    paymentStash: PaymentStashProfile?,
    customTags: List<CustomTagDef> = emptyList(),
    pendingSmsItems: List<PendingSmsTx> = emptyList(),
    onConfirmPendingSms: (PendingSmsTx) -> Unit = {},
    onDismissPendingSms: (PendingSmsTx) -> Unit = {},
    onBack: () -> Unit,
    onTogglePin: () -> Unit,
    onUpdateCustomer: (Map<String, Any>) -> Unit,
    onOpenQuickEntry: () -> Unit,
    onEditTx: (LedgerTransaction, String, Double, String, String, String, Long) -> Unit,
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
    var cardLedgerTab by remember { mutableStateOf("unbilled") } // "unbilled" | "billed"
    var visibleCount by remember { mutableIntStateOf(6) }
    var showTotalsExpanded by remember { mutableStateOf(false) }
    var showComposer by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showEditInfo by remember { mutableStateOf(false) }
    var showArchiveModal by remember { mutableStateOf(false) }
    var showStatementPicker by remember { mutableStateOf(false) }
    var snapshotTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var auditTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var editTx by remember { mutableStateOf<LedgerTransaction?>(null) }
    var deleteTx by remember { mutableStateOf<LedgerTransaction?>(null) }

    val cycle = remember(customer.billingDay) { creditCardCycleRange(customer.billingDay.toInt()) }
    val unbilledSpend = remember(accountTxs, cycle) {
        accountTxs.filter { it.isDue && it.date >= cycle.unbilledStart && it.date <= cycle.unbilledEnd }.sumOf { it.amount }
    }
    val lastBilledSpend = remember(accountTxs, cycle) {
        accountTxs.filter { it.isDue && it.date >= cycle.lastBilledStart && it.date <= cycle.lastBilledEnd }.sumOf { it.amount }
    }

    val cycleScopedTxs = remember(accountTxs, customer.isCreditCard, cardLedgerTab, cycle) {
        if (!customer.isCreditCard) accountTxs
        else if (cardLedgerTab == "unbilled") accountTxs.filter { it.date >= cycle.unbilledStart }
        else accountTxs.filter { it.date < cycle.unbilledStart }
    }
    val filteredTxs = remember(cycleScopedTxs, selectedTag) {
        if (selectedTag == "All") cycleScopedTxs else cycleScopedTxs.filter { it.tag.equals(selectedTag, true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 60.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Airy Header — Back left, Edit + More menu right (no crammed 4-button row!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClydeCircleButton(SolarIcons.ArrowLeft, "Back", onBack)
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    ClydeCircleButton(SolarIcons.Edit, "Edit account", { showEditInfo = true })
                    Box {
                        ClydeCircleButton(SolarIcons.MoreVertical, "More options", { showMoreMenu = true })
                        DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (customer.pinned) "Unpin Account" else "Pin to Top") },
                                onClick = { showMoreMenu = false; onTogglePin() }
                            )
                            if (customer.isCreditCard) {
                                DropdownMenuItem(
                                    text = { Text("Share Statement") },
                                    onClick = { showMoreMenu = false; showStatementPicker = true }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Share Receipt") },
                                    onClick = {
                                        showMoreMenu = false
                                        val bmp = ReceiptGenerator.generateReceiptBitmap(
                                            context = context,
                                            customer = customer,
                                            transactions = accountTxs,
                                            currencyCode = prefs.currencyCode,
                                            localeKey = prefs.numberLocale,
                                            darkTheme = prefs.darkMode
                                        )
                                        ReceiptGenerator.shareBitmap(context, bmp, "clyde_${customer.id.take(8)}")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Download Receipt") },
                                    onClick = {
                                        showMoreMenu = false
                                        val bmp = ReceiptGenerator.generateReceiptBitmap(
                                            context = context,
                                            customer = customer,
                                            transactions = accountTxs,
                                            currencyCode = prefs.currencyCode,
                                            localeKey = prefs.numberLocale,
                                            darkTheme = prefs.darkMode
                                        )
                                        val saved = ReceiptGenerator.saveReceiptToGallery(
                                            context,
                                            bmp,
                                            "clyde_receipt_${customer.id.take(6)}_${System.currentTimeMillis()}"
                                        )
                                        onNotify(if (saved) "Receipt saved to Pictures/CLYDE" else "Could not save receipt")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Archive Old Statements") },
                                    onClick = { showMoreMenu = false; showArchiveModal = true }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // Balance Hero Card with generous spacing
        item {
            ClydeCard(cornerRadius = 34.dp, contentPadding = 26.dp, onClick = { showTotalsExpanded = !showTotalsExpanded }) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .neuInset(offset = 2.5.dp, blur = 5.dp, isCircle = true),
                        contentAlignment = Alignment.Center
                    ) {
                        if (customer.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = customer.photoUrl,
                                contentDescription = customer.name,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else if (customer.isCreditCard) {
                            Icon(SolarIcons.Card, contentDescription = null, tint = ext.accent, modifier = Modifier.size(26.dp))
                        } else {
                            Text(
                                text = customer.name.take(2).uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = ext.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(customer.name, style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (customer.isCreditCard) "Credit Card · Billing Day ${customer.billingDay}" else customer.phone.ifBlank { "Standard Account" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(18.dp))
                    HeroAmountText(
                        amount = customer.outstandingDue,
                        currencyCode = prefs.currencyCode,
                        localeKey = prefs.numberLocale,
                        fontSize = 40.sp,
                        color = if (customer.outstandingDue > 0.01) ext.danger else ext.positive
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (showTotalsExpanded) "Hide lifetime totals" else "Tap for lifetime totals",
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.accent
                    )
                    if (showTotalsExpanded) {
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .neuInset(cornerRadius = 20.dp, offset = 2.dp, blur = 5.dp)
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Total Billed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                MoneyText(
                                    text = formatMoney(customer.totalBilled, prefs.currencyCode, prefs.numberLocale),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Total Paid", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                MoneyText(
                                    text = formatMoney(customer.totalPaid, prefs.currencyCode, prefs.numberLocale),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.positive
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        ClydePillButton("Add Entry", onClick = onOpenQuickEntry, leadingIcon = SolarIcons.Plus, modifier = Modifier.weight(1f))
                        if (customer.isCreditCard) {
                            ClydePillButton(
                                "Statement",
                                onClick = { showStatementPicker = true },
                                secondary = true,
                                leadingIcon = SolarIcons.FileText,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            ClydePillButton(
                                "Remind",
                                onClick = { showComposer = !showComposer },
                                secondary = true,
                                leadingIcon = SolarIcons.Sms,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        // Credit Card Billing Cycle Cards (readable dates, no 1-Tap Settle button)
        if (customer.isCreditCard) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    ClydeCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 26.dp,
                        contentPadding = 18.dp,
                        onClick = { cardLedgerTab = "unbilled" }
                    ) {
                        Text("UNBILLED", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.1.sp, color = ext.accent)
                        Spacer(Modifier.height(8.dp))
                        MoneyText(
                            text = formatMoney(unbilledSpend, prefs.currencyCode, prefs.numberLocale),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            formatCycleRangeReadable(cycle.unbilledStart, cycle.unbilledEnd),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ClydeCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 26.dp,
                        contentPadding = 18.dp,
                        onClick = { cardLedgerTab = "billed" }
                    ) {
                        Text("LAST STATEMENT", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        MoneyText(
                            text = formatMoney(lastBilledSpend, prefs.currencyCode, prefs.numberLocale),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            formatCycleRangeReadable(cycle.lastBilledStart, cycle.lastBilledEnd),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            if (pendingSmsItems.isNotEmpty()) {
                item {
                    Text(
                        "Pending Bank SMS (${pendingSmsItems.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ext.warning
                    )
                }
                items(pendingSmsItems, key = { it.id }) { pending ->
                    ClydeCard(cornerRadius = 24.dp, contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    pending.merchant.ifBlank { pending.sender },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${pending.dateIso} · ${pending.sender}${if (pending.cardSuffix.isNotBlank()) " · ${pending.cardSuffix}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            MoneyText(
                                text = (if (pending.type == "payment") "+" else "−") + formatMoney(pending.amount, prefs.currencyCode, prefs.numberLocale),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (pending.type == "payment") ext.positive else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { onDismissPendingSms(pending) }) {
                                Text("Dismiss", color = ext.danger, fontSize = 13.sp)
                            }
                            TextButton(onClick = { onConfirmPendingSms(pending) }) {
                                Text("Confirm", color = ext.positive, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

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

        // Larger Tag Filter Pills aligned flush left
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                tags.forEach { tag ->
                    val active = selectedTag == tag
                    Box(
                        modifier = Modifier
                            .then(
                                if (active) Modifier.neuInset(cornerRadius = 22.dp, offset = 2.dp, blur = 5.dp, isCircle = true)
                                else Modifier.neuRaised(cornerRadius = 22.dp, offset = 2.5.dp, blur = 6.dp, isCircle = true)
                            )
                            .clip(CircleShape)
                            .clickable { selectedTag = tag }
                            .padding(horizontal = 20.dp, vertical = 11.dp)
                    ) {
                        Text(
                            tag,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ledger (${filteredTxs.size})", style = MaterialTheme.typography.headlineMedium)
                if (customer.isCreditCard) {
                    Row(
                        modifier = Modifier
                            .neuInset(cornerRadius = 14.dp, offset = 2.dp, blur = 4.dp)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf("unbilled" to "Unbilled", "billed" to "Billed").forEach { (key, label) ->
                            val active = cardLedgerTab == key
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (active) ext.accent else Color.Transparent)
                                    .clickable { cardLedgerTab = key }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        if (filteredTxs.isEmpty()) {
            item { ClydeEmptyState("No entries yet", "Record a due or payment for ${customer.name}.") }
        } else {
            items(filteredTxs.take(visibleCount), key = { it.id }) { tx ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TransactionRowCard(
                        tx = tx,
                        prefs = prefs,
                        customTags = customTags,
                        showAccountName = false,
                        contentPadding = 16.dp,
                        onClick = { snapshotTx = tx }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (tx.edited) {
                            Text(
                                "Audit Log",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = ext.warning,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { auditTx = tx }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Text(
                            "Edit",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = ext.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { editTx = tx }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                        Text(
                            "Delete",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = ext.danger,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { deleteTx = tx }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            if (filteredTxs.size > visibleCount) {
                item {
                    ClydePillButton(
                        text = "Load More (${filteredTxs.size - visibleCount})",
                        onClick = { visibleCount += 10 },
                        secondary = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (accountArchived.isNotEmpty()) {
            item {
                Text(
                    "Archived Statements (${accountArchived.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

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
                            "• ${snap.type.uppercase()} ${formatMoney(snap.amount, prefs.currencyCode, prefs.numberLocale)} · ${snap.tag} · ${formatDateTimeMs(snap.editedAtMs, prefs.dateFormat, prefs.use24Hour)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { auditTx = null }) { Text("Close") } }
        )
    }

    editTx?.let { tx ->
        val initialCal = remember(tx.id) {
            Calendar.getInstance().apply { timeInMillis = tx.timestampMs }
        }
        var amt by remember(tx.id) { mutableStateOf(tx.amount.toString()) }
        var desc by remember(tx.id) { mutableStateOf(tx.description) }
        var tag by remember(tx.id) { mutableStateOf(tx.tag) }
        var type by remember(tx.id) { mutableStateOf(tx.type) }
        var date by remember(tx.id) { mutableStateOf(tx.date) }
        var showDatePicker by remember { mutableStateOf(false) }

        val isoFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

        AlertDialog(
            onDismissRequest = { editTx = null },
            title = { Text("Edit Entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "due", onClick = { type = "due" }, label = { Text("Due") })
                        FilterChip(selected = type == "payment", onClick = { type = "payment" }, label = { Text("Payment") })
                    }
                    OutlinedTextField(
                        amt,
                        { amt = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Amount") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        tag,
                        { tag = it },
                        label = { Text("Category") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = formatDateDisplay(date, prefs.dateFormat),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Date") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        trailingIcon = {
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(SolarIcons.Calendar, "Pick date", tint = ext.accent, modifier = Modifier.size(20.dp))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        desc,
                        { desc = it },
                        label = { Text("Note") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = amt.toDoubleOrNull()
                    if (v != null && v > 0) {
                        val updatedTs = try {
                            val parsedDate = isoFmt.parse(date)
                            val c = Calendar.getInstance()
                            if (parsedDate != null) c.time = parsedDate
                            c.set(Calendar.HOUR_OF_DAY, initialCal.get(Calendar.HOUR_OF_DAY))
                            c.set(Calendar.MINUTE, initialCal.get(Calendar.MINUTE))
                            c.set(Calendar.SECOND, 0)
                            c.set(Calendar.MILLISECOND, 0)
                            c.timeInMillis
                        } catch (_: Exception) {
                            tx.timestampMs
                        }
                        onEditTx(tx, type, v, desc, tag, date, updatedTs)
                        editTx = null
                    }
                }) { Text("Save", color = ext.accent) }
            },
            dismissButton = { TextButton(onClick = { editTx = null }) { Text("Cancel") } }
        )

        if (showDatePicker) {
            val utcIsoFmt = remember {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
            }
            val initialUtcMs = remember(date) {
                try { utcIsoFmt.parse(date)?.time } catch (_: Exception) { null }
            }
            val todayUtcEndMs = remember {
                val c = Calendar.getInstance()
                val y = c.get(Calendar.YEAR)
                val m = c.get(Calendar.MONTH)
                val d = c.get(Calendar.DAY_OF_MONTH)
                Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    clear()
                    set(y, m, d, 23, 59, 59)
                }.timeInMillis
            }
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = initialUtcMs,
                selectableDates = object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayUtcEndMs
                }
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        val pickedMs = datePickerState.selectedDateMillis
                        if (pickedMs != null) {
                            date = utcIsoFmt.format(java.util.Date(pickedMs))
                        }
                        showDatePicker = false
                    }) { Text("Apply", color = ext.accent) }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }
    }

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

    if (showStatementPicker) {
        val currentMonthTitle = formatStatementMonthTitle(cycle.unbilledStart, cycle.unbilledEnd)
        val currentRange = formatCycleRangeReadable(cycle.unbilledStart, cycle.unbilledEnd)
        val prevMonthTitle = formatStatementMonthTitle(cycle.lastBilledStart, cycle.lastBilledEnd)
        val prevRange = formatCycleRangeReadable(cycle.lastBilledStart, cycle.lastBilledEnd)
        val currentTxs = accountTxs.filter { it.date >= cycle.unbilledStart && it.date <= cycle.unbilledEnd }
        val prevTxs = accountTxs.filter { it.date >= cycle.lastBilledStart && it.date <= cycle.lastBilledEnd }

        AlertDialog(
            onDismissRequest = { showStatementPicker = false },
            title = { Text("Share Statement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Select a month to export as a PDF statement.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ClydeCard(
                        cornerRadius = 20.dp,
                        contentPadding = 16.dp,
                        onClick = {
                            showStatementPicker = false
                            try {
                                StatementPdfGenerator.generateAndShareStatement(
                                    context = context,
                                    customer = customer,
                                    periodTitle = currentMonthTitle,
                                    periodRange = currentRange,
                                    transactions = currentTxs,
                                    currencyCode = prefs.currencyCode,
                                    localeKey = prefs.numberLocale
                                )
                            } catch (_: Exception) {
                                onNotify("Could not generate statement")
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(currentMonthTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(currentRange, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${currentTxs.size} entries", style = MaterialTheme.typography.labelSmall, color = ext.accent)
                        }
                    }
                    ClydeCard(
                        cornerRadius = 20.dp,
                        contentPadding = 16.dp,
                        onClick = {
                            showStatementPicker = false
                            try {
                                StatementPdfGenerator.generateAndShareStatement(
                                    context = context,
                                    customer = customer,
                                    periodTitle = prevMonthTitle,
                                    periodRange = prevRange,
                                    transactions = prevTxs,
                                    currencyCode = prefs.currencyCode,
                                    localeKey = prefs.numberLocale
                                )
                            } catch (_: Exception) {
                                onNotify("Could not generate statement")
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(prevMonthTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(prevRange, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${prevTxs.size} entries", style = MaterialTheme.typography.labelSmall, color = ext.accent)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStatementPicker = false }) { Text("Close") }
            }
        )
    }

    if (showEditInfo) {
        var name by remember { mutableStateOf(customer.name) }
        var phone by remember { mutableStateOf(customer.phone) }
        var photoUrl by remember { mutableStateOf(customer.photoUrl) }
        var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
        var billingDay by remember { mutableStateOf(customer.billingDay.toString()) }
        var smsSender by remember { mutableStateOf(customer.linkedSmsSender) }
        var smsMode by remember { mutableStateOf(if (customer.smsMode == "auto") "auto" else "verify") }
        var showSmsPicker by remember { mutableStateOf(false) }

        val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) pendingCropUri = uri
        }
        val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val picked = ContactPickerHelper.extractContact(context, result.data?.data)
            if (picked != null) {
                phone = picked.phone
                if (picked.photoUri.isNotBlank()) photoUrl = picked.photoUri
            }
        }
        val contactsPermissionLauncher = rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { _ ->
            try {
                contactPicker.launch(ContactPickerHelper.buildPhonePickIntent())
            } catch (_: Exception) {
                onNotify("Contacts app unavailable")
            }
        }

        AlertDialog(
            onDismissRequest = { showEditInfo = false },
            title = { Text("Edit Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .neuRaised(offset = 3.dp, blur = 8.dp, isCircle = true)
                                .clip(CircleShape)
                                .clickable {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = "Account photo",
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(SolarIcons.Camera, "Add photo", tint = ext.accent, modifier = Modifier.size(22.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (photoUrl.isNotBlank()) "Tap photo to change" else "Add contact photo",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (photoUrl.isNotBlank()) {
                                Text(
                                    "Remove photo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ext.danger,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { photoUrl = "" }
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        name,
                        { name = it },
                        label = { Text("Name") },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!customer.isCreditCard) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Phone") },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            trailingIcon = {
                                IconButton(onClick = {
                                    if (ContactPickerHelper.hasContactsPermission(context)) {
                                        try {
                                            contactPicker.launch(ContactPickerHelper.buildPhonePickIntent())
                                        } catch (_: Exception) {
                                            onNotify("Contacts app unavailable")
                                        }
                                    } else {
                                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                    }
                                }) {
                                    Icon(SolarIcons.User, "Pick from contacts", tint = ext.accent, modifier = Modifier.size(19.dp))
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            billingDay,
                            { billingDay = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Billing Day") },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .neuRaised(cornerRadius = 16.dp, offset = 2.5.dp, blur = 6.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showSmsPicker = true }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Linked Bank SMS Sender",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = smsSender.ifBlank { "Tap to scan SMS inbox" },
                                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                                        fontWeight = if (smsSender.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (smsSender.isNotBlank()) MaterialTheme.colorScheme.onSurface else ext.inkTertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(SolarIcons.Sms, "Pick SMS sender", tint = ext.accent, modifier = Modifier.size(20.dp))
                            }
                        }
                        if (smsSender.isNotBlank()) {
                            NeuSegmentedToggle(
                                options = listOf("verify" to "Verify", "auto" to "Auto"),
                                selectedKey = smsMode,
                                onSelect = { smsMode = it }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        onUpdateCustomer(
                            mapOf(
                                "name" to name.trim(),
                                "phone" to (if (customer.isCreditCard) "" else phone.trim()),
                                "photoUrl" to photoUrl,
                                "billingDay" to (billingDay.toLongOrNull()?.coerceIn(1L, 31L) ?: customer.billingDay),
                                "linkedSmsSender" to smsSender.trim(),
                                "smsMode" to smsMode
                            )
                        )
                        showEditInfo = false
                    }
                }) { Text("Save", color = ext.accent) }
            },
            dismissButton = { TextButton(onClick = { showEditInfo = false }) { Text("Cancel") } }
        )

        if (showSmsPicker) {
            SmsSenderPickerDialog(
                initialSender = smsSender,
                initialMode = smsMode,
                onDismiss = { showSmsPicker = false },
                onSelected = { sender, mode ->
                    smsSender = sender
                    smsMode = mode
                    showSmsPicker = false
                }
            )
        }

        pendingCropUri?.let { uri ->
            PhotoCropDialog(
                sourceUri = uri,
                onDismiss = { pendingCropUri = null },
                onCropped = { croppedUri ->
                    photoUrl = croppedUri
                    pendingCropUri = null
                }
            )
        }
    }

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
        1 -> "Hello ${customer.name}, a gentle reminder that your pending balance is $amountStr. Thank you."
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

    ClydeCard(cornerRadius = 28.dp, contentPadding = 20.dp) {
        Text("Reminder Composer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 3).forEach { n ->
                FilterChip(selected = template == n, onClick = { template = n }, label = { Text("Style $n") })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = includeMfs, onCheckedChange = { includeMfs = it })
            Text("MFS", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(12.dp))
            Checkbox(checked = includeBank, onCheckedChange = { includeBank = it })
            Text("Bank", style = MaterialTheme.typography.bodyMedium)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .neuInset(cornerRadius = 18.dp, offset = 2.dp, blur = 5.dp)
                .padding(14.dp)
        ) {
            Text(fullMsg, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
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
