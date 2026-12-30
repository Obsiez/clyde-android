package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.BankAccount
import com.example.data.MfsAccount
import com.example.data.PaymentStashProfile
import com.example.data.mapToBankAccount
import com.example.data.mapToMfsAccount
import com.example.ui.components.ClydeCard
import com.example.ui.components.ClydeFloatingSheet
import com.example.ui.components.ClydePillButton
import com.example.ui.components.NeuSegmentedToggle
import com.example.ui.components.QrMatrixCanvas
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuRaised
import com.example.util.BD_BANKS
import com.example.util.MFS_PRESETS
import com.example.util.parseBankText
import kotlinx.coroutines.delay
import java.util.UUID

@Composable
fun PaymentStashModal(
    ownerName: String,
    uid: String,
    stash: PaymentStashProfile?,
    lookedUpStash: PaymentStashProfile?,
    onDismiss: () -> Unit,
    onSaveStash: (List<MfsAccount>, List<BankAccount>) -> Unit,
    onLookupQrId: (String) -> Unit,
    onClearLookup: () -> Unit,
    onNotify: (String) -> Unit,
    onNotifyWithUndo: ((String, String, () -> Unit) -> Unit)? = null
) {
    val ext = LocalClydeColors.current
    val clipboard = LocalClipboardManager.current
    val density = LocalDensity.current
    val rowSwapPx = remember(density) { with(density) { 78.dp.toPx() } }

    var tab by remember { mutableStateOf("qr") }
    var mfsList by remember(stash) { mutableStateOf(stash?.mfsAccounts.orEmpty().map(::mapToMfsAccount)) }
    var bankList by remember(stash) { mutableStateOf(stash?.bankAccounts.orEmpty().map(::mapToBankAccount)) }
    var showAddMfs by remember { mutableStateOf(false) }
    var showAddBank by remember { mutableStateOf(false) }
    var showQrLookup by remember { mutableStateOf(false) }

    // Silent icon-swap copy feedback (1s) instead of spawning a bottom toast
    var copiedKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(copiedKey) {
        if (copiedKey != null) {
            delay(1000L)
            copiedKey = null
        }
    }

    var deleteMfsTarget by remember { mutableStateOf<MfsAccount?>(null) }
    var deleteBankTarget by remember { mutableStateOf<BankAccount?>(null) }

    var draggingMfsId by remember { mutableStateOf<String?>(null) }
    var dragMfsOffset by remember { mutableFloatStateOf(0f) }

    var draggingBankId by remember { mutableStateOf<String?>(null) }
    var dragBankOffset by remember { mutableFloatStateOf(0f) }

    val qrId = stash?.qrId.orEmpty().ifEmpty { "CLYDE-${uid.take(6).uppercase()}" }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Payment Stash", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = { showQrLookup = true }) { Text("Enter QR ID", color = ext.accent) }
                }
                Spacer(Modifier.height(10.dp))
                NeuSegmentedToggle(
                    options = listOf("qr" to "My QR Card", "manage" to "Manage (${mfsList.size + bankList.size})"),
                    selectedKey = tab,
                    onSelect = { tab = it }
                )
            }

            if (tab == "qr") {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        QrMatrixCanvas(
                            payload = "CLYDE:PAY:$qrId:$uid",
                            modifier = Modifier.size(220.dp),
                            fgColor = Color(0xFF141824),
                            bgColor = Color.White
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(ownerName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        val isQrCopied = copiedKey == "qr_id"
                        Box(
                            modifier = Modifier
                                .neuRaised(cornerRadius = 22.dp, offset = 3.dp, blur = 8.dp, isCircle = true)
                                .clip(CircleShape)
                                .clickable {
                                    clipboard.setText(AnnotatedString(qrId))
                                    copiedKey = "qr_id"
                                }
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    qrId,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isQrCopied) ext.positive else ext.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = if (isQrCopied) SolarIcons.Check else SolarIcons.Copy,
                                    contentDescription = if (isQrCopied) "Copied" else "Copy QR ID",
                                    tint = if (isQrCopied) ext.positive else ext.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Tap QR ID to copy and share your payment details.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        ClydePillButton("+ MFS", onClick = { showAddMfs = true }, modifier = Modifier.weight(1f))
                        ClydePillButton("+ Bank", onClick = { showAddBank = true }, secondary = true, modifier = Modifier.weight(1f))
                    }
                }
                if (mfsList.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("MFS Wallets", style = MaterialTheme.typography.titleMedium)
                            if (mfsList.size > 1) {
                                Text("Drag grip to reorder", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    itemsIndexed(mfsList, key = { _, a -> a.id }) { _, acc ->
                        val isDragging = draggingMfsId == acc.id
                        val isCopied = copiedKey == "mfs_${acc.id}"
                        ClydeCard(
                            cornerRadius = 24.dp,
                            contentPadding = 16.dp,
                            modifier = Modifier
                                .zIndex(if (isDragging) 10f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragMfsOffset else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .pointerInput(acc.id, mfsList) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    draggingMfsId = acc.id
                                                    dragMfsOffset = 0f
                                                },
                                                onDragEnd = {
                                                    draggingMfsId = null
                                                    dragMfsOffset = 0f
                                                    onSaveStash(mfsList, bankList)
                                                },
                                                onDragCancel = {
                                                    draggingMfsId = null
                                                    dragMfsOffset = 0f
                                                },
                                                onVerticalDrag = { change, delta ->
                                                    change.consume()
                                                    dragMfsOffset += delta
                                                    val currentIdx = mfsList.indexOfFirst { it.id == acc.id }
                                                    if (currentIdx != -1) {
                                                        if (dragMfsOffset > rowSwapPx && currentIdx < mfsList.lastIndex) {
                                                            mfsList = mfsList.toMutableList().apply {
                                                                val moved = removeAt(currentIdx)
                                                                add(currentIdx + 1, moved)
                                                            }
                                                            dragMfsOffset -= rowSwapPx
                                                        } else if (dragMfsOffset < -rowSwapPx && currentIdx > 0) {
                                                            mfsList = mfsList.toMutableList().apply {
                                                                val moved = removeAt(currentIdx)
                                                                add(currentIdx - 1, moved)
                                                            }
                                                            dragMfsOffset += rowSwapPx
                                                        }
                                                    }
                                                }
                                            )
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${acc.provider} · ${acc.accountType}",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        acc.number,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(acc.number))
                                    copiedKey = "mfs_${acc.id}"
                                }) {
                                    Icon(
                                        imageVector = if (isCopied) SolarIcons.Check else SolarIcons.Copy,
                                        contentDescription = if (isCopied) "Copied" else "Copy number",
                                        tint = if (isCopied) ext.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { deleteMfsTarget = acc }) {
                                    Icon(SolarIcons.Trash, "Delete", tint = ext.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                if (bankList.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Bank Accounts", style = MaterialTheme.typography.titleMedium)
                            if (bankList.size > 1) {
                                Text("Drag grip to reorder", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    itemsIndexed(bankList, key = { _, a -> a.id }) { _, b ->
                        val isDragging = draggingBankId == b.id
                        val isCopied = copiedKey == "bank_${b.id}"
                        ClydeCard(
                            cornerRadius = 24.dp,
                            contentPadding = 16.dp,
                            modifier = Modifier
                                .zIndex(if (isDragging) 10f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragBankOffset else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .pointerInput(b.id, bankList) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    draggingBankId = b.id
                                                    dragBankOffset = 0f
                                                },
                                                onDragEnd = {
                                                    draggingBankId = null
                                                    dragBankOffset = 0f
                                                    onSaveStash(mfsList, bankList)
                                                },
                                                onDragCancel = {
                                                    draggingBankId = null
                                                    dragBankOffset = 0f
                                                },
                                                onVerticalDrag = { change, delta ->
                                                    change.consume()
                                                    dragBankOffset += delta
                                                    val currentIdx = bankList.indexOfFirst { it.id == b.id }
                                                    if (currentIdx != -1) {
                                                        if (dragBankOffset > rowSwapPx && currentIdx < bankList.lastIndex) {
                                                            bankList = bankList.toMutableList().apply {
                                                                val moved = removeAt(currentIdx)
                                                                add(currentIdx + 1, moved)
                                                            }
                                                            dragBankOffset -= rowSwapPx
                                                        } else if (dragBankOffset < -rowSwapPx && currentIdx > 0) {
                                                            bankList = bankList.toMutableList().apply {
                                                                val moved = removeAt(currentIdx)
                                                                add(currentIdx - 1, moved)
                                                            }
                                                            dragBankOffset += rowSwapPx
                                                        }
                                                    }
                                                }
                                            )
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        b.bankName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${b.accountName.ifBlank { "Account" }} · ${b.accountNumber}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(b.accountNumber))
                                    copiedKey = "bank_${b.id}"
                                }) {
                                    Icon(
                                        imageVector = if (isCopied) SolarIcons.Check else SolarIcons.Copy,
                                        contentDescription = if (isCopied) "Copied" else "Copy account number",
                                        tint = if (isCopied) ext.positive else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { deleteBankTarget = b }) {
                                    Icon(SolarIcons.Trash, "Delete", tint = ext.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteMfsTarget?.let { acc ->
        AlertDialog(
            onDismissRequest = { deleteMfsTarget = null },
            title = { Text("Remove MFS Wallet?") },
            text = { Text("Remove ${acc.provider} (${acc.number}) from your Payment Stash?") },
            confirmButton = {
                TextButton(onClick = {
                    val prevMfs = mfsList
                    val prevBank = bankList
                    mfsList = mfsList.filterNot { it.id == acc.id }
                    onSaveStash(mfsList, bankList)
                    onNotifyWithUndo?.invoke("Removed ${acc.provider} wallet", "Undo") {
                        mfsList = prevMfs
                        bankList = prevBank
                        onSaveStash(prevMfs, prevBank)
                    }
                    deleteMfsTarget = null
                }) { Text("Remove", color = ext.danger) }
            },
            dismissButton = { TextButton(onClick = { deleteMfsTarget = null }) { Text("Cancel") } }
        )
    }

    deleteBankTarget?.let { b ->
        AlertDialog(
            onDismissRequest = { deleteBankTarget = null },
            title = { Text("Remove Bank Account?") },
            text = { Text("Remove ${b.bankName} (${b.accountNumber}) from your Payment Stash?") },
            confirmButton = {
                TextButton(onClick = {
                    val prevMfs = mfsList
                    val prevBank = bankList
                    bankList = bankList.filterNot { it.id == b.id }
                    onSaveStash(mfsList, bankList)
                    onNotifyWithUndo?.invoke("Removed ${b.bankName}", "Undo") {
                        mfsList = prevMfs
                        bankList = prevBank
                        onSaveStash(prevMfs, prevBank)
                    }
                    deleteBankTarget = null
                }) { Text("Remove", color = ext.danger) }
            },
            dismissButton = { TextButton(onClick = { deleteBankTarget = null }) { Text("Cancel") } }
        )
    }

    if (showAddMfs) {
        var provider by remember { mutableStateOf("bKash") }
        var customProvider by remember { mutableStateOf("") }
        var number by remember { mutableStateOf("") }
        var accType by remember { mutableStateOf("Personal") }
        val presets = remember { MFS_PRESETS.map { it.name } }

        AlertDialog(
            onDismissRequest = { showAddMfs = false },
            title = { Text("Add MFS Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { p ->
                            FilterChip(
                                selected = provider == p,
                                onClick = { provider = p },
                                label = { Text(p, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                    if (provider == "Other") {
                        OutlinedTextField(
                            value = customProvider,
                            onValueChange = { customProvider = it },
                            label = { Text("Operator Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it.filter { c -> c.isDigit() } },
                        label = {
                            Text(if (provider == "Rocket") "Number (12 digits)" else "Number (11 digits)")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Personal", "Agent", "Merchant").forEach { t ->
                            FilterChip(
                                selected = accType == t,
                                onClick = { accType = t },
                                label = { Text(t, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val finalProvider = if (provider == "Other") customProvider.trim() else provider
                    val reqDigits = when (provider) {
                        "Rocket" -> 12
                        "Other" -> 6
                        else -> 11
                    }
                    if (finalProvider.isBlank()) {
                        onNotify("Enter an operator name")
                    } else if (number.length < reqDigits) {
                        onNotify("$finalProvider requires at least $reqDigits digits")
                    } else {
                        mfsList = mfsList + MfsAccount(UUID.randomUUID().toString(), finalProvider, number, accType)
                        onSaveStash(mfsList, bankList)
                        showAddMfs = false
                    }
                }) { Text("Save", color = ext.accent) }
            },
            dismissButton = { TextButton(onClick = { showAddMfs = false }) { Text("Cancel") } }
        )
    }

    if (showAddBank) {
        var pasteText by remember { mutableStateOf("") }
        var bankName by remember { mutableStateOf(BD_BANKS.first()) }
        var accName by remember { mutableStateOf("") }
        var accNo by remember { mutableStateOf("") }
        var branch by remember { mutableStateOf("") }
        var routing by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddBank = false },
            title = { Text("Add Bank Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pasteText, { pasteText = it }, label = { Text("Paste bank text to Auto-Fill") }, maxLines = 2)
                    TextButton(onClick = {
                        val parsed = parseBankText(pasteText)
                        bankName = parsed.bankName
                        accName = parsed.accountName
                        accNo = parsed.accountNumber
                        branch = parsed.branch
                        routing = parsed.routingNumber
                    }) { Text("Auto-Fill Details", color = ext.accent) }
                    OutlinedTextField(bankName, { bankName = it }, label = { Text("Bank Name") }, singleLine = true)
                    OutlinedTextField(accName, { accName = it }, label = { Text("Account Name") }, singleLine = true)
                    OutlinedTextField(
                        accNo,
                        { accNo = it.filter { ch -> ch.isDigit() || ch == '-' } },
                        label = { Text("Account Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(branch, { branch = it }, label = { Text("Branch") }, singleLine = true)
                    OutlinedTextField(
                        routing,
                        { routing = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Routing Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (bankName.isNotBlank() && accNo.isNotBlank()) {
                        bankList = bankList + BankAccount(UUID.randomUUID().toString(), bankName, accName, accNo, branch, routing)
                        onSaveStash(mfsList, bankList)
                        showAddBank = false
                    }
                }) { Text("Save", color = ext.accent) }
            },
            dismissButton = { TextButton(onClick = { showAddBank = false }) { Text("Cancel") } }
        )
    }

    if (showQrLookup) {
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showQrLookup = false },
            title = { Text("Lookup Payment Stash") },
            text = {
                OutlinedTextField(code, { code = it }, label = { Text("Enter QR ID (e.g. CLYDE-XXXXXX)") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = { onLookupQrId(code); showQrLookup = false }) { Text("Find", color = ext.accent) }
            },
            dismissButton = { TextButton(onClick = { showQrLookup = false }) { Text("Cancel") } }
        )
    }

    lookedUpStash?.let { pub ->
        AlertDialog(
            onDismissRequest = onClearLookup,
            title = { Text(pub.ownerName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("QR ID: ${pub.qrId}", style = MaterialTheme.typography.labelMedium, color = ext.accent)
                    pub.mfsAccounts.map(::mapToMfsAccount).forEach { m ->
                        Text("${m.provider} (${m.accountType}): ${m.number}")
                    }
                    pub.bankAccounts.map(::mapToBankAccount).forEach { b ->
                        Text("${b.bankName}: ${b.accountNumber}")
                    }
                    if (pub.mfsAccounts.isEmpty() && pub.bankAccounts.isEmpty()) {
                        Text("No payment accounts shared yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = { TextButton(onClick = onClearLookup) { Text("Close") } }
        )
    }
}
