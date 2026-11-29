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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.data.local.MatchSetEntity
import com.example.data.local.PlayerEntity
import com.example.domain.logic.StatsCalculator
import com.example.domain.model.ActionCategory
import com.example.domain.model.ActionOutcome
import com.example.domain.model.CourtZone
import com.example.domain.model.PlayerStatSummary
import com.example.domain.model.RotationNumber
import com.example.domain.model.RotationStatSummary
import com.example.domain.model.TeamStatSummary
import com.example.ui.components.BarChartEntry
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.HorizontalBarChart
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.VolleyTheme

private enum class StatsTab(val label: String) {
  COLECTIVAS("Colectivas"),
  ATAQUE("Ataque"),
  SAQUE("Saque"),
  RECEPCION("Recepción"),
  BLOQUEO_DEFENSA("Bloqueo/Def."),
  COMPARACION("Comparar"),
}

@Composable
fun StatsScreen(
  players: List<PlayerEntity>,
  matches: List<MatchEntity>,
  allSets: List<MatchSetEntity>,
  events: List<MatchEventEntity>,
  teamStats: TeamStatSummary,
  rotationStats: List<RotationStatSummary>,
  playerStatsMap: Map<Long, PlayerStatSummary>,
  statsDecimals: Int,
  initialTabCompare: Boolean = false,
) {
  var selectedTab by remember { mutableStateOf(if (initialTabCompare) StatsTab.COMPARACION else StatsTab.COLECTIVAS) }
  var selectedCompareIds by remember { mutableStateOf(players.take(2).map { it.id }.toSet()) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      SectionHeader(title = "Panel de Estadísticas — CoachStatsPanel")
      Spacer(Modifier.height(6.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(StatsTab.entries) { tab ->
          FilterChip(
            selected = selectedTab == tab,
            onClick = { selectedTab = tab },
            label = { Text(tab.label) },
            modifier = Modifier,
          )
        }
      }
    }

    if (events.isEmpty() && selectedTab != StatsTab.COMPARACION) {
      item {
        EmptyStateBanner(
          title = "Sin eventos estadísticos",
          message = "Todas las métricas muestran N/A hasta que registres acciones reales en un partido. No se inventan porcentajes.",
        )
      }
    }

    when (selectedTab) {
      StatsTab.COLECTIVAS -> {
        item {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricTile("Puntos Totales", "${teamStats.totalPointsScored}", accentColor = VolleyTheme.colors.success, modifier = Modifier.weight(1f))
            KpiMetricTile("Errores Totales", "${teamStats.totalErrors}", accentColor = VolleyTheme.colors.danger, modifier = Modifier.weight(1f))
          }
          Spacer(Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiMetricTile(
              "Efec. Ataque",
              StatsCalculator.formatPercent(teamStats.attackEfficiencyPercent, statsDecimals),
              subtitle = "${teamStats.attacksTotal} intentos",
              accentColor = VolleyTheme.colors.info,
              modifier = Modifier.weight(1f),
            )
            KpiMetricTile(
              "Efec. Recepción",
              StatsCalculator.formatPercent(teamStats.receptionEfficiencyPercent, statsDecimals),
              subtitle = "${teamStats.receptionsTotal} recep.",
              accentColor = VolleyTheme.colors.warning,
              modifier = Modifier.weight(1f),
            )
          }
        }
        item {
          PulseCard {
            Text("Rendimiento Colectivo por Fundamento", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            StatFormulaRow("Efectividad de ataque ((Pts - Err - Bloq) / Total)", StatsCalculator.formatPercent(teamStats.attackEfficiencyPercent, statsDecimals))
            StatFormulaRow("Efectividad de saque ((Ace + Pos - Err) / Total)", StatsCalculator.formatPercent(teamStats.serveEfficiencyPercent, statsDecimals))
            StatFormulaRow("Efectividad de recepción ((Perf + Pos - Err) / Total)", StatsCalculator.formatPercent(teamStats.receptionEfficiencyPercent, statsDecimals))
            StatFormulaRow("Bloqueos punto / Total intentos", "${teamStats.blockPoints} / ${teamStats.blockTotal}")
            StatFormulaRow("Defensas positivas / Total", "${teamStats.defensePositive} / ${teamStats.defenseTotal}")
          }
        }
        item {
          SectionHeader(title = "Rendimiento por Partido y Set")
          Spacer(Modifier.height(6.dp))
          if (matches.isEmpty()) {
            PulseCard { Text("Sin partidos registrados (N/A)", color = VolleyTheme.colors.textMuted) }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              matches.forEach { m ->
                val mEvents = events.filter { it.matchId == m.id }
                val mSets = allSets.filter { it.matchId == m.id }.sortedBy { it.setNumber }
                val mStats = StatsCalculator.calculateTeamStats(listOf(m), mEvents)
                PulseCard {
                  Text("vs ${m.opponentName} (${m.ourSetsWon}-${m.opponentSetsWon})", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Ataque: ${StatsCalculator.formatPercent(mStats.attackEfficiencyPercent, statsDecimals)} • Recepción: ${StatsCalculator.formatPercent(mStats.receptionEfficiencyPercent, statsDecimals)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VolleyTheme.colors.textSecondary,
                  )
                  mSets.forEach { s ->
                    val sEvents = mEvents.filter { it.setNumber == s.setNumber }
                    val sAtq = sEvents.filter { it.actionCategory == ActionCategory.ATAQUE.name }
                    val sPts = sAtq.count { it.actionOutcome == ActionOutcome.ATAQUE_PUNTO.name }
                    val sErr = sAtq.count { it.actionOutcome == ActionOutcome.ATAQUE_FALLADO.name }
                    val sBlk = sAtq.count { it.actionOutcome == ActionOutcome.ATAQUE_BLOQUEADO.name }
                    val sEff = StatsCalculator.calculateAttackEfficiency(sPts, sErr, sBlk, sAtq.size)
                    Text(
                      "Set ${s.setNumber}: ${s.ourScore}-${s.opponentScore} (Atq ${StatsCalculator.formatPercent(sEff, 0)})",
                      style = MaterialTheme.typography.labelSmall,
                      color = VolleyTheme.colors.textMuted,
                    )
                  }
                }
              }
            }
          }
        }
      }

      StatsTab.ATAQUE -> {
        val attacks = events.filter { it.actionCategory == ActionCategory.ATAQUE.name }
        val pts = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_PUNTO.name }
        val pos = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_POSITIVO.name }
        val def = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_DEFENDIDO.name }
        val err = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_FALLADO.name }
        val blk = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_BLOQUEADO.name }
        val eff = StatsCalculator.calculateAttackEfficiency(pts, err, blk, attacks.size)
        val ptPct = StatsCalculator.calculateAttackPointPercent(pts, attacks.size)

        item {
          PulseCard {
            Text("Estadísticas de Ataque", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            StatFormulaRow("Ataques totales", "${attacks.size}")
            StatFormulaRow("Puntos de ataque", "$pts (${StatsCalculator.formatPercent(ptPct, statsDecimals)})")
            StatFormulaRow("Ataques positivos / defendidos", "$pos / $def")
            StatFormulaRow("Ataques fallados / bloqueados", "$err / $blk")
            StatFormulaRow("Efectividad de ataque", StatsCalculator.formatPercent(eff, statsDecimals))
          }
        }
        item {
          PulseCard {
            Text("Ataques por Zona (Z1–Z6)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            val zoneEntries = CourtZone.entries.map { z ->
              val zAtt = attacks.filter { it.zone == z.code }
              val zPts = zAtt.count { it.actionOutcome == ActionOutcome.ATAQUE_PUNTO.name }
              BarChartEntry(
                label = "${z.code}: $zPts pts / ${zAtt.size} atq",
                value = zAtt.size.toFloat(),
                displayValue = "${zAtt.size}",
                color = VolleyTheme.colors.info,
              )
            }
            HorizontalBarChart(entries = zoneEntries, maxValue = (attacks.size.coerceAtLeast(1)).toFloat())
          }
        }
        item {
          PulseCard {
            Text("Ataques por Rotación (R1–R6)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            val rotEntries = rotationStats.map { r ->
              BarChartEntry(
                label = "${r.rotation.code}: ${r.attackPoints}/${r.attacksTotal}",
                value = (r.attackEfficiencyPercent ?: 0.0).toFloat().coerceAtLeast(0f),
                displayValue = StatsCalculator.formatPercent(r.attackEfficiencyPercent, statsDecimals),
                color = VolleyTheme.colors.success,
              )
            }
            HorizontalBarChart(entries = rotEntries, maxValue = 100f)
          }
        }
        item {
          PlayerCategoryBreakdownCard(
            title = "Ataques por Jugador",
            players = players,
            playerStatsMap = playerStatsMap,
          ) { st ->
            "${st.attackPoints}/${st.attacksTotal} (${StatsCalculator.formatPercent(st.attackEfficiencyPercent, statsDecimals)})"
          }
        }
      }

      StatsTab.SAQUE -> {
        val serves = events.filter { it.actionCategory == ActionCategory.SAQUE.name }
        val aces = serves.count { it.actionOutcome == ActionOutcome.SAQUE_ACE.name }
        val pos = serves.count { it.actionOutcome == ActionOutcome.SAQUE_POSITIVO.name }
        val neu = serves.count { it.actionOutcome == ActionOutcome.SAQUE_NEUTRAL.name }
        val err = serves.count { it.actionOutcome == ActionOutcome.SAQUE_ERROR.name }
        val eff = StatsCalculator.calculateServeEfficiency(aces, pos, err, serves.size)

        item {
          PulseCard {
            Text("Estadísticas de Saque", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            StatFormulaRow("Saques totales", "${serves.size}")
            StatFormulaRow("Saques directos (Ace)", "$aces")
            StatFormulaRow("Saques positivos (dificultan)", "$pos")
            StatFormulaRow("Saques neutrales / Errores", "$neu / $err")
            StatFormulaRow("Efectividad de saque", StatsCalculator.formatPercent(eff, statsDecimals))
          }
        }
        item {
          PlayerCategoryBreakdownCard(
            title = "Rendimiento de Saque por Jugador",
            players = players,
            playerStatsMap = playerStatsMap,
          ) { st ->
            "Ace: ${st.serveAces} | Err: ${st.serveErrors} | Tot: ${st.servesTotal} (${StatsCalculator.formatPercent(st.serveEfficiencyPercent, statsDecimals)})"
          }
        }
      }

      StatsTab.RECEPCION -> {
        val recs = events.filter { it.actionCategory == ActionCategory.RECEPCION.name }
        val perf = recs.count { it.actionOutcome == ActionOutcome.RECEPCION_PERFECTA.name }
        val pos = recs.count { it.actionOutcome == ActionOutcome.RECEPCION_POSITIVA.name }
        val neg = recs.count { it.actionOutcome == ActionOutcome.RECEPCION_NEGATIVA.name }
        val err = recs.count { it.actionOutcome == ActionOutcome.RECEPCION_ERROR.name }
        val eff = StatsCalculator.calculateReceptionEfficiency(perf, pos, err, recs.size)

        item {
          PulseCard {
            Text("Estadísticas de Recepción", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            StatFormulaRow("Recepciones totales", "${recs.size}")
            StatFormulaRow("Perfectas (++) / Positivas (+)", "$perf / $pos")
            StatFormulaRow("Negativas (-) / Errores", "$neg / $err")
            StatFormulaRow("Efectividad de recepción", StatsCalculator.formatPercent(eff, statsDecimals))
          }
        }
        item {
          PulseCard {
            Text("Recepción por Rotación (R1–R6)", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            val entries = rotationStats.map { r ->
              BarChartEntry(
                label = "${r.rotation.code} (${r.receptionsTotal} rec)",
                value = (r.receptionEfficiencyPercent ?: 0.0).toFloat().coerceAtLeast(0f),
                displayValue = StatsCalculator.formatPercent(r.receptionEfficiencyPercent, statsDecimals),
                color = VolleyTheme.colors.warning,
              )
            }
            HorizontalBarChart(entries = entries, maxValue = 100f)
          }
        }
        item {
          PlayerCategoryBreakdownCard(
            title = "Recepción por Jugador",
            players = players,
            playerStatsMap = playerStatsMap,
          ) { st ->
            "++:${st.receptionPerfect} +:${st.receptionPositive} Err:${st.receptionErrors} (${StatsCalculator.formatPercent(st.receptionEfficiencyPercent, statsDecimals)})"
          }
        }
      }

      StatsTab.BLOQUEO_DEFENSA -> {
        val blks = events.filter { it.actionCategory == ActionCategory.BLOQUEO.name }
        val blkPts = blks.count { it.actionOutcome == ActionOutcome.BLOQUEO_PUNTO.name }
        val blkPos = blks.count { it.actionOutcome == ActionOutcome.BLOQUEO_POSITIVO.name }
        val blkErr = blks.count { it.actionOutcome == ActionOutcome.BLOQUEO_FALLIDO.name }

        val defs = events.filter { it.actionCategory == ActionCategory.DEFENSA.name }
        val defPos = defs.count { it.actionOutcome == ActionOutcome.DEFENSA_POSITIVA.name }
        val defNeg = defs.count { it.actionOutcome == ActionOutcome.DEFENSA_NEGATIVA.name }
        val defErr = defs.count { it.actionOutcome == ActionOutcome.DEFENSA_ERROR.name }

        item {
          PulseCard {
            Text("Bloqueo", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            StatFormulaRow("Intentos de bloqueo", "${blks.size}")
            StatFormulaRow("Bloqueos punto", "$blkPts")
            StatFormulaRow("Bloqueos continuidad (positivos)", "$blkPos")
            StatFormulaRow("Bloqueos fallidos", "$blkErr")
          }
        }
        item {
          PulseCard {
            Text("Defensa", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            StatFormulaRow("Defensas realizadas", "${defs.size}")
            StatFormulaRow("Defensas positivas / recuperados", "$defPos")
            StatFormulaRow("Defensas negativas / errores", "$defNeg / $defErr")
          }
        }
        item {
          PlayerCategoryBreakdownCard(
            title = "Bloqueo y Defensa por Jugador",
            players = players,
            playerStatsMap = playerStatsMap,
          ) { st ->
            "Bloq: ${st.blockPoints}/${st.blocksTotal} | Def+: ${st.defensePositive}/${st.defensesTotal}"
          }
        }
      }

      StatsTab.COMPARACION -> {
        item {
          PulseCard {
            Text("Selecciona 2 o más jugadores para comparar", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(players) { p ->
                val isSel = p.id in selectedCompareIds
                FilterChip(
                  selected = isSel,
                  onClick = {
                    selectedCompareIds = if (isSel) selectedCompareIds - p.id else selectedCompareIds + p.id
                  },
                  label = { Text("#${p.jerseyNumber} ${p.fullName.substringBefore(" ")}") },
                )
              }
            }
          }
        }

        val compared = players.filter { it.id in selectedCompareIds }
        if (compared.size < 2) {
          item {
            EmptyStateBanner(
              title = "Selecciona al menos 2 jugadores",
              message = "Marca dos o más jugadores arriba para comparar ataque, saque, recepción, bloqueo y defensa.",
            )
          }
        } else {
          item {
            PulseCard {
              Text("Comparativa de Puntos Totales", style = MaterialTheme.typography.titleMedium)
              Spacer(Modifier.height(8.dp))
              val maxPts = compared.maxOfOrNull { playerStatsMap[it.id]?.totalPoints ?: 0 }?.coerceAtLeast(1) ?: 1
              HorizontalBarChart(
                entries = compared.map { p ->
                  val pts = playerStatsMap[p.id]?.totalPoints ?: 0
                  BarChartEntry(
                    label = "#${p.jerseyNumber} ${p.fullName}",
                    value = pts.toFloat(),
                    displayValue = "$pts pts",
                    color = VolleyTheme.colors.success,
                  )
                },
                maxValue = maxPts.toFloat(),
              )
            }
          }
          item {
            PulseCard {
              Text("Comparativa de Efectividad de Ataque (%)", style = MaterialTheme.typography.titleMedium)
              Spacer(Modifier.height(8.dp))
              HorizontalBarChart(
                entries = compared.map { p ->
                  val st = playerStatsMap[p.id]
                  BarChartEntry(
                    label = "#${p.jerseyNumber} ${p.fullName}",
                    value = (st?.attackEfficiencyPercent ?: 0.0).toFloat().coerceAtLeast(0f),
                    displayValue = StatsCalculator.formatPercent(st?.attackEfficiencyPercent, statsDecimals),
                    color = VolleyTheme.colors.info,
                  )
                },
                maxValue = 100f,
              )
            }
          }
          item {
            PulseCard {
              Text("Tabla Comparativa Detallada", style = MaterialTheme.typography.titleMedium)
              Spacer(Modifier.height(8.dp))
              compared.forEach { p ->
                val st = playerStatsMap[p.id]
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                  Text("#${p.jerseyNumber} ${p.fullName}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                  Text(
                    text = "Pts: ${st?.totalPoints ?: 0} • Atq: ${StatsCalculator.formatPercent(st?.attackEfficiencyPercent, statsDecimals)} (${st?.attacksTotal ?: 0}) • Saq: ${StatsCalculator.formatPercent(st?.serveEfficiencyPercent, statsDecimals)} • Rec: ${StatsCalculator.formatPercent(st?.receptionEfficiencyPercent, statsDecimals)} • Bloq: ${st?.blockPoints ?: 0} • Def+: ${st?.defensePositive ?: 0}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VolleyTheme.colors.textSecondary,
                  )
                }
              }
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(24.dp)) }
  }
}

private fun perf_or(v: Int): Int = v

@Composable
private fun PlayerCategoryBreakdownCard(
  title: String,
  players: List<PlayerEntity>,
  playerStatsMap: Map<Long, PlayerStatSummary>,
  summaryFormatter: (PlayerStatSummary) -> String,
) {
  PulseCard {
    Text(title, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    if (players.isEmpty()) {
      Text("Sin jugadores en plantilla.", color = VolleyTheme.colors.textMuted)
    } else {
      players.forEach { p ->
        val st = playerStatsMap[p.id]
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("#${p.jerseyNumber} ${p.fullName.substringBefore(" ")}", style = MaterialTheme.typography.bodyMedium)
          Text(
            text = if (st != null) summaryFormatter(st) else "N/A",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}

@Composable
private fun StatFormulaRow(label: String, value: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textSecondary, modifier = Modifier.weight(1f))
    Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
  }
}
