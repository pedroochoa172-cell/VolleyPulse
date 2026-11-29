package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VolleyPulseDao {

  // Teams
  @Query("SELECT * FROM teams ORDER BY isActive DESC, createdAt DESC")
  fun observeAllTeams(): Flow<List<TeamEntity>>

  @Query("SELECT * FROM teams ORDER BY isActive DESC, createdAt DESC")
  suspend fun getAllTeamsOnce(): List<TeamEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTeam(team: TeamEntity): Long

  @Update
  suspend fun updateTeam(team: TeamEntity)

  @Query("DELETE FROM teams WHERE id = :teamId")
  suspend fun deleteTeam(teamId: Long)

  @Query("UPDATE teams SET isActive = (id = :teamId)")
  suspend fun setActiveTeam(teamId: Long)

  // Players
  @Query("SELECT * FROM players WHERE teamId = :teamId ORDER BY jerseyNumber ASC, fullName ASC")
  fun observePlayersForTeam(teamId: Long): Flow<List<PlayerEntity>>

  @Query("SELECT * FROM players ORDER BY teamId ASC, jerseyNumber ASC")
  fun observeAllPlayers(): Flow<List<PlayerEntity>>

  @Query("SELECT * FROM players ORDER BY id ASC")
  suspend fun getAllPlayersOnce(): List<PlayerEntity>

  @Query("SELECT * FROM players WHERE id = :playerId")
  fun observePlayer(playerId: Long): Flow<PlayerEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPlayer(player: PlayerEntity): Long

  @Update
  suspend fun updatePlayer(player: PlayerEntity)

  @Query("DELETE FROM players WHERE id = :playerId")
  suspend fun deletePlayer(playerId: Long)

  @Query("UPDATE players SET isCaptain = (id = :captainId) WHERE teamId = :teamId")
  suspend fun setTeamCaptain(teamId: Long, captainId: Long)

  // Formations & Lineups
  @Query("SELECT * FROM formations WHERE teamId = :teamId ORDER BY isStartingLineup DESC, updatedAt DESC")
  fun observeFormationsForTeam(teamId: Long): Flow<List<FormationEntity>>

  @Query("SELECT * FROM formations ORDER BY id ASC")
  suspend fun getAllFormationsOnce(): List<FormationEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFormation(formation: FormationEntity): Long

  @Update
  suspend fun updateFormation(formation: FormationEntity)

  @Query("DELETE FROM formations WHERE id = :formationId")
  suspend fun deleteFormation(formationId: Long)

  // Matches
  @Query("SELECT * FROM matches WHERE teamId = :teamId ORDER BY scheduledAt DESC, id DESC")
  fun observeMatchesForTeam(teamId: Long): Flow<List<MatchEntity>>

  @Query("SELECT * FROM matches ORDER BY scheduledAt DESC, id DESC")
  fun observeAllMatches(): Flow<List<MatchEntity>>

  @Query("SELECT * FROM matches ORDER BY id ASC")
  suspend fun getAllMatchesOnce(): List<MatchEntity>

  @Query("SELECT * FROM matches WHERE id = :matchId")
  fun observeMatch(matchId: Long): Flow<MatchEntity?>

  @Query("SELECT * FROM matches WHERE id = :matchId")
  suspend fun getMatchOnce(matchId: Long): MatchEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMatch(match: MatchEntity): Long

  @Update
  suspend fun updateMatch(match: MatchEntity)

  @Query("DELETE FROM matches WHERE id = :matchId")
  suspend fun deleteMatch(matchId: Long)

  // Match Sets
  @Query("SELECT * FROM match_sets WHERE matchId = :matchId ORDER BY setNumber ASC")
  fun observeSetsForMatch(matchId: Long): Flow<List<MatchSetEntity>>

  @Query("SELECT * FROM match_sets ORDER BY matchId ASC, setNumber ASC")
  fun observeAllSets(): Flow<List<MatchSetEntity>>

  @Query("SELECT * FROM match_sets ORDER BY id ASC")
  suspend fun getAllSetsOnce(): List<MatchSetEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMatchSet(matchSet: MatchSetEntity): Long

  @Update
  suspend fun updateMatchSet(matchSet: MatchSetEntity)

  // Match Events
  @Query("SELECT * FROM match_events WHERE teamId = :teamId ORDER BY timestamp DESC")
  fun observeEventsForTeam(teamId: Long): Flow<List<MatchEventEntity>>

  @Query("SELECT * FROM match_events WHERE matchId = :matchId ORDER BY timestamp DESC, id DESC")
  fun observeEventsForMatch(matchId: Long): Flow<List<MatchEventEntity>>

  @Query("SELECT * FROM match_events ORDER BY timestamp DESC")
  fun observeAllEvents(): Flow<List<MatchEventEntity>>

  @Query("SELECT * FROM match_events ORDER BY id ASC")
  suspend fun getAllEventsOnce(): List<MatchEventEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMatchEvent(event: MatchEventEntity): Long

  @Update
  suspend fun updateMatchEvent(event: MatchEventEntity)

  @Delete
  suspend fun deleteMatchEvent(event: MatchEventEntity)

  @Query("DELETE FROM match_events WHERE id = :eventId")
  suspend fun deleteMatchEventById(eventId: Long)

  // Substitutions & Libero Replacements
  @Query("SELECT * FROM substitutions WHERE matchId = :matchId ORDER BY timestamp DESC")
  fun observeSubstitutionsForMatch(matchId: Long): Flow<List<SubstitutionEntity>>

  @Query("SELECT * FROM substitutions ORDER BY timestamp DESC")
  fun observeAllSubstitutions(): Flow<List<SubstitutionEntity>>

  @Query("SELECT * FROM substitutions ORDER BY id ASC")
  suspend fun getAllSubstitutionsOnce(): List<SubstitutionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSubstitution(sub: SubstitutionEntity): Long

  @Query("SELECT * FROM libero_replacements WHERE matchId = :matchId ORDER BY timestamp DESC")
  fun observeLiberoReplacementsForMatch(matchId: Long): Flow<List<LiberoReplacementEntity>>

  @Query("SELECT * FROM libero_replacements ORDER BY timestamp DESC")
  fun observeAllLiberoReplacements(): Flow<List<LiberoReplacementEntity>>

  @Query("SELECT * FROM libero_replacements ORDER BY id ASC")
  suspend fun getAllLiberoReplacementsOnce(): List<LiberoReplacementEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLiberoReplacement(replacement: LiberoReplacementEntity): Long

  // Scouting
  @Query("SELECT * FROM scouting_reports WHERE teamId = :teamId ORDER BY updatedAt DESC")
  fun observeScoutingForTeam(teamId: Long): Flow<List<ScoutingReportEntity>>

  @Query("SELECT * FROM scouting_reports ORDER BY id ASC")
  suspend fun getAllScoutingOnce(): List<ScoutingReportEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertScoutingReport(report: ScoutingReportEntity): Long

  @Update
  suspend fun updateScoutingReport(report: ScoutingReportEntity)

  @Query("DELETE FROM scouting_reports WHERE id = :reportId")
  suspend fun deleteScoutingReport(reportId: Long)

  // Tactical Plays
  @Query("SELECT * FROM tactical_plays WHERE teamId = :teamId ORDER BY updatedAt DESC")
  fun observeTacticalPlaysForTeam(teamId: Long): Flow<List<TacticalPlayEntity>>

  @Query("SELECT * FROM tactical_plays ORDER BY id ASC")
  suspend fun getAllTacticalPlaysOnce(): List<TacticalPlayEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTacticalPlay(play: TacticalPlayEntity): Long

  @Update
  suspend fun updateTacticalPlay(play: TacticalPlayEntity)

  @Query("DELETE FROM tactical_plays WHERE id = :playId")
  suspend fun deleteTacticalPlay(playId: Long)

  // Trainings & Drills
  @Query("SELECT * FROM training_sessions WHERE teamId = :teamId ORDER BY dateMillis DESC")
  fun observeTrainingsForTeam(teamId: Long): Flow<List<TrainingSessionEntity>>

  @Query("SELECT * FROM training_sessions ORDER BY dateMillis DESC")
  fun observeAllTrainings(): Flow<List<TrainingSessionEntity>>

  @Query("SELECT * FROM training_sessions ORDER BY id ASC")
  suspend fun getAllTrainingsOnce(): List<TrainingSessionEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTrainingSession(session: TrainingSessionEntity): Long

  @Update
  suspend fun updateTrainingSession(session: TrainingSessionEntity)

  @Query("DELETE FROM training_sessions WHERE id = :sessionId")
  suspend fun deleteTrainingSession(sessionId: Long)

  @Query("SELECT * FROM training_drills WHERE sessionId = :sessionId ORDER BY orderIndex ASC, id ASC")
  fun observeDrillsForSession(sessionId: Long): Flow<List<TrainingDrillEntity>>

  @Query("SELECT * FROM training_drills ORDER BY orderIndex ASC, id ASC")
  fun observeAllDrills(): Flow<List<TrainingDrillEntity>>

  @Query("SELECT * FROM training_drills ORDER BY id ASC")
  suspend fun getAllDrillsOnce(): List<TrainingDrillEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDrill(drill: TrainingDrillEntity): Long

  @Update
  suspend fun updateDrill(drill: TrainingDrillEntity)

  @Query("DELETE FROM training_drills WHERE id = :drillId")
  suspend fun deleteDrill(drillId: Long)

  // Clear all data for backup restoration
  @Query("DELETE FROM teams")
  suspend fun clearAllTeamsCascade()

  @Transaction
  suspend fun restoreBackup(
    teams: List<TeamEntity>,
    players: List<PlayerEntity>,
    formations: List<FormationEntity>,
    matches: List<MatchEntity>,
    sets: List<MatchSetEntity>,
    events: List<MatchEventEntity>,
    subs: List<SubstitutionEntity>,
    liberos: List<LiberoReplacementEntity>,
    scouting: List<ScoutingReportEntity>,
    plays: List<TacticalPlayEntity>,
    trainings: List<TrainingSessionEntity>,
    drills: List<TrainingDrillEntity>,
  ) {
    clearAllTeamsCascade()
    teams.forEach { insertTeam(it) }
    players.forEach { insertPlayer(it) }
    formations.forEach { insertFormation(it) }
    matches.forEach { insertMatch(it) }
    sets.forEach { insertMatchSet(it) }
    events.forEach { insertMatchEvent(it) }
    subs.forEach { insertSubstitution(it) }
    liberos.forEach { insertLiberoReplacement(it) }
    scouting.forEach { insertScoutingReport(it) }
    plays.forEach { insertTacticalPlay(it) }
    trainings.forEach { insertTrainingSession(it) }
    drills.forEach { insertDrill(it) }
  }
}
