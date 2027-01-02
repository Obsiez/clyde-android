package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.LocalPharmacy
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wifi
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
    "receipt", "store", "grocery", "food", "restaurant", "cafe", "bakery",
    "shopping", "checkroom", "bolt", "water", "wifi", "home", "cleaning",
    "laundry", "commute", "car", "bike", "fuel", "shipping", "flight", "hotel",
    "phone", "laptop", "computer", "headphones", "health", "pharmacy", "fitness",
    "school", "book", "build", "handyman", "movie", "music", "gaming", "pets",
    "baby", "favorite", "gift", "subscriptions", "payments", "smartphone",
    "bank", "card", "wallet", "savings", "money", "dollar", "trending", "work",
    "briefcase", "sync", "sparkle"
)

fun tagIconVector(key: String): ImageVector = when (key) {
    "store" -> Icons.Rounded.Storefront
    "grocery" -> Icons.Rounded.LocalGroceryStore
    "food" -> Icons.Rounded.Fastfood
    "restaurant" -> Icons.Rounded.Restaurant
    "cafe" -> Icons.Rounded.LocalCafe
    "bakery" -> Icons.Rounded.BakeryDining
    "shopping" -> Icons.Rounded.ShoppingBag
    "checkroom" -> Icons.Rounded.Checkroom
    "bolt" -> Icons.Rounded.Bolt
    "water" -> Icons.Rounded.WaterDrop
    "wifi" -> Icons.Rounded.Wifi
    "home" -> Icons.Rounded.Home
    "cleaning" -> Icons.Rounded.CleaningServices
    "laundry" -> Icons.Rounded.LocalLaundryService
    "commute" -> Icons.Rounded.Commute
    "car" -> Icons.Rounded.DirectionsCar
    "bike" -> Icons.Rounded.DirectionsBike
    "fuel" -> Icons.Rounded.LocalGasStation
    "shipping" -> Icons.Rounded.LocalShipping
    "flight" -> Icons.Rounded.Flight
    "hotel" -> Icons.Rounded.Hotel
    "phone" -> Icons.Rounded.PhoneAndroid
    "laptop" -> Icons.Rounded.Laptop
    "computer" -> Icons.Rounded.Computer
    "headphones" -> Icons.Rounded.Headphones
    "health" -> Icons.Rounded.LocalHospital
    "pharmacy" -> Icons.Rounded.LocalPharmacy
    "fitness" -> Icons.Rounded.FitnessCenter
    "school" -> Icons.Rounded.School
    "book" -> Icons.Rounded.Book
    "build" -> Icons.Rounded.Build
    "handyman" -> Icons.Rounded.Handyman
    "movie" -> Icons.Rounded.Movie
    "music" -> Icons.Rounded.MusicNote
    "gaming" -> Icons.Rounded.SportsEsports
    "pets" -> Icons.Rounded.Pets
    "baby" -> Icons.Rounded.ChildCare
    "favorite" -> Icons.Rounded.Favorite
    "gift" -> Icons.Rounded.CardGiftcard
    "subscriptions" -> Icons.Rounded.Subscriptions
    "payments" -> Icons.Rounded.Payments
    "smartphone" -> Icons.Rounded.Smartphone
    "bank" -> Icons.Rounded.AccountBalance
    "card" -> Icons.Rounded.CreditCard
    "wallet" -> Icons.Rounded.AccountBalanceWallet
    "savings" -> Icons.Rounded.Savings
    "money" -> Icons.Rounded.MonetizationOn
    "dollar" -> Icons.Rounded.AttachMoney
    "trending" -> Icons.Rounded.TrendingUp
    "work" -> Icons.Rounded.Work
    "briefcase" -> Icons.Rounded.BusinessCenter
    "sync" -> Icons.Rounded.SyncAlt
    "sparkle" -> Icons.Rounded.AutoAwesome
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
    MfsPreset("Tap", "#00AEEF", 11),
    MfsPreset("mCash", "#00A651", 11),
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
        val colonIdx = line.indexOf(':')
        val label = if (colonIdx > 0) line.substring(0, colonIdx).trim().lowercase() else ""
        val value = if (colonIdx > 0) line.substring(colonIdx + 1).trim() else ""
        val lower = line.lowercase()

        when {
            label.contains("swift") || label.contains("branch district") || label == "district" -> Unit
            label.contains("bank name") || label == "bank" -> {
                if (value.isNotEmpty()) bankName = value
            }
            label.contains("routing") -> {
                routing = value.filter { it.isDigit() }
            }
            label.contains("branch name") || label == "branch" -> {
                if (value.isNotEmpty()) branch = value
            }
            label.contains("account number") || label.contains("account no") || label.contains("a/c no") || label.contains("acc no") || label == "a/c" || label == "number" -> {
                accountNumber = value.filter { it.isDigit() || it == '-' }
            }
            label.contains("account name") || label.contains("a/c name") || label.contains("acc name") || label == "name" -> {
                if (value.isNotEmpty()) accountName = value
            }
            colonIdx < 0 -> {
                val fallbackVal = line.substringAfter("-", "").trim()
                when {
                    lower.contains("swift") || lower.contains("branch district") -> Unit
                    routing.isEmpty() && lower.contains("routing") ->
                        routing = fallbackVal.filter { it.isDigit() }.ifEmpty { line.filter { it.isDigit() } }
                    branch.isEmpty() && lower.contains("branch") ->
                        branch = fallbackVal.ifEmpty { line }
                    accountNumber.isEmpty() && (lower.contains("account number") || lower.contains("account no") || lower.contains("a/c no") || lower.contains("acc no")) ->
                        accountNumber = fallbackVal.filter { it.isDigit() || it == '-' }.ifEmpty { line.filter { it.isDigit() } }
                    accountName.isEmpty() && (lower.contains("account name") || lower.contains("a/c name") || lower.contains("acc name")) ->
                        accountName = fallbackVal.ifEmpty { line }
                    bankName.isEmpty() && lower.contains("bank") && !lower.contains("account") ->
                        bankName = fallbackVal.ifEmpty { line }
                }
            }
        }
    }
    if (accountNumber.isEmpty()) {
        val digitMatch = Regex("""\b\d{9,18}\b""").find(raw)
        if (digitMatch != null) accountNumber = digitMatch.value
    }
    if (bankName.isEmpty()) {
        bankName = BD_BANKS.firstOrNull { raw.contains(it.substringBefore(" "), ignoreCase = true) } ?: ""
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
