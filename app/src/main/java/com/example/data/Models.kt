package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "CLYDE User",
    val email: String = "",
    val photoUrl: String = "",
    val theme: String = "light",
    val palette: String = "monolith",
    val currency: String = "USD",
    val dailyReminderTime: String = "21:00",
    val autoMergeStatements: Boolean = false,
    val statementKeepCount: Long = 50L,
    val qrId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val photoUrl: String = "",
    val outstandingDue: Double = 0.0,
    val totalBilled: Double = 0.0,
    val totalPaid: Double = 0.0,
    val pinned: Boolean = false,
    val deleted: Boolean = false,
    val deletedAt: Long = 0L,
    val accountType: String = "standard", // "standard" | "credit_card"
    val billingDay: Long = 1L,
    val linkedSmsSender: String = "",
    val smsMode: String = "verify", // "auto" | "verify"
    val sortOrder: Long = 0L,
    val lastActivityAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isCreditCard: Boolean get() = accountType == "credit_card"
}

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val type: String = "due", // "due" | "payment"
    val amount: Double = 0.0,
    val description: String = "",
    val tag: String = "General",
    val customIcon: String = "",
    val date: String = "", // YYYY-MM-DD
    val timestampMs: Long = 0L,
    val edited: Boolean = false,
    val editedAt: Long = 0L,
    val auditHistory: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isPayment: Boolean get() = type == "payment"
    val isDue: Boolean get() = type == "due"
}

@Keep
@IgnoreExtraProperties
data class SavingGoal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val targetAmount: Double = 0.0,
    val savedAmount: Double = 0.0,
    val frequency: String = "monthly",
    val installmentAmount: Double = 0.0,
    val notes: String = "",
    val status: String = "active", // "active" | "completed" | "cancelled"
    val goalType: String = "savings", // "savings" | "deposit" | "emi"
    val openEnded: Boolean = false,
    val principalAmount: Double = 0.0,
    val interestRate: Double = 0.0,
    val interestAmount: Double = 0.0,
    val tenureMonths: Long = 0L,
    val linkedCustomerId: String = "",
    val linkedCustomerName: String = "",
    val emiDayOfMonth: Long = 1L,
    val emiAlertTime: String = "09:00",
    val contributions: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reminderType: String = "customer", // "customer" | "emi"
    val customerId: String = "",
    val customerName: String = "",
    val goalId: String = "",
    val goalTitle: String = "",
    val notes: String = "",
    val dueDate: String = "",
    val alertTime: String = "09:00",
    val emiDayOfMonth: Long = 1L,
    val installmentAmount: Double = 0.0,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TagConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val disabledDueTags: List<String> = emptyList(),
    val disabledPaymentTags: List<String> = emptyList(),
    val customTags: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentStashProfile(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val ownerName: String = "",
    val qrId: String = "",
    val mfsAccounts: List<Map<String, Any>> = emptyList(),
    val bankAccounts: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CustomTagDef(
    val id: String,
    val name: String,
    val type: String, // "due" | "payment"
    val colorHex: String,
    val iconKey: String,
    val isDefault: Boolean = false
)

data class MfsAccount(
    val id: String,
    val provider: String, // bKash, Nagad, Rocket, Upay, mCash, gpay, Other
    val number: String,
    val accountType: String, // Personal, Agent, Merchant
    val label: String = ""
)

data class BankAccount(
    val id: String,
    val bankName: String,
    val accountName: String,
    val accountNumber: String,
    val branch: String = "",
    val routingNumber: String = ""
)

data class GoalContribution(
    val id: String,
    val amount: Double, // positive deposit, negative withdrawal
    val date: String,
    val note: String,
    val timestampMs: Long
)

data class AuditSnapshot(
    val amount: Double,
    val type: String,
    val tag: String,
    val description: String,
    val date: String,
    val editedAtMs: Long
)

enum class AppTab { HOME, CUSTOMERS, GOALS, SETTINGS }
enum class SubScreen { NONE, ANALYTICS, REMINDERS, CUSTOMER_DETAIL }
enum class CustomerFilter { ALL, DUE, SETTLED, OVERPAID }
enum class CustomerSort { RECENT, HIGH_BALANCE, LOW_BALANCE, CUSTOM }

data class WeatherState(
    val tempC: Double? = null,
    val condition: String = "Clear",
    val weatherCode: Int = 0,
    val city: String = "Dhaka",
    val latitude: Double = 23.8103,
    val longitude: Double = 90.4125,
    val windKmh: Double = 0.0,
    val humidity: Int = 0,
    val loading: Boolean = false,
    val error: String? = null
)

data class CitySearchResult(
    val name: String,
    val country: String,
    val admin1: String?,
    val latitude: Double,
    val longitude: Double
)

data class AppPreferences(
    val darkMode: Boolean = false,
    val paletteKey: String = "monolith", // monolith, obsidian, oled, espresso, forest, midnight
    val themeIntensity: Float = 0.85f,
    val fontPairing: String = "outfit", // outfit (default) | bricolage
    val language: String = "en", // en | bn
    val numberLocale: String = "en-US", // en-IN, en-US, en-GB, de-DE
    val dateFormat: String = "dd-MM-yyyy", // dd-MM-yyyy | MM-dd-yyyy | yyyy-MM-dd
    val use24Hour: Boolean = false,
    val currencyCode: String = "USD", // USD, EUR, GBP, JPY, CAD, AUD, INR, BDT
    val transparentPopups: Boolean = false,
    val showUpcomingReminders: Boolean = true,
    val showTagChart: Boolean = true,
    val soundEnabled: Boolean = true,
    val soundProfile: String = "studio", // studio, soft, mechanical, glass
    val hapticsEnabled: Boolean = true,
    val hapticIntensity: Float = 0.7f,
    val swipeGestures: Boolean = true,
    val reducedMotion: Boolean = false,
    val customKeypad: Boolean = true,
    val autoMergeStatements: Boolean = false,
    val statementKeepCount: Int = 50,
    val dailyReminderTime: String = "21:00",
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 21,
    val dailyReminderMinute: Int = 0,
    val biometricEnabled: Boolean = false,
    val dashboardOrder: String = "daily_pulse,insights,tag_intelligence,priority_receivables,today"
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
