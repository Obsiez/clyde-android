package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class LedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val exc = fsErr ?: (error as? Exception)
            if (exc != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exc, op, path)
            }
            throw error
        }

    // --- Real-time Observers ---

    fun observeUserSettings(uid: String): Flow<UserSettings?> = flow {
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { it.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    fun observeCustomers(uid: String): Flow<List<Customer>> = flow {
        val path = "users/$uid/customers"
        emitAll(
            userDoc(uid).collection("customers").snapshots()
                .map { snap -> snap.toObjects(Customer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeTransactions(uid: String): Flow<List<LedgerTransaction>> = flow {
        val path = "users/$uid/transactions"
        emitAll(
            userDoc(uid).collection("transactions").snapshots()
                .map { snap ->
                    snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.timestampMs }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeArchivedTransactions(uid: String): Flow<List<LedgerTransaction>> = flow {
        val path = "users/$uid/archived_transactions"
        emitAll(
            userDoc(uid).collection("archived_transactions").snapshots()
                .map { snap ->
                    snap.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.timestampMs }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeGoals(uid: String): Flow<List<SavingGoal>> = flow {
        val path = "users/$uid/goals"
        emitAll(
            userDoc(uid).collection("goals").snapshots()
                .map { snap -> snap.toObjects(SavingGoal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeReminders(uid: String): Flow<List<ReminderItem>> = flow {
        val path = "users/$uid/reminders"
        emitAll(
            userDoc(uid).collection("reminders").snapshots()
                .map { snap -> snap.toObjects(ReminderItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeTagConfig(uid: String): Flow<TagConfig?> = flow {
        val path = "users/$uid/tag_config/default"
        emitAll(
            userDoc(uid).collection("tag_config").document("default").snapshots()
                .map { it.toObject(TagConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    fun observePaymentStash(uid: String): Flow<PaymentStashProfile?> = flow {
        val path = "users/$uid/payment_stash/profile"
        emitAll(
            userDoc(uid).collection("payment_stash").document("profile").snapshots()
                .map { it.toObject(PaymentStashProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    // --- User Settings ---

    suspend fun ensureUserProfile(displayName: String, email: String, photoUrl: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val qrId = "CLYDE-" + uid.take(4).uppercase() + "-" + UUID.randomUUID().toString().take(4).uppercase()
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.trim().ifEmpty { "CLYDE User" }.take(80),
                    "email" to email.take(160),
                    "photoUrl" to photoUrl.take(1000),
                    "theme" to "light",
                    "palette" to "monolith",
                    "currency" to "USD",
                    "dailyReminderTime" to "21:00",
                    "autoMergeStatements" to false,
                    "statementKeepCount" to 50L,
                    "qrId" to qrId.replace(Regex("[^a-zA-Z0-9_\\-]"), ""),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserDisplayName(name: String): Result<Unit> =
        updateUserFields(mapOf("displayName" to name.trim().take(80)))

    suspend fun updateUserFields(fields: Map<String, Any>): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val payload = fields.toMutableMap().apply { put("updatedAt", FieldValue.serverTimestamp()) }
            userDoc(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Customers ---

    suspend fun addCustomer(
        name: String,
        phone: String,
        photoUrl: String,
        accountType: String,
        billingDay: Long,
        linkedSmsSender: String,
        smsMode: String = "verify"
    ): Result<String> {
        var path = "users/unknown/customers"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "Account name is required" }
            val ref = userDoc(uid).collection("customers").document()
            path = ref.path
            val nowMs = System.currentTimeMillis()
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "phone" to phone.trim().take(40),
                "photoUrl" to photoUrl.take(2000),
                "outstandingDue" to 0.0,
                "totalBilled" to 0.0,
                "totalPaid" to 0.0,
                "pinned" to false,
                "deleted" to false,
                "deletedAt" to 0L,
                "accountType" to if (accountType == "credit_card") "credit_card" else "standard",
                "billingDay" to billingDay.coerceIn(1L, 31L),
                "linkedSmsSender" to linkedSmsSender.trim().take(60),
                "smsMode" to if (smsMode == "auto") "auto" else "verify",
                "sortOrder" to nowMs,
                "lastActivityAt" to nowMs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCustomer(customerId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/unknown/customers/$customerId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("customers").document(customerId)
            path = ref.path
            val payload = updates.toMutableMap().apply { put("updatedAt", FieldValue.serverTimestamp()) }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomerPermanently(customerId: String): Result<Unit> {
        var path = "users/unknown/customers/$customerId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("customers").document(customerId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Transactions (with atomic customer balance updates) ---

    suspend fun addTransaction(
        customer: Customer,
        type: String,
        amount: Double,
        description: String,
        tag: String,
        customIcon: String,
        date: String
    ): Result<Unit> {
        var path = "users/unknown/transactions"
        return try {
            val uid = requireUserId()
            require(amount > 0.0 && amount <= 1_000_000_000.0) { "Amount must be positive" }
            val txType = if (type == "payment") "payment" else "due"
            val txRef = userDoc(uid).collection("transactions").document()
            val custRef = userDoc(uid).collection("customers").document(customer.id)
            path = txRef.path
            val nowMs = System.currentTimeMillis()
            val batch = db.batch()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "customerId" to customer.id,
                    "customerName" to customer.name.take(100),
                    "type" to txType,
                    "amount" to amount,
                    "description" to description.trim().take(500),
                    "tag" to tag.trim().ifEmpty { "General" }.take(60),
                    "customIcon" to customIcon.take(60),
                    "date" to date,
                    "timestampMs" to nowMs,
                    "edited" to false,
                    "editedAt" to 0L,
                    "auditHistory" to emptyList<Map<String, Any>>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val deltaDue = if (txType == "due") amount else -amount
            val deltaBilled = if (txType == "due") amount else 0.0
            val deltaPaid = if (txType == "payment") amount else 0.0
            batch.update(
                custRef,
                mapOf(
                    "outstandingDue" to FieldValue.increment(deltaDue),
                    "totalBilled" to FieldValue.increment(deltaBilled),
                    "totalPaid" to FieldValue.increment(deltaPaid),
                    "lastActivityAt" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editTransaction(
        oldTx: LedgerTransaction,
        newType: String,
        newAmount: Double,
        newDescription: String,
        newTag: String,
        newDate: String,
        newTimestampMs: Long = oldTx.timestampMs
    ): Result<Unit> {
        var path = "users/unknown/transactions/${oldTx.id}"
        return try {
            val uid = requireUserId()
            require(newAmount > 0.0) { "Amount must be positive" }
            val txRef = userDoc(uid).collection("transactions").document(oldTx.id)
            val custRef = userDoc(uid).collection("customers").document(oldTx.customerId)
            path = txRef.path
            val nowMs = System.currentTimeMillis()
            val snapshot = mapOf(
                "amount" to oldTx.amount,
                "type" to oldTx.type,
                "tag" to oldTx.tag,
                "description" to oldTx.description,
                "date" to oldTx.date,
                "editedAtMs" to nowMs
            )
            val newHistory = (oldTx.auditHistory + snapshot).takeLast(30)
            val oldEffect = if (oldTx.type == "due") oldTx.amount else -oldTx.amount
            val newEffect = if (newType == "due") newAmount else -newAmount
            val oldBilled = if (oldTx.type == "due") oldTx.amount else 0.0
            val newBilled = if (newType == "due") newAmount else 0.0
            val oldPaid = if (oldTx.type == "payment") oldTx.amount else 0.0
            val newPaid = if (newType == "payment") newAmount else 0.0

            val batch = db.batch()
            batch.update(
                txRef,
                mapOf(
                    "type" to newType,
                    "amount" to newAmount,
                    "description" to newDescription.trim().take(500),
                    "tag" to newTag.trim().ifEmpty { "General" }.take(60),
                    "date" to newDate,
                    "timestampMs" to newTimestampMs,
                    "edited" to true,
                    "editedAt" to nowMs,
                    "auditHistory" to newHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                custRef,
                mapOf(
                    "outstandingDue" to FieldValue.increment(newEffect - oldEffect),
                    "totalBilled" to FieldValue.increment(newBilled - oldBilled),
                    "totalPaid" to FieldValue.increment(newPaid - oldPaid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(tx: LedgerTransaction): Result<Unit> {
        var path = "users/unknown/transactions/${tx.id}"
        return try {
            val uid = requireUserId()
            val txRef = userDoc(uid).collection("transactions").document(tx.id)
            val custRef = userDoc(uid).collection("customers").document(tx.customerId)
            path = txRef.path
            val reverseDue = if (tx.type == "due") -tx.amount else tx.amount
            val reverseBilled = if (tx.type == "due") -tx.amount else 0.0
            val reversePaid = if (tx.type == "payment") -tx.amount else 0.0
            val batch = db.batch()
            batch.delete(txRef)
            batch.update(
                custRef,
                mapOf(
                    "outstandingDue" to FieldValue.increment(reverseDue),
                    "totalBilled" to FieldValue.increment(reverseBilled),
                    "totalPaid" to FieldValue.increment(reversePaid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun archiveOldTransactions(txList: List<LedgerTransaction>): Result<Int> {
        var path = "users/unknown/archived_transactions"
        return try {
            val uid = requireUserId()
            if (txList.isEmpty()) return Result.success(0)
            var archived = 0
            txList.chunked(200).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { tx ->
                    val archRef = userDoc(uid).collection("archived_transactions").document(tx.id)
                    val liveRef = userDoc(uid).collection("transactions").document(tx.id)
                    path = archRef.path
                    batch.set(
                        archRef,
                        mapOf(
                            "userId" to uid,
                            "customerId" to tx.customerId,
                            "customerName" to tx.customerName,
                            "type" to tx.type,
                            "amount" to tx.amount,
                            "description" to tx.description,
                            "tag" to tx.tag,
                            "customIcon" to tx.customIcon,
                            "date" to tx.date,
                            "timestampMs" to tx.timestampMs,
                            "edited" to tx.edited,
                            "editedAt" to tx.editedAt,
                            "auditHistory" to tx.auditHistory.take(30),
                            "createdAt" to (tx.createdAt ?: FieldValue.serverTimestamp()),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.delete(liveRef)
                    archived++
                }
                batch.commit().await()
            }
            Result.success(archived)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Goals & EMI ---

    suspend fun createGoal(
        title: String,
        goalType: String,
        targetAmount: Double,
        openEnded: Boolean,
        frequency: String,
        installmentAmount: Double,
        principalAmount: Double,
        interestRate: Double,
        tenureMonths: Long,
        linkedCustomerId: String,
        linkedCustomerName: String,
        notes: String
    ): Result<String> {
        var path = "users/unknown/goals"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("goals").document()
            path = ref.path
            val interestAmount = if (goalType == "emi" && principalAmount > 0 && interestRate > 0) {
                principalAmount * (interestRate / 100.0) * (tenureMonths / 12.0)
            } else 0.0
            val computedTarget = if (goalType == "emi" && targetAmount <= 0) {
                principalAmount + interestAmount
            } else targetAmount
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().take(100),
                    "targetAmount" to computedTarget,
                    "savedAmount" to 0.0,
                    "frequency" to frequency.take(32),
                    "installmentAmount" to installmentAmount,
                    "notes" to notes.trim().take(800),
                    "status" to "active",
                    "goalType" to goalType,
                    "openEnded" to openEnded,
                    "principalAmount" to principalAmount,
                    "interestRate" to interestRate,
                    "interestAmount" to interestAmount,
                    "tenureMonths" to tenureMonths,
                    "linkedCustomerId" to linkedCustomerId.take(128),
                    "linkedCustomerName" to linkedCustomerName.take(100),
                    "emiDayOfMonth" to 1L,
                    "emiAlertTime" to "09:00",
                    "contributions" to emptyList<Map<String, Any>>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGoal(goalId: String, updates: Map<String, Any>): Result<Unit> {
        var path = "users/unknown/goals/$goalId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("goals").document(goalId)
            path = ref.path
            val payload = updates.toMutableMap().apply { put("updatedAt", FieldValue.serverTimestamp()) }
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGoal(goalId: String): Result<Unit> {
        var path = "users/unknown/goals/$goalId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("goals").document(goalId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Reminders ---

    suspend fun addReminder(
        reminderType: String,
        customerId: String,
        customerName: String,
        goalId: String,
        goalTitle: String,
        notes: String,
        dueDate: String,
        alertTime: String,
        emiDayOfMonth: Long,
        installmentAmount: Double
    ): Result<Unit> {
        var path = "users/unknown/reminders"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("reminders").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "reminderType" to if (reminderType == "emi") "emi" else "customer",
                    "customerId" to customerId.take(128),
                    "customerName" to customerName.take(100),
                    "goalId" to goalId.take(128),
                    "goalTitle" to goalTitle.take(100),
                    "notes" to notes.trim().take(500),
                    "dueDate" to dueDate.take(32),
                    "alertTime" to alertTime.take(16),
                    "emiDayOfMonth" to emiDayOfMonth.coerceIn(1L, 31L),
                    "installmentAmount" to installmentAmount,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReminder(reminderId: String, active: Boolean): Result<Unit> {
        var path = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            userDoc(uid).collection("reminders").document(reminderId)
                .update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        var path = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            userDoc(uid).collection("reminders").document(reminderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreTransaction(tx: LedgerTransaction): Result<Unit> {
        var path = "users/unknown/transactions/${tx.id}"
        return try {
            val uid = requireUserId()
            val txRef = userDoc(uid).collection("transactions").document(tx.id)
            val custRef = userDoc(uid).collection("customers").document(tx.customerId)
            path = txRef.path
            val deltaDue = if (tx.type == "due") tx.amount else -tx.amount
            val deltaBilled = if (tx.type == "due") tx.amount else 0.0
            val deltaPaid = if (tx.type == "payment") tx.amount else 0.0
            val batch = db.batch()
            batch.set(
                txRef,
                mapOf(
                    "userId" to uid,
                    "customerId" to tx.customerId,
                    "customerName" to tx.customerName,
                    "type" to tx.type,
                    "amount" to tx.amount,
                    "description" to tx.description,
                    "tag" to tx.tag,
                    "customIcon" to tx.customIcon,
                    "date" to tx.date,
                    "timestampMs" to tx.timestampMs,
                    "edited" to tx.edited,
                    "editedAt" to tx.editedAt,
                    "auditHistory" to tx.auditHistory,
                    "createdAt" to (tx.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                custRef,
                mapOf(
                    "outstandingDue" to FieldValue.increment(deltaDue),
                    "totalBilled" to FieldValue.increment(deltaBilled),
                    "totalPaid" to FieldValue.increment(deltaPaid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreGoal(goal: SavingGoal): Result<Unit> {
        var path = "users/unknown/goals/${goal.id}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("goals").document(goal.id)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to goal.title,
                    "targetAmount" to goal.targetAmount,
                    "savedAmount" to goal.savedAmount,
                    "frequency" to goal.frequency,
                    "installmentAmount" to goal.installmentAmount,
                    "notes" to goal.notes,
                    "status" to goal.status,
                    "goalType" to goal.goalType,
                    "openEnded" to goal.openEnded,
                    "principalAmount" to goal.principalAmount,
                    "interestRate" to goal.interestRate,
                    "interestAmount" to goal.interestAmount,
                    "tenureMonths" to goal.tenureMonths,
                    "linkedCustomerId" to goal.linkedCustomerId,
                    "linkedCustomerName" to goal.linkedCustomerName,
                    "emiDayOfMonth" to goal.emiDayOfMonth,
                    "emiAlertTime" to goal.emiAlertTime,
                    "contributions" to goal.contributions,
                    "createdAt" to (goal.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun restoreReminder(item: ReminderItem): Result<Unit> {
        var path = "users/unknown/reminders/${item.id}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("reminders").document(item.id)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "reminderType" to item.reminderType,
                    "customerId" to item.customerId,
                    "customerName" to item.customerName,
                    "goalId" to item.goalId,
                    "goalTitle" to item.goalTitle,
                    "notes" to item.notes,
                    "dueDate" to item.dueDate,
                    "alertTime" to item.alertTime,
                    "emiDayOfMonth" to item.emiDayOfMonth,
                    "installmentAmount" to item.installmentAmount,
                    "active" to item.active,
                    "createdAt" to (item.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Tag Config ---

    suspend fun saveTagConfig(
        disabledDue: List<String>,
        disabledPayment: List<String>,
        customTags: List<CustomTagDef>
    ): Result<Unit> {
        var path = "users/unknown/tag_config/default"
        return try {
            val uid = requireUserId()
            path = "users/$uid/tag_config/default"
            val tagMaps = customTags.take(100).map {
                mapOf(
                    "id" to it.id,
                    "name" to it.name.take(40),
                    "type" to it.type,
                    "colorHex" to it.colorHex,
                    "iconKey" to it.iconKey
                )
            }
            userDoc(uid).collection("tag_config").document("default").set(
                mapOf(
                    "userId" to uid,
                    "disabledDueTags" to disabledDue.take(50),
                    "disabledPaymentTags" to disabledPayment.take(50),
                    "customTags" to tagMaps,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Payment Stash & Public QR Sharing ---

    suspend fun savePaymentStash(
        ownerName: String,
        qrId: String,
        mfsAccounts: List<MfsAccount>,
        bankAccounts: List<BankAccount>
    ): Result<Unit> {
        var path = "payment_stashes/unknown"
        return try {
            val uid = requireUserId()
            val cleanQrId = qrId.ifEmpty { "CLYDE-${uid.take(6).uppercase()}" }
                .replace(Regex("[^a-zA-Z0-9_\\-]"), "")
            val mfsMaps = mfsAccounts.take(20).map {
                mapOf(
                    "id" to it.id,
                    "provider" to it.provider,
                    "number" to it.number,
                    "accountType" to it.accountType,
                    "label" to it.label
                )
            }
            val bankMaps = bankAccounts.take(20).map {
                mapOf(
                    "id" to it.id,
                    "bankName" to it.bankName,
                    "accountName" to it.accountName,
                    "accountNumber" to it.accountNumber,
                    "branch" to it.branch,
                    "routingNumber" to it.routingNumber
                )
            }
            val payload = mapOf(
                "ownerUid" to uid,
                "ownerName" to ownerName.trim().ifEmpty { "CLYDE User" }.take(80),
                "qrId" to cleanQrId,
                "mfsAccounts" to mfsMaps,
                "bankAccounts" to bankMaps,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            path = "payment_stashes/$uid"
            val batch = db.batch()
            batch.set(userDoc(uid).collection("payment_stash").document("profile"), payload)
            batch.set(db.collection("payment_stashes").document(uid), payload)
            batch.set(
                db.collection("payment_qr_ids").document(cleanQrId),
                mapOf(
                    "ownerUid" to uid,
                    "qrId" to cleanQrId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun lookupPaymentStashByQrId(rawQrId: String): Result<PaymentStashProfile?> {
        val cleanQrId = rawQrId.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        return try {
            if (cleanQrId.isEmpty()) return Result.success(null)
            val indexDoc = db.collection("payment_qr_ids").document(cleanQrId).get().await()
            val ownerUid = indexDoc.getString("ownerUid") ?: return Result.success(null)
            val stashDoc = db.collection("payment_stashes").document(ownerUid).get().await()
            val profile = stashDoc.toObject(PaymentStashProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "payment_qr_ids/$cleanQrId")
            Result.failure(e)
        }
    }

    // --- Factory Reset (clears user subcollections) ---

    suspend fun factoryResetUserData(): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val collections = listOf("customers", "transactions", "archived_transactions", "goals", "reminders", "tag_config", "payment_stash")
            for (col in collections) {
                val snap = userDoc(uid).collection(col).get().await()
                snap.documents.chunked(200).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
