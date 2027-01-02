package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.icons.SolarIcons
import com.example.ui.theme.LocalClydeColors
import com.example.ui.theme.neuInset
import com.example.util.BankSmsHelper
import com.example.util.SmsSenderOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dialog that requests SMS permissions, scans company/alphanumeric bank SMS senders
 * from the device inbox, lets the user pick a sender (or enter one manually), and
 * choose Auto vs User Verified recording mode.
 */
@Composable
fun SmsSenderPickerDialog(
    initialSender: String,
    initialMode: String,
    onDismiss: () -> Unit,
    onSelected: (sender: String, smsMode: String) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalClydeColors.current

    var hasPerm by remember { mutableStateOf(BankSmsHelper.hasSmsPermissions(context)) }
    var scanning by remember { mutableStateOf(false) }
    var senders by remember { mutableStateOf<List<SmsSenderOption>>(emptyList()) }
    var manualSender by remember { mutableStateOf(initialSender) }
    var selectedMode by remember { mutableStateOf(if (initialMode == "auto") "auto" else "verify") }
    var permDenied by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.READ_SMS] == true
        hasPerm = granted
        permDenied = !granted
    }

    LaunchedEffect(hasPerm) {
        if (hasPerm) {
            scanning = true
            senders = withContext(Dispatchers.IO) {
                BankSmsHelper.scanCompanySenders(context)
            }
            scanning = false
        }
    }

    LaunchedEffect(Unit) {
        if (!hasPerm) {
            permLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_SMS,
                    Manifest.permission.RECEIVE_SMS
                )
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Link Bank SMS Sender")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Choose how incoming card alerts should be recorded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                NeuSegmentedToggle(
                    options = listOf("verify" to "Verify", "auto" to "Auto"),
                    selectedKey = selectedMode,
                    onSelect = { selectedMode = it }
                )
                Text(
                    if (selectedMode == "auto") "Auto: silently logs matching bank SMS into this card ledger."
                    else "Verify: posts a notification with Confirm/Dismiss and waits inside the ledger.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!hasPerm) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .neuInset(cornerRadius = 16.dp, offset = 2.dp, blur = 5.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                permLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_SMS,
                                        Manifest.permission.RECEIVE_SMS
                                    )
                                )
                            }
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (permDenied) "SMS permission denied. Tap to retry or enter sender below."
                            else "Allow SMS permission to scan bank senders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.accent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else if (scanning) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = ext.accent, strokeWidth = 2.5.dp)
                    }
                } else if (senders.isEmpty()) {
                    Text(
                        "No company or bank SMS senders found in inbox. You can type one manually below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(senders, key = { it.sender }) { opt ->
                            val isSelected = manualSender.equals(opt.sender, ignoreCase = true)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isSelected) Modifier.neuInset(cornerRadius = 16.dp, offset = 2.dp, blur = 4.dp)
                                        else Modifier
                                    )
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { manualSender = opt.sender }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        opt.sender,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) ext.accent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        "${opt.count} SMS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (opt.sampleBody.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        opt.sampleBody,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = manualSender,
                    onValueChange = { manualSender = it },
                    label = { Text("Sender ID") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSelected(manualSender.trim(), selectedMode) }
            ) {
                Text("Save", color = ext.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialSender.isNotBlank()) {
                    TextButton(onClick = { onSelected("", "verify") }) {
                        Text("Unlink", color = ext.danger)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
