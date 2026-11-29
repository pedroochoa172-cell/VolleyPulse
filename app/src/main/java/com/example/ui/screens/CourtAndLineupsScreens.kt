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
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PublishedWithChanges
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import com.example.data.local.FormationEntity
import com.example.data.local.PlayerEntity
import com.example.data.local.TeamEntity
import com.example.domain.logic.CourtState
import com.example.domain.model.CourtZone
import com.example.domain.model.FormationType
import com.example.domain.model.NormalizedPoint
import com.example.domain.model.PlayerPosition
import com.example.ui.components.CourtDragMode
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VolleyballCourt
import com.example.ui.theme.VolleyTheme

@Composable
fun CourtScreen(
  activeTeam: TeamEntity?,
  players: List<PlayerEntity>,
  courtState: CourtState,
  showZoneLabels: Boolean,
  onAssignPlayerToZone: (CourtZone, Long?) -> Unit,
  onSwapZones: (CourtZone, CourtZone) -> Unit,
  onRotateClockwise: () -> Unit,
  onRotateCounterClockwise: () -> Unit,
  onSetSetter: (Long?) -> Unit,
  onSetCaptain: (Long?) -> Unit,
  onEnterLibero: (Long, CourtZone) -> Unit,
  onExitLibero: (Long) -> Unit,
  onSubstitutePlayer: (CourtZone, Long) -> Unit,
  onApplyFormation: (FormationType) -> Unit,
  onMoveTacticalPosition: (CourtZone, NormalizedPoint) -> Unit,
  onSaveFormation: (String, Boolean) -> Unit,
  onNavigatePlayers: () -> Unit,
  onNavigateLineups: () -> Unit,
) {
  var isTacticalMode by remember { mutableStateOf(false) }
  var selectedZone by remember { mutableStateOf<CourtZone?>(null) }
  var swapSourceZone by remember { mutableStateOf<CourtZone?>(null) }
  var showAssignDialogFor by remember { mutableStateOf<CourtZone?>(null) }
  var showLiberoDialog by remember { mutableStateOf(false) }
  var showSubDialog by remember { mutableStateOf(false) }
  var showSaveFormationDialog by remember { mutableStateOf(false) }

  val playerMap = remember(players) { players.associateBy { it.id } }

  if (activeTeam == null) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
      EmptyStateBanner(
        title = "Sin equipo activo",
        message = "Crea un equipo y agrega jugadores para gestionar la cancha y rotaciones.",
      )
    }
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Mode Switch: Regulatory Rotation Order vs Tactical Formation
    item {
      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
          selected = !isTacticalMode,
          onClick = { isTacticalMode = false },
          shape = SegmentedButtonDefaults.itemShape(0, 2),
          modifier = Modifier.testTag("mode_regulatory_button"),
        ) {
          Text("Orden Reglamentario (Z1-Z6)")
        }
        SegmentedButton(
          selected = isTacticalMode,
          onClick = { isTacticalMode = true },
          shape = SegmentedButtonDefaults.itemShape(1, 2),
          modifier = Modifier.testTag("mode_tactical_button"),
        ) {
          Text("Formación Táctica")
        }
      }
    }

    // Rotation & Server Status Bar
    item {
      PulseCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "Rotación ${courtState.rotation.code}",
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.primary,
            )
            val server = courtState.serverPlayerId?.let { playerMap[it] }
            Text(
              text = "Al saque (Z1): ${server?.let { "#${it.jerseyNumber} ${it.fullName}" } ?: "Sin asignar"}",
              style = MaterialTheme.typography.bodySmall,
              color = VolleyTheme.colors.textSecondary,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
              onClick = onRotateCounterClockwise,
              contentPadding = PaddingValues(horizontal = 10.dp),
              modifier = Modifier.testTag("rotate_ccw_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = "Rotar atrás")
            }
            Button(
              onClick = onRotateClockwise,
              contentPadding = PaddingValues(horizontal = 12.dp),
              modifier = Modifier.testTag("rotate_cw_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = "Rotar horario")
              Spacer(Modifier.width(4.dp))
              Text("Rotar")
            }
          }
        }
      }
    }

    // Tactical Formation Selector (when in Tactical Mode)
    if (isTacticalMode) {
      item {
        Text(
          text = "Modo Táctico: arrastra libremente a los jugadores para diseñar la formación sin alterar el orden de rotación.",
          style = MaterialTheme.typography.bodySmall,
          color = VolleyTheme.colors.info,
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(FormationType.entries) { f ->
            FilterChip(
              selected = courtState.activeFormation == f,
              onClick = { onApplyFormation(f) },
              label = { Text(f.displayName) },
            )
          }
        }
      }
    }

    // Interactive Court Canvas
    item {
      VolleyballCourt(
        courtState = courtState,
        players = players,
        selectedZone = swapSourceZone ?: selectedZone,
        showZoneLabels = showZoneLabels,
        isTacticalDragMode = isTacticalMode,
        dragMode = if (isTacticalMode) CourtDragMode.FREE_POSITION else CourtDragMode.SWAP_ZONES,
        onZoneClick = { zone ->
          if (swapSourceZone != null) {
            onSwapZones(swapSourceZone!!, zone)
            swapSourceZone = null
            selectedZone = null
          } else {
            selectedZone = zone
            showAssignDialogFor = zone
          }
        },
        onSwapZones = onSwapZones,
        onMoveTacticalPosition = onMoveTacticalPosition,
      )
    }

    // Quick Court Tools Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            swapSourceZone = selectedZone ?: CourtZone.Z1
          },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(if (swapSourceZone != null) "Toca destino" else "Intercambiar", maxLines = 1)
        }
        OutlinedButton(
          onClick = { showLiberoDialog = true },
          modifier = Modifier.weight(1f).testTag("libero_control_button"),
        ) {
          Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Líbero (${courtState.activeLiberos.size}/${courtState.maxLiberos})", maxLines = 1)
        }
        OutlinedButton(
          onClick = { showSubDialog = true },
          modifier = Modifier.weight(1f).testTag("sub_control_button"),
        ) {
          Icon(Icons.Default.PublishedWithChanges, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Cambios ${courtState.subsUsedThisSet}/${courtState.maxSubsPerSet}", maxLines = 1)
        }
      }
    }

    // Front vs Back Row Distribution Summary
    item {
      PulseCard {
        SectionHeader(
          title = "Distribución Delanteros / Zagueros",
          actionLabel = "Alineaciones",
          onAction = onNavigateLineups,
        )
        Spacer(Modifier.height(6.dp))
        val frontSummary = courtState.frontRowZones.joinToString("  •  ") { z ->
          val p = courtState.effectivePlayerInZone(z)?.let { playerMap[it] }
          "${z.code}: ${p?.let { "#${it.jerseyNumber}" } ?: "—"}"
        }
        val backSummary = courtState.backRowZones.joinToString("  •  ") { z ->
          val p = courtState.effectivePlayerInZone(z)?.let { playerMap[it] }
          "${z.code}: ${p?.let { "#${it.jerseyNumber}" } ?: "—"}"
        }
        Text("Delanteros: $frontSummary", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.info)
        Spacer(Modifier.height(4.dp))
        Text("Zagueros: $backSummary", style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textSecondary)

        if (courtState.activeLiberos.isNotEmpty()) {
          Spacer(Modifier.height(8.dp))
          courtState.activeLiberos.forEach { link ->
            val lib = playerMap[link.liberoId]
            val rep = playerMap[link.replacedPlayerId]
            StatusPill(
              text = "Líbero #${lib?.jerseyNumber ?: "?"} reemplaza a #${rep?.jerseyNumber ?: "?"} en ${link.zone.code}",
              color = VolleyTheme.colors.warning,
            )
          }
        }
      }
    }

    // Save Lineup / Formation CTA
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = { onSaveFormation("Alineación Inicial (${courtState.tacticalSystem.displayName})", true) },
          modifier = Modifier.weight(1f).testTag("save_starting_lineup_button"),
        ) {
          Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Guardar Inicial")
        }
        OutlinedButton(
          onClick = { showSaveFormationDialog = true },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Guardar Formación")
        }
      }
      if (players.isEmpty()) {
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onNavigatePlayers, modifier = Modifier.fillMaxWidth()) {
          Text("Agregar jugadores a la plantilla primero")
        }
      }
      Spacer(Modifier.height(24.dp))
    }
  }

  // Assign Player to Zone Dialog
  showAssignDialogFor?.let { zone ->
    val currentId = courtState.zoneAssignments[zone]
    AlertDialog(
      onDismissRequest = { showAssignDialogFor = null },
      title = { Text("Zona ${zone.code} (${zone.label})") },
      text = {
        LazyColumn(modifier = Modifier.height(300.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          item {
            OutlinedButton(
              onClick = {
                onAssignPlayerToZone(zone, null)
                showAssignDialogFor = null
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Dejar zona vacía")
            }
          }
          items(players.filter { it.primaryPosition != PlayerPosition.LIBERO.name }) { p ->
            val pos = runCatching { PlayerPosition.valueOf(p.primaryPosition) }.getOrNull()
            val selected = currentId == p.id
            PulseCard(
              onClick = {
                onAssignPlayerToZone(zone, p.id)
                showAssignDialogFor = null
              },
              borderColor = if (selected) MaterialTheme.colorScheme.primary else VolleyTheme.colors.borderSubtle,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("#${p.jerseyNumber} ${p.fullName} (${pos?.shortCode ?: ""})")
                if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              }
            }
          }
          if (currentId != null) {
            item {
              Spacer(Modifier.height(8.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = {
                    onSetSetter(if (courtState.setterId == currentId) null else currentId)
                    showAssignDialogFor = null
                  },
                  modifier = Modifier.weight(1f),
                ) {
                  Text(if (courtState.setterId == currentId) "Quitar Colocador" else "Colocador (S)")
                }
                OutlinedButton(
                  onClick = {
                    onSetCaptain(if (courtState.captainId == currentId) null else currentId)
                    showAssignDialogFor = null
                  },
                  modifier = Modifier.weight(1f),
                ) {
                  Text(if (courtState.captainId == currentId) "Quitar Capitán" else "Capitán (C)")
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showAssignDialogFor = null }) { Text("Cerrar") }
      },
    )
  }

  // Libero Replacement Dialog
  if (showLiberoDialog) {
    LiberoControlDialog(
      players = players,
      courtState = courtState,
      onEnterLibero = { libId, zone ->
        onEnterLibero(libId, zone)
        showLiberoDialog = false
      },
      onExitLibero = { libId ->
        onExitLibero(libId)
        showLiberoDialog = false
      },
      onDismiss = { showLiberoDialog = false },
    )
  }

  // Ordinary Substitution Dialog
  if (showSubDialog) {
    SubstitutionControlDialog(
      players = players,
      courtState = courtState,
      onConfirmSub = { zone, inId ->
        onSubstitutePlayer(zone, inId)
        showSubDialog = false
      },
      onDismiss = { showSubDialog = false },
    )
  }

  // Save Named Formation Dialog
  if (showSaveFormationDialog) {
    var formName by remember { mutableStateOf("${courtState.activeFormation.displayName} ${courtState.rotation.code}") }
    var asStarter by remember { mutableStateOf(false) }
    AlertDialog(
      onDismissRequest = { showSaveFormationDialog = false },
      title = { Text("Guardar Formación") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = formName,
            onValueChange = { formName = it },
            label = { Text("Nombre de la formación") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = asStarter, onCheckedChange = { asStarter = it })
            Text("Marcar como alineación inicial")
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          if (formName.isNotBlank()) {
            onSaveFormation(formName.trim(), asStarter)
            showSaveFormationDialog = false
          }
        }) {
          Text("Guardar")
        }
      },
      dismissButton = { TextButton(onClick = { showSaveFormationDialog = false }) { Text("Cancelar") } },
    )
  }
}

@Composable
fun LiberoControlDialog(
  players: List<PlayerEntity>,
  courtState: CourtState,
  onEnterLibero: (Long, CourtZone) -> Unit,
  onExitLibero: (Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val liberos = players.filter { it.primaryPosition == PlayerPosition.LIBERO.name || it.secondaryPosition == PlayerPosition.LIBERO.name }
  val playerMap = players.associateBy { it.id }
  var selectedLiberoId by remember { mutableStateOf(liberos.firstOrNull()?.id) }
  var selectedZone by remember { mutableStateOf(CourtZone.Z6) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Gestión del Líbero") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (courtState.activeLiberos.isNotEmpty()) {
          Text("Líberos actualmente en cancha:", style = MaterialTheme.typography.labelLarge)
          courtState.activeLiberos.forEach { link ->
            val lib = playerMap[link.liberoId]
            val rep = playerMap[link.replacedPlayerId]
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("#${lib?.jerseyNumber ?: "?"} por #${rep?.jerseyNumber ?: "?"} (${link.zone.code})")
              TextButton(onClick = { onExitLibero(link.liberoId) }) { Text("Sacar") }
            }
          }
        }

        if (liberos.isEmpty()) {
          Text("No hay jugadores con posición Líbero en la plantilla.", color = VolleyTheme.colors.textMuted)
        } else {
          Text("Seleccionar Líbero:", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(liberos) { lib ->
              FilterChip(
                selected = selectedLiberoId == lib.id,
                onClick = { selectedLiberoId = lib.id },
                label = { Text("#${lib.jerseyNumber} ${lib.fullName.substringBefore(" ")}") },
              )
            }
          }
          Text("Zona zaguera a reemplazar (solo Z5, Z6, Z1):", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(CourtZone.Z5, CourtZone.Z6, CourtZone.Z1).forEach { z ->
              val baseP = courtState.zoneAssignments[z]?.let { playerMap[it] }
              FilterChip(
                selected = selectedZone == z,
                onClick = { selectedZone = z },
                label = { Text("${z.code} (${baseP?.let { "#${it.jerseyNumber}" } ?: "—"})") },
              )
            }
          }
        }
      }
    },
    confirmButton = {
      if (liberos.isNotEmpty() && selectedLiberoId != null) {
        Button(onClick = { onEnterLibero(selectedLiberoId!!, selectedZone) }) {
          Text("Ingresar Líbero")
        }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
  )
}

@Composable
fun SubstitutionControlDialog(
  players: List<PlayerEntity>,
  courtState: CourtState,
  onConfirmSub: (CourtZone, Long) -> Unit,
  onDismiss: () -> Unit,
) {
  val playerMap = players.associateBy { it.id }
  val onCourtIds = courtState.zoneAssignments.values.filterNotNull().toSet()
  val benchPlayers = players.filter {
    it.id !in onCourtIds && it.primaryPosition != PlayerPosition.LIBERO.name
  }
  val occupiedZones = CourtZone.entries.filter { courtState.zoneAssignments[it] != null }
  var selectedZone by remember { mutableStateOf(occupiedZones.firstOrNull()) }
  var selectedInId by remember { mutableStateOf(benchPlayers.firstOrNull()?.id) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Sustitución (${courtState.subsUsedThisSet}/${courtState.maxSubsPerSet})") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (occupiedZones.isEmpty() || benchPlayers.isEmpty()) {
          Text(
            "Se necesita al menos un jugador en cancha y un suplente disponible en banca.",
            color = VolleyTheme.colors.textMuted,
          )
        } else {
          Text("Jugador que SALE:", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(occupiedZones) { z ->
              val p = courtState.zoneAssignments[z]?.let { playerMap[it] }
              FilterChip(
                selected = selectedZone == z,
                onClick = { selectedZone = z },
                label = { Text("${z.code}: #${p?.jerseyNumber ?: "?"}") },
              )
            }
          }
          Text("Jugador que ENTRA:", style = MaterialTheme.typography.labelLarge)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(benchPlayers) { p ->
              FilterChip(
                selected = selectedInId == p.id,
                onClick = { selectedInId = p.id },
                label = { Text("#${p.jerseyNumber} ${p.fullName.substringBefore(" ")}") },
              )
            }
          }
        }
      }
    },
    confirmButton = {
      if (selectedZone != null && selectedInId != null) {
        Button(onClick = { onConfirmSub(selectedZone!!, selectedInId!!) }) {
          Text("Confirmar Cambio")
        }
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
  )
}

@Composable
fun LineupsScreen(
  activeTeam: TeamEntity?,
  formations: List<FormationEntity>,
  onLoadFormation: (FormationEntity) -> Unit,
  onDeleteFormation: (Long) -> Unit,
  onOpenCourt: () -> Unit,
) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (activeTeam == null) {
      item {
        EmptyStateBanner(
          title = "Sin equipo activo",
          message = "Selecciona un equipo para administrar sus alineaciones y formaciones tácticas.",
        )
      }
    } else if (formations.isEmpty()) {
      item {
        EmptyStateBanner(
          title = "Sin alineaciones guardadas",
          message = "Configura las zonas Z1–Z6 y formaciones en la Cancha interactiva y guárdalas aquí.",
          actionLabel = "Abrir Cancha",
          onAction = onOpenCourt,
        )
      }
    } else {
      item {
        SectionHeader(
          title = "Alineaciones y Formaciones (${formations.size})",
          actionLabel = "Editar en Cancha",
          onAction = onOpenCourt,
        )
      }
      items(formations, key = { it.id }) { form ->
        PulseCard {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(form.name, style = MaterialTheme.typography.titleMedium)
                if (form.isStartingLineup) {
                  Spacer(Modifier.width(8.dp))
                  StatusPill(text = "INICIAL", color = VolleyTheme.colors.success)
                }
              }
              Text(
                text = "${form.formationType} • ${form.tacticalSystem} • ${form.rotationNumber}",
                style = MaterialTheme.typography.bodySmall,
                color = VolleyTheme.colors.textMuted,
              )
            }
            OutlinedButton(onClick = {
              onLoadFormation(form)
              onOpenCourt()
            }) {
              Text("Cargar")
            }
            IconButton(onClick = { onDeleteFormation(form.id) }) {
              Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = VolleyTheme.colors.danger)
            }
          }
        }
      }
    }
  }
}
