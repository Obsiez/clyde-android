package com.example.util

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import java.util.Locale

class BankSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val rules = BankSmsHelper.getLinkedRules(context)
        if (rules.isEmpty()) return

        // Group multipart SMS by originating address
        val grouped = LinkedHashMap<String, Pair<StringBuilder, Long>>()
        for (msg in messages) {
            val sender = msg.originatingAddress.orEmpty().trim()
            if (sender.isEmpty()) continue
            val entry = grouped.getOrPut(sender) { StringBuilder() to msg.timestampMillis }
            entry.first.append(msg.messageBody.orEmpty())
        }

        for ((sender, pair) in grouped) {
            val normalizedSender = sender.uppercase(Locale.US)
            val matchedRule = rules.firstOrNull { rule ->
                val r = rule.sender.trim().uppercase(Locale.US)
                r.isNotEmpty() && (normalizedSender == r || normalizedSender.contains(r) || r.contains(normalizedSender))
            } ?: continue

            val body = pair.first.toString()
            val parsed = BankSmsHelper.parseBankSms(body, pair.second) ?: continue
            val isAuto = matchedRule.smsMode == "auto"

            val pending = BankSmsHelper.createPendingFromSms(
                customerId = matchedRule.customerId,
                sender = sender,
                parsed = parsed,
                timestampMs = pair.second,
                autoApproved = isAuto
            )
            BankSmsHelper.enqueuePending(context, pending)

            if (!isAuto) {
                val label = if (parsed.type == "payment") "Payment" else "Purchase"
                val summary = "$label ${String.format(Locale.US, "%.2f", parsed.amount)} at ${parsed.merchant}"
                NotificationHelper.showBankSmsVerifyNotification(
                    context = context,
                    pendingId = pending.id,
                    title = "${matchedRule.customerName} · Verify SMS",
                    body = summary
                )
            }
        }
    }
}

class BankSmsActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingId = intent?.getStringExtra(EXTRA_PENDING_ID) ?: return
        val notifId = intent.getIntExtra(EXTRA_NOTIF_ID, -1)
        when (intent.action) {
            ACTION_CONFIRM -> BankSmsHelper.markAutoApproved(context, pendingId)
            ACTION_DISMISS -> BankSmsHelper.removePending(context, pendingId)
        }
        if (notifId > 0) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.cancel(notifId)
        }
    }

    companion object {
        const val ACTION_CONFIRM = "com.example.ACTION_BANK_SMS_CONFIRM"
        const val ACTION_DISMISS = "com.example.ACTION_BANK_SMS_DISMISS"
        const val EXTRA_PENDING_ID = "extra_pending_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
    }
}
