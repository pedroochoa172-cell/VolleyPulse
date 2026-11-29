package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.data.local.PlayerEntity
import com.example.data.local.TeamEntity
import com.example.domain.logic.StatsCalculator
import com.example.domain.model.DominantHand
import com.example.domain.model.PlayerPosition
import com.example.domain.model.PlayerStatSummary
import com.example.domain.model.PlayerStatus
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.LineChartPoint
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TrendLineChart
import com.example.ui.theme.VolleyTheme
import java.util.Locale

@Composable
fun PlayersScreen(
  activeTeam: TeamEntity?,
  players: List<PlayerEntity>,
  playerStatsMap: Map<Long, PlayerStatSummary>,
  useMetricUnits: Boolean,
  statsDecimals: Int,
  onSavePlayer: (PlayerEntity) -> Unit,
  onDeletePlayer: (Long) -> Unit,
  onOpenPlayerDetail: (Long) -> Unit,
  onNavigateTeams: () -> Unit,
  onNavigateCompare: () -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var positionFilter by remember { mutableStateOf<PlayerPosition?>(null) }
  var editingPlayer by remember { mutableStateOf<PlayerEntity?>(null) }
  var showDialog by remember { mutableStateOf(false) }
  var deletingPlayer by remember { mutableStateOf<PlayerEntity?>(null) }

  val filteredPlayers = remember(players, searchQuery, positionFilter) {
    players.filter { p ->
      val matchesQuery = searchQuery.isBlank() ||
        p.fullName.contains(searchQuery, ignoreCase = true) ||
        p.jerseyNumber.toString() == searchQuery.trim()
      val matchesPos = positionFilter == null || p.primaryPosition == positionFilter?.name
      matchesQuery && matchesPos
    }
  }

  Scaffold(
    floatingActionButton = {
      if (activeTeam != null) {
        FloatingActionButton(
          onClick = {
            editingPlayer = null
            showDialog = true
          },
          containerColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("add_player_fab"),
        ) {
          Icon(Icons.Default.PersonAdd, contentDescription = "Agregar jugador")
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
            message = "Crea o selecciona un equipo primero para administrar sus jugadores.",
            actionLabel = "Ir a Equipos",
            onAction = onNavigateTeams,
          )
        }
      } else {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              placeholder = { Text("Buscar por nombre o #...") },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onNavigateCompare) {
              Icon(Icons.Default.CompareArrows, contentDescription = "Comparar", modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Comparar")
            }
          }
        }

        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = positionFilter == null,
                onClick = { positionFilter = null },
                label = { Text("Todos (${players.size})") },
              )
            }
            items(PlayerPosition.entries) { pos ->
              FilterChip(
                selected = positionFilter == pos,
                onClick = { positionFilter = if (positionFilter == pos) null else pos },
                label = { Text(pos.displayName) },
              )
            }
          }
        }

        if (filteredPlayers.isEmpty()) {
          item {
            EmptyStateBanner(
              title = "Plantilla vacía",
              message = "Agrega jugadores con número de camiseta, posición principal/secundaria, datos físicos y foto.",
              actionLabel = "Agregar Jugador",
              actionTestTag = "empty_add_player_button",
              onAction = {
                editingPlayer = null
                showDialog = true
              },
            )
          }
        } else {
          items(filteredPlayers, key = { it.id }) { player ->
            val pos = runCatching { PlayerPosition.valueOf(player.primaryPosition) }.getOrNull()
            val status = runCatching { PlayerStatus.valueOf(player.status) }.getOrNull()
            val stats = playerStatsMap[player.id]

            PulseCard(
              onClick = { onOpenPlayerDetail(player.id) },
              modifier = Modifier.testTag("player_card_${player.id}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                PlayerAvatar(
                  jerseyNumber = player.jerseyNumber,
                  photoUri = player.photoUri,
                  positionCode = player.primaryPosition,
                  isCaptain = player.isCaptain,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                      text = "#${player.jerseyNumber} ${player.fullName}",
                      style = MaterialTheme.typography.titleMedium,
                    )
                    if (player.isCaptain) {
                      Spacer(Modifier.width(6.dp))
                      StatusPill(text = "CAP", color = VolleyTheme.colors.info)
                    }
                  }
                  Text(
                    text = "${pos?.displayName ?: player.primaryPosition} • ${formatPhysical(player.heightCm, player.weightKg, useMetricUnits)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = VolleyTheme.colors.textSecondary,
                  )
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp),
                  ) {
                    StatusPill(
                      text = status?.displayName ?: player.status,
                      color = if (player.status == PlayerStatus.LESIONADO.name) VolleyTheme.colors.danger else VolleyTheme.colors.success,
                    )
                    StatusPill(
                      text = "Pts: ${stats?.totalPoints ?: 0}",
                      color = VolleyTheme.colors.info,
                    )
                    StatusPill(
                      text = "Atq: ${StatsCalculator.formatPercent(stats?.attackEfficiencyPercent, statsDecimals)}",
                      color = VolleyTheme.colors.warning,
                    )
                  }
                }
                IconButton(
                  onClick = {
                    editingPlayer = player
                    showDialog = true
                  },
                ) {
                  Icon(Icons.Default.Edit, contentDescription = "Editar jugador")
                }
                IconButton(onClick = { deletingPlayer = player }) {
                  Icon(Icons.Default.Delete, contentDescription = "Eliminar jugador", tint = VolleyTheme.colors.danger)
                }
              }
            }
          }
        }
        item { Spacer(Modifier.height(72.dp)) }
      }
    }
  }

  if (showDialog && activeTeam != null) {
    PlayerFormDialog(
      teamId = activeTeam.id,
      initial = editingPlayer,
      onDismiss = { showDialog = false },
      onSave = {
        onSavePlayer(it)
        showDialog = false
      },
    )
  }

  deletingPlayer?.let { p ->
    ConfirmDeleteDialog(
      title = "Eliminar jugador",
      message = "¿Eliminar a #${p.jerseyNumber} ${p.fullName} de la plantilla?",
      onConfirm = {
        onDeletePlayer(p.id)
        deletingPlayer = null
      },
      onDismiss = { deletingPlayer = null },
    )
  }
}

@Composable
fun PlayerDetailScreen(
  player: PlayerEntity?,
  events: List<MatchEventEntity>,
  matches: List<MatchEntity>,
  useMetricUnits: Boolean,
  statsDecimals: Int,
  onBack: () -> Unit,
  onEditPlayer: (PlayerEntity) -> Unit,
  onNavigateCompare: () -> Unit,
) {
  BackHandler(onBack = onBack)
  var showEdit by remember { mutableStateOf(false) }

  if (player == null) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      TextButton(onClick = onBack) { Text("Volver") }
      Text("Jugador no encontrado")
    }
    return
  }

  val stats = remember(player.id, events) { StatsCalculator.calculatePlayerStats(player.id, events) }
  val pos = runCatching { PlayerPosition.valueOf(player.primaryPosition) }.getOrNull()
  val secPos = player.secondaryPosition?.let { runCatching { PlayerPosition.valueOf(it) }.getOrNull() }
  val hand = runCatching { DominantHand.valueOf(player.dominantHand) }.getOrNull()

  // Evolution across matches where player participated
  val evolutionPoints = remember(matches, events, player.id) {
    matches
      .sortedBy { it.scheduledAt }
      .mapNotNull { m ->
        val mEvents = events.filter { it.matchId == m.id && it.playerId == player.id }
        if (mEvents.isEmpty()) null
        else {
          val mStats = StatsCalculator.calculatePlayerStats(player.id, mEvents)
          val eff = mStats.attackEfficiencyPercent ?: 0.0
          LineChartPoint(
            label = m.opponentName.take(6),
            value = eff.toFloat().coerceIn(-100f, 100f),
          )
        }
      }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
        }
        Text("Perfil Individual", style = MaterialTheme.typography.titleLarge)
        Row {
          IconButton(onClick = onNavigateCompare) {
            Icon(Icons.Default.CompareArrows, contentDescription = "Comparar jugadores")
          }
          IconButton(onClick = { showEdit = true }) {
            Icon(Icons.Default.Edit, contentDescription = "Editar jugador")
          }
        }
      }
    }

    item {
      PulseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          PlayerAvatar(
            jerseyNumber = player.jerseyNumber,
            photoUri = player.photoUri,
            positionCode = player.primaryPosition,
            size = 72.dp,
            isCaptain = player.isCaptain,
          )
          Spacer(Modifier.width(16.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text("#${player.jerseyNumber} ${player.fullName}", style = MaterialTheme.typography.headlineSmall)
            Text(
              text = "${pos?.displayName ?: player.primaryPosition}" +
                (secPos?.let { " / ${it.displayName}" } ?: ""),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "${player.age} años • ${formatPhysical(player.heightCm, player.weightKg, useMetricUnits)} • Mano: ${hand?.displayName ?: player.dominantHand}",
              style = MaterialTheme.typography.bodySmall,
              color = VolleyTheme.colors.textMuted,
            )
          }
        }
        if (player.notes.isNotBlank()) {
          Spacer(Modifier.height(10.dp))
          Text("Observaciones: ${player.notes}", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textSecondary)
        }
      }
    }

    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiMetricTile("Partidos", "${stats.matchesPlayed}", modifier = Modifier.weight(1f))
        KpiMetricTile("Puntos", "${stats.totalPoints}", accentColor = VolleyTheme.colors.success, modifier = Modifier.weight(1f))
        KpiMetricTile(
          "Efec. Ataque",
          StatsCalculator.formatPercent(stats.attackEfficiencyPercent, statsDecimals),
          accentColor = VolleyTheme.colors.info,
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      SectionHeader(title = "Desglose Estadístico Completo")
      Spacer(Modifier.height(8.dp))
      PulseCard {
        StatLine("Ataques efectivos (Puntos)", "${stats.attackPoints} / ${stats.attacksTotal}")
        StatLine("Ataques fallados", "${stats.attackErrors}")
        StatLine("Ataques bloqueados", "${stats.attackBlocked}")
        StatLine("Efectividad de ataque", StatsCalculator.formatPercent(stats.attackEfficiencyPercent, statsDecimals))
        StatLine("Saques directos (Ace)", "${stats.serveAces} / ${stats.servesTotal}")
        StatLine("Errores de saque", "${stats.serveErrors}")
        StatLine("Recepciones positivas (++ / +)", "${stats.receptionPerfect + stats.receptionPositive} / ${stats.receptionsTotal}")
        StatLine("Recepciones negativas / error", "${stats.receptionNegative} / ${stats.receptionErrors}")
        StatLine("Efectividad de recepción", StatsCalculator.formatPercent(stats.receptionEfficiencyPercent, statsDecimals))
        StatLine("Bloqueos (Punto / Positivos)", "${stats.blockPoints} / ${stats.blockPositive}")
        StatLine("Defensas positivas / Total", "${stats.defensePositive} / ${stats.defensesTotal}")
      }
    }

    item {
      SectionHeader(title = "Evolución de Efectividad de Ataque (%)")
      Spacer(Modifier.height(8.dp))
      PulseCard {
        if (evolutionPoints.isEmpty()) {
          Text(
            text = "Sin datos suficientes por partido para graficar evolución (N/A).",
            style = MaterialTheme.typography.bodyMedium,
            color = VolleyTheme.colors.textMuted,
          )
        } else {
          TrendLineChart(points = evolutionPoints, lineColor = VolleyTheme.colors.success)
        }
      }
    }
  }

  if (showEdit) {
    PlayerFormDialog(
      teamId = player.teamId,
      initial = player,
      onDismiss = { showEdit = false },
      onSave = {
        onEditPlayer(it)
        showEdit = false
      },
    )
  }
}

@Composable
private fun StatLine(label: String, value: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 5.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = VolleyTheme.colors.textSecondary)
    Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
  }
}

@Composable
private fun PlayerFormDialog(
  teamId: Long,
  initial: PlayerEntity?,
  onDismiss: () -> Unit,
  onSave: (PlayerEntity) -> Unit,
) {
  var fullName by remember { mutableStateOf(initial?.fullName ?: "") }
  var jersey by remember { mutableStateOf(initial?.jerseyNumber?.toString() ?: "") }
  var age by remember { mutableStateOf(initial?.age?.toString() ?: "19") }
  var heightCm by remember { mutableStateOf(initial?.heightCm?.toString() ?: "182") }
  var weightKg by remember { mutableStateOf(initial?.weightKg?.toString() ?: "74") }
  var primaryPos by remember {
    mutableStateOf(
      initial?.primaryPosition?.let { runCatching { PlayerPosition.valueOf(it) }.getOrNull() }
        ?: PlayerPosition.PUNTA_RECEPTOR
    )
  }
  var secondaryPos by remember {
    mutableStateOf(initial?.secondaryPosition?.let { runCatching { PlayerPosition.valueOf(it) }.getOrNull() })
  }
  var dominantHand by remember {
    mutableStateOf(
      initial?.dominantHand?.let { runCatching { DominantHand.valueOf(it) }.getOrNull() }
        ?: DominantHand.DERECHA
    )
  }
  var status by remember {
    mutableStateOf(
      initial?.status?.let { runCatching { PlayerStatus.valueOf(it) }.getOrNull() }
        ?: PlayerStatus.TITULAR
    )
  }
  var isCaptain by remember { mutableStateOf(initial?.isCaptain ?: false) }
  var photoUri by remember { mutableStateOf(initial?.photoUri) }
  var notes by remember { mutableStateOf(initial?.notes ?: "") }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri -> if (uri != null) photoUri = uri.toString() },
  )

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (initial == null) "Nuevo Jugador" else "Editar Jugador") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .fillMaxWidth()
            .clickable {
              photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
        ) {
          Box(
            modifier = Modifier
              .size(52.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            if (!photoUri.isNullOrBlank()) {
              AsyncImage(
                model = Uri.parse(photoUri),
                contentDescription = "Foto del jugador",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
              )
            } else {
              Icon(Icons.Default.Add, contentDescription = "Elegir foto")
            }
          }
          Spacer(Modifier.width(10.dp))
          Text("Seleccionar fotografía", style = MaterialTheme.typography.bodyMedium)
        }

        OutlinedTextField(
          value = fullName,
          onValueChange = { fullName = it; errorMsg = null },
          label = { Text("Nombre completo *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("player_name_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = jersey,
            onValueChange = { jersey = it.filter(Char::isDigit); errorMsg = null },
            label = { Text("Camiseta # *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f).testTag("player_jersey_input"),
          )
          OutlinedTextField(
            value = age,
            onValueChange = { age = it.filter(Char::isDigit) },
            label = { Text("Edad") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = heightCm,
            onValueChange = { heightCm = it.filter(Char::isDigit) },
            label = { Text("Estatura (cm)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = weightKg,
            onValueChange = { weightKg = it.filter(Char::isDigit) },
            label = { Text("Peso (kg)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }

        Text("Posición Principal", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(PlayerPosition.entries) { pos ->
            FilterChip(
              selected = primaryPos == pos,
              onClick = { primaryPos = pos },
              label = { Text(pos.displayName) },
            )
          }
        }

        Text("Posición Secundaria", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            FilterChip(
              selected = secondaryPos == null,
              onClick = { secondaryPos = null },
              label = { Text("Ninguna") },
            )
          }
          items(PlayerPosition.entries) { pos ->
            FilterChip(
              selected = secondaryPos == pos,
              onClick = { secondaryPos = pos },
              label = { Text(pos.shortCode) },
            )
          }
        }

        Text("Mano Dominante", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          DominantHand.entries.forEach { h ->
            FilterChip(
              selected = dominantHand == h,
              onClick = { dominantHand = h },
              label = { Text(h.displayName) },
            )
          }
        }

        Text("Estado en el equipo", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(PlayerStatus.entries) { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(st.displayName) },
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.clickable { isCaptain = !isCaptain },
        ) {
          Checkbox(checked = isCaptain, onCheckedChange = { isCaptain = it })
          Text("Designar como Capitán del equipo")
        }

        OutlinedTextField(
          value = notes,
          onValueChange = { notes = it },
          label = { Text("Observaciones") },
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
          val num = jersey.toIntOrNull()
          if (fullName.isBlank() || num == null) {
            errorMsg = "Nombre y número de camiseta son obligatorios."
            return@Button
          }
          onSave(
            PlayerEntity(
              id = initial?.id ?: 0L,
              teamId = teamId,
              fullName = fullName.trim(),
              jerseyNumber = num,
              age = age.toIntOrNull() ?: 18,
              heightCm = heightCm.toIntOrNull() ?: 180,
              weightKg = weightKg.toIntOrNull() ?: 75,
              primaryPosition = primaryPos.name,
              secondaryPosition = secondaryPos?.name,
              dominantHand = dominantHand.name,
              status = status.name,
              isCaptain = isCaptain,
              photoUri = photoUri,
              notes = notes.trim(),
              createdAt = initial?.createdAt ?: System.currentTimeMillis(),
            )
          )
        },
        modifier = Modifier.testTag("save_player_button"),
      ) {
        Text("Guardar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancelar") }
    },
  )
}

private fun formatPhysical(heightCm: Int, weightKg: Int, metric: Boolean): String {
  return if (metric) {
    "${heightCm}cm • ${weightKg}kg"
  } else {
    val totalInches = (heightCm / 2.54).toInt()
    val feet = totalInches / 12
    val inches = totalInches % 12
    val lbs = (weightKg * 2.20462).toInt()
    String.format(Locale.US, "%d'%d\" • %dlb", feet, inches, lbs)
  }
}
