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
    CurrencyInfo("EUR", "€", "Euro"),
    CurrencyInfo("GBP", "£", "British Pound"),
    CurrencyInfo("JPY", "¥", "Japanese Yen"),
    CurrencyInfo("CAD", "C$", "Canadian Dollar"),
    CurrencyInfo("AUD", "A$", "Australian Dollar"),
    CurrencyInfo("INR", "₹", "Indian Rupee"),
    CurrencyInfo("BDT", "৳", "Bangladeshi Taka")
)

val SUPPORTED_DATE_FORMATS = listOf(
    "dd-MM-yyyy" to "DD-MM-YYYY",
    "MM-dd-yyyy" to "MM-DD-YYYY",
    "yyyy-MM-dd" to "YYYY-MM-DD"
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

fun formatDateDisplay(iso: String, pattern: String = "dd-MM-yyyy"): String = try {
    val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) ?: return iso
    SimpleDateFormat(pattern, Locale.US).format(d)
} catch (_: Exception) { iso }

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

fun formatTimeMs(ms: Long, use24Hour: Boolean = false): String {
    if (ms <= 0L) return ""
    val pattern = if (use24Hour) "HH:mm" else "hh:mm a"
    return SimpleDateFormat(pattern, Locale.US).format(Date(ms))
}

fun formatTimeParts(hour: Int, minute: Int, use24Hour: Boolean = false): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
        set(Calendar.MINUTE, minute.coerceIn(0, 59))
    }
    val pattern = if (use24Hour) "HH:mm" else "hh:mm a"
    return SimpleDateFormat(pattern, Locale.US).format(cal.time)
}

fun formatDateTimeMs(ms: Long, datePattern: String = "MMM dd", use24Hour: Boolean = false): String {
    if (ms <= 0L) return ""
    val timePat = if (use24Hour) "HH:mm" else "hh:mm a"
    return SimpleDateFormat("$datePattern, $timePat", Locale.US).format(Date(ms))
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

fun formatCycleDateShort(iso: String): String = try {
    val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso) ?: return iso
    SimpleDateFormat("MMM dd", Locale.US).format(d)
} catch (_: Exception) { iso }

fun formatCycleRangeReadable(startIso: String, endIso: String): String =
    "${formatCycleDateShort(startIso)} – ${formatCycleDateShort(endIso)}"

fun formatStatementMonthTitle(startIso: String, endIso: String): String = try {
    val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val start = isoFmt.parse(startIso) ?: return formatCycleRangeReadable(startIso, endIso)
    val end = isoFmt.parse(endIso) ?: return SimpleDateFormat("MMMM yyyy", Locale.US).format(start)
    val startMonth = SimpleDateFormat("MMMM", Locale.US).format(start)
    val endMonth = SimpleDateFormat("MMMM yyyy", Locale.US).format(end)
    if (startMonth == SimpleDateFormat("MMMM", Locale.US).format(end)) {
        endMonth
    } else {
        "${SimpleDateFormat("MMM", Locale.US).format(start)} – ${SimpleDateFormat("MMM yyyy", Locale.US).format(end)}"
    }
} catch (_: Exception) {
    formatCycleRangeReadable(startIso, endIso)
}

