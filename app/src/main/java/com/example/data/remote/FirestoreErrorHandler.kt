package com.example.data.remote

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
  CREATE, UPDATE, DELETE, LIST, GET, WRITE
}

fun handleFirestoreError(
  error: Exception,
  operationType: OperationType,
  path: String?,
): Nothing {
  if (error is CancellationException) throw error
  val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
  val currentUser = auth?.currentUser
  val providers = JSONArray().apply {
    currentUser?.providerData?.forEach { info ->
      put(
        JSONObject().apply {
          put("providerId", info.providerId)
          put("displayName", info.displayName)
          put("email", info.email)
          put("photoUrl", info.photoUrl?.toString())
        }
      )
    }
  }
  val payload = JSONObject().apply {
    put("error", error.message ?: "Unknown error")
    put("operationType", operationType.name.lowercase())
    put("path", path ?: JSONObject.NULL)
    put(
      "authInfo",
      JSONObject().apply {
        put("userId", currentUser?.uid ?: JSONObject.NULL)
        put("email", currentUser?.email ?: JSONObject.NULL)
        put("emailVerified", currentUser?.isEmailVerified ?: false)
        put("isAnonymous", currentUser?.isAnonymous ?: false)
        put("providerInfo", providers)
      }
    )
  }.toString()
  Log.e("FirestoreError", "Firestore Error: $payload", error)
  throw error
}

fun mapFirestoreUserMessage(error: Throwable?): String {
  if (error == null) return "Error inesperado al conectar con la nube."
  if (error is FirebaseNetworkException) {
    return "Sin conexión a Internet. Tus datos locales siguen seguros en el dispositivo."
  }
  if (error is FirebaseFirestoreException) {
    return when (error.code) {
      FirebaseFirestoreException.Code.PERMISSION_DENIED ->
        "No tienes permisos para acceder a este recurso con la cuenta actual."
      FirebaseFirestoreException.Code.UNAVAILABLE ->
        "Servicio en la nube temporalmente no disponible. Reintenta en unos segundos."
      FirebaseFirestoreException.Code.UNAUTHENTICATED ->
        "Tu sesión expiró. Inicia sesión nuevamente con Google."
      FirebaseFirestoreException.Code.INVALID_ARGUMENT ->
        "Los datos exceden el formato o límite permitido."
      else -> error.localizedMessage ?: "Error de sincronización en Firestore."
    }
  }
  return error.localizedMessage ?: "Ocurrió un problema de sincronización."
}
