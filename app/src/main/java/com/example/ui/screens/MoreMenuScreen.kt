package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.PulseCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.VolleyTheme

data class MenuDestination(
  val route: String,
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val accent: Color,
)

@Composable
fun MoreMenuScreen(
  onNavigate: (String) -> Unit,
) {
  val management = listOf(
    MenuDestination("dashboard", "Dashboard", "Resumen general y accesos rápidos", Icons.Default.Home, VolleyTheme.colors.success),
    MenuDestination("teams", "Mi Equipo", "Crear, editar y cambiar equipo activo", Icons.Default.Shield, VolleyTheme.colors.info),
    MenuDestination("players", "Jugadores", "Plantilla, perfiles y estadísticas", Icons.Default.Groups, VolleyTheme.colors.success),
    MenuDestination("matches", "Partidos", "Marcador, sets y registro en vivo", Icons.Default.SportsVolleyball, VolleyTheme.colors.warning),
  )

  val tactics = listOf(
    MenuDestination("court", "Cancha y Posiciones", "Z1–Z6, líbero y sustituciones", Icons.Default.GridView, VolleyTheme.colors.info),
    MenuDestination("lineups", "Alineaciones", "Formaciones tácticas guardadas", Icons.Default.ViewQuilt, VolleyTheme.colors.success),
    MenuDestination("rotations", "Rotaciones (R1–R6)", "Análisis por rotación y side-out", Icons.AutoMirrored.Filled.RotateRight, VolleyTheme.colors.warning),
    MenuDestination("tactical_board", "Pizarra Táctica", "Dibujo de jugadas y secuencias PNG", Icons.Default.Draw, VolleyTheme.colors.info),
  )

  val analytics = listOf(
    MenuDestination("stats", "Estadísticas", "CoachStatsPanel y comparaciones", Icons.Default.Analytics, VolleyTheme.colors.success),
    MenuDestination("scouting", "Scouting Rival", "Tendencias, zonas y patrones rivales", Icons.Default.Radar, VolleyTheme.colors.danger),
    MenuDestination("heatmaps", "Mapas de Calor", "Distribución espacial real en cancha", Icons.Default.Whatshot, VolleyTheme.colors.warning),
    MenuDestination("trainings", "Entrenamientos", "Sesiones, ejercicios y asistencia", Icons.Default.FitnessCenter, VolleyTheme.colors.info),
    MenuDestination("history", "Historial", "Partidos, eventos y entrenamientos", Icons.Default.History, VolleyTheme.colors.textSecondary),
    MenuDestination("reports", "Reportes", "Exportación PDF, CSV, JSON y PNG", Icons.Default.Description, VolleyTheme.colors.success),
  )

  val account = listOf(
    MenuDestination("profile", "Mi Perfil y Sesión", "Cuenta Google, nube, respaldo y cierre de sesión", Icons.Default.Person, VolleyTheme.colors.info),
    MenuDestination("settings", "Configuración", "Tema, reglas, unidades y respaldo", Icons.Default.Settings, VolleyTheme.colors.textSecondary),
  )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item { SectionHeader(title = "Gestión del Club") }
    items(management.size) { idx -> MenuRowCard(management[idx], onNavigate) }

    item { Spacer(Modifier.height(4.dp)); SectionHeader(title = "Táctica y Cancha") }
    items(tactics.size) { idx -> MenuRowCard(tactics[idx], onNavigate) }

    item { Spacer(Modifier.height(4.dp)); SectionHeader(title = "Análisis, Entrenamiento y Reportes") }
    items(analytics.size) { idx -> MenuRowCard(analytics[idx], onNavigate) }

    item { Spacer(Modifier.height(4.dp)); SectionHeader(title = "Entrenador y Sistema") }
    items(account.size) { idx -> MenuRowCard(account[idx], onNavigate) }

    item { Spacer(Modifier.height(24.dp)) }
  }
}

@Composable
private fun MenuRowCard(
  item: MenuDestination,
  onNavigate: (String) -> Unit,
) {
  PulseCard(
    onClick = { onNavigate(item.route) },
    modifier = Modifier.testTag("menu_${item.route}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(item.accent.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(item.icon, contentDescription = item.title, tint = item.accent, modifier = Modifier.size(22.dp))
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(item.title, style = MaterialTheme.typography.titleSmall)
        Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = VolleyTheme.colors.textMuted)
      }
      Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = VolleyTheme.colors.textMuted)
    }
  }
}
