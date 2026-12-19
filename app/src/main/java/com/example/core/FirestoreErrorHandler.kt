package com.example.core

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

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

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

fun mapFirestoreErrorToTurkish(error: Throwable): String {
    val firestoreException = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    val rawMessage = firestoreException?.message ?: error.message ?: ""
    return when (firestoreException?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Bu işlem için yetkiniz bulunmuyor. Lütfen oturumunuzu kontrol edin."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Sunucuya şu an ulaşılamıyor. İnternet bağlantınızı kontrol edin."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "Günlük veritabanı kullanım limiti aşıldı. Lütfen daha sonra tekrar deneyin."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "İşlem zaman aşımına uğradı. Lütfen tekrar deneyin."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "İstenen kayıt bulunamadı."
        else -> {
            if (rawMessage.contains("Quota exceeded", ignoreCase = true)) {
                "Günlük veritabanı kullanım limiti aşıldı. Limit yarın yenilenecektir."
            } else {
                rawMessage.ifBlank { "Veriler işlenirken bir hata oluştu." }
            }
        }
    }
}
