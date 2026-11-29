package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
  @DocumentId val id: String = "",
  val uid: String = "",
  val displayName: String = "",
  val email: String = "",
  val photoUrl: String? = null,
  val coachRole: String = "Head Coach",
  val phone: String = "",
  val bio: String = "",
  val activeTeamName: String? = null,
  @ServerTimestamp val lastLoginAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudBackupSummary(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val title: String = "",
  val deviceLabel: String = "",
  val teamCount: Int = 0,
  val playerCount: Int = 0,
  val matchCount: Int = 0,
  val payloadJson: String = "",
  @ServerTimestamp val syncedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudSessionLog(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val provider: String = "google.com",
  val deviceName: String = "",
  val appVersion: String = "1.0",
  val eventType: String = "SIGN_IN",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

sealed interface CloudUiState<out T> {
  data object Loading : CloudUiState<Nothing>
  data class Success<T>(val data: T) : CloudUiState<T>
  data class Error(val message: String, val cause: Throwable? = null) : CloudUiState<Nothing>
}
