package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class CurrencyInfo(val code: String, val symbol: String, val name: String)

val SUPPORTED_CURRENCIES = listOf(
    CurrencyInfo("USD", "$", "US Dollar"),
    CurrencyInfo("BDT", "৳", "Bangladeshi Taka"),
    CurrencyInfo("EUR", "€", "Euro"),
    CurrencyInfo("GBP", "£", "British Pound"),
    CurrencyInfo("INR", "₹", "Indian Rupee"),
    CurrencyInfo("JPY", "¥", "Japanese Yen"),
    CurrencyInfo("CAD", "C$", "Canadian Dollar"),
    CurrencyInfo("AUD", "A$", "Australian Dollar")
)

fun currencySymbol(code: String): String =
    SUPPORTED_CURRENCIES.firstOrNull { it.code == code }?.symbol ?: "$"

fun localeFromKey(key: String): Locale = when (key) {
    "en-IN" -> Locale("en", "IN")
    "en-GB" -> Locale.UK
    "de-DE" -> Locale.GERMANY
    else -> Locale.US
}

fun formatMoney(amount: Double, currencyCode: String, localeKey: String = "en-US", decimals: Int = 2): String {
    val sym = currencySymbol(currencyCode)
    val sign = if (amount < 0) "-" else ""
    val nf = NumberFormat.getNumberInstance(localeFromKey(localeKey)).apply {
        minimumFractionDigits = decimals
        maximumFractionDigits = decimals
    }
    return "$sign$sym${nf.format(abs(amount))}"
}

fun splitMoney(amount: Double, currencyCode: String, localeKey: String = "en-US"): Pair<String, String> {
    val formatted = formatMoney(amount, currencyCode, localeKey, 2)
    val dotIdx = formatted.lastIndexOf('.')
    val commaDecIdx = formatted.lastIndexOf(',')
    val splitAt = if (localeKey == "de-DE" && commaDecIdx > 0 && formatted.length - commaDecIdx == 3) {
        commaDecIdx
    } else if (dotIdx > 0 && formatted.length - dotIdx == 3) {
        dotIdx
    } else -1
    return if (splitAt > 0) {
        formatted.substring(0, splitAt) to formatted.substring(splitAt)
    } else formatted to ""
}

fun formatCompactMoney(amount: Double, currencyCode: String): String {
    val sym = currencySymbol(currencyCode)
    val a = abs(amount)
    val sign = if (amount < 0) "-" else ""
    return when {
        a >= 1_000_000 -> String.format(Locale.US, "%s%s%.1fM", sign, sym, a / 1_000_000.0)
        a >= 1_000 -> String.format(Locale.US, "%s%s%.1fK", sign, sym, a / 1_000.0)
        else -> String.format(Locale.US, "%s%s%.0f", sign, sym, a)
    }
}

fun todayIsoDate(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

fun yesterdayIsoDate(): String {
    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

fun shiftIsoDate(dateStr: String, deltaDays: Int): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val date = try { fmt.parse(dateStr) } catch (_: Exception) { null } ?: Date()
    val cal = Calendar.getInstance().apply {
        time = date
        add(Calendar.DAY_OF_YEAR, deltaDays)
    }
    return fmt.format(cal.time)
}

fun friendlyDate(iso: String): String {
    val today = todayIsoDate()
    val yest = yesterdayIsoDate()
    return when (iso) {
        today -> "Today"
        yest -> "Yesterday"
        else -> try {
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) ?: return iso
            SimpleDateFormat("MMM dd", Locale.US).format(d)
        } catch (_: Exception) { iso }
    }
}

fun monthKeyFromIso(iso: String): String =
    if (iso.length >= 7) iso.substring(0, 7) else todayIsoDate().substring(0, 7)

fun lastNMonthKeys(n: Int = 6): List<String> {
    val fmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val cal = Calendar.getInstance()
    return (n - 1 downTo 0).map { back ->
        val c = cal.clone() as Calendar
        c.add(Calendar.MONTH, -back)
        fmt.format(c.time)
    }
}

fun shortMonthLabel(monthKey: String): String = try {
    val d = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey) ?: Date()
    SimpleDateFormat("MMM", Locale.US).format(d)
} catch (_: Exception) { monthKey }

fun fullMonthLabel(monthKey: String): String = try {
    val d = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthKey) ?: Date()
    SimpleDateFormat("MMMM yyyy", Locale.US).format(d)
} catch (_: Exception) { monthKey }

fun formatTimeMs(ms: Long): String {
    if (ms <= 0L) return ""
    return SimpleDateFormat("hh:mm a", Locale.US).format(Date(ms))
}

fun formatDateTimeMs(ms: Long): String {
    if (ms <= 0L) return ""
    return SimpleDateFormat("MMM dd, hh:mm a", Locale.US).format(Date(ms))
}

fun detectBdOperator(phone: String): Pair<String, String>? {
    val digits = phone.filter { it.isDigit() }
    val normalized = when {
        digits.startsWith("8801") && digits.length >= 6 -> digits.substring(2)
        digits.startsWith("01") -> digits
        else -> return null
    }
    return when {
        normalized.startsWith("017") || normalized.startsWith("013") -> "Grameenphone" to "#00A1DE"
        normalized.startsWith("018") -> "Robi" to "#E11D48"
        normalized.startsWith("016") -> "Airtel" to "#DC2626"
        normalized.startsWith("019") || normalized.startsWith("014") -> "Banglalink" to "#F97316"
        normalized.startsWith("015") -> "Teletalk" to "#10B981"
        else -> null
    }
}

fun isValidPhone(phone: String): Boolean =
    phone.filter { it.isDigit() }.length >= 7

data class BillingCycleRange(
    val unbilledStart: String,
    val unbilledEnd: String,
    val lastBilledStart: String,
    val lastBilledEnd: String
)

fun creditCardCycleRange(billingDay: Int): BillingCycleRange {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val day = billingDay.coerceIn(1, 28)
    val today = Calendar.getInstance()
    val currentDay = today.get(Calendar.DAY_OF_MONTH)

    val unbilledStartCal = Calendar.getInstance().apply {
        set(Calendar.DAY_OF_MONTH, day)
        if (currentDay < day) add(Calendar.MONTH, -1)
    }
    val unbilledEndCal = (unbilledStartCal.clone() as Calendar).apply {
        add(Calendar.MONTH, 1)
        add(Calendar.DAY_OF_MONTH, -1)
    }
    val lastBilledStartCal = (unbilledStartCal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
    val lastBilledEndCal = (unbilledStartCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }

    return BillingCycleRange(
        unbilledStart = fmt.format(unbilledStartCal.time),
        unbilledEnd = fmt.format(unbilledEndCal.time),
        lastBilledStart = fmt.format(lastBilledStartCal.time),
        lastBilledEnd = fmt.format(lastBilledEndCal.time)
    )
}
