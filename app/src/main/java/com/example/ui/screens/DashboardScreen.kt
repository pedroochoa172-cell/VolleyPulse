package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.data.local.PlayerEntity
import com.example.data.local.TeamEntity
import com.example.data.local.TrainingSessionEntity
import com.example.domain.logic.StatsCalculator
import com.example.domain.model.ActionOutcome
import com.example.domain.model.MatchStatus
import com.example.domain.model.TeamStatSummary
import com.example.ui.components.EmptyStateBanner
import com.example.ui.components.KpiMetricTile
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatMatchDate
import com.example.ui.theme.VolleyTheme

@Composable
fun DashboardScreen(
  activeTeam: TeamEntity?,
  allTeams: List<TeamEntity>,
  players: List<PlayerEntity>,
  matches: List<MatchEntity>,
  events: List<MatchEventEntity>,
  trainings: List<TrainingSessionEntity>,
  teamStats: TeamStatSummary,
  statsDecimals: Int,
  onNavigateTeams: () -> Unit,
  onNavigatePlayers: () -> Unit,
  onNavigateCourt: () -> Unit,
  onNavigateLineups: () -> Unit,
  onNavigateMatches: () -> Unit,
  onOpenMatch: (Long) -> Unit,
  onNavigateStats: () -> Unit,
  onNavigateTrainings: () -> Unit,
) {
  val liveMatch = matches.firstOrNull { it.status == MatchStatus.EN_VIVO.name }
  val nextMatch = matches.firstOrNull { it.status == MatchStatus.PROGRAMADO.name }
  val lastFinished = matches.firstOrNull { it.status == MatchStatus.FINALIZADO.name }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Hero Team Header Banner
    item {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(22.dp)),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_court_banner_1795824739904),
          contentDescription = "Cancha VolleyPulse",
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxWidth()
            .height(175.dp),
        )
        Box(
          modifier = Modifier
            .matchParentSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color(0xBB0B1220),
                  Color(0xEE0B1220),
                )
              )
            )
            .padding(18.dp),
        ) {
          if (activeTeam == null) {
            Column(
              modifier = Modifier.align(Alignment.CenterStart),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "VOLLEYPULSE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "Centro Técnico de Voleibol",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
              )
              Text(
                text = "Crea tu primer equipo para comenzar a gestionar plantilla, rotaciones y partidos.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBD5E1),
              )
            }
          } else {
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f),
                ) {
                  Box(
                    modifier = Modifier
                      .size(44.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Default.SportsVolleyball,
                      contentDescription = activeTeam.name,
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(26.dp),
                    )
                  }
                  Spacer(modifier = Modifier.width(12.dp))
                  Column {
                    Text(
                      text = activeTeam.name,
                      style = MaterialTheme.typography.headlineSmall,
                      color = Color.White,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${activeTeam.category} • ${activeTeam.branch} • Temp. ${activeTeam.season}",
                      style = MaterialTheme.typography.bodySmall,
                      color = Color(0xFFCBD5E1),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
                if (allTeams.size > 1) {
                  FilledTonalButton(
                    onClick = onNavigateTeams,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("switch_team_button"),
                  ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = "Cambiar equipo", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cambiar", style = MaterialTheme.typography.labelSmall)
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                StatusPill(text = "${players.size} Jugadores", color = VolleyTheme.colors.success)
                StatusPill(text = "${teamStats.wins}G - ${teamStats.losses}P", color = VolleyTheme.colors.info)
                StatusPill(
                  text = "Win ${StatsCalculator.formatPercent(teamStats.winPercent, statsDecimals)}",
                  color = VolleyTheme.colors.warning,
                )
              }
            }
          }
        }
      }
    }

    if (activeTeam == null) {
      item {
        EmptyStateBanner(
          title = "Comienza configurando tu equipo",
          message = "Registra el nombre, categoría, temporada y cuerpo técnico de tu equipo para activar todas las herramientas.",
          actionLabel = "Crear Mi Primer Equipo",
          actionTestTag = "create_first_team_button",
          onAction = onNavigateTeams,
        )
      }
    } else {
      // Active Live Match Resume Banner (if any)
      if (liveMatch != null) {
        item {
          PulseCard(
            onClick = { onOpenMatch(liveMatch.id) },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            borderColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("resume_live_match_card"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                StatusPill(text = "PARTIDO EN VIVO • SET ${liveMatch.currentSetNumber}", color = VolleyTheme.colors.success)
                Spacer(Modifier.height(6.dp))
                Text(
                  text = "${activeTeam.name} vs ${liveMatch.opponentName}",
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Sets: ${liveMatch.ourSetsWon} - ${liveMatch.opponentSetsWon} • Rotación ${liveMatch.currentRotation}",
                  style = MaterialTheme.typography.bodySmall,
                  color = VolleyTheme.colors.textSecondary,
                )
              }
              Button(
                onClick = { onOpenMatch(liveMatch.id) },
                modifier = Modifier.testTag("resume_live_match_button"),
              ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Reanudar")
                Spacer(Modifier.width(4.dp))
                Text("Reanudar")
              }
            }
          }
        }
      }

      // Quick Actions Grid (6 required shortcuts)
      item {
        SectionHeader(title = "Accesos Rápidos")
        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            QuickActionButton(
              label = "Crear Partido",
              icon = Icons.Default.Add,
              accent = VolleyTheme.colors.success,
              testTag = "qa_create_match",
              onClick = onNavigateMatches,
              modifier = Modifier.weight(1f),
            )
            QuickActionButton(
              label = "Registrar Stats",
              icon = Icons.Default.Analytics,
              accent = VolleyTheme.colors.info,
              testTag = "qa_record_stats",
              onClick = {
                if (liveMatch != null) onOpenMatch(liveMatch.id) else onNavigateMatches()
              },
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            QuickActionButton(
              label = "Ver Alineación",
              icon = Icons.Default.ViewQuilt,
              accent = VolleyTheme.colors.warning,
              testTag = "qa_lineup",
              onClick = onNavigateLineups,
              modifier = Modifier.weight(1f),
            )
            QuickActionButton(
              label = "Jugadores",
              icon = Icons.Default.Groups,
              accent = VolleyTheme.colors.success,
              testTag = "qa_players",
              onClick = onNavigatePlayers,
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            QuickActionButton(
              label = "Abrir Cancha",
              icon = Icons.Default.GridView,
              accent = VolleyTheme.colors.info,
              testTag = "qa_court",
              onClick = onNavigateCourt,
              modifier = Modifier.weight(1f),
            )
            QuickActionButton(
              label = "Entrenamiento",
              icon = Icons.Default.FitnessCenter,
              accent = VolleyTheme.colors.warning,
              testTag = "qa_training",
              onClick = onNavigateTrainings,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // KPI Summary Grid
      item {
        SectionHeader(
          title = "Resumen Estadístico",
          actionLabel = "Ver Panel",
          onAction = onNavigateStats,
        )
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          KpiMetricTile(
            label = "Ganados / Perdidos",
            value = "${teamStats.wins} - ${teamStats.losses}",
            subtitle = "Victorias: ${StatsCalculator.formatPercent(teamStats.winPercent, statsDecimals)}",
            icon = Icons.Default.CheckCircle,
            accentColor = VolleyTheme.colors.success,
            modifier = Modifier.weight(1f),
          )
          KpiMetricTile(
            label = "Efec. Ataque",
            value = StatsCalculator.formatPercent(teamStats.attackEfficiencyPercent, statsDecimals),
            subtitle = "${teamStats.attacksTotal} ataques",
            icon = Icons.Default.SportsVolleyball,
            accentColor = VolleyTheme.colors.info,
            modifier = Modifier.weight(1f),
          )
        }
        Spacer(Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          KpiMetricTile(
            label = "Efec. Recepción",
            value = StatsCalculator.formatPercent(teamStats.receptionEfficiencyPercent, statsDecimals),
            subtitle = "${teamStats.receptionsTotal} recepciones",
            accentColor = VolleyTheme.colors.warning,
            modifier = Modifier.weight(1f),
          )
          KpiMetricTile(
            label = "Efec. Saque",
            value = StatsCalculator.formatPercent(teamStats.serveEfficiencyPercent, statsDecimals),
            subtitle = "${teamStats.servesTotal} saques",
            accentColor = VolleyTheme.colors.success,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Next Match & Last Result
      item {
        SectionHeader(
          title = "Agenda y Último Resultado",
          actionLabel = "Partidos",
          onAction = onNavigateMatches,
        )
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PulseCard(
            modifier = Modifier.weight(1f),
            onClick = { nextMatch?.let { onOpenMatch(it.id) } ?: onNavigateMatches() },
          ) {
            Text("Próximo Partido", style = MaterialTheme.typography.labelSmall, color = VolleyTheme.colors.info)
            Spacer(Modifier.height(4.dp))
            if (nextMatch != null) {
              Text(
                text = "vs ${nextMatch.opponentName}",
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = formatMatchDate(nextMatch.scheduledAt),
                style = MaterialTheme.typography.bodySmall,
                color = VolleyTheme.colors.textMuted,
              )
            } else {
              Text("Sin programar", style = MaterialTheme.typography.bodyMedium, color = VolleyTheme.colors.textMuted)
            }
          }

          PulseCard(
            modifier = Modifier.weight(1f),
            onClick = { lastFinished?.let { onOpenMatch(it.id) } ?: onNavigateMatches() },
          ) {
            Text("Último Resultado", style = MaterialTheme.typography.labelSmall, color = VolleyTheme.colors.success)
            Spacer(Modifier.height(4.dp))
            if (lastFinished != null) {
              val won = lastFinished.ourSetsWon > lastFinished.opponentSetsWon
              Text(
                text = "${lastFinished.ourSetsWon}-${lastFinished.opponentSetsWon} vs ${lastFinished.opponentName}",
                style = MaterialTheme.typography.titleSmall,
                color = if (won) VolleyTheme.colors.success else VolleyTheme.colors.danger,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (won) "Victoria" else "Derrota",
                style = MaterialTheme.typography.bodySmall,
                color = VolleyTheme.colors.textMuted,
              )
            } else {
              Text("Sin partidos finalizados", style = MaterialTheme.typography.bodyMedium, color = VolleyTheme.colors.textMuted)
            }
          }
        }
      }

      // Recent Activity
      item {
        SectionHeader(title = "Actividad Reciente")
      }

      if (events.isEmpty() && trainings.isEmpty() && matches.isEmpty()) {
        item {
          PulseCard {
            Text(
              text = "Aún no hay actividad registrada para ${activeTeam.name}. Crea un partido o una sesión de entrenamiento para comenzar.",
              style = MaterialTheme.typography.bodyMedium,
              color = VolleyTheme.colors.textMuted,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(onClick = onNavigateMatches) {
              Text("Ir a Partidos")
            }
          }
        }
      } else {
        val recentEvents = events.take(5)
        items(recentEvents, key = { "ev_${it.id}" }) { ev ->
          val outcome = runCatching { ActionOutcome.valueOf(ev.actionOutcome) }.getOrNull()
          val player = players.firstOrNull { it.id == ev.playerId }
          PulseCard {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${outcome?.displayName ?: ev.actionOutcome} • ${ev.zone} (${ev.rotationNumber})",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "${player?.let { "#${it.jerseyNumber} ${it.fullName}" } ?: "Equipo"} • Set ${ev.setNumber}",
                  style = MaterialTheme.typography.bodySmall,
                  color = VolleyTheme.colors.textMuted,
                )
              }
              Text(
                text = "${ev.ourScoreAfter}-${ev.opponentScoreAfter}",
                style = MaterialTheme.typography.labelLarge,
                color = when {
                  outcome?.isOurPoint == true -> VolleyTheme.colors.success
                  outcome?.isOpponentPoint == true -> VolleyTheme.colors.danger
                  else -> VolleyTheme.colors.info
                },
              )
            }
          }
        }
        items(trainings.take(2), key = { "tr_${it.id}" }) { tr ->
          PulseCard(onClick = onNavigateTrainings) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Entrenamiento: ${tr.title}", style = MaterialTheme.typography.titleSmall)
                Text(
                  "${formatMatchDate(tr.dateMillis)} • ${tr.durationMinutes} min",
                  style = MaterialTheme.typography.bodySmall,
                  color = VolleyTheme.colors.textMuted,
                )
              }
              StatusPill(text = tr.intensity, color = VolleyTheme.colors.warning)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun QuickActionButton(
  label: String,
  icon: ImageVector,
  accent: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .height(56.dp)
      .testTag(testTag),
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = VolleyTheme.colors.cardBackground,
    border = androidx.compose.foundation.BorderStroke(1.dp, VolleyTheme.colors.borderSubtle),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Start,
    ) {
      Box(
        modifier = Modifier
          .size(32.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
      }
      Spacer(Modifier.width(10.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
