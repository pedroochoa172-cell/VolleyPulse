package com.example.domain.logic

import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.domain.model.ActionCategory
import com.example.domain.model.ActionOutcome
import com.example.domain.model.MatchStatus
import com.example.domain.model.PlayerStatSummary
import com.example.domain.model.RotationNumber
import com.example.domain.model.RotationStatSummary
import com.example.domain.model.TeamStatSummary
import java.util.Locale

object StatsCalculator {

  fun formatPercent(value: Double?, decimals: Int = 1): String {
    if (value == null || value.isNaN() || value.isInfinite()) return "N/A"
    return String.format(Locale.US, "%.${decimals}f%%", value)
  }

  /**
   * Attack Efficiency = (puntosAtaque - erroresAtaque - ataquesBloqueados) / ataquesTotales * 100
   * Returns null if ataquesTotales == 0 (never divides by zero or invents numbers).
   */
  fun calculateAttackEfficiency(
    attackPoints: Int,
    attackErrors: Int,
    attackBlocked: Int,
    attacksTotal: Int,
  ): Double? {
    if (attacksTotal <= 0) return null
    return ((attackPoints - attackErrors - attackBlocked).toDouble() / attacksTotal.toDouble()) * 100.0
  }

  /**
   * Attack Point % = puntosAtaque / ataquesTotales * 100
   */
  fun calculateAttackPointPercent(attackPoints: Int, attacksTotal: Int): Double? {
    if (attacksTotal <= 0) return null
    return (attackPoints.toDouble() / attacksTotal.toDouble()) * 100.0
  }

  /**
   * Serve Efficiency = (aces + saquesPositivos - erroresSaque) / saquesTotales * 100
   */
  fun calculateServeEfficiency(
    aces: Int,
    positive: Int,
    errors: Int,
    total: Int,
  ): Double? {
    if (total <= 0) return null
    return ((aces + positive - errors).toDouble() / total.toDouble()) * 100.0
  }

  /**
   * Reception Efficiency = (perfectas + positivas - erroresRecepcion) / recepcionesTotales * 100
   */
  fun calculateReceptionEfficiency(
    perfect: Int,
    positive: Int,
    errors: Int,
    total: Int,
  ): Double? {
    if (total <= 0) return null
    return ((perfect + positive - errors).toDouble() / total.toDouble()) * 100.0
  }

  fun calculatePlayerStats(
    playerId: Long,
    events: List<MatchEventEntity>,
  ): PlayerStatSummary {
    val playerEvents = events.filter { it.playerId == playerId }
    val matchesPlayed = playerEvents.map { it.matchId }.distinct().size

    val attacks = playerEvents.filter { it.actionCategory == ActionCategory.ATAQUE.name }
    val attackPoints = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_PUNTO.name }
    val attackPositive = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_POSITIVO.name }
    val attackDefended = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_DEFENDIDO.name }
    val attackErrors = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_FALLADO.name }
    val attackBlocked = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_BLOQUEADO.name }

    val serves = playerEvents.filter { it.actionCategory == ActionCategory.SAQUE.name }
    val serveAces = serves.count { it.actionOutcome == ActionOutcome.SAQUE_ACE.name }
    val servePositive = serves.count { it.actionOutcome == ActionOutcome.SAQUE_POSITIVO.name }
    val serveNeutral = serves.count { it.actionOutcome == ActionOutcome.SAQUE_NEUTRAL.name }
    val serveErrors = serves.count { it.actionOutcome == ActionOutcome.SAQUE_ERROR.name }

    val receptions = playerEvents.filter { it.actionCategory == ActionCategory.RECEPCION.name }
    val receptionPerfect = receptions.count { it.actionOutcome == ActionOutcome.RECEPCION_PERFECTA.name }
    val receptionPositive = receptions.count { it.actionOutcome == ActionOutcome.RECEPCION_POSITIVA.name }
    val receptionNegative = receptions.count { it.actionOutcome == ActionOutcome.RECEPCION_NEGATIVA.name }
    val receptionErrors = receptions.count { it.actionOutcome == ActionOutcome.RECEPCION_ERROR.name }

    val blocks = playerEvents.filter { it.actionCategory == ActionCategory.BLOQUEO.name }
    val blockPoints = blocks.count { it.actionOutcome == ActionOutcome.BLOQUEO_PUNTO.name }
    val blockPositive = blocks.count { it.actionOutcome == ActionOutcome.BLOQUEO_POSITIVO.name }
    val blockErrors = blocks.count { it.actionOutcome == ActionOutcome.BLOQUEO_FALLIDO.name }

    val defenses = playerEvents.filter { it.actionCategory == ActionCategory.DEFENSA.name }
    val defensePositive = defenses.count { it.actionOutcome == ActionOutcome.DEFENSA_POSITIVA.name }
    val defenseNegative = defenses.count { it.actionOutcome == ActionOutcome.DEFENSA_NEGATIVA.name }
    val defenseErrors = defenses.count { it.actionOutcome == ActionOutcome.DEFENSA_ERROR.name }

    val totalPoints = attackPoints + serveAces + blockPoints

    return PlayerStatSummary(
      playerId = playerId,
      matchesPlayed = matchesPlayed,
      totalPoints = totalPoints,
      attacksTotal = attacks.size,
      attackPoints = attackPoints,
      attackPositive = attackPositive,
      attackDefended = attackDefended,
      attackErrors = attackErrors,
      attackBlocked = attackBlocked,
      attackEfficiencyPercent = calculateAttackEfficiency(
        attackPoints = attackPoints,
        attackErrors = attackErrors,
        attackBlocked = attackBlocked,
        attacksTotal = attacks.size,
      ),
      attackPointPercent = calculateAttackPointPercent(attackPoints, attacks.size),
      servesTotal = serves.size,
      serveAces = serveAces,
      servePositive = servePositive,
      serveNeutral = serveNeutral,
      serveErrors = serveErrors,
      serveEfficiencyPercent = calculateServeEfficiency(
        aces = serveAces,
        positive = servePositive,
        errors = serveErrors,
        total = serves.size,
      ),
      receptionsTotal = receptions.size,
      receptionPerfect = receptionPerfect,
      receptionPositive = receptionPositive,
      receptionNegative = receptionNegative,
      receptionErrors = receptionErrors,
      receptionEfficiencyPercent = calculateReceptionEfficiency(
        perfect = receptionPerfect,
        positive = receptionPositive,
        errors = receptionErrors,
        total = receptions.size,
      ),
      blocksTotal = blocks.size,
      blockPoints = blockPoints,
      blockPositive = blockPositive,
      blockErrors = blockErrors,
      defensesTotal = defenses.size,
      defensePositive = defensePositive,
      defenseNegative = defenseNegative,
      defenseErrors = defenseErrors,
    )
  }

  fun calculateRotationStats(
    rotation: RotationNumber,
    events: List<MatchEventEntity>,
  ): RotationStatSummary {
    val rotEvents = events.filter { it.rotationNumber == rotation.code }
    val outcomes = rotEvents.mapNotNull { runCatching { ActionOutcome.valueOf(it.actionOutcome) }.getOrNull() }

    val pointsScored = outcomes.count { it.isOurPoint }
    val pointsConceded = outcomes.count { it.isOpponentPoint }

    val attacks = rotEvents.filter { it.actionCategory == ActionCategory.ATAQUE.name }
    val attackPoints = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_PUNTO.name }
    val attackErrors = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_FALLADO.name }
    val attackBlocked = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_BLOQUEADO.name }

    val blocks = rotEvents.count { it.actionOutcome == ActionOutcome.BLOQUEO_PUNTO.name }
    val serveAces = rotEvents.count { it.actionOutcome == ActionOutcome.SAQUE_ACE.name }
    val serveErrors = rotEvents.count { it.actionOutcome == ActionOutcome.SAQUE_ERROR.name }

    val receptions = rotEvents.filter { it.actionCategory == ActionCategory.RECEPCION.name }
    val recPerfect = receptions.count { it.actionOutcome == ActionOutcome.RECEPCION_PERFECTA.name }
    val recPositive = receptions.count { it.actionOutcome == ActionOutcome.RECEPCION_POSITIVA.name }
    val recErrors = receptions.count { it.actionOutcome == ActionOutcome.RECEPCION_ERROR.name }

    // Side-out = points scored when opponent was serving (isOurServeBefore == false)
    val receivingPointsDecided = rotEvents.filter {
      !it.isOurServeBefore && (
        runCatching { ActionOutcome.valueOf(it.actionOutcome) }.getOrNull()?.let { o -> o.isOurPoint || o.isOpponentPoint } == true
      )
    }
    val sideOutWon = receivingPointsDecided.count {
      runCatching { ActionOutcome.valueOf(it.actionOutcome) }.getOrNull()?.isOurPoint == true
    }
    val sideOutPercent = if (receivingPointsDecided.isNotEmpty()) {
      (sideOutWon.toDouble() / receivingPointsDecided.size) * 100.0
    } else null

    // Break point = points scored when we were serving (isOurServeBefore == true)
    val servingPointsDecided = rotEvents.filter {
      it.isOurServeBefore && (
        runCatching { ActionOutcome.valueOf(it.actionOutcome) }.getOrNull()?.let { o -> o.isOurPoint || o.isOpponentPoint } == true
      )
    }
    val breakPointWon = servingPointsDecided.count {
      runCatching { ActionOutcome.valueOf(it.actionOutcome) }.getOrNull()?.isOurPoint == true
    }
    val breakPointPercent = if (servingPointsDecided.isNotEmpty()) {
      (breakPointWon.toDouble() / servingPointsDecided.size) * 100.0
    } else null

    val totalDecided = pointsScored + pointsConceded
    val overallPerformancePercent = if (totalDecided > 0) {
      (pointsScored.toDouble() / totalDecided) * 100.0
    } else null

    return RotationStatSummary(
      rotation = rotation,
      pointsScored = pointsScored,
      pointsConceded = pointsConceded,
      attacksTotal = attacks.size,
      attackPoints = attackPoints,
      attackErrors = attackErrors,
      attackBlocked = attackBlocked,
      attackEfficiencyPercent = calculateAttackEfficiency(attackPoints, attackErrors, attackBlocked, attacks.size),
      blocks = blocks,
      serveAces = serveAces,
      serveErrors = serveErrors,
      receptionsTotal = receptions.size,
      receptionEfficiencyPercent = calculateReceptionEfficiency(recPerfect, recPositive, recErrors, receptions.size),
      sideOutOpportunities = receivingPointsDecided.size,
      sideOutWon = sideOutWon,
      sideOutPercent = sideOutPercent,
      breakPointOpportunities = servingPointsDecided.size,
      breakPointWon = breakPointWon,
      breakPointPercent = breakPointPercent,
      overallPerformancePercent = overallPerformancePercent,
    )
  }

  fun calculateTeamStats(
    matches: List<MatchEntity>,
    events: List<MatchEventEntity>,
  ): TeamStatSummary {
    val finished = matches.filter { it.status == MatchStatus.FINALIZADO.name }
    val wins = finished.count { it.ourSetsWon > it.opponentSetsWon }
    val losses = finished.count { it.ourSetsWon < it.opponentSetsWon }
    val winPercent = if (finished.isNotEmpty()) (wins.toDouble() / finished.size) * 100.0 else null

    val outcomes = events.mapNotNull { runCatching { ActionOutcome.valueOf(it.actionOutcome) }.getOrNull() }
    val totalPointsScored = outcomes.count { it.isOurPoint }
    val totalErrors = outcomes.count { it.isError }

    val attacks = events.filter { it.actionCategory == ActionCategory.ATAQUE.name }
    val attackPoints = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_PUNTO.name }
    val attackErrors = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_FALLADO.name }
    val attackBlocked = attacks.count { it.actionOutcome == ActionOutcome.ATAQUE_BLOQUEADO.name }

    val serves = events.filter { it.actionCategory == ActionCategory.SAQUE.name }
    val serveAces = serves.count { it.actionOutcome == ActionOutcome.SAQUE_ACE.name }
    val servePos = serves.count { it.actionOutcome == ActionOutcome.SAQUE_POSITIVO.name }
    val serveErr = serves.count { it.actionOutcome == ActionOutcome.SAQUE_ERROR.name }

    val receptions = events.filter { it.actionCategory == ActionCategory.RECEPCION.name }
    val recPerf = receptions.count { it.actionOutcome == ActionOutcome.RECEPCION_PERFECTA.name }
    val recPos = receptions.count { it.actionOutcome == ActionOutcome.RECEPCION_POSITIVA.name }
    val recErr = receptions.count { it.actionOutcome == ActionOutcome.RECEPCION_ERROR.name }

    val blocks = events.filter { it.actionCategory == ActionCategory.BLOQUEO.name }
    val blockPoints = blocks.count { it.actionOutcome == ActionOutcome.BLOQUEO_PUNTO.name }

    val defenses = events.filter { it.actionCategory == ActionCategory.DEFENSA.name }
    val defensePos = defenses.count { it.actionOutcome == ActionOutcome.DEFENSA_POSITIVA.name }

    return TeamStatSummary(
      totalMatches = matches.size,
      finishedMatches = finished.size,
      wins = wins,
      losses = losses,
      winPercent = winPercent,
      totalPointsScored = totalPointsScored,
      totalErrors = totalErrors,
      attacksTotal = attacks.size,
      attackEfficiencyPercent = calculateAttackEfficiency(attackPoints, attackErrors, attackBlocked, attacks.size),
      servesTotal = serves.size,
      serveEfficiencyPercent = calculateServeEfficiency(serveAces, servePos, serveErr, serves.size),
      receptionsTotal = receptions.size,
      receptionEfficiencyPercent = calculateReceptionEfficiency(recPerf, recPos, recErr, receptions.size),
      blockPoints = blockPoints,
      blockTotal = blocks.size,
      defensePositive = defensePos,
      defenseTotal = defenses.size,
    )
  }
}
