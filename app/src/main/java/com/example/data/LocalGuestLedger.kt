package com.example.data

import com.example.util.lastNMonthKeys
import com.example.util.shiftIsoDate
import com.example.util.todayIsoDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Temporary in-memory local ledger store for Guest Testing Mode.
 * Never touches Firebase Auth or Firestore.
 */
class LocalGuestLedger {
    private val today = todayIsoDate()
    private val months = lastNMonthKeys(6)
    private val nowMs = System.currentTimeMillis()

    private val _userSettings = MutableStateFlow<UserSettings?>(
        UserSettings(
            userId = "local_guest",
            displayName = "Guest Tester",
            email = "Local Guest Mode (Testing)",
            theme = "light",
            palette = "monolith",
            currency = "USD",
            qrId = "CLYDE-GUEST"
        )
    )
    val userSettings: StateFlow<UserSettings?> = _userSettings.asStateFlow()

    private val initialCustomers = listOf(
        Customer(
            id = "guest_c1", userId = "local_guest", name = "Rahim Traders",
            phone = "01711223344", outstandingDue = 4250.0, totalBilled = 12800.0,
            totalPaid = 8550.0, pinned = true, accountType = "standard",
            sortOrder = 1L, lastActivityAt = nowMs - 3_600_000L
        ),
        Customer(
            id = "guest_c2", userId = "local_guest", name = "City Bank Amex",
            phone = "01819001122", outstandingDue = 1840.50, totalBilled = 5340.50,
            totalPaid = 3500.0, pinned = true, accountType = "credit_card",
            billingDay = 15L, linkedSmsSender = "CITYBANK", sortOrder = 2L,
            lastActivityAt = nowMs - 7_200_000L
        ),
        Customer(
            id = "guest_c3", userId = "local_guest", name = "Nadia Rahman",
            phone = "01911556677", outstandingDue = 0.0, totalBilled = 3200.0,
            totalPaid = 3200.0, accountType = "standard", sortOrder = 3L,
            lastActivityAt = nowMs - 86_400_000L
        ),
        Customer(
            id = "guest_c4", userId = "local_guest", name = "Karim Enterprise",
            phone = "01612334455", outstandingDue = 1250.0, totalBilled = 4900.0,
            totalPaid = 3650.0, accountType = "standard", sortOrder = 4L,
            lastActivityAt = nowMs - 172_800_000L
        )
    )

    private val _customers = MutableStateFlow(initialCustomers)
    val customers: StateFlow<List<Customer>> = _customers.asStateFlow()

    private val initialTxs = listOf(
        LedgerTransaction(
            id = "gtx_1", userId = "local_guest", customerId = "guest_c1",
            customerName = "Rahim Traders", type = "payment", amount = 1500.0,
            description = "Cash settlement", tag = "Cash", customIcon = "payments",
            date = today, timestampMs = nowMs - 1_800_000L
        ),
        LedgerTransaction(
            id = "gtx_2", userId = "local_guest", customerId = "guest_c2",
            customerName = "City Bank Amex", type = "due", amount = 640.50,
            description = "Weekly groceries", tag = "Grocery", customIcon = "grocery",
            date = today, timestampMs = nowMs - 3_600_000L
        ),
        LedgerTransaction(
            id = "gtx_3", userId = "local_guest", customerId = "guest_c1",
            customerName = "Rahim Traders", type = "due", amount = 2250.0,
            description = "Inventory restock", tag = "Goods", customIcon = "store",
            date = shiftIsoDate(today, -1), timestampMs = nowMs - 86_400_000L
        ),
        LedgerTransaction(
            id = "gtx_4", userId = "local_guest", customerId = "guest_c4",
            customerName = "Karim Enterprise", type = "due", amount = 1250.0,
            description = "Utility bill advance", tag = "Bills", customIcon = "bolt",
            date = shiftIsoDate(today, -3), timestampMs = nowMs - 259_200_000L
        ),
        LedgerTransaction(
            id = "gtx_5", userId = "local_guest", customerId = "guest_c3",
            customerName = "Nadia Rahman", type = "payment", amount = 1200.0,
            description = "bKash transfer", tag = "MFS / Wallet", customIcon = "smartphone",
            date = "${months[4]}-14", timestampMs = nowMs - 2_600_000_000L
        ),
        LedgerTransaction(
            id = "gtx_6", userId = "local_guest", customerId = "guest_c1",
            customerName = "Rahim Traders", type = "due", amount = 3400.0,
            description = "Wholesale order", tag = "Goods", customIcon = "store",
            date = "${months[4]}-10", timestampMs = nowMs - 2_900_000_000L
        ),
        LedgerTransaction(
            id = "gtx_7", userId = "local_guest", customerId = "guest_c2",
            customerName = "City Bank Amex", type = "due", amount = 1800.0,
            description = "Flight & hotel", tag = "Transport", customIcon = "commute",
            date = "${months[3]}-18", timestampMs = nowMs - 5_100_000_000L
        ),
        LedgerTransaction(
            id = "gtx_8", userId = "local_guest", customerId = "guest_c2",
            customerName = "City Bank Amex", type = "payment", amount = 2200.0,
            description = "Statement paid", tag = "Card", customIcon = "card",
            date = "${months[3]}-22", timestampMs = nowMs - 4_800_000_000L
        ),
        LedgerTransaction(
            id = "gtx_9", userId = "local_guest", customerId = "guest_c4",
            customerName = "Karim Enterprise", type = "due", amount = 2100.0,
            description = "Equipment service", tag = "Service", customIcon = "build",
            date = "${months[2]}-11", timestampMs = nowMs - 7_700_000_000L
        ),
        LedgerTransaction(
            id = "gtx_10", userId = "local_guest", customerId = "guest_c4",
            customerName = "Karim Enterprise", type = "payment", amount = 2400.0,
            description = "Bank transfer", tag = "Bank Transfer", customIcon = "bank",
            date = "${months[2]}-15", timestampMs = nowMs - 7_400_000_000L
        ),
        LedgerTransaction(
            id = "gtx_11", userId = "local_guest", customerId = "guest_c1",
            customerName = "Rahim Traders", type = "payment", amount = 2800.0,
            description = "Partial clear", tag = "Cash", customIcon = "payments",
            date = "${months[1]}-20", timestampMs = nowMs - 10_200_000_000L
        ),
        LedgerTransaction(
            id = "gtx_12", userId = "local_guest", customerId = "guest_c1",
            customerName = "Rahim Traders", type = "due", amount = 2600.0,
            description = "Monthly supply", tag = "Goods", customIcon = "store",
            date = "${months[0]}-12", timestampMs = nowMs - 12_900_000_000L
        )
    )

    private val _transactions = MutableStateFlow(initialTxs)
    val transactions: StateFlow<List<LedgerTransaction>> = _transactions.asStateFlow()

    private val _archived = MutableStateFlow<List<LedgerTransaction>>(emptyList())
    val archived: StateFlow<List<LedgerTransaction>> = _archived.asStateFlow()

    private val _goals = MutableStateFlow(
        listOf(
            SavingGoal(
                id = "gg_1", userId = "local_guest", title = "Emergency Reserve",
                targetAmount = 10000.0, savedAmount = 6400.0, frequency = "monthly",
                installmentAmount = 800.0, status = "active", goalType = "savings",
                contributions = listOf(
                    mapOf("id" to "gc_1", "amount" to 4000.0, "date" to shiftIsoDate(today, -30), "note" to "Opening balance", "timestampMs" to nowMs - 2_592_000_000L),
                    mapOf("id" to "gc_2", "amount" to 2400.0, "date" to today, "note" to "Monthly reserve", "timestampMs" to nowMs - 3_600_000L)
                )
            ),
            SavingGoal(
                id = "gg_2", userId = "local_guest", title = "Laptop EMI",
                targetAmount = 2180.0, savedAmount = 908.33, frequency = "monthly",
                installmentAmount = 181.67, status = "active", goalType = "emi",
                principalAmount = 2000.0, interestRate = 9.0, interestAmount = 180.0,
                tenureMonths = 12L, emiDayOfMonth = 5L, linkedCustomerName = "City Bank Amex"
            )
        )
    )
    val goals: StateFlow<List<SavingGoal>> = _goals.asStateFlow()

    private val _reminders = MutableStateFlow(
        listOf(
            ReminderItem(
                id = "gr_1", userId = "local_guest", reminderType = "customer",
                customerId = "guest_c1", customerName = "Rahim Traders",
                notes = "Follow up on pending balance", dueDate = today, alertTime = "18:00", active = true
            ),
            ReminderItem(
                id = "gr_2", userId = "local_guest", reminderType = "emi",
                goalId = "gg_2", goalTitle = "Laptop EMI", notes = "Monthly installment due",
                emiDayOfMonth = 5L, installmentAmount = 181.67, active = true
            )
        )
    )
    val reminders: StateFlow<List<ReminderItem>> = _reminders.asStateFlow()

    private val _tagConfig = MutableStateFlow<TagConfig?>(null)
    val tagConfig: StateFlow<TagConfig?> = _tagConfig.asStateFlow()

    private val _paymentStash = MutableStateFlow<PaymentStashProfile?>(
        PaymentStashProfile(
            ownerUid = "local_guest",
            ownerName = "Guest Tester",
            qrId = "CLYDE-GUEST",
            mfsAccounts = listOf(
                mapOf("id" to "gm_1", "provider" to "bKash", "number" to "01711223344", "accountType" to "Personal", "label" to ""),
                mapOf("id" to "gm_2", "provider" to "Nagad", "number" to "01819001122", "accountType" to "Personal", "label" to "")
            ),
            bankAccounts = listOf(
                mapOf("id" to "gb_1", "bankName" to "City Bank", "accountName" to "Guest Tester", "accountNumber" to "2301984756001", "branch" to "Gulshan", "routingNumber" to "225261728")
            )
        )
    )
    val paymentStash: StateFlow<PaymentStashProfile?> = _paymentStash.asStateFlow()

    fun updateDisplayName(name: String) {
        _userSettings.value = _userSettings.value?.copy(displayName = name.trim().take(80))
    }

    fun addCustomer(name: String, phone: String, photoUrl: String, accountType: String, billingDay: Long, linkedSmsSender: String, smsMode: String = "verify"): String {
        val id = "guest_c_${UUID.randomUUID().toString().take(6)}"
        val now = System.currentTimeMillis()
        _customers.value = _customers.value + Customer(
            id = id, userId = "local_guest", name = name.trim(), phone = phone.trim(),
            photoUrl = photoUrl, accountType = accountType, billingDay = billingDay,
            linkedSmsSender = linkedSmsSender, smsMode = smsMode, sortOrder = now, lastActivityAt = now
        )
        return id
    }

    fun updateCustomer(id: String, updates: Map<String, Any>) {
        _customers.value = _customers.value.map { c ->
            if (c.id != id) c else c.copy(
                name = updates["name"] as? String ?: c.name,
                phone = updates["phone"] as? String ?: c.phone,
                photoUrl = if (updates.containsKey("photoUrl")) (updates["photoUrl"] as? String ?: "") else c.photoUrl,
                pinned = updates["pinned"] as? Boolean ?: c.pinned,
                deleted = updates["deleted"] as? Boolean ?: c.deleted,
                deletedAt = (updates["deletedAt"] as? Number)?.toLong() ?: c.deletedAt,
                billingDay = (updates["billingDay"] as? Number)?.toLong() ?: c.billingDay,
                linkedSmsSender = updates["linkedSmsSender"] as? String ?: c.linkedSmsSender,
                smsMode = updates["smsMode"] as? String ?: c.smsMode
            )
        }
    }

    fun deleteCustomerPermanently(id: String) {
        _customers.value = _customers.value.filterNot { it.id == id }
    }

    fun addTransaction(customer: Customer, type: String, amount: Double, description: String, tag: String, customIcon: String, date: String) {
        val now = System.currentTimeMillis()
        val tx = LedgerTransaction(
            id = "gtx_${UUID.randomUUID().toString().take(8)}",
            userId = "local_guest", customerId = customer.id, customerName = customer.name,
            type = type, amount = amount, description = description, tag = tag,
            customIcon = customIcon, date = date, timestampMs = now
        )
        _transactions.value = listOf(tx) + _transactions.value
        val deltaDue = if (type == "due") amount else -amount
        _customers.value = _customers.value.map {
            if (it.id != customer.id) it else it.copy(
                outstandingDue = it.outstandingDue + deltaDue,
                totalBilled = it.totalBilled + (if (type == "due") amount else 0.0),
                totalPaid = it.totalPaid + (if (type == "payment") amount else 0.0),
                lastActivityAt = now
            )
        }
    }

    fun editTransaction(oldTx: LedgerTransaction, newType: String, newAmount: Double, newDesc: String, newTag: String, newDate: String, newTimestampMs: Long = oldTx.timestampMs) {
        val now = System.currentTimeMillis()
        val snap = mapOf("amount" to oldTx.amount, "type" to oldTx.type, "tag" to oldTx.tag, "description" to oldTx.description, "date" to oldTx.date, "editedAtMs" to now)
        _transactions.value = _transactions.value.map {
            if (it.id != oldTx.id) it else it.copy(
                type = newType, amount = newAmount, description = newDesc, tag = newTag, date = newDate,
                timestampMs = newTimestampMs,
                edited = true, editedAt = now, auditHistory = it.auditHistory + snap
            )
        }
        val oldEffect = if (oldTx.type == "due") oldTx.amount else -oldTx.amount
        val newEffect = if (newType == "due") newAmount else -newAmount
        _customers.value = _customers.value.map {
            if (it.id != oldTx.customerId) it else it.copy(
                outstandingDue = it.outstandingDue + (newEffect - oldEffect),
                totalBilled = it.totalBilled + (if (newType == "due") newAmount else 0.0) - (if (oldTx.type == "due") oldTx.amount else 0.0),
                totalPaid = it.totalPaid + (if (newType == "payment") newAmount else 0.0) - (if (oldTx.type == "payment") oldTx.amount else 0.0)
            )
        }
    }

    fun deleteTransaction(tx: LedgerTransaction) {
        _transactions.value = _transactions.value.filterNot { it.id == tx.id }
        val reverseDue = if (tx.type == "due") -tx.amount else tx.amount
        _customers.value = _customers.value.map {
            if (it.id != tx.customerId) it else it.copy(
                outstandingDue = it.outstandingDue + reverseDue,
                totalBilled = it.totalBilled - (if (tx.type == "due") tx.amount else 0.0),
                totalPaid = it.totalPaid - (if (tx.type == "payment") tx.amount else 0.0)
            )
        }
    }

    fun restoreTransaction(tx: LedgerTransaction) {
        if (_transactions.value.any { it.id == tx.id }) return
        _transactions.value = (listOf(tx) + _transactions.value).sortedByDescending { it.timestampMs }
        val deltaDue = if (tx.type == "due") tx.amount else -tx.amount
        _customers.value = _customers.value.map {
            if (it.id != tx.customerId) it else it.copy(
                outstandingDue = it.outstandingDue + deltaDue,
                totalBilled = it.totalBilled + (if (tx.type == "due") tx.amount else 0.0),
                totalPaid = it.totalPaid + (if (tx.type == "payment") tx.amount else 0.0)
            )
        }
    }

    fun archiveOld(customerTxs: List<LedgerTransaction>, keepCount: Int): Int {
        val sorted = customerTxs.sortedByDescending { it.timestampMs }
        if (sorted.size <= keepCount) return 0
        val toArchive = sorted.drop(keepCount)
        val ids = toArchive.map { it.id }.toSet()
        _transactions.value = _transactions.value.filterNot { ids.contains(it.id) }
        _archived.value = toArchive + _archived.value
        return toArchive.size
    }

    fun createGoal(
        title: String, goalType: String, targetAmount: Double, openEnded: Boolean,
        frequency: String, installmentAmount: Double, principalAmount: Double,
        interestRate: Double, tenureMonths: Long, linkedCustomerId: String,
        linkedCustomerName: String, notes: String
    ) {
        val interest = if (goalType == "emi" && principalAmount > 0) principalAmount * (interestRate / 100.0) * (tenureMonths / 12.0) else 0.0
        val target = if (goalType == "emi" && targetAmount <= 0) principalAmount + interest else targetAmount
        _goals.value = _goals.value + SavingGoal(
            id = "gg_${UUID.randomUUID().toString().take(6)}", userId = "local_guest",
            title = title, goalType = goalType, targetAmount = target, openEnded = openEnded,
            frequency = frequency, installmentAmount = installmentAmount, principalAmount = principalAmount,
            interestRate = interestRate, interestAmount = interest, tenureMonths = tenureMonths,
            linkedCustomerId = linkedCustomerId, linkedCustomerName = linkedCustomerName, notes = notes
        )
    }

    @Suppress("UNCHECKED_CAST")
    fun updateGoal(goalId: String, updates: Map<String, Any>) {
        _goals.value = _goals.value.map { g ->
            if (g.id != goalId) g else g.copy(
                status = updates["status"] as? String ?: g.status,
                savedAmount = (updates["savedAmount"] as? Number)?.toDouble() ?: g.savedAmount,
                contributions = (updates["contributions"] as? List<Map<String, Any>>) ?: g.contributions
            )
        }
    }

    fun deleteGoal(goalId: String) {
        _goals.value = _goals.value.filterNot { it.id == goalId }
    }

    fun restoreGoal(goal: SavingGoal) {
        if (_goals.value.any { it.id == goal.id }) return
        _goals.value = _goals.value + goal
    }

    fun addReminder(
        reminderType: String, customerId: String, customerName: String, goalId: String,
        goalTitle: String, notes: String, dueDate: String, alertTime: String,
        emiDayOfMonth: Long, installmentAmount: Double
    ) {
        _reminders.value = _reminders.value + ReminderItem(
            id = "gr_${UUID.randomUUID().toString().take(6)}", userId = "local_guest",
            reminderType = reminderType, customerId = customerId, customerName = customerName,
            goalId = goalId, goalTitle = goalTitle, notes = notes, dueDate = dueDate,
            alertTime = alertTime, emiDayOfMonth = emiDayOfMonth, installmentAmount = installmentAmount
        )
    }

    fun toggleReminder(id: String, active: Boolean) {
        _reminders.value = _reminders.value.map { if (it.id == id) it.copy(active = active) else it }
    }

    fun deleteReminder(id: String) {
        _reminders.value = _reminders.value.filterNot { it.id == id }
    }

    fun restoreReminder(item: ReminderItem) {
        if (_reminders.value.any { it.id == item.id }) return
        _reminders.value = _reminders.value + item
    }

    fun saveTags(disabledDue: List<String>, disabledPay: List<String>, customTags: List<CustomTagDef>) {
        _tagConfig.value = TagConfig(
            userId = "local_guest",
            disabledDueTags = disabledDue,
            disabledPaymentTags = disabledPay,
            customTags = customTags.map {
                mapOf("id" to it.id, "name" to it.name, "type" to it.type, "colorHex" to it.colorHex, "iconKey" to it.iconKey)
            }
        )
    }

    fun savePaymentStash(mfs: List<MfsAccount>, banks: List<BankAccount>) {
        _paymentStash.value = _paymentStash.value?.copy(
            mfsAccounts = mfs.map { mapOf("id" to it.id, "provider" to it.provider, "number" to it.number, "accountType" to it.accountType, "label" to it.label) },
            bankAccounts = banks.map { mapOf("id" to it.id, "bankName" to it.bankName, "accountName" to it.accountName, "accountNumber" to it.accountNumber, "branch" to it.branch, "routingNumber" to it.routingNumber) }
        )
    }

    fun resetAll() {
        _customers.value = emptyList()
        _transactions.value = emptyList()
        _archived.value = emptyList()
        _goals.value = emptyList()
        _reminders.value = emptyList()
    }
}
