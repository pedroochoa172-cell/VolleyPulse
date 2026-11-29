package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "volleypulse_prefs")

data class UserPreferences(
  val coachName: String = "Entrenador Principal",
  val coachRole: String = "Head Coach",
  val coachEmail: String = "",
  val coachPhone: String = "",
  val coachBio: String = "",
  val coachPhotoUri: String? = null,
  val isDarkTheme: Boolean = true,
  val notificationsEnabled: Boolean = true,
  val defaultSetsToWin: Int = 3,
  val defaultPointsPerSet: Int = 25,
  val defaultDecidingSetPoints: Int = 15,
  val defaultMaxSubsPerSet: Int = 6,
  val defaultMaxLiberos: Int = 1,
  val useMetricUnits: Boolean = true,
  val statsDecimals: Int = 1,
  val showZoneLabelsOnCourt: Boolean = true,
)

class UserPreferencesRepository(private val context: Context) {

  private object Keys {
    val COACH_NAME = stringPreferencesKey("coach_name")
    val COACH_ROLE = stringPreferencesKey("coach_role")
    val COACH_EMAIL = stringPreferencesKey("coach_email")
    val COACH_PHONE = stringPreferencesKey("coach_phone")
    val COACH_BIO = stringPreferencesKey("coach_bio")
    val COACH_PHOTO_URI = stringPreferencesKey("coach_photo_uri")
    val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val DEFAULT_SETS_TO_WIN = intPreferencesKey("default_sets_to_win")
    val DEFAULT_POINTS_PER_SET = intPreferencesKey("default_points_per_set")
    val DEFAULT_DECIDING_SET_POINTS = intPreferencesKey("default_deciding_set_points")
    val DEFAULT_MAX_SUBS = intPreferencesKey("default_max_subs")
    val DEFAULT_MAX_LIBEROS = intPreferencesKey("default_max_liberos")
    val USE_METRIC_UNITS = booleanPreferencesKey("use_metric_units")
    val STATS_DECIMALS = intPreferencesKey("stats_decimals")
    val SHOW_ZONE_LABELS = booleanPreferencesKey("show_zone_labels")
  }

  val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
    UserPreferences(
      coachName = prefs[Keys.COACH_NAME] ?: "Entrenador Principal",
      coachRole = prefs[Keys.COACH_ROLE] ?: "Head Coach",
      coachEmail = prefs[Keys.COACH_EMAIL] ?: "",
      coachPhone = prefs[Keys.COACH_PHONE] ?: "",
      coachBio = prefs[Keys.COACH_BIO] ?: "",
      coachPhotoUri = prefs[Keys.COACH_PHOTO_URI]?.takeIf { it.isNotBlank() },
      isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
      notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
      defaultSetsToWin = prefs[Keys.DEFAULT_SETS_TO_WIN] ?: 3,
      defaultPointsPerSet = prefs[Keys.DEFAULT_POINTS_PER_SET] ?: 25,
      defaultDecidingSetPoints = prefs[Keys.DEFAULT_DECIDING_SET_POINTS] ?: 15,
      defaultMaxSubsPerSet = prefs[Keys.DEFAULT_MAX_SUBS] ?: 6,
      defaultMaxLiberos = prefs[Keys.DEFAULT_MAX_LIBEROS] ?: 1,
      useMetricUnits = prefs[Keys.USE_METRIC_UNITS] ?: true,
      statsDecimals = prefs[Keys.STATS_DECIMALS] ?: 1,
      showZoneLabelsOnCourt = prefs[Keys.SHOW_ZONE_LABELS] ?: true,
    )
  }

  suspend fun updateCoachProfile(
    name: String,
    role: String,
    email: String,
    phone: String,
    bio: String,
    photoUri: String?,
  ) {
    context.dataStore.edit { prefs ->
      prefs[Keys.COACH_NAME] = name
      prefs[Keys.COACH_ROLE] = role
      prefs[Keys.COACH_EMAIL] = email
      prefs[Keys.COACH_PHONE] = phone
      prefs[Keys.COACH_BIO] = bio
      prefs[Keys.COACH_PHOTO_URI] = photoUri ?: ""
    }
  }

  suspend fun updateSettings(
    isDarkTheme: Boolean,
    notificationsEnabled: Boolean,
    defaultSetsToWin: Int,
    defaultPointsPerSet: Int,
    defaultDecidingSetPoints: Int,
    defaultMaxSubsPerSet: Int,
    defaultMaxLiberos: Int,
    useMetricUnits: Boolean,
    statsDecimals: Int,
    showZoneLabelsOnCourt: Boolean,
  ) {
    context.dataStore.edit { prefs ->
      prefs[Keys.IS_DARK_THEME] = isDarkTheme
      prefs[Keys.NOTIFICATIONS_ENABLED] = notificationsEnabled
      prefs[Keys.DEFAULT_SETS_TO_WIN] = defaultSetsToWin
      prefs[Keys.DEFAULT_POINTS_PER_SET] = defaultPointsPerSet
      prefs[Keys.DEFAULT_DECIDING_SET_POINTS] = defaultDecidingSetPoints
      prefs[Keys.DEFAULT_MAX_SUBS] = defaultMaxSubsPerSet
      prefs[Keys.DEFAULT_MAX_LIBEROS] = defaultMaxLiberos
      prefs[Keys.USE_METRIC_UNITS] = useMetricUnits
      prefs[Keys.STATS_DECIMALS] = statsDecimals
      prefs[Keys.SHOW_ZONE_LABELS] = showZoneLabelsOnCourt
    }
  }
}
