package com.example.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class SmsSenderOption(
    val sender: String,
    val sampleBody: String,
    val count: Int,
    val lastTimestampMs: Long
)

data class ParsedBankSms(
    val amount: Double,
    val merchant: String,
    val cardSuffix: String,
    val balanceAfter: String,
    val dateIso: String,
    val type: String, // "due" | "payment"
    val rawBody: String
)

data class PendingSmsTx(
    val id: String,
    val customerId: String,
    val sender: String,
    val amount: Double,
    val merchant: String,
    val cardSuffix: String,
    val type: String, // "due" | "payment"
    val dateIso: String,
    val timestampMs: Long,
    val rawBody: String,
    val autoApproved: Boolean = false
)

/**
 * Helper for scanning alphanumeric/company SMS senders, parsing real bank transaction SMS,
 * and persisting pending SMS transactions locally (so BroadcastReceiver works even when the app is closed).
 */
object BankSmsHelper {
    private const val PREFS_NAME = "clyde_bank_sms"
    private const val KEY_PENDING = "pending_sms_list"
    private const val KEY_LINKS = "linked_senders_json"

    fun hasSmsPermissions(context: Context): Boolean {
        val readOk = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
        val recvOk = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED
        return readOk && recvOk
    }

    /**
     * Identifies non-personal/company SMS senders (contains letters OR is a short-code <= 6 digits).
     */
    fun isCompanySender(address: String): Boolean {
        val clean = address.trim()
        if (clean.isEmpty()) return false
        if (clean.any { it.isLetter() }) return true
        val digits = clean.filter { it.isDigit() }
        // Exclude regular personal mobile/phone numbers (usually 7+ digits)
        return digits.length in 3..6 && !clean.startsWith("+")
    }

    fun scanCompanySenders(context: Context, maxMessages: Int = 400): List<SmsSenderOption> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            return emptyList()
        }
        val grouped = LinkedHashMap<String, SmsSenderOption>()
        return try {
            val cols = arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE
            )
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                cols,
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )?.use { c ->
                var scanned = 0
                while (c.moveToNext() && scanned < maxMessages) {
                    scanned++
                    val addr = c.getString(0).orEmpty().trim()
                    if (!isCompanySender(addr)) continue
                    val body = c.getString(1).orEmpty().trim()
                    val dateMs = c.getLong(2)
                    val key = addr.uppercase(Locale.US)
                    val existing = grouped[key]
                    if (existing == null) {
                        grouped[key] = SmsSenderOption(
                            sender = addr,
                            sampleBody = body.replace("\n", " ").take(90),
                            count = 1,
                            lastTimestampMs = dateMs
                        )
                    } else {
                        grouped[key] = existing.copy(count = existing.count + 1)
                    }
                }
            }
            grouped.values.sortedByDescending { it.lastTimestampMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /**
     * Parses bank transaction SMS including format:
     * 16:25 26-Dec-26
     * BDT 400.00 purchased at GRAND RIVER VIEW HOTEL RA
     * CARD NO: 409***907
     * Bal BDT 22,940.98
     * CITY BANK
     */
    fun parseBankSms(body: String, fallbackTimestampMs: Long = System.currentTimeMillis()): ParsedBankSms? {
        val normalized = body.replace("\r", "")
        if (normalized.isBlank()) return null

        // Extract amount (handles BDT 400.00, Tk 1,250.50, USD 45.00, etc.)
        val amountRegex = Regex(
            """(?i)\b(?:BDT|TK\.?|USD|EUR|GBP|INR|৳|\$|€|£)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)"""
        )
        val firstAmtMatch = amountRegex.find(normalized) ?: return null
        val amount = firstAmtMatch.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        if (amount <= 0.0) return null

        // Determine purchase/due vs payment/credit/refund
        val lower = normalized.lowercase(Locale.US)
        val isPayment = listOf(
            "payment received", "received", "credited", "refund", "reversal", "paid to card",
            "bill payment", "deposit", "cashback"
        ).any { lower.contains(it) } && !lower.contains("purchased") && !lower.contains("debited") && !lower.contains("withdrawn")
        val type = if (isPayment) "payment" else "due"

        // Extract merchant (supports "purchased at ...", "at ...", "to ...")
        val merchantRegex = Regex(
            """(?i)(?:purchased|spent|charged|debited|txn|payment)\s+(?:at|to|from)\s+([^\n\r]+)"""
        )
        val rawMerchant = merchantRegex.find(normalized)?.groupValues?.getOrNull(1)?.trim()
            ?.replace(Regex("""(?i)\s+(?:CARD\s*NO|BAL|BALANCE|ON\s+\d|AVAIL).*"""), "")
            ?.trim()
            .orEmpty()
        val merchant = rawMerchant.take(60).ifBlank {
            if (isPayment) "Card payment" else "Card transaction"
        }

        // Extract card suffix
        val cardRegex = Regex("""(?i)CARD\s*(?:NO\.?)?[:\s]*([0-9*xX\-]{4,16})""")
        val cardSuffix = cardRegex.find(normalized)?.groupValues?.getOrNull(1)?.trim().orEmpty()

        // Extract remaining balance
        val balRegex = Regex("""(?i)Bal(?:ance)?\.?\s*[:\s]*((?:BDT|TK\.?|USD|EUR|GBP|INR|৳|\$)\s*[0-9][0-9,]*(?:\.[0-9]{1,2})?)""")
        val balanceAfter = balRegex.find(normalized)?.groupValues?.getOrNull(1)?.trim().orEmpty()

        // Extract date if present (e.g., 26-Dec-26 or 26/12/2026)
        val dateIso = extractDateIso(normalized) ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(fallbackTimestampMs))

        return ParsedBankSms(
            amount = amount,
            merchant = merchant,
            cardSuffix = cardSuffix,
            balanceAfter = balanceAfter,
            dateIso = dateIso,
            type = type,
            rawBody = body
        )
    }

    private fun extractDateIso(text: String): String? {
        val dmyAlpha = Regex("""\b(\d{1,2})[-/\s]([A-Za-z]{3})[-/\s](\d{2,4})\b""").find(text)
        if (dmyAlpha != null) {
            return try {
                val yr = dmyAlpha.groupValues[3].let { if (it.length == 2) "20$it" else it }
                val raw = "${dmyAlpha.groupValues[1]}-${dmyAlpha.groupValues[2]}-$yr"
                val parsed = SimpleDateFormat("d-MMM-yyyy", Locale.US).parse(raw) ?: return null
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
            } catch (_: Exception) {
                null
            }
        }
        val dmyNum = Regex("""\b(\d{1,2})[-/](\d{1,2})[-/](\d{4})\b""").find(text)
        if (dmyNum != null) {
            return try {
                val raw = "${dmyNum.groupValues[1]}-${dmyNum.groupValues[2]}-${dmyNum.groupValues[3]}"
                val parsed = SimpleDateFormat("d-M-yyyy", Locale.US).parse(raw) ?: return null
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(parsed)
            } catch (_: Exception) {
                null
            }
        }
        return null
    }

    // --- Link registry so BroadcastReceiver can resolve accounts without Firestore ---

    data class LinkedCardRule(
        val customerId: String,
        val customerName: String,
        val sender: String,
        val smsMode: String // "auto" | "verify"
    )

    fun syncLinkedCards(context: Context, cards: List<com.example.data.Customer>) {
        val arr = JSONArray()
        cards.filter { it.isCreditCard && !it.deleted && it.linkedSmsSender.isNotBlank() }.forEach { c ->
            arr.put(JSONObject().apply {
                put("customerId", c.id)
                put("customerName", c.name)
                put("sender", c.linkedSmsSender.trim())
                put("smsMode", c.smsMode.ifBlank { "verify" })
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_LINKS, arr.toString()).apply()
    }

    fun getLinkedRules(context: Context): List<LinkedCardRule> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LINKS, "[]").orEmpty()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                LinkedCardRule(
                    customerId = o.optString("customerId"),
                    customerName = o.optString("customerName"),
                    sender = o.optString("sender"),
                    smsMode = o.optString("smsMode", "verify")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    // --- Pending SMS Queue ---

    fun getPendingQueue(context: Context): List<PendingSmsTx> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PENDING, "[]").orEmpty()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                PendingSmsTx(
                    id = o.optString("id"),
                    customerId = o.optString("customerId"),
                    sender = o.optString("sender"),
                    amount = o.optDouble("amount", 0.0),
                    merchant = o.optString("merchant"),
                    cardSuffix = o.optString("cardSuffix"),
                    type = o.optString("type", "due"),
                    dateIso = o.optString("dateIso", todayIsoDate()),
                    timestampMs = o.optLong("timestampMs", 0L),
                    rawBody = o.optString("rawBody"),
                    autoApproved = o.optBoolean("autoApproved", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun savePendingQueue(context: Context, items: List<PendingSmsTx>) {
        val arr = JSONArray()
        items.takeLast(100).forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("customerId", p.customerId)
                put("sender", p.sender)
                put("amount", p.amount)
                put("merchant", p.merchant)
                put("cardSuffix", p.cardSuffix)
                put("type", p.type)
                put("dateIso", p.dateIso)
                put("timestampMs", p.timestampMs)
                put("rawBody", p.rawBody)
                put("autoApproved", p.autoApproved)
            })
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_PENDING, arr.toString()).apply()
    }

    fun enqueuePending(context: Context, item: PendingSmsTx) {
        val current = getPendingQueue(context)
        if (current.any { it.rawBody == item.rawBody && kotlin.math.abs(it.timestampMs - item.timestampMs) < 10_000L }) return
        savePendingQueue(context, current + item)
    }

    fun removePending(context: Context, pendingId: String) {
        val next = getPendingQueue(context).filterNot { it.id == pendingId }
        savePendingQueue(context, next)
    }

    fun markAutoApproved(context: Context, pendingId: String) {
        val next = getPendingQueue(context).map {
            if (it.id == pendingId) it.copy(autoApproved = true) else it
        }
        savePendingQueue(context, next)
    }

    fun createPendingFromSms(
        customerId: String,
        sender: String,
        parsed: ParsedBankSms,
        timestampMs: Long,
        autoApproved: Boolean
    ): PendingSmsTx = PendingSmsTx(
        id = "sms_${UUID.randomUUID().toString().take(10)}",
        customerId = customerId,
        sender = sender,
        amount = parsed.amount,
        merchant = parsed.merchant,
        cardSuffix = parsed.cardSuffix,
        type = parsed.type,
        dateIso = parsed.dateIso,
        timestampMs = timestampMs,
        rawBody = parsed.rawBody,
        autoApproved = autoApproved
    )
}
