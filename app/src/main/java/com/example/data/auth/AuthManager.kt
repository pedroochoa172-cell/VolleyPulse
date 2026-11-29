package com.example.data.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed class AuthResult {
  data class Success(val user: FirebaseUser) : AuthResult()
  data object Cancelled : AuthResult()
  data object NoSavedCredential : AuthResult()
  data object PasswordResetSent : AuthResult()
  data class Error(val message: String) : AuthResult()
}

object AuthManager {

  private const val TAG = "VolleyPulseAuth"

  fun currentUserOrNull(): FirebaseUser? = runCatching { Firebase.auth.currentUser }.getOrNull()

  fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val auth = runCatching { Firebase.auth }.getOrNull()
    if (auth == null) {
      trySend(null)
      close()
      return@callbackFlow
    }
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
      trySend(firebaseAuth.currentUser)
    }
    auth.addAuthStateListener(listener)
    trySend(auth.currentUser)
    awaitClose { auth.removeAuthStateListener(listener) }
  }

  /**
   * Attempts silent sign-in with an already-authorized Google account on launch.
   */
  suspend fun attemptAutoSignIn(context: Context): AuthResult {
    return try {
      val webClientId = context.getString(R.string.default_web_client_id)
      val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(webClientId)
        .setAutoSelectEnabled(true)
        .build()
      val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

      val credentialManager = CredentialManager.create(context)
      val result = credentialManager.getCredential(request = request, context = context)
      exchangeGoogleCredentialWithFirebase(result.credential)
    } catch (e: CancellationException) {
      throw e
    } catch (e: NoCredentialException) {
      Log.d(TAG, "No authorized credential cached for silent sign-in.")
      AuthResult.NoSavedCredential
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Silent sign-in cancelled by user", e)
      AuthResult.Cancelled
    } catch (e: Exception) {
      Log.w(TAG, "Silent auto sign-in skipped", e)
      AuthResult.NoSavedCredential
    }
  }

  /**
   * Explicit interactive Google Sign-In flow via Jetpack Credential Manager.
   */
  suspend fun signInWithGoogle(context: Context): AuthResult {
    return try {
      val webClientId = context.getString(R.string.default_web_client_id)
      val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
      val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInWithGoogleOption)
        .build()

      val credentialManager = CredentialManager.create(context)
      val result = credentialManager.getCredential(request = request, context = context)
      exchangeGoogleCredentialWithFirebase(result.credential)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Google sign-in cancelled by user", e)
      AuthResult.Cancelled
    } catch (e: NoCredentialException) {
      Log.w(TAG, "No Google account available on device", e)
      AuthResult.Error("No se encontró ninguna cuenta de Google disponible en el dispositivo.")
    } catch (e: Exception) {
      Log.e(TAG, "Google sign-in failed", e)
      AuthResult.Error(e.localizedMessage ?: "No se pudo completar el inicio de sesión con Google.")
    }
  }

  private suspend fun exchangeGoogleCredentialWithFirebase(
    credential: androidx.credentials.Credential,
  ): AuthResult {
    if (credential !is CustomCredential ||
      credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
      return AuthResult.Error("Tipo de credencial inesperado al iniciar sesión.")
    }
    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
    val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
    val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
    val user = authResult.user
      ?: return AuthResult.Error("Firebase no devolvió un usuario autenticado.")
    return AuthResult.Success(user)
  }

  /**
   * Signs in an existing user with email and password using Firebase Authentication.
   */
  suspend fun signInWithEmail(email: String, password: String): AuthResult {
    val trimmedEmail = email.trim()
    if (trimmedEmail.isBlank() || password.isBlank()) {
      return AuthResult.Error("Por favor ingresa tu correo electrónico y contraseña.")
    }
    return try {
      val authResult = Firebase.auth.signInWithEmailAndPassword(trimmedEmail, password).await()
      val user = authResult.user
        ?: return AuthResult.Error("Firebase no devolvió un usuario autenticado.")
      AuthResult.Success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Email sign-in failed", e)
      AuthResult.Error(mapFirebaseAuthError(e))
    }
  }

  /**
   * Registers a new user with email and password using Firebase Authentication.
   */
  suspend fun signUpWithEmail(email: String, password: String): AuthResult {
    val trimmedEmail = email.trim()
    if (trimmedEmail.isBlank() || password.isBlank()) {
      return AuthResult.Error("Por favor ingresa tu correo electrónico y contraseña.")
    }
    if (password.length < 6) {
      return AuthResult.Error("La contraseña debe tener al menos 6 caracteres.")
    }
    return try {
      val authResult = Firebase.auth.createUserWithEmailAndPassword(trimmedEmail, password).await()
      val user = authResult.user
        ?: return AuthResult.Error("Firebase no devolvió un usuario autenticado.")
      AuthResult.Success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Email sign-up failed", e)
      AuthResult.Error(mapFirebaseAuthError(e))
    }
  }

  /**
   * Sends a password reset email via Firebase Authentication.
   */
  suspend fun sendPasswordResetEmail(email: String): AuthResult {
    val trimmedEmail = email.trim()
    if (trimmedEmail.isBlank()) {
      return AuthResult.Error("Por favor ingresa tu correo electrónico para enviar el enlace de recuperación.")
    }
    return try {
      Firebase.auth.sendPasswordResetEmail(trimmedEmail).await()
      AuthResult.PasswordResetSent
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Password reset failed", e)
      AuthResult.Error(mapFirebaseAuthError(e))
    }
  }

  fun mapFirebaseAuthError(e: Throwable): String {
    val msg = e.message.orEmpty().lowercase()
    return when {
      e is FirebaseAuthWeakPasswordException ->
        "La contraseña es muy débil. Debe tener al menos 6 caracteres."
      e is FirebaseAuthInvalidUserException ->
        "No existe ninguna cuenta de entrenador registrada con este correo electrónico."
      e is FirebaseAuthInvalidCredentialsException ->
        "La contraseña o credencial ingresada es incorrecta."
      e is FirebaseAuthUserCollisionException ->
        "Ya existe una cuenta registrada con este correo electrónico."
      msg.contains("invalid-email") || msg.contains("badly formatted") ->
        "El formato del correo electrónico no es válido."
      msg.contains("user-not-found") ->
        "No se encontró ninguna cuenta asociada a este correo."
      msg.contains("wrong-password") ->
        "La contraseña es incorrecta. Verifícala e inténtalo de nuevo."
      msg.contains("too-many-requests") ->
        "Demasiados intentos fallidos. Por seguridad, inténtalo de nuevo más tarde."
      msg.contains("network") || msg.contains("connection") ->
        "Error de red. Verifica tu conexión a Internet."
      else -> e.localizedMessage ?: "Ocurrió un error al procesar la autenticación."
    }
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      try {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(TAG, "Failed clearing CredentialManager state on sign-out", e)
      } finally {
        runCatching { Firebase.auth.signOut() }
      }
    }
  }
}
