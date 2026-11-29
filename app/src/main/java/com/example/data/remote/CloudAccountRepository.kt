package com.example.data.remote

import android.os.Build
import com.example.BuildConfig
import com.example.data.export.BackupManager
import com.example.data.local.VolleyPulseDao
import com.example.data.preferences.UserPreferences
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CloudAccountRepository(
  private val firestore: FirebaseFirestore,
) {

  private fun userDoc(uid: String) = firestore.collection("users").document(uid)
  private fun backupsCol(uid: String) = userDoc(uid).collection("cloud_backups")
  private fun sessionLogsCol(uid: String) = userDoc(uid).collection("session_logs")

  fun observeUserProfile(uid: String): Flow<CloudUiState<CloudUserProfile?>> = callbackFlow {
    trySend(CloudUiState.Loading)
    val registration = userDoc(uid).addSnapshotListener { snapshot, error ->
      if (error != null) {
        trySend(CloudUiState.Error(mapFirestoreUserMessage(error), error))
        return@addSnapshotListener
      }
      val profile = snapshot?.toObject(
        CloudUserProfile::class.java,
        ServerTimestampBehavior.ESTIMATE,
      )
      trySend(CloudUiState.Success(profile))
    }
    awaitClose { registration.remove() }
  }

  fun observeCloudBackups(uid: String): Flow<CloudUiState<List<CloudBackupSummary>>> = callbackFlow {
    trySend(CloudUiState.Loading)
    val registration = backupsCol(uid)
      .orderBy("syncedAt", Query.Direction.DESCENDING)
      .limit(10)
      .addSnapshotListener { snapshots, error ->
        if (error != null) {
          trySend(CloudUiState.Error(mapFirestoreUserMessage(error), error))
          return@addSnapshotListener
        }
        val list = snapshots?.documents?.mapNotNull { doc ->
          doc.toObject(CloudBackupSummary::class.java, ServerTimestampBehavior.ESTIMATE)
        }.orEmpty()
        trySend(CloudUiState.Success(list))
      }
    awaitClose { registration.remove() }
  }

  fun observeSessionLogs(uid: String): Flow<CloudUiState<List<CloudSessionLog>>> = callbackFlow {
    trySend(CloudUiState.Loading)
    val registration = sessionLogsCol(uid)
      .orderBy("createdAt", Query.Direction.DESCENDING)
      .limit(12)
      .addSnapshotListener { snapshots, error ->
        if (error != null) {
          trySend(CloudUiState.Error(mapFirestoreUserMessage(error), error))
          return@addSnapshotListener
        }
        val list = snapshots?.documents?.mapNotNull { doc ->
          doc.toObject(CloudSessionLog::class.java, ServerTimestampBehavior.ESTIMATE)
        }.orEmpty()
        trySend(CloudUiState.Success(list))
      }
    awaitClose { registration.remove() }
  }

  suspend fun ensureUserProfileOnSignIn(
    user: FirebaseUser,
    localPrefs: UserPreferences,
    activeTeamName: String?,
  ): Result<CloudUserProfile> {
    val uid = user.uid
    val path = "users/$uid"
    return try {
      val docRef = userDoc(uid)
      val snap = docRef.get().await()
      val resolvedName = (user.displayName?.takeIf { it.isNotBlank() }
        ?: localPrefs.coachName.takeIf { it.isNotBlank() }
        ?: "Entrenador").take(100)
      val resolvedEmail = (user.email ?: localPrefs.coachEmail).take(150)
      val resolvedPhoto = user.photoUrl?.toString()?.take(500) ?: localPrefs.coachPhotoUri?.take(500)

      if (!snap.exists()) {
        val payload = mapOf(
          "uid" to uid,
          "displayName" to resolvedName,
          "email" to resolvedEmail,
          "photoUrl" to resolvedPhoto,
          "coachRole" to localPrefs.coachRole.ifBlank { "Head Coach" }.take(80),
          "phone" to localPrefs.coachPhone.take(40),
          "bio" to localPrefs.coachBio.take(500),
          "activeTeamName" to activeTeamName?.take(100),
          "lastLoginAt" to FieldValue.serverTimestamp(),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        docRef.set(payload).await()
      } else {
        val updateMap = mapOf(
          "displayName" to (snap.getString("displayName")?.takeIf { it.isNotBlank() } ?: resolvedName),
          "email" to resolvedEmail,
          "photoUrl" to (resolvedPhoto ?: snap.getString("photoUrl")),
          "activeTeamName" to (activeTeamName?.take(100) ?: snap.getString("activeTeamName")),
          "lastLoginAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        docRef.update(updateMap).await()
      }

      logSessionEvent(uid, "SIGN_IN")

      val refreshed = docRef.get().await()
      val profile = refreshed.toObject(CloudUserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
        ?: CloudUserProfile(
          id = uid,
          uid = uid,
          displayName = resolvedName,
          email = resolvedEmail,
          photoUrl = resolvedPhoto,
          coachRole = localPrefs.coachRole,
          phone = localPrefs.coachPhone,
          bio = localPrefs.coachBio,
          activeTeamName = activeTeamName,
        )
      Result.success(profile)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.WRITE, path) }
      Result.failure(e)
    }
  }

  suspend fun updateCoachProfile(
    uid: String,
    displayName: String,
    role: String,
    email: String,
    phone: String,
    bio: String,
    photoUrl: String?,
    activeTeamName: String?,
  ): Result<Unit> {
    val path = "users/$uid"
    return try {
      val docRef = userDoc(uid)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        val payload = mapOf(
          "uid" to uid,
          "displayName" to displayName.take(100),
          "email" to email.take(150),
          "photoUrl" to photoUrl?.takeIf { it.isNotBlank() }?.take(500),
          "coachRole" to role.take(80),
          "phone" to phone.take(40),
          "bio" to bio.take(500),
          "activeTeamName" to activeTeamName?.take(100),
          "lastLoginAt" to FieldValue.serverTimestamp(),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        docRef.set(payload).await()
      } else {
        val updateMap = mapOf(
          "displayName" to displayName.take(100),
          "email" to email.take(150),
          "photoUrl" to photoUrl?.takeIf { it.isNotBlank() }?.take(500),
          "coachRole" to role.take(80),
          "phone" to phone.take(40),
          "bio" to bio.take(500),
          "activeTeamName" to activeTeamName?.take(100),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        docRef.update(updateMap).await()
      }
      logSessionEvent(uid, "PROFILE_UPDATE")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.UPDATE, path) }
      Result.failure(e)
    }
  }

  suspend fun uploadCloudBackup(
    uid: String,
    dao: VolleyPulseDao,
    activeTeamName: String?,
  ): Result<CloudBackupSummary> {
    val backupId = "backup_${System.currentTimeMillis()}"
    val path = "users/$uid/cloud_backups/$backupId"
    return try {
      val json = BackupManager.createFullBackupJson(dao)
      require(json.length <= 900_000) {
        "El respaldo excede el tamaño máximo permitido para sincronización directa."
      }
      val teams = dao.getAllTeamsOnce().size
      val players = dao.getAllPlayersOnce().size
      val matches = dao.getAllMatchesOnce().size
      val stamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
      val title = if (!activeTeamName.isNullOrBlank()) {
        "$activeTeamName • $stamp"
      } else {
        "Respaldo Club • $stamp"
      }.take(120)
      val device = deviceLabel()

      val payload = mapOf(
        "ownerUid" to uid,
        "title" to title,
        "deviceLabel" to device,
        "teamCount" to teams,
        "playerCount" to players,
        "matchCount" to matches,
        "payloadJson" to json,
        "syncedAt" to FieldValue.serverTimestamp(),
      )
      backupsCol(uid).document(backupId).set(payload).await()
      logSessionEvent(uid, "CLOUD_SYNC")

      Result.success(
        CloudBackupSummary(
          id = backupId,
          ownerUid = uid,
          title = title,
          deviceLabel = device,
          teamCount = teams,
          playerCount = players,
          matchCount = matches,
          payloadJson = json,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.CREATE, path) }
      Result.failure(e)
    }
  }

  suspend fun restoreCloudBackup(
    uid: String,
    backupId: String,
    dao: VolleyPulseDao,
  ): Result<Int> {
    val path = "users/$uid/cloud_backups/$backupId"
    return try {
      val snap = backupsCol(uid).document(backupId).get().await()
      val payloadJson = snap.getString("payloadJson")
        ?: return Result.failure(IllegalStateException("El respaldo en la nube no contiene datos."))
      val result = BackupManager.restoreFromJsonText(payloadJson, dao)
      if (result.isSuccess) {
        logSessionEvent(uid, "CLOUD_RESTORE")
      }
      result
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.GET, path) }
      Result.failure(e)
    }
  }

  suspend fun deleteCloudBackup(uid: String, backupId: String): Result<Unit> {
    val path = "users/$uid/cloud_backups/$backupId"
    return try {
      backupsCol(uid).document(backupId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.DELETE, path) }
      Result.failure(e)
    }
  }

  private suspend fun logSessionEvent(uid: String, eventType: String) {
    val path = "users/$uid/session_logs"
    try {
      val data = mapOf(
        "ownerUid" to uid,
        "provider" to "google.com",
        "deviceName" to deviceLabel(),
        "appVersion" to BuildConfig.VERSION_NAME.ifBlank { "1.0" }.take(30),
        "eventType" to eventType,
        "createdAt" to FieldValue.serverTimestamp(),
      )
      sessionLogsCol(uid).add(data).await()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      // Audit log failure must not block user sign-in or cloud backup actions
    }
  }

  private fun deviceLabel(): String {
    val manufacturer = Build.MANUFACTURER.orEmpty().trim()
    val model = Build.MODEL.orEmpty().trim()
    return "$manufacturer $model".trim().ifBlank { "Dispositivo Android" }.take(80)
  }
}
