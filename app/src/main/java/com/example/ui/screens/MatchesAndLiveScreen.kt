package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PublishedWithChanges
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.data.local.MatchSetEntity
import com.example.data.local.TeamEntity
import com.example.data.preferences.UserPreferences
import com.example.domain.model.ActionCategory
import com.example.domain.model.ActionOutcome
import com.example.domain.model.CourtZone
import com.example.domain.model.MatchStatus
import com.example.domain.model.NormalizedPoint
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VolleyballCourt
import com.example.ui.components.formatElapsedTime
import com.example.ui.components.formatMatchDate
import com.example.ui.theme.VolleyTheme
import com.example.ui.viewmodel.LiveMatchViewModel

@Composable
fun MatchesScreen(
  activeTeam: TeamEntity?,
  matches: List<MatchEntity>,
  allSets: List<MatchSetEntity>,
  prefs: UserPreferences,
  onCreateMatch: (
    opponent: String,
    tournament: String,
    setsToWin: Int,
    pointsPerSet: Int,
    decidingPoints: Int,
    maxSubs: Int,
    maxLiberos: Int,
    useLineup: Boolean,
    startNow: Boolean,
    onCreated: (Long) -> Unit,
  ) -> Unit,
  onOpenMatch: (Long) -> Unit,
  onDeleteMatch: (Long) -> Unit,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var deletingMatch by remember { mutableStateOf<MatchEntity?>(null) }

  Scaffold(
    floatingActionButton = {
      if (activeTeam != null) {
        FloatingActionButton(
          onClick = { showCreateDialog = true },
          containerColor = MaterialTheme.colorScheme.primary,
          modifier = Modifier.testTag("create_match_fab"),
        ) {
          Icon(Icons.Default.Add, contentDescription = "Nuevo partido")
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
            message = "Crea o selecciona un equipo primero para programar y registrar partidos.",
          )
        }
      } else if (matches.isEmpty()) {
        item {
          EmptyStateBanner(
            title = "Sin partidos registrados",
            message = "Crea un partido para llevar marcador, rotaciones en vivo, sustituciones, líbero y estadísticas.",
            actionLabel = "Crear Partido",
            actionTestTag = "empty_create_match_button",
            onAction = { showCreateDialog = true },
          )
        }
      } else {
        item {
          SectionHeader(title = "Partidos de ${activeTeam.name} (${matches.size})")
        }
        items(matches, key = { it.id }) { match ->
          val status = runCatching { MatchStatus.valueOf(match.status) }.getOrNull() ?: MatchStatus.PROGRAMADO
          val sets = allSets.filter { it.matchId == match.id }.sortedBy { it.setNumber }
          val statusColor = when (status) {
            MatchStatus.EN_VIVO -> VolleyTheme.colors.success
            MatchStatus.PROGRAMADO -> VolleyTheme.colors.info
            MatchStatus.FINALIZADO -> if (match.ourSetsWon >= match.opponentSetsWon) VolleyTheme.colors.success else VolleyTheme.colors.danger
          }

          PulseCard(
            onClick = { onOpenMatch(match.id) },
            borderColor = if (status == MatchStatus.EN_VIVO) VolleyTheme.colors.success else VolleyTheme.colors.borderSubtle,
            modifier = Modifier.testTag("match_card_${match.id}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                StatusPill(text = status.displayName, color = statusColor)
                Spacer(Modifier.height(6.dp))
                Text(
                  text = "${activeTeam.name} vs ${match.opponentName}",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text = "${match.tournament} • ${formatMatchDate(match.scheduledAt)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = VolleyTheme.colors.textMuted,
                )
              }
              Column(horizontalAlignment = Alignment.End) {
                Text(
                  text = "${match.ourSetsWon} - ${match.opponentSetsWon}",
                  style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                  color = statusColor,
                )
                Text(
                  text = "Sets",
                  style = MaterialTheme.typography.labelSmall,
                  color = VolleyTheme.colors.textMuted,
                )
              }
              IconButton(onClick = { deletingMatch = match }) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar partido", tint = VolleyTheme.colors.danger)
              }
            }
            if (sets.isNotEmpty()) {
              Spacer(Modifier.height(8.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                sets.forEach { s ->
                  StatusPill(text = "S${s.setNumber}: ${s.ourScore}-${s.opponentScore}", color = VolleyTheme.colors.textSecondary)
                }
              }
            }
          }
        }
        item { Spacer(Modifier.height(72.dp)) }
      }
    }
  }

  if (showCreateDialog && activeTeam != null) {
    CreateMatchDialog(
      prefs = prefs,
      onDismiss = { showCreateDialog = false },
      onCreate = { opp, tour, setsWin, pts, decPts, maxSubs, maxLibs, useLineup, startNow ->
        showCreateDialog = false
        onCreateMatch(opp, tour, setsWin, pts, decPts, maxSubs, maxLibs, useLineup, startNow, onOpenMatch)
      },
    )
  }

  deletingMatch?.let { m ->
    ConfirmDeleteDialog(
      title = "Eliminar partido",
      message = "¿Eliminar el partido vs ${m.opponentName} y todos sus eventos registrados?",
      onConfirm = {
        onDeleteMatch(m.id)
        deletingMatch = null
      },
      onDismiss = { deletingMatch = null },
    )
  }
}

@Composable
private fun CreateMatchDialog(
  prefs: UserPreferences,
  onDismiss: () -> Unit,
  onCreate: (String, String, Int, Int, Int, Int, Int, Boolean, Boolean) -> Unit,
) {
  var opponent by remember { mutableStateOf("") }
  var tournament by remember { mutableStateOf("Liga") }
  var setsToWin by remember { mutableStateOf(prefs.defaultSetsToWin.toString()) }
  var pointsPerSet by remember { mutableStateOf(prefs.defaultPointsPerSet.toString()) }
  var decidingPoints by remember { mutableStateOf(prefs.defaultDecidingSetPoints.toString()) }
  var maxSubs by remember { mutableStateOf(prefs.defaultMaxSubsPerSet.toString()) }
  var maxLiberos by remember { mutableStateOf(prefs.defaultMaxLiberos.toString()) }
  var useLineup by remember { mutableStateOf(true) }
  var startNow by remember { mutableStateOf(true) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Nuevo Partido") },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = opponent,
          onValueChange = { opponent = it; errorMsg = null },
          label = { Text("Equipo contrario *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("match_opponent_input"),
        )
        OutlinedTextField(
          value = tournament,
          onValueChange = { tournament = it },
          label = { Text("Torneo / Competición") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = setsToWin,
            onValueChange = { setsToWin = it.filter(Char::isDigit) },
            label = { Text("Sets a ganar") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = pointsPerSet,
            onValueChange = { pointsPerSet = it.filter(Char::isDigit) },
            label = { Text("Pts/Set") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = decidingPoints,
            onValueChange = { decidingPoints = it.filter(Char::isDigit) },
            label = { Text("Set decisivo") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = maxSubs,
            onValueChange = { maxSubs = it.filter(Char::isDigit) },
            label = { Text("Cambios/Set") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = maxLiberos,
          onValueChange = { maxLiberos = it.filter(Char::isDigit) },
          label = { Text("Máx. Líberos simultáneos (1 o 2)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = useLineup, onCheckedChange = { useLineup = it })
          Text("Usar alineación inicial actual de la Cancha")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = startNow, onCheckedChange = { startNow = it })
          Text("Iniciar registro en vivo inmediatamente")
        }
        if (errorMsg != null) {
          Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (opponent.isBlank()) {
            errorMsg = "Ingresa el nombre del equipo contrario."
            return@Button
          }
          onCreate(
            opponent.trim(),
            tournament.trim(),
            (setsToWin.toIntOrNull() ?: 3).coerceIn(1, 5),
            (pointsPerSet.toIntOrNull() ?: 25).coerceIn(10, 50),
            (decidingPoints.toIntOrNull() ?: 15).coerceIn(5, 30),
            (maxSubs.toIntOrNull() ?: 6).coerceIn(1, 18),
            (maxLiberos.toIntOrNull() ?: 1).coerceIn(1, 2),
            useLineup,
            startNow,
          )
        },
        modifier = Modifier.testTag("confirm_create_match_button"),
      ) {
        Text("Crear")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
  )
}

@Composable
fun LiveMatchScreen(
  teamName: String,
  viewModel: LiveMatchViewModel,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val match = uiState.match
  val currentSet = uiState.currentSet
  val players = uiState.players
  val playerMap = remember(players) { players.associateBy { it.id } }

  var selectedZone by remember { mutableStateOf(CourtZone.Z4) }
  var selectedPlayerId by remember { mutableStateOf<Long?>(null) }
  var selectedCategory by remember { mutableStateOf(ActionCategory.ATAQUE) }
  var captureSpatialTap by remember { mutableStateOf(false) }
  var pendingSpatialPoint by remember { mutableStateOf<NormalizedPoint?>(null) }

  var showLiberoDialog by remember { mutableStateOf(false) }
  var showSubDialog by remember { mutableStateOf(false) }
  var showAssignDialogFor by remember { mutableStateOf<CourtZone?>(null) }
  var editingEvent by remember { mutableStateOf<MatchEventEntity?>(null) }
  var confirmFinish by remember { mutableStateOf(false) }

  if (match == null || currentSet == null) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
      Text("Cargando partido...")
    }
    return
  }

  val isFinished = match.status == MatchStatus.FINALIZADO.name
  val activePlayerId = selectedPlayerId ?: uiState.courtState.effectivePlayerInZone(selectedZone)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Top Header Bar
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
          Text(
            text = "$teamName vs ${match.opponentName}",
            style = MaterialTheme.typography.titleMedium,
          )
          Text(
            text = "${match.tournament} • Set ${currentSet.setNumber} • Rot. ${uiState.courtState.rotation.code}",
            style = MaterialTheme.typography.bodySmall,
            color = VolleyTheme.colors.textMuted,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.Timer, contentDescription = "Tiempo", modifier = Modifier.size(16.dp), tint = VolleyTheme.colors.info)
          Spacer(Modifier.width(4.dp))
          Text(formatElapsedTime(uiState.elapsedSeconds), style = MaterialTheme.typography.labelLarge)
          if (!isFinished) {
            IconButton(
              onClick = { if (uiState.isTimerRunning) viewModel.pauseTimer() else viewModel.startMatchOrResume() },
            ) {
              Icon(
                if (uiState.isTimerRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "Cronómetro",
              )
            }
          }
        }
      }
    }

    // Main Scoreboard Card
    item {
      PulseCard(
        containerColor = MaterialTheme.colorScheme.surface,
        borderColor = if (isFinished) VolleyTheme.colors.info else VolleyTheme.colors.success,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Our Team Score
          Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (match.isOurServe) {
                Icon(
                  Icons.Default.SportsVolleyball,
                  contentDescription = "Nuestro saque",
                  tint = VolleyTheme.colors.success,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
              }
              Text(teamName, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
            Text(
              text = "${currentSet.ourScore}",
              style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp),
              color = VolleyTheme.colors.success,
              modifier = Modifier.testTag("our_score_text"),
            )
            if (!isFinished) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                  onClick = { viewModel.adjustScoreManually(-1, 0) },
                  contentPadding = PaddingValues(horizontal = 10.dp),
                ) { Text("-1") }
                Button(
                  onClick = { viewModel.adjustScoreManually(+1, 0) },
                  contentPadding = PaddingValues(horizontal = 10.dp),
                  modifier = Modifier.testTag("manual_our_plus_button"),
                ) { Text("+1") }
              }
            }
          }

          // Sets Counter in Middle
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("SETS", style = MaterialTheme.typography.labelSmall, color = VolleyTheme.colors.textMuted)
            Text(
              text = "${match.ourSetsWon} : ${match.opponentSetsWon}",
              style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = { viewModel.toggleServePossession() }) {
              Text(if (match.isOurServe) "Saque: Nuestro" else "Saque: Rival", style = MaterialTheme.typography.labelSmall)
            }
          }

          // Opponent Score
          Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              if (!match.isOurServe) {
                Icon(
                  Icons.Default.SportsVolleyball,
                  contentDescription = "Saque rival",
                  tint = VolleyTheme.colors.warning,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
              }
              Text(match.opponentName, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
            Text(
              text = "${currentSet.opponentScore}",
              style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp),
              color = VolleyTheme.colors.danger,
              modifier = Modifier.testTag("opp_score_text"),
            )
            if (!isFinished) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                  onClick = { viewModel.adjustScoreManually(0, -1) },
                  contentPadding = PaddingValues(horizontal = 10.dp),
                ) { Text("-1") }
                Button(
                  onClick = { viewModel.adjustScoreManually(0, +1) },
                  colors = ButtonDefaults.buttonColors(containerColor = VolleyTheme.colors.danger),
                  contentPadding = PaddingValues(horizontal = 10.dp),
                  modifier = Modifier.testTag("manual_opp_plus_button"),
                ) { Text("+1") }
              }
            }
          }
        }

        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          StatusPill(text = "T.F. Nuestro: ${currentSet.ourTimeouts}/2", color = VolleyTheme.colors.info)
          StatusPill(text = "Cambios: ${currentSet.subsUsed}/${match.maxSubsPerSet}", color = VolleyTheme.colors.warning)
          StatusPill(text = "T.F. Rival: ${currentSet.opponentTimeouts}/2", color = VolleyTheme.colors.textMuted)
        }
      }
    }

    // Interactive Court (tap zone to select player & optionally capture x,y)
    item {
      if (!isFinished) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (captureSpatialTap) "Toca la cancha para fijar coordenada exacta" else "Toca una zona para seleccionar jugador",
            style = MaterialTheme.typography.bodySmall,
            color = if (captureSpatialTap) VolleyTheme.colors.success else VolleyTheme.colors.textMuted,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Mapa exacto", style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.width(6.dp))
            Switch(checked = captureSpatialTap, onCheckedChange = { captureSpatialTap = it })
          }
        }
      }

      VolleyballCourt(
        courtState = uiState.courtState,
        players = players,
        selectedZone = selectedZone,
        onZoneClick = { zone ->
          selectedZone = zone
          selectedPlayerId = uiState.courtState.effectivePlayerInZone(zone)
          if (selectedPlayerId == null && !isFinished) {
            showAssignDialogFor = zone
          }
        },
        onSpatialTap = if (captureSpatialTap && !isFinished) {
          { zone, pt ->
            selectedZone = zone
            selectedPlayerId = uiState.courtState.effectivePlayerInZone(zone)
            pendingSpatialPoint = pt
          }
        } else null,
      )

      if (pendingSpatialPoint != null) {
        Text(
          text = "Coordenada fijada en ${selectedZone.code} (${(pendingSpatialPoint!!.x * 100).toInt()}%, ${(pendingSpatialPoint!!.y * 100).toInt()}%) — elige la acción abajo",
          style = MaterialTheme.typography.labelSmall,
          color = VolleyTheme.colors.success,
          modifier = Modifier.padding(top = 4.dp),
        )
      }
    }

    // 2-Tap Fast Action Console (only when match is active)
    if (!isFinished) {
      item {
        PulseCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val activePlayer = activePlayerId?.let { playerMap[it] }
            Text(
              text = "Jugador: ${activePlayer?.let { "#${it.jerseyNumber} ${it.fullName}" } ?: "Zona ${selectedZone.code} (Sin jugador)"}",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            TextButton(onClick = { showAssignDialogFor = selectedZone }) {
              Text("Cambiar ${selectedZone.code}")
            }
          }

          // Quick player chips for everyone on court
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(CourtZone.entries) { z ->
              val pid = uiState.courtState.effectivePlayerInZone(z)
              val p = pid?.let { playerMap[it] }
              FilterChip(
                selected = selectedZone == z,
                onClick = {
                  selectedZone = z
                  selectedPlayerId = pid
                },
                label = { Text("${z.code}: ${p?.let { "#${it.jerseyNumber}" } ?: "—"}") },
              )
            }
          }

          Spacer(Modifier.height(8.dp))
          // Action Category Tabs
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ActionCategory.entries) { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = cat },
                label = { Text(cat.displayName) },
                modifier = Modifier.testTag("cat_${cat.name}"),
              )
            }
          }

          Spacer(Modifier.height(10.dp))
          // Big Match-Ready Outcome Buttons
          val outcomes = ActionOutcome.entries.filter { it.category == selectedCategory }
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            outcomes.chunked(2).forEach { pair ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                pair.forEach { outcome ->
                  val btnColor = when {
                    outcome.isOurPoint -> VolleyTheme.colors.success
                    outcome.isOpponentPoint -> VolleyTheme.colors.danger
                    outcome.isPositive -> VolleyTheme.colors.info
                    else -> VolleyTheme.colors.cardElevated
                  }
                  Button(
                    onClick = {
                      val pt = pendingSpatialPoint ?: NormalizedPoint(selectedZone.defaultNormX, selectedZone.defaultNormY)
                      viewModel.recordAction(
                        playerId = activePlayerId,
                        zone = selectedZone,
                        outcome = outcome,
                        coordX = pt.x,
                        coordY = pt.y,
                      )
                      pendingSpatialPoint = null
                    },
                    colors = ButtonDefaults.buttonColors(
                      containerColor = btnColor,
                      contentColor = if (btnColor == VolleyTheme.colors.cardElevated) Color.White else Color.Black,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                      .weight(1f)
                      .height(54.dp)
                      .testTag("action_${outcome.name}"),
                  ) {
                    Text(
                      text = outcome.shortLabel,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                      maxLines = 1,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Live Match Controls: Undo, Rotate, Timeouts, Libero, Sub, Next Set, Finish
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { viewModel.undoLastEvent() },
            enabled = uiState.events.any { it.setNumber == currentSet.setNumber },
            modifier = Modifier.weight(1f).testTag("undo_event_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Deshacer", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Deshacer")
          }
          OutlinedButton(
            onClick = { viewModel.rotateManual(false) },
            modifier = Modifier.weight(1f).testTag("live_rotate_ccw_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "Rotar antihorario", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Atrás")
          }
          OutlinedButton(
            onClick = { viewModel.rotateManual(true) },
            modifier = Modifier.weight(1f).testTag("live_rotate_cw_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotar horario", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Rotar")
          }
        }
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { showLiberoDialog = true },
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Líbero")
          }
          OutlinedButton(
            onClick = { showSubDialog = true },
            modifier = Modifier.weight(1f),
          ) {
            Icon(Icons.Default.PublishedWithChanges, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Cambio")
          }
        }
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { viewModel.callTimeout(true) },
            modifier = Modifier.weight(1f),
          ) { Text("T.F. Nuestro") }
          OutlinedButton(
            onClick = { viewModel.callTimeout(false) },
            modifier = Modifier.weight(1f),
          ) { Text("T.F. Rival") }
        }
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { viewModel.advanceToNextSet() },
            modifier = Modifier.weight(1f).testTag("next_set_button"),
          ) {
            Text("Cerrar Set ${currentSet.setNumber}")
          }
          OutlinedButton(
            onClick = { confirmFinish = true },
            modifier = Modifier.weight(1f).testTag("finish_match_button"),
          ) {
            Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Finalizar")
          }
        }
      }
    }

    // Chronological Event History (Editable & Deletable)
    item {
      SectionHeader(title = "Historial de Eventos (${uiState.events.size})")
    }

    if (uiState.events.isEmpty()) {
      item {
        PulseCard {
          Text(
            "Aún no hay eventos en este partido. Selecciona una zona/jugador y toca una acción arriba.",
            style = MaterialTheme.typography.bodySmall,
            color = VolleyTheme.colors.textMuted,
          )
        }
      }
    } else {
      items(uiState.events, key = { it.id }) { ev ->
        val outcome = runCatching { ActionOutcome.valueOf(ev.actionOutcome) }.getOrNull()
        val p = ev.playerId?.let { playerMap[it] }
        PulseCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(
                  when {
                    outcome?.isOurPoint == true -> VolleyTheme.colors.successSoft
                    outcome?.isOpponentPoint == true -> VolleyTheme.colors.dangerSoft
                    else -> VolleyTheme.colors.infoSoft
                  }
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
              Text(
                text = "${ev.ourScoreAfter}-${ev.opponentScoreAfter}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = outcome?.displayName ?: ev.actionOutcome,
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = "${p?.let { "#${it.jerseyNumber} ${it.fullName}" } ?: "Equipo"} • Set ${ev.setNumber} • ${ev.zone} (${ev.rotationNumber})",
                style = MaterialTheme.typography.bodySmall,
                color = VolleyTheme.colors.textMuted,
              )
            }
            IconButton(onClick = { editingEvent = ev }) {
              Icon(Icons.Default.Edit, contentDescription = "Editar evento")
            }
            IconButton(onClick = { viewModel.deleteEvent(ev) }) {
              Icon(Icons.Default.Delete, contentDescription = "Eliminar evento", tint = VolleyTheme.colors.danger)
            }
          }
        }
      }
    }
    item { Spacer(Modifier.height(24.dp)) }
  }

  // Assign Zone Player Dialog
  showAssignDialogFor?.let { z ->
    AlertDialog(
      onDismissRequest = { showAssignDialogFor = null },
      title = { Text("Asignar jugador a ${z.code}") },
      text = {
        LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          items(players) { p ->
            PulseCard(
              onClick = {
                viewModel.assignZoneInMatch(z, p.id)
                selectedPlayerId = p.id
                showAssignDialogFor = null
              },
            ) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("#${p.jerseyNumber} ${p.fullName}")
                if (uiState.courtState.zoneAssignments[z] == p.id) {
                  Icon(Icons.Default.Check, contentDescription = null, tint = VolleyTheme.colors.success)
                }
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showAssignDialogFor = null }) { Text("Cerrar") } },
    )
  }

  if (showLiberoDialog) {
    LiberoControlDialog(
      players = players,
      courtState = uiState.courtState,
      onEnterLibero = { libId, zone ->
        viewModel.enterLiberoInMatch(libId, zone)
        showLiberoDialog = false
      },
      onExitLibero = { libId ->
        viewModel.exitLiberoInMatch(libId)
        showLiberoDialog = false
      },
      onDismiss = { showLiberoDialog = false },
    )
  }

  if (showSubDialog) {
    SubstitutionControlDialog(
      players = players,
      courtState = uiState.courtState,
      onConfirmSub = { zone, inId ->
        viewModel.performSubstitution(zone, inId)
        showSubDialog = false
      },
      onDismiss = { showSubDialog = false },
    )
  }

  // Edit Event Dialog
  editingEvent?.let { ev ->
    var newOutcome by remember {
      mutableStateOf(runCatching { ActionOutcome.valueOf(ev.actionOutcome) }.getOrDefault(ActionOutcome.ATAQUE_PUNTO))
    }
    var newZone by remember {
      mutableStateOf(runCatching { CourtZone.valueOf(ev.zone) }.getOrDefault(CourtZone.Z4))
    }
    var newPlayerId by remember { mutableStateOf(ev.playerId) }
    AlertDialog(
      onDismissRequest = { editingEvent = null },
      title = { Text("Editar Evento") },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text("Zona:", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(CourtZone.entries) { z ->
              FilterChip(selected = newZone == z, onClick = { newZone = z }, label = { Text(z.code) })
            }
          }
          Text("Jugador:", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(players) { p ->
              FilterChip(
                selected = newPlayerId == p.id,
                onClick = { newPlayerId = p.id },
                label = { Text("#${p.jerseyNumber}") },
              )
            }
          }
          Text("Resultado:", style = MaterialTheme.typography.labelLarge)
          ActionOutcome.entries.forEach { o ->
            Row(
              modifier = Modifier.fillMaxWidth().clickable { newOutcome = o }.padding(vertical = 4.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(o.displayName, style = MaterialTheme.typography.bodySmall)
              if (newOutcome == o) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          viewModel.updateEvent(ev, newOutcome, newPlayerId, newZone)
          editingEvent = null
        }) { Text("Guardar") }
      },
      dismissButton = { TextButton(onClick = { editingEvent = null }) { Text("Cancelar") } },
    )
  }

  if (confirmFinish) {
    AlertDialog(
      onDismissRequest = { confirmFinish = false },
      title = { Text("Finalizar partido") },
      text = { Text("¿Cerrar el partido y guardar el marcador final en el historial?") },
      confirmButton = {
        Button(onClick = {
          viewModel.finishMatchNow()
          confirmFinish = false
        }) { Text("Finalizar") }
      },
      dismissButton = { TextButton(onClick = { confirmFinish = false }) { Text("Cancelar") } },
    )
  }
}
