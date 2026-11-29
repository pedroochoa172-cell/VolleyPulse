package com.example.data.export

import android.content.Context
import android.net.Uri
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
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {

  suspend fun createFullBackupJson(dao: VolleyPulseDao): String {
    val root = JSONObject()
    root.put("app", "VolleyPulse")
    root.put("version", 1)
    root.put("exportedAt", System.currentTimeMillis())

    root.put("teams", JSONArray().apply {
      dao.getAllTeamsOnce().forEach { t ->
        put(JSONObject().apply {
          put("id", t.id)
          put("name", t.name)
          put("category", t.category)
          put("branch", t.branch)
          put("season", t.season)
          put("coachName", t.coachName)
          put("description", t.description)
          put("crestColorHex", t.crestColorHex)
          put("crestUri", t.crestUri ?: JSONObject.NULL)
          put("isActive", t.isActive)
          put("createdAt", t.createdAt)
        })
      }
    })

    root.put("players", JSONArray().apply {
      dao.getAllPlayersOnce().forEach { p ->
        put(JSONObject().apply {
          put("id", p.id)
          put("teamId", p.teamId)
          put("fullName", p.fullName)
          put("jerseyNumber", p.jerseyNumber)
          put("age", p.age)
          put("heightCm", p.heightCm)
          put("weightKg", p.weightKg)
          put("primaryPosition", p.primaryPosition)
          put("secondaryPosition", p.secondaryPosition ?: JSONObject.NULL)
          put("dominantHand", p.dominantHand)
          put("status", p.status)
          put("isCaptain", p.isCaptain)
          put("photoUri", p.photoUri ?: JSONObject.NULL)
          put("notes", p.notes)
          put("createdAt", p.createdAt)
        })
      }
    })

    root.put("formations", JSONArray().apply {
      dao.getAllFormationsOnce().forEach { f ->
        put(JSONObject().apply {
          put("id", f.id)
          put("teamId", f.teamId)
          put("name", f.name)
          put("formationType", f.formationType)
          put("tacticalSystem", f.tacticalSystem)
          put("rotationNumber", f.rotationNumber)
          put("positionsJson", f.positionsJson)
          put("isStartingLineup", f.isStartingLineup)
          put("updatedAt", f.updatedAt)
        })
      }
    })

    root.put("matches", JSONArray().apply {
      dao.getAllMatchesOnce().forEach { m ->
        put(JSONObject().apply {
          put("id", m.id)
          put("teamId", m.teamId)
          put("opponentName", m.opponentName)
          put("tournament", m.tournament)
          put("status", m.status)
          put("setsToWin", m.setsToWin)
          put("pointsPerSet", m.pointsPerSet)
          put("decidingSetPoints", m.decidingSetPoints)
          put("maxSubsPerSet", m.maxSubsPerSet)
          put("maxLiberos", m.maxLiberos)
          put("ourSetsWon", m.ourSetsWon)
          put("opponentSetsWon", m.opponentSetsWon)
          put("currentSetNumber", m.currentSetNumber)
          put("currentRotation", m.currentRotation)
          put("isOurServe", m.isOurServe)
          put("lineupJson", m.lineupJson)
          put("scheduledAt", m.scheduledAt)
          put("startedAt", m.startedAt ?: JSONObject.NULL)
          put("finishedAt", m.finishedAt ?: JSONObject.NULL)
          put("durationSeconds", m.durationSeconds)
          put("notes", m.notes)
        })
      }
    })

    root.put("match_sets", JSONArray().apply {
      dao.getAllSetsOnce().forEach { s ->
        put(JSONObject().apply {
          put("id", s.id)
          put("matchId", s.matchId)
          put("setNumber", s.setNumber)
          put("ourScore", s.ourScore)
          put("opponentScore", s.opponentScore)
          put("isFinished", s.isFinished)
          put("ourTimeouts", s.ourTimeouts)
          put("opponentTimeouts", s.opponentTimeouts)
          put("subsUsed", s.subsUsed)
          put("startedAt", s.startedAt)
          put("finishedAt", s.finishedAt ?: JSONObject.NULL)
        })
      }
    })

    root.put("match_events", JSONArray().apply {
      dao.getAllEventsOnce().forEach { e ->
        put(JSONObject().apply {
          put("id", e.id)
          put("matchId", e.matchId)
          put("setNumber", e.setNumber)
          put("teamId", e.teamId)
          put("playerId", e.playerId ?: JSONObject.NULL)
          put("rotationNumber", e.rotationNumber)
          put("zone", e.zone)
          put("actionCategory", e.actionCategory)
          put("actionOutcome", e.actionOutcome)
          put("coordX", e.coordX?.toDouble() ?: JSONObject.NULL)
          put("coordY", e.coordY?.toDouble() ?: JSONObject.NULL)
          put("ourScoreAfter", e.ourScoreAfter)
          put("opponentScoreAfter", e.opponentScoreAfter)
          put("isOurServeBefore", e.isOurServeBefore)
          put("matchElapsedSeconds", e.matchElapsedSeconds)
          put("timestamp", e.timestamp)
          put("note", e.note)
        })
      }
    })

    root.put("substitutions", JSONArray().apply {
      dao.getAllSubstitutionsOnce().forEach { sub ->
        put(JSONObject().apply {
          put("id", sub.id)
          put("matchId", sub.matchId)
          put("setNumber", sub.setNumber)
          put("playerOutId", sub.playerOutId)
          put("playerInId", sub.playerInId)
          put("zone", sub.zone)
          put("ourScore", sub.ourScore)
          put("opponentScore", sub.opponentScore)
          put("matchElapsedSeconds", sub.matchElapsedSeconds)
          put("timestamp", sub.timestamp)
        })
      }
    })

    root.put("libero_replacements", JSONArray().apply {
      dao.getAllLiberoReplacementsOnce().forEach { l ->
        put(JSONObject().apply {
          put("id", l.id)
          put("matchId", l.matchId)
          put("setNumber", l.setNumber)
          put("liberoId", l.liberoId)
          put("replacedPlayerId", l.replacedPlayerId)
          put("zone", l.zone)
          put("isEntry", l.isEntry)
          put("ourScore", l.ourScore)
          put("opponentScore", l.opponentScore)
          put("timestamp", l.timestamp)
        })
      }
    })

    root.put("scouting_reports", JSONArray().apply {
      dao.getAllScoutingOnce().forEach { r ->
        put(JSONObject().apply {
          put("id", r.id)
          put("teamId", r.teamId)
          put("opponentName", r.opponentName)
          put("systemOfPlay", r.systemOfPlay)
          put("setterInfo", r.setterInfo)
          put("offensiveLeaders", r.offensiveLeaders)
          put("defensiveLeaders", r.defensiveLeaders)
          put("servePatterns", r.servePatterns)
          put("receivePatterns", r.receivePatterns)
          put("rotationNotes", r.rotationNotes)
          put("notes", r.notes)
          put("playersJson", r.playersJson)
          put("zoneStatsJson", r.zoneStatsJson)
          put("updatedAt", r.updatedAt)
        })
      }
    })

    root.put("tactical_plays", JSONArray().apply {
      dao.getAllTacticalPlaysOnce().forEach { p ->
        put(JSONObject().apply {
          put("id", p.id)
          put("teamId", p.teamId)
          put("title", p.title)
          put("category", p.category)
          put("description", p.description)
          put("framesJson", p.framesJson)
          put("updatedAt", p.updatedAt)
        })
      }
    })

    root.put("training_sessions", JSONArray().apply {
      dao.getAllTrainingsOnce().forEach { t ->
        put(JSONObject().apply {
          put("id", t.id)
          put("teamId", t.teamId)
          put("title", t.title)
          put("dateMillis", t.dateMillis)
          put("durationMinutes", t.durationMinutes)
          put("objectives", t.objectives)
          put("intensity", t.intensity)
          put("attendanceJson", t.attendanceJson)
          put("evaluationsJson", t.evaluationsJson)
          put("notes", t.notes)
          put("createdAt", t.createdAt)
        })
      }
    })

    root.put("training_drills", JSONArray().apply {
      dao.getAllDrillsOnce().forEach { d ->
        put(JSONObject().apply {
          put("id", d.id)
          put("sessionId", d.sessionId)
          put("name", d.name)
          put("description", d.description)
          put("objective", d.objective)
          put("durationMinutes", d.durationMinutes)
          put("intensity", d.intensity)
          put("repetitions", d.repetitions)
          put("equipment", d.equipment)
          put("category", d.category)
          put("orderIndex", d.orderIndex)
        })
      }
    })

    return root.toString(2)
  }

  suspend fun restoreFromUri(context: Context, uri: Uri, dao: VolleyPulseDao): Result<Int> {
    return try {
      val jsonText = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        ?: return Result.failure(IllegalStateException("No se pudo leer el archivo seleccionado."))
      restoreFromJsonText(jsonText, dao)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun restoreFromJsonText(jsonText: String, dao: VolleyPulseDao): Result<Int> {
    return try {
      val root = JSONObject(jsonText)
      if (root.optString("app") != "VolleyPulse") {
        return Result.failure(IllegalArgumentException("El archivo no es un respaldo válido de VolleyPulse."))
      }

      val teams = buildList {
        val arr = root.optJSONArray("teams") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            TeamEntity(
              id = o.getLong("id"),
              name = o.getString("name"),
              category = o.optString("category", ""),
              branch = o.optString("branch", "Mixto"),
              season = o.optString("season", "2026"),
              coachName = o.optString("coachName", ""),
              description = o.optString("description", ""),
              crestColorHex = o.optString("crestColorHex", "#10B981"),
              crestUri = o.optString("crestUri").takeIf { it.isNotBlank() && it != "null" },
              isActive = o.optBoolean("isActive", false),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        }
      }

      val players = buildList {
        val arr = root.optJSONArray("players") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            PlayerEntity(
              id = o.getLong("id"),
              teamId = o.getLong("teamId"),
              fullName = o.getString("fullName"),
              jerseyNumber = o.getInt("jerseyNumber"),
              age = o.optInt("age", 18),
              heightCm = o.optInt("heightCm", 180),
              weightKg = o.optInt("weightKg", 75),
              primaryPosition = o.getString("primaryPosition"),
              secondaryPosition = o.optString("secondaryPosition").takeIf { it.isNotBlank() && it != "null" },
              dominantHand = o.optString("dominantHand", "DERECHA"),
              status = o.optString("status", "TITULAR"),
              isCaptain = o.optBoolean("isCaptain", false),
              photoUri = o.optString("photoUri").takeIf { it.isNotBlank() && it != "null" },
              notes = o.optString("notes", ""),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        }
      }

      val formations = buildList {
        val arr = root.optJSONArray("formations") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            FormationEntity(
              id = o.getLong("id"),
              teamId = o.getLong("teamId"),
              name = o.getString("name"),
              formationType = o.getString("formationType"),
              tacticalSystem = o.getString("tacticalSystem"),
              rotationNumber = o.getString("rotationNumber"),
              positionsJson = o.getString("positionsJson"),
              isStartingLineup = o.optBoolean("isStartingLineup", false),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        }
      }

      val matches = buildList {
        val arr = root.optJSONArray("matches") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            MatchEntity(
              id = o.getLong("id"),
              teamId = o.getLong("teamId"),
              opponentName = o.getString("opponentName"),
              tournament = o.optString("tournament", "Liga"),
              status = o.getString("status"),
              setsToWin = o.optInt("setsToWin", 3),
              pointsPerSet = o.optInt("pointsPerSet", 25),
              decidingSetPoints = o.optInt("decidingSetPoints", 15),
              maxSubsPerSet = o.optInt("maxSubsPerSet", 6),
              maxLiberos = o.optInt("maxLiberos", 1),
              ourSetsWon = o.optInt("ourSetsWon", 0),
              opponentSetsWon = o.optInt("opponentSetsWon", 0),
              currentSetNumber = o.optInt("currentSetNumber", 1),
              currentRotation = o.optString("currentRotation", "R1"),
              isOurServe = o.optBoolean("isOurServe", true),
              lineupJson = o.optString("lineupJson", "{}"),
              scheduledAt = o.optLong("scheduledAt", System.currentTimeMillis()),
              startedAt = if (o.isNull("startedAt")) null else o.optLong("startedAt"),
              finishedAt = if (o.isNull("finishedAt")) null else o.optLong("finishedAt"),
              durationSeconds = o.optLong("durationSeconds", 0L),
              notes = o.optString("notes", ""),
            )
          )
        }
      }

      val sets = buildList {
        val arr = root.optJSONArray("match_sets") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            MatchSetEntity(
              id = o.getLong("id"),
              matchId = o.getLong("matchId"),
              setNumber = o.getInt("setNumber"),
              ourScore = o.optInt("ourScore", 0),
              opponentScore = o.optInt("opponentScore", 0),
              isFinished = o.optBoolean("isFinished", false),
              ourTimeouts = o.optInt("ourTimeouts", 0),
              opponentTimeouts = o.optInt("opponentTimeouts", 0),
              subsUsed = o.optInt("subsUsed", 0),
              startedAt = o.optLong("startedAt", System.currentTimeMillis()),
              finishedAt = if (o.isNull("finishedAt")) null else o.optLong("finishedAt"),
            )
          )
        }
      }

      val events = buildList {
        val arr = root.optJSONArray("match_events") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            MatchEventEntity(
              id = o.getLong("id"),
              matchId = o.getLong("matchId"),
              setNumber = o.getInt("setNumber"),
              teamId = o.getLong("teamId"),
              playerId = if (o.isNull("playerId")) null else o.optLong("playerId"),
              rotationNumber = o.getString("rotationNumber"),
              zone = o.getString("zone"),
              actionCategory = o.getString("actionCategory"),
              actionOutcome = o.getString("actionOutcome"),
              coordX = if (o.isNull("coordX")) null else o.optDouble("coordX").toFloat(),
              coordY = if (o.isNull("coordY")) null else o.optDouble("coordY").toFloat(),
              ourScoreAfter = o.getInt("ourScoreAfter"),
              opponentScoreAfter = o.getInt("opponentScoreAfter"),
              isOurServeBefore = o.optBoolean("isOurServeBefore", true),
              matchElapsedSeconds = o.optLong("matchElapsedSeconds", 0L),
              timestamp = o.optLong("timestamp", System.currentTimeMillis()),
              note = o.optString("note", ""),
            )
          )
        }
      }

      val subs = buildList {
        val arr = root.optJSONArray("substitutions") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            SubstitutionEntity(
              id = o.getLong("id"),
              matchId = o.getLong("matchId"),
              setNumber = o.getInt("setNumber"),
              playerOutId = o.getLong("playerOutId"),
              playerInId = o.getLong("playerInId"),
              zone = o.getString("zone"),
              ourScore = o.getInt("ourScore"),
              opponentScore = o.getInt("opponentScore"),
              matchElapsedSeconds = o.optLong("matchElapsedSeconds", 0L),
              timestamp = o.optLong("timestamp", System.currentTimeMillis()),
            )
          )
        }
      }

      val liberos = buildList {
        val arr = root.optJSONArray("libero_replacements") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            LiberoReplacementEntity(
              id = o.getLong("id"),
              matchId = o.getLong("matchId"),
              setNumber = o.getInt("setNumber"),
              liberoId = o.getLong("liberoId"),
              replacedPlayerId = o.getLong("replacedPlayerId"),
              zone = o.getString("zone"),
              isEntry = o.optBoolean("isEntry", true),
              ourScore = o.getInt("ourScore"),
              opponentScore = o.getInt("opponentScore"),
              timestamp = o.optLong("timestamp", System.currentTimeMillis()),
            )
          )
        }
      }

      val scouting = buildList {
        val arr = root.optJSONArray("scouting_reports") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            ScoutingReportEntity(
              id = o.getLong("id"),
              teamId = o.getLong("teamId"),
              opponentName = o.getString("opponentName"),
              systemOfPlay = o.optString("systemOfPlay", "Sistema 5-1"),
              setterInfo = o.optString("setterInfo", ""),
              offensiveLeaders = o.optString("offensiveLeaders", ""),
              defensiveLeaders = o.optString("defensiveLeaders", ""),
              servePatterns = o.optString("servePatterns", ""),
              receivePatterns = o.optString("receivePatterns", ""),
              rotationNotes = o.optString("rotationNotes", ""),
              notes = o.optString("notes", ""),
              playersJson = o.optString("playersJson", "[]"),
              zoneStatsJson = o.optString("zoneStatsJson", "{}"),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        }
      }

      val plays = buildList {
        val arr = root.optJSONArray("tactical_plays") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            TacticalPlayEntity(
              id = o.getLong("id"),
              teamId = o.getLong("teamId"),
              title = o.getString("title"),
              category = o.getString("category"),
              description = o.optString("description", ""),
              framesJson = o.optString("framesJson", "[]"),
              updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
            )
          )
        }
      }

      val trainings = buildList {
        val arr = root.optJSONArray("training_sessions") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            TrainingSessionEntity(
              id = o.getLong("id"),
              teamId = o.getLong("teamId"),
              title = o.getString("title"),
              dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
              durationMinutes = o.optInt("durationMinutes", 90),
              objectives = o.optString("objectives", ""),
              intensity = o.optString("intensity", "MEDIA"),
              attendanceJson = o.optString("attendanceJson", "{}"),
              evaluationsJson = o.optString("evaluationsJson", "{}"),
              notes = o.optString("notes", ""),
              createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
          )
        }
      }

      val drills = buildList {
        val arr = root.optJSONArray("training_drills") ?: JSONArray()
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            TrainingDrillEntity(
              id = o.getLong("id"),
              sessionId = o.getLong("sessionId"),
              name = o.getString("name"),
              description = o.optString("description", ""),
              objective = o.optString("objective", ""),
              durationMinutes = o.optInt("durationMinutes", 15),
              intensity = o.optString("intensity", "MEDIA"),
              repetitions = o.optString("repetitions", "3x10"),
              equipment = o.optString("equipment", ""),
              category = o.optString("category", "TECNICA"),
              orderIndex = o.optInt("orderIndex", 0),
            )
          )
        }
      }

      dao.restoreBackup(teams, players, formations, matches, sets, events, subs, liberos, scouting, plays, trainings, drills)
      Result.success(teams.size)
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
