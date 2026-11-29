package com.example.domain.logic

import com.example.domain.model.CourtZone
import com.example.domain.model.FormationType
import com.example.domain.model.NormalizedPoint
import com.example.domain.model.RotationNumber
import com.example.domain.model.TacticalSystem

data class LiberoLink(
  val liberoId: Long,
  val replacedPlayerId: Long,
  val zone: CourtZone,
)

data class CourtState(
  val zoneAssignments: Map<CourtZone, Long?> = CourtZone.entries.associateWith { null },
  val rotation: RotationNumber = RotationNumber.R1,
  val isOurServe: Boolean = true,
  val setterId: Long? = null,
  val captainId: Long? = null,
  val activeLiberos: List<LiberoLink> = emptyList(),
  val maxLiberos: Int = 1,
  val subsUsedThisSet: Int = 0,
  val maxSubsPerSet: Int = 6,
  val tacticalPositions: Map<CourtZone, NormalizedPoint> = CourtZone.entries.associateWith {
    NormalizedPoint(it.defaultNormX, it.defaultNormY)
  },
  val activeFormation: FormationType = FormationType.SISTEMA_5_1,
  val tacticalSystem: TacticalSystem = TacticalSystem.SYSTEM_5_1,
) {
  val serverPlayerId: Long? get() = zoneAssignments[CourtZone.Z1]

  val frontRowZones: List<CourtZone> get() = listOf(CourtZone.Z4, CourtZone.Z3, CourtZone.Z2)
  val backRowZones: List<CourtZone> get() = listOf(CourtZone.Z5, CourtZone.Z6, CourtZone.Z1)

  fun effectivePlayerInZone(zone: CourtZone): Long? {
    val activeLink = activeLiberos.firstOrNull { it.zone == zone }
    return activeLink?.liberoId ?: zoneAssignments[zone]
  }

  fun isLiberoInZone(zone: CourtZone): Boolean = activeLiberos.any { it.zone == zone }

  fun replacedPlayerForLibero(liberoId: Long): Long? =
    activeLiberos.firstOrNull { it.liberoId == liberoId }?.replacedPlayerId
}

sealed interface CourtActionResult {
  data class Success(val state: CourtState, val infoMessage: String? = null) : CourtActionResult
  data class ValidationError(val reason: String) : CourtActionResult
}

object CourtPositionsController {

  /**
   * Rotates players clockwise:
   * Z2 -> Z1, Z1 -> Z6, Z6 -> Z5, Z5 -> Z4, Z4 -> Z3, Z3 -> Z2.
   * Also updates any active libero zone; if a libero rotates into front row (Z4),
   * the libero automatically exits back to the bench and the replaced player returns.
   */
  fun rotateClockwise(state: CourtState): CourtActionResult {
    val rotatedZones = CourtZone.entries.associateWith { targetZone ->
      val sourceZone = targetZone.previousCounterClockwise()
      state.zoneAssignments[sourceZone]
    }
    var autoExitMsg: String? = null
    val updatedLiberos = state.activeLiberos.mapNotNull { link ->
      val nextZone = link.zone.nextClockwise()
      if (nextZone.isFrontRow) {
        autoExitMsg = "El líbero salió automáticamente al rotar a zona delantera (${nextZone.code})."
        null
      } else {
        link.copy(zone = nextZone)
      }
    }
    val nextState = state.copy(
      zoneAssignments = rotatedZones,
      rotation = state.rotation.next(),
      activeLiberos = updatedLiberos,
    )
    return CourtActionResult.Success(nextState, autoExitMsg)
  }

  /**
   * Calculates the updated zone-to-player map for a standard 6-position counter-clockwise rotation:
   * Z1 -> Z2, Z2 -> Z3, Z3 -> Z4, Z4 -> Z5, Z5 -> Z6, Z6 -> Z1.
   */
  fun calculateCounterClockwisePositions(
    zoneAssignments: Map<CourtZone, Long?>,
  ): Map<CourtZone, Long?> = CourtZone.entries.associateWith { targetZone ->
    val sourceZone = targetZone.nextClockwise()
    zoneAssignments[sourceZone]
  }

  /**
   * Rotates all 6 court positions counter-clockwise (Z1 -> Z2 -> Z3 -> Z4 -> Z5 -> Z6 -> Z1).
   * If an active libero rotates into a front-row zone (e.g., Z1 -> Z2), the libero automatically
   * exits to the bench and the replaced player returns.
   */
  fun rotateCounterClockwise(state: CourtState): CourtActionResult {
    val rotatedZones = calculateCounterClockwisePositions(state.zoneAssignments)
    var autoExitMsg: String? = null
    val updatedLiberos = state.activeLiberos.mapNotNull { link ->
      val prevZone = link.zone.previousCounterClockwise()
      if (prevZone.isFrontRow) {
        autoExitMsg = "El líbero salió automáticamente al rotar a zona delantera (${prevZone.code})."
        null
      } else {
        link.copy(zone = prevZone)
      }
    }
    val nextState = state.copy(
      zoneAssignments = rotatedZones,
      rotation = state.rotation.previous(),
      activeLiberos = updatedLiberos,
    )
    return CourtActionResult.Success(nextState, autoExitMsg)
  }

  fun assignPlayerToZone(state: CourtState, zone: CourtZone, playerId: Long?): CourtState {
    val mutable = state.zoneAssignments.toMutableMap()
    if (playerId != null) {
      // Remove player from any previous zone to prevent duplicates
      mutable.entries.filter { it.value == playerId }.forEach { mutable[it.key] = null }
    }
    mutable[zone] = playerId
    val cleanedLiberos = state.activeLiberos.filterNot { it.zone == zone }
    return state.copy(zoneAssignments = mutable, activeLiberos = cleanedLiberos)
  }

  fun swapZones(state: CourtState, zoneA: CourtZone, zoneB: CourtZone): CourtState {
    if (zoneA == zoneB) return state
    val mutable = state.zoneAssignments.toMutableMap()
    val pA = mutable[zoneA]
    val pB = mutable[zoneB]
    mutable[zoneA] = pB
    mutable[zoneB] = pA

    // Keep libero links attached to their zones only if destination is back row
    val updatedLiberos = state.activeLiberos.mapNotNull { link ->
      when (link.zone) {
        zoneA -> if (zoneB.isBackRow) link.copy(zone = zoneB) else null
        zoneB -> if (zoneA.isBackRow) link.copy(zone = zoneA) else null
        else -> link
      }
    }
    return state.copy(zoneAssignments = mutable, activeLiberos = updatedLiberos)
  }

  fun enterLibero(
    state: CourtState,
    liberoId: Long,
    targetZone: CourtZone,
  ): CourtActionResult {
    if (targetZone.isFrontRow) {
      return CourtActionResult.ValidationError(
        "Regla FIVB: El líbero solo puede reemplazar jugadores en zona zaguera (Z1, Z5 o Z6)."
      )
    }
    val basePlayerId = state.zoneAssignments[targetZone]
      ?: return CourtActionResult.ValidationError("No hay jugador titular asignado en ${targetZone.code} para reemplazar.")

    if (basePlayerId == liberoId) {
      return CourtActionResult.ValidationError("El líbero ya está asignado como base en esa zona.")
    }
    if (state.activeLiberos.any { it.liberoId == liberoId }) {
      return CourtActionResult.ValidationError("Este líbero ya está en cancha.")
    }
    val existingZoneIndex = state.activeLiberos.indexOfFirst { it.zone == targetZone }
    if (existingZoneIndex >= 0) {
      return CourtActionResult.ValidationError("Ya hay un líbero activo en ${targetZone.code}.")
    }
    if (state.activeLiberos.size >= state.maxLiberos) {
      return CourtActionResult.ValidationError(
        "Límite alcanzado: solo se permite ${state.maxLiberos} líbero(s) simultáneo(s) en cancha."
      )
    }

    val updated = state.copy(
      activeLiberos = state.activeLiberos + LiberoLink(
        liberoId = liberoId,
        replacedPlayerId = basePlayerId,
        zone = targetZone,
      )
    )
    return CourtActionResult.Success(updated, "Líbero ingresó en ${targetZone.code}.")
  }

  fun exitLibero(state: CourtState, liberoId: Long): CourtActionResult {
    val existing = state.activeLiberos.firstOrNull { it.liberoId == liberoId }
      ?: return CourtActionResult.ValidationError("El líbero seleccionado no está actualmente en cancha.")
    val updated = state.copy(
      activeLiberos = state.activeLiberos.filterNot { it.liberoId == liberoId }
    )
    return CourtActionResult.Success(
      updated,
      "Líbero salió de ${existing.zone.code}; regresa el jugador base."
    )
  }

  fun substitutePlayer(
    state: CourtState,
    zone: CourtZone,
    playerInId: Long,
  ): CourtActionResult {
    if (state.subsUsedThisSet >= state.maxSubsPerSet) {
      return CourtActionResult.ValidationError(
        "Límite de sustituciones alcanzado (${state.subsUsedThisSet}/${state.maxSubsPerSet}) en este set."
      )
    }
    val playerOutId = state.zoneAssignments[zone]
      ?: return CourtActionResult.ValidationError("No hay jugador en ${zone.code} para sustituir.")

    if (playerOutId == playerInId) {
      return CourtActionResult.ValidationError("El jugador entrante debe ser distinto al saliente.")
    }
    if (state.zoneAssignments.values.contains(playerInId)) {
      return CourtActionResult.ValidationError("El jugador entrante ya está en cancha en otra zona.")
    }
    if (state.activeLiberos.any { it.liberoId == playerInId }) {
      return CourtActionResult.ValidationError("Un líbero no puede entrar mediante sustitución ordinaria.")
    }

    val mutable = state.zoneAssignments.toMutableMap()
    mutable[zone] = playerInId

    // If a libero was replacing playerOutId in that zone, return libero to bench
    val cleanedLiberos = state.activeLiberos.filterNot { it.zone == zone }

    val updated = state.copy(
      zoneAssignments = mutable,
      activeLiberos = cleanedLiberos,
      subsUsedThisSet = state.subsUsedThisSet + 1,
    )
    return CourtActionResult.Success(updated, "Sustitución confirmada en ${zone.code}.")
  }

  fun defaultTacticalPreset(formation: FormationType): Map<CourtZone, NormalizedPoint> = when (formation) {
    FormationType.RECEPCION -> mapOf(
      CourtZone.Z4 to NormalizedPoint(0.20f, 0.42f),
      CourtZone.Z3 to NormalizedPoint(0.48f, 0.20f),
      CourtZone.Z2 to NormalizedPoint(0.80f, 0.30f),
      CourtZone.Z5 to NormalizedPoint(0.24f, 0.68f),
      CourtZone.Z6 to NormalizedPoint(0.50f, 0.74f),
      CourtZone.Z1 to NormalizedPoint(0.76f, 0.68f),
    )
    FormationType.DEFENSA -> mapOf(
      CourtZone.Z4 to NormalizedPoint(0.26f, 0.22f),
      CourtZone.Z3 to NormalizedPoint(0.50f, 0.20f),
      CourtZone.Z2 to NormalizedPoint(0.74f, 0.22f),
      CourtZone.Z5 to NormalizedPoint(0.20f, 0.68f),
      CourtZone.Z6 to NormalizedPoint(0.50f, 0.80f),
      CourtZone.Z1 to NormalizedPoint(0.80f, 0.68f),
    )
    FormationType.ATAQUE -> mapOf(
      CourtZone.Z4 to NormalizedPoint(0.16f, 0.28f),
      CourtZone.Z3 to NormalizedPoint(0.46f, 0.22f),
      CourtZone.Z2 to NormalizedPoint(0.82f, 0.28f),
      CourtZone.Z5 to NormalizedPoint(0.24f, 0.66f),
      CourtZone.Z6 to NormalizedPoint(0.52f, 0.60f),
      CourtZone.Z1 to NormalizedPoint(0.78f, 0.66f),
    )
    FormationType.SAQUE -> mapOf(
      CourtZone.Z4 to NormalizedPoint(0.24f, 0.20f),
      CourtZone.Z3 to NormalizedPoint(0.50f, 0.20f),
      CourtZone.Z2 to NormalizedPoint(0.76f, 0.20f),
      CourtZone.Z5 to NormalizedPoint(0.25f, 0.65f),
      CourtZone.Z6 to NormalizedPoint(0.55f, 0.65f),
      CourtZone.Z1 to NormalizedPoint(0.82f, 0.90f),
    )
    FormationType.SISTEMA_5_1,
    FormationType.SISTEMA_4_2,
    FormationType.SISTEMA_6_2 -> CourtZone.entries.associateWith {
      NormalizedPoint(it.defaultNormX, it.defaultNormY)
    }
  }
}
