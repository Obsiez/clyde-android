package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.util.*
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class ToastEvent(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

class LedgerViewModel(
    private val repo: LedgerRepository?,
    private val prefsStore: PreferencesStore,
    val currentUserId: String,
    private val authDisplayName: String,
    private val authEmail: String,
    private val authPhotoUrl: String,
    val isGuestMode: Boolean = false
) : ViewModel() {

    private val guestStore: LocalGuestLedger? = if (isGuestMode) LocalGuestLedger() else null

    val preferences: StateFlow<AppPreferences> = prefsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), AppPreferences())

    private fun <T> Flow<T>.toSafeUiState(initial: UiState<T>): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).message ?: "Sync error"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val userSettings: StateFlow<UserSettings?> =
        guestStore?.userSettings
            ?: repo!!.observeUserSettings(currentUserId)
                .catch { e -> if (e is CancellationException) throw e }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val customersState: StateFlow<UiState<List<Customer>>> =
        guestStore?.customers?.map<List<Customer>, UiState<List<Customer>>> { UiState.Success(it) }
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(guestStore.customers.value))
            ?: repo!!.observeCustomers(currentUserId).toSafeUiState(UiState.Loading)

    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        guestStore?.transactions?.map<List<LedgerTransaction>, UiState<List<LedgerTransaction>>> { UiState.Success(it) }
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(guestStore.transactions.value))
            ?: repo!!.observeTransactions(currentUserId).toSafeUiState(UiState.Loading)

    val archivedState: StateFlow<List<LedgerTransaction>> =
        guestStore?.archived
            ?: repo!!.observeArchivedTransactions(currentUserId)
                .catch { e -> if (e is CancellationException) throw e }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val goalsState: StateFlow<UiState<List<SavingGoal>>> =
        guestStore?.goals?.map<List<SavingGoal>, UiState<List<SavingGoal>>> { UiState.Success(it) }
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(guestStore.goals.value))
            ?: repo!!.observeGoals(currentUserId).toSafeUiState(UiState.Loading)

    val remindersState: StateFlow<UiState<List<ReminderItem>>> =
        guestStore?.reminders?.map<List<ReminderItem>, UiState<List<ReminderItem>>> { UiState.Success(it) }
            ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(guestStore.reminders.value))
            ?: repo!!.observeReminders(currentUserId).toSafeUiState(UiState.Loading)

    val tagConfig: StateFlow<TagConfig?> =
        guestStore?.tagConfig
            ?: repo!!.observeTagConfig(currentUserId)
                .catch { e -> if (e is CancellationException) throw e }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val paymentStash: StateFlow<PaymentStashProfile?> =
        guestStore?.paymentStash
            ?: repo!!.observePaymentStash(currentUserId)
                .catch { e -> if (e is CancellationException) throw e }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val _weather = MutableStateFlow(WeatherState(loading = true))
    val weather: StateFlow<WeatherState> = _weather.asStateFlow()

    private val _cityResults = MutableStateFlow<List<CitySearchResult>>(emptyList())
    val cityResults: StateFlow<List<CitySearchResult>> = _cityResults.asStateFlow()

    private val _selectedDate = MutableStateFlow(todayIsoDate())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _toast = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 6)
    val toast: SharedFlow<ToastEvent> = _toast.asSharedFlow()

    private val _lookedUpStash = MutableStateFlow<PaymentStashProfile?>(null)
    val lookedUpStash: StateFlow<PaymentStashProfile?> = _lookedUpStash.asStateFlow()

    init {
        if (isGuestMode) {
            emitToast("Guest Mode active (local testing only)")
        } else {
            viewModelScope.launch {
                repo?.ensureUserProfile(authDisplayName, authEmail, authPhotoUrl)
            }
        }
        viewModelScope.launch {
            val (city, lat, lon) = prefsStore.savedLocation.first()
            refreshWeather(lat, lon, city)
        }
    }

    fun emitToast(msg: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        _toast.tryEmit(ToastEvent(msg, actionLabel, onAction))
    }

    fun setSelectedDate(date: String) {
        _selectedDate.value = date
    }

    fun updatePrefs(transform: (AppPreferences) -> AppPreferences) {
        viewModelScope.launch { prefsStore.update(transform) }
    }

    fun refreshWeather(lat: Double, lon: Double, city: String) {
        viewModelScope.launch {
            _weather.value = _weather.value.copy(loading = true, city = city)
            prefsStore.saveLocation(city, lat, lon)
            _weather.value = WeatherService.fetchCurrentWeather(lat, lon, city)
        }
    }

    fun searchCities(query: String) {
        viewModelScope.launch { _cityResults.value = WeatherService.searchCity(query) }
    }

    fun updateDisplayName(name: String) {
        if (name.isBlank()) return
        if (guestStore != null) {
            guestStore.updateDisplayName(name)
            emitToast("Display name updated (local)")
            return
        }
        viewModelScope.launch {
            repo?.updateUserDisplayName(name)
                ?.onSuccess { emitToast("Display name updated") }
                ?.onFailure { emitToast("Could not update name") }
        }
    }

    // --- Customers ---

    fun addCustomer(
        name: String, phone: String, photoUrl: String, accountType: String,
        billingDay: Long, linkedSmsSender: String, onCreated: ((String) -> Unit)? = null
    ) {
        if (guestStore != null) {
            val id = guestStore.addCustomer(name, phone, photoUrl, accountType, billingDay, linkedSmsSender)
            emitToast("Account added (local)")
            onCreated?.invoke(id)
            return
        }
        viewModelScope.launch {
            repo?.addCustomer(name, phone, photoUrl, accountType, billingDay, linkedSmsSender)
                ?.onSuccess { id -> emitToast("Account added"); onCreated?.invoke(id) }
                ?.onFailure { emitToast(it.message ?: "Failed to add account") }
        }
    }

    fun updateCustomerInfo(customerId: String, updates: Map<String, Any>) {
        if (guestStore != null) {
            guestStore.updateCustomer(customerId, updates)
            emitToast("Account updated (local)")
            return
        }
        viewModelScope.launch {
            repo?.updateCustomer(customerId, updates)
                ?.onSuccess { emitToast("Account updated") }
                ?.onFailure { emitToast("Update failed") }
        }
    }

    fun togglePinCustomer(customer: Customer) {
        if (guestStore != null) {
            guestStore.updateCustomer(customer.id, mapOf("pinned" to !customer.pinned))
            emitToast(if (customer.pinned) "Unpinned" else "Pinned to top")
            return
        }
        viewModelScope.launch {
            repo?.updateCustomer(customer.id, mapOf("pinned" to !customer.pinned))
                ?.onSuccess { emitToast(if (customer.pinned) "Unpinned" else "Pinned to top") }
        }
    }

    fun softDeleteCustomer(customer: Customer) {
        if (guestStore != null) {
            guestStore.updateCustomer(customer.id, mapOf("deleted" to true, "deletedAt" to System.currentTimeMillis()))
            emitToast("${customer.name} moved to Trash", "Undo") { restoreCustomer(customer) }
            return
        }
        viewModelScope.launch {
            repo?.updateCustomer(customer.id, mapOf("deleted" to true, "deletedAt" to System.currentTimeMillis()))
                ?.onSuccess { emitToast("${customer.name} moved to Trash", "Undo") { restoreCustomer(customer) } }
        }
    }

    fun restoreCustomer(customer: Customer) {
        if (guestStore != null) {
            guestStore.updateCustomer(customer.id, mapOf("deleted" to false, "deletedAt" to 0L))
            emitToast("${customer.name} restored")
            return
        }
        viewModelScope.launch {
            repo?.updateCustomer(customer.id, mapOf("deleted" to false, "deletedAt" to 0L))
                ?.onSuccess { emitToast("${customer.name} restored") }
        }
    }

    fun deleteCustomerPermanently(customerId: String) {
        if (guestStore != null) {
            guestStore.deleteCustomerPermanently(customerId)
            emitToast("Deleted permanently")
            return
        }
        viewModelScope.launch {
            repo?.deleteCustomerPermanently(customerId)?.onSuccess { emitToast("Deleted permanently") }
        }
    }

    fun emptyTrash(deletedCustomers: List<Customer>) {
        if (guestStore != null) {
            deletedCustomers.forEach { guestStore.deleteCustomerPermanently(it.id) }
            emitToast("Trash emptied")
            return
        }
        viewModelScope.launch {
            deletedCustomers.forEach { repo?.deleteCustomerPermanently(it.id) }
            emitToast("Trash emptied")
        }
    }

    // --- Transactions ---

    fun addTransaction(
        customer: Customer, type: String, amount: Double, description: String,
        tag: String, customIcon: String, date: String, onSuccess: (() -> Unit)? = null
    ) {
        if (guestStore != null) {
            guestStore.addTransaction(customer, type, amount, description, tag, customIcon, date)
            emitToast(if (type == "payment") "Payment recorded (local)" else "Due recorded (local)")
            onSuccess?.invoke()
            return
        }
        viewModelScope.launch {
            repo?.addTransaction(customer, type, amount, description, tag, customIcon, date)
                ?.onSuccess {
                    emitToast(if (type == "payment") "Payment recorded" else "Due recorded")
                    onSuccess?.invoke()
                }
                ?.onFailure { emitToast(it.message ?: "Failed to save entry") }
        }
    }

    fun editTransaction(
        oldTx: LedgerTransaction, newType: String, newAmount: Double,
        newDescription: String, newTag: String, newDate: String
    ) {
        if (guestStore != null) {
            guestStore.editTransaction(oldTx, newType, newAmount, newDescription, newTag, newDate)
            emitToast("Entry updated (audit saved)")
            return
        }
        viewModelScope.launch {
            repo?.editTransaction(oldTx, newType, newAmount, newDescription, newTag, newDate)
                ?.onSuccess { emitToast("Entry updated (audit saved)") }
                ?.onFailure { emitToast("Could not update entry") }
        }
    }

    fun deleteTransaction(tx: LedgerTransaction) {
        if (guestStore != null) {
            guestStore.deleteTransaction(tx)
            emitToast("Entry deleted", "Undo") { restoreTransaction(tx) }
            return
        }
        viewModelScope.launch {
            repo?.deleteTransaction(tx)
                ?.onSuccess { emitToast("Entry deleted", "Undo") { restoreTransaction(tx) } }
                ?.onFailure { emitToast("Delete failed") }
        }
    }

    fun restoreTransaction(tx: LedgerTransaction) {
        if (guestStore != null) {
            guestStore.restoreTransaction(tx)
            emitToast("Entry restored")
            return
        }
        viewModelScope.launch {
            repo?.restoreTransaction(tx)?.onSuccess { emitToast("Entry restored") }
        }
    }

    fun mergeCustomerStatements(customerTxs: List<LedgerTransaction>, keepCount: Int) {
        if (guestStore != null) {
            val count = guestStore.archiveOld(customerTxs, keepCount)
            emitToast(if (count > 0) "Archived $count old entries" else "Nothing to archive yet")
            return
        }
        val sorted = customerTxs.sortedByDescending { it.timestampMs }
        if (sorted.size <= keepCount) { emitToast("Nothing to archive yet"); return }
        viewModelScope.launch {
            repo?.archiveOldTransactions(sorted.drop(keepCount))
                ?.onSuccess { emitToast("Archived $it old entries") }
                ?.onFailure { emitToast("Archive failed") }
        }
    }

    // --- Goals & EMI ---

    fun createGoal(
        title: String, goalType: String, targetAmount: Double, openEnded: Boolean,
        frequency: String, installmentAmount: Double, principalAmount: Double,
        interestRate: Double, tenureMonths: Long, linkedCustomerId: String,
        linkedCustomerName: String, notes: String
    ) {
        if (guestStore != null) {
            guestStore.createGoal(
                title, goalType, targetAmount, openEnded, frequency, installmentAmount,
                principalAmount, interestRate, tenureMonths, linkedCustomerId, linkedCustomerName, notes
            )
            emitToast("Goal created (local)")
            return
        }
        viewModelScope.launch {
            repo?.createGoal(
                title, goalType, targetAmount, openEnded, frequency, installmentAmount,
                principalAmount, interestRate, tenureMonths, linkedCustomerId, linkedCustomerName, notes
            )?.onSuccess { emitToast("Goal created") }
                ?.onFailure { emitToast("Failed to create goal") }
        }
    }

    fun addGoalContribution(goal: SavingGoal, amount: Double, date: String, note: String) {
        val entry = mapOf(
            "id" to UUID.randomUUID().toString(),
            "amount" to amount, "date" to date, "note" to note.trim().take(200),
            "timestampMs" to System.currentTimeMillis()
        )
        val updatedList = (goal.contributions + entry).takeLast(200)
        val nextSaved = (goal.savedAmount + amount).coerceAtLeast(0.0)
        val updates = mapOf("contributions" to updatedList, "savedAmount" to nextSaved)
        if (guestStore != null) {
            guestStore.updateGoal(goal.id, updates)
            emitToast(if (amount >= 0) "Deposit added" else "Withdrawal logged")
            return
        }
        viewModelScope.launch {
            repo?.updateGoal(goal.id, updates)
                ?.onSuccess { emitToast(if (amount >= 0) "Deposit added" else "Withdrawal logged") }
        }
    }

    fun deleteGoalContribution(goal: SavingGoal, entryId: String) {
        val prevList = goal.contributions
        val prevSaved = goal.savedAmount
        val removed = prevList.firstOrNull { (it["id"] as? String) == entryId }
        val amt = (removed?.get("amount") as? Number)?.toDouble() ?: 0.0
        val nextList = prevList.filterNot { (it["id"] as? String) == entryId }
        val nextSaved = (prevSaved - amt).coerceAtLeast(0.0)
        val updates = mapOf("contributions" to nextList, "savedAmount" to nextSaved)
        val undoAction: () -> Unit = {
            updateGoal(goal.id, mapOf("contributions" to prevList, "savedAmount" to prevSaved), "Contribution restored")
        }
        if (guestStore != null) {
            guestStore.updateGoal(goal.id, updates)
            emitToast("Contribution deleted", "Undo", undoAction)
            return
        }
        viewModelScope.launch {
            repo?.updateGoal(goal.id, updates)?.onSuccess { emitToast("Contribution deleted", "Undo", undoAction) }
        }
    }

    fun updateGoal(goalId: String, updates: Map<String, Any>, message: String = "Goal updated") {
        if (guestStore != null) {
            guestStore.updateGoal(goalId, updates)
            emitToast(message)
            return
        }
        viewModelScope.launch {
            repo?.updateGoal(goalId, updates)?.onSuccess { emitToast(message) }
        }
    }

    fun deleteGoal(goalId: String) {
        val snapshot = (goalsState.value as? UiState.Success)?.data?.firstOrNull { it.id == goalId }
        val undoAction: (() -> Unit)? = snapshot?.let { g -> { restoreGoal(g) } }
        if (guestStore != null) {
            guestStore.deleteGoal(goalId)
            emitToast("Goal deleted", if (undoAction != null) "Undo" else null, undoAction)
            return
        }
        viewModelScope.launch {
            repo?.deleteGoal(goalId)?.onSuccess {
                emitToast("Goal deleted", if (undoAction != null) "Undo" else null, undoAction)
            }
        }
    }

    fun restoreGoal(goal: SavingGoal) {
        if (guestStore != null) {
            guestStore.restoreGoal(goal)
            emitToast("Goal restored")
            return
        }
        viewModelScope.launch {
            repo?.restoreGoal(goal)?.onSuccess { emitToast("Goal restored") }
        }
    }

    // --- Reminders ---

    fun addReminder(
        reminderType: String, customerId: String, customerName: String, goalId: String,
        goalTitle: String, notes: String, dueDate: String, alertTime: String,
        emiDayOfMonth: Long, installmentAmount: Double
    ) {
        if (guestStore != null) {
            guestStore.addReminder(
                reminderType, customerId, customerName, goalId, goalTitle,
                notes, dueDate, alertTime, emiDayOfMonth, installmentAmount
            )
            emitToast("Reminder scheduled (local)")
            return
        }
        viewModelScope.launch {
            repo?.addReminder(
                reminderType, customerId, customerName, goalId, goalTitle,
                notes, dueDate, alertTime, emiDayOfMonth, installmentAmount
            )?.onSuccess { emitToast("Reminder scheduled") }
                ?.onFailure { emitToast("Failed to save reminder") }
        }
    }

    fun toggleReminder(item: ReminderItem) {
        if (guestStore != null) { guestStore.toggleReminder(item.id, !item.active); return }
        viewModelScope.launch { repo?.toggleReminder(item.id, !item.active) }
    }

    fun deleteReminder(id: String) {
        val snapshot = (remindersState.value as? UiState.Success)?.data?.firstOrNull { it.id == id }
        val undoAction: (() -> Unit)? = snapshot?.let { r -> { restoreReminder(r) } }
        if (guestStore != null) {
            guestStore.deleteReminder(id)
            emitToast("Reminder removed", if (undoAction != null) "Undo" else null, undoAction)
            return
        }
        viewModelScope.launch {
            repo?.deleteReminder(id)?.onSuccess {
                emitToast("Reminder removed", if (undoAction != null) "Undo" else null, undoAction)
            }
        }
    }

    fun restoreReminder(item: ReminderItem) {
        if (guestStore != null) {
            guestStore.restoreReminder(item)
            emitToast("Reminder restored")
            return
        }
        viewModelScope.launch {
            repo?.restoreReminder(item)?.onSuccess { emitToast("Reminder restored") }
        }
    }

    // --- Categories ---

    fun saveTagConfig(disabledDue: List<String>, disabledPay: List<String>, customTags: List<CustomTagDef>) {
        if (guestStore != null) {
            guestStore.saveTags(disabledDue, disabledPay, customTags)
            emitToast("Categories saved (local)")
            return
        }
        viewModelScope.launch {
            repo?.saveTagConfig(disabledDue, disabledPay, customTags)?.onSuccess { emitToast("Categories saved") }
        }
    }

    fun effectiveTags(type: String): List<CustomTagDef> {
        val cfg = tagConfig.value
        val disabled = if (type == "payment") cfg?.disabledPaymentTags.orEmpty() else cfg?.disabledDueTags.orEmpty()
        val defaults = if (type == "payment") DEFAULT_PAYMENT_TAGS else DEFAULT_DUE_TAGS
        val customs = cfg?.customTags.orEmpty().map(::mapToCustomTag).filter { it.type == type }
        return (defaults.filterNot { disabled.contains(it.id) } + customs)
    }

    // --- Payment Stash ---

    fun savePaymentStash(mfs: List<MfsAccount>, banks: List<BankAccount>) {
        if (guestStore != null) {
            guestStore.savePaymentStash(mfs, banks)
            emitToast("Payment Stash updated (local)")
            return
        }
        val name = userSettings.value?.displayName ?: authDisplayName
        val qrId = userSettings.value?.qrId.orEmpty().ifEmpty { "CLYDE-${currentUserId.take(6).uppercase()}" }
        viewModelScope.launch {
            repo?.savePaymentStash(name, qrId, mfs, banks)
                ?.onSuccess { emitToast("Payment Stash synced & shareable") }
                ?.onFailure { emitToast("Could not save Payment Stash") }
        }
    }

    fun lookupPaymentStash(qrId: String) {
        if (guestStore != null) {
            emitToast("QR ID lookup requires Google Sign-In")
            return
        }
        viewModelScope.launch {
            repo?.lookupPaymentStashByQrId(qrId)
                ?.onSuccess { profile ->
                    if (profile == null) emitToast("No Payment Stash found for $qrId")
                    _lookedUpStash.value = profile
                }
                ?.onFailure { emitToast("Lookup failed") }
        }
    }

    fun clearLookedUpStash() { _lookedUpStash.value = null }

    fun factoryReset() {
        if (guestStore != null) {
            guestStore.resetAll()
            emitToast("Local guest data cleared")
            return
        }
        viewModelScope.launch {
            repo?.factoryResetUserData()
                ?.onSuccess { emitToast("All ledger records wiped") }
                ?.onFailure { emitToast("Reset failed") }
        }
    }
}
