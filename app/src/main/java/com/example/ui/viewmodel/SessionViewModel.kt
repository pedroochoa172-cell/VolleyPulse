package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.auth.AuthManager
import com.example.data.auth.AuthResult
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.CloudAccountRepository
import com.example.data.remote.CloudBackupSummary
import com.example.data.remote.CloudSessionLog
import com.example.data.remote.CloudUiState
import com.example.data.remote.CloudUserProfile
import com.example.data.remote.mapFirestoreUserMessage
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class SessionViewModel(application: Application) : AndroidViewModel(application) {

  private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
    application.getString(R.string.firestore_database_id)
  )
  private val cloudRepo = CloudAccountRepository(firestore)
  private val db = AppDatabase.getInstance(application)
  private val prefsRepo = UserPreferencesRepository(application)

  val currentUser: StateFlow<FirebaseUser?> = AuthManager.authStateFlow()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AuthManager.currentUserOrNull())

  private val _isSigningIn = MutableStateFlow(false)
  val isSigningIn: StateFlow<Boolean> = _isSigningIn.asStateFlow()

  private val _isSigningOut = MutableStateFlow(false)
  val isSigningOut: StateFlow<Boolean> = _isSigningOut.asStateFlow()

  private val _isSyncingCloud = MutableStateFlow(false)
  val isSyncingCloud: StateFlow<Boolean> = _isSyncingCloud.asStateFlow()

  private val _authError = MutableStateFlow<String?>(null)
  val authError: StateFlow<String?> = _authError.asStateFlow()

  private val _sessionMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val sessionMessage = _sessionMessage.asSharedFlow()

  private var silentAttempted = false
  private var lastInitializedUid: String? = null

  val cloudProfileState: StateFlow<CloudUiState<CloudUserProfile?>> = currentUser
    .flatMapLatest { user ->
      if (user == null) {
        flowOf(CloudUiState.Success(null))
      } else {
        cloudRepo.observeUserProfile(user.uid).catch { error ->
          val firestoreErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (error is CancellationException && firestoreErr == null) throw error
          emit(CloudUiState.Error(mapFirestoreUserMessage(firestoreErr ?: error), firestoreErr ?: error))
        }
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudUiState.Loading)

  val cloudBackupsState: StateFlow<CloudUiState<List<CloudBackupSummary>>> = currentUser
    .flatMapLatest { user ->
      if (user == null) {
        flowOf(CloudUiState.Success(emptyList()))
      } else {
        cloudRepo.observeCloudBackups(user.uid).catch { error ->
          val firestoreErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (error is CancellationException && firestoreErr == null) throw error
          emit(CloudUiState.Error(mapFirestoreUserMessage(firestoreErr ?: error), firestoreErr ?: error))
        }
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudUiState.Loading)

  val sessionLogsState: StateFlow<CloudUiState<List<CloudSessionLog>>> = currentUser
    .flatMapLatest { user ->
      if (user == null) {
        flowOf(CloudUiState.Success(emptyList()))
      } else {
        cloudRepo.observeSessionLogs(user.uid).catch { error ->
          val firestoreErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (error is CancellationException && firestoreErr == null) throw error
          emit(CloudUiState.Error(mapFirestoreUserMessage(firestoreErr ?: error), firestoreErr ?: error))
        }
      }
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudUiState.Loading)

  init {
    viewModelScope.launch {
      currentUser.collect { user ->
        if (user != null && lastInitializedUid != user.uid) {
          lastInitializedUid = user.uid
          bootstrapSignedInCoach(user)
        } else if (user == null) {
          lastInitializedUid = null
        }
      }
    }
  }

  private suspend fun bootstrapSignedInCoach(user: FirebaseUser) {
    val prefs = prefsRepo.preferencesFlow.first()
    val teams = db.volleyPulseDao().getAllTeamsOnce()
    val activeTeamName = (teams.firstOrNull { it.isActive } ?: teams.firstOrNull())?.name
    val result = cloudRepo.ensureUserProfileOnSignIn(user, prefs, activeTeamName)
    result.onSuccess { profile ->
      val shouldHydrateLocal = prefs.coachEmail.isBlank() ||
        prefs.coachName == "Entrenador Principal" ||
        prefs.coachName.isBlank()
      if (shouldHydrateLocal) {
        prefsRepo.updateCoachProfile(
          name = profile.displayName.ifBlank { user.displayName ?: prefs.coachName },
          role = profile.coachRole.ifBlank { prefs.coachRole },
          email = profile.email.ifBlank { user.email ?: prefs.coachEmail },
          phone = profile.phone.ifBlank { prefs.coachPhone },
          bio = profile.bio.ifBlank { prefs.coachBio },
          photoUri = profile.photoUrl ?: user.photoUrl?.toString() ?: prefs.coachPhotoUri,
        )
      }
    }
  }

  fun attemptSilentSignIn(activityContext: Context) {
    if (silentAttempted || currentUser.value != null || _isSigningIn.value) return
    silentAttempted = true
    viewModelScope.launch {
      _isSigningIn.value = true
      when (val res = AuthManager.attemptAutoSignIn(activityContext)) {
        is AuthResult.Success -> {
          _authError.value = null
          _sessionMessage.tryEmit("Sesión iniciada como ${res.user.displayName ?: res.user.email ?: "Entrenador"}")
        }
        is AuthResult.Error -> _authError.value = res.message
        AuthResult.Cancelled, AuthResult.NoSavedCredential, AuthResult.PasswordResetSent -> Unit
      }
      _isSigningIn.value = false
    }
  }

  fun signInWithGoogle(activityContext: Context) {
    if (_isSigningIn.value) return
    viewModelScope.launch {
      _isSigningIn.value = true
      _authError.value = null
      when (val res = AuthManager.signInWithGoogle(activityContext)) {
        is AuthResult.Success -> {
          _authError.value = null
          _sessionMessage.tryEmit("Bienvenido, ${res.user.displayName ?: res.user.email ?: "Entrenador"}")
        }
        AuthResult.Cancelled -> {
          _authError.value = "Inicio de sesión cancelado. Toca el botón cuando quieras continuar."
        }
        AuthResult.NoSavedCredential -> {
          _authError.value = "No se encontró ninguna cuenta de Google guardada."
        }
        is AuthResult.Error -> {
          _authError.value = res.message
        }
        AuthResult.PasswordResetSent -> Unit
      }
      _isSigningIn.value = false
    }
  }

  fun signInWithEmail(email: String, password: String) {
    if (_isSigningIn.value) return
    val trimmedEmail = email.trim()
    if (trimmedEmail.isBlank()) {
      _authError.value = "Por favor ingresa tu correo electrónico."
      return
    }
    if (password.isBlank()) {
      _authError.value = "Por favor ingresa tu contraseña."
      return
    }
    if (!trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
      _authError.value = "Ingresa un correo electrónico válido."
      return
    }

    viewModelScope.launch {
      _isSigningIn.value = true
      _authError.value = null
      when (val res = AuthManager.signInWithEmail(trimmedEmail, password)) {
        is AuthResult.Success -> {
          _authError.value = null
          _sessionMessage.tryEmit("Bienvenido, ${res.user.email ?: "Entrenador"}")
        }
        is AuthResult.Error -> {
          _authError.value = res.message
        }
        else -> Unit
      }
      _isSigningIn.value = false
    }
  }

  fun signUpWithEmail(email: String, password: String) {
    if (_isSigningIn.value) return
    val trimmedEmail = email.trim()
    if (trimmedEmail.isBlank()) {
      _authError.value = "Por favor ingresa un correo electrónico."
      return
    }
    if (!trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
      _authError.value = "Ingresa un correo electrónico válido."
      return
    }
    if (password.isBlank()) {
      _authError.value = "Por favor ingresa una contraseña."
      return
    }
    if (password.length < 6) {
      _authError.value = "La contraseña debe tener al menos 6 caracteres."
      return
    }

    viewModelScope.launch {
      _isSigningIn.value = true
      _authError.value = null
      when (val res = AuthManager.signUpWithEmail(trimmedEmail, password)) {
        is AuthResult.Success -> {
          _authError.value = null
          _sessionMessage.tryEmit("Cuenta creada exitosamente. Bienvenido, ${res.user.email ?: "Entrenador"}")
        }
        is AuthResult.Error -> {
          _authError.value = res.message
        }
        else -> Unit
      }
      _isSigningIn.value = false
    }
  }

  fun sendPasswordResetEmail(email: String) {
    if (_isSigningIn.value) return
    val trimmedEmail = email.trim()
    if (trimmedEmail.isBlank()) {
      _authError.value = "Por favor ingresa tu correo electrónico para enviar el enlace."
      return
    }
    if (!trimmedEmail.contains("@") || !trimmedEmail.contains(".")) {
      _authError.value = "Ingresa un correo electrónico válido para la recuperación."
      return
    }

    viewModelScope.launch {
      _isSigningIn.value = true
      _authError.value = null
      when (val res = AuthManager.sendPasswordResetEmail(trimmedEmail)) {
        AuthResult.PasswordResetSent -> {
          _authError.value = null
          _sessionMessage.tryEmit("Correo de restablecimiento enviado a $trimmedEmail")
        }
        is AuthResult.Error -> {
          _authError.value = res.message
        }
        else -> Unit
      }
      _isSigningIn.value = false
    }
  }

  fun clearAuthError() {
    _authError.value = null
  }

  fun syncProfileWithCloud(
    name: String,
    role: String,
    email: String,
    phone: String,
    bio: String,
    photoUri: String?,
    activeTeamName: String?,
  ) {
    val user = currentUser.value ?: return
    viewModelScope.launch {
      prefsRepo.updateCoachProfile(name, role, email, phone, bio, photoUri)
      cloudRepo.updateCoachProfile(
        uid = user.uid,
        displayName = name,
        role = role,
        email = email,
        phone = phone,
        bio = bio,
        photoUrl = photoUri?.takeIf { it.startsWith("http") },
        activeTeamName = activeTeamName,
      ).onSuccess {
        _sessionMessage.tryEmit("Perfil guardado y sincronizado en la nube")
      }.onFailure { err ->
        _sessionMessage.tryEmit("Guardado localmente; nube pendiente: ${mapFirestoreUserMessage(err)}")
      }
    }
  }

  fun backupToCloud(activeTeamName: String?) {
    val user = currentUser.value ?: return
    if (_isSyncingCloud.value) return
    viewModelScope.launch {
      _isSyncingCloud.value = true
      cloudRepo.uploadCloudBackup(user.uid, db.volleyPulseDao(), activeTeamName)
        .onSuccess { summary ->
          _sessionMessage.tryEmit("Respaldo en la nube completado (${summary.teamCount} equipos)")
        }
        .onFailure { err ->
          _sessionMessage.tryEmit(mapFirestoreUserMessage(err))
        }
      _isSyncingCloud.value = false
    }
  }

  fun restoreFromCloud(backupId: String) {
    val user = currentUser.value ?: return
    if (_isSyncingCloud.value) return
    viewModelScope.launch {
      _isSyncingCloud.value = true
      cloudRepo.restoreCloudBackup(user.uid, backupId, db.volleyPulseDao())
        .onSuccess { count ->
          _sessionMessage.tryEmit("Datos restaurados desde la nube ($count equipos)")
        }
        .onFailure { err ->
          _sessionMessage.tryEmit("Error al restaurar desde la nube: ${mapFirestoreUserMessage(err)}")
        }
      _isSyncingCloud.value = false
    }
  }

  fun deleteCloudBackup(backupId: String) {
    val user = currentUser.value ?: return
    viewModelScope.launch {
      cloudRepo.deleteCloudBackup(user.uid, backupId)
        .onSuccess { _sessionMessage.tryEmit("Respaldo eliminado de la nube") }
        .onFailure { err -> _sessionMessage.tryEmit(mapFirestoreUserMessage(err)) }
    }
  }

  fun signOut(context: Context) {
    if (_isSigningOut.value) return
    viewModelScope.launch {
      _isSigningOut.value = true
      _authError.value = null
      AuthManager.signOut(context)
      silentAttempted = true
      _isSigningOut.value = false
    }
  }
}
