package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.export.ReportDocumentData
import com.example.data.export.ReportTable
import com.example.data.local.LiberoReplacementEntity
import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.data.local.MatchSetEntity
import com.example.data.local.PlayerEntity
import com.example.data.local.ScoutingReportEntity
import com.example.data.local.SubstitutionEntity
import com.example.data.local.TeamEntity
import com.example.data.local.TrainingSessionEntity
import com.example.domain.logic.StatsCalculator
import com.example.domain.model.ActionCategory
import com.example.domain.model.ActionOutcome
import com.example.domain.model.MatchStatus
import com.example.domain.model.PlayerStatSummary
import com.example.domain.model.RotationStatSummary
import com.example.domain.model.TeamStatSummary
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatMatchDate
import com.example.ui.theme.VolleyTheme
import org.json.JSONArray
import org.json.JSONObject

private enum class HistoryResultFilter(val label: String) {
  TODOS("Todos"),
  VICTORIAS("Victorias"),
  DERROTAS("Derrotas"),
  PENDIENTES("En curso / Prog."),
}

@Composable
fun HistoryScreen(
  teams: List<TeamEntity>,
  activeTeam: TeamEntity?,
  players: List<PlayerEntity>,
  matches: List<MatchEntity>,
  sets: List<MatchSetEntity>,
  events: List<MatchEventEntity>,
  substitutions: List<SubstitutionEntity>,
  liberoReplacements: List<LiberoReplacementEntity>,
  trainings: List<TrainingSessionEntity>,
  onOpenMatch: (Long) -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var seasonFilter by remember { mutableStateOf("Todas") }
  var playerFilterId by remember { mutableStateOf<Long?>(null) }
  var resultFilter by remember { mutableStateOf(HistoryResultFilter.TODOS) }

  val seasons = remember(teams) {
    listOf("Todas") + teams.map { it.season }.filter { it.isNotBlank() }.distinct()
  }

  val filteredMatches = remember(matches, teams, searchQuery, seasonFilter, playerFilterId, resultFilter, events) {
    matches.filter { m ->
      val mTeam = teams.firstOrNull { it.id == m.teamId }
      val okSeason = seasonFilter == "Todas" || mTeam?.season == seasonFilter
      val okSearch = searchQuery.isBlank() ||
        m.opponentName.contains(searchQuery, ignoreCase = true) ||
        m.tournament.contains(searchQuery, ignoreCase = true)
      val okPlayer = playerFilterId == null || events.any { it.matchId == m.id && it.playerId == playerFilterId }
      val okResult = when (resultFilter) {
        HistoryResultFilter.TODOS -> true
        HistoryResultFilter.VICTORIAS -> m.status == MatchStatus.FINALIZADO.name && m.ourSetsWon > m.opponentSetsWon
        HistoryResultFilter.DERROTAS -> m.status == MatchStatus.FINALIZADO.name && m.ourSetsWon < m.opponentSetsWon
        HistoryResultFilter.PENDIENTES -> m.status != MatchStatus.FINALIZADO.name
      }
      okSeason && okSearch && okPlayer && okResult
    }
  }

  val playerMap = remember(players) { players.associateBy { it.id } }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(title = "Historial Completo")
      Spacer(Modifier.height(6.dp))
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Filtrar por rival o torneo...") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(Modifier.height(8.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(HistoryResultFilter.entries) { rf ->
          FilterChip(selected = resultFilter == rf, onClick = { resultFilter = rf }, label = { Text(rf.label) })
        }
      }
      if (seasons.size > 2) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(seasons) { s ->
            FilterChip(selected = seasonFilter == s, onClick = { seasonFilter = s }, label = { Text("Temp. $s") })
          }
        }
      }
      if (players.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(selected = playerFilterId == null, onClick = { playerFilterId = null }, label = { Text("Todos jugadores") })
          }
          items(players) { p ->
            FilterChip(selected = playerFilterId == p.id, onClick = { playerFilterId = p.id }, label = { Text("#${p.jerseyNumber}") })
          }
        }
      }
    }

    item {
      SectionHeader(title = "Partidos (${filteredMatches.size})")
    }

    if (filteredMatches.isEmpty()) {
      item {
        EmptyStateBanner(
          title = "Sin registros coincidentes",
          message = "No se encontraron partidos para los filtros seleccionados.",
        )
      }
    } else {
      items(filteredMatches, key = { it.id }) { m ->
        val mSets = sets.filter { it.matchId == m.id }.sortedBy { it.setNumber }
        val mSubs = substitutions.filter { it.matchId == m.id }
        val mLibs = liberoReplacements.filter { it.matchId == m.id }
        val mEvents = events.filter { it.matchId == m.id }

        PulseCard(onClick = { onOpenMatch(m.id) }) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${activeTeam?.name ?: "Equipo"} vs ${m.opponentName}", style = MaterialTheme.typography.titleMedium)
              Text("${m.tournament} • ${formatMatchDate(m.scheduledAt)}", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textMuted)
            }
            StatusPill(
              text = "${m.ourSetsWon} - ${m.opponentSetsWon}",
              color = if (m.ourSetsWon >= m.opponentSetsWon) VolleyTheme.colors.success else VolleyTheme.colors.danger,
            )
          }
          Spacer(Modifier.height(6.dp))
          Text(
            "Sets: ${mSets.joinToString(" | ") { "S${it.setNumber}: ${it.ourScore}-${it.opponentScore}" }.ifBlank { "—" }}",
            style = MaterialTheme.typography.bodySmall,
            color = VolleyTheme.colors.textSecondary,
          )
          Text(
            "Eventos: ${mEvents.size} • Cambios: ${mSubs.size} • Líbero: ${mLibs.size} • Rot. actual: ${m.currentRotation}",
            style = MaterialTheme.typography.labelSmall,
            color = VolleyTheme.colors.textMuted,
          )
          if (mSubs.isNotEmpty()) {
            val subTxt = mSubs.take(3).joinToString(", ") { s ->
              val pOut = playerMap[s.playerOutId]?.jerseyNumber ?: "?"
              val pIn = playerMap[s.playerInId]?.jerseyNumber ?: "?"
              "#$pOut↔#$pIn(S${s.setNumber})"
            }
            Text("Sustituciones: $subTxt", style = MaterialTheme.typography.labelSmall, color = VolleyTheme.colors.info)
          }
        }
      }
    }

    item {
      SectionHeader(title = "Entrenamientos (${trainings.size})")
    }
    if (trainings.isEmpty()) {
      item {
        PulseCard { Text("Sin entrenamientos en el historial.", color = VolleyTheme.colors.textMuted) }
      }
    } else {
      items(trainings, key = { "tr_hist_${it.id}" }) { tr ->
        PulseCard {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
              Text(tr.title, style = MaterialTheme.typography.titleSmall)
              Text("${formatMatchDate(tr.dateMillis)} • ${tr.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textMuted)
            }
            StatusPill(text = tr.intensity, color = VolleyTheme.colors.warning)
          }
        }
      }
    }
    item { Spacer(Modifier.height(24.dp)) }
  }
}

enum class ReportType(val label: String) {
  EQUIPO("General del Equipo"),
  JUGADOR("Individual de Jugador"),
  PARTIDO("De Partido"),
  SET("Por Set"),
  ROTACION("Por Rotación (R1–R6)"),
  ATAQUE("De Ataque"),
  RECEPCION("De Recepción"),
  SAQUE("De Saque"),
  SCOUTING("De Scouting"),
  ENTRENAMIENTOS("De Entrenamientos"),
}

@Composable
fun ReportsScreen(
  activeTeam: TeamEntity?,
  players: List<PlayerEntity>,
  matches: List<MatchEntity>,
  sets: List<MatchSetEntity>,
  events: List<MatchEventEntity>,
  scoutingReports: List<ScoutingReportEntity>,
  trainings: List<TrainingSessionEntity>,
  teamStats: TeamStatSummary,
  rotationStats: List<RotationStatSummary>,
  playerStatsMap: Map<Long, PlayerStatSummary>,
  statsDecimals: Int,
  onExportPdf: (ReportDocumentData, String) -> Unit,
  onExportCsv: (ReportDocumentData, String) -> Unit,
  onExportJson: (String, String) -> Unit,
  onExportPng: (String, List<MatchEventEntity>) -> Unit,
) {
  var selectedType by remember { mutableStateOf(ReportType.EQUIPO) }
  var selectedPlayerId by remember { mutableStateOf(players.firstOrNull()?.id) }
  var selectedMatchId by remember { mutableStateOf(matches.firstOrNull()?.id) }

  val teamName = activeTeam?.name ?: "Sin Equipo"

  val docData = remember(
    selectedType,
    selectedPlayerId,
    selectedMatchId,
    teamName,
    players,
    matches,
    sets,
    events,
    scoutingReports,
    trainings,
    teamStats,
    rotationStats,
    playerStatsMap,
  ) {
    buildReportDocument(
      type = selectedType,
      teamName = teamName,
      players = players,
      selectedPlayer = players.firstOrNull { it.id == selectedPlayerId } ?: players.firstOrNull(),
      matches = matches,
      selectedMatch = matches.firstOrNull { it.id == selectedMatchId } ?: matches.firstOrNull(),
      sets = sets,
      events = events,
      scoutingReports = scoutingReports,
      trainings = trainings,
      teamStats = teamStats,
      rotationStats = rotationStats,
      playerStatsMap = playerStatsMap,
      decimals = statsDecimals,
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(title = "Centro de Reportes y Exportación")
      Spacer(Modifier.height(6.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(ReportType.entries) { rt ->
          FilterChip(
            selected = selectedType == rt,
            onClick = { selectedType = rt },
            label = { Text(rt.label) },
          )
        }
      }
    }

    if (selectedType == ReportType.JUGADOR && players.isNotEmpty()) {
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(players) { p ->
            FilterChip(
              selected = (selectedPlayerId ?: players.first().id) == p.id,
              onClick = { selectedPlayerId = p.id },
              label = { Text("#${p.jerseyNumber} ${p.fullName.substringBefore(" ")}") },
            )
          }
        }
      }
    }

    if ((selectedType == ReportType.PARTIDO || selectedType == ReportType.SET) && matches.isNotEmpty()) {
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(matches) { m ->
            FilterChip(
              selected = (selectedMatchId ?: matches.first().id) == m.id,
              onClick = { selectedMatchId = m.id },
              label = { Text("vs ${m.opponentName}") },
            )
          }
        }
      }
    }

    // Export Buttons (PDF, CSV, JSON, PNG)
    item {
      PulseCard {
        Text("Exportar Reporte", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = { onExportPdf(docData, "volleypulse_${selectedType.name.lowercase()}") },
            modifier = Modifier.weight(1f).testTag("export_pdf_button"),
          ) {
            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("PDF")
          }
          OutlinedButton(
            onClick = { onExportCsv(docData, "volleypulse_${selectedType.name.lowercase()}") },
            modifier = Modifier.weight(1f).testTag("export_csv_button"),
          ) {
            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("CSV")
          }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(
            onClick = {
              val json = reportToJson(docData)
              onExportJson("volleypulse_${selectedType.name.lowercase()}", json)
            },
            modifier = Modifier.weight(1f).testTag("export_json_button"),
          ) {
            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("JSON")
          }
          OutlinedButton(
            onClick = {
              onExportPng(docData.title, events.filter { it.coordX != null && it.coordY != null })
            },
            modifier = Modifier.weight(1f).testTag("export_png_button"),
          ) {
            Text("PNG Mapa")
          }
        }
      }
    }

    // Report Preview
    item {
      PulseCard {
        Text(docData.title, style = MaterialTheme.typography.titleLarge)
        Text("${docData.teamName} • ${docData.subtitle}", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textMuted)
        Spacer(Modifier.height(10.dp))
        docData.kpis.forEach { (k, v) ->
          Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(k, style = MaterialTheme.typography.bodyMedium, color = VolleyTheme.colors.textSecondary)
            Text(v, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
          }
        }
      }
    }

    items(docData.tables) { table ->
      PulseCard {
        Text(table.title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(table.headers.joinToString("  |  "), style = MaterialTheme.typography.labelMedium, color = VolleyTheme.colors.info)
        Spacer(Modifier.height(4.dp))
        if (table.rows.isEmpty()) {
          Text("Sin registros disponibles", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textMuted)
        } else {
          table.rows.forEach { row ->
            Text(row.joinToString("  |  "), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 2.dp))
          }
        }
      }
    }
    item { Spacer(Modifier.height(24.dp)) }
  }
}

private fun buildReportDocument(
  type: ReportType,
  teamName: String,
  players: List<PlayerEntity>,
  selectedPlayer: PlayerEntity?,
  matches: List<MatchEntity>,
  selectedMatch: MatchEntity?,
  sets: List<MatchSetEntity>,
  events: List<MatchEventEntity>,
  scoutingReports: List<ScoutingReportEntity>,
  trainings: List<TrainingSessionEntity>,
  teamStats: TeamStatSummary,
  rotationStats: List<RotationStatSummary>,
  playerStatsMap: Map<Long, PlayerStatSummary>,
  decimals: Int,
): ReportDocumentData {
  return when (type) {
    ReportType.EQUIPO -> ReportDocumentData(
      title = "Reporte General del Equipo",
      subtitle = "Resumen de temporada y plantilla",
      teamName = teamName,
      kpis = listOf(
        "Partidos" to "${teamStats.finishedMatches} (${teamStats.wins}G-${teamStats.losses}P)",
        "% Victorias" to StatsCalculator.formatPercent(teamStats.winPercent, decimals),
        "Efec. Ataque" to StatsCalculator.formatPercent(teamStats.attackEfficiencyPercent, decimals),
        "Efec. Recepción" to StatsCalculator.formatPercent(teamStats.receptionEfficiencyPercent, decimals),
      ),
      tables = listOf(
        ReportTable(
          title = "Plantilla (${players.size})",
          headers = listOf("#", "Jugador", "Pos", "Pts", "Atq%"),
          rows = players.map { p ->
            val st = playerStatsMap[p.id]
            listOf("#${p.jerseyNumber}", p.fullName, p.primaryPosition.take(4), "${st?.totalPoints ?: 0}", StatsCalculator.formatPercent(st?.attackEfficiencyPercent, decimals))
          },
        ),
      ),
    )
    ReportType.JUGADOR -> {
      val st = selectedPlayer?.let { playerStatsMap[it.id] }
      ReportDocumentData(
        title = "Reporte Individual de Jugador",
        subtitle = selectedPlayer?.let { "#${it.jerseyNumber} ${it.fullName}" } ?: "Sin jugador",
        teamName = teamName,
        kpis = listOf(
          "Partidos" to "${st?.matchesPlayed ?: 0}",
          "Puntos" to "${st?.totalPoints ?: 0}",
          "Efec. Ataque" to StatsCalculator.formatPercent(st?.attackEfficiencyPercent, decimals),
          "Efec. Recep." to StatsCalculator.formatPercent(st?.receptionEfficiencyPercent, decimals),
        ),
        tables = listOf(
          ReportTable(
            title = "Detalle de Fundamentos",
            headers = listOf("Fundamento", "Total", "Positivos/Pts", "Errores", "Efec."),
            rows = listOf(
              listOf("Ataque", "${st?.attacksTotal ?: 0}", "${st?.attackPoints ?: 0}", "${(st?.attackErrors ?: 0) + (st?.attackBlocked ?: 0)}", StatsCalculator.formatPercent(st?.attackEfficiencyPercent, decimals)),
              listOf("Saque", "${st?.servesTotal ?: 0}", "${st?.serveAces ?: 0}", "${st?.serveErrors ?: 0}", StatsCalculator.formatPercent(st?.serveEfficiencyPercent, decimals)),
              listOf("Recepción", "${st?.receptionsTotal ?: 0}", "${(st?.receptionPerfect ?: 0) + (st?.receptionPositive ?: 0)}", "${st?.receptionErrors ?: 0}", StatsCalculator.formatPercent(st?.receptionEfficiencyPercent, decimals)),
              listOf("Bloqueo", "${st?.blocksTotal ?: 0}", "${st?.blockPoints ?: 0}", "${st?.blockErrors ?: 0}", "—"),
              listOf("Defensa", "${st?.defensesTotal ?: 0}", "${st?.defensePositive ?: 0}", "${st?.defenseErrors ?: 0}", "—"),
            ),
          )
        ),
      )
    }
    ReportType.PARTIDO -> {
      val mEvents = if (selectedMatch != null) events.filter { it.matchId == selectedMatch.id } else emptyList()
      val mStats = StatsCalculator.calculateTeamStats(listOfNotNull(selectedMatch), mEvents)
      ReportDocumentData(
        title = "Reporte de Partido",
        subtitle = selectedMatch?.let { "vs ${it.opponentName} (${it.ourSetsWon}-${it.opponentSetsWon})" } ?: "Sin partido",
        teamName = teamName,
        kpis = listOf(
          "Marcador Sets" to "${selectedMatch?.ourSetsWon ?: 0}-${selectedMatch?.opponentSetsWon ?: 0}",
          "Puntos" to "${mStats.totalPointsScored}",
          "Efec. Ataque" to StatsCalculator.formatPercent(mStats.attackEfficiencyPercent, decimals),
          "Efec. Recep." to StatsCalculator.formatPercent(mStats.receptionEfficiencyPercent, decimals),
        ),
        tables = listOf(
          ReportTable(
            title = "Marcador por Sets",
            headers = listOf("Set", "Nuestro", "Rival", "Cambios"),
            rows = sets.filter { it.matchId == selectedMatch?.id }.map { s ->
              listOf("Set ${s.setNumber}", "${s.ourScore}", "${s.opponentScore}", "${s.subsUsed}")
            },
          )
        ),
      )
    }
    ReportType.SET -> {
      val mSets = sets.filter { it.matchId == selectedMatch?.id }
      val mEvents = events.filter { it.matchId == selectedMatch?.id }
      ReportDocumentData(
        title = "Reporte por Set",
        subtitle = selectedMatch?.let { "vs ${it.opponentName}" } ?: "Sin partido",
        teamName = teamName,
        kpis = listOf("Sets jugados" to "${mSets.size}", "Eventos" to "${mEvents.size}"),
        tables = listOf(
          ReportTable(
            title = "Rendimiento por Set",
            headers = listOf("Set", "Marcador", "Ataques", "Aces", "Errores"),
            rows = mSets.map { s ->
              val se = mEvents.filter { it.setNumber == s.setNumber }
              listOf(
                "S${s.setNumber}",
                "${s.ourScore}-${s.opponentScore}",
                "${se.count { it.actionCategory == ActionCategory.ATAQUE.name }}",
                "${se.count { it.actionOutcome == ActionOutcome.SAQUE_ACE.name }}",
                "${se.count { runCatching { ActionOutcome.valueOf(it.actionOutcome).isError }.getOrDefault(false) }}",
              )
            },
          )
        ),
      )
    }
    ReportType.ROTACION -> ReportDocumentData(
      title = "Reporte por Rotación (R1–R6)",
      subtitle = "Side-out, Break Point y Eficiencia",
      teamName = teamName,
      kpis = emptyList(),
      tables = listOf(
        ReportTable(
          title = "Estadísticas R1–R6",
          headers = listOf("Rot.", "Pts G/P", "SideOut%", "Break%", "Atq%"),
          rows = rotationStats.map { r ->
            listOf(
              r.rotation.code,
              "${r.pointsScored}/${r.pointsConceded}",
              StatsCalculator.formatPercent(r.sideOutPercent, decimals),
              StatsCalculator.formatPercent(r.breakPointPercent, decimals),
              StatsCalculator.formatPercent(r.attackEfficiencyPercent, decimals),
            )
          },
        )
      ),
    )
    ReportType.ATAQUE -> ReportDocumentData(
      title = "Reporte de Ataque",
      subtitle = "Distribución por jugador",
      teamName = teamName,
      kpis = listOf(
        "Ataques Totales" to "${teamStats.attacksTotal}",
        "Efectividad" to StatsCalculator.formatPercent(teamStats.attackEfficiencyPercent, decimals),
      ),
      tables = listOf(
        ReportTable(
          title = "Ataque por Jugador",
          headers = listOf("Jugador", "Tot", "Pts", "Err/Bloq", "Efec%"),
          rows = players.map { p ->
            val st = playerStatsMap[p.id]
            listOf("#${p.jerseyNumber} ${p.fullName.take(10)}", "${st?.attacksTotal ?: 0}", "${st?.attackPoints ?: 0}", "${(st?.attackErrors ?: 0) + (st?.attackBlocked ?: 0)}", StatsCalculator.formatPercent(st?.attackEfficiencyPercent, decimals))
          },
        )
      ),
    )
    ReportType.RECEPCION -> ReportDocumentData(
      title = "Reporte de Recepción",
      subtitle = "Calidad y efectividad por jugador",
      teamName = teamName,
      kpis = listOf(
        "Recepciones" to "${teamStats.receptionsTotal}",
        "Efectividad" to StatsCalculator.formatPercent(teamStats.receptionEfficiencyPercent, decimals),
      ),
      tables = listOf(
        ReportTable(
          title = "Recepción por Jugador",
          headers = listOf("Jugador", "Tot", "++/+", "Err", "Efec%"),
          rows = players.map { p ->
            val st = playerStatsMap[p.id]
            listOf("#${p.jerseyNumber} ${p.fullName.take(10)}", "${st?.receptionsTotal ?: 0}", "${(st?.receptionPerfect ?: 0) + (st?.receptionPositive ?: 0)}", "${st?.receptionErrors ?: 0}", StatsCalculator.formatPercent(st?.receptionEfficiencyPercent, decimals))
          },
        )
      ),
    )
    ReportType.SAQUE -> ReportDocumentData(
      title = "Reporte de Saque",
      subtitle = "Aces, presión y errores",
      teamName = teamName,
      kpis = listOf(
        "Saques Totales" to "${teamStats.servesTotal}",
        "Efectividad" to StatsCalculator.formatPercent(teamStats.serveEfficiencyPercent, decimals),
      ),
      tables = listOf(
        ReportTable(
          title = "Saque por Jugador",
          headers = listOf("Jugador", "Tot", "Ace", "Err", "Efec%"),
          rows = players.map { p ->
            val st = playerStatsMap[p.id]
            listOf("#${p.jerseyNumber} ${p.fullName.take(10)}", "${st?.servesTotal ?: 0}", "${st?.serveAces ?: 0}", "${st?.serveErrors ?: 0}", StatsCalculator.formatPercent(st?.serveEfficiencyPercent, decimals))
          },
        )
      ),
    )
    ReportType.SCOUTING -> ReportDocumentData(
      title = "Reporte de Scouting",
      subtitle = "Análisis de rivales registrados",
      teamName = teamName,
      kpis = listOf("Rivales analizados" to "${scoutingReports.size}"),
      tables = listOf(
        ReportTable(
          title = "Rivales",
          headers = listOf("Rival", "Sistema", "Colocador", "Ofensiva"),
          rows = scoutingReports.map { r ->
            listOf(r.opponentName, r.systemOfPlay, r.setterInfo.ifBlank { "—" }, r.offensiveLeaders.ifBlank { "—" })
          },
        )
      ),
    )
    ReportType.ENTRENAMIENTOS -> ReportDocumentData(
      title = "Reporte de Entrenamientos",
      subtitle = "Planificación y carga semanal",
      teamName = teamName,
      kpis = listOf("Sesiones" to "${trainings.size}", "Minutos totales" to "${trainings.sumOf { it.durationMinutes }}"),
      tables = listOf(
        ReportTable(
          title = "Historial de Sesiones",
          headers = listOf("Título", "Fecha", "Duración", "Intensidad"),
          rows = trainings.map { t ->
            listOf(t.title, formatMatchDate(t.dateMillis), "${t.durationMinutes}m", t.intensity)
          },
        )
      ),
    )
  }
}

private fun reportToJson(doc: ReportDocumentData): String {
  val root = JSONObject()
  root.put("title", doc.title)
  root.put("team", doc.teamName)
  root.put("subtitle", doc.subtitle)
  root.put("kpis", JSONObject().apply { doc.kpis.forEach { (k, v) -> put(k, v) } })
  root.put("tables", JSONArray().apply {
    doc.tables.forEach { t ->
      put(JSONObject().apply {
        put("title", t.title)
        put("headers", JSONArray(t.headers))
        put("rows", JSONArray().apply { t.rows.forEach { r -> put(JSONArray(r)) } })
      })
    }
  })
  return root.toString(2)
}
