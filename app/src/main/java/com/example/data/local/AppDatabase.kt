package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    TeamEntity::class,
    PlayerEntity::class,
    FormationEntity::class,
    MatchEntity::class,
    MatchSetEntity::class,
    MatchEventEntity::class,
    SubstitutionEntity::class,
    LiberoReplacementEntity::class,
    ScoutingReportEntity::class,
    TacticalPlayEntity::class,
    TrainingSessionEntity::class,
    TrainingDrillEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun volleyPulseDao(): VolleyPulseDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "volleypulse.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
