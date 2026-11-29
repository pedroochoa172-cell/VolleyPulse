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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.ScoutingReportEntity
import com.example.data.local.TeamEntity
import com.example.domain.model.CourtZone
import com.example.domain.model.TacticalSystem
import com.example.ui.components.BarChartEntry
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.HorizontalBarChart
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatMatchDate
import com.example.ui.theme.VolleyTheme
import org.json.JSONArray
import org.json.JSONObject

data class OpponentPlayerEntry(
  val jersey: String,
  val name: String,
  val position: String,
  val attacks: Int = 0,
  val effectiveness: String = "",
)

@Composable
fun ScoutingScreen(
  activeTeam: TeamEntity?,
  reports: List<ScoutingReportEntity>,
  onSaveReport: (ScoutingReportEntity) -> Unit,
  onDeleteReport: (Long) -> Unit,
) {
  var editingReport by remember { mutableStateOf<ScoutingReportEntity?>(null) }
  var showDialog by remember { mutableStateOf(false) }
  var deletingReport by remember { mutableStateOf<ScoutingReportEntity?>(null) }

  Scaffold(
    floatingActionButton = {
      if (activeTeam != null) {
        FloatingActionButton(
          onClick = {
            editingReport = null
            showDialog = true
          },
          containerColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("add_scouting_fab"),
        ) {
          Icon(Icons.Default.Add, contentDescription = "Nuevo scouting")
        }
      }
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (activeTeam == null) {
        item {
          EmptyStateBanner(
            title = "Sin equipo activo",
            message = "Selecciona un equipo para registrar análisis de rivales.",
          )
        }
      } else if (reports.isEmpty()) {
        item {
          EmptyStateBanner(
            title = "Sin reportes de scouting",
            message = "Registra jugadores rivales, tendencias de ataque/error por zona, patrones de saque/recepción y observaciones tácticas.",
            actionLabel = "Crear Scouting Rival",
            onAction = {
              editingReport = null
              showDialog = true
            },
          )
        }
      } else {
        item {
          SectionHeader(title = "Scouting de Rivales (${reports.size})")
        }
        items(reports, key = { it.id }) { rep ->
          val zoneStats = remember(rep.zoneStatsJson) { decodeZoneStats(rep.zoneStatsJson) }
          val oppPlayers = remember(rep.playersJson) { decodeOppPlayers(rep.playersJson) }
          val topAttackZone = zoneStats.maxByOrNull { it.value.first }
          val topErrorZone = zoneStats.maxByOrNull { it.value.second }

          PulseCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(rep.opponentName, style = MaterialTheme.typography.titleMedium)
                Text(
                  "${rep.systemOfPlay} • Act. ${formatMatchDate(rep.updatedAt)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = VolleyTheme.colors.textMuted,
                )
              }
              IconButton(onClick = {
                editingReport = rep
                showDialog = true
              }) {
                Icon(Icons.Default.Edit, contentDescription = "Editar scouting")
              }
              IconButton(onClick = { deletingReport = rep }) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar scouting", tint = VolleyTheme.colors.danger)
              }
            }

            if (rep.setterInfo.isNotBlank()) {
              Text("Colocador: ${rep.setterInfo}", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.info)
            }
            if (rep.offensiveLeaders.isNotBlank()) {
              Text("Ofensiva principal: ${rep.offensiveLeaders}", style = MaterialTheme.typography.bodySmall)
            }
            if (rep.defensiveLeaders.isNotBlank()) {
              Text("Defensa principal: ${rep.defensiveLeaders}", style = MaterialTheme.typography.bodySmall)
            }
            if (rep.servePatterns.isNotBlank()) {
              Text("Tendencia saque: ${rep.servePatterns}", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textSecondary)
            }
            if (rep.receivePatterns.isNotBlank()) {
              Text("Tendencia recepción: ${rep.receivePatterns}", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textSecondary)
            }
            if (rep.rotationNotes.isNotBlank()) {
              Text("Por rotación: ${rep.rotationNotes}", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textMuted)
            }

            if (oppPlayers.isNotEmpty()) {
              Spacer(Modifier.height(6.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(oppPlayers) { op ->
                  StatusPill(
                    text = "#${op.jersey} ${op.name} (${op.position})",
                    color = VolleyTheme.colors.info,
                  )
                }
              }
            }

            val totalZAttacks = zoneStats.values.sumOf { it.first }
            if (totalZAttacks > 0) {
              Spacer(Modifier.height(10.dp))
              Text(
                "Zonas de mayor ataque (${topAttackZone?.key?.code ?: "—"}) y errores (${topErrorZone?.key?.code ?: "—"})",
                style = MaterialTheme.typography.labelLarge,
              )
              Spacer(Modifier.height(6.dp))
              HorizontalBarChart(
                entries = CourtZone.entries.map { z ->
                  val pair = zoneStats[z] ?: (0 to 0)
                  BarChartEntry(
                    label = "${z.code}: ${pair.first} atq / ${pair.second} err",
                    value = pair.first.toFloat(),
                    displayValue = "${pair.first}",
                    color = if (pair.second > pair.first) VolleyTheme.colors.danger else VolleyTheme.colors.warning,
                  )
                },
                maxValue = (zoneStats.values.maxOfOrNull { it.first } ?: 1).coerceAtLeast(1).toFloat(),
              )
            }

            if (rep.notes.isNotBlank()) {
              Spacer(Modifier.height(8.dp))
              Text("Notas: ${rep.notes}", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textMuted)
            }
          }
        }
        item { Spacer(Modifier.height(72.dp)) }
      }
    }
  }

  if (showDialog && activeTeam != null) {
    ScoutingFormDialog(
      teamId = activeTeam.id,
      initial = editingReport,
      onDismiss = { showDialog = false },
      onSave = {
        onSaveReport(it)
        showDialog = false
      },
    )
  }

  deletingReport?.let { rep ->
    ConfirmDeleteDialog(
      title = "Eliminar scouting",
      message = "¿Eliminar el análisis del rival '${rep.opponentName}'?",
      onConfirm = {
        onDeleteReport(rep.id)
        deletingReport = null
      },
      onDismiss = { deletingReport = null },
    )
  }
}

@Composable
private fun ScoutingFormDialog(
  teamId: Long,
  initial: ScoutingReportEntity?,
  onDismiss: () -> Unit,
  onSave: (ScoutingReportEntity) -> Unit,
) {
  var opponentName by remember { mutableStateOf(initial?.opponentName ?: "") }
  var systemOfPlay by remember { mutableStateOf(initial?.systemOfPlay ?: TacticalSystem.SYSTEM_5_1.displayName) }
  var setterInfo by remember { mutableStateOf(initial?.setterInfo ?: "") }
  var offensiveLeaders by remember { mutableStateOf(initial?.offensiveLeaders ?: "") }
  var defensiveLeaders by remember { mutableStateOf(initial?.defensiveLeaders ?: "") }
  var servePatterns by remember { mutableStateOf(initial?.servePatterns ?: "") }
  var receivePatterns by remember { mutableStateOf(initial?.receivePatterns ?: "") }
  var rotationNotes by remember { mutableStateOf(initial?.rotationNotes ?: "") }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }
  var oppPlayers by remember { mutableStateOf(decodeOppPlayers(initial?.playersJson ?: "[]")) }
  var zoneStats by remember { mutableStateOf(decodeZoneStats(initial?.zoneStatsJson ?: "{}")) }

  var newJersey by remember { mutableStateOf("") }
  var newPlayerName by remember { mutableStateOf("") }
  var newPlayerPos by remember { mutableStateOf("OH") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "Nuevo Scouting Rival" else "Editar Scouting") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = opponentName,
          onValueChange = { opponentName = it; errorMsg = null },
          label = { Text("Nombre equipo rival *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(TacticalSystem.entries) { sys ->
            FilterChip(
              selected = systemOfPlay == sys.displayName,
              onClick = { systemOfPlay = sys.displayName },
              label = { Text(sys.displayName) },
            )
          }
        }
        OutlinedTextField(value = setterInfo, onValueChange = { setterInfo = it }, label = { Text("Colocador (núm, tendencias)") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = offensiveLeaders, onValueChange = { offensiveLeaders = it }, label = { Text("Jugadores ofensivos principales") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = defensiveLeaders, onValueChange = { defensiveLeaders = it }, label = { Text("Jugadores defensivos principales") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = servePatterns, onValueChange = { servePatterns = it }, label = { Text("Patrones de saque") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = receivePatterns, onValueChange = { receivePatterns = it }, label = { Text("Patrones de recepción") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = rotationNotes, onValueChange = { rotationNotes = it }, label = { Text("Comportamiento por rotación") }, modifier = Modifier.fillMaxWidth())

        Text("Jugadores Rivales Clave", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(value = newJersey, onValueChange = { newJersey = it.filter(Char::isDigit) }, label = { Text("#") }, modifier = Modifier.width(64.dp), singleLine = true)
          OutlinedTextField(value = newPlayerName, onValueChange = { newPlayerName = it }, label = { Text("Nombre") }, modifier = Modifier.weight(1f), singleLine = true)
          OutlinedTextField(value = newPlayerPos, onValueChange = { newPlayerPos = it }, label = { Text("Pos") }, modifier = Modifier.width(68.dp), singleLine = true)
        }
        OutlinedButton(
          onClick = {
            if (newPlayerName.isNotBlank()) {
              oppPlayers = oppPlayers + OpponentPlayerEntry(newJersey.ifBlank { "0" }, newPlayerName.trim(), newPlayerPos.trim())
              newJersey = ""
              newPlayerName = ""
            }
          },
        ) { Text("Agregar Jugador Rival") }
        oppPlayers.forEachIndexed { idx, op ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("#${op.jersey} ${op.name} (${op.position})", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { oppPlayers = oppPlayers.filterIndexed { i, _ -> i != idx } }) { Text("Quitar") }
          }
        }

        Text("Frecuencia Ataques / Errores por Zona", style = MaterialTheme.typography.labelLarge)
        CourtZone.entries.forEach { z ->
          val cur = zoneStats[z] ?: (0 to 0)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(z.code, style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
              TextButton(onClick = { zoneStats = zoneStats + (z to ((cur.first + 1) to cur.second)) }) { Text("Atq + (${cur.first})") }
              TextButton(onClick = { zoneStats = zoneStats + (z to (cur.first to (cur.second + 1))) }) { Text("Err + (${cur.second})") }
            }
          }
        }

        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observaciones del entrenador") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
        if (errorMsg != null) Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }
    },
    confirmButton = {
      Button(onClick = {
        if (opponentName.isBlank()) {
          errorMsg = "El nombre del equipo rival es obligatorio."
          return@Button
        }
        onSave(
          ScoutingReportEntity(
            id = initial?.id ?: 0L,
            teamId = teamId,
            opponentName = opponentName.trim(),
            systemOfPlay = systemOfPlay,
            setterInfo = setterInfo.trim(),
            offensiveLeaders = offensiveLeaders.trim(),
            defensiveLeaders = defensiveLeaders.trim(),
            servePatterns = servePatterns.trim(),
            receivePatterns = receivePatterns.trim(),
            rotationNotes = rotationNotes.trim(),
            notes = notes.trim(),
            playersJson = encodeOppPlayers(oppPlayers),
            zoneStatsJson = encodeZoneStats(zoneStats),
          )
        )
      }) { Text("Guardar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
  )
}

private fun encodeOppPlayers(list: List<OpponentPlayerEntry>): String {
  val arr = JSONArray()
  list.forEach { p ->
    arr.put(JSONObject().apply {
      put("jersey", p.jersey)
      put("name", p.name)
      put("pos", p.position)
    })
  }
  return arr.toString()
}

private fun decodeOppPlayers(json: String): List<OpponentPlayerEntry> = try {
  val arr = JSONArray(json)
  buildList {
    for (i in 0 until arr.length()) {
      val o = arr.getJSONObject(i)
      add(OpponentPlayerEntry(o.optString("jersey", "0"), o.optString("name", ""), o.optString("pos", "")))
    }
  }
} catch (_: Exception) {
  emptyList()
}

private fun encodeZoneStats(map: Map<CourtZone, Pair<Int, Int>>): String {
  val obj = JSONObject()
  map.forEach { (z, p) ->
    obj.put(z.code, JSONObject().apply {
      put("att", p.first)
      put("err", p.second)
    })
  }
  return obj.toString()
}

private fun decodeZoneStats(json: String): Map<CourtZone, Pair<Int, Int>> = try {
  val obj = JSONObject(json)
  CourtZone.entries.associateWith { z ->
    val zObj = obj.optJSONObject(z.code)
    if (zObj != null) zObj.optInt("att", 0) to zObj.optInt("err", 0) else 0 to 0
  }
} catch (_: Exception) {
  CourtZone.entries.associateWith { 0 to 0 }
}
