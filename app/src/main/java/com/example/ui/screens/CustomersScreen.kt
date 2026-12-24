package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalClydeColors
import com.example.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CustomersScreen(
    prefs: AppPreferences,
    customers: List<Customer>,
    onAddCustomer: (String, String, String, String, Long, String) -> Unit,
    onOpenCustomerDetail: (Customer) -> Unit,
    onTogglePin: (Customer) -> Unit,
    onSoftDelete: (Customer) -> Unit,
    onOpenQuickEntry: (String?) -> Unit,
    onNotify: (String) -> Unit
) {
    val ext = LocalClydeColors.current
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(CustomerFilter.ALL) }
    var sort by remember { mutableStateOf(CustomerSort.RECENT) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var pinTarget by remember { mutableStateOf<Customer?>(null) }
    var deleteTarget by remember { mutableStateOf<Customer?>(null) }

    val filtered = remember(customers, searchQuery, filter, sort, prefs.phoneticSearch) {
        val list = customers.filterNot { it.deleted }
            .filter { c ->
                val matchesSearch = PhoneticSearch.matches(c.name, searchQuery, prefs.phoneticSearch) ||
                    c.phone.contains(searchQuery.trim())
                val matchesFilter = when (filter) {
                    CustomerFilter.ALL -> true
                    CustomerFilter.DUE -> c.outstandingDue > 0.01
                    CustomerFilter.SETTLED -> c.outstandingDue in -0.01..0.01
                    CustomerFilter.OVERPAID -> c.outstandingDue < -0.01
                }
                matchesSearch && matchesFilter
            }
        val sorted = when (sort) {
            CustomerSort.RECENT -> list.sortedByDescending { it.lastActivityAt }
            CustomerSort.HIGH_BALANCE -> list.sortedByDescending { it.outstandingDue }
            CustomerSort.LOW_BALANCE -> list.sortedBy { it.outstandingDue }
            CustomerSort.CUSTOM -> list.sortedBy { it.sortOrder }
        }
        sorted.sortedByDescending { it.pinned }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Accounts", style = MaterialTheme.typography.headlineLarge)
                        Text(
                            "${customers.count { !it.deleted }} active · ${customers.count { !it.deleted && it.isCreditCard }} cards",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box {
                            ClydeCircleButton(Icons.Rounded.SwapVert, "Sort accounts", { showSortMenu = true }, testTag = "sort_customers_btn")
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                listOf(
                                    CustomerSort.RECENT to "Most Recent",
                                    CustomerSort.HIGH_BALANCE to "High Balance",
                                    CustomerSort.LOW_BALANCE to "Low Balance",
                                    CustomerSort.CUSTOM to "Custom Order"
                                ).forEach { (s, label) ->
                                    DropdownMenuItem(
                                        text = { Text(label, fontWeight = if (sort == s) FontWeight.Bold else FontWeight.Normal) },
                                        onClick = { sort = s; showSortMenu = false }
                                    )
                                }
                            }
                        }
                        ClydeCircleButton(
                            Icons.Rounded.PersonAdd,
                            "Add Account",
                            { showAddSheet = true },
                            tint = Color.White,
                            containerColor = ext.accent,
                            testTag = "add_customer_btn"
                        )
                    }
                }
            }

            // Search Bar (English + Phonetic Bangla)
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (prefs.phoneticSearch) "Search name, phone, or Bangla phonetic..." else "Search name or phone...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = ext.accent,
                        unfocusedBorderColor = ext.border
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("customer_search_input")
                )
            }

            // Filter Pills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        CustomerFilter.ALL to "All",
                        CustomerFilter.DUE to "Due",
                        CustomerFilter.SETTLED to "Settled",
                        CustomerFilter.OVERPAID to "Overpaid"
                    ).forEach { (f, label) ->
                        val active = filter == f
                        Surface(
                            shape = CircleShape,
                            color = if (active) ext.accent else MaterialTheme.colorScheme.surface,
                            modifier = Modifier.clip(CircleShape).clickable { filter = f }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    ClydeEmptyState(
                        title = "No accounts found",
                        subtitle = "Create a customer ledger or credit card cycle tracker.",
                        actionLabel = "Add Account",
                        onAction = { showAddSheet = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { cust ->
                    val cardContent: @Composable () -> Unit = {
                        CustomerRowCard(
                            customer = cust,
                            prefs = prefs,
                            onClick = { onOpenCustomerDetail(cust) },
                            onLongClick = { pinTarget = cust },
                            onQuickEntry = { onOpenQuickEntry(cust.id) },
                            onCall = {
                                if (!isValidPhone(cust.phone)) {
                                    onNotify("Add a valid phone number first")
                                } else {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${cust.phone}")))
                                }
                            },
                            onWhatsApp = {
                                val digits = cust.phone.filter { it.isDigit() }
                                if (digits.length < 7) {
                                    onNotify("Add a valid phone number first")
                                } else {
                                    val url = "https://wa.me/${if (digits.startsWith("0")) "88$digits" else digits}"
                                    try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                    catch (_: Exception) { onNotify("WhatsApp unavailable") }
                                }
                            }
                        )
                    }
                    if (prefs.swipeGestures) {
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    deleteTarget = cust
                                    false
                                } else false
                            }
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(ext.dangerSoft)
                                        .padding(end = 22.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, "Move to Trash", tint = ext.danger)
                                }
                            },
                            content = { cardContent() }
                        )
                    } else {
                        cardContent()
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddCustomerSheet(
            onDismiss = { showAddSheet = false },
            onSave = { name, phone, photoUri, type, billingDay, smsSender ->
                onAddCustomer(name, phone, photoUri, type, billingDay, smsSender)
                showAddSheet = false
            }
        )
    }

    pinTarget?.let { c ->
        AlertDialog(
            onDismissRequest = { pinTarget = null },
            title = { Text(c.name) },
            text = { Text(if (c.pinned) "Unpin this account from the top?" else "Pin this account to the top of your list?") },
            confirmButton = {
                TextButton(onClick = { onTogglePin(c); pinTarget = null }) {
                    Text(if (c.pinned) "Unpin" else "Pin to Top", color = ext.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = c; pinTarget = null }) {
                    Text("Move to Trash", color = ext.danger)
                }
            }
        )
    }

    deleteTarget?.let { c ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Move to Trash?") },
            text = { Text("${c.name} (${formatMoney(c.outstandingDue, prefs.currencyCode, prefs.numberLocale)}) will be moved to Trash and can be restored from Settings.") },
            confirmButton = {
                TextButton(onClick = { onSoftDelete(c); deleteTarget = null }) {
                    Text("Move to Trash", color = ext.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CustomerRowCard(
    customer: Customer,
    prefs: AppPreferences,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onQuickEntry: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val ext = LocalClydeColors.current
    val balColor = when {
        customer.outstandingDue > 0.01 -> ext.danger
        customer.outstandingDue < -0.01 -> ext.positive
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val shape = RoundedCornerShape(24.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = if (ext.isDark) 0.dp else 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(if (customer.isCreditCard) ext.accentSoft else ext.mutedPill),
                    contentAlignment = Alignment.Center
                ) {
                    if (customer.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = customer.photoUrl,
                            contentDescription = customer.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else if (customer.isCreditCard) {
                        Icon(Icons.Rounded.CreditCard, null, tint = ext.accent, modifier = Modifier.size(22.dp))
                    } else {
                        Text(
                            customer.name.take(2).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = ext.accentDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(customer.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (customer.pinned) {
                            Icon(Icons.Rounded.PushPin, "Pinned", tint = ext.accent, modifier = Modifier.size(14.dp))
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (customer.isCreditCard) {
                            Text(
                                "Card · Day ${customer.billingDay}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ext.accentDeep,
                                modifier = Modifier.clip(CircleShape).background(ext.accentSoft).padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        } else {
                            Text(
                                customer.phone.ifBlank { "No phone" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        formatMoney(customer.outstandingDue, prefs.currencyCode, prefs.numberLocale),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = balColor
                    )
                    Text(
                        when {
                            customer.outstandingDue > 0.01 -> "Due"
                            customer.outstandingDue < -0.01 -> "Advance"
                            else -> "Settled"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = balColor
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = onQuickEntry, label = { Text("+ Entry") }, modifier = Modifier.height(34.dp))
                AssistChip(onClick = onWhatsApp, label = { Text("WhatsApp") }, modifier = Modifier.height(34.dp))
                AssistChip(onClick = onCall, label = { Text("Call") }, modifier = Modifier.height(34.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomerSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long, String) -> Unit
) {
    val ext = LocalClydeColors.current
    var accountType by remember { mutableStateOf("standard") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf("") }
    var billingDay by remember { mutableStateOf("15") }
    var smsSender by remember { mutableStateOf("") }

    val operator = remember(phone) { detectBdOperator(phone) }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("New Account", style = MaterialTheme.typography.headlineMedium)

            // Account Type Switcher
            Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(ext.mutedPill).padding(4.dp)) {
                listOf("standard" to "Standard Ledger", "credit_card" to "Credit Card").forEach { (key, label) ->
                    val active = accountType == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                            .clickable { accountType = key }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Photo Picker (Zero-permission Android Photo Picker)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(ext.accentSoft)
                        .clickable { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center
                ) {
                    if (photoUri.isNotBlank()) {
                        AsyncImage(photoUri, "Photo", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Icon(Icons.Rounded.AddAPhoto, "Pick photo", tint = ext.accent)
                    }
                }
                Text("Tap to add contact photo", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (accountType == "credit_card") "Card Name (e.g. City Bank Amex)" else "Customer Name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("new_customer_name_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                trailingIcon = {
                    if (operator != null) {
                        Text(
                            operator.first.take(2).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = parseHexColor(operator.second),
                            modifier = Modifier.padding(end = 10.dp)
                        )
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("new_customer_phone_input")
            )
            if (accountType == "credit_card") {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = billingDay,
                        onValueChange = { billingDay = it.filter { ch -> ch.isDigit() }.take(2) },
                        label = { Text("Billing Day (1-31)") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = smsSender,
                        onValueChange = { smsSender = it },
                        label = { Text("Bank SMS Sender") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            ClydePillButton(
                text = "Create Account",
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(name, phone, photoUri, accountType, billingDay.toLongOrNull()?.coerceIn(1L, 31L) ?: 15L, smsSender)
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_customer_btn"
            )
        }
    }
}
