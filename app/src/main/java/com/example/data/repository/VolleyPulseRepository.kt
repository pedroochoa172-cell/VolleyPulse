package com.example.data.repository

import com.example.data.local.FormationEntity
import com.example.data.local.LiberoReplacementEntity
import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.data.local.MatchSetEntity
import com.example.data.local.PlayerEntity
import com.example.data.local.ScoutingReportEntity
import com.example.data.local.SubstitutionEntity
import com.example.data.local.TacticalPlayEntity
import com.example.data.local.TeamEntity
import com.example.data.local.TrainingDrillEntity
import com.example.data.local.TrainingSessionEntity
import com.example.data.local.VolleyPulseDao
import com.example.domain.logic.CourtState
import com.example.domain.logic.LiberoLink
import com.example.domain.model.CourtZone
import com.example.domain.model.FormationType
import com.example.domain.model.NormalizedPoint
import com.example.domain.model.RotationNumber
import com.example.domain.model.TacticalSystem
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class VolleyPulseRepository(private val dao: VolleyPulseDao) {

  val allTeams: Flow<List<TeamEntity>> = dao.observeAllTeams()
  val allPlayers: Flow<List<PlayerEntity>> = dao.observeAllPlayers()
  val allMatches: Flow<List<MatchEntity>> = dao.observeAllMatches()
  val allSets: Flow<List<MatchSetEntity>> = dao.observeAllSets()
  val allEvents: Flow<List<MatchEventEntity>> = dao.observeAllEvents()
  val allSubstitutions: Flow<List<SubstitutionEntity>> = dao.observeAllSubstitutions()
  val allLiberoReplacements: Flow<List<LiberoReplacementEntity>> = dao.observeAllLiberoReplacements()
  val allTrainings: Flow<List<TrainingSessionEntity>> = dao.observeAllTrainings()
  val allDrills: Flow<List<TrainingDrillEntity>> = dao.observeAllDrills()

  fun playersForTeam(teamId: Long): Flow<List<PlayerEntity>> = dao.observePlayersForTeam(teamId)
  fun formationsForTeam(teamId: Long): Flow<List<FormationEntity>> = dao.observeFormationsForTeam(teamId)
  fun matchesForTeam(teamId: Long): Flow<List<MatchEntity>> = dao.observeMatchesForTeam(teamId)
  fun observeMatch(matchId: Long): Flow<MatchEntity?> = dao.observeMatch(matchId)
  fun setsForMatch(matchId: Long): Flow<List<MatchSetEntity>> = dao.observeSetsForMatch(matchId)
  fun eventsForMatch(matchId: Long): Flow<List<MatchEventEntity>> = dao.observeEventsForMatch(matchId)
  fun eventsForTeam(teamId: Long): Flow<List<MatchEventEntity>> = dao.observeEventsForTeam(teamId)
  fun subsForMatch(matchId: Long): Flow<List<SubstitutionEntity>> = dao.observeSubstitutionsForMatch(matchId)
  fun liberosForMatch(matchId: Long): Flow<List<LiberoReplacementEntity>> = dao.observeLiberoReplacementsForMatch(matchId)
  fun scoutingForTeam(teamId: Long): Flow<List<ScoutingReportEntity>> = dao.observeScoutingForTeam(teamId)
  fun tacticalPlaysForTeam(teamId: Long): Flow<List<TacticalPlayEntity>> = dao.observeTacticalPlaysForTeam(teamId)
  fun trainingsForTeam(teamId: Long): Flow<List<TrainingSessionEntity>> = dao.observeTrainingsForTeam(teamId)
  fun drillsForSession(sessionId: Long): Flow<List<TrainingDrillEntity>> = dao.observeDrillsForSession(sessionId)

  // Teams
  suspend fun createTeam(team: TeamEntity): Long {
    val existing = dao.getAllTeamsOnce()
    val shouldBeActive = existing.isEmpty() || team.isActive
    val id = dao.insertTeam(team.copy(isActive = shouldBeActive))
    if (shouldBeActive) {
      dao.setActiveTeam(id)
    }
    return id
  }

  suspend fun updateTeam(team: TeamEntity) = dao.updateTeam(team)
  suspend fun deleteTeam(teamId: Long) {
    dao.deleteTeam(teamId)
    val remaining = dao.getAllTeamsOnce()
    if (remaining.isNotEmpty() && remaining.none { it.isActive }) {
      dao.setActiveTeam(remaining.first().id)
    }
  }
  suspend fun setActiveTeam(teamId: Long) = dao.setActiveTeam(teamId)

  // Players
  suspend fun savePlayer(player: PlayerEntity): Long {
    val id = if (player.id == 0L) dao.insertPlayer(player) else {
      dao.updatePlayer(player)
      player.id
    }
    if (player.isCaptain) {
      dao.setTeamCaptain(player.teamId, id)
    }
    return id
  }
  suspend fun deletePlayer(playerId: Long) = dao.deletePlayer(playerId)

  // Formations
  suspend fun saveFormation(formation: FormationEntity): Long = dao.insertFormation(formation)
  suspend fun deleteFormation(formationId: Long) = dao.deleteFormation(formationId)

  // Matches
  suspend fun createMatch(match: MatchEntity): Long {
    val matchId = dao.insertMatch(match)
    dao.insertMatchSet(MatchSetEntity(matchId = matchId, setNumber = 1))
    return matchId
  }

  suspend fun updateMatch(match: MatchEntity) = dao.updateMatch(match)
  suspend fun getMatchOnce(matchId: Long): MatchEntity? = dao.getMatchOnce(matchId)
  suspend fun deleteMatch(matchId: Long) = dao.deleteMatch(matchId)

  suspend fun insertMatchSet(matchSet: MatchSetEntity): Long = dao.insertMatchSet(matchSet)
  suspend fun updateMatchSet(matchSet: MatchSetEntity) = dao.updateMatchSet(matchSet)

  // Events
  suspend fun insertMatchEvent(event: MatchEventEntity): Long = dao.insertMatchEvent(event)
  suspend fun updateMatchEvent(event: MatchEventEntity) = dao.updateMatchEvent(event)
  suspend fun deleteMatchEvent(event: MatchEventEntity) = dao.deleteMatchEvent(event)

  // Substitutions & Libero
  suspend fun insertSubstitution(sub: SubstitutionEntity): Long = dao.insertSubstitution(sub)
  suspend fun insertLiberoReplacement(rep: LiberoReplacementEntity): Long = dao.insertLiberoReplacement(rep)

  // Scouting
  suspend fun saveScoutingReport(report: ScoutingReportEntity): Long = dao.insertScoutingReport(report)
  suspend fun deleteScoutingReport(reportId: Long) = dao.deleteScoutingReport(reportId)

  // Tactical Plays
  suspend fun saveTacticalPlay(play: TacticalPlayEntity): Long = dao.insertTacticalPlay(play)
  suspend fun deleteTacticalPlay(playId: Long) = dao.deleteTacticalPlay(playId)

  // Trainings & Drills
  suspend fun saveTrainingSession(session: TrainingSessionEntity): Long = dao.insertTrainingSession(session)
  suspend fun deleteTrainingSession(sessionId: Long) = dao.deleteTrainingSession(sessionId)
  suspend fun saveDrill(drill: TrainingDrillEntity): Long = dao.insertDrill(drill)
  suspend fun deleteDrill(drillId: Long) = dao.deleteDrill(drillId)

  // Snapshot helpers for backup
  suspend fun getDao(): VolleyPulseDao = dao

  companion object {
    fun encodeCourtState(state: CourtState): String {
      val root = JSONObject()
      val zones = JSONObject()
      state.zoneAssignments.forEach { (zone, pid) ->
        if (pid != null) zones.put(zone.code, pid)
      }
      root.put("zones", zones)
      root.put("rotation", state.rotation.code)
      root.put("isOurServe", state.isOurServe)
      if (state.setterId != null) root.put("setterId", state.setterId)
      if (state.captainId != null) root.put("captainId", state.captainId)
      root.put("maxLiberos", state.maxLiberos)
      root.put("subsUsed", state.subsUsedThisSet)
      root.put("maxSubs", state.maxSubsPerSet)
      root.put("formation", state.activeFormation.name)
      root.put("system", state.tacticalSystem.name)

      val libArr = JSONArray()
      state.activeLiberos.forEach { link ->
        libArr.put(JSONObject().apply {
          put("liberoId", link.liberoId)
          put("replacedPlayerId", link.replacedPlayerId)
          put("zone", link.zone.code)
        })
      }
      root.put("activeLiberos", libArr)

      val tacObj = JSONObject()
      state.tacticalPositions.forEach { (zone, pt) ->
        tacObj.put(zone.code, JSONObject().apply {
          put("x", pt.x.toDouble())
          put("y", pt.y.toDouble())
        })
      }
      root.put("tacticalPositions", tacObj)
      return root.toString()
    }

    fun decodeCourtState(json: String?): CourtState {
      if (json.isNullOrBlank() || json == "{}") return CourtState()
      return try {
        val root = JSONObject(json)
        val zonesJson = root.optJSONObject("zones")
        val zones = CourtZone.entries.associateWith { zone ->
          if (zonesJson != null && zonesJson.has(zone.code)) zonesJson.optLong(zone.code).takeIf { it > 0 } else null
        }
        val rotation = runCatching { RotationNumber.valueOf(root.optString("rotation", "R1")) }
          .getOrDefault(RotationNumber.R1)
        val isOurServe = root.optBoolean("isOurServe", true)
        val setterId = if (root.has("setterId")) root.optLong("setterId").takeIf { it > 0 } else null
        val captainId = if (root.has("captainId")) root.optLong("captainId").takeIf { it > 0 } else null
        val maxLiberos = root.optInt("maxLiberos", 1)
        val subsUsed = root.optInt("subsUsed", 0)
        val maxSubs = root.optInt("maxSubs", 6)
        val formation = runCatching { FormationType.valueOf(root.optString("formation")) }
          .getOrDefault(FormationType.SISTEMA_5_1)
        val system = runCatching { TacticalSystem.valueOf(root.optString("system")) }
          .getOrDefault(TacticalSystem.SYSTEM_5_1)

        val libList = mutableListOf<LiberoLink>()
        val libArr = root.optJSONArray("activeLiberos")
        if (libArr != null) {
          for (i in 0 until libArr.length()) {
            val obj = libArr.optJSONObject(i) ?: continue
            val zone = runCatching { CourtZone.valueOf(obj.optString("zone")) }.getOrNull() ?: continue
            libList.add(
              LiberoLink(
                liberoId = obj.optLong("liberoId"),
                replacedPlayerId = obj.optLong("replacedPlayerId"),
                zone = zone,
              )
            )
          }
        }

        val tacJson = root.optJSONObject("tacticalPositions")
        val tacMap = CourtZone.entries.associateWith { zone ->
          val ptObj = tacJson?.optJSONObject(zone.code)
          if (ptObj != null) {
            NormalizedPoint(
              x = ptObj.optDouble("x", zone.defaultNormX.toDouble()).toFloat(),
              y = ptObj.optDouble("y", zone.defaultNormY.toDouble()).toFloat(),
            )
          } else {
            NormalizedPoint(zone.defaultNormX, zone.defaultNormY)
          }
        }

        CourtState(
          zoneAssignments = zones,
          rotation = rotation,
          isOurServe = isOurServe,
          setterId = setterId,
          captainId = captainId,
          activeLiberos = libList,
          maxLiberos = maxLiberos,
          subsUsedThisSet = subsUsed,
          maxSubsPerSet = maxSubs,
          tacticalPositions = tacMap,
          activeFormation = formation,
          tacticalSystem = system,
        )
      } catch (_: Exception) {
        CourtState()
      }
    }
  }
}
