package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.PlayerEntity
import com.example.data.local.TeamEntity
import com.example.data.local.TrainingDrillEntity
import com.example.data.local.TrainingSessionEntity
import com.example.domain.model.DrillCategory
import com.example.domain.model.DrillIntensity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatMatchDate
import com.example.ui.theme.VolleyTheme
import org.json.JSONObject

@Composable
fun TrainingsScreen(
  activeTeam: TeamEntity?,
  players: List<PlayerEntity>,
  sessions: List<TrainingSessionEntity>,
  allDrills: List<TrainingDrillEntity>,
  onSaveSession: (TrainingSessionEntity) -> Unit,
  onDeleteSession: (Long) -> Unit,
  onSaveDrill: (TrainingDrillEntity) -> Unit,
  onDeleteDrill: (Long) -> Unit,
) {
  var editingSession by remember { mutableStateOf<TrainingSessionEntity?>(null) }
  var showSessionDialog by remember { mutableStateOf(false) }
  var deletingSession by remember { mutableStateOf<TrainingSessionEntity?>(null) }
  var addingDrillForSessionId by remember { mutableStateOf<Long?>(null) }
  var editingDrill by remember { mutableStateOf<TrainingDrillEntity?>(null) }
  var attendanceSession by remember { mutableStateOf<TrainingSessionEntity?>(null) }

  Scaffold(
    floatingActionButton = {
      if (activeTeam != null) {
        FloatingActionButton(
          onClick = {
            editingSession = null
            showSessionDialog = true
          },
          containerColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("add_training_fab"),
        ) {
          Icon(Icons.Default.Add, contentDescription = "Nuevo entrenamiento")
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
            message = "Selecciona un equipo para planificar sesiones y ejercicios.",
          )
        }
      } else if (sessions.isEmpty()) {
        item {
          EmptyStateBanner(
            title = "Sin entrenamientos planificados",
            message = "Crea sesiones con objetivos, intensidad, ejercicios detallados, asistencia y evaluación de jugadores.",
            icon = Icons.Default.FitnessCenter,
            actionLabel = "Crear Entrenamiento",
            onAction = {
              editingSession = null
              showSessionDialog = true
            },
          )
        }
      } else {
        item {
          SectionHeader(title = "Planificación de Entrenamientos (${sessions.size})")
        }
        items(sessions, key = { it.id }) { session ->
          val sessionDrills = allDrills.filter { it.sessionId == session.id }
          val attendanceMap = remember(session.attendanceJson) { decodeAttendance(session.attendanceJson) }
          val evalMap = remember(session.evaluationsJson) { decodeEvaluations(session.evaluationsJson) }
          val presentCount = attendanceMap.values.count { it }

          PulseCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(session.title, style = MaterialTheme.typography.titleMedium)
                Text(
                  "${formatMatchDate(session.dateMillis)} • ${session.durationMinutes} min",
                  style = MaterialTheme.typography.bodySmall,
                  color = VolleyTheme.colors.textMuted,
                )
              }
              StatusPill(text = session.intensity, color = VolleyTheme.colors.warning)
              IconButton(onClick = {
                editingSession = session
                showSessionDialog = true
              }) {
                Icon(Icons.Default.Edit, contentDescription = "Editar sesión")
              }
              IconButton(onClick = { deletingSession = session }) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar sesión", tint = VolleyTheme.colors.danger)
              }
            }

            if (session.objectives.isNotBlank()) {
              Spacer(Modifier.height(4.dp))
              Text("Objetivos: ${session.objectives}", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textSecondary)
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              StatusPill(text = "${sessionDrills.size} Ejercicios", color = VolleyTheme.colors.info)
              StatusPill(text = "Asistencia: $presentCount/${players.size}", color = VolleyTheme.colors.success)
              if (evalMap.isNotEmpty()) {
                val avg = evalMap.values.average()
                StatusPill(text = "Eval. prom: ${"%.1f".format(avg)}/5", color = VolleyTheme.colors.warning)
              }
            }

            if (sessionDrills.isNotEmpty()) {
              Spacer(Modifier.height(10.dp))
              Text("Ejercicios", style = MaterialTheme.typography.labelLarge)
              sessionDrills.forEach { d ->
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("${d.name} (${d.durationMinutes} min • ${d.repetitions})", style = MaterialTheme.typography.bodySmall)
                    Text(
                      "${d.category} • ${d.intensity}" + if (d.equipment.isNotBlank()) " • Mat: ${d.equipment}" else "",
                      style = MaterialTheme.typography.labelSmall,
                      color = VolleyTheme.colors.textMuted,
                    )
                  }
                  IconButton(onClick = {
                    editingDrill = d
                    addingDrillForSessionId = session.id
                  }) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar ejercicio", modifier = Modifier.size(16.dp))
                  }
                  IconButton(onClick = { onDeleteDrill(d.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar ejercicio", tint = VolleyTheme.colors.danger, modifier = Modifier.size(16.dp))
                  }
                }
              }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = {
                  editingDrill = null
                  addingDrillForSessionId = session.id
                },
                modifier = Modifier.weight(1f),
              ) { Text("+ Ejercicio") }
              OutlinedButton(
                onClick = { attendanceSession = session },
                modifier = Modifier.weight(1f),
              ) { Text("Asistencia / Eval.") }
            }
          }
        }
        item { Spacer(Modifier.height(72.dp)) }
      }
    }
  }

  if (showSessionDialog && activeTeam != null) {
    TrainingSessionDialog(
      teamId = activeTeam.id,
      initial = editingSession,
      onDismiss = { showSessionDialog = false },
      onSave = {
        onSaveSession(it)
        showSessionDialog = false
      },
    )
  }

  addingDrillForSessionId?.let { sessId ->
    DrillDialog(
      sessionId = sessId,
      initial = editingDrill,
      onDismiss = { addingDrillForSessionId = null },
      onSave = {
        onSaveDrill(it)
        addingDrillForSessionId = null
      },
    )
  }

  attendanceSession?.let { sess ->
    AttendanceAndEvalDialog(
      session = sess,
      players = players,
      onDismiss = { attendanceSession = null },
      onSave = { updated ->
        onSaveSession(updated)
        attendanceSession = null
      },
    )
  }

  deletingSession?.let { sess ->
    ConfirmDeleteDialog(
      title = "Eliminar entrenamiento",
      message = "¿Eliminar la sesión '${sess.title}' y sus ejercicios?",
      onConfirm = {
        onDeleteSession(sess.id)
        deletingSession = null
      },
      onDismiss = { deletingSession = null },
    )
  }
}

@Composable
private fun TrainingSessionDialog(
  teamId: Long,
  initial: TrainingSessionEntity?,
  onDismiss: () -> Unit,
  onSave: (TrainingSessionEntity) -> Unit,
) {
  var title by remember { mutableStateOf(initial?.title ?: "") }
  var duration by remember { mutableStateOf((initial?.durationMinutes ?: 90).toString()) }
  var objectives by remember { mutableStateOf(initial?.objectives ?: "") }
  var intensity by remember {
    mutableStateOf(initial?.intensity?.let { runCatching { DrillIntensity.valueOf(it) }.getOrNull() } ?: DrillIntensity.MEDIA)
  }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "Nueva Sesión" else "Editar Sesión") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it; errorMsg = null },
          label = { Text("Título de la sesión *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = duration,
          onValueChange = { duration = it.filter(Char::isDigit) },
          label = { Text("Duración (minutos)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Intensidad", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(DrillIntensity.entries) { i ->
            FilterChip(selected = intensity == i, onClick = { intensity = i }, label = { Text(i.displayName) })
          }
        }
        OutlinedTextField(value = objectives, onValueChange = { objectives = it }, label = { Text("Objetivos técnicos / tácticos") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Observaciones") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
        if (errorMsg != null) Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }
    },
    confirmButton = {
      Button(onClick = {
        if (title.isBlank()) {
          errorMsg = "El título es obligatorio."
          return@Button
        }
        onSave(
          TrainingSessionEntity(
            id = initial?.id ?: 0L,
            teamId = teamId,
            title = title.trim(),
            dateMillis = initial?.dateMillis ?: System.currentTimeMillis(),
            durationMinutes = duration.toIntOrNull() ?: 90,
            objectives = objectives.trim(),
            intensity = intensity.name,
            attendanceJson = initial?.attendanceJson ?: "{}",
            evaluationsJson = initial?.evaluationsJson ?: "{}",
            notes = notes.trim(),
            createdAt = initial?.createdAt ?: System.currentTimeMillis(),
          )
        )
      }) { Text("Guardar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
  )
}

@Composable
private fun DrillDialog(
  sessionId: Long,
  initial: TrainingDrillEntity?,
  onDismiss: () -> Unit,
  onSave: (TrainingDrillEntity) -> Unit,
) {
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var description by remember { mutableStateOf(initial?.description ?: "") }
  var objective by remember { mutableStateOf(initial?.objective ?: "") }
  var duration by remember { mutableStateOf((initial?.durationMinutes ?: 15).toString()) }
  var repetitions by remember { mutableStateOf(initial?.repetitions ?: "3x10") }
  var equipment by remember { mutableStateOf(initial?.equipment ?: "Balones, Conos") }
  var intensity by remember {
    mutableStateOf(initial?.intensity?.let { runCatching { DrillIntensity.valueOf(it) }.getOrNull() } ?: DrillIntensity.MEDIA)
  }
  var category by remember {
    mutableStateOf(initial?.category?.let { runCatching { DrillCategory.valueOf(it) }.getOrNull() } ?: DrillCategory.TECNICA)
  }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "Nuevo Ejercicio" else "Editar Ejercicio") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(value = name, onValueChange = { name = it; errorMsg = null }, label = { Text("Nombre *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = objective, onValueChange = { objective = it }, label = { Text("Objetivo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit) }, label = { Text("Minutos") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
          OutlinedTextField(value = repetitions, onValueChange = { repetitions = it }, label = { Text("Repeticiones") }, modifier = Modifier.weight(1f), singleLine = true)
        }
        OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("Material necesario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Categoría", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(DrillCategory.entries) { c ->
            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.displayName) })
          }
        }
        Text("Intensidad", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(DrillIntensity.entries) { i ->
            FilterChip(selected = intensity == i, onClick = { intensity = i }, label = { Text(i.displayName) })
          }
        }
        OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
        if (errorMsg != null) Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }
    },
    confirmButton = {
      Button(onClick = {
        if (name.isBlank()) {
          errorMsg = "El nombre del ejercicio es obligatorio."
          return@Button
        }
        onSave(
          TrainingDrillEntity(
            id = initial?.id ?: 0L,
            sessionId = sessionId,
            name = name.trim(),
            description = description.trim(),
            objective = objective.trim(),
            durationMinutes = duration.toIntOrNull() ?: 15,
            intensity = intensity.name,
            repetitions = repetitions.trim(),
            equipment = equipment.trim(),
            category = category.name,
            orderIndex = initial?.orderIndex ?: 0,
          )
        )
      }) { Text("Guardar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
  )
}

@Composable
private fun AttendanceAndEvalDialog(
  session: TrainingSessionEntity,
  players: List<PlayerEntity>,
  onDismiss: () -> Unit,
  onSave: (TrainingSessionEntity) -> Unit,
) {
  var attendance by remember { mutableStateOf(decodeAttendance(session.attendanceJson)) }
  var evaluations by remember { mutableStateOf(decodeEvaluations(session.evaluationsJson)) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Asistencia y Evaluación") },
    text = {
      LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (players.isEmpty()) {
          item { Text("No hay jugadores en la plantilla.", color = VolleyTheme.colors.textMuted) }
        } else {
          items(players) { p ->
            val present = attendance[p.id] ?: false
            val rating = evaluations[p.id] ?: 0
            PulseCard {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.clickable { attendance = attendance + (p.id to !present) },
                ) {
                  Checkbox(checked = present, onCheckedChange = { attendance = attendance + (p.id to it) })
                  Text("#${p.jerseyNumber} ${p.fullName.substringBefore(" ")}", style = MaterialTheme.typography.bodyMedium)
                }
                Row {
                  (1..5).forEach { star ->
                    IconButton(
                      onClick = { evaluations = evaluations + (p.id to star) },
                      modifier = Modifier.size(28.dp),
                    ) {
                      Icon(
                        Icons.Default.Star,
                        contentDescription = "Nota $star",
                        tint = if (star <= rating) VolleyTheme.colors.warning else VolleyTheme.colors.borderSubtle,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        onSave(
          session.copy(
            attendanceJson = encodeAttendance(attendance),
            evaluationsJson = encodeEvaluations(evaluations),
          )
        )
      }) { Text("Guardar") }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
  )
}

private fun decodeAttendance(json: String): Map<Long, Boolean> = try {
  val obj = JSONObject(json)
  buildMap {
    obj.keys().forEach { k -> k.toLongOrNull()?.let { put(it, obj.optBoolean(k)) } }
  }
} catch (_: Exception) {
  emptyMap()
}

private fun encodeAttendance(map: Map<Long, Boolean>): String {
  val obj = JSONObject()
  map.forEach { (k, v) -> obj.put(k.toString(), v) }
  return obj.toString()
}

private fun decodeEvaluations(json: String): Map<Long, Int> = try {
  val obj = JSONObject(json)
  buildMap {
    obj.keys().forEach { k -> k.toLongOrNull()?.let { put(it, obj.optInt(k)) } }
  }
} catch (_: Exception) {
  emptyMap()
}

private fun encodeEvaluations(map: Map<Long, Int>): String {
  val obj = JSONObject()
  map.forEach { (k, v) -> obj.put(k.toString(), v) }
  return obj.toString()
}
