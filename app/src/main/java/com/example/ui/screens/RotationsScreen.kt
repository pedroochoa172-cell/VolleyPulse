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
import com.example.data.local.PlayerEntity
import com.example.domain.logic.CourtActionResult
import com.example.domain.logic.CourtPositionsController
import com.example.domain.logic.CourtState
import com.example.domain.logic.StatsCalculator
import com.example.domain.model.RotationNumber
import com.example.domain.model.RotationStatSummary
import com.example.ui.components.BarChartEntry
import com.example.ui.components.HorizontalBarChart
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VolleyballCourt
import com.example.ui.theme.VolleyTheme

@Composable
fun RotationsScreen(
  courtState: CourtState,
  players: List<PlayerEntity>,
  rotationStats: List<RotationStatSummary>,
  statsDecimals: Int,
) {
  var selectedRotation by remember { mutableStateOf(courtState.rotation) }
  val playerMap = remember(players) { players.associateBy { it.id } }

  // Project courtState to the selectedRotation
  val previewCourt = remember(courtState, selectedRotation) {
    var cur = courtState
    var guard = 0
    while (cur.rotation != selectedRotation && guard < 6) {
      val res = CourtPositionsController.rotateClockwise(cur)
      if (res is CourtActionResult.Success) cur = res.state
      guard++
    }
    cur
  }

  val selectedStats = rotationStats.firstOrNull { it.rotation == selectedRotation }
  val withData = rotationStats.filter { (it.pointsScored + it.pointsConceded) > 0 }
  val bestRot = withData.maxByOrNull { it.overallPerformancePercent ?: -1.0 }
  val worstRot = withData.minByOrNull { it.overallPerformancePercent ?: 999.0 }
  val bestOffenseRot = rotationStats.filter { it.attacksTotal > 0 }.maxByOrNull { it.attackEfficiencyPercent ?: -999.0 }
  val mostErrorsRot = rotationStats.filter { (it.attackErrors + it.serveErrors) > 0 }.maxByOrNull { it.attackErrors + it.serveErrors }
  val hardReceiveRot = rotationStats.filter { it.receptionsTotal > 0 }.minByOrNull { it.receptionEfficiencyPercent ?: 999.0 }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      SectionHeader(title = "Análisis por Rotación (R1 – R6)")
      Spacer(Modifier.height(6.dp))
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(RotationNumber.entries) { rot ->
          val st = rotationStats.firstOrNull { it.rotation == rot }
          FilterChip(
            selected = selectedRotation == rot,
            onClick = { selectedRotation = rot },
            label = {
              Text("${rot.code} (${StatsCalculator.formatPercent(st?.overallPerformancePercent, 0)})")
            },
          )
        }
      }
    }

    // Court Diagram for Selected Rotation
    item {
      VolleyballCourt(
        courtState = previewCourt,
        players = players,
        showZoneLabels = true,
      )
    }

    // Rotation Role Breakdown
    item {
      val server = previewCourt.serverPlayerId?.let { playerMap[it] }
      val setter = previewCourt.setterId?.let { playerMap[it] }
      val front = previewCourt.frontRowZones.joinToString(", ") { z ->
        previewCourt.effectivePlayerInZone(z)?.let { playerMap[it]?.let { p -> "#${p.jerseyNumber}" } } ?: z.code
      }
      val back = previewCourt.backRowZones.joinToString(", ") { z ->
        previewCourt.effectivePlayerInZone(z)?.let { playerMap[it]?.let { p -> "#${p.jerseyNumber}" } } ?: z.code
      }

      PulseCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text("Rotación ${selectedRotation.code}", style = MaterialTheme.typography.titleMedium)
          StatusPill(text = previewCourt.activeFormation.displayName, color = VolleyTheme.colors.info)
        }
        Spacer(Modifier.height(6.dp))
        Text("Al saque (Z1): ${server?.let { "#${it.jerseyNumber} ${it.fullName}" } ?: "Sin asignar"}", style = MaterialTheme.typography.bodySmall)
        Text("Colocador: ${setter?.let { "#${it.jerseyNumber} ${it.fullName}" } ?: "No definido"}", style = MaterialTheme.typography.bodySmall)
        Text("Delanteros: $front", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.info)
        Text("Zagueros: $back", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textSecondary)
      }
    }

    // Selected Rotation KPI Metrics
    if (selectedStats != null) {
      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          KpiMetricTile(
            label = "Side-Out %",
            value = StatsCalculator.formatPercent(selectedStats.sideOutPercent, statsDecimals),
            subtitle = "${selectedStats.sideOutWon}/${selectedStats.sideOutOpportunities}",
            accentColor = VolleyTheme.colors.success,
            modifier = Modifier.weight(1f),
          )
          KpiMetricTile(
            label = "Break Point %",
            value = StatsCalculator.formatPercent(selectedStats.breakPointPercent, statsDecimals),
            subtitle = "${selectedStats.breakPointWon}/${selectedStats.breakPointOpportunities}",
            accentColor = VolleyTheme.colors.info,
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(Modifier.height(10.dp))
        PulseCard {
          RotStatRow("Puntos realizados / recibidos", "${selectedStats.pointsScored} / ${selectedStats.pointsConceded}")
          RotStatRow("Efectividad de ataque", StatsCalculator.formatPercent(selectedStats.attackEfficiencyPercent, statsDecimals))
          RotStatRow("Errores de ataque", "${selectedStats.attackErrors}")
          RotStatRow("Bloqueos realizados", "${selectedStats.blocks}")
          RotStatRow("Saques directos / errores", "${selectedStats.serveAces} / ${selectedStats.serveErrors}")
          RotStatRow("Efectividad de recepción", StatsCalculator.formatPercent(selectedStats.receptionEfficiencyPercent, statsDecimals))
          RotStatRow("Porcentaje de rendimiento", StatsCalculator.formatPercent(selectedStats.overallPerformancePercent, statsDecimals))
        }
      }
    }

    // R1-R6 Comparison Chart & Tactical Highlights
    item {
      SectionHeader(title = "Comparativa R1 – R6")
      Spacer(Modifier.height(8.dp))
      PulseCard {
        if (withData.isEmpty()) {
          Text(
            "Aún no hay eventos registrados por rotación (N/A). Registra acciones en Partidos en Vivo para comparar R1–R6.",
            style = MaterialTheme.typography.bodyMedium,
            color = VolleyTheme.colors.textMuted,
          )
        } else {
          val entries = rotationStats.map { st ->
            val pct = (st.overallPerformancePercent ?: 0.0).toFloat()
            BarChartEntry(
              label = "${st.rotation.code} (${st.pointsScored}G - ${st.pointsConceded}P)",
              value = pct,
              displayValue = StatsCalculator.formatPercent(st.overallPerformancePercent, statsDecimals),
              color = when {
                bestRot?.rotation == st.rotation -> VolleyTheme.colors.success
                worstRot?.rotation == st.rotation -> VolleyTheme.colors.danger
                else -> VolleyTheme.colors.info
              },
            )
          }
          HorizontalBarChart(entries = entries, maxValue = 100f)
        }
      }
    }

    item {
      PulseCard {
        Text("Diagnóstico Táctico por Rotación", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        RotStatRow("Mejor rotación", bestRot?.let { "${it.rotation.code} (${StatsCalculator.formatPercent(it.overallPerformancePercent, 1)})" } ?: "N/A")
        RotStatRow("Peor rotación", worstRot?.let { "${it.rotation.code} (${StatsCalculator.formatPercent(it.overallPerformancePercent, 1)})" } ?: "N/A")
        RotStatRow("Mayor efectividad ofensiva", bestOffenseRot?.let { "${it.rotation.code} (${StatsCalculator.formatPercent(it.attackEfficiencyPercent, 1)})" } ?: "N/A")
        RotStatRow("Más errores acumulados", mostErrorsRot?.let { "${it.rotation.code} (${it.attackErrors + it.serveErrors} err)" } ?: "N/A")
        RotStatRow("Mayor dificultad de recepción", hardReceiveRot?.let { "${it.rotation.code} (${StatsCalculator.formatPercent(it.receptionEfficiencyPercent, 1)})" } ?: "N/A")
      }
      Spacer(Modifier.height(24.dp))
    }
  }
}

@Composable
private fun RotStatRow(label: String, value: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = VolleyTheme.colors.textSecondary)
    Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
  }
}
