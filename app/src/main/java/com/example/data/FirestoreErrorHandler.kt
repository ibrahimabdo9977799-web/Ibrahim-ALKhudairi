package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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

    val currentUser = Firebase.auth.currentUser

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

fun formatArabicFirestoreError(exception: Throwable): String {
    val firestoreException = generateSequence(exception) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()

    return when (firestoreException?.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "تعذّر تنفيذ العملية: ليست لديك صلاحية كافية في قاعدة البيانات."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "تعذّر الاتصال بخادم Firebase حالياً. تحقق من اتصال الإنترنت وحاول مجدداً."
        FirebaseFirestoreException.Code.NOT_FOUND ->
            "السجل المطلوب غير موجود في قاعدة البيانات."
        FirebaseFirestoreException.Code.ALREADY_EXISTS ->
            "هذا الكود موجود بالفعل في قاعدة البيانات."
        FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
            "تم تجاوز الحد اليومي لعمليات قاعدة البيانات. يرجى المحاولة لاحقاً."
        else -> exception.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "حدث خطأ غير متوقع أثناء الاتصال بقاعدة البيانات."
    }
}
