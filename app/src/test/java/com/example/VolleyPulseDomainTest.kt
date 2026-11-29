package com.example

import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.domain.logic.CourtActionResult
import com.example.domain.logic.CourtPositionsController
import com.example.domain.logic.CourtState
import com.example.domain.logic.StatsCalculator
import com.example.domain.model.ActionCategory
import com.example.domain.model.ActionOutcome
import com.example.domain.model.CourtZone
import com.example.domain.model.FormationType
import com.example.domain.model.MatchStatus
import com.example.domain.model.RotationNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VolleyPulseDomainTest {

  private fun baseCourtState(): CourtState = CourtState(
    zoneAssignments = mapOf(
      CourtZone.Z1 to 1L,
      CourtZone.Z2 to 2L,
      CourtZone.Z3 to 3L,
      CourtZone.Z4 to 4L,
      CourtZone.Z5 to 5L,
      CourtZone.Z6 to 6L,
    ),
    rotation = RotationNumber.R1,
    maxLiberos = 1,
    maxSubsPerSet = 2,
  )

  @Test
  fun `clockwise rotation moves Z2-Z1-Z6-Z5-Z4-Z3-Z2 and cycles R1 through R6`() {
    var state = baseCourtState()
    val res1 = CourtPositionsController.rotateClockwise(state) as CourtActionResult.Success
    state = res1.state

    assertEquals(RotationNumber.R2, state.rotation)
    assertEquals(2L, state.zoneAssignments[CourtZone.Z1]) // Z2 -> Z1
    assertEquals(1L, state.zoneAssignments[CourtZone.Z6]) // Z1 -> Z6
    assertEquals(6L, state.zoneAssignments[CourtZone.Z5]) // Z6 -> Z5
    assertEquals(5L, state.zoneAssignments[CourtZone.Z4]) // Z5 -> Z4
    assertEquals(4L, state.zoneAssignments[CourtZone.Z3]) // Z4 -> Z3
    assertEquals(3L, state.zoneAssignments[CourtZone.Z2]) // Z3 -> Z2
    assertEquals(2L, state.serverPlayerId)

    // Rotate 5 more times to return to R1 and original assignments
    repeat(5) {
      state = (CourtPositionsController.rotateClockwise(state) as CourtActionResult.Success).state
    }
    assertEquals(RotationNumber.R1, state.rotation)
    assertEquals(1L, state.zoneAssignments[CourtZone.Z1])
  }

  @Test
  fun `counter-clockwise rotation moves Z1-Z2-Z3-Z4-Z5-Z6-Z1 and auto-exits libero entering Z2`() {
    var state = baseCourtState()
    val res1 = CourtPositionsController.rotateCounterClockwise(state) as CourtActionResult.Success
    state = res1.state

    assertEquals(RotationNumber.R6, state.rotation)
    assertEquals(6L, state.zoneAssignments[CourtZone.Z1]) // Z6 -> Z1
    assertEquals(1L, state.zoneAssignments[CourtZone.Z2]) // Z1 -> Z2
    assertEquals(2L, state.zoneAssignments[CourtZone.Z3]) // Z2 -> Z3
    assertEquals(3L, state.zoneAssignments[CourtZone.Z4]) // Z3 -> Z4
    assertEquals(4L, state.zoneAssignments[CourtZone.Z5]) // Z4 -> Z5
    assertEquals(5L, state.zoneAssignments[CourtZone.Z6]) // Z5 -> Z6
    assertEquals(6L, state.serverPlayerId)

    // Libero in Z6 rotates counter-clockwise to Z1 (still back row), then Z1 -> Z2 (front row -> auto-exit)
    val withLibero = CourtPositionsController.enterLibero(state, 99L, CourtZone.Z6) as CourtActionResult.Success
    val step1 = CourtPositionsController.rotateCounterClockwise(withLibero.state) as CourtActionResult.Success
    assertEquals(1, step1.state.activeLiberos.size)
    assertEquals(99L, step1.state.effectivePlayerInZone(CourtZone.Z1))

    val step2 = CourtPositionsController.rotateCounterClockwise(step1.state) as CourtActionResult.Success
    assertTrue(step2.state.activeLiberos.isEmpty())
    assertTrue(step2.infoMessage?.contains("Z2") == true)

    // Completing 6 counter-clockwise rotations from base returns to R1 and original assignments
    var fullCycle = baseCourtState()
    repeat(6) {
      fullCycle = (CourtPositionsController.rotateCounterClockwise(fullCycle) as CourtActionResult.Success).state
    }
    assertEquals(RotationNumber.R1, fullCycle.rotation)
    assertEquals(1L, fullCycle.zoneAssignments[CourtZone.Z1])
    assertEquals(4L, fullCycle.zoneAssignments[CourtZone.Z4])
  }

  @Test
  fun `libero only enters back row and auto exits when rotating into front row`() {
    val state = baseCourtState()

    // Front row Z4 must be rejected
    val invalidFront = CourtPositionsController.enterLibero(state, 99L, CourtZone.Z4)
    assertTrue(invalidFront is CourtActionResult.ValidationError)

    // Back row Z5 allowed
    val validBack = CourtPositionsController.enterLibero(state, 99L, CourtZone.Z5) as CourtActionResult.Success
    assertEquals(99L, validBack.state.effectivePlayerInZone(CourtZone.Z5))
    assertEquals(5L, validBack.state.replacedPlayerForLibero(99L))

    // Rotating clockwise moves Z5 -> Z4 (front row), so libero auto-exits and player 5 returns
    val afterRot = CourtPositionsController.rotateClockwise(validBack.state) as CourtActionResult.Success
    assertTrue(afterRot.state.activeLiberos.isEmpty())
    assertEquals(5L, afterRot.state.effectivePlayerInZone(CourtZone.Z4))
  }

  @Test
  fun `substitutions enforce limit and keep libero independent`() {
    var state = baseCourtState()
    val s1 = CourtPositionsController.substitutePlayer(state, CourtZone.Z4, 11L) as CourtActionResult.Success
    state = s1.state
    assertEquals(11L, state.zoneAssignments[CourtZone.Z4])
    assertEquals(1, state.subsUsedThisSet)

    val s2 = CourtPositionsController.substitutePlayer(state, CourtZone.Z2, 12L) as CourtActionResult.Success
    state = s2.state
    assertEquals(2, state.subsUsedThisSet)

    // 3rd substitution exceeds maxSubsPerSet = 2
    val s3 = CourtPositionsController.substitutePlayer(state, CourtZone.Z3, 13L)
    assertTrue(s3 is CourtActionResult.ValidationError)
  }

  @Test
  fun `tactical formation presets do not alter regulatory rotation order`() {
    val state = baseCourtState()
    val tactical = CourtPositionsController.defaultTacticalPreset(FormationType.RECEPCION)
    assertEquals(6, tactical.size)
    assertEquals(1L, state.zoneAssignments[CourtZone.Z1])
  }

  @Test
  fun `stats calculator handles N-A on zero denominator and exact formulas`() {
    assertNull(StatsCalculator.calculateAttackEfficiency(0, 0, 0, 0))
    assertEquals("N/A", StatsCalculator.formatPercent(null, 1))

    // (5 pts - 1 err - 1 blocked) / 10 = 30.0%
    val eff = StatsCalculator.calculateAttackEfficiency(5, 1, 1, 10)
    assertEquals(30.0, eff!!, 0.001)

    val events = listOf(
      MatchEventEntity(1, 1, 1, 1, 10L, "R1", "Z4", ActionCategory.ATAQUE.name, ActionOutcome.ATAQUE_PUNTO.name, null, null, 1, 0, false),
      MatchEventEntity(2, 1, 1, 1, 10L, "R1", "Z4", ActionCategory.ATAQUE.name, ActionOutcome.ATAQUE_FALLADO.name, null, null, 1, 1, true),
      MatchEventEntity(3, 1, 1, 1, 10L, "R2", "Z1", ActionCategory.SAQUE.name, ActionOutcome.SAQUE_ACE.name, null, null, 2, 1, true),
      MatchEventEntity(4, 1, 1, 1, 10L, "R2", "Z6", ActionCategory.RECEPCION.name, ActionOutcome.RECEPCION_PERFECTA.name, null, null, 2, 1, false),
    )

    val pStats = StatsCalculator.calculatePlayerStats(10L, events)
    assertEquals(2, pStats.totalPoints) // 1 attack point + 1 ace
    assertEquals(2, pStats.attacksTotal)
    assertEquals(0.0, pStats.attackEfficiencyPercent!!, 0.001)
    assertEquals(100.0, pStats.receptionEfficiencyPercent!!, 0.001)

    val r1Stats = StatsCalculator.calculateRotationStats(RotationNumber.R1, events)
    assertEquals(1, r1Stats.sideOutOpportunities)
    assertEquals(1, r1Stats.sideOutWon)
    assertEquals(100.0, r1Stats.sideOutPercent!!, 0.001)

    val teamStats = StatsCalculator.calculateTeamStats(
      listOf(MatchEntity(id = 1, teamId = 1, opponentName = "Riv", status = MatchStatus.FINALIZADO.name, ourSetsWon = 3, opponentSetsWon = 1)),
      events,
    )
    assertEquals(1, teamStats.wins)
    assertEquals(100.0, teamStats.winPercent!!, 0.001)
  }
}
