package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.SportsVolleyball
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.data.local.PlayerEntity
import com.example.data.local.TeamEntity
import com.example.domain.logic.StatsCalculator
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.PulseCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.VolleyTheme

@Composable
fun TeamsScreen(
  teams: List<TeamEntity>,
  allPlayers: List<PlayerEntity>,
  allMatches: List<MatchEntity>,
  allEvents: List<MatchEventEntity>,
  statsDecimals: Int,
  onSaveTeam: (TeamEntity) -> Unit,
  onSetActiveTeam: (Long) -> Unit,
  onDeleteTeam: (Long) -> Unit,
) {
  var editingTeam by remember { mutableStateOf<TeamEntity?>(null) }
  var showDialog by remember { mutableStateOf(false) }
  var deletingTeam by remember { mutableStateOf<TeamEntity?>(null) }
  var seasonFilter by remember { mutableStateOf("Todas") }

  val seasons = remember(teams) {
    listOf("Todas") + teams.map { it.season }.filter { it.isNotBlank() }.distinct().sortedDescending()
  }
  val filteredTeams = remember(teams, seasonFilter) {
    if (seasonFilter == "Todas") teams else teams.filter { it.season == seasonFilter }
  }

  Scaffold(
    floatingActionButton = {
      FloatingActionButton(
        onClick = {
          editingTeam = null
          showDialog = true
        },
        containerColor = MaterialTheme.colorScheme.primary,
        modifier = Modifier.testTag("add_team_fab"),
      ) {
        Icon(Icons.Default.Add, contentDescription = "Crear equipo")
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
      if (seasons.size > 2) {
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(seasons) { s ->
              FilterChip(
                selected = seasonFilter == s,
                onClick = { seasonFilter = s },
                label = { Text(s) },
              )
            }
          }
        }
      }

      if (filteredTeams.isEmpty()) {
        item {
          EmptyStateBanner(
            title = "Sin equipos registrados",
            message = "Agrega tu equipo con categoría, rama, temporada y escudo para administrar jugadores y partidos.",
            actionLabel = "Crear Equipo",
            actionTestTag = "empty_create_team_button",
            onAction = {
              editingTeam = null
              showDialog = true
            },
          )
        }
      } else {
        items(filteredTeams, key = { it.id }) { team ->
          val teamPlayers = allPlayers.filter { it.teamId == team.id }
          val teamMatches = allMatches.filter { it.teamId == team.id }
          val teamEvents = allEvents.filter { it.teamId == team.id }
          val stats = StatsCalculator.calculateTeamStats(teamMatches, teamEvents)

          PulseCard(
            onClick = { onSetActiveTeam(team.id) },
            borderColor = if (team.isActive) MaterialTheme.colorScheme.primary else VolleyTheme.colors.borderSubtle,
            modifier = Modifier.testTag("team_card_${team.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .size(52.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primaryContainer)
                  .border(
                    width = 2.dp,
                    color = if (team.isActive) MaterialTheme.colorScheme.primary else VolleyTheme.colors.borderSubtle,
                    shape = CircleShape,
                  ),
                contentAlignment = Alignment.Center,
              ) {
                if (!team.crestUri.isNullOrBlank()) {
                  AsyncImage(
                    model = Uri.parse(team.crestUri),
                    contentDescription = "Escudo ${team.name}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                  )
                } else {
                  Icon(
                    imageVector = Icons.Default.SportsVolleyball,
                    contentDescription = team.name,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                  )
                }
              }

              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(team.name, style = MaterialTheme.typography.titleMedium)
                  if (team.isActive) {
                    Spacer(Modifier.width(8.dp))
                    StatusPill(text = "ACTIVO", color = VolleyTheme.colors.success)
                  }
                }
                Text(
                  text = "${team.category} • ${team.branch} • Temp. ${team.season}",
                  style = MaterialTheme.typography.bodySmall,
                  color = VolleyTheme.colors.textSecondary,
                )
                if (team.coachName.isNotBlank()) {
                  Text(
                    text = "DT: ${team.coachName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VolleyTheme.colors.textMuted,
                  )
                }
              }
              IconButton(
                onClick = {
                  editingTeam = team
                  showDialog = true
                },
              ) {
                Icon(Icons.Default.Edit, contentDescription = "Editar equipo")
              }
              IconButton(onClick = { deletingTeam = team }) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar equipo", tint = VolleyTheme.colors.danger)
              }
            }

            if (team.description.isNotBlank()) {
              Spacer(Modifier.height(8.dp))
              Text(team.description, style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textMuted)
            }

            Spacer(Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              StatusPill(text = "${teamPlayers.size} Jugadores", color = VolleyTheme.colors.info)
              StatusPill(text = "${teamMatches.size} Partidos", color = VolleyTheme.colors.warning)
              StatusPill(
                text = "Ataque ${StatsCalculator.formatPercent(stats.attackEfficiencyPercent, statsDecimals)}",
                color = VolleyTheme.colors.success,
              )
            }

            if (!team.isActive) {
              Spacer(Modifier.height(10.dp))
              OutlinedButton(
                onClick = { onSetActiveTeam(team.id) },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Establecer como Equipo Activo")
              }
            }
          }
        }
      }
      item { Spacer(Modifier.height(72.dp)) }
    }
  }

  if (showDialog) {
    TeamFormDialog(
      initial = editingTeam,
      onDismiss = { showDialog = false },
      onSave = {
        onSaveTeam(it)
        showDialog = false
      },
    )
  }

  deletingTeam?.let { t ->
    ConfirmDeleteDialog(
      title = "Eliminar equipo",
      message = "¿Eliminar '${t.name}' junto con sus jugadores, partidos y estadísticas locales?",
      onConfirm = {
        onDeleteTeam(t.id)
        deletingTeam = null
      },
      onDismiss = { deletingTeam = null },
    )
  }
}

@Composable
private fun TeamFormDialog(
  initial: TeamEntity?,
  onDismiss: () -> Unit,
  onSave: (TeamEntity) -> Unit,
) {
  var name by remember { mutableStateOf(initial?.name ?: "") }
  var category by remember { mutableStateOf(initial?.category ?: "Mayor") }
  var branch by remember { mutableStateOf(initial?.branch ?: "Femenino") }
  var season by remember { mutableStateOf(initial?.season ?: "2026") }
  var coachName by remember { mutableStateOf(initial?.coachName ?: "") }
  var description by remember { mutableStateOf(initial?.description ?: "") }
  var crestUri by remember { mutableStateOf(initial?.crestUri) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val picker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri -> if (uri != null) crestUri = uri.toString() },
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "Nuevo Equipo" else "Editar Equipo") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        ) {
          Box(
            modifier = Modifier
              .size(56.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            if (!crestUri.isNullOrBlank()) {
              AsyncImage(
                model = Uri.parse(crestUri),
                contentDescription = "Escudo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
              )
            } else {
              Icon(Icons.Default.Image, contentDescription = "Seleccionar escudo")
            }
          }
          Spacer(Modifier.width(12.dp))
          Text("Tocar para elegir escudo / logo", style = MaterialTheme.typography.bodyMedium)
        }

        OutlinedTextField(
          value = name,
          onValueChange = { name = it; errorMsg = null },
          label = { Text("Nombre del equipo *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("team_name_input"),
        )
        OutlinedTextField(
          value = category,
          onValueChange = { category = it },
          label = { Text("Categoría (ej. Sub-18, Mayor)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("Femenino", "Masculino", "Mixto").forEach { option ->
            FilterChip(
              selected = branch == option,
              onClick = { branch = option },
              label = { Text(option) },
            )
          }
        }
        OutlinedTextField(
          value = season,
          onValueChange = { season = it },
          label = { Text("Temporada") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = coachName,
          onValueChange = { coachName = it },
          label = { Text("Entrenador") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Descripción") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        if (errorMsg != null) {
          Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (name.isBlank()) {
            errorMsg = "El nombre del equipo es obligatorio."
            return@Button
          }
          onSave(
            TeamEntity(
              id = initial?.id ?: 0L,
              name = name.trim(),
              category = category.trim().ifBlank { "General" },
              branch = branch,
              season = season.trim().ifBlank { "2026" },
              coachName = coachName.trim(),
              description = description.trim(),
              crestUri = crestUri,
              isActive = initial?.isActive ?: true,
              createdAt = initial?.createdAt ?: System.currentTimeMillis(),
            )
          )
        },
        modifier = Modifier.testTag("save_team_button"),
      ) {
        Text("Guardar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    },
  )
}
