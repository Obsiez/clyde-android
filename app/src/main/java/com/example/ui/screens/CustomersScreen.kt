package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppPreferences
import com.example.data.Customer
import com.example.data.CustomerFilter
import com.example.data.CustomerSort
import com.example.ui.components.ClydeCircleButton
import com.example.ui.components.ClydeEmptyState
import com.example.ui.components.ClydeFloatingSheet
import com.example.ui.components.ClydePillButton
import com.example.ui.components.MoneyText
import com.example.ui.components.NeuSegmentedToggle
import com.example.ui.components.PhotoCropDialog
import com.example.ui.components.SmsSenderPickerDialog
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuInset
import com.example.ui.theme.neuRaised
import com.example.util.ContactPickerHelper
import com.example.util.formatMoney
import com.example.util.isValidPhone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun CustomersScreen(
    prefs: AppPreferences,
    customers: List<Customer>,
    onAddCustomer: (String, String, String, String, Long, String, String) -> Unit,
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

    val filtered = remember(customers, searchQuery, filter, sort) {
        val q = searchQuery.trim()
        val list = customers.filterNot { it.deleted }
            .filter { c ->
                val matchesSearch = q.isEmpty() ||
                    c.name.contains(q, ignoreCase = true) ||
                    c.phone.contains(q)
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 126.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Airy Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Accounts", style = MaterialTheme.typography.headlineLarge)
                    Spacer(Modifier.height(2.dp))
                    val activeCount = customers.count { !it.deleted }
                    Text(
                        if (activeCount == 1) "1 account" else "$activeCount accounts",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box {
                        ClydeCircleButton(SolarIcons.Sort, "Sort accounts", { showSortMenu = true }, testTag = "sort_customers_btn")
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
                        icon = SolarIcons.UserPlus,
                        contentDescription = "Add Account",
                        onClick = { showAddSheet = true },
                        tint = Color.White,
                        activeGlow = true,
                        testTag = "add_customer_btn"
                    )
                }
            }
        }

        // Recessed Neumorphic Search Well — centered icon & placeholder
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(54.dp)
                    .neuInset(cornerRadius = 27.dp, offset = 3.dp, blur = 6.dp, isCircle = true)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        SolarIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                            fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
                            lineHeight = 20.sp
                        ),
                        cursorBrush = SolidColor(ext.accent),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("customer_search_input"),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search accounts by name or phone...",
                                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                                        color = ext.inkTertiary,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable { searchQuery = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(SolarIcons.Close, "Clear search", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Single-line flush filter pills — all 4 fit with shadows spilling safely into the 24dp outer margin
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    CustomerFilter.ALL to "All",
                    CustomerFilter.DUE to "Due",
                    CustomerFilter.SETTLED to "Settled",
                    CustomerFilter.OVERPAID to "Advance"
                ).forEach { (f, label) ->
                    val active = filter == f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .then(
                                if (active) Modifier.neuInset(cornerRadius = 21.dp, offset = 2.dp, blur = 5.dp, isCircle = true)
                                else Modifier.neuRaised(cornerRadius = 21.dp, offset = 2.5.dp, blur = 6.dp, isCircle = true)
                            )
                            .clip(CircleShape)
                            .clickable { filter = f }
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (active) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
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
                    onAction = { showAddSheet = true },
                    modifier = Modifier.padding(horizontal = 24.dp)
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
                        }
                    )
                }
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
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
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(ext.dangerSoft)
                                    .padding(end = 24.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Icon(SolarIcons.Trash, "Move to Trash", tint = ext.danger)
                            }
                        },
                        content = { cardContent() }
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddCustomerSheet(
            onDismiss = { showAddSheet = false },
            onSave = { name, phone, photoUri, type, billingDay, smsSender, smsMode ->
                onAddCustomer(name, phone, photoUri, type, billingDay, smsSender, smsMode)
                showAddSheet = false
            },
            onNotify = onNotify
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
    onCall: () -> Unit
) {
    val ext = LocalClydeColors.current
    val balColor = when {
        customer.outstandingDue > 0.01 -> ext.danger
        customer.outstandingDue < -0.01 -> ext.positive
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .neuRaised(cornerRadius = 28.dp, offset = 5.dp, blur = 12.dp)
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(20.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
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
                    Icon(SolarIcons.Card, null, tint = ext.accent, modifier = Modifier.size(21.dp))
                } else {
                    Text(
                        customer.name.take(2).uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = ext.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(customer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (customer.pinned) {
                        Icon(SolarIcons.Pin, "Pinned", tint = ext.accent, modifier = Modifier.size(13.dp))
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    if (customer.isCreditCard) "Credit Card · Day ${customer.billingDay}"
                    else customer.phone.ifBlank { "No phone" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                MoneyText(
                    text = formatMoney(customer.outstandingDue, prefs.currencyCode, prefs.numberLocale),
                    fontSize = 16.sp,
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
        Spacer(Modifier.height(14.dp))
        // Clean spacious action pair — only 2 buttons with generous gap
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .neuInset(cornerRadius = 21.dp, offset = 2.dp, blur = 5.dp, isCircle = true)
                    .clip(CircleShape)
                    .clickable(onClick = onQuickEntry),
                contentAlignment = Alignment.Center
            ) {
                Text("+ Entry", style = MaterialTheme.typography.labelMedium, color = ext.accent, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .neuInset(cornerRadius = 21.dp, offset = 2.dp, blur = 5.dp, isCircle = true)
                    .clip(CircleShape)
                    .clickable(onClick = if (customer.isCreditCard) onClick else onCall),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (customer.isCreditCard) "Ledger" else "Call",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun AddCustomerSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long, String, String) -> Unit,
    onNotify: (String) -> Unit = {}
) {
    val ext = LocalClydeColors.current
    val context = LocalContext.current
    var accountType by remember { mutableStateOf("standard") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf("") }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var billingDay by remember { mutableStateOf("") }
    var smsSender by remember { mutableStateOf("") }
    var smsMode by remember { mutableStateOf("verify") }
    var showSmsPicker by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) pendingCropUri = uri
    }
    val contactPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val picked = ContactPickerHelper.extractContact(context, result.data?.data)
        if (picked != null) {
            phone = picked.phone
            if (name.isBlank() && picked.name.isNotBlank()) name = picked.name
            if (picked.photoUri.isNotBlank()) photoUri = picked.photoUri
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

    ClydeFloatingSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("New Account", style = MaterialTheme.typography.headlineMedium)

            NeuSegmentedToggle(
                options = listOf("standard" to "Standard", "credit_card" to "Credit Card"),
                selectedKey = accountType,
                onSelect = { accountType = it }
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .neuRaised(offset = 3.dp, blur = 8.dp, isCircle = true)
                        .clip(CircleShape)
                        .clickable { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center
                ) {
                    if (photoUri.isNotBlank()) {
                        AsyncImage(photoUri, "Photo", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
                    } else {
                        Icon(SolarIcons.Camera, "Add contact photo", tint = ext.accent, modifier = Modifier.size(22.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (photoUri.isNotBlank()) "Tap photo to change" else "Add contact photo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (photoUri.isNotBlank()) {
                        Text(
                            "Remove photo",
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.danger,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { photoUri = "" }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(if (accountType == "credit_card") "Card Name" else "Customer Name") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().testTag("new_customer_name_input")
            )
            if (accountType != "credit_card") {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    trailingIcon = {
                        androidx.compose.material3.IconButton(onClick = {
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
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().testTag("new_customer_phone_input")
                )
            } else {
                OutlinedTextField(
                    value = billingDay,
                    onValueChange = { billingDay = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Billing Day") },
                    placeholder = { Text("1-31") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neuRaised(cornerRadius = 20.dp, offset = 3.dp, blur = 7.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showSmsPicker = true }
                        .padding(horizontal = 18.dp, vertical = 14.dp)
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
                        Icon(SolarIcons.Sms, "Pick SMS sender", tint = ext.accent, modifier = Modifier.size(21.dp))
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
            Spacer(Modifier.height(6.dp))
            ClydePillButton(
                text = "Create Account",
                enabled = name.isNotBlank(),
                onClick = {
                    val savedPhone = if (accountType == "credit_card") "" else phone
                    onSave(
                        name,
                        savedPhone,
                        photoUri,
                        accountType,
                        billingDay.toLongOrNull()?.coerceIn(1L, 31L) ?: 1L,
                        smsSender.trim(),
                        smsMode
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "save_customer_btn"
            )
        }
    }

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
                photoUri = croppedUri
                pendingCropUri = null
            }
        )
    }
}
