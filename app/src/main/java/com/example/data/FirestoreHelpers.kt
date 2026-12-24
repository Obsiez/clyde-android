package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }
    val currentUser = auth?.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun mapToAuditSnapshot(raw: Map<String, Any>): AuditSnapshot = AuditSnapshot(
    amount = (raw["amount"] as? Number)?.toDouble() ?: 0.0,
    type = raw["type"] as? String ?: "due",
    tag = raw["tag"] as? String ?: "General",
    description = raw["description"] as? String ?: "",
    date = raw["date"] as? String ?: "",
    editedAtMs = (raw["editedAtMs"] as? Number)?.toLong() ?: 0L
)

fun mapToGoalContribution(raw: Map<String, Any>): GoalContribution = GoalContribution(
    id = raw["id"] as? String ?: "",
    amount = (raw["amount"] as? Number)?.toDouble() ?: 0.0,
    date = raw["date"] as? String ?: "",
    note = raw["note"] as? String ?: "",
    timestampMs = (raw["timestampMs"] as? Number)?.toLong() ?: 0L
)

fun mapToCustomTag(raw: Map<String, Any>): CustomTagDef = CustomTagDef(
    id = raw["id"] as? String ?: "",
    name = raw["name"] as? String ?: "",
    type = raw["type"] as? String ?: "due",
    colorHex = raw["colorHex"] as? String ?: "#8E84FF",
    iconKey = raw["iconKey"] as? String ?: "receipt",
    isDefault = false
)

fun mapToMfsAccount(raw: Map<String, Any>): MfsAccount = MfsAccount(
    id = raw["id"] as? String ?: "",
    provider = raw["provider"] as? String ?: "bKash",
    number = raw["number"] as? String ?: "",
    accountType = raw["accountType"] as? String ?: "Personal",
    label = raw["label"] as? String ?: ""
)

fun mapToBankAccount(raw: Map<String, Any>): BankAccount = BankAccount(
    id = raw["id"] as? String ?: "",
    bankName = raw["bankName"] as? String ?: "",
    accountName = raw["accountName"] as? String ?: "",
    accountNumber = raw["accountNumber"] as? String ?: "",
    branch = raw["branch"] as? String ?: "",
    routingNumber = raw["routingNumber"] as? String ?: ""
)
