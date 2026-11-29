package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "teams")
data class TeamEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val category: String,
  val branch: String,
  val season: String,
  val coachName: String,
  val description: String = "",
  val crestColorHex: String = "#10B981",
  val crestUri: String? = null,
  val isActive: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "players",
  foreignKeys = [
    ForeignKey(
      entity = TeamEntity::class,
      parentColumns = ["id"],
      childColumns = ["teamId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("teamId")],
)
data class PlayerEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val teamId: Long,
  val fullName: String,
  val jerseyNumber: Int,
  val age: Int,
  val heightCm: Int,
  val weightKg: Int,
  val primaryPosition: String,
  val secondaryPosition: String? = null,
  val dominantHand: String,
  val status: String,
  val isCaptain: Boolean = false,
  val photoUri: String? = null,
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "formations",
  foreignKeys = [
    ForeignKey(
      entity = TeamEntity::class,
      parentColumns = ["id"],
      childColumns = ["teamId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("teamId")],
)
data class FormationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val teamId: Long,
  val name: String,
  val formationType: String,
  val tacticalSystem: String,
  val rotationNumber: String,
  val positionsJson: String, // JSON containing Z1..Z6 playerIds, setterId, captainId, and tacticalCoords
  val isStartingLineup: Boolean = false,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "matches",
  foreignKeys = [
    ForeignKey(
      entity = TeamEntity::class,
      parentColumns = ["id"],
      childColumns = ["teamId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("teamId")],
)
data class MatchEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val teamId: Long,
  val opponentName: String,
  val tournament: String = "Liga",
  val status: String, // PROGRAMADO, EN_VIVO, FINALIZADO
  val setsToWin: Int = 3,
  val pointsPerSet: Int = 25,
  val decidingSetPoints: Int = 15,
  val maxSubsPerSet: Int = 6,
  val maxLiberos: Int = 1,
  val ourSetsWon: Int = 0,
  val opponentSetsWon: Int = 0,
  val currentSetNumber: Int = 1,
  val currentRotation: String = "R1",
  val isOurServe: Boolean = true,
  val lineupJson: String = "{}", // Serialized CourtState
  val scheduledAt: Long = System.currentTimeMillis(),
  val startedAt: Long? = null,
  val finishedAt: Long? = null,
  val durationSeconds: Long = 0L,
  val notes: String = "",
)

@Entity(
  tableName = "match_sets",
  foreignKeys = [
    ForeignKey(
      entity = MatchEntity::class,
      parentColumns = ["id"],
      childColumns = ["matchId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("matchId")],
)
data class MatchSetEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val matchId: Long,
  val setNumber: Int,
  val ourScore: Int = 0,
  val opponentScore: Int = 0,
  val isFinished: Boolean = false,
  val ourTimeouts: Int = 0,
  val opponentTimeouts: Int = 0,
  val subsUsed: Int = 0,
  val startedAt: Long = System.currentTimeMillis(),
  val finishedAt: Long? = null,
)

@Entity(
  tableName = "match_events",
  foreignKeys = [
    ForeignKey(
      entity = MatchEntity::class,
      parentColumns = ["id"],
      childColumns = ["matchId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("matchId"), Index("teamId"), Index("playerId")],
)
data class MatchEventEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val matchId: Long,
  val setNumber: Int,
  val teamId: Long,
  val playerId: Long?,
  val rotationNumber: String,
  val zone: String,
  val actionCategory: String,
  val actionOutcome: String,
  val coordX: Float? = null, // Normalized 0..1 court coordinate when recorded spatially
  val coordY: Float? = null,
  val ourScoreAfter: Int,
  val opponentScoreAfter: Int,
  val isOurServeBefore: Boolean,
  val matchElapsedSeconds: Long = 0L,
  val timestamp: Long = System.currentTimeMillis(),
  val note: String = "",
)

@Entity(
  tableName = "substitutions",
  foreignKeys = [
    ForeignKey(
      entity = MatchEntity::class,
      parentColumns = ["id"],
      childColumns = ["matchId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("matchId")],
)
data class SubstitutionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val matchId: Long,
  val setNumber: Int,
  val playerOutId: Long,
  val playerInId: Long,
  val zone: String,
  val ourScore: Int,
  val opponentScore: Int,
  val matchElapsedSeconds: Long,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "libero_replacements",
  foreignKeys = [
    ForeignKey(
      entity = MatchEntity::class,
      parentColumns = ["id"],
      childColumns = ["matchId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("matchId")],
)
data class LiberoReplacementEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val matchId: Long,
  val setNumber: Int,
  val liberoId: Long,
  val replacedPlayerId: Long,
  val zone: String,
  val isEntry: Boolean,
  val ourScore: Int,
  val opponentScore: Int,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "scouting_reports",
  foreignKeys = [
    ForeignKey(
      entity = TeamEntity::class,
      parentColumns = ["id"],
      childColumns = ["teamId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("teamId")],
)
data class ScoutingReportEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val teamId: Long,
  val opponentName: String,
  val systemOfPlay: String = "Sistema 5-1",
  val setterInfo: String = "",
  val offensiveLeaders: String = "",
  val defensiveLeaders: String = "",
  val servePatterns: String = "",
  val receivePatterns: String = "",
  val rotationNotes: String = "",
  val notes: String = "",
  val playersJson: String = "[]", // Opponent players list
  val zoneStatsJson: String = "{}", // Attack/error frequencies by zone Z1-Z6
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "tactical_plays",
  foreignKeys = [
    ForeignKey(
      entity = TeamEntity::class,
      parentColumns = ["id"],
      childColumns = ["teamId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("teamId")],
)
data class TacticalPlayEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val teamId: Long,
  val title: String,
  val category: String,
  val description: String = "",
  val framesJson: String = "[]", // Multi-step play frames
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "training_sessions",
  foreignKeys = [
    ForeignKey(
      entity = TeamEntity::class,
      parentColumns = ["id"],
      childColumns = ["teamId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("teamId")],
)
data class TrainingSessionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val teamId: Long,
  val title: String,
  val dateMillis: Long = System.currentTimeMillis(),
  val durationMinutes: Int = 90,
  val objectives: String = "",
  val intensity: String = "MEDIA",
  val attendanceJson: String = "{}", // Map<playerId, Boolean>
  val evaluationsJson: String = "{}", // Map<playerId, Int 1..5>
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "training_drills",
  foreignKeys = [
    ForeignKey(
      entity = TrainingSessionEntity::class,
      parentColumns = ["id"],
      childColumns = ["sessionId"],
      onDelete = ForeignKey.CASCADE,
    )
  ],
  indices = [Index("sessionId")],
)
data class TrainingDrillEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val sessionId: Long,
  val name: String,
  val description: String = "",
  val objective: String = "",
  val durationMinutes: Int = 15,
  val intensity: String = "MEDIA",
  val repetitions: String = "3x10",
  val equipment: String = "Balones, Conos",
  val category: String = "TECNICA",
  val orderIndex: Int = 0,
)
