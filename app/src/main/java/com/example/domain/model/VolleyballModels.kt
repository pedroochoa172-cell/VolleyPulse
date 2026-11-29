package com.example.domain.model

enum class PlayerPosition(val displayName: String, val shortCode: String) {
  COLOCADOR("Colocador", "S"),
  OPUESTO("Opuesto", "OP"),
  CENTRAL("Central", "MB"),
  PUNTA_RECEPTOR("Punta/Receptor", "OH"),
  LIBERO("Líbero", "L"),
}

enum class DominantHand(val displayName: String) {
  DERECHA("Derecha"),
  IZQUIERDA("Izquierda"),
  AMBIDIESTRO("Ambidiestro"),
}

enum class PlayerStatus(val displayName: String) {
  TITULAR("Titular"),
  SUPLENTE("Suplente"),
  LESIONADO("Lesionado"),
  RESERVA("Reserva"),
}

/**
 * Regulatory court zones Z1..Z6:
 *       NET
 *   Z4   Z3   Z2
 *   Z5   Z6   Z1
 *      BACK
 */
enum class CourtZone(
  val code: String,
  val label: String,
  val isFrontRow: Boolean,
  val defaultNormX: Float,
  val defaultNormY: Float,
) {
  Z1("Z1", "Fondo Derecho (Saque)", false, 0.80f, 0.72f),
  Z2("Z2", "Delantero Derecho", true, 0.80f, 0.25f),
  Z3("Z3", "Delantero Centro", true, 0.50f, 0.25f),
  Z4("Z4", "Delantero Izquierdo", true, 0.20f, 0.25f),
  Z5("Z5", "Fondo Izquierdo", false, 0.20f, 0.72f),
  Z6("Z6", "Fondo Centro", false, 0.50f, 0.72f);

  val isBackRow: Boolean get() = !isFrontRow

  /**
   * Clockwise rotation order:
   * Z2 -> Z1, Z1 -> Z6, Z6 -> Z5, Z5 -> Z4, Z4 -> Z3, Z3 -> Z2
   */
  fun nextClockwise(): CourtZone = when (this) {
    Z2 -> Z1
    Z1 -> Z6
    Z6 -> Z5
    Z5 -> Z4
    Z4 -> Z3
    Z3 -> Z2
  }

  fun previousCounterClockwise(): CourtZone = when (this) {
    Z1 -> Z2
    Z6 -> Z1
    Z5 -> Z6
    Z4 -> Z5
    Z3 -> Z4
    Z2 -> Z3
  }
}

enum class RotationNumber(val code: String, val index: Int) {
  R1("R1", 1),
  R2("R2", 2),
  R3("R3", 3),
  R4("R4", 4),
  R5("R5", 5),
  R6("R6", 6);

  fun next(): RotationNumber = when (this) {
    R1 -> R2
    R2 -> R3
    R3 -> R4
    R4 -> R5
    R5 -> R6
    R6 -> R1
  }

  fun previous(): RotationNumber = when (this) {
    R1 -> R6
    R2 -> R1
    R3 -> R2
    R4 -> R3
    R5 -> R4
    R6 -> R5
  }
}

enum class TacticalSystem(val displayName: String) {
  SYSTEM_5_1("Sistema 5-1"),
  SYSTEM_4_2("Sistema 4-2"),
  SYSTEM_6_2("Sistema 6-2"),
}

enum class FormationType(val displayName: String) {
  RECEPCION("Recepción"),
  DEFENSA("Defensa"),
  ATAQUE("Ataque"),
  SAQUE("Saque"),
  SISTEMA_5_1("Sistema 5-1"),
  SISTEMA_4_2("Sistema 4-2"),
  SISTEMA_6_2("Sistema 6-2"),
}

enum class ActionCategory(val displayName: String) {
  ATAQUE("Ataque"),
  SAQUE("Saque"),
  RECEPCION("Recepción"),
  BLOQUEO("Bloqueo"),
  DEFENSA("Defensa"),
}

enum class ActionOutcome(
  val category: ActionCategory,
  val displayName: String,
  val shortLabel: String,
  val isOurPoint: Boolean = false,
  val isOpponentPoint: Boolean = false,
  val isPositive: Boolean = false,
  val isError: Boolean = false,
) {
  // Ataque
  ATAQUE_PUNTO(ActionCategory.ATAQUE, "Punto de ataque", "Punto", isOurPoint = true, isPositive = true),
  ATAQUE_POSITIVO(ActionCategory.ATAQUE, "Ataque positivo", "Positivo", isPositive = true),
  ATAQUE_DEFENDIDO(ActionCategory.ATAQUE, "Ataque defendido", "Defendido"),
  ATAQUE_FALLADO(ActionCategory.ATAQUE, "Ataque fallado", "Error", isOpponentPoint = true, isError = true),
  ATAQUE_BLOQUEADO(ActionCategory.ATAQUE, "Ataque bloqueado", "Bloqueado", isOpponentPoint = true, isError = true),

  // Saque
  SAQUE_ACE(ActionCategory.SAQUE, "Ace (Saque directo)", "Ace", isOurPoint = true, isPositive = true),
  SAQUE_POSITIVO(ActionCategory.SAQUE, "Saque positivo / dificulta", "Positivo", isPositive = true),
  SAQUE_NEUTRAL(ActionCategory.SAQUE, "Saque neutral", "Neutral"),
  SAQUE_ERROR(ActionCategory.SAQUE, "Error de saque", "Error", isOpponentPoint = true, isError = true),

  // Recepción
  RECEPCION_PERFECTA(ActionCategory.RECEPCION, "Recepción perfecta (++)", "Perfecta", isPositive = true),
  RECEPCION_POSITIVA(ActionCategory.RECEPCION, "Recepción positiva (+)", "Positiva", isPositive = true),
  RECEPCION_NEGATIVA(ActionCategory.RECEPCION, "Recepción negativa (-)", "Negativa"),
  RECEPCION_ERROR(ActionCategory.RECEPCION, "Error de recepción", "Error", isOpponentPoint = true, isError = true),

  // Bloqueo
  BLOQUEO_PUNTO(ActionCategory.BLOQUEO, "Bloqueo punto", "Punto", isOurPoint = true, isPositive = true),
  BLOQUEO_POSITIVO(ActionCategory.BLOQUEO, "Bloqueo positivo / toque", "Positivo", isPositive = true),
  BLOQUEO_FALLIDO(ActionCategory.BLOQUEO, "Bloqueo fallido", "Error", isOpponentPoint = true, isError = true),

  // Defensa
  DEFENSA_POSITIVA(ActionCategory.DEFENSA, "Defensa positiva / recuperación", "Positiva", isPositive = true),
  DEFENSA_NEGATIVA(ActionCategory.DEFENSA, "Defensa negativa", "Negativa"),
  DEFENSA_ERROR(ActionCategory.DEFENSA, "Error defensivo", "Error", isOpponentPoint = true, isError = true),
}

enum class MatchStatus(val displayName: String) {
  PROGRAMADO("Programado"),
  EN_VIVO("En vivo"),
  FINALIZADO("Finalizado"),
}

enum class DrillIntensity(val displayName: String) {
  BAJA("Baja"),
  MEDIA("Media"),
  ALTA("Alta"),
  MAXIMA("Máxima"),
}

enum class DrillCategory(val displayName: String) {
  TECNICA("Técnica"),
  TACTICA("Táctica"),
  SAQUE_RECEPCION("Saque / Recepción"),
  ATAQUE_BLOQUEO("Ataque / Bloqueo"),
  DEFENSA("Defensa"),
  FISICO("Físico"),
}

data class NormalizedPoint(
  val x: Float,
  val y: Float,
)

data class PlayerStatSummary(
  val playerId: Long,
  val matchesPlayed: Int,
  val totalPoints: Int,
  // Attack
  val attacksTotal: Int,
  val attackPoints: Int,
  val attackPositive: Int,
  val attackDefended: Int,
  val attackErrors: Int,
  val attackBlocked: Int,
  val attackEfficiencyPercent: Double?,
  val attackPointPercent: Double?,
  // Serve
  val servesTotal: Int,
  val serveAces: Int,
  val servePositive: Int,
  val serveNeutral: Int,
  val serveErrors: Int,
  val serveEfficiencyPercent: Double?,
  // Reception
  val receptionsTotal: Int,
  val receptionPerfect: Int,
  val receptionPositive: Int,
  val receptionNegative: Int,
  val receptionErrors: Int,
  val receptionEfficiencyPercent: Double?,
  // Block
  val blocksTotal: Int,
  val blockPoints: Int,
  val blockPositive: Int,
  val blockErrors: Int,
  // Defense
  val defensesTotal: Int,
  val defensePositive: Int,
  val defenseNegative: Int,
  val defenseErrors: Int,
)

data class RotationStatSummary(
  val rotation: RotationNumber,
  val pointsScored: Int,
  val pointsConceded: Int,
  val attacksTotal: Int,
  val attackPoints: Int,
  val attackErrors: Int,
  val attackBlocked: Int,
  val attackEfficiencyPercent: Double?,
  val blocks: Int,
  val serveAces: Int,
  val serveErrors: Int,
  val receptionsTotal: Int,
  val receptionEfficiencyPercent: Double?,
  val sideOutOpportunities: Int,
  val sideOutWon: Int,
  val sideOutPercent: Double?,
  val breakPointOpportunities: Int,
  val breakPointWon: Int,
  val breakPointPercent: Double?,
  val overallPerformancePercent: Double?,
)

data class TeamStatSummary(
  val totalMatches: Int,
  val finishedMatches: Int,
  val wins: Int,
  val losses: Int,
  val winPercent: Double?,
  val totalPointsScored: Int,
  val totalErrors: Int,
  val attacksTotal: Int,
  val attackEfficiencyPercent: Double?,
  val servesTotal: Int,
  val serveEfficiencyPercent: Double?,
  val receptionsTotal: Int,
  val receptionEfficiencyPercent: Double?,
  val blockPoints: Int,
  val blockTotal: Int,
  val defensePositive: Int,
  val defenseTotal: Int,
)
