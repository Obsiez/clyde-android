package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.LocalClydeColors
import com.example.util.BD_BANKS
import com.example.util.MFS_PRESETS
import com.example.util.parseBankText
import com.example.util.parseHexColor
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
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
    onNotify: (String) -> Unit
) {
    val ext = LocalClydeColors.current
    val clipboard = LocalClipboardManager.current
    var tab by remember { mutableStateOf("qr") }
    var mfsList by remember(stash) { mutableStateOf(stash?.mfsAccounts.orEmpty().map(::mapToMfsAccount)) }
    var bankList by remember(stash) { mutableStateOf(stash?.bankAccounts.orEmpty().map(::mapToBankAccount)) }
    var showAddMfs by remember { mutableStateOf(false) }
    var showAddBank by remember { mutableStateOf(false) }
    var showQrLookup by remember { mutableStateOf(false) }

    val qrId = stash?.qrId.orEmpty().ifEmpty { "CLYDE-${uid.take(6).uppercase()}" }

    ModalBottomSheet(onDismissRequest = onDismiss, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Payment Stash", style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = { showQrLookup = true }) { Text("Enter QR ID", color = ext.accent) }
                }
                Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(ext.mutedPill).padding(4.dp)) {
                    listOf("qr" to "My QR Card", "manage" to "Manage (${mfsList.size + bankList.size})").forEach { (k, label) ->
                        val active = tab == k
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable { tab = k }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) ext.accent else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (tab == "qr") {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        QrMatrixCanvas(
                            payload = "CLYDE:PAY:$qrId:$uid",
                            modifier = Modifier.size(210.dp),
                            fgColor = Color(0xFF141624),
                            bgColor = Color.White
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(ownerName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = CircleShape,
                            color = ext.accentSoft,
                            modifier = Modifier.clip(CircleShape).clickable {
                                clipboard.setText(AnnotatedString(qrId))
                                onNotify("Copied QR ID: $qrId")
                            }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(qrId, style = MaterialTheme.typography.labelLarge, color = ext.accentDeep, fontWeight = FontWeight.Bold)
                                Icon(Icons.Rounded.ContentCopy, "Copy", tint = ext.accentDeep, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Tap QR ID to copy and share your payment details.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ClydePillButton("+ MFS", onClick = { showAddMfs = true }, modifier = Modifier.weight(1f))
                        ClydePillButton("+ Bank", onClick = { showAddBank = true }, secondary = true, modifier = Modifier.weight(1f))
                    }
                }
                if (mfsList.isNotEmpty()) {
                    item { Text("MFS Wallets", style = MaterialTheme.typography.titleMedium) }
                    itemsIndexed(mfsList, key = { _, a -> a.id }) { idx, acc ->
                        val brand = MFS_PRESETS.firstOrNull { it.name.equals(acc.provider, true) }?.brandHex ?: "#7C73F6"
                        ClydeCard(cornerRadius = 20.dp, contentPadding = 12.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.size(36.dp).clip(CircleShape).background(parseHexColor(brand).copy(0.16f)), contentAlignment = Alignment.Center) {
                                    Text(acc.provider.take(2).uppercase(), color = parseHexColor(brand), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${acc.provider} · ${acc.accountType}", style = MaterialTheme.typography.titleMedium)
                                    Text(acc.number, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(acc.number))
                                    onNotify("Copied ${acc.provider} number")
                                }) { Icon(Icons.Rounded.ContentCopy, "Copy", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = {
                                    mfsList = mfsList.filterIndexed { i, _ -> i != idx }
                                    onSaveStash(mfsList, bankList)
                                }) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = ext.danger, modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }
                if (bankList.isNotEmpty()) {
                    item { Text("Bank Accounts", style = MaterialTheme.typography.titleMedium) }
                    itemsIndexed(bankList, key = { _, a -> a.id }) { idx, b ->
                        ClydeCard(cornerRadius = 20.dp, contentPadding = 12.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.size(36.dp).clip(CircleShape).background(ext.accentSoft), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.AccountBalance, null, tint = ext.accent, modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(b.bankName, style = MaterialTheme.typography.titleMedium)
                                    Text("${b.accountName} · ${b.accountNumber}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(b.accountNumber))
                                    onNotify("Copied account number")
                                }) { Icon(Icons.Rounded.ContentCopy, "Copy", modifier = Modifier.size(18.dp)) }
                                IconButton(onClick = {
                                    bankList = bankList.filterIndexed { i, _ -> i != idx }
                                    onSaveStash(mfsList, bankList)
                                }) { Icon(Icons.Rounded.DeleteOutline, "Delete", tint = ext.danger, modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMfs) {
        var provider by remember { mutableStateOf("bKash") }
        var number by remember { mutableStateOf("") }
        var accType by remember { mutableStateOf("Personal") }
        AlertDialog(
            onDismissRequest = { showAddMfs = false },
            title = { Text("Add MFS Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("bKash", "Nagad", "Rocket", "Upay").forEach { p ->
                            FilterChip(selected = provider == p, onClick = { provider = p }, label = { Text(p) })
                        }
                    }
                    OutlinedTextField(number, { number = it.filter { c -> c.isDigit() } }, label = {
                        Text(if (provider == "Rocket") "Number (12 digits)" else "Number (11 digits)")
                    }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Personal", "Agent", "Merchant").forEach { t ->
                            FilterChip(selected = accType == t, onClick = { accType = t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val reqDigits = if (provider == "Rocket") 12 else 11
                    if (number.length < reqDigits) {
                        onNotify("$provider requires at least $reqDigits digits")
                    } else {
                        mfsList = mfsList + MfsAccount(UUID.randomUUID().toString(), provider, number, accType)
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
                    OutlinedTextField(
                        pasteText, { pasteText = it },
                        label = { Text("Paste bank text to Auto-Fill") },
                        maxLines = 2
                    )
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
                    OutlinedTextField(accNo, { accNo = it }, label = { Text("Account Number") }, singleLine = true)
                    OutlinedTextField(branch, { branch = it }, label = { Text("Branch") }, singleLine = true)
                    OutlinedTextField(routing, { routing = it }, label = { Text("Routing Number") }, singleLine = true)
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
