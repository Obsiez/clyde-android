package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.BankAccount
import com.example.data.CustomTagDef
import java.util.UUID

val DEFAULT_DUE_TAGS = listOf(
    CustomTagDef("due_goods", "Goods", "due", "#8E84FF", "store", true),
    CustomTagDef("due_grocery", "Grocery", "due", "#10B981", "grocery", true),
    CustomTagDef("due_food", "Food", "due", "#F59E0B", "food", true),
    CustomTagDef("due_shopping", "Shopping", "due", "#EC4899", "shopping", true),
    CustomTagDef("due_bills", "Bills", "due", "#6366F1", "bolt", true),
    CustomTagDef("due_rent", "Rent", "due", "#8B5CF6", "home", true),
    CustomTagDef("due_transport", "Transport", "due", "#06B6D4", "commute", true),
    CustomTagDef("due_mobile", "Mobile", "due", "#0EA5E9", "phone", true),
    CustomTagDef("due_health", "Health", "due", "#EF4444", "health", true),
    CustomTagDef("due_education", "Education", "due", "#3B82F6", "school", true),
    CustomTagDef("due_service", "Service", "due", "#14B8A6", "build", true),
    CustomTagDef("due_entertainment", "Leisure", "due", "#F97316", "movie", true),
    CustomTagDef("due_apparel", "Apparel", "due", "#D946EF", "checkroom", true),
    CustomTagDef("due_general", "General", "due", "#6B7280", "receipt", true)
)

val DEFAULT_PAYMENT_TAGS = listOf(
    CustomTagDef("pay_cash", "Cash", "payment", "#10B981", "payments", true),
    CustomTagDef("pay_mfs", "MFS / Wallet", "payment", "#EC4899", "smartphone", true),
    CustomTagDef("pay_bank", "Bank Transfer", "payment", "#6366F1", "bank", true),
    CustomTagDef("pay_card", "Card", "payment", "#8E84FF", "card", true),
    CustomTagDef("pay_salary", "Salary", "payment", "#0EA5E9", "work", true),
    CustomTagDef("pay_refund", "Adjustment", "payment", "#F59E0B", "sync", true)
)

val TAG_ICON_KEYS = listOf(
    "receipt", "store", "grocery", "food", "shopping", "bolt", "home",
    "commute", "car", "phone", "health", "school", "build", "movie",
    "checkroom", "payments", "smartphone", "bank", "card", "work",
    "wallet", "gift", "money", "sync"
)

fun tagIconVector(key: String): ImageVector = when (key) {
    "store" -> Icons.Rounded.Storefront
    "grocery" -> Icons.Rounded.LocalGroceryStore
    "food" -> Icons.Rounded.Fastfood
    "shopping" -> Icons.Rounded.ShoppingBag
    "bolt" -> Icons.Rounded.Bolt
    "home" -> Icons.Rounded.Home
    "commute" -> Icons.Rounded.Commute
    "car" -> Icons.Rounded.DirectionsCar
    "phone" -> Icons.Rounded.PhoneAndroid
    "health" -> Icons.Rounded.LocalHospital
    "school" -> Icons.Rounded.School
    "build" -> Icons.Rounded.Build
    "movie" -> Icons.Rounded.Movie
    "checkroom" -> Icons.Rounded.Checkroom
    "payments" -> Icons.Rounded.Payments
    "smartphone" -> Icons.Rounded.Smartphone
    "bank" -> Icons.Rounded.AccountBalance
    "card" -> Icons.Rounded.CreditCard
    "work" -> Icons.Rounded.Work
    "wallet" -> Icons.Rounded.AccountBalanceWallet
    "gift" -> Icons.Rounded.CardGiftcard
    "money" -> Icons.Rounded.MonetizationOn
    "sync" -> Icons.Rounded.SyncAlt
    else -> Icons.Rounded.ReceiptLong
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF8E84FF)): Color = try {
    val clean = hex.removePrefix("#")
    val value = clean.toLong(16)
    if (clean.length == 6) Color(0xFF000000L or value) else Color(value)
} catch (_: Exception) { fallback }

val TAG_COLOR_SWATCHES = listOf(
    "#8E84FF", "#10B981", "#F59E0B", "#EF4444", "#EC4899",
    "#06B6D4", "#3B82F6", "#8B5CF6", "#F97316", "#14B8A6", "#6B7280"
)

data class MfsPreset(val name: String, val brandHex: String, val exactDigits: Int? = 11)

val MFS_PRESETS = listOf(
    MfsPreset("bKash", "#E2136E", 11),
    MfsPreset("Nagad", "#F7941D", 11),
    MfsPreset("Rocket", "#8C3494", 12),
    MfsPreset("Upay", "#0066B3", 11),
    MfsPreset("mCash", "#00A651", 11),
    MfsPreset("gpay", "#4285F4", 11),
    MfsPreset("Other", "#7C73F6", null)
)

val BD_BANKS = listOf(
    "Dutch-Bangla Bank", "City Bank", "BRAC Bank", "Islami Bank",
    "Eastern Bank (EBL)", "Prime Bank", "Mutual Trust Bank",
    "Sonali Bank", "Pubali Bank", "UCB Bank", "Standard Chartered",
    "Bank Asia", "Dhaka Bank", "Southeast Bank", "Other Bank"
)

/**
 * Free-text Bank Details Parser for Auto-Fill in Payment Stash modal.
 */
fun parseBankText(raw: String): BankAccount {
    val lines = raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
    var bankName = ""
    var accountName = ""
    var accountNumber = ""
    var branch = ""
    var routing = ""

    for (line in lines) {
        val lower = line.lowercase()
        val value = line.substringAfter(":", line.substringAfter("-", "")).trim()
        when {
            bankName.isEmpty() && (lower.contains("bank") && !lower.contains("account")) ->
                bankName = if (lower.startsWith("bank")) value.ifEmpty { line } else line
            lower.contains("routing") ->
                routing = value.filter { it.isDigit() }.ifEmpty { line.filter { it.isDigit() } }
            lower.contains("branch") ->
                branch = value.ifEmpty { line }
            lower.contains("a/c no") || lower.contains("account no") || lower.contains("account number") || lower.contains("acc no") || lower.contains("number") ->
                accountNumber = value.filter { it.isDigit() || it == '-' }.ifEmpty { line.filter { it.isDigit() } }
            lower.contains("a/c name") || lower.contains("account name") || lower.contains("acc name") || lower.contains("name") ->
                accountName = value.ifEmpty { line }
        }
    }
    if (accountNumber.isEmpty()) {
        val digitMatch = Regex("""\b\d{9,18}\b""").find(raw)
        if (digitMatch != null) accountNumber = digitMatch.value
    }
    if (bankName.isEmpty()) {
        bankName = BD_BANKS.firstOrNull { raw.contains(it.substringBefore(" "), ignoreCase = true) } ?: "Other Bank"
    }
    return BankAccount(
        id = UUID.randomUUID().toString(),
        bankName = bankName.take(60),
        accountName = accountName.take(60),
        accountNumber = accountNumber.take(32),
        branch = branch.take(60),
        routingNumber = routing.take(20)
    )
}
