package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.data.local.PlayerEntity
import com.example.domain.model.ActionCategory
import com.example.domain.model.ActionOutcome
import com.example.domain.model.CourtZone
import com.example.domain.model.RotationNumber
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CourtAttackZone
import com.example.ui.theme.CourtLine
import com.example.ui.theme.CourtNet
import com.example.ui.theme.CourtWoodDark
import com.example.ui.theme.CourtWoodInner
import com.example.ui.theme.VolleyTheme

private enum class HeatmapOutcomeFilter(val label: String) {
  TODOS("Todos"),
  PUNTOS("Puntos / Positivos"),
  ERRORES("Errores"),
}

@Composable
fun HeatmapsScreen(
  players: List<PlayerEntity>,
  matches: List<MatchEntity>,
  events: List<MatchEventEntity>,
  onExportPng: (title: String, events: List<MatchEventEntity>) -> Unit,
) {
  var selectedPlayerId by remember { mutableStateOf<Long?>(null) }
  var selectedMatchId by remember { mutableStateOf<Long?>(null) }
  var selectedSet by remember { mutableStateOf<Int?>(null) }
  var selectedRotation by remember { mutableStateOf<RotationNumber?>(null) }
  var selectedCategory by remember { mutableStateOf<ActionCategory?>(null) }
  var selectedOutcomeFilter by remember { mutableStateOf(HeatmapOutcomeFilter.TODOS) }

  // Strictly only events that have recorded spatial coordinates (never invent coordinates!)
  val spatialEvents = remember(
    events,
    selectedPlayerId,
    selectedMatchId,
    selectedSet,
    selectedRotation,
    selectedCategory,
    selectedOutcomeFilter,
  ) {
    events.filter { ev ->
      if (ev.coordX == null || ev.coordY == null) return@filter false
      if (selectedPlayerId != null && ev.playerId != selectedPlayerId) return@filter false
      if (selectedMatchId != null && ev.matchId != selectedMatchId) return@filter false
      if (selectedSet != null && ev.setNumber != selectedSet) return@filter false
      if (selectedRotation != null && ev.rotationNumber != selectedRotation?.code) return@filter false
      if (selectedCategory != null && ev.actionCategory != selectedCategory?.name) return@filter false

      val outcome = runCatching { ActionOutcome.valueOf(ev.actionOutcome) }.getOrNull()
      when (selectedOutcomeFilter) {
        HeatmapOutcomeFilter.TODOS -> true
        HeatmapOutcomeFilter.PUNTOS -> outcome?.isOurPoint == true || outcome?.isPositive == true
        HeatmapOutcomeFilter.ERRORES -> outcome?.isError == true || outcome?.isOpponentPoint == true
      }
    }
  }

  val zoneCounts = remember(spatialEvents) {
    CourtZone.entries.associateWith { z -> spatialEvents.count { it.zone == z.code } }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        SectionHeader(title = "Mapas de Calor Reales", modifier = Modifier.weight(1f))
        Button(
          onClick = {
            onExportPng(
              "Mapa de Calor (${selectedCategory?.displayName ?: "Todas las acciones"})",
              spatialEvents,
            )
          },
          enabled = spatialEvents.isNotEmpty(),
        ) {
          Icon(Icons.Default.Share, contentDescription = "Exportar PNG", modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("PNG")
        }
      }
    }

    // Filters
    item {
      PulseCard {
        Text("Filtros Espaciales", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(6.dp))

        Text("Acción", style = MaterialTheme.typography.labelSmall, color = VolleyTheme.colors.textMuted)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(selected = selectedCategory == null, onClick = { selectedCategory = null }, label = { Text("Todas") })
          }
          items(ActionCategory.entries) { cat ->
            FilterChip(selected = selectedCategory == cat, onClick = { selectedCategory = cat }, label = { Text(cat.displayName) })
          }
        }

        Text("Jugador", style = MaterialTheme.typography.labelSmall, color = VolleyTheme.colors.textMuted)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(selected = selectedPlayerId == null, onClick = { selectedPlayerId = null }, label = { Text("Todos") })
          }
          items(players) { p ->
            FilterChip(
              selected = selectedPlayerId == p.id,
              onClick = { selectedPlayerId = p.id },
              label = { Text("#${p.jerseyNumber}") },
            )
          }
        }

        Text("Partido / Set / Rotación / Resultado", style = MaterialTheme.typography.labelSmall, color = VolleyTheme.colors.textMuted)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(selected = selectedMatchId == null, onClick = { selectedMatchId = null }, label = { Text("Todos Partidos") })
          }
          items(matches) { m ->
            FilterChip(
              selected = selectedMatchId == m.id,
              onClick = { selectedMatchId = m.id },
              label = { Text("vs ${m.opponentName.take(10)}") },
            )
          }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(selected = selectedSet == null, onClick = { selectedSet = null }, label = { Text("Todos Sets") })
          }
          items((1..5).toList()) { s ->
            FilterChip(selected = selectedSet == s, onClick = { selectedSet = s }, label = { Text("Set $s") })
          }
          items(RotationNumber.entries) { r ->
            FilterChip(
              selected = selectedRotation == r,
              onClick = { selectedRotation = if (selectedRotation == r) null else r },
              label = { Text(r.code) },
            )
          }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(HeatmapOutcomeFilter.entries) { outF ->
            FilterChip(
              selected = selectedOutcomeFilter == outF,
              onClick = { selectedOutcomeFilter = outF },
              label = { Text(outF.label) },
            )
          }
        }
      }
    }

    if (spatialEvents.isEmpty()) {
      item {
        EmptyStateBanner(
          title = "Sin eventos espaciales para los filtros actuales",
          message = "Los mapas de calor se construyen únicamente con eventos reales registrados en cancha durante un partido (nunca con coordenadas ficticias).",
        )
      }
    } else {
      item {
        PulseCard {
          Text("Eventos espaciales visibles: ${spatialEvents.size}", style = MaterialTheme.typography.titleSmall)
          Spacer(Modifier.height(8.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(0.95f)
              .clip(RoundedCornerShape(16.dp))
              .background(CourtWoodDark)
              .border(1.5.dp, VolleyTheme.colors.borderSubtle, RoundedCornerShape(16.dp)),
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val padX = size.width * 0.08f
              val padY = size.height * 0.08f
              val courtW = size.width - padX * 2
              val courtH = size.height - padY * 2

              drawRect(CourtWoodInner, Offset(padX, padY), Size(courtW, courtH))
              val attackY = padY + courtH * 0.36f
              drawRect(CourtAttackZone, Offset(padX, padY), Size(courtW, attackY - padY))

              // Zone heat tint based on real count density
              val maxZoneCount = (zoneCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
              val colW = courtW / 3f
              val frontH = attackY - padY
              val backH = (padY + courtH) - attackY

              val zoneRects = mapOf(
                CourtZone.Z4 to Pair(Offset(padX, padY), Size(colW, frontH)),
                CourtZone.Z3 to Pair(Offset(padX + colW, padY), Size(colW, frontH)),
                CourtZone.Z2 to Pair(Offset(padX + colW * 2, padY), Size(colW, frontH)),
                CourtZone.Z5 to Pair(Offset(padX, attackY), Size(colW, backH)),
                CourtZone.Z6 to Pair(Offset(padX + colW, attackY), Size(colW, backH)),
                CourtZone.Z1 to Pair(Offset(padX + colW * 2, attackY), Size(colW, backH)),
              )

              zoneRects.forEach { (z, rect) ->
                val count = zoneCounts[z] ?: 0
                if (count > 0) {
                  val alpha = (0.12f + 0.35f * (count.toFloat() / maxZoneCount)).coerceIn(0.1f, 0.5f)
                  drawRect(
                    color = Color(0xFFF59E0B).copy(alpha = alpha),
                    topLeft = rect.first,
                    size = rect.second,
                  )
                }
              }

              drawRect(CourtLine, Offset(padX, padY), Size(courtW, courtH), style = Stroke(width = 3.5f))
              drawLine(CourtLine, Offset(padX, attackY), Offset(padX + courtW, attackY), strokeWidth = 3f)
              drawLine(CourtNet, Offset(padX - 10f, padY), Offset(padX + courtW + 10f, padY), strokeWidth = 8f)

              // Plot each real recorded spatial event
              spatialEvents.forEach { ev ->
                val nx = (ev.coordX ?: return@forEach).coerceIn(0f, 1f)
                val ny = (ev.coordY ?: return@forEach).coerceIn(0f, 1f)
                val cx = padX + nx * courtW
                val cy = padY + ny * courtH
                val outcome = runCatching { ActionOutcome.valueOf(ev.actionOutcome) }.getOrNull()
                val baseColor = when {
                  outcome?.isOurPoint == true -> Color(0xFF10B981)
                  outcome?.isError == true || outcome?.isOpponentPoint == true -> Color(0xFFEF4444)
                  else -> Color(0xFF3B82F6)
                }

                drawCircle(
                  brush = Brush.radialGradient(
                    colors = listOf(baseColor.copy(alpha = 0.72f), baseColor.copy(alpha = 0.0f)),
                    center = Offset(cx, cy),
                    radius = 52f,
                  ),
                  radius = 52f,
                  center = Offset(cx, cy),
                )
                drawCircle(color = Color.White, radius = 5f, center = Offset(cx, cy))
              }
            }
          }

          Spacer(Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            LegendDot(color = VolleyTheme.colors.success, label = "Punto / Positivo")
            LegendDot(color = VolleyTheme.colors.info, label = "Neutral / Continuidad")
            LegendDot(color = VolleyTheme.colors.danger, label = "Error / Bloqueado")
          }
          Spacer(Modifier.height(8.dp))
          Text(
            text = "Distribución real por zona: " + CourtZone.entries.joinToString(" • ") { z -> "${z.code}: ${zoneCounts[z] ?: 0}" },
            style = MaterialTheme.typography.bodySmall,
            color = VolleyTheme.colors.textSecondary,
          )
        }
      }
    }
    item { Spacer(Modifier.height(24.dp)) }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(10.dp)
        .clip(CircleShape)
        .background(color),
    )
    Spacer(Modifier.width(6.dp))
    Text(label, style = MaterialTheme.typography.labelSmall, color = VolleyTheme.colors.textSecondary)
  }
}
